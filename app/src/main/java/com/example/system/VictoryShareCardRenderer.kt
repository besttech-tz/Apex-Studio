package com.example.system

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.domain.CoachPersona
import com.example.domain.PrBreakthroughEvent
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class VictoryCardSummary(
    val workoutTitle: String,
    val dateLabel: String = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date()).uppercase(Locale.US),
    val durationMinutes: Int,
    val setsCompleted: Int,
    val estimatedKcal: Int,
    val totalVolumeLabel: String?,
    val streakDays: Int,
    val persona: CoachPersona,
    val prEvents: List<PrBreakthroughEvent> = emptyList()
)

data class StreakShareSummary(
    val athleteName: String = "",
    val streakDays: Int,
    val totalWorkoutsCompleted: Int,
    val weeklyGrade: String,
    val persona: CoachPersona,
    val last14DaysTrainedFlags: List<Boolean> = emptyList(),
    val dateLabel: String = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date()).uppercase(Locale.US)
)

/**
 * Renders a crisp 1080x1350 (4:5 social-ready) athletic Victory Card PNG using native Android Canvas
 * and shares it via FileProvider + Android Share Sheet (zero storage permissions required).
 */
object VictoryShareCardRenderer {

    const val CARD_WIDTH_PX = 1080
    const val CARD_HEIGHT_PX = 1350

    fun renderVictoryBitmap(summary: VictoryCardSummary): Bitmap {
        val bmp = Bitmap.createBitmap(CARD_WIDTH_PX, CARD_HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // 1. Matte Obsidian Carbon Canvas
        canvas.drawColor(Color.parseColor("#0B0E13"))

        // Subtle architectural outer frame + inner telemetry border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#262F3D")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(44f, 44f, CARD_WIDTH_PX - 44f, CARD_HEIGHT_PX - 44f), 28f, 28f, borderPaint)

        // Subtle corner precision ticks
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B82F6")
            style = Paint.Style.FILL
        }
        canvas.drawRect(88f, 92f, 168f, 100f, accentPaint)

        // Top Eyebrow Bar: APEX COACH + Date
        val monoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val sansNormal = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = 32f
            typeface = monoBold
            letterSpacing = 0.14f
        }
        canvas.drawText("APEX COACH", 88f, 152f, brandPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9BA7B8")
            textSize = 26f
            typeface = monoBold
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.08f
        }
        canvas.drawText(summary.dateLabel, CARD_WIDTH_PX - 88f, 150f, datePaint)

