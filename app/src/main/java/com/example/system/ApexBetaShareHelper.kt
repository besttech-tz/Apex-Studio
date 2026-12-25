package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.BuildConfig

/**
 * Zero-cost Beta Tester Feedback & Word-of-Mouth Invite intents.
 * Uses native Android Share Sheet / Email Chooser — zero servers, zero permissions.
 */
object ApexBetaShareHelper {

    const val DEFAULT_BETA_FEEDBACK_EMAIL = "bestfurniture110@gmail.com"

    fun buildBetaFeedbackBody(
        appVersion: String = BuildConfig.VERSION_NAME,
        languageCode: String = "en",
        deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        androidSdk: Int = Build.VERSION.SDK_INT
    ): String {
        return buildString {
            appendLine("Hi Apex Coach team,")
            appendLine()
            appendLine("What I liked / Bug or suggestion:")
            appendLine("[Write your feedback here]")
            appendLine()
            appendLine("--- Diagnostic Info (Helps Fix Bugs Faster) ---")
            appendLine("App Version: Apex Coach v$appVersion")
            appendLine("Device: $deviceModel")
            appendLine("Android API: $androidSdk")
            appendLine("Language: $languageCode")
        }
    }

    fun buildBetaFeedbackIntent(
        context: Context,
        languageCode: String = "en",
        recipientEmail: String = DEFAULT_BETA_FEEDBACK_EMAIL
    ): Intent {
        val subject = "Apex Coach Beta Feedback (v${BuildConfig.VERSION_NAME})"
        val body = buildBetaFeedbackBody(languageCode = languageCode)
        return Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
    }

    fun launchBetaFeedback(context: Context, languageCode: String = "en"): Result<Unit> = runCatching {
        val emailIntent = buildBetaFeedbackIntent(context, languageCode)
        val fallbackShare = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Apex Coach Beta Feedback (v${BuildConfig.VERSION_NAME})")
            putExtra(Intent.EXTRA_TEXT, buildBetaFeedbackBody(languageCode = languageCode))
        }
        val target = if (emailIntent.resolveActivity(context.packageManager) != null) {
            Intent.createChooser(emailIntent, "Send Beta Feedback")
        } else {
            Intent.createChooser(fallbackShare, "Send Beta Feedback")
        }
        if (context !is android.app.Activity) {
            target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(target)
    }

    fun buildInviteFriendMessage(
        streakDays: Int,
        completedWorkouts: Int,
        languageCode: String = "en"
    ): String {
        return if (languageCode.equals("sw", ignoreCase = true)) {
            if (streakDays > 0) {
                "Niko kwenye mwendelezo wa siku $streakDays ($completedWorkouts mazoezi) kwa kutumia Apex Coach — app ya mazoezi nyumbani/gym yenye kocha anayezungumza na kengele ya kuamsha, 100% bila intaneti!"
            } else {
                "Jaribu Apex Coach — app ya mazoezi nyumbani au gym yenye kocha anayezungumza, kengele ya mazoezi, na mpango halisi wa mwili, 100% bila intaneti!"
            }
        } else {
            if (streakDays > 0) {
                "I'm on a $streakDays-day streak ($completedWorkouts workouts logged) with Apex Coach — an offline home & gym trainer with talking voice coaches and wake-up workout alarms. No login required!"
            } else {
                "Check out Apex Coach — an offline Android home & gym workout planner with 5 talking coach voices, protein tracking, and wake-up workout alarms. Zero account required!"
            }
        }
    }

    fun launchInviteFriend(
        context: Context,
        streakDays: Int,
        completedWorkouts: Int,
        languageCode: String = "en"
    ): Result<Unit> = runCatching {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, buildInviteFriendMessage(streakDays, completedWorkouts, languageCode))
        }
        val chooser = Intent.createChooser(shareIntent, "Invite a Training Friend").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }
}
