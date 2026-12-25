package com.example.system

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.WorkoutAlarmActivity
import com.example.domain.AlarmSoundSource
import com.example.domain.CoachEmotionalMoment
import com.example.domain.CoachPersona
import com.example.domain.CoachPersonaCatalog
import com.example.domain.CoachVoiceGender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

data class ActiveAlarmPayload(
    val checkpointId: Int,
    val timeLabel: String,
    val title: String,
    val body: String,
    val snoozeMinutes: Int,
    val attemptNumber: Int = 1,
    val use24HourClock: Boolean = false,
    val requireConfirmDismiss: Boolean = true,
    val personaId: String = CoachPersona.MILITARY_DRILL.id
)

/**
 * Dedicated Foreground Service that turns scheduled workout alarms into an unmissable, motivating,
 * relentless wake-up experience:
 * - Plays looping loud alarm audio on Android's ALARM stream (AudioAttributes.USAGE_ALARM).
 * - Drives a continuous full-strength repeating vibration pattern until acted upon.
 * - Layers spoken motivational TTS Coach callouts every ~7.5 seconds (ducking the ringtone smoothly)
 *   so the alarm actively calls you out and gets you moving!
 * - If ignored for 90 seconds and Persistent Follow-Up is enabled, automatically schedules another
 *   escalating alarm 3 minutes later (up to 3 total attempts).
 * - Never fails silently: if background FGS launch is blocked on any OEM device, falls back directly
 *   to Android's FLAG_INSISTENT ALARM_FALLBACK_CHANNEL_ID notification.
 */
