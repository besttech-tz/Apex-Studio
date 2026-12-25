package com.example.system

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.UtteranceProgressListener
import com.example.domain.CoachEmotionalMoment
import com.example.domain.CoachPersona
import com.example.domain.CoachPersonaCatalog
import com.example.domain.CoachVoiceGender
import com.example.domain.ExperienceLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TacticalSoundSettings(
    val isMuted: Boolean = false,
    val voiceGuideEnabled: Boolean = true,
    val coachTipsEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val voiceVolume: Float = 0.90f,
    val sfxVolume: Float = 0.85f
)

enum class VoicePlaybackState {
    IDLE,
    PREPARING,
    SPEAKING
}

/**
 * Hardware-level haptics, acoustic ticks, and Motivational Personal Trainer Voice Coach.
 * Coordinates seamlessly with both WorkoutMusicEngine and external music apps (Spotify / YouTube Music)
 * via Android AudioFocus (AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK) so external audio ducks gently and never pauses.
 */
object TacticalAudioHaptics {

    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _soundSettings = MutableStateFlow(TacticalSoundSettings())
    val soundSettings: StateFlow<TacticalSoundSettings> = _soundSettings.asStateFlow()

    private val _voicePlaybackState = MutableStateFlow(VoicePlaybackState.IDLE)
    val voicePlaybackState: StateFlow<VoicePlaybackState> = _voicePlaybackState.asStateFlow()

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    var isVibrationMuted: Boolean = false

    @Volatile
    var isVoiceCoachMuted: Boolean = false

    @Volatile
    private var isSpeakingUtterance: Boolean = false

    @Volatile
    private var latestUtteranceId: String = ""

    @Volatile
    private var activeSpeechJob: Job? = null

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { /* Transient ducking emitter only */ }

    private val coachAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    private var cachedAudioFocusRequest: Any? = null

    private fun rememberAppContext(context: Context?) {
        if (context != null && appContextRef == null) {
            appContextRef = context.applicationContext ?: context
        }
    }

