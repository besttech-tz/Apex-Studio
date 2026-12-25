package com.example.system

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.util.Log
import com.example.domain.CoachEmotionalMoment
import com.example.domain.CoachPersona
import com.example.domain.CoachPersonaCatalog
import com.example.domain.CoachVoiceGender
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Expressive Human Coach Voice Engine powered by Firebase AI Logic (`gemini-3.1-flash-tts-preview`,
 * $0 billing required) with persistent on-device `.wav` disk caching.
 *
 * - First time a coaching line is spoken for a persona + voice gender + emotional moment,
 *   it synthesizes expressive neural speech with acting/breathing direction and saves a
 *   standard PCM `.wav` file to `context.filesDir/coach_voice_cache/`.
 * - Every subsequent play reads straight from local disk (0 ms network wait, 100% offline).
 * - If offline, timed out, or unavailable, callers receive `false` so `TacticalAudioHaptics`
 *   seamlessly falls back to phrase-chunked local Android TTS with natural breath pauses.
 */
object ExpressiveCoachVoiceEngine {

    private const val TAG = "ExpressiveCoachVoice"
    private const val MODEL_NAME = "gemini-3.1-flash-tts-preview"
    private const val CACHE_DIR_NAME = "coach_voice_cache"
    private const val CACHE_VERSION = "v2"
    private const val DEFAULT_PCM_SAMPLE_RATE = 24000
    private const val MAX_CACHE_BYTES = 24L * 1024L * 1024L // 24 MB soft cap

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val synthesisSemaphore = Semaphore(permits = 2)
    private val modelsByVoiceName = ConcurrentHashMap<String, GenerativeModel>()
    private val inFlightKeys = ConcurrentHashMap.newKeySet<String>()
    private val blockedPromptKeys = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var activePlaybackJob: Job? = null

    @Volatile
    private var prefetchJob: Job? = null