class WorkoutAlarmService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackToneJob: Job? = null
    private var voiceCoachJob: Job? = null
    private var autoStopJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: Any? = null
    private var alarmTts: TextToSpeech? = null
    @Volatile
    private var ttsReady: Boolean = false

    private val alarmAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_ALARM
        when (action) {
            ACTION_STOP_ALARM -> {
                stopRingingInternal()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_ALARM -> {
                val checkpointId = intent?.getIntExtra(
                    ApexNotificationScheduler.EXTRA_CHECKPOINT_ID,
                    ApexNotificationScheduler.ID_WORKOUT_TIME
                ) ?: ApexNotificationScheduler.ID_WORKOUT_TIME
                val timeLabel = intent?.getStringExtra(EXTRA_TIME_LABEL).orEmpty().ifBlank { "NOW" }
                val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Workout Alarm" }
                val body = intent?.getStringExtra(EXTRA_BODY).orEmpty().ifBlank {
                    "Time to train. Show up and start your first set."
                }
                val snoozeMinutes = (intent?.getIntExtra(EXTRA_SNOOZE_MINUTES, 10) ?: 10).coerceIn(5, 30)
                val toneUriString = intent?.getStringExtra(EXTRA_TONE_URI).orEmpty()
                val attemptNumber = (intent?.getIntExtra(EXTRA_ATTEMPT_NUMBER, 1) ?: 1)
                    .coerceIn(1, ApexNotificationScheduler.MAX_PERSISTENT_NAG_ATTEMPTS)
                val use24HourClock = intent?.getBooleanExtra(
                    EXTRA_USE_24_HOUR_CLOCK,
                    ApexNotificationScheduler.isUse24HourClockInPrefs(this)
                ) ?: false
                val requireConfirmDismiss = intent?.getBooleanExtra(
                    EXTRA_REQUIRE_CONFIRM_DISMISS,
                    ApexNotificationScheduler.isPersistentNagEnabledInPrefs(this)
                ) ?: true
                val persona = CoachPersona.fromId(
                    intent?.getStringExtra(EXTRA_PERSONA_ID)
                        ?: ApexNotificationScheduler.getCoachPersonaInPrefs(this).id
                )
                val voiceGender = CoachVoiceGender.fromId(
                    intent?.getStringExtra(EXTRA_VOICE_GENDER_ID)
                        ?: ApexNotificationScheduler.getCoachVoiceGenderInPrefs(this).id
                )
                val soundSource = AlarmSoundSource.fromId(
                    intent?.getStringExtra(EXTRA_SOUND_SOURCE_ID)
                        ?: ApexNotificationScheduler.getAlarmSoundSourceInPrefs(this).id
                )

                val payload = ActiveAlarmPayload(
                    checkpointId = checkpointId,
                    timeLabel = timeLabel,
                    title = title,
                    body = body,
                    snoozeMinutes = snoozeMinutes,
                    attemptNumber = attemptNumber,
                    use24HourClock = use24HourClock,
                    requireConfirmDismiss = requireConfirmDismiss,
                    personaId = persona.id
                )
                _activeAlarm.value = payload

                ApexNotificationScheduler.ensureNotificationChannel(this)
                acquireWakeLock()

                val notification = buildAlarmNotification(payload)
                var enteredForeground = false
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(
                            ALARM_NOTIFICATION_ID,
                            notification,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                        )
                    } else {
                        startForeground(ALARM_NOTIFICATION_ID, notification)
                    }
                    enteredForeground = true
                } catch (_: Throwable) {
                    try {
                        startForeground(ALARM_NOTIFICATION_ID, notification)
                        enteredForeground = true
                    } catch (_: Throwable) {
                    }
                }

                // Always post/update through NotificationManagerCompat right after startForeground so
                // Android SystemUI immediately surfaces the status bar icon & heads-up alarm banner
                // without waiting for any foreground-service deferral window.
                val canPostNotification = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                if (canPostNotification) {
                    try {
                        NotificationManagerCompat.from(this).notify(ALARM_NOTIFICATION_ID, notification)
                    } catch (_: SecurityException) {
                    }
                }

                startAlarmAudio(toneUriString, persona, soundSource)
                startContinuousVibration()
                startSpokenCoachCallouts(payload, persona, voiceGender)
                launchWakeUpActivityIfInteractive(payload)
                scheduleSafetyAutoStopAndPersistentNag(payload)
            }
        }
        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (wakeLock?.isHeld != true) {
                @Suppress("DEPRECATION")
                val wl = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "ApexCoach:WorkoutAlarmWakeLock"
                )
                wl.setReferenceCounted(false)
                wl.acquire(AUTO_STOP_TIMEOUT_MS + 15_000L)
                wakeLock = wl
            }
            // If the screen is currently off/locked, wake the display briefly so the full-screen
            // alarm reminder screen turns on immediately.
            if (!pm.isInteractive) {
                @Suppress("DEPRECATION")
                val screenLock = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "ApexCoach:WorkoutAlarmScreenWake"
                )
                screenLock.setReferenceCounted(false)
                screenLock.acquire(6_000L)
            }
        } catch (_: Throwable) {
        }
    }

    private fun requestAlarmAudioFocus() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(alarmAudioAttributes)
                    .setAcceptsDelayedFocusGain(false)
                    .setWillPauseWhenDucked(false)
                    .setOnAudioFocusChangeListener { }
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun abandonAlarmAudioFocus() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                (audioFocusRequest as? AudioFocusRequest)?.let { am.abandonAudioFocusRequest(it) }
            }
            audioFocusRequest = null
        } catch (_: Throwable) {
        }
    }

    private fun resolveAlarmUriCandidates(customUriString: String): List<Uri> {
        val candidates = mutableListOf<Uri>()
        if (customUriString.isNotBlank()) {
            runCatching { Uri.parse(customUriString) }.getOrNull()?.let { candidates.add(it) }
        }
        listOf(
            RingtoneManager.TYPE_ALARM,
            RingtoneManager.TYPE_RINGTONE,
            RingtoneManager.TYPE_NOTIFICATION
        ).forEach { type ->
            runCatching { RingtoneManager.getDefaultUri(type) }.getOrNull()?.let { uri ->
                if (uri !in candidates) candidates.add(uri)
            }
        }
        return candidates
    }

    private fun startAlarmAudio(
        customUriString: String,
        persona: CoachPersona,
        soundSource: AlarmSoundSource
    ) {
        stopAlarmAudio()
        requestAlarmAudioFocus()

        // 1. Clean Built-in Pulse (restrained bedside clock pulse, zero synthetic melodies)
        if (soundSource == AlarmSoundSource.PERSONA_SOUNDSCAPE) {
            CoachPersonaAudioEngine.startAlarmSoundscape(persona)
            return
        }

        // 2. Phone Ringtone or Any Device Audio File (MP3/M4A/WAV) via MediaPlayer on USAGE_ALARM
        val candidates = resolveAlarmUriCandidates(customUriString)
        for (uri in candidates) {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(alarmAudioAttributes)
                    setDataSource(applicationContext, uri)
                    isLooping = true
                    setVolume(1.0f, 1.0f)
                    prepare()
                    start()
                }
                mediaPlayer = mp
                return
            } catch (_: Throwable) {
                // Try next URI candidate
            }
        }

        // 3. Guaranteed fallback: synthesized Persona Soundscape (zero dead silence)
        CoachPersonaAudioEngine.startAlarmSoundscape(persona)
    }

    private fun startSpokenCoachCallouts(
        payload: ActiveAlarmPayload,
        persona: CoachPersona,
        voiceGender: CoachVoiceGender
    ) {
        voiceCoachJob?.cancel()
        val persistentOn = ApexNotificationScheduler.isPersistentNagEnabledInPrefs(this)
        if (!persistentOn) return

        val focus = ApexNotificationScheduler.getTodayFocusSnapshot(this)
        val userName = ApexNotificationScheduler.getUserFirstNameSnapshot(this)
        val callouts = CoachPersonaCatalog.alarmVoiceCallouts(
            persona = persona,
            attemptNumber = payload.attemptNumber,
            todayFocus = focus,
            userName = userName
        )

        try {
            alarmTts?.shutdown()
            ttsReady = false
            alarmTts = TextToSpeech(applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    runCatching {
                        alarmTts?.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        CoachPersonaAudioEngine.applyVoiceProfile(
                            tts = alarmTts,
                            persona = persona,
                            genderPref = voiceGender
                        )
                        ttsReady = true
                    }
                }
            }
        } catch (_: Throwable) {
            return
        }

        voiceCoachJob = serviceScope.launch {
            // Let the alarm ring naturally for 2.2 seconds before speaking
            delay(2_200L)
            var idx = 0
            while (isActive) {
                val line = callouts[idx % callouts.size]
                idx += 1

                val playedNeural = ExpressiveCoachVoiceEngine.speakExpressive(
                    context = applicationContext,
                    persona = persona,
                    gender = voiceGender,
                    moment = CoachEmotionalMoment.ALARM_WAKE,
                    text = line,
                    volume = 1.0f,
                    timeoutMs = 5_500L,
                    audioUsage = AudioAttributes.USAGE_ALARM,
                    onPlaybackStarted = {
                        CoachPersonaAudioEngine.setAlarmSoundscapeDucked(true)
                        runCatching { mediaPlayer?.setVolume(0.20f, 0.20f) }
                    },
                    onPlaybackFinished = {
                        CoachPersonaAudioEngine.setAlarmSoundscapeDucked(false)
                        runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
                    }
                )

                if (playedNeural) {
                    delay(4_600L)
                } else if (ttsReady) {
                    CoachPersonaAudioEngine.setAlarmSoundscapeDucked(true)
                    runCatching { mediaPlayer?.setVolume(0.20f, 0.20f) }
                    val params = Bundle().apply {
                        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
                        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                    }
                    runCatching {
                        CoachPersonaAudioEngine.speakWithNaturalPauses(
                            tts = alarmTts,
                            text = line,
                            queueMode = TextToSpeech.QUEUE_FLUSH,
                            params = params,
                            finalUtteranceId = "apex_alarm_hype_$idx"
                        )
                    }
                    delay(4_800L)
                    CoachPersonaAudioEngine.setAlarmSoundscapeDucked(false)
                    runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
                    delay(5_200L)
                } else {
                    delay(900L)
                }
            }
        }
    }

    private fun stopSpokenCoachCallouts() {
        voiceCoachJob?.cancel()
        voiceCoachJob = null
        ttsReady = false
        ExpressiveCoachVoiceEngine.stopActivePlayback()
        CoachPersonaAudioEngine.setAlarmSoundscapeDucked(false)
        runCatching {
            alarmTts?.stop()
            alarmTts?.shutdown()
        }
        alarmTts = null
    }

    private fun stopAlarmAudio() {
        CoachPersonaAudioEngine.stopAlarmSoundscape()
        fallbackToneJob?.cancel()
        fallbackToneJob = null
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        } catch (_: Throwable) {
        }
        mediaPlayer = null
        abandonAlarmAudioFocus()
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun startContinuousVibration() {
        try {
            val vibrator = getVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            // Strong repeating alarm pulse: buzz-buzz-LONG buzz, repeating indefinitely (repeat = 0)
            val pattern = longArrayOf(0L, 650L, 200L, 650L, 200L, 950L, 450L)
            val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val effect = VibrationEffect.createWaveform(pattern, amplitudes, 0)
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createWaveform(pattern, amplitudes, 0)
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, alarmAudioAttributes)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, 0)
            }
        } catch (_: Throwable) {
        }
    }

    private fun stopVibration() {
        runCatching { getVibrator()?.cancel() }
    }

    private fun launchWakeUpActivityIfInteractive(payload: ActiveAlarmPayload) {
        try {
            val intent = buildWakeUpActivityIntent(this, payload)
            startActivity(intent)
        } catch (_: Throwable) {
            // On Android 14+ background launch restrictions, fullScreenIntent in the alarm notification takes over cleanly
        }
    }

    private fun buildAlarmNotification(payload: ActiveAlarmPayload): Notification {
        val fullScreenIntent = buildWakeUpActivityIntent(this, payload)
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            ALARM_NOTIFICATION_ID,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Direct Activity PendingIntent (zero Android 12+ notification trampoline block!):
        // MainActivity immediately stops the ringing alarm and opens today's workout.
        val startWorkoutActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(WorkoutAlarmActivity.EXTRA_OPEN_WORKOUT_FROM_ALARM, true)
            putExtra(ApexNotificationScheduler.EXTRA_CHECKPOINT_ID, payload.checkpointId)
        }
        val startWorkoutPi = PendingIntent.getActivity(
            this,
            ALARM_NOTIFICATION_ID + 1,
            startWorkoutActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, ApexOperationReceiver::class.java).apply {
            action = ACTION_ALARM_SNOOZE
            putExtra(ApexNotificationScheduler.EXTRA_CHECKPOINT_ID, payload.checkpointId)
            putExtra(EXTRA_SNOOZE_MINUTES, payload.snoozeMinutes)
        }
        val snoozePi = PendingIntent.getBroadcast(
            this,
            ALARM_NOTIFICATION_ID + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, ApexOperationReceiver::class.java).apply {
            action = ACTION_ALARM_DISMISS
            putExtra(ApexNotificationScheduler.EXTRA_CHECKPOINT_ID, payload.checkpointId)
        }
        val dismissPi = PendingIntent.getBroadcast(
            this,
            ALARM_NOTIFICATION_ID + 3,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val attemptSuffix = if (payload.attemptNumber > 1) {
            " (Call ${payload.attemptNumber}/${ApexNotificationScheduler.MAX_PERSISTENT_NAG_ATTEMPTS})"
        } else {
            ""
        }

        return NotificationCompat.Builder(this, ApexNotificationScheduler.ALARM_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setSubText("ALARM RINGING • TAP TO OPEN")
            .setContentTitle("${payload.title}$attemptSuffix • ${payload.timeLabel}")
            .setContentText("${payload.body} Tap to open reminder screen.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
            .setTicker("${payload.title} — Alarm Ringing")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setColorized(true)
            .setColor(0xFFFF9F0A.toInt())
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setUsesChronometer(true)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, "Start Workout", startWorkoutPi)
            .addAction(0, "Snooze ${payload.snoozeMinutes}m", snoozePi)
            .addAction(0, "Stop", dismissPi)
            .build()
    }

    private fun scheduleSafetyAutoStopAndPersistentNag(payload: ActiveAlarmPayload) {
        autoStopJob?.cancel()
        autoStopJob = serviceScope.launch {
            delay(AUTO_STOP_TIMEOUT_MS)
            // User ignored the entire 90s ringing cycle! If Persistent Follow-Up is enabled,
            // automatically schedule another escalating call in 3 minutes (up to 3 total attempts).
            if (ApexNotificationScheduler.isPersistentNagEnabledInPrefs(this@WorkoutAlarmService) &&
                payload.attemptNumber < ApexNotificationScheduler.MAX_PERSISTENT_NAG_ATTEMPTS
            ) {
                ApexNotificationScheduler.schedulePersistentNagFollowUp(
                    context = this@WorkoutAlarmService,
                    checkpointId = payload.checkpointId,
                    nextAttemptNumber = payload.attemptNumber + 1
                )
            }
            stopRingingInternal()
            stopSelf()
        }
    }

    private fun stopRingingInternal() {
        autoStopJob?.cancel()
        autoStopJob = null
        stopSpokenCoachCallouts()
        stopAlarmAudio()
        stopVibration()
        _activeAlarm.value = null
        runCatching { NotificationManagerCompat.from(this).cancel(ALARM_NOTIFICATION_ID) }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Throwable) {
        }
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Throwable) {
        }
        wakeLock = null
    }

    override fun onDestroy() {
        stopRingingInternal()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ALARM_NOTIFICATION_ID = 4901
        const val ACTION_START_ALARM = "com.example.action.WORKOUT_ALARM_START_SERVICE"
        const val ACTION_STOP_ALARM = "com.example.action.WORKOUT_ALARM_STOP_SERVICE"
        const val ACTION_ALARM_DISMISS = "com.example.action.ALARM_DISMISS"
        const val ACTION_ALARM_SNOOZE = "com.example.action.ALARM_SNOOZE"
        const val ACTION_ALARM_START_WORKOUT = "com.example.action.ALARM_START_WORKOUT"

        const val EXTRA_TIME_LABEL = "extra_alarm_time_label"
        const val EXTRA_TITLE = "extra_alarm_title"
        const val EXTRA_BODY = "extra_alarm_body"
        const val EXTRA_SNOOZE_MINUTES = "extra_alarm_snooze_minutes"
        const val EXTRA_TONE_URI = "extra_alarm_tone_uri"
        const val EXTRA_ATTEMPT_NUMBER = "extra_alarm_attempt_number"
        const val EXTRA_USE_24_HOUR_CLOCK = "extra_alarm_use_24_hour_clock"
        const val EXTRA_REQUIRE_CONFIRM_DISMISS = "extra_alarm_require_confirm_dismiss"
        const val EXTRA_PERSONA_ID = "extra_alarm_persona_id"
        const val EXTRA_VOICE_GENDER_ID = "extra_alarm_voice_gender_id"
        const val EXTRA_SOUND_SOURCE_ID = "extra_alarm_sound_source_id"

        private const val AUTO_STOP_TIMEOUT_MS = 90_000L

        private val _activeAlarm = MutableStateFlow<ActiveAlarmPayload?>(null)
        val activeAlarm: StateFlow<ActiveAlarmPayload?> = _activeAlarm.asStateFlow()

        fun buildWakeUpActivityIntent(context: Context, payload: ActiveAlarmPayload): Intent {
            return Intent(context, WorkoutAlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(ApexNotificationScheduler.EXTRA_CHECKPOINT_ID, payload.checkpointId)
                putExtra(EXTRA_TIME_LABEL, payload.timeLabel)
                putExtra(EXTRA_TITLE, payload.title)
                putExtra(EXTRA_BODY, payload.body)
                putExtra(EXTRA_SNOOZE_MINUTES, payload.snoozeMinutes)
                putExtra(EXTRA_ATTEMPT_NUMBER, payload.attemptNumber)
                putExtra(EXTRA_USE_24_HOUR_CLOCK, payload.use24HourClock)
                putExtra(EXTRA_REQUIRE_CONFIRM_DISMISS, payload.requireConfirmDismiss)
                putExtra(EXTRA_PERSONA_ID, payload.personaId)
            }
        }

        fun startRinging(
            context: Context,
            checkpointId: Int,
            timeLabel: String,
            title: String,
            body: String,
            snoozeMinutes: Int,
            toneUriString: String,
            attemptNumber: Int = 1,
            use24HourClock: Boolean = false,
            requireConfirmDismiss: Boolean = true,
            persona: CoachPersona = CoachPersona.MILITARY_DRILL,
            voiceGender: CoachVoiceGender = CoachVoiceGender.AUTO,
            soundSource: AlarmSoundSource = AlarmSoundSource.PHONE_RINGTONE
        ): Boolean {
            val intent = Intent(context.applicationContext, WorkoutAlarmService::class.java).apply {
                action = ACTION_START_ALARM
                putExtra(ApexNotificationScheduler.EXTRA_CHECKPOINT_ID, checkpointId)
                putExtra(EXTRA_TIME_LABEL, timeLabel)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                putExtra(EXTRA_TONE_URI, toneUriString)
                putExtra(EXTRA_ATTEMPT_NUMBER, attemptNumber)
                putExtra(EXTRA_USE_24_HOUR_CLOCK, use24HourClock)
                putExtra(EXTRA_REQUIRE_CONFIRM_DISMISS, requireConfirmDismiss)
                putExtra(EXTRA_PERSONA_ID, persona.id)
                putExtra(EXTRA_VOICE_GENDER_ID, voiceGender.id)
                putExtra(EXTRA_SOUND_SOURCE_ID, soundSource.id)
            }
            val started = try {
                ContextCompat.startForegroundService(context.applicationContext, intent)
                true
            } catch (_: Throwable) {
                runCatching { context.applicationContext.startService(intent) }.isSuccess
            }

            if (!started) {
                return ApexNotificationScheduler.dispatchInsistentFallbackAlarm(
                    context = context.applicationContext,
                    checkpointId = checkpointId,
                    timeLabel = timeLabel,
                    title = title,
                    body = body,
                    snoozeMinutes = snoozeMinutes,
                    attemptNumber = attemptNumber,
                    use24HourClock = use24HourClock,
                    requireConfirmDismiss = requireConfirmDismiss
                )
            }
            return true
        }

        fun stopRinging(context: Context) {
            _activeAlarm.value = null
            CoachPersonaAudioEngine.stopAlarmSoundscape()
            runCatching {
                NotificationManagerCompat.from(context.applicationContext).cancel(ALARM_NOTIFICATION_ID)
            }
            val intent = Intent(context.applicationContext, WorkoutAlarmService::class.java).apply {
                action = ACTION_STOP_ALARM
            }
            runCatching { context.applicationContext.stopService(intent) }
        }
    }
}
