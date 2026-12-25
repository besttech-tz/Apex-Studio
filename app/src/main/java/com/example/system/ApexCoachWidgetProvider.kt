package com.example.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

data class ApexWidgetSnapshot(
    val todayFocusTitle: String,
    val streakDays: Int,
    val consumedProteinG: Int,
    val targetProteinG: Int,
    val userFirstName: String
)

/**
 * Lightweight native Android Home Screen Widget displaying today's scheduled workout,
 * active streak count, and live daily protein progress with 1-tap launch into Apex Coach.
 */
class ApexCoachWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        private const val REMINDER_PREFS = "apex_custom_reminders_v1"

        fun readLiveSnapshot(context: Context): ApexWidgetSnapshot {
            val prefs = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            val focus = prefs.getString("ctx_today_focus", "").orEmpty()
                .ifBlank { "Today's Scheduled Workout" }
            val streak = prefs.getInt("ctx_streak_days", 0).coerceAtLeast(0)
            val consumedP = prefs.getInt("ctx_consumed_protein", 0).coerceAtLeast(0)
            val targetP = prefs.getInt("ctx_target_protein", 150).coerceIn(60, 400)
            val name = prefs.getString("ctx_user_name", "").orEmpty().trim()
            return ApexWidgetSnapshot(
                todayFocusTitle = focus,
                streakDays = streak,
                consumedProteinG = consumedP,
                targetProteinG = targetP,
                userFirstName = name
            )
        }

        fun buildRemoteViews(context: Context, snapshot: ApexWidgetSnapshot): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_apex_coach)
            views.setTextViewText(R.id.widget_today_workout, snapshot.todayFocusTitle)
            views.setTextViewText(R.id.widget_streak_badge, "${snapshot.streakDays}-DAY STREAK")
            views.setTextViewText(
                R.id.widget_protein_label,
                "PROTEIN ${snapshot.consumedProteinG} / ${snapshot.targetProteinG}g"
            )
            val greeting = if (snapshot.userFirstName.isNotBlank()) {
                "Ready, ${snapshot.userFirstName} • Tap to train"
            } else {
                "Tap to train & log sets"
            }
            views.setTextViewText(R.id.widget_sub_status, greeting)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                9401,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_train_cta, pendingIntent)
            return views
        }

        fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val snapshot = readLiveSnapshot(context)
            val views = buildRemoteViews(context, snapshot)
            runCatching { appWidgetManager.updateAppWidget(appWidgetId, views) }
        }

        fun requestWidgetUpdate(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val component = ComponentName(context, ApexCoachWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    ids.forEach { widgetId ->
                        updateSingleWidget(context, manager, widgetId)
                    }
                }
            }
        }
    }
}
