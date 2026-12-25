package com.example.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class WorkoutNotificationCommand {
    TOGGLE_PAUSE,
    STOP_AND_EXIT
}

/**
 * Ongoing silent system notification displayed in the Android top bar & lockscreen
 * ONLY while an exercise session is actively open (ACTIVE_SET or RESTING).
 *
 * Allows the user to:
 * - See current exercise, set progress, or live rest timer when switching apps or locking screen
 * - Pause / Resume directly from the top notification bar
 * - Stop Audio & Exit cleanly with 1 tap (immediately halting TTS + music)
 */
object WorkoutSessionNotificationManager {

    const val CHANNEL_ACTIVE_WORKOUT = "APEX_ACTIVE_WORKOUT_SESSION"
    const val NOTIFICATION_ID_ACTIVE_SESSION = 2201

    const val ACTION_WORKOUT_TOGGLE_PAUSE = "com.example.action.WORKOUT_TOGGLE_PAUSE"
    const val ACTION_WORKOUT_STOP_EXIT = "com.example.action.WORKOUT_STOP_EXIT"

    private val _commands = MutableSharedFlow<WorkoutNotificationCommand>(extraBufferCapacity = 8)
    val commands: SharedFlow<WorkoutNotificationCommand> = _commands.asSharedFlow()

    @Volatile
    private var lastPostedSignature: String = ""

    @Volatile
    private var channelCreated: Boolean = false

    fun emitCommandFromBroadcast(command: WorkoutNotificationCommand) {
        _commands.tryEmit(command)
    }

    fun ensureSilentChannel(context: Context) {
        if (channelCreated) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ACTIVE_WORKOUT,
                "Active Workout Controls",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live exercise & rest controls while a workout is in progress."
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
            channelCreated = true
        }
    }

    fun updateActiveWorkoutNotification(
        context: Context,
        workoutTitle: String,
        stationHeadline: String,
        detailSubtitle: String,
        isPaused: Boolean
    ) {
        val signature = "$workoutTitle|$stationHeadline|$detailSubtitle|$isPaused"
        if (signature == lastPostedSignature) return
        lastPostedSignature = signature

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureSilentChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            2202,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseResumeIntent = Intent(context, ApexOperationReceiver::class.java).apply {
            action = ACTION_WORKOUT_TOGGLE_PAUSE
        }
        val pauseResumePending = PendingIntent.getBroadcast(
            context,
            2203,
            pauseResumeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopExitIntent = Intent(context, ApexOperationReceiver::class.java).apply {
            action = ACTION_WORKOUT_STOP_EXIT
        }
        val stopExitPending = PendingIntent.getBroadcast(
            context,
            2204,
            stopExitIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseActionLabel = if (isPaused) "Resume" else "Pause"
        val pauseActionIcon = if (isPaused) {
            android.R.drawable.ic_media_play
        } else {
            android.R.drawable.ic_media_pause
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ACTIVE_WORKOUT)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(stationHeadline)
            .setContentText(detailSubtitle)
            .setSubText(workoutTitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPending)
            .addAction(pauseActionIcon, pauseActionLabel, pauseResumePending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop & Exit", stopExitPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_ACTIVE_SESSION, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancelActiveWorkoutNotification(context: Context) {
        if (lastPostedSignature.isEmpty()) return
        lastPostedSignature = ""
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_ACTIVE_SESSION)
        } catch (_: Exception) {
        }
    }
}