    private fun isRobolectricRuntime(): Boolean =
        Build.FINGERPRINT != null && Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    /**
     * Deterministic cache key so identical persona + gender + emotional moment + text hits
     * the exact same cached `.wav` file across app restarts.
     */
    fun buildCacheKey(
        persona: CoachPersona,
        gender: CoachVoiceGender,
        moment: CoachEmotionalMoment,
        text: String
    ): String {
        val resolvedGender = CoachPersonaCatalog.resolveVoiceGender(persona, gender)
        val voiceName = CoachPersonaCatalog.prebuiltGeminiVoiceName(persona, resolvedGender)
        val normalized = text.trim().replace(Regex("\\s+"), " ")
        val raw = "$CACHE_VERSION|${persona.id}|${resolvedGender.id}|$voiceName|${moment.id}|$normalized"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(Locale.US, it) }.take(32)
    }

    fun getCacheFile(
        context: Context,
        persona: CoachPersona,
        gender: CoachVoiceGender,
        moment: CoachEmotionalMoment,
        text: String
    ): File {
        val dir = File(context.applicationContext.filesDir, CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
        return File(dir, "${buildCacheKey(persona, gender, moment, text)}.wav")
    }

    fun hasCachedAudio(
        context: Context,
        persona: CoachPersona,
        gender: CoachVoiceGender,
        moment: CoachEmotionalMoment,
        text: String
    ): Boolean {
        val f = getCacheFile(context, persona, gender, moment, text)
        return f.exists() && f.length() > 44L
    }

    /**
     * Lazily creates and reuses a `GenerativeModel` configured for a specific Gemini prebuilt voice.
     */
    @OptIn(PublicPreviewAPI::class)
    private fun getModelForVoice(voiceName: String): GenerativeModel {
        return modelsByVoiceName.computeIfAbsent(voiceName) { chosenVoice ->
            Firebase.ai.generativeModel(
                modelName = MODEL_NAME,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(
                        voice = Voice(voiceName = chosenVoice)
                    )
                }
            )
        }
    }

    /**
     * Synthesizes (or loads from local disk cache) and plays an expressive neural coaching cue.
     *
     * @return `true` if neural audio played (or started successfully), `false` if offline/timed out
     *         so the caller should fall back to phrase-chunked local Android TTS.
     */
    suspend fun speakExpressive(
        context: Context,
        persona: CoachPersona,
        gender: CoachVoiceGender,
        moment: CoachEmotionalMoment,
        text: String,
        volume: Float,
        timeoutMs: Long,
        audioUsage: Int = AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE,
        onPlaybackStarted: (estimatedDurationMs: Long) -> Unit,
        onPlaybackFinished: () -> Unit
    ): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        if (isRobolectricRuntime()) return false

        val cacheKey = buildCacheKey(persona, gender, moment, trimmed)
        val cacheFile = getCacheFile(context, persona, gender, moment, trimmed)
        val wavBytes: ByteArray = if (cacheFile.exists() && cacheFile.length() > 44L) {
            runCatching {
                cacheFile.setLastModified(System.currentTimeMillis())
                cacheFile.readBytes()
            }.getOrNull() ?: return false
        } else {
            if (blockedPromptKeys.contains(cacheKey)) {
                return false
            }
            val synthesized = synthesizeAndCacheWav(
                context = context,
                persona = persona,
                gender = gender,
                moment = moment,
                text = trimmed,
                timeoutMs = timeoutMs
            )
            if (synthesized == null) {
                // Quietly warm the cache in the background if a tight live timeout missed on first play
                if (timeoutMs < 5_000L && !blockedPromptKeys.contains(cacheKey)) {
                    warmSingleCueInBackground(context, persona, gender, moment, trimmed)
                }
                return false
            }
            synthesized
        }

        return playWavBytes(
            wavBytes = wavBytes,
            volume = volume,
            audioUsage = audioUsage,
            onPlaybackStarted = onPlaybackStarted,
            onPlaybackFinished = onPlaybackFinished
        )
    }

    /**
     * Quietly pre-warms onboarding / settings preview voices into the on-device WAV cache
     * so tapping "Hear Coach Live" plays immediately with zero cold-start delay.
     */
    fun prefetchPreviewVoices(
        context: Context,
        personas: List<CoachPersona>,
        gender: CoachVoiceGender,
        userName: String
    ) {
        if (isRobolectricRuntime()) return
        val appCtx = context.applicationContext ?: context
        engineScope.launch {
            for (persona in personas) {
                if (!isActive) break
                val line = CoachPersonaCatalog.onboardingPreviewLine(persona, userName)
                if (hasCachedAudio(appCtx, persona, gender, CoachEmotionalMoment.PREVIEW, line)) continue
                synthesizeAndCacheWav(
                    context = appCtx,
                    persona = persona,
                    gender = gender,
                    moment = CoachEmotionalMoment.PREVIEW,
                    text = line,
                    timeoutMs = 15_000L
                )
            }
        }
    }

    /**
     * Quietly pre-warms core workout cues (countdowns, go, halfway, final reps, set complete)
     * into the local disk cache so live workout sessions play with zero network wait.
     */
    fun prefetchCoreWorkoutCues(
        context: Context,
        persona: CoachPersona,
        gender: CoachVoiceGender
    ) {
        if (isRobolectricRuntime()) return
        val appCtx = context.applicationContext ?: context
        prefetchJob?.cancel()
        prefetchJob = engineScope.launch {
            val cues = CoachPersonaCatalog.corePrefetchCuesForPersona(persona)
            for ((moment, line) in cues) {
                if (!isActive) break
                if (hasCachedAudio(appCtx, persona, gender, moment, line)) continue
                synthesizeAndCacheWav(
                    context = appCtx,
                    persona = persona,
                    gender = gender,
                    moment = moment,
                    text = line,
                    timeoutMs = 12_000L
                )
            }
        }
    }

    private fun warmSingleCueInBackground(
        context: Context,
        persona: CoachPersona,
        gender: CoachVoiceGender,
        moment: CoachEmotionalMoment,
        text: String
    ) {
        if (isRobolectricRuntime()) return
        val appCtx = context.applicationContext ?: context
        engineScope.launch {
            if (hasCachedAudio(appCtx, persona, gender, moment, text)) return@launch
            synthesizeAndCacheWav(
                context = appCtx,
                persona = persona,
                gender = gender,
                moment = moment,
                text = text,
                timeoutMs = 10_000L
            )
        }
    }

    /**
     * Builds a cleanly delimited Gemini Flash TTS prompt so vocal style notes stay clearly
     * separated from the spoken transcript and short rep-count cues never trip safety classifiers.
     */
    internal fun buildTtsPrompt(
        persona: CoachPersona,
        moment: CoachEmotionalMoment,
        text: String
    ): String {
        val cleanText = text.trim()
        if (moment == CoachEmotionalMoment.REP_COUNT) {
            return """
                Synthesize a brief fitness workout tempo count.

                ### DIRECTOR'S NOTES
                Style: Crisp, steady athletic coach count.

                #### TRANSCRIPT
                $cleanText
            """.trimIndent()
        }
        val direction = CoachPersonaCatalog.voiceDirectionFor(persona, moment)
        return """
            Synthesize spoken audio for this fitness coaching cue.

            ### DIRECTOR'S NOTES
            Style: $direction

            #### TRANSCRIPT
            $cleanText
        """.trimIndent()
    }

    private suspend fun synthesizeAndCacheWav(
        context: Context,
        persona: CoachPersona,
        gender: CoachVoiceGender,
        moment: CoachEmotionalMoment,
        text: String,
        timeoutMs: Long
    ): ByteArray? {
        val key = buildCacheKey(persona, gender, moment, text)
        if (blockedPromptKeys.contains(key)) {
            return null
        }
        val cacheFile = getCacheFile(context, persona, gender, moment, text)
        if (cacheFile.exists() && cacheFile.length() > 44L) {
            return runCatching { cacheFile.readBytes() }.getOrNull()
        }
        if (!inFlightKeys.add(key)) {
            return null
        }

        return try {
            synthesisSemaphore.withPermit {
                val resolvedGender = CoachPersonaCatalog.resolveVoiceGender(persona, gender)
                val voiceName = CoachPersonaCatalog.prebuiltGeminiVoiceName(persona, resolvedGender)
                val primaryPrompt = buildTtsPrompt(persona, moment, text)
                val model = getModelForVoice(voiceName)

                val response = try {
                    withTimeout(timeoutMs) {
                        withContext(Dispatchers.IO) {
                            model.generateContent(primaryPrompt)
                        }
                    }
                } catch (_: PromptBlockedException) {
                    // Gemini TTS preview can occasionally false-positive on styled preambles;
                    // retry once with a minimal neutral transcript before falling back to local TTS.
                    val fallbackPrompt = "Read aloud clearly: ${text.trim()}"
                    withTimeout(timeoutMs) {
                        withContext(Dispatchers.IO) {
                            model.generateContent(fallbackPrompt)
                        }
                    }
                }

                val audioPart = response.candidates
                    .asSequence()
                    .flatMap { it.content.parts.asSequence() }
                    .filterIsInstance<InlineDataPart>()
                    .firstOrNull {
                        it.mimeType.startsWith("audio/", ignoreCase = true) && it.inlineData.isNotEmpty()
                    }

                if (audioPart == null) {
                    Log.w(TAG, "Gemini TTS returned no inline audio part for moment=${moment.id}; using local TTS fallback")
                    return@withPermit null
                }

                val wavBytes = normalizeToStandardWav(audioPart.inlineData, audioPart.mimeType)
                if (wavBytes == null || wavBytes.size <= 44) {
                    Log.w(TAG, "Unsupported or empty audio payload mime=${audioPart.mimeType}; using local TTS fallback")
                    return@withPermit null
                }

                runCatching {
                    val temp = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
                    temp.writeBytes(wavBytes)
                    if (!temp.renameTo(cacheFile)) {
                        cacheFile.writeBytes(wavBytes)
                        temp.delete()
                    }
                    trimCacheIfNeeded(cacheFile.parentFile)
                }.onFailure { err ->
                    Log.w(TAG, "Failed writing voice cache file: ${err.message}")
                }

                wavBytes
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Gemini TTS timed out after ${timeoutMs}ms (${persona.id}/${moment.id}); falling back cleanly")
            null
        } catch (e: CancellationException) {
            throw e
        } catch (_: PromptBlockedException) {
            if (blockedPromptKeys.size < 256) {
                blockedPromptKeys.add(key)
            }
            Log.w(TAG, "Gemini TTS filtered cue (${persona.id}/${moment.id}); falling back to local Android TTS")
            null
        } catch (_: ResponseStoppedException) {
            Log.w(TAG, "Gemini TTS stopped response (${persona.id}/${moment.id}); falling back to local Android TTS")
            null
        } catch (e: Exception) {
            Log.e(TAG, "Gemini TTS synthesis failed (${persona.id}/${moment.id}): ${e.message}", e)
            null
        } finally {
            inFlightKeys.remove(key)
        }
    }

    /**
     * Converts raw PCM (`audio/L16;codec=pcm;rate=24000` / `audio/pcm`) or `audio/wav` into a
     * canonical 16-bit mono RIFF WAV payload so disk cache and AudioTrack playback are uniform.
     */
    internal fun normalizeToStandardWav(rawBytes: ByteArray, mimeType: String): ByteArray? {
        if (rawBytes.size < 32) return null
        val hasRiffHeader = rawBytes.size > 44 &&
            rawBytes[0] == 'R'.code.toByte() &&
            rawBytes[1] == 'I'.code.toByte() &&
            rawBytes[2] == 'F'.code.toByte() &&
            rawBytes[3] == 'F'.code.toByte()
        if (hasRiffHeader) {
            return rawBytes
        }

        val lowerMime = mimeType.lowercase(Locale.US)
        val isPcm = lowerMime.contains("pcm") || lowerMime.contains("l16") || lowerMime.contains("wav")
        if (!isPcm) return null

        val sampleRate = Regex("rate=(\\d+)").find(lowerMime)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?.coerceIn(8000, 48000)
            ?: DEFAULT_PCM_SAMPLE_RATE

        return wrapPcmAsWav(rawBytes, sampleRate = sampleRate, channels = 1, bitsPerSample = 16)
    }

    internal fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int = 1,
        bitsPerSample: Int = 16
    ): ByteArray {
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = channels * (bitsPerSample / 8)
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val out = ByteArrayOutputStream(44 + dataSize)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM fmt chunk size
            putShort(1) // PCM audio format
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        out.write(header.array())
        out.write(pcmData)
        return out.toByteArray()
    }

    private data class ParsedWav(
        val sampleRate: Int,
        val channels: Int,
        val pcmOffset: Int,
        val pcmLength: Int
    )

    private fun parseWavHeader(wav: ByteArray): ParsedWav? {
        if (wav.size <= 44) return null
        val buf = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        val channels = buf.getShort(22).toInt().coerceIn(1, 2)
        val sampleRate = buf.getInt(24).coerceIn(8000, 48000)

        // Locate the "data" subchunk safely in case extra metadata chunks precede it
        var offset = 12
        while (offset + 8 <= wav.size) {
            val id = String(wav, offset, 4, Charsets.US_ASCII)
            val size = buf.getInt(offset + 4).coerceAtLeast(0)
            if (id == "data") {
                val pcmStart = offset + 8
                val available = (wav.size - pcmStart).coerceAtLeast(0)
                val length = size.coerceAtMost(available)
                if (length <= 0) return null
                return ParsedWav(sampleRate, channels, pcmStart, length)
            }
            offset += 8 + size + (size % 2)
        }
        return ParsedWav(sampleRate, channels, 44, wav.size - 44)
    }

    private suspend fun playWavBytes(
        wavBytes: ByteArray,
        volume: Float,
        audioUsage: Int,
        onPlaybackStarted: (estimatedDurationMs: Long) -> Unit,
        onPlaybackFinished: () -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val parsed = parseWavHeader(wavBytes) ?: return@withContext false
        stopActivePlayback()

        val channelMask = if (parsed.channels == 2) {
            AudioFormat.CHANNEL_OUT_STEREO
        } else {
            AudioFormat.CHANNEL_OUT_MONO
        }
        val bytesPerSec = (parsed.sampleRate * parsed.channels * 2).coerceAtLeast(16000)
        val durationMs = ((parsed.pcmLength.toDouble() / bytesPerSec.toDouble()) * 1000.0)
            .roundToInt().toLong().coerceIn(350L, 25_000L)

        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                parsed.sampleRate,
                channelMask,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioAttrs = AudioAttributes.Builder()
                .setUsage(audioUsage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val audioFormat = AudioFormat.Builder()
                .setSampleRate(parsed.sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(channelMask)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(audioAttrs)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val clampedVolume = volume.coerceIn(0.05f, 1.0f)
            track.setVolume(clampedVolume)
            activeTrack = track
            onPlaybackStarted(durationMs + 220L)
            track.play()

            val chunkSize = 4096
            var pos = parsed.pcmOffset
            val end = parsed.pcmOffset + parsed.pcmLength
            while (pos < end && isActive && activeTrack === track) {
                val toWrite = (end - pos).coerceAtMost(chunkSize)
                val written = track.write(wavBytes, pos, toWrite)
                if (written <= 0) break
                pos += written
            }
            // Brief tail drain so the last syllable never clips
            if (isActive && activeTrack === track) {
                runCatching { Thread.sleep(110L) }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.e(TAG, "AudioTrack playback failed: ${e.message}", e)
            false
        } finally {
            if (activeTrack === track) {
                activeTrack = null
            }
            runCatching {
                track?.pause()
                track?.flush()
                track?.stop()
                track?.release()
            }
            onPlaybackFinished()
        }
    }

    fun stopActivePlayback() {
        val current = activeTrack
        activeTrack = null
        activePlaybackJob?.cancel()
        activePlaybackJob = null
        runCatching {
            current?.pause()
            current?.flush()
            current?.stop()
            current?.release()
        }
    }

    private fun trimCacheIfNeeded(dir: File?) {
        if (dir == null || !dir.exists()) return
        val files = dir.listFiles()?.filter { it.isFile && it.name.endsWith(".wav") } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_CACHE_BYTES) return
        val oldestFirst = files.sortedBy { it.lastModified() }
        for (file in oldestFirst) {
            if (total <= (MAX_CACHE_BYTES * 0.75).toLong()) break
            val len = file.length()
            if (file.delete()) {
                total -= len
            }
        }
    }
}