    private fun requestTransientDuckFocus(context: Context?) {
        rememberAppContext(context)
        val ctx = context?.applicationContext ?: appContextRef ?: return
        try {
            val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = (cachedAudioFocusRequest as? AudioFocusRequest)
                    ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                        .setAudioAttributes(coachAudioAttributes)
                        .setAcceptsDelayedFocusGain(false)
                        .setWillPauseWhenDucked(false)
                        .setOnAudioFocusChangeListener(focusChangeListener)
                        .build()
                        .also { cachedAudioFocusRequest = it }
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonTransientDuckFocus(context: Context? = null) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        try {
            val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = cachedAudioFocusRequest as? AudioFocusRequest ?: return
                audioManager.abandonAudioFocusRequest(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(focusChangeListener)
            }
        } catch (_: Exception) {
        }
    }

    fun setMasterMuted(muted: Boolean) {
        isVoiceCoachMuted = muted
        _soundSettings.update { it.copy(isMuted = muted) }
        if (muted) {
            try {
                isSpeakingUtterance = false
                _voicePlaybackState.value = VoicePlaybackState.IDLE
                activeSpeechJob?.cancel()
                activeSpeechJob = null
                ExpressiveCoachVoiceEngine.stopActivePlayback()
                textToSpeech?.stop()
                abandonTransientDuckFocus()
                WorkoutMusicEngine.restoreFromVoiceDuck()
            } catch (_: Exception) {
            }
        }
    }

    fun setVoiceGuideEnabled(enabled: Boolean) {
        _soundSettings.update {
            it.copy(
                voiceGuideEnabled = enabled,
                isMuted = if (enabled) false else it.isMuted
            )
        }
        if (enabled) isVoiceCoachMuted = false
    }

    fun setCoachTipsEnabled(enabled: Boolean) {
        _soundSettings.update { it.copy(coachTipsEnabled = enabled) }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        _soundSettings.update {
            it.copy(
                soundEffectsEnabled = enabled,
                isMuted = if (enabled) false else it.isMuted
            )
        }
    }

    fun setVoiceVolume(volume: Float) {
        _soundSettings.update { it.copy(voiceVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setSfxVolume(volume: Float) {
        _soundSettings.update { it.copy(sfxVolume = volume.coerceIn(0f, 1f)) }
    }

    @Volatile
    private var cachedVibrator: Vibrator? = null

    @Volatile
    private var hasVibratorCached: Boolean? = null

    @Volatile
    private var lastAppliedSpeechRate: Float = -1f

    @Volatile
    var activeCoachPersona: CoachPersona = CoachPersona.MILITARY_DRILL

    @Volatile
    var activeCoachVoiceGender: CoachVoiceGender = CoachVoiceGender.AUTO

    @Volatile
    private var activeExperienceSpeedMultiplier: Float = 1.0f

    @Volatile
    private var lastAppliedVoiceProfileKey: String = ""

    private fun getVibrator(context: Context): Vibrator? {
        if (isVibrationMuted) return null
        cachedVibrator?.let { return it }
        return try {
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.applicationContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            cachedVibrator = resolved
            resolved
        } catch (_: Exception) {
            null
        }
    }

    private fun hasHardwareVibrator(vibrator: Vibrator): Boolean {
        hasVibratorCached?.let { return it }
        val result = runCatching { vibrator.hasVibrator() }.getOrDefault(false)
        hasVibratorCached = result
        return result
    }

    fun triggerClickPulse(context: Context) {
        if (isVibrationMuted) return
        val appCtx = context.applicationContext ?: context
        rememberAppContext(appCtx)
        audioScope.launch {
            val vibrator = getVibrator(appCtx) ?: return@launch
            try {
                if (!hasHardwareVibrator(vibrator)) return@launch
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(25L, 140))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(25L)
                }
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Gentle tactile pulse at the start of each guided rep so the user feels the rhythm in their hand/pocket.
     */
    fun triggerRepBeatPulse(context: Context) {
        rememberAppContext(context)
        val vibrator = getVibrator(context) ?: return
        try {
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(20L, 125))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(20L)
            }
        } catch (_: Exception) {
        }
    }

    /**
     * Crisp micro-tick at the midpoint turnaround of each rep (transitioning between down & drive up)
     * so the user feels the coach's directional cue even without looking at the screen.
     */
    fun triggerTurnaroundPulse(context: Context) {
        rememberAppContext(context)
        val vibrator = getVibrator(context) ?: return
        try {
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(14L, 90))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(14L)
            }
        } catch (_: Exception) {
        }
    }

    fun triggerSetLoggedPulse(context: Context) {
        rememberAppContext(context)
        val vibrator = getVibrator(context)
        try {
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 45L, 60L, 90L),
                            intArrayOf(0, 180, 0, 255),
                            -1
                        )
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0L, 45L, 60L, 90L), -1)
                }
            }
        } catch (_: Exception) {
        }
        // Pure tactile haptics on set log — zero synthetic bubble or ack beep sounds.
    }

    fun triggerCountdownTick(context: Context) {
        rememberAppContext(context)
        val vibrator = getVibrator(context)
        try {
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(18L, 110))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(18L)
                }
            }
        } catch (_: Exception) {
        }
        val cfg = _soundSettings.value
        if (!isVoiceCoachMuted && !cfg.isMuted && cfg.soundEffectsEnabled) {
            CoachPersonaAudioEngine.playSubtleMetronomeTick(
                volume = cfg.sfxVolume,
                doublePulse = false
            )
        }
    }

    /**
     * Triggered when the Rest Engine reaches 00:00.
     */
    fun triggerRestCompleteAlarm(context: Context) {
        rememberAppContext(context)
        val vibrator = getVibrator(context)
        try {
            if (vibrator?.hasVibrator() == true) {
                val pattern = longArrayOf(0L, 220L, 90L, 260L)
                val amplitudes = intArrayOf(0, 230, 0, 255)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, -1)
                }
            }
        } catch (_: Exception) {
        }

        val cfg = _soundSettings.value
        if (!isVoiceCoachMuted && !cfg.isMuted && cfg.soundEffectsEnabled) {
            CoachPersonaAudioEngine.playSubtleMetronomeTick(
                volume = cfg.sfxVolume,
                doublePulse = true
            )
        }
    }

    // =========================================================================
    // MOTIVATIONAL PERSONAL COACH VOICE ENGINE (Android TextToSpeech)
    // =========================================================================
    @Volatile
    private var textToSpeech: android.speech.tts.TextToSpeech? = null

    @Volatile
    private var isTtsInitialized = false

    fun initVoiceCoach(context: Context) {
        rememberAppContext(context)
        if (textToSpeech != null) return
        try {
            textToSpeech = android.speech.tts.TextToSpeech(context.applicationContext) { status ->
                if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                    try {
                        textToSpeech?.setAudioAttributes(coachAudioAttributes)
                        textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                isSpeakingUtterance = true
                                _voicePlaybackState.value = VoicePlaybackState.SPEAKING
                            }

                            override fun onDone(utteranceId: String?) {
                                if (utteranceId == null || utteranceId == latestUtteranceId) {
                                    isSpeakingUtterance = false
                                    _voicePlaybackState.value = VoicePlaybackState.IDLE
                                    abandonTransientDuckFocus()
                                    WorkoutMusicEngine.restoreFromVoiceDuck()
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                if (utteranceId == null || utteranceId == latestUtteranceId) {
                                    isSpeakingUtterance = false
                                    _voicePlaybackState.value = VoicePlaybackState.IDLE
                                    abandonTransientDuckFocus()
                                    WorkoutMusicEngine.restoreFromVoiceDuck()
                                }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                if (utteranceId == null || utteranceId == latestUtteranceId) {
                                    isSpeakingUtterance = false
                                    _voicePlaybackState.value = VoicePlaybackState.IDLE
                                    abandonTransientDuckFocus()
                                    WorkoutMusicEngine.restoreFromVoiceDuck()
                                }
                            }

                            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                                if (utteranceId == null || utteranceId == latestUtteranceId) {
                                    isSpeakingUtterance = false
                                    _voicePlaybackState.value = VoicePlaybackState.IDLE
                                    abandonTransientDuckFocus()
                                    WorkoutMusicEngine.restoreFromVoiceDuck()
                                }
                            }
                        })
                    } catch (_: Exception) {
                    }
                    CoachPersonaAudioEngine.applyVoiceProfile(
                        tts = textToSpeech,
                        persona = activeCoachPersona,
                        genderPref = activeCoachVoiceGender,
                        speedMultiplier = activeExperienceSpeedMultiplier
                    )
                    lastAppliedVoiceProfileKey = "${activeCoachPersona.id}_${activeCoachVoiceGender.id}_$activeExperienceSpeedMultiplier"
                    isTtsInitialized = true
                }
            }
            ExpressiveCoachVoiceEngine.prefetchCoreWorkoutCues(
                context = context.applicationContext ?: context,
                persona = activeCoachPersona,
                gender = activeCoachVoiceGender
            )
        } catch (_: Exception) {
        }
    }

    fun syncCoachPersonaProfile(persona: CoachPersona, gender: CoachVoiceGender) {
        val changed = (activeCoachPersona != persona || activeCoachVoiceGender != gender)
        activeCoachPersona = persona
        activeCoachVoiceGender = gender
        val nextKey = "${persona.id}_${gender.id}_$activeExperienceSpeedMultiplier"
        if (isTtsInitialized && nextKey != lastAppliedVoiceProfileKey) {
            lastAppliedVoiceProfileKey = nextKey
            audioScope.launch {
                CoachPersonaAudioEngine.applyVoiceProfile(
                    tts = textToSpeech,
                    persona = persona,
                    genderPref = gender,
                    speedMultiplier = activeExperienceSpeedMultiplier
                )
            }
        }
        if (changed) {
            appContextRef?.let { ctx ->
                ExpressiveCoachVoiceEngine.prefetchCoreWorkoutCues(
                    context = ctx,
                    persona = persona,
                    gender = gender
                )
            }
        }
    }

    fun syncCoachSpeechSpeed(experience: ExperienceLevel) {
        try {
            val multiplier = when (experience) {
                ExperienceLevel.NEW_BEGINNER -> 0.97f
                ExperienceLevel.BEGINNER_JOINT_SAFE -> 1.00f
                ExperienceLevel.INTERMEDIATE -> 1.04f
            }
            activeExperienceSpeedMultiplier = multiplier
            val nextKey = "${activeCoachPersona.id}_${activeCoachVoiceGender.id}_$multiplier"
            if (isTtsInitialized && (multiplier != lastAppliedSpeechRate || nextKey != lastAppliedVoiceProfileKey)) {
                lastAppliedSpeechRate = multiplier
                lastAppliedVoiceProfileKey = nextKey
                audioScope.launch {
                    CoachPersonaAudioEngine.applyVoiceProfile(
                        tts = textToSpeech,
                        persona = activeCoachPersona,
                        genderPref = activeCoachVoiceGender,
                        speedMultiplier = multiplier
                    )
                }
            }
        } catch (_: Exception) {
        }
    }

    /**
     * Live Settings / Onboarding preview: speaks a natural human sample coaching line using
     * expressive cached neural TTS (falling back smoothly to phrase-chunked local TTS offline).
     */
    fun previewCoachPersona(
        context: Context,
        persona: CoachPersona,
        gender: CoachVoiceGender,
        userName: String = ""
    ) {
        rememberAppContext(context)
        val appCtx = context.applicationContext ?: context
        if (textToSpeech == null) {
            initVoiceCoach(appCtx)
        }
        val sampleLine = CoachPersonaCatalog.onboardingPreviewLine(persona, userName)
        activeSpeechJob?.cancel()
        ExpressiveCoachVoiceEngine.stopActivePlayback()
        runCatching { textToSpeech?.stop() }

        activeSpeechJob = audioScope.launch {
            _voicePlaybackState.value = VoicePlaybackState.PREPARING
            val vol = _soundSettings.value.voiceVolume.coerceIn(0.65f, 1f)
            val playedNeural = try {
                ExpressiveCoachVoiceEngine.speakExpressive(
                    context = appCtx,
                    persona = persona,
                    gender = gender,
                    moment = CoachEmotionalMoment.PREVIEW,
                    text = sampleLine,
                    volume = vol,
                    timeoutMs = 15_000L,
                    onPlaybackStarted = { estMs ->
                        isSpeakingUtterance = true
                        _voicePlaybackState.value = VoicePlaybackState.SPEAKING
                        requestTransientDuckFocus(appCtx)
                        WorkoutMusicEngine.duckForVoice(estMs)
                    },
                    onPlaybackFinished = {
                        isSpeakingUtterance = false
                        _voicePlaybackState.value = VoicePlaybackState.IDLE
                        abandonTransientDuckFocus(appCtx)
                        WorkoutMusicEngine.restoreFromVoiceDuck()
                    }
                )
            } catch (_: TimeoutCancellationException) {
                false
            } catch (e: CancellationException) {
                _voicePlaybackState.value = VoicePlaybackState.IDLE
                throw e
            } catch (_: Throwable) {
                false
            }
            if (playedNeural) return@launch

            // Offline fallback: phrase-chunked local Android TTS with natural breath pauses
            var waitCount = 0
            while (!isTtsInitialized && waitCount < 18) {
                delay(100L)
                waitCount++
            }
            if (!isTtsInitialized) {
                _voicePlaybackState.value = VoicePlaybackState.IDLE
                return@launch
            }
            try {
                CoachPersonaAudioEngine.applyVoiceProfile(
                    tts = textToSpeech,
                    persona = persona,
                    genderPref = gender,
                    speedMultiplier = 1.0f
                )
                lastAppliedVoiceProfileKey = "${persona.id}_${gender.id}_preview"
                val utteranceId = "persona_preview_${System.nanoTime()}"
                latestUtteranceId = utteranceId
                isSpeakingUtterance = true
                _voicePlaybackState.value = VoicePlaybackState.SPEAKING
                requestTransientDuckFocus(appCtx)
                WorkoutMusicEngine.duckForVoice((sampleLine.length * 64L).coerceIn(1800L, 6500L))
                val params = Bundle().apply {
                    putFloat(android.speech.tts.TextToSpeech.Engine.KEY_PARAM_VOLUME, vol)
                }
                val result = CoachPersonaAudioEngine.speakWithNaturalPauses(
                    tts = textToSpeech,
                    text = sampleLine,
                    queueMode = android.speech.tts.TextToSpeech.QUEUE_FLUSH,
                    params = params,
                    finalUtteranceId = utteranceId
                )
                if (result == android.speech.tts.TextToSpeech.ERROR) {
                    isSpeakingUtterance = false
                    _voicePlaybackState.value = VoicePlaybackState.IDLE
                    abandonTransientDuckFocus(appCtx)
                    WorkoutMusicEngine.restoreFromVoiceDuck()
                }
            } catch (_: Exception) {
                isSpeakingUtterance = false
                _voicePlaybackState.value = VoicePlaybackState.IDLE
                abandonTransientDuckFocus(appCtx)
                WorkoutMusicEngine.restoreFromVoiceDuck()
            }
        }
    }

    fun speakTacticalCue(
        context: Context,
        text: String,
        queueMode: Int = android.speech.tts.TextToSpeech.QUEUE_FLUSH,
        duckDurationMs: Long = (text.length * 62L).coerceIn(700L, 3600L),
        moment: CoachEmotionalMoment = CoachEmotionalMoment.HALFWAY,
        neuralTimeoutMs: Long = 2_400L
    ) {
        rememberAppContext(context)
        val appCtx = context.applicationContext ?: context
        val cfg = _soundSettings.value
        if (isVoiceCoachMuted || cfg.isMuted || !cfg.voiceGuideEnabled) return
        if (text.isBlank()) return
        if (textToSpeech == null) {
            initVoiceCoach(appCtx)
        }

        val persona = activeCoachPersona
        val gender = activeCoachVoiceGender
        val vol = cfg.voiceVolume.coerceIn(0f, 1f)

        if (queueMode == android.speech.tts.TextToSpeech.QUEUE_FLUSH) {
            activeSpeechJob?.cancel()
            ExpressiveCoachVoiceEngine.stopActivePlayback()
            runCatching { textToSpeech?.stop() }
        }

        activeSpeechJob = audioScope.launch {
            val playedNeural = try {
                ExpressiveCoachVoiceEngine.speakExpressive(
                    context = appCtx,
                    persona = persona,
                    gender = gender,
                    moment = moment,
                    text = text,
                    volume = vol,
                    timeoutMs = neuralTimeoutMs,
                    onPlaybackStarted = { estMs ->
                        isSpeakingUtterance = true
                        _voicePlaybackState.value = VoicePlaybackState.SPEAKING
                        requestTransientDuckFocus(appCtx)
                        WorkoutMusicEngine.duckForVoice(estMs)
                    },
                    onPlaybackFinished = {
                        isSpeakingUtterance = false
                        _voicePlaybackState.value = VoicePlaybackState.IDLE
                        abandonTransientDuckFocus(appCtx)
                        WorkoutMusicEngine.restoreFromVoiceDuck()
                    }
                )
            } catch (_: TimeoutCancellationException) {
                false
            } catch (e: CancellationException) {
                _voicePlaybackState.value = VoicePlaybackState.IDLE
                throw e
            } catch (_: Throwable) {
                false
            }
            if (playedNeural) return@launch

            // Seamless offline/tight-timeout fallback: phrase-chunked local Android TTS
            WorkoutMusicEngine.duckForVoice(duckDurationMs)
            try {
                if (isTtsInitialized) {
                    val utteranceId = "coach_cue_${System.nanoTime()}"
                    latestUtteranceId = utteranceId
                    isSpeakingUtterance = true
                    _voicePlaybackState.value = VoicePlaybackState.SPEAKING
                    requestTransientDuckFocus(appCtx)
                    val params = Bundle().apply {
                        putFloat(android.speech.tts.TextToSpeech.Engine.KEY_PARAM_VOLUME, vol)
                    }
                    val result = CoachPersonaAudioEngine.speakWithNaturalPauses(
                        tts = textToSpeech,
                        text = text,
                        queueMode = queueMode,
                        params = params,
                        finalUtteranceId = utteranceId
                    )
                    if (result == android.speech.tts.TextToSpeech.ERROR) {
                        isSpeakingUtterance = false
                        _voicePlaybackState.value = VoicePlaybackState.IDLE
                        abandonTransientDuckFocus(appCtx)
                        WorkoutMusicEngine.restoreFromVoiceDuck()
                    }
                }
            } catch (_: Exception) {
                isSpeakingUtterance = false
                _voicePlaybackState.value = VoicePlaybackState.IDLE
                abandonTransientDuckFocus(appCtx)
                WorkoutMusicEngine.restoreFromVoiceDuck()
            }
        }
    }

    /**
     * Spoken during the "READY TO GO!" screen so the user hears the exact exercise & duration/reps
     * while watching the human coach demonstrate.
     */
    fun triggerGetReadyLeadInVoice(
        context: Context,
        setNumber: Int,
        exerciseName: String,
        isTimed: Boolean,
        targetCount: Int,
        experience: ExperienceLevel,
        setupTip: String = "",
        isFirstInSession: Boolean = false
    ) {
        syncCoachSpeechSpeed(experience)
        val amountPhrase = if (isTimed) "$targetCount seconds" else "$targetCount reps"
        val text = CoachPersonaCatalog.workoutLeadInLine(
            persona = activeCoachPersona,
            setNumber = setNumber,
            exerciseName = exerciseName,
            amountPhrase = amountPhrase,
            isFirstInSession = isFirstInSession
        )
        speakTacticalCue(
            context = context,
            text = text,
            duckDurationMs = 2800L,
            moment = CoachEmotionalMoment.LEAD_IN,
            neuralTimeoutMs = 4_500L
        )
    }

    /**
     * Spoken right when transitioning into the active exercise.
     */
    fun triggerActiveExerciseKickoffVoice(
        context: Context,
        exerciseName: String,
        isTimed: Boolean,
        targetCount: Int
    ) {
        val text = CoachPersonaCatalog.kickoffGoLine(
            persona = activeCoachPersona,
            exerciseName = exerciseName,
            isTimed = isTimed,
            targetCount = targetCount
        )
        speakTacticalCue(
            context = context,
            text = text,
            duckDurationMs = if (isTimed) 2100L else 600L,
            moment = CoachEmotionalMoment.KICKOFF,
            neuralTimeoutMs = if (isTimed) 2_600L else 1_200L
        )
    }

    /**
     * Spoken ~5 seconds into a timed exercise (just like a live studio trainer coaching breathing & form).
     */
    fun triggerLiveFormAndBreathingVoice(
        context: Context,
        spokenTip: String
    ) {
        if (!_soundSettings.value.coachTipsEnabled) return
        if (spokenTip.isBlank()) return
        speakTacticalCue(
            context = context,
            text = spokenTip,
            duckDurationMs = (spokenTip.length * 58L).coerceIn(1600L, 3400L),
            moment = CoachEmotionalMoment.HALFWAY,
            neuralTimeoutMs = 2_800L
        )
    }

    /**
     * Live rep-by-rep personal trainer voice counting synced with movement tempo.
     */
    fun triggerGuidedRepCountVoice(
        context: Context,
        repNumber: Int,
        totalReps: Int,
        driveCue: String = ""
    ) {
        val halfway = (totalReps / 2).coerceAtLeast(4)
        val phrase = when {
            repNumber == 1 -> "One"
            repNumber == 2 -> "Two"
            repNumber == 3 && totalReps >= 7 -> "Three — nice pace."
            repNumber == totalReps -> "$repNumber!"
            totalReps >= 6 && repNumber == halfway -> "$repNumber — halfway."
            totalReps >= 5 && repNumber == totalReps - 1 -> "$repNumber — one more!"
            else -> "$repNumber"
        }
        val duckMs = if (phrase.length <= 5) 550L else 1200L
        speakTacticalCue(
            context = context,
            text = phrase,
            duckDurationMs = duckMs,
            moment = CoachEmotionalMoment.REP_COUNT,
            neuralTimeoutMs = 900L
        )
    }

    /**
     * Live encouragement & countdown for timed holds / cardio exercises.
     */
    fun triggerGuidedTimedMilestoneVoice(context: Context, remainingSec: Int, totalSec: Int) {
        when {
            remainingSec == totalSec / 2 && totalSec >= 24 ->
                speakTacticalCue(
                    context = context,
                    text = CoachPersonaCatalog.halfwayMilestoneLine(activeCoachPersona),
                    duckDurationMs = 2200L,
                    moment = CoachEmotionalMoment.HALFWAY,
                    neuralTimeoutMs = 2_000L
                )
            remainingSec == 10 && totalSec >= 22 ->
                speakTacticalCue(
                    context = context,
                    text = CoachPersonaCatalog.tenSecondsLeftLine(activeCoachPersona),
                    duckDurationMs = 2200L,
                    moment = CoachEmotionalMoment.FINAL_PUSH,
                    neuralTimeoutMs = 2_000L
                )
            remainingSec in 1..3 ->
                triggerCountdownVoice(context, remainingSec)
        }
    }

    fun triggerWorkoutStartVoice(context: Context, exerciseName: String) {
        val line = CoachPersonaCatalog.workoutLeadInLine(
            persona = activeCoachPersona,
            setNumber = 1,
            exerciseName = exerciseName,
            amountPhrase = "Set 1",
            isFirstInSession = true
        )
        speakTacticalCue(
            context = context,
            text = "$line Ready in 3... 2... 1.",
            moment = CoachEmotionalMoment.LEAD_IN,
            neuralTimeoutMs = 4_200L
        )
    }

    fun triggerSetCompletedVoice(context: Context, setNumber: Int, nextLabel: String, restSeconds: Int = 60) {
        speakTacticalCue(
            context = context,
            text = CoachPersonaCatalog.setCompletedLine(
                persona = activeCoachPersona,
                setNumber = setNumber,
                nextLabel = nextLabel,
                restSeconds = restSeconds
            ),
            duckDurationMs = 3400L,
            moment = CoachEmotionalMoment.SET_DONE,
            neuralTimeoutMs = 4_500L
        )
    }

    /**
     * Spoken during rest to keep the user relaxed and ready for the next exercise.
     */
    fun triggerRestNextExerciseReminderVoice(
        context: Context,
        remainingSec: Int,
        nextExerciseName: String
    ) {
        if (remainingSec == 30 || remainingSec == 15) {
            speakTacticalCue(
                context = context,
                text = CoachPersonaCatalog.restReminderLine(
                    persona = activeCoachPersona,
                    remainingSec = remainingSec,
                    nextExerciseName = nextExerciseName
                ),
                duckDurationMs = 2800L,
                moment = CoachEmotionalMoment.REST_REMINDER,
                neuralTimeoutMs = 3_600L
            )
        }
    }

    fun triggerCountdownVoice(context: Context, number: Int) {
        val word = when (number) {
            3 -> "Three"
            2 -> "Two"
            1 -> "One"
            0 -> CoachPersonaCatalog.kickoffGoLine(activeCoachPersona, "", isTimed = false, targetCount = 0)
            else -> "$number"
        }
        speakTacticalCue(
            context = context,
            text = word,
            duckDurationMs = 700L,
            moment = if (number == 0) CoachEmotionalMoment.KICKOFF else CoachEmotionalMoment.REP_COUNT,
            neuralTimeoutMs = 750L
        )
    }

    fun triggerRestCompleteVoice(context: Context, nextExercise: String) {
        speakTacticalCue(
            context = context,
            text = CoachPersonaCatalog.restCompleteLine(activeCoachPersona, nextExercise),
            duckDurationMs = 2500L,
            moment = CoachEmotionalMoment.REST_DONE,
            neuralTimeoutMs = 3_200L
        )
    }

    fun triggerSetStartVoice(context: Context, setNumber: Int, exerciseName: String, isTimed: Boolean, targetCount: Int) {
        val targetPhrase = if (isTimed) "$targetCount seconds" else "$targetCount reps"
        val lead = CoachPersonaCatalog.workoutLeadInLine(
            persona = activeCoachPersona,
            setNumber = setNumber,
            exerciseName = exerciseName,
            amountPhrase = targetPhrase,
            isFirstInSession = false
        )
        speakTacticalCue(
            context = context,
            text = lead,
            moment = CoachEmotionalMoment.LEAD_IN,
            neuralTimeoutMs = 3_800L
        )
    }

    fun triggerMidSetFormVoice(context: Context, shortCue: String) {
        val half = CoachPersonaCatalog.halfwayMilestoneLine(activeCoachPersona)
        speakTacticalCue(
            context = context,
            text = "$half $shortCue.",
            moment = CoachEmotionalMoment.HALFWAY,
            neuralTimeoutMs = 2_400L
        )
    }

    fun triggerFinalRepsVoice(context: Context) {
        speakTacticalCue(
            context = context,
            text = CoachPersonaCatalog.finalRepsLine(activeCoachPersona),
            duckDurationMs = 2300L,
            moment = CoachEmotionalMoment.FINAL_PUSH,
            neuralTimeoutMs = 2_200L
        )
    }

    fun triggerReadyToGoVoice(context: Context, exerciseName: String, prepSeconds: Int) {
        speakTacticalCue(
            context = context,
            text = "Get ready — $prepSeconds seconds to set up for $exerciseName.",
            moment = CoachEmotionalMoment.LEAD_IN,
            neuralTimeoutMs = 3_500L
        )
    }

    fun triggerRemainingSecondsVoice(context: Context, remainingSec: Int) {
        speakTacticalCue(
            context = context,
            text = "$remainingSec seconds left — stay steady.",
            moment = CoachEmotionalMoment.FINAL_PUSH,
            neuralTimeoutMs = 2_000L
        )
    }

    fun triggerCravingDefeatedVoice(context: Context) {
        speakTacticalCue(
            context = context,
            text = "Good call — craving logged and you stayed right on track.",
            moment = CoachEmotionalMoment.SET_DONE,
            neuralTimeoutMs = 4_500L
        )
    }

    fun triggerTargetRepsCompleteVoice(context: Context) {
        speakTacticalCue(
            context = context,
            text = CoachPersonaCatalog.targetRepsCompleteLine(activeCoachPersona),
            duckDurationMs = 2400L,
            moment = CoachEmotionalMoment.SET_DONE,
            neuralTimeoutMs = 3_200L
        )
    }

    fun triggerPrCelebrationVoice(
        context: Context,
        exerciseName: String,
        newBestLabel: String,
        userName: String = ""
    ) {
        rememberAppContext(context)
        val vibrator = getVibrator(context)
        try {
            if (vibrator?.hasVibrator() == true) {
                val pattern = longArrayOf(0L, 65L, 55L, 85L, 55L, 140L)
                val amplitudes = intArrayOf(0, 200, 0, 230, 0, 255)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, -1)
                }
            }
        } catch (_: Exception) {
        }
        val line = CoachPersonaCatalog.prCelebrationLine(
            persona = activeCoachPersona,
            exerciseName = exerciseName,
            newBestLabel = newBestLabel,
            userName = userName
        )
        speakTacticalCue(
            context = context,
            text = line,
            duckDurationMs = 4200L,
            moment = CoachEmotionalMoment.PR_CELEBRATION,
            neuralTimeoutMs = 7_500L
        )
    }

    fun stopActiveSessionAudio() {
        val hadActive = isSpeakingUtterance || activeSpeechJob != null || _voicePlaybackState.value != VoicePlaybackState.IDLE
        if (!hadActive) return
        isSpeakingUtterance = false
        _voicePlaybackState.value = VoicePlaybackState.IDLE
        activeSpeechJob?.cancel()
        activeSpeechJob = null
        audioScope.launch {
            try {
                ExpressiveCoachVoiceEngine.stopActivePlayback()
                textToSpeech?.stop()
                abandonTransientDuckFocus()
                WorkoutMusicEngine.restoreFromVoiceDuck()
            } catch (_: Exception) {
            }
        }
    }

    fun releaseVoiceCoach() {
        try {
            isSpeakingUtterance = false
            _voicePlaybackState.value = VoicePlaybackState.IDLE
            lastAppliedSpeechRate = -1f
            activeSpeechJob?.cancel()
            activeSpeechJob = null
            ExpressiveCoachVoiceEngine.stopActivePlayback()
            textToSpeech?.stop()
            textToSpeech?.shutdown()
            textToSpeech = null
            isTtsInitialized = false
            abandonTransientDuckFocus()
            WorkoutMusicEngine.restoreFromVoiceDuck()
        } catch (_: Exception) {
        }
    }
}