        // Hairline Divider
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#212936")
            strokeWidth = 2f
        }
        canvas.drawLine(88f, 188f, CARD_WIDTH_PX - 88f, 188f, dividerPaint)

        // Status Tag: SESSION COMPLETE
        val tagBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2B22")
            style = Paint.Style.FILL
        }
        val tagBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#10B981")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val pillRect = RectF(88f, 224f, 430f, 282f)
        canvas.drawRoundRect(pillRect, 14f, 14f, tagBgPaint)
        canvas.drawRoundRect(pillRect, 14f, 14f, tagBorderPaint)
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            textSize = 24f
            typeface = monoBold
            letterSpacing = 0.10f
        }
        canvas.drawText("SESSION COMPLETE", 116f, 261f, pillTextPaint)

        // Hero Workout Title (auto-wrapped up to 2 clean lines)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 68f
            typeface = sansBold
        }
        val wrappedTitle = wrapTextLines(summary.workoutTitle.ifBlank { "Apex Workout" }, titlePaint, CARD_WIDTH_PX - 176f, maxLines = 2)
        var titleY = 380f
        wrappedTitle.forEach { line ->
            canvas.drawText(line, 88f, titleY, titlePaint)
            titleY += 80f
        }

        // 2x2 Athletic Telemetry Stat Grid
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141921")
            style = Paint.Style.FILL
        }
        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#262F3D")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9BA7B8")
            textSize = 24f
            typeface = monoBold
            letterSpacing = 0.08f
        }
        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = 64f
            typeface = monoBold
        }

        val gridTop = (titleY + 26f).coerceAtLeast(510f)
        val colGap = 28f
        val rowGap = 28f
        val cellW = (CARD_WIDTH_PX - 176f - colGap) / 2f
        val cellH = 196f

        val thirdStatLabel = if (!summary.totalVolumeLabel.isNullOrBlank()) "TOTAL VOLUME" else "EST. BURN"
        val thirdStatValue = summary.totalVolumeLabel?.takeIf { it.isNotBlank() } ?: "${summary.estimatedKcal} kcal"
        val streakValue = if (summary.streakDays > 0) "${summary.streakDays} Days" else "Day 1"

        val stats = listOf(
            "DURATION" to "${summary.durationMinutes} min",
            "SETS LOGGED" to "${summary.setsCompleted}",
            thirdStatLabel to thirdStatValue,
            "CONSISTENCY" to streakValue
        )

        stats.forEachIndexed { idx, (label, value) ->
            val col = idx % 2
            val row = idx / 2
            val left = 88f + col * (cellW + colGap)
            val top = gridTop + row * (cellH + rowGap)
            val rect = RectF(left, top, left + cellW, top + cellH)
            canvas.drawRoundRect(rect, 20f, 20f, cardFillPaint)
            canvas.drawRoundRect(rect, 20f, 20f, cardStrokePaint)
            canvas.drawText(label, left + 30f, top + 58f, statLabelPaint)
            canvas.drawText(value, left + 30f, top + 144f, statValuePaint)
        }

        // Personal Records Highlight Section (if PRs were broken in this workout)
        val afterGridY = gridTop + 2f * cellH + rowGap + 36f
        if (summary.prEvents.isNotEmpty()) {
            val prFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1D1912")
                style = Paint.Style.FILL
            }
            val prStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F59E0B")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            val shownPrs = summary.prEvents.take(2)
            val prBoxH = 74f + shownPrs.size * 52f
            val prRect = RectF(88f, afterGridY, CARD_WIDTH_PX - 88f, afterGridY + prBoxH)
            canvas.drawRoundRect(prRect, 20f, 20f, prFill)
            canvas.drawRoundRect(prRect, 20f, 20f, prStroke)

            val prHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FBBF24")
                textSize = 24f
                typeface = monoBold
                letterSpacing = 0.08f
            }
            canvas.drawText(
                "NEW PERSONAL RECORD${if (summary.prEvents.size > 1) "S (${summary.prEvents.size})" else ""}",
                118f,
                afterGridY + 46f,
                prHeaderPaint
            )

            val prRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F8FAFC")
                textSize = 30f
                typeface = sansBold
            }
            var rowY = afterGridY + 98f
            shownPrs.forEach { pr ->
                val line = "${pr.exerciseName}  •  ${pr.newBestLabel} (${pr.improvementTag})"
                canvas.drawText(truncateToWidth(line, prRowPaint, CARD_WIDTH_PX - 236f), 118f, rowY, prRowPaint)
                rowY += 50f
            }
        }

        // Bottom Footer Bar
        val footerLineY = CARD_HEIGHT_PX - 170f
        canvas.drawLine(88f, footerLineY, CARD_WIDTH_PX - 88f, footerLineY, dividerPaint)

        val coachLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9BA7B8")
            textSize = 23f
            typeface = monoBold
            letterSpacing = 0.06f
        }
        val coachNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = 30f
            typeface = sansBold
        }
        canvas.drawText("COACHED BY", 88f, footerLineY + 52f, coachLabelPaint)
        canvas.drawText(summary.persona.title, 88f, footerLineY + 94f, coachNamePaint)

        val mottoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 24f
            typeface = sansNormal
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Trained offline with Apex Coach", CARD_WIDTH_PX - 88f, footerLineY + 92f, mottoPaint)

        return bmp
    }

    fun writeVictoryCardPng(context: Context, summary: VictoryCardSummary): File {
        val dir = File(context.applicationContext.cacheDir, "shared_cards").apply { mkdirs() }
        // Keep cache lean: prune older share cards
        dir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(3)
            ?.forEach { it.delete() }

        val outFile = File(dir, "apex_victory_${System.currentTimeMillis()}.png")
        val bmp = renderVictoryBitmap(summary)
        try {
            FileOutputStream(outFile).use { stream ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, stream)
                stream.flush()
            }
        } finally {
            bmp.recycle()
        }
        return outFile
    }

    fun shareVictoryCard(context: Context, summary: VictoryCardSummary): Result<Unit> = runCatching {
        val pngFile = writeVictoryCardPng(context, summary)
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, pngFile)
        val prLine = if (summary.prEvents.isNotEmpty()) {
            " • ${summary.prEvents.size} new PR${if (summary.prEvents.size > 1) "s" else ""}!"
        } else ""
        val caption = "Just finished ${summary.workoutTitle} (${summary.durationMinutes} min, ${summary.setsCompleted} sets)$prLine — trained with Apex Coach."

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Workout Victory Card").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }

    fun renderStreakProgressBitmap(summary: StreakShareSummary): Bitmap {
        val bmp = Bitmap.createBitmap(CARD_WIDTH_PX, CARD_HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        canvas.drawColor(Color.parseColor("#0B0E13"))

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#262F3D")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(44f, 44f, CARD_WIDTH_PX - 44f, CARD_HEIGHT_PX - 44f), 28f, 28f, borderPaint)

        val amberAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF9F0A")
            style = Paint.Style.FILL
        }
        canvas.drawRect(88f, 92f, 188f, 100f, amberAccentPaint)

        val monoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val sansNormal = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = 32f
            typeface = monoBold
            letterSpacing = 0.14f
        }
        canvas.drawText("APEX COACH", 88f, 152f, brandPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9BA7B8")
            textSize = 26f
            typeface = monoBold
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.08f
        }
        canvas.drawText(summary.dateLabel, CARD_WIDTH_PX - 88f, 150f, datePaint)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#212936")
            strokeWidth = 2f
        }
        canvas.drawLine(88f, 188f, CARD_WIDTH_PX - 88f, 188f, dividerPaint)

        // Pill Tag
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#21190B")
            style = Paint.Style.FILL
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF9F0A")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val pillRect = RectF(88f, 224f, 520f, 282f)
        canvas.drawRoundRect(pillRect, 14f, 14f, pillBg)
        canvas.drawRoundRect(pillRect, 14f, 14f, pillStroke)
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF9F0A")
            textSize = 24f
            typeface = monoBold
            letterSpacing = 0.10f
        }
        canvas.drawText("CONSISTENCY STREAK", 116f, 261f, pillText)

        // Hero Streak Number
        val heroNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 156f
            typeface = monoBold
        }
        val streakText = if (summary.streakDays > 0) "${summary.streakDays}D" else "DAY 1"
        canvas.drawText(streakText, 88f, 456f, heroNumPaint)

        val subheadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 36f
            typeface = sansBold
        }
        val athleteTag = summary.athleteName.trim().takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
        val subtitle = "${athleteTag}Showing up even when motivation is low."
        canvas.drawText(truncateToWidth(subtitle, subheadPaint, CARD_WIDTH_PX - 176f), 88f, 520f, subheadPaint)

        // 14-Day Chain Strip Card
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141921")
            style = Paint.Style.FILL
        }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#262F3D")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val stripRect = RectF(88f, 574f, CARD_WIDTH_PX - 88f, 756f)
        canvas.drawRoundRect(stripRect, 20f, 20f, cardFill)
        canvas.drawRoundRect(stripRect, 20f, 20f, cardStroke)

        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9BA7B8")
            textSize = 23f
            typeface = monoBold
            letterSpacing = 0.08f
        }
        canvas.drawText("LAST 14 DAYS ACTIVITY CHAIN", 120f, 628f, statLabelPaint)

        val flags = if (summary.last14DaysTrainedFlags.size == 14) {
            summary.last14DaysTrainedFlags
        } else {
            List(14) { idx -> idx >= (14 - summary.streakDays.coerceIn(0, 14)) }
        }
        val dotTrainedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#10B981")
            style = Paint.Style.FILL
        }
        val dotIdlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#252F3F")
            style = Paint.Style.FILL
        }
        val dotStartX = 138f
        val dotSpan = (CARD_WIDTH_PX - 276f) / 13f
        flags.forEachIndexed { idx, trained ->
            val cx = dotStartX + idx * dotSpan
            canvas.drawCircle(cx, 694f, 20f, if (trained) dotTrainedPaint else dotIdlePaint)
        }

        // Bottom 2-Column Telemetry Tiles
        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = 68f
            typeface = monoBold
        }
        val colGap = 28f
        val cellW = (CARD_WIDTH_PX - 176f - colGap) / 2f
        val tileTop = 796f
        val tileH = 216f
        val tiles = listOf(
            "WORKOUTS LOGGED" to "${summary.totalWorkoutsCompleted}",
            "WEEKLY GRADE" to summary.weeklyGrade.ifBlank { "A" }
        )
        tiles.forEachIndexed { idx, (label, value) ->
            val left = 88f + idx * (cellW + colGap)
            val rect = RectF(left, tileTop, left + cellW, tileTop + tileH)
            canvas.drawRoundRect(rect, 20f, 20f, cardFill)
            canvas.drawRoundRect(rect, 20f, 20f, cardStroke)
            canvas.drawText(label, left + 30f, tileTop + 60f, statLabelPaint)
            canvas.drawText(value, left + 30f, tileTop + 158f, statValuePaint)
        }

        // Footer
        val footerLineY = CARD_HEIGHT_PX - 170f
        canvas.drawLine(88f, footerLineY, CARD_WIDTH_PX - 88f, footerLineY, dividerPaint)

        val coachNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            textSize = 30f
            typeface = sansBold
        }
        canvas.drawText("COACHED BY", 88f, footerLineY + 52f, statLabelPaint)
        canvas.drawText(summary.persona.title, 88f, footerLineY + 94f, coachNamePaint)

        val mottoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 24f
            typeface = sansNormal
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("100% offline • Apex Coach", CARD_WIDTH_PX - 88f, footerLineY + 92f, mottoPaint)

        return bmp
    }

    fun writeStreakProgressPng(context: Context, summary: StreakShareSummary): File {
        val dir = File(context.applicationContext.cacheDir, "shared_cards").apply { mkdirs() }
        dir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(3)
            ?.forEach { it.delete() }

        val outFile = File(dir, "apex_streak_${System.currentTimeMillis()}.png")
        val bmp = renderStreakProgressBitmap(summary)
        try {
            FileOutputStream(outFile).use { stream ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, stream)
                stream.flush()
            }
        } finally {
            bmp.recycle()
        }
        return outFile
    }

    fun shareStreakProgressCard(context: Context, summary: StreakShareSummary): Result<Unit> = runCatching {
        val pngFile = writeStreakProgressPng(context, summary)
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, pngFile)
        val caption = if (summary.streakDays > 0) {
            "${summary.streakDays}-day streak & ${summary.totalWorkoutsCompleted} workouts logged (Grade ${summary.weeklyGrade}) — trained offline with Apex Coach."
        } else {
            "Starting Day 1 with Apex Coach — 100% offline workout & nutrition tracker."
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Streak & Progress Card").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }

    private fun wrapTextLines(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return listOf("Apex Workout")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current)
                    current = word
                } else {
                    lines.add(truncateToWidth(word, paint, maxWidth))
                    current = ""
                }
                if (lines.size >= maxLines) break
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(truncateToWidth(current, paint, maxWidth))
        }
        return lines.take(maxLines)
    }

    private fun truncateToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end -= 1
        }
        return text.substring(0, end.coerceAtLeast(1)) + "…"
    }
}
