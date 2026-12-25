package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.MainActivity
import com.example.WorkoutAlarmActivity
import java.util.Calendar

class ApexOperationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return

        val needsWakeLock = action in setOf(
            ApexNotificationScheduler.ACTION_APEX_OPERATION_ALARM,
            ApexNotificationScheduler.ACTION_APEX_SNOOZE_ALARM,
            ApexNotificationScheduler.ACTION_APEX_NAG_ALARM,
            ApexNotificationScheduler.ACTION_APEX_QUICK_TEST_ALARM
        )
        val wakeLock = if (needsWakeLock) acquireShortWakeLock(context) else null

        try {
            when (action) {
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED -> {
                    ApexNotificationScheduler.syncScheduledRemindersIfArmed(context)
                }
                ApexNotificationScheduler.ACTION_APEX_OPERATION_ALARM -> {
                    if (!ApexNotificationScheduler.isArmedInPrefs(context)) return
                    val checkpointId = intent.getIntExtra(
                        ApexNotificationScheduler.EXTRA_CHECKPOINT_ID,
                        -1
                    )
                    val configured = ApexNotificationScheduler.getConfiguredCheckpoints(context)
                    val checkpoint = configured.firstOrNull { it.id == checkpointId }
                        ?: return

                    if (checkpoint.enabled) {
                        ApexNotificationScheduler.triggerAlarmOrNotification(
                            context = context,
                            checkpoint = checkpoint,
                            attemptNumber = 1
                        )
                        ApexNotificationScheduler.scheduleSingleCheckpoint(context, checkpoint)
                    }
                }
                ApexNotificationScheduler.ACTION_APEX_SNOOZE_ALARM -> {
                    val checkpointId = intent.getIntExtra(
                        ApexNotificationScheduler.EXTRA_CHECKPOINT_ID,
                        ApexNotificationScheduler.ID_WORKOUT_TIME
                    )
                    val attempt = intent.getIntExtra(ApexNotificationScheduler.EXTRA_ATTEMPT_NUMBER, 2)
                    val configured = ApexNotificationScheduler.getConfiguredCheckpoints(context)
                    val checkpoint = configured.firstOrNull { it.id == checkpointId }
                        ?: ApexNotificationScheduler.DAILY_CHECKPOINTS[1]
                    ApexNotificationScheduler.triggerAlarmOrNotification(
                        context = context,
                        checkpoint = checkpoint,
                        forceLoudAlarm = true,
                        attemptNumber = attempt
                    )
                }
                ApexNotificationScheduler.ACTION_APEX_NAG_ALARM -> {
                    val checkpointId = intent.getIntExtra(
                        ApexNotificationScheduler.EXTRA_CHECKPOINT_ID,
                        ApexNotificationScheduler.ID_WORKOUT_TIME
                    )
                    val attempt = intent.getIntExtra(ApexNotificationScheduler.EXTRA_ATTEMPT_NUMBER, 2)
                    val configured = ApexNotificationScheduler.getConfiguredCheckpoints(context)
                    val checkpoint = configured.firstOrNull { it.id == checkpointId }
                        ?: ApexNotificationScheduler.DAILY_CHECKPOINTS[1]
                    ApexNotificationScheduler.triggerAlarmOrNotification(
                        context = context,
                        checkpoint = checkpoint,
                        forceLoudAlarm = true,
                        attemptNumber = attempt
                    )
                }
                ApexNotificationScheduler.ACTION_APEX_QUICK_TEST_ALARM -> {
                    val nowCal = Calendar.getInstance()
                    val use24h = ApexNotificationScheduler.isUse24HourClockInPrefs(context)
                    val nowLabel = ApexNotificationScheduler.formatTime(
                        nowCal.get(Calendar.HOUR_OF_DAY),
                        nowCal.get(Calendar.MINUTE),
                        use24h
                    )
                    val testCheckpoint = ApexNotificationScheduler.DAILY_CHECKPOINTS[1].copy(
                        hourOfDay = nowCal.get(Calendar.HOUR_OF_DAY),
                        minute = nowCal.get(Calendar.MINUTE),
                        timeLabel = nowLabel
                    )
                    ApexNotificationScheduler.triggerAlarmOrNotification(
                        context = context,
                        checkpoint = testCheckpoint,
                        forceLoudAlarm = true,
                        attemptNumber = 1,
                        customTitleOverride = "Background Alarm Verified!",
                        customBodyOverride = "It fired on time even with the app closed. Your daily workout alarm is locked in!"
                    )
                }
                WorkoutAlarmService.ACTION_ALARM_DISMISS -> {
                    val checkpointId = intent.getIntExtra(
                        ApexNotificationScheduler.EXTRA_CHECKPOINT_ID,
                        ApexNotificationScheduler.ID_WORKOUT_TIME
                    )
                    ApexNotificationScheduler.cancelPendingFollowUpNags(context, checkpointId)
                    WorkoutAlarmService.stopRinging(context)
                }
                WorkoutAlarmService.ACTION_ALARM_SNOOZE -> {
                    WorkoutAlarmService.stopRinging(context)
                    val checkpointId = intent.getIntExtra(
                        ApexNotificationScheduler.EXTRA_CHECKPOINT_ID,
                        ApexNotificationScheduler.ID_WORKOUT_TIME
                    )
                    val snoozeMins = intent.getIntExtra(
                        WorkoutAlarmService.EXTRA_SNOOZE_MINUTES,
                        ApexNotificationScheduler.getSnoozeMinutesInPrefs(context)
                    )
                    ApexNotificationScheduler.scheduleSnoozeAlarm(context, checkpointId, snoozeMins)
                }
                WorkoutAlarmService.ACTION_ALARM_START_WORKOUT -> {
                    val checkpointId = intent.getIntExtra(
                        ApexNotificationScheduler.EXTRA_CHECKPOINT_ID,
                        ApexNotificationScheduler.ID_WORKOUT_TIME
                    )
                    ApexNotificationScheduler.cancelPendingFollowUpNags(context, checkpointId)
                    WorkoutAlarmService.stopRinging(context)
                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(WorkoutAlarmActivity.EXTRA_OPEN_WORKOUT_FROM_ALARM, true)
                    }
                    runCatching { context.startActivity(launchIntent) }
                }
                WorkoutSessionNotificationManager.ACTION_WORKOUT_TOGGLE_PAUSE -> {
                    TacticalAudioHaptics.stopActiveSessionAudio()
                    WorkoutSessionNotificationManager.emitCommandFromBroadcast(
                        WorkoutNotificationCommand.TOGGLE_PAUSE
                    )
                }
                WorkoutSessionNotificationManager.ACTION_WORKOUT_STOP_EXIT -> {
                    WorkoutMusicEngine.stop()
                    TacticalAudioHaptics.stopActiveSessionAudio()
                    WorkoutSessionNotificationManager.cancelActiveWorkoutNotification(context)
                    WorkoutSessionNotificationManager.emitCommandFromBroadcast(
                        WorkoutNotificationCommand.STOP_AND_EXIT
                    )
                }
            }
        } finally {
            runCatching {
                if (wakeLock?.isHeld == true) wakeLock.release()
            }
        }
    }

    private fun acquireShortWakeLock(context: Context): PowerManager.WakeLock? {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return null
            @Suppress("DEPRECATION")
            pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "ApexCoach:AlarmReceiverWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(12_000L)
            }
        } catch (_: Throwable) {
            null
        }
    }
}
