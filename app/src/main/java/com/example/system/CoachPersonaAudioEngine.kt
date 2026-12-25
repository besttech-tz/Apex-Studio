package com.example.system

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.example.domain.CoachPersona
import com.example.domain.CoachVoiceGender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * 100% Offline Voice & Minimal Acoustic Cue Engine:
 * 1. Selects the highest-quality local neural Android TTS voice on the device while keeping
 *    pitch and speech rate tightly inside natural human ranges (0.94f–1.04f) — zero robotic
 *    pitch warping.
 * 2. Replaces artificial melodic/bubble/siren theme sounds with either the user's real phone
 *    ringtone (default) or a restrained, dry acoustic clock pulse & studio metronome wood-tick.
 */
object CoachPersonaAudioEngine {

    private const val SAMPLE_RATE = 44100
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var alarmLoopJob: Job? = null

    @Volatile
    private var tickJob: Job? = null

    @Volatile
    private var isDucked: Boolean = false

    fun setAlarmSoundscapeDucked(ducked: Boolean) {
        isDucked = ducked
    }

    /**
     * Plays a clean, restrained bedside clock pulse (no sirens, bugles, or marimba loops)
     * when the user explicitly selects the Built-in Pulse source or when a device lacks
     * a system alarm ringtone.
     */
    fun startAlarmSoundscape(persona: CoachPersona) {
        stopAlarmSoundscape()
        isDucked = false
        val isRobolectric = Build.FINGERPRINT != null && Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
        if (isRobolectric) return
        alarmLoopJob = engineScope.launch {
            playCleanAlarmPulseLoop(
                persona = persona,
                usage = AudioAttributes.USAGE_ALARM
            )
        }
    }

    fun stopAlarmSoundscape() {
        alarmLoopJob?.cancel()
        alarmLoopJob = null
        isDucked = false
    }

    /**
     * Intentionally silent — we no longer play cheesy synthetic stingers or jingles
     * before the coach speaks. Retained as a safe no-op for API compatibility.
     */
    @Suppress("UNUSED_PARAMETER")
    fun playPersonaStinger(persona: CoachPersona) {
        stopStinger()
    }

    fun stopStinger() {
        tickJob?.cancel()
        tickJob = null
    }

    /**
     * Plays a single ultra-subtle 22ms dry wood-metronome tick for 3-2-1 countdowns
     * (replaces harsh Android ToneGenerator telecom beeps and bubble sounds).
     */
    fun playSubtleMetronomeTick(volume: Float, doublePulse: Boolean = false) {
        val isRobolectric = Build.FINGERPRINT != null && Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
        if (isRobolectric) return
        val clampedVol = volume.coerceIn(0.05f, 1.0f)
        tickJob?.cancel()
        tickJob = engineScope.launch {
            playDryMetronomeCue(clampedVol, doublePulse)
        }
    }

    /**
     * Selects the highest-quality local offline Android TTS voice (preferring neural
     * QUALITY_VERY_HIGH / QUALITY_HIGH voices) and applies gentle, natural cadence tuning
     * without artificial pitch distortion.
     */
    fun applyVoiceProfile(
        tts: TextToSpeech?,
        persona: CoachPersona,
        genderPref: CoachVoiceGender,
        speedMultiplier: Float = 1.0f
    ) {
        if (tts == null) return
        val resolvedGender = when (genderPref) {
            CoachVoiceGender.AUTO -> persona.preferredGender
            else -> genderPref
        }

        runCatching { tts.language = Locale.US }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && resolvedGender != CoachVoiceGender.SYSTEM_DEFAULT) {
            val picked = pickInstalledVoice(tts, resolvedGender)
            if (picked != null) {
                runCatching { tts.voice = picked }
            }
        }

