package com.example.system

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.WorkoutAlarmActivity
import com.example.domain.AlarmSoundSource
import com.example.domain.CoachPersona
import com.example.domain.CoachPersonaCatalog
import com.example.domain.CoachVoiceGender
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

data class OperationalCheckpoint(
    val id: Int,
    val code: String,
    val timeLabel: String,
    val hourOfDay: Int,
    val minute: Int,
    val title: String,
    val body: String,
    val enabled: Boolean = true
)

/**
 * Reliable, user-controlled Workout Alarm & Daily Reminder Scheduler:
 * - Only the Main Workout Alarm (ID_WORKOUT_TIME) is enabled by default; Morning & Evening check-ins
 *   default to OFF so setting a night alarm never rings unexpectedly in the morning.
 * - Uses AlarmManager.setAlarmClock(...) with USE_EXACT_ALARM / SCHEDULE_EXACT_ALARM so background
 *   alarms wake Android out of Doze on the exact minute even when the app is closed or screen is off.
 * - Supports 12-hour and 24-hour clock formatting, Loud Alarm Mode (looping alarm audio + vibration +
 *   spoken voice coach), Persistent Follow-Up Nags if ignored, and an OEM-proof FLAG_INSISTENT fallback
 *   notification channel so an alarm can NEVER silently vanish.
 */
object ApexNotificationScheduler {

    const val CHANNEL_ID = "APEX_OPERATIONS"
    private const val LEGACY_SILENT_ALARM_CHANNEL_ID = "APEX_WORKOUT_ALARM"
    const val ALARM_CHANNEL_ID = "APEX_WORKOUT_ALARM_HEADSUP_V2"
    const val ALARM_FALLBACK_CHANNEL_ID = "APEX_WORKOUT_ALARM_INSISTENT"

    const val ACTION_APEX_OPERATION_ALARM = "com.example.action.APEX_OPERATION_ALARM"
    const val ACTION_APEX_SNOOZE_ALARM = "com.example.action.APEX_SNOOZE_ALARM"
    const val ACTION_APEX_NAG_ALARM = "com.example.action.APEX_NAG_ALARM"
    const val ACTION_APEX_QUICK_TEST_ALARM = "com.example.action.APEX_QUICK_TEST_ALARM"

    const val EXTRA_CHECKPOINT_ID = "extra_checkpoint_id"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val EXTRA_ATTEMPT_NUMBER = "extra_attempt_number"

    private const val WORK_NAME_WATCHDOG = "apex_operations_watchdog_work"
    private const val REMINDER_PREFS = "apex_custom_reminders_v1"

    const val ID_MORNING_PROTEIN = 1001
    const val ID_WORKOUT_TIME = 1003
    const val ID_EVENING_RESET = 1004
    const val MAX_PERSISTENT_NAG_ATTEMPTS = 3
    const val PERSISTENT_NAG_INTERVAL_MINUTES = 3

    private const val SNOOZE_REQUEST_OFFSET = 2000
    private const val NAG_REQUEST_OFFSET = 3000
    private const val QUICK_TEST_REQUEST_CODE = 3999

    val DAILY_CHECKPOINTS = listOf(
        OperationalCheckpoint(
            id = ID_MORNING_PROTEIN,
            code = "MORNING",
            timeLabel = "08:00 AM",
            hourOfDay = 8,
            minute = 0,
            title = "Morning Protein & Hydration",
            body = "Start strong: drink 500ml water and get 35–40g protein with breakfast.",
            enabled = false
        ),
        OperationalCheckpoint(
            id = ID_WORKOUT_TIME,
            code = "WORKOUT",
            timeLabel = "05:30 PM",
            hourOfDay = 17,
            minute = 30,
            title = "Workout Alarm",
            body = "Time for today's scheduled workout — show up and get the first set done.",
            enabled = true
        ),
        OperationalCheckpoint(
            id = ID_EVENING_RESET,
            code = "EVENING",
            timeLabel = "08:30 PM",
            hourOfDay = 20,
            minute = 30,
            title = "Evening Recovery & Protein Check",
            body = "Hit your daily protein target, skip late-night sugar, and let your muscles recover.",
            enabled = false
        )
    )

    fun formatTime12h(hourOfDay: Int, minute: Int): String {
        val safeHour = ((hourOfDay % 24) + 24) % 24
        val safeMin = ((minute % 60) + 60) % 60
        val amPm = if (safeHour < 12) "AM" else "PM"
        val hour12 = when {
            safeHour == 0 -> 12
            safeHour > 12 -> safeHour - 12
            else -> safeHour
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, safeMin, amPm)
    }

    fun formatTime24h(hourOfDay: Int, minute: Int): String {
        val safeHour = ((hourOfDay % 24) + 24) % 24
        val safeMin = ((minute % 60) + 60) % 60
        return String.format(Locale.US, "%02d:%02d", safeHour, safeMin)
    }

    fun formatTime(hourOfDay: Int, minute: Int, use24Hour: Boolean): String {
        return if (use24Hour) formatTime24h(hourOfDay, minute) else formatTime12h(hourOfDay, minute)
    }

    fun computeNextTriggerMillis(
        hourOfDay: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val safeH = ((hourOfDay % 24) + 24) % 24
        val safeM = ((minute % 60) + 60) % 60
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeH)
            set(Calendar.MINUTE, safeM)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis + 1_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    fun formatCountdownUntil(
        triggerAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val diffMs = (triggerAtMillis - nowMillis).coerceAtLeast(0L)
        val totalSeconds = (diffMs + 500L) / 1000L
        if (totalSeconds < 60L) {
            return "in ${totalSeconds.coerceAtLeast(1L)} sec"
        }
        val totalMinutes = (diffMs + 30_000L) / 60_000L
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours == 0L -> "in $mins min"
            mins == 0L -> "in ${hours}h"
            else -> "in ${hours}h ${mins}m"
        }
    }

    fun isArmedInPrefs(context: Context): Boolean {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean("armed", false)
    }

    fun setArmedInPrefs(context: Context, armed: Boolean) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("armed", armed)
            .apply()
    }

    fun isLoudAlarmModeInPrefs(context: Context): Boolean {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean("loud_alarm_mode", true)
    }

    fun setLoudAlarmModeInPrefs(context: Context, loudMode: Boolean) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("loud_alarm_mode", loudMode)
            .apply()
    }

    fun isPersistentNagEnabledInPrefs(context: Context): Boolean {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean("persistent_nag_enabled", true)
    }

    fun setPersistentNagEnabledInPrefs(context: Context, enabled: Boolean) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("persistent_nag_enabled", enabled)
            .apply()
    }

    fun isUse24HourClockInPrefs(context: Context): Boolean {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean("use_24_hour_clock", false)
    }

    fun setUse24HourClockInPrefs(context: Context, use24Hour: Boolean) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("use_24_hour_clock", use24Hour)
            .apply()
    }

    fun getSnoozeMinutesInPrefs(context: Context): Int {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return prefs.getInt("snooze_minutes", 10).coerceIn(5, 30)
    }

    fun setSnoozeMinutesInPrefs(context: Context, minutes: Int) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt("snooze_minutes", minutes.coerceIn(5, 30))
            .apply()
    }

    fun getCustomAlarmToneUriInPrefs(context: Context): String {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return prefs.getString("custom_alarm_tone_uri", "").orEmpty()
    }

    fun setCustomAlarmToneInPrefs(context: Context, uriString: String, title: String) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("custom_alarm_tone_uri", uriString.trim())
            .putString("custom_alarm_tone_title", title.trim().ifBlank { "Default Alarm Sound" })
            .apply()
    }

    fun getAlarmSoundSourceInPrefs(context: Context): AlarmSoundSource {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return AlarmSoundSource.fromId(prefs.getString("alarm_sound_source", null))
    }

    fun setAlarmSoundSourceInPrefs(context: Context, source: AlarmSoundSource) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("alarm_sound_source", source.id)
            .apply()
    }

    fun getCoachPersonaInPrefs(context: Context): CoachPersona {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return CoachPersona.fromId(prefs.getString("coach_persona_id", null))
    }

    fun setCoachPersonaInPrefs(context: Context, persona: CoachPersona) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("coach_persona_id", persona.id)
            .apply()
    }

    fun getCoachVoiceGenderInPrefs(context: Context): CoachVoiceGender {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return CoachVoiceGender.fromId(prefs.getString("coach_voice_gender", null))
    }

    fun setCoachVoiceGenderInPrefs(context: Context, gender: CoachVoiceGender) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("coach_voice_gender", gender.id)
            .apply()
    }

    fun getAlarmDismissMissionInPrefs(context: Context): com.example.domain.AlarmDismissMission {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return com.example.domain.AlarmDismissMission.fromId(prefs.getString("alarm_dismiss_mission", null))
    }

    fun setAlarmDismissMissionInPrefs(context: Context, mission: com.example.domain.AlarmDismissMission) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("alarm_dismiss_mission", mission.id)
            .apply()
    }

    fun getAppLanguageCodeInPrefs(context: Context): String {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return prefs.getString("app_language_code", "en").orEmpty().ifBlank { "en" }
    }

    fun setAppLanguageCodeInPrefs(context: Context, languageCode: String) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("app_language_code", languageCode.trim().ifBlank { "en" })
            .apply()
    }

    fun saveCustomCheckpointConfig(
        context: Context,
        checkpointId: Int,
        hourOfDay: Int,
        minute: Int,
        enabled: Boolean
    ) {
        val safeH = ((hourOfDay % 24) + 24) % 24
        val safeM = ((minute % 60) + 60) % 60
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt("hour_$checkpointId", safeH)
            .putInt("min_$checkpointId", safeM)
            .putBoolean("enabled_$checkpointId", enabled)
            .apply()
    }

    fun getConfiguredCheckpoints(context: Context): List<OperationalCheckpoint> {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        val use24h = prefs.getBoolean("use_24_hour_clock", false)
        return DAILY_CHECKPOINTS.map { base ->
            val h = prefs.getInt("hour_${base.id}", base.hourOfDay).coerceIn(0, 23)
            val m = prefs.getInt("min_${base.id}", base.minute).coerceIn(0, 59)
            val en = prefs.getBoolean("enabled_${base.id}", base.enabled)
            base.copy(
                hourOfDay = h,
                minute = m,
                timeLabel = formatTime(h, m, use24h),
                enabled = en
            )
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val notifSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val notifAudioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_apex_operations_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_apex_operations_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 350L, 120L, 500L)
                setSound(notifSoundUri, notifAudioAttributes)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)

            // Clean up legacy silent alarm channel so Android never keeps suppressing heads-up banners
            runCatching { manager.deleteNotificationChannel(LEGACY_SILENT_ALARM_CHANNEL_ID) }

            // Dedicated high-priority Alarm channel used when WorkoutAlarmService actively drives
            // looping USAGE_ALARM audio + spoken voice coach.
            // CRITICAL: Android requires sound OR vibration enabled on an IMPORTANCE_HIGH channel
            // to display Heads-Up drop-down banners and honor Full-Screen Intents; a brief 45ms
            // channel pulse satisfies Android's alerting check while WorkoutAlarmService drives the
            // continuous alarm audio & vibration without audio echo.
            val alarmChannel = NotificationChannel(
                ALARM_CHANNEL_ID,
                "Workout Alarms (Ringing)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Visible ringing workout alarms with heads-up banner, notification bar controls, and full-screen wake-up."
                setSound(null, null)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 45L)
                enableLights(true)
                setShowBadge(true)
                setBypassDnd(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(alarmChannel)

            // OEM-proof fallback channel: rings loudly directly via Android NotificationManager
            // on USAGE_ALARM + strong vibration if a background foreground service is ever blocked.
            val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val alarmAudioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val fallbackChannel = NotificationChannel(
                ALARM_FALLBACK_CHANNEL_ID,
                "Urgent Workout Alarm Backup",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Guaranteed loud alarm ringtone backup when device battery rules restrict background audio."
                setSound(alarmSoundUri, alarmAudioAttrs)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 650L, 250L, 650L, 250L, 900L)
                setBypassDnd(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(fallbackChannel)
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return true
        return runCatching { nm.canUseFullScreenIntent() }.getOrDefault(true)
    }

    fun areNotificationsEnabled(context: Context): Boolean {
        val osEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
        if (!osEnabled) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
    }

    fun syncScheduledRemindersIfArmed(context: Context) {
        if (isArmedInPrefs(context)) {
            scheduleAllDailyOperations(context)
        } else {
            cancelAllDailyOperations(context)
        }
    }

    fun scheduleAllDailyOperations(context: Context) {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val configured = getConfiguredCheckpoints(context)
        var anyEnabled = false
        configured.forEach { checkpoint ->
            if (checkpoint.enabled) {
                anyEnabled = true
                scheduleSingleCheckpoint(context, checkpoint)
            } else {
                alarmManager?.cancel(buildPendingIntent(context, checkpoint.id))
            }
        }
        if (anyEnabled) {
            enqueueWatchdogWorker(context)
        } else {
            try {
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME_WATCHDOG)
            } catch (_: Exception) {
            }
        }
    }

    fun scheduleSingleCheckpoint(context: Context, checkpoint: OperationalCheckpoint): Long {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return 0L
        val pendingIntent = buildPendingIntent(context, checkpoint.id)
        if (!checkpoint.enabled) {
            alarmManager.cancel(pendingIntent)
            return 0L
        }

        val triggerAtMillis = computeNextTriggerMillis(checkpoint.hourOfDay, checkpoint.minute)
        scheduleExactAlarmAt(context, alarmManager, triggerAtMillis, pendingIntent, checkpoint.id)
        return triggerAtMillis
    }

    fun scheduleSnoozeAlarm(
        context: Context,
        checkpointId: Int,
        snoozeMinutes: Int
    ): Long {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return 0L
        val safeMinutes = snoozeMinutes.coerceIn(1, 60)
        val triggerAtMillis = System.currentTimeMillis() + safeMinutes * 60_000L
        val snoozeIntent = Intent(context, ApexOperationReceiver::class.java).apply {
            action = ACTION_APEX_SNOOZE_ALARM
            putExtra(EXTRA_CHECKPOINT_ID, checkpointId)
            putExtra(EXTRA_IS_SNOOZE, true)
            putExtra(EXTRA_ATTEMPT_NUMBER, 2)
        }
        val requestCode = SNOOZE_REQUEST_OFFSET + checkpointId
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getBroadcast(context, requestCode, snoozeIntent, flags)
        scheduleExactAlarmAt(context, alarmManager, triggerAtMillis, pendingIntent, requestCode)
        return triggerAtMillis
    }

    /**
     * Schedules an automatic persistent follow-up nag alarm if the user ignored an unanswered alarm.
     */
    fun schedulePersistentNagFollowUp(
        context: Context,
        checkpointId: Int,
        nextAttemptNumber: Int,
        delayMinutes: Int = PERSISTENT_NAG_INTERVAL_MINUTES
    ): Long {
        if (!isPersistentNagEnabledInPrefs(context)) return 0L
        if (nextAttemptNumber > MAX_PERSISTENT_NAG_ATTEMPTS) return 0L
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return 0L
        val triggerAtMillis = System.currentTimeMillis() + delayMinutes.coerceIn(1, 15) * 60_000L
        val nagIntent = Intent(context, ApexOperationReceiver::class.java).apply {
            action = ACTION_APEX_NAG_ALARM
            putExtra(EXTRA_CHECKPOINT_ID, checkpointId)
            putExtra(EXTRA_ATTEMPT_NUMBER, nextAttemptNumber)
        }
        val requestCode = NAG_REQUEST_OFFSET + checkpointId
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getBroadcast(context, requestCode, nagIntent, flags)
        scheduleExactAlarmAt(context, alarmManager, triggerAtMillis, pendingIntent, requestCode)
        return triggerAtMillis
    }

    fun cancelPendingFollowUpNags(context: Context, checkpointId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val nagIntent = Intent(context, ApexOperationReceiver::class.java).apply {
            action = ACTION_APEX_NAG_ALARM
            putExtra(EXTRA_CHECKPOINT_ID, checkpointId)
        }
        val nagPi = PendingIntent.getBroadcast(
            context,
            NAG_REQUEST_OFFSET + checkpointId,
            nagIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(nagPi)
    }

    /**
     * Schedules a real Android OS background alarm [delaySeconds] from now via setAlarmClock()
     * so the user can leave the app or lock their phone and verify background delivery in 15 seconds.
     */
    fun scheduleQuickTestAlarmInSeconds(
        context: Context,
        delaySeconds: Int = 15
    ): Long {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return 0L
        val safeSec = delaySeconds.coerceIn(5, 120)
        val triggerAtMillis = System.currentTimeMillis() + safeSec * 1_000L
        val testIntent = Intent(context, ApexOperationReceiver::class.java).apply {
            action = ACTION_APEX_QUICK_TEST_ALARM
            putExtra(EXTRA_CHECKPOINT_ID, ID_WORKOUT_TIME)
            putExtra(EXTRA_ATTEMPT_NUMBER, 1)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getBroadcast(context, QUICK_TEST_REQUEST_CODE, testIntent, flags)
        scheduleExactAlarmAt(context, alarmManager, triggerAtMillis, pendingIntent, QUICK_TEST_REQUEST_CODE)
        return triggerAtMillis
    }

    private fun scheduleExactAlarmAt(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        showRequestCode: Int
    ) {
        val showIntent = PendingIntent.getActivity(
            context,
            showRequestCode + 4000,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 1. Best API: setAlarmClock() — wakes the device cleanly out of deep Doze on the exact second,
        // displays the system alarm icon, and grants Android 12–16 background ForegroundService exemption!
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(clockInfo, pendingIntent)
                return
            }
        } catch (_: SecurityException) {
            // Fall through
        }

        // 2. Secondary exact API
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms())
            ) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                return
            }
        } catch (_: SecurityException) {
            // Fall through
        }

        // 3. Final fallback if user manually revoked Alarms & Reminders permission in OS settings
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelAllDailyOperations(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        (DAILY_CHECKPOINTS.map { it.id } + 1002).forEach { id ->
            alarmManager.cancel(buildPendingIntent(context, id))
            cancelPendingFollowUpNags(context, id)
            val snoozeIntent = Intent(context, ApexOperationReceiver::class.java).apply {
                action = ACTION_APEX_SNOOZE_ALARM
                putExtra(EXTRA_CHECKPOINT_ID, id)
                putExtra(EXTRA_IS_SNOOZE, true)
            }
            val snoozePi = PendingIntent.getBroadcast(
                context,
                SNOOZE_REQUEST_OFFSET + id,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(snoozePi)
        }
        try {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME_WATCHDOG)
        } catch (_: Exception) {
        }
    }

    private fun enqueueWatchdogWorker(context: Context) {
        try {
            val request = PeriodicWorkRequestBuilder<ApexOperationWorker>(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME_WATCHDOG,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } catch (_: Exception) {
        }
    }

    private fun buildPendingIntent(context: Context, checkpointId: Int): PendingIntent {
        val intent = Intent(context, ApexOperationReceiver::class.java).apply {
            action = ACTION_APEX_OPERATION_ALARM
            putExtra(EXTRA_CHECKPOINT_ID, checkpointId)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, checkpointId, intent, flags)
    }

    fun syncLiveCoachContextSnapshot(
        context: Context,
        lastTrainedDateIso: String,
        todayFocusTitle: String,
        coachTierTitle: String,
        targetProteinGrams: Int,
        consumedProteinGrams: Int,
        streakDays: Int,
        userFirstName: String = ""
    ) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("ctx_last_trained_iso", lastTrainedDateIso)
            .putString("ctx_today_focus", todayFocusTitle.take(60))
            .putString("ctx_coach_tier", coachTierTitle.take(24))
            .putInt("ctx_target_protein", targetProteinGrams.coerceIn(60, 400))
            .putInt("ctx_consumed_protein", consumedProteinGrams.coerceIn(0, 400))
            .putInt("ctx_streak_days", streakDays.coerceAtLeast(0))
            .putString("ctx_user_name", userFirstName.trim().take(24))
            .apply()
        ApexCoachWidgetProvider.requestWidgetUpdate(context)
    }

    fun getTodayFocusSnapshot(context: Context): String {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return prefs.getString("ctx_today_focus", "").orEmpty().ifBlank { "Today's Workout" }
    }

    fun getUserFirstNameSnapshot(context: Context): String {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        return prefs.getString("ctx_user_name", "").orEmpty().trim()
    }

    fun resolveSmartCheckpoint(
        context: Context,
        checkpoint: OperationalCheckpoint,
        attemptNumber: Int = 1
    ): OperationalCheckpoint {
        val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
        val use24h = prefs.getBoolean("use_24_hour_clock", false)
        val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
        val lastTrainedIso = prefs.getString("ctx_last_trained_iso", "").orEmpty()
        val trainedToday = lastTrainedIso.isNotBlank() && lastTrainedIso == todayIso
        val todayFocus = prefs.getString("ctx_today_focus", "").orEmpty().ifBlank { "Today's Strength Session" }
        val tierTitle = prefs.getString("ctx_coach_tier", "").orEmpty().ifBlank { "Beginner" }
        val targetProtein = prefs.getInt("ctx_target_protein", 145)
        val consumedProtein = prefs.getInt("ctx_consumed_protein", 0)
        val streakDays = prefs.getInt("ctx_streak_days", 0)
        val userName = prefs.getString("ctx_user_name", "").orEmpty().trim()
        val namePrefix = if (userName.isNotEmpty()) "$userName, " else ""
        val formattedTime = formatTime(checkpoint.hourOfDay, checkpoint.minute, use24h)
        val persona = getCoachPersonaInPrefs(context)

        if (checkpoint.id == ID_WORKOUT_TIME && !trainedToday) {
            val (title, rawBody) = CoachPersonaCatalog.alarmNotificationHeadline(
                persona = persona,
                attemptNumber = attemptNumber,
                todayFocus = todayFocus,
                streakDays = streakDays
            )
            return checkpoint.copy(
                timeLabel = formattedTime,
                title = title,
                body = if (namePrefix.isNotEmpty()) "$namePrefix$rawBody" else rawBody
            )
        }

        val smartCopy = com.example.domain.ApexCoachIntelligence.buildSmartReminderCopy(
            checkpointId = checkpoint.id,
            trainedToday = trainedToday,
            todayFocusTitle = todayFocus,
            coachTierTitle = tierTitle,
            targetProteinGrams = targetProtein,
            consumedProteinGrams = consumedProtein,
            streakDays = streakDays
        )
        return checkpoint.copy(
            timeLabel = formattedTime,
            title = smartCopy.title,
            body = smartCopy.body
        )
    }

    /**
     * Triggers either a real ringing Workout Alarm (looping USAGE_ALARM audio + continuous strong
     * vibration + spoken motivational coach + full-screen wake-up alarm screen) or a quiet notification.
     */
    fun triggerAlarmOrNotification(
        context: Context,
        checkpoint: OperationalCheckpoint,
        forceLoudAlarm: Boolean = false,
        attemptNumber: Int = 1,
        customTitleOverride: String? = null,
        customBodyOverride: String? = null
    ): Boolean {
        ensureNotificationChannel(context)
        val baseResolved = resolveSmartCheckpoint(context, checkpoint, attemptNumber)
        val resolved = baseResolved.copy(
            title = customTitleOverride ?: baseResolved.title,
            body = customBodyOverride ?: baseResolved.body
        )
        val useLoudAlarm = forceLoudAlarm || isLoudAlarmModeInPrefs(context)
        val isRobolectric = Build.FINGERPRINT != null && Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

        if (useLoudAlarm && !isRobolectric) {
            return WorkoutAlarmService.startRinging(
                context = context,
                checkpointId = resolved.id,
                timeLabel = resolved.timeLabel,
                title = resolved.title,
                body = resolved.body,
                snoozeMinutes = getSnoozeMinutesInPrefs(context),
                toneUriString = getCustomAlarmToneUriInPrefs(context),
                attemptNumber = attemptNumber,
                use24HourClock = isUse24HourClockInPrefs(context),
                requireConfirmDismiss = isPersistentNagEnabledInPrefs(context),
                persona = getCoachPersonaInPrefs(context),
                voiceGender = getCoachVoiceGenderInPrefs(context),
                soundSource = getAlarmSoundSourceInPrefs(context)
            )
        }
        return dispatchOperationNotification(context, resolved)
    }

    /**
     * Guaranteed OEM-proof fallback when Android/OEM background restrictions block ForegroundService
     * creation: posts a FLAG_INSISTENT CATEGORY_ALARM full-screen notification on ALARM_FALLBACK_CHANNEL_ID
     * so Android itself continuously rings loudly and vibrates until the user interacts.
     */
    fun dispatchInsistentFallbackAlarm(
        context: Context,
        checkpointId: Int,
        timeLabel: String,
        title: String,
        body: String,
        snoozeMinutes: Int,
        attemptNumber: Int,
        use24HourClock: Boolean,
        requireConfirmDismiss: Boolean
    ): Boolean {
        ensureNotificationChannel(context)
        TacticalAudioHaptics.triggerRestCompleteAlarm(context)

        val payload = ActiveAlarmPayload(
            checkpointId = checkpointId,
            timeLabel = timeLabel,
            title = title,
            body = body,
            snoozeMinutes = snoozeMinutes,
            attemptNumber = attemptNumber,
            use24HourClock = use24HourClock,
            requireConfirmDismiss = requireConfirmDismiss,
            personaId = getCoachPersonaInPrefs(context).id
        )
        val fullScreenIntent = WorkoutAlarmService.buildWakeUpActivityIntent(context, payload)
        val fullScreenPi = PendingIntent.getActivity(
            context,
            WorkoutAlarmService.ALARM_NOTIFICATION_ID,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val startWorkoutPi = PendingIntent.getActivity(
            context,
            WorkoutAlarmService.ALARM_NOTIFICATION_ID + 1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(WorkoutAlarmActivity.EXTRA_OPEN_WORKOUT_FROM_ALARM, true)
                putExtra(EXTRA_CHECKPOINT_ID, checkpointId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozePi = PendingIntent.getBroadcast(
            context,
            WorkoutAlarmService.ALARM_NOTIFICATION_ID + 2,
            Intent(context, ApexOperationReceiver::class.java).apply {
                action = WorkoutAlarmService.ACTION_ALARM_SNOOZE
                putExtra(EXTRA_CHECKPOINT_ID, checkpointId)
                putExtra(WorkoutAlarmService.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissPi = PendingIntent.getBroadcast(
            context,
            WorkoutAlarmService.ALARM_NOTIFICATION_ID + 3,
            Intent(context, ApexOperationReceiver::class.java).apply {
                action = WorkoutAlarmService.ACTION_ALARM_DISMISS
                putExtra(EXTRA_CHECKPOINT_ID, checkpointId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ALARM_FALLBACK_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setSubText("ALARM RINGING • TAP TO OPEN")
            .setContentTitle("$title • $timeLabel")
            .setContentText("$body Tap to open reminder screen.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setTicker("$title — Alarm Ringing")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColorized(true)
            .setColor(0xFFFF9F0A.toInt())
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setUsesChronometer(true)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            .setVibrate(longArrayOf(0L, 650L, 250L, 650L, 250L, 900L))
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(false)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .addAction(0, "Start Workout", startWorkoutPi)
            .addAction(0, "Snooze ${snoozeMinutes}m", snoozePi)
            .addAction(0, "Stop", dismissPi)
            .build().apply {
                flags = flags or Notification.FLAG_INSISTENT
            }

        return try {
            NotificationManagerCompat.from(context).notify(
                WorkoutAlarmService.ALARM_NOTIFICATION_ID,
                notification
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun dispatchOperationNotification(context: Context, checkpoint: OperationalCheckpoint): Boolean {
        ensureNotificationChannel(context)
        TacticalAudioHaptics.triggerRestCompleteAlarm(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                return false
            }
        }

        val resolved = resolveSmartCheckpoint(context, checkpoint)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            resolved.id,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("${resolved.title} (${resolved.timeLabel})")
            .setContentText(resolved.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(resolved.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(longArrayOf(0L, 350L, 120L, 500L))
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(resolved.id, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