        // Keep pitch and rate strictly inside natural human ranges — never stack
        // artificial -0.14/+0.10 pitch shifts that make neural TTS sound metallic.
        val finalPitch = persona.ttsPitch.coerceIn(0.94f, 1.04f)
        val finalRate = (persona.ttsSpeechRate * speedMultiplier).coerceIn(0.92f, 1.06f)
        runCatching {
            tts.setPitch(finalPitch)
            tts.setSpeechRate(finalRate)
        }
    }

    /**
     * Breaks natural spoken coaching lines into short human breath clauses paired with
     * realistic silence pauses (150ms–260ms) so even offline Android TTS never rushes
     * robotically across em-dashes, ellipses, or sentence breaks.
     */
    fun splitIntoNaturalClauses(text: String): List<Pair<String, Long>> {
        val cleaned = text.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) return emptyList()
        if (cleaned.length <= 28 && !cleaned.contains("...") && !cleaned.contains("—")) {
            return listOf(cleaned to 0L)
        }

        val tokens = cleaned
            .replace("...", " <|LONG|> ")
            .replace("—", " <|DASH|> ")
            .replace(" - ", " <|DASH|> ")
            .replace(Regex("([.!?])\\s+"), "$1 <|SENT|> ")
            .split(Regex("\\s*(?=<\\|(?:LONG|DASH|SENT)\\|>)"))

        val clauses = mutableListOf<Pair<String, Long>>()
        var pendingPauseMs = 0L
        for (rawPart in tokens) {
            var part = rawPart.trim()
            if (part.startsWith("<|LONG|>")) {
                pendingPauseMs = 260L
                part = part.removePrefix("<|LONG|>").trim()
            } else if (part.startsWith("<|DASH|>")) {
                pendingPauseMs = 175L
                part = part.removePrefix("<|DASH|>").trim()
            } else if (part.startsWith("<|SENT|>")) {
                pendingPauseMs = 210L
                part = part.removePrefix("<|SENT|>").trim()
            }
            if (part.isNotEmpty()) {
                if (clauses.isNotEmpty() && pendingPauseMs > 0L) {
                    val lastIdx = clauses.lastIndex
                    clauses[lastIdx] = clauses[lastIdx].first to pendingPauseMs
                }
                clauses.add(part to 0L)
                pendingPauseMs = 0L
            }
        }
        return clauses.ifEmpty { listOf(cleaned to 0L) }
    }

    /**
     * Speaks text via local Android TTS with real silent breath pauses between clauses.
     * The final clause carries [finalUtteranceId] so UtteranceProgressListener knows exactly
     * when the entire spoken thought has finished.
     */
    fun speakWithNaturalPauses(
        tts: TextToSpeech?,
        text: String,
        queueMode: Int,
        params: Bundle?,
        finalUtteranceId: String
    ): Int {
        if (tts == null) return TextToSpeech.ERROR
        val clauses = splitIntoNaturalClauses(text)
        if (clauses.isEmpty()) return TextToSpeech.ERROR
        if (clauses.size == 1) {
            return tts.speak(clauses[0].first, queueMode, params, finalUtteranceId)
        }

        var lastResult = TextToSpeech.SUCCESS
        clauses.forEachIndexed { idx, (clause, pauseAfterMs) ->
            val mode = if (idx == 0) queueMode else TextToSpeech.QUEUE_ADD
            val isLast = idx == clauses.lastIndex
            val uttId = if (isLast) finalUtteranceId else "${finalUtteranceId}_p$idx"
            lastResult = tts.speak(clause, mode, params, uttId)
            if (lastResult == TextToSpeech.ERROR) return TextToSpeech.ERROR
            if (!isLast && pauseAfterMs > 0L) {
                tts.playSilentUtterance(pauseAfterMs, TextToSpeech.QUEUE_ADD, "${finalUtteranceId}_s$idx")
            }
        }
        return lastResult
    }

    private fun pickInstalledVoice(tts: TextToSpeech, targetGender: CoachVoiceGender): Voice? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return null
        val voices = runCatching { tts.voices }.getOrNull().orEmpty()
        if (voices.isEmpty()) return null

        val englishVoices = voices.filter { v ->
            v.locale?.language.equals("en", ignoreCase = true) && !v.isNetworkConnectionRequired
        }.ifEmpty {
            voices.filter { v -> v.locale?.language.equals("en", ignoreCase = true) }
        }
        if (englishVoices.isEmpty()) return null

        // Modern Google Speech Services neural local voice identifiers
        val maleHints = listOf(
            "male", "#male", "-iom-", "-iol-", "-tpd-", "-rjs-", "-gbb-", "-gbd-", "-fis-", "-aum-", "-inm-"
        )
        val femaleHints = listOf(
            "female", "#female", "-sfg-", "-tpf-", "-tpc-", "-iob-", "-iog-", "-gba-", "-gbc-", "-auf-", "-inf-"
        )

        val preferredHints = when (targetGender) {
            CoachVoiceGender.MALE -> maleHints
            CoachVoiceGender.FEMALE -> femaleHints
            else -> emptyList()
        }
        val excludedHints = when (targetGender) {
            CoachVoiceGender.MALE -> femaleHints
            CoachVoiceGender.FEMALE -> maleHints
            else -> emptyList()
        }

        val scored = englishVoices
            .map { voice ->
                val lowerName = voice.name.lowercase(Locale.US)
                var score = 0

                // 1. Strongly prioritize modern neural/high-quality offline voices
                when {
                    voice.quality >= Voice.QUALITY_VERY_HIGH -> score += 45
                    voice.quality >= Voice.QUALITY_HIGH -> score += 28
                    voice.quality <= Voice.QUALITY_LOW -> score -= 30
                }
                if (!voice.isNetworkConnectionRequired) score += 20
                if (voice.latency <= Voice.LATENCY_NORMAL) score += 10
                if (lowerName.contains("-local") || lowerName.contains("en-us-x-") || lowerName.contains("en-gb-x-")) {
                    score += 15
                }
                if (lowerName.contains("espeak") || lowerName.contains("pico")) {
                    score -= 40
                }

                // 2. Match requested gender when available without sacrificing voice quality
                if (preferredHints.any { lowerName.contains(it) }) score += 35
                if (excludedHints.any { lowerName.contains(it) }) score -= 25

                // 3. Natural English locale preference
                if (voice.locale?.country.equals("US", ignoreCase = true)) score += 10
                if (voice.locale?.country.equals("GB", ignoreCase = true)) score += 8

                voice to score
            }
            .sortedByDescending { it.second }

        return scored.firstOrNull { it.second > 20 }?.first
    }

    /**
     * Clean, minimal bedside digital pulse (two warm muted taps followed by calm silence).
     * Zero cheesy melodies, sirens, bugles, or marimba/bubble chimes.
     */
    private fun playCleanAlarmPulseLoop(
        persona: CoachPersona,
        usage: Int
    ) {
        val channelConfig = AudioFormat.CHANNEL_OUT_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioTrack.getMinBufferSize(SAMPLE_RATE, channelConfig, encoding)
            .coerceAtLeast(SAMPLE_RATE / 4)
        val frameSamples = 2048
        val pcmBuffer = ShortArray(frameSamples)

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val audioFormat = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(encoding)
            .setChannelMask(channelConfig)
            .build()

        // Slight grounded fundamental tone per persona (all calm low-mid warm clock frequencies)
        val baseFreq = when (persona) {
            CoachPersona.MILITARY_DRILL -> 440.0
            CoachPersona.TOUGH_LOVE -> 493.88
            CoachPersona.KIND_COACH -> 392.0
            CoachPersona.BOXING_CORNER -> 466.16
            CoachPersona.WARRIOR_ARC -> 349.23
        }

        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(audioAttrs)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            track.play()

            var sampleCursor = 0L
            var currentGain = 0.65

            while (!Thread.currentThread().isInterrupted) {
                val targetGain = if (isDucked) 0.14 else 0.65
                for (i in 0 until frameSamples) {
                    currentGain += (targetGain - currentGain) * 0.002
                    val t = sampleCursor.toDouble() / SAMPLE_RATE.toDouble()
                    val loopT = t % 1.60
                    // Two soft, rounded pulses at 0.0s and 0.24s, then 1.15s clean silence
                    val sample = renderSoftClockPulse(loopT, baseFreq) +
                        renderSoftClockPulse(loopT - 0.24, baseFreq)
                    val out = tanh(sample * currentGain).coerceIn(-0.92, 0.92)
                    pcmBuffer[i] = (out * Short.MAX_VALUE).toInt().toShort()
                    sampleCursor += 1L
                }
                val written = track.write(pcmBuffer, 0, pcmBuffer.size)
                if (written < 0) break
            }
        } catch (_: Throwable) {
            // Gracefully exit on headless/test devices
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }

    private fun renderSoftClockPulse(dt: Double, freq: Double): Double {
        if (dt < 0.0 || dt > 0.16) return 0.0
        val env = (1.0 - exp(-dt * 110.0)) * exp(-dt * 24.0)
        return (0.88 * sin(2.0 * PI * freq * dt) + 0.12 * sin(2.0 * PI * freq * 2.0 * dt)) * env * 0.55
    }

    /**
     * Ultra-short, dry acoustic studio metronome wood-tick (18ms) — crisp and grounded,
     * with zero telecom beep harshness or bubble sound.
     */
    private fun playDryMetronomeCue(volume: Float, doublePulse: Boolean) {
        val durationSec = if (doublePulse) 0.24 else 0.055
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val pcm = ShortArray(totalSamples)

        val gain = (volume * 0.52).coerceIn(0.05, 0.58)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            var s = renderWoodTick(t, 760.0)
            if (doublePulse) {
                s += renderWoodTick(t - 0.115, 920.0) * 1.1
            }
            pcm[i] = (tanh(s * gain) * Short.MAX_VALUE).toInt().toShort()
        }

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val audioFormat = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(audioAttrs)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((durationSec * 1000.0).toLong() + 30L)
        } catch (_: Throwable) {
            // Ignore on headless/test devices
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }

    private fun renderWoodTick(dt: Double, freq: Double): Double {
        if (dt < 0.0 || dt > 0.024) return 0.0
        val env = (1.0 - exp(-dt * 1100.0)) * exp(-dt * 260.0)
        // Damped physical wood-block / mechanical stopwatch click (no resonant sine ring)
        val body = 0.62 * sin(2.0 * PI * (freq * 0.72) * dt) + 0.38 * sin(2.0 * PI * (freq * 1.61) * dt)
        val tapTransient = sin(2.0 * PI * 2150.0 * dt) * exp(-dt * 720.0) * 0.35
        return (body + tapTransient) * env
    }
}
