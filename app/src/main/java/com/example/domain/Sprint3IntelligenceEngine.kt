package com.example.domain

import com.example.data.local.CalibrationProfileState
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Wake-Up Alarm Dismissal Missions:
 * Forces physical or cognitive engagement before silencing an active workout alarm.
 */
enum class AlarmDismissMission(
    val id: String,
    val title: String,
    val shortBadge: String,
    val subtitle: String
) {
    STANDARD_TAP(
        id = "STANDARD_TAP",
        title = "Standard Tap",
        shortBadge = "Tap",
        subtitle = "Instant dismiss or start workout button"
    ),
    SHAKE_15(
        id = "SHAKE_15",
        title = "Shake Phone (15×)",
        shortBadge = "Shake 15×",
        subtitle = "Shake your phone 15 times to silence the alarm"
    ),
    MATH_SOLVE(
        id = "MATH_SOLVE",
        title = "Wake-Up Math",
        shortBadge = "Math",
        subtitle = "Solve a quick arithmetic challenge to unlock dismiss"
    );

    companion object {
        fun fromId(raw: String?): AlarmDismissMission =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: STANDARD_TAP
    }
}

data class WakeupMathChallenge(
    val prompt: String,
    val expectedAnswer: Int
)

enum class MuscleRecoveryZone(
    val id: String,
    val label: String,
    val recoveryWindowHours: Int,
    val keywords: List<String>
) {
    CHEST(
        id = "CHEST",
        label = "Chest",
        recoveryWindowHours = 48,
        keywords = listOf("chest", "push", "bench", "pec")
    ),
    BACK(
        id = "BACK",
        label = "Back",
        recoveryWindowHours = 48,
        keywords = listOf("back", "pull", "row", "lat", "v-taper", "posture")
    ),
    SHOULDERS(
        id = "SHOULDERS",
        label = "Shoulders",
        recoveryWindowHours = 42,
        keywords = listOf("shoulder", "delt", "push", "overhead", "v-taper")
    ),
    ARMS(
        id = "ARMS",
        label = "Arms",
        recoveryWindowHours = 36,
        keywords = listOf("arm", "bicep", "tricep", "push", "pull", "grip", "forearm")
    ),
    CORE(
        id = "CORE",
        label = "Core",
        recoveryWindowHours = 30,
        keywords = listOf("core", "abs", "waist", "plank", "tummy", "six-pack", "6-pack", "ab ")
    ),
    LEGS(
        id = "LEGS",
        label = "Legs & Glutes",
        recoveryWindowHours = 60,
        keywords = listOf("leg", "lower", "glute", "booty", "squat", "hinge", "quad", "hamstring", "hip", "thigh", "calf")
    )
}

enum class RecoveryReadinessTier(val label: String) {
    FRESH("Fresh • Ready to Push"),
    RECOVERING("Recovering • Light/Tech"),
    FATIGUED("Fatigued • Rest Priority")
}

data class MuscleZoneRecoveryStatus(
    val zone: MuscleRecoveryZone,
    val recoveryPercent: Int,
    val hoursSinceTrained: Int?,
    val tier: RecoveryReadinessTier,
    val coachAdvice: String
)

data class WeeklyCoachReportCard(
    val grade: String,
    val headline: String,
    val sessionsCompleted7d: Int,
    val weeklyTargetSessions: Int,
    val totalSets7d: Int,
    val totalKcal7d: Int,
    val activeStreakDays: Int,
    val proteinAdherencePercent: Int,
    val prCountTotal: Int,
    val coachVerdict: String
)

data class SavedGoToMeal(
    val id: String,
    val name: String,
    val proteinGrams: Int,
    val caloriesKcal: Int,
    val mealSlot: String = "Lunch"
) {
    fun encode(): String {
        val safeId = id.replace("|", "").trim()
        val safeName = name.replace("|", " ").trim()
        val safeSlot = mealSlot.replace("|", "").trim().ifBlank { "Meal" }
        return "$safeId|$safeName|$proteinGrams|$caloriesKcal|$safeSlot"
    }

    companion object {
        fun decode(raw: String): SavedGoToMeal? {
            val parts = raw.split("|")
            if (parts.size < 4) return null
            val id = parts[0].trim()
            val name = parts[1].trim()
            val protein = parts[2].toIntOrNull() ?: return null
            val kcal = parts[3].toIntOrNull() ?: return null
            val slot = parts.getOrNull(4)?.trim().orEmpty().ifBlank { "Meal" }
            if (id.isBlank() || name.isBlank() || protein < 0 || kcal < 0) return null
            return SavedGoToMeal(
                id = id,
                name = name,
                proteinGrams = protein.coerceAtMost(250),
                caloriesKcal = kcal.coerceAtMost(3000),
                mealSlot = slot
            )
        }
    }
}

data class ProteinGapSuggestion(
    val id: String,
    val title: String,
    val portionNote: String,
    val proteinGrams: Int,
    val caloriesKcal: Int
)

data class ProgressPhotoEntry(
    val id: String,
    val dateIso: String,
    val filePath: String,
    val weightKg: Float,
    val label: String
) {
    fun encode(): String {
        val safeId = id.replace("|", "").trim()
        val safeDate = dateIso.replace("|", "").trim()
        val safePath = filePath.replace("|", "").trim()
        val safeLabel = label.replace("|", " ").trim()
        val wStr = String.format(Locale.US, "%.1f", weightKg.coerceAtLeast(0f))
        return "$safeId|$safeDate|$safePath|$wStr|$safeLabel"
    }

    companion object {
        fun decode(raw: String): ProgressPhotoEntry? {
            val parts = raw.split("|")
            if (parts.size < 5) return null
            val id = parts[0].trim()
            val date = parts[1].trim()
            val path = parts[2].trim()
            val weight = parts[3].toFloatOrNull() ?: 0f
            val label = parts[4].trim()
            if (id.isBlank() || path.isBlank()) return null
            return ProgressPhotoEntry(
                id = id,
                dateIso = date,
                filePath = path,
                weightKg = weight,
                label = label.ifBlank { date }
            )
        }
    }
}

object Sprint3IntelligenceEngine {

    const val SHAKE_MISSION_TARGET_COUNT = 15
    const val WEEKLY_FREEZE_COOLDOWN_DAYS = 7

    fun generateWakeupMathChallenge(seed: Long? = null): WakeupMathChallenge {
        val rng = if (seed != null) Random(seed) else Random(System.currentTimeMillis())
        val mode = rng.nextInt(0, 3)
        return when (mode) {
            0 -> {
                val a = rng.nextInt(6, 13)
                val b = rng.nextInt(3, 9)
                val c = rng.nextInt(4, 19)
                WakeupMathChallenge(
                    prompt = "$a × $b + $c = ?",
                    expectedAnswer = a * b + c
                )
            }
            1 -> {
                val a = rng.nextInt(24, 68)
                val b = rng.nextInt(15, 44)
                WakeupMathChallenge(
                    prompt = "$a + $b = ?",
                    expectedAnswer = a + b
                )
            }
            else -> {
                val a = rng.nextInt(48, 95)
                val b = rng.nextInt(13, 37)
                WakeupMathChallenge(
                    prompt = "$a − $b = ?",
                    expectedAnswer = a - b
                )
            }
        }
    }

    fun isValidMathAnswer(challenge: WakeupMathChallenge, userInput: String): Boolean {
        return userInput.trim().toIntOrNull() == challenge.expectedAnswer
    }

    internal fun matchesMuscleZone(zone: MuscleRecoveryZone, workoutTitle: String): Boolean {
        val lower = workoutTitle.lowercase(Locale.US)
        if ("full body" in lower || "full-body" in lower || "total body" in lower || "total-body" in lower) {
            return true
        }
        val isExplicitPushOnly = "push" in lower && "pull" !in lower
        val isExplicitPullOnly = "pull" in lower && "push" !in lower
        val isGenericUpper = "upper" in lower &&
            !isExplicitPushOnly &&
            !isExplicitPullOnly &&
            listOf("chest", "back", "shoulder", "delt", "arm", "bicep", "tricep").none { it in lower }

        if (isGenericUpper && zone in setOf(
                MuscleRecoveryZone.CHEST,
                MuscleRecoveryZone.BACK,
                MuscleRecoveryZone.SHOULDERS,
                MuscleRecoveryZone.ARMS
            )
        ) {
            return true
        }
        return zone.keywords.any { kw -> kw in lower }
    }

    /**
     * Infers recovery readiness (0..100%) per major muscle group based on the user's real workout history.
     * Uses physiological recovery windows (Core 30h, Arms 36h, Shoulders 42h, Chest/Back 48h, Legs 60h).
     */
    fun computeMuscleRecoveryHeatmap(
        workoutHistory: List<WorkoutHistoryRecord>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<MuscleZoneRecoveryStatus> {
        val recentSessions = workoutHistory
            .filter { it.epochMs > 0L && nowEpochMs >= it.epochMs }
            .sortedByDescending { it.epochMs }

        return MuscleRecoveryZone.entries.map { zone ->
            val lastMatch = recentSessions.firstOrNull { record ->
                matchesMuscleZone(zone, record.title)
            }

            if (lastMatch == null) {
                MuscleZoneRecoveryStatus(
                    zone = zone,
                    recoveryPercent = 100,
                    hoursSinceTrained = null,
                    tier = RecoveryReadinessTier.FRESH,
                    coachAdvice = "Fully fresh — ready for heavy progressive overload."
                )
            } else {
                val elapsedHours = ((nowEpochMs - lastMatch.epochMs) / 3_600_000L).toInt().coerceAtLeast(0)
                val rawPct = ((elapsedHours.toFloat() / zone.recoveryWindowHours.toFloat()) * 100f)
                    .roundToInt()
                    .coerceIn(12, 100)
                val tier = when {
                    rawPct >= 82 -> RecoveryReadinessTier.FRESH
                    rawPct >= 48 -> RecoveryReadinessTier.RECOVERING
                    else -> RecoveryReadinessTier.FATIGUED
                }
                val advice = when (tier) {
                    RecoveryReadinessTier.FRESH ->
                        "Trained ${elapsedHours}h ago — supercompensated & ready to push."
                    RecoveryReadinessTier.RECOVERING ->
                        "Trained ${elapsedHours}h ago — rebuilding fibers; prioritize sleep & protein."
                    RecoveryReadinessTier.FATIGUED ->
                        "Trained ${elapsedHours}h ago — peak fatigue window; train opposing muscles today."
                }
                MuscleZoneRecoveryStatus(
                    zone = zone,
                    recoveryPercent = rawPct,
                    hoursSinceTrained = elapsedHours,
                    tier = tier,
                    coachAdvice = advice
                )
            }
        }
    }

    /**
     * Synthesizes a 7-day Weekly Coach Report Card with honest letter grading and persona commentary.
     */
    fun buildWeeklyCoachReportCard(
        profile: CalibrationProfileState,
        currentStreakDays: Int,
        dailyProteinFloorG: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): WeeklyCoachReportCard {
        val sevenDaysMs = 7L * 24L * 3_600_000L
        val cutoffMs = nowEpochMs - sevenDaysMs
        val last7d = profile.workoutHistory.filter { it.epochMs >= cutoffMs }
        val sessions7d = last7d.size
        val targetSessions = profile.weeklyFrequency.daysCount.coerceAtLeast(3)
        val totalSets7d = last7d.sumOf { it.setsCompleted }
        val totalKcal7d = last7d.sumOf { it.estimatedKcal }
        val safeProteinFloor = dailyProteinFloorG.coerceAtLeast(80)
        val proteinPct = ((profile.consumedProteinGrams.toFloat() / safeProteinFloor.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 120)

        val adherenceRatio = (sessions7d.toFloat() / targetSessions.toFloat()).coerceIn(0f, 1.25f)
        val compositeScore = (adherenceRatio * 75f) +
            ((proteinPct.coerceAtMost(100) / 100f) * 15f) +
            (if (currentStreakDays >= 3) 10f else currentStreakDays * 3f)

        val grade = when {
            sessions7d == 0 -> "D"
            compositeScore >= 92f -> "A+"
            compositeScore >= 82f -> "A"
            compositeScore >= 70f -> "B+"
            compositeScore >= 55f -> "B"
            compositeScore >= 38f -> "C+"
            else -> "C"
        }

        val headline = when {
            sessions7d >= targetSessions -> "Weekly Target Crushed ($sessions7d/$targetSessions)"
            sessions7d >= (targetSessions - 1).coerceAtLeast(1) -> "Strong Momentum ($sessions7d/$targetSessions)"
            sessions7d > 0 -> "Building Consistency ($sessions7d/$targetSessions)"
            else -> "Fresh Week Ready — Log Session #1"
        }

        val userName = profile.userFirstName.trim().ifBlank { "Athlete" }
        val verdict = when (profile.coachPersona) {
            CoachPersona.MILITARY_DRILL ->
                if (sessions7d >= targetSessions) "$userName, $sessions7d sessions locked. Standard met — push heavier iron next week."
                else "$userName, $sessions7d of $targetSessions done. Close the remaining gap before Sunday midnight."
            CoachPersona.TOUGH_LOVE ->
                if (sessions7d >= targetSessions) "Clean work, $userName. $sessions7d sessions banked — no excuses, keep the edge sharp."
                else "You're at $sessions7d/$targetSessions this week, $userName. Finish what you scheduled."
            CoachPersona.KIND_COACH ->
                if (sessions7d >= targetSessions) "Amazing consistency, $userName! All $sessions7d sessions complete — recover well and celebrate."
                else "Great effort so far, $userName ($sessions7d/$targetSessions). One focused session today keeps your rhythm rolling."
            CoachPersona.BOXING_CORNER ->
                if (sessions7d >= targetSessions) "Championship rounds, $userName! $sessions7d sessions in the bank — hands up for next week."
                else "$sessions7d rounds logged out of $targetSessions, $userName. Step back in the ring and finish strong."
            CoachPersona.WARRIOR_ARC ->
                if (sessions7d >= targetSessions) "Discipline forged, $userName. $sessions7d sessions conquered — raise the standard."
                else "$sessions7d trials complete out of $targetSessions, $userName. Claim the remaining sessions."
        }

        return WeeklyCoachReportCard(
            grade = grade,
            headline = headline,
            sessionsCompleted7d = sessions7d,
            weeklyTargetSessions = targetSessions,
            totalSets7d = totalSets7d,
            totalKcal7d = totalKcal7d,
            activeStreakDays = currentStreakDays,
            proteinAdherencePercent = proteinPct.coerceAtMost(100),
            prCountTotal = profile.exercisePrRecords.size,
            coachVerdict = verdict
        )
    }

    /**
     * Generates practical, real-food suggestions sized specifically to close the user's remaining protein gap.
     * Supports both Everyday East African / Budget staples and Standard Gym options.
     */
    fun buildProteinGapSuggestions(
        remainingProteinG: Int,
        remainingKcal: Int = 600,
        preferLocalBudget: Boolean = false
    ): List<ProteinGapSuggestion> {
        if (remainingProteinG <= 0) return emptyList()

        val localBudgetCatalog = listOf(
            ProteinGapSuggestion("gap_local_mayai3", "3 Boiled Eggs (Mayai)", "3 whole boiled eggs + salt", 18, 215),
            ProteinGapSuggestion("gap_local_dagaa", "Dagaa / Dried Sardines", "50g cooked tomato-lime stew", 28, 170),
            ProteinGapSuggestion("gap_local_soy", "Soy Chunks (Soya Mince)", "50g dry boiled & spiced", 26, 170),
            ProteinGapSuggestion("gap_local_samaki", "Grilled Samaki (Tilapia)", "150g grilled or boiled fish", 34, 185),
            ProteinGapSuggestion("gap_local_kuku", "Kuku Choma / Chemsha", "150g lean grilled/boiled chicken", 38, 230),
            ProteinGapSuggestion("gap_local_mtindi_karanga", "Plain Mtindi + Karanga", "250ml mtindi + 30g peanuts", 16, 320),
            ProteinGapSuggestion("gap_local_maharage_eggs", "Maharage + 2 Boiled Mayai", "1 cup red beans + 2 eggs", 27, 370)
        )

        val standardGymCatalog = listOf(
            ProteinGapSuggestion("gap_whey_water", "1 Scoop Whey Isolate", "In cold water (zero fuss)", 25, 120),
            ProteinGapSuggestion("gap_greek_yogurt", "0% Greek Yogurt Bowl", "250g yogurt + berries", 26, 165),
            ProteinGapSuggestion("gap_chicken_150", "Grilled Chicken Breast", "150g cooked, seasoned", 46, 245),
            ProteinGapSuggestion("gap_eggs_whites", "2 Whole Eggs + 150g Whites", "Quick 4-min scramble", 28, 220),
            ProteinGapSuggestion("gap_tuna_pouch", "Light Tuna + Rice Cakes", "1 can drained + 2 cakes", 32, 210),
            ProteinGapSuggestion("gap_cottage_cheese", "Low-Fat Cottage Cheese", "250g cup + black pepper", 30, 210),
            ProteinGapSuggestion("gap_double_whey", "Double Whey + Banana Shake", "2 scoops + 1 medium banana", 50, 345)
        )

        val catalog = if (preferLocalBudget) localBudgetCatalog else standardGymCatalog

        val sorted = catalog.sortedBy { candidate ->
            val proteinDiff = kotlin.math.abs(candidate.proteinGrams - remainingProteinG.coerceAtMost(50))
            val kcalPenalty = if (remainingKcal > 0 && candidate.caloriesKcal > remainingKcal + 80) 40 else 0
            proteinDiff + kcalPenalty
        }
        return sorted.take(3)
    }

    /**
     * Users receive 1 free Weekly Streak Freeze every 7 days so an unexpected rest/travel day doesn't wipe their momentum.
     */
    fun isWeeklyStreakFreezeAvailable(
        lastFreezeIso: String?,
        todayIso: String = LocalDate.now().toString()
    ): Boolean {
        if (lastFreezeIso.isNullOrBlank()) return true
        return try {
            val lastDate = LocalDate.parse(lastFreezeIso)
            val today = LocalDate.parse(todayIso)
            val daysBetween = ChronoUnit.DAYS.between(lastDate, today)
            daysBetween >= WEEKLY_FREEZE_COOLDOWN_DAYS
        } catch (_: Exception) {
            true
        }
    }

    fun isStreakProtectedToday(
        lastFreezeIso: String?,
        todayIso: String = LocalDate.now().toString()
    ): Boolean {
        return !lastFreezeIso.isNullOrBlank() && lastFreezeIso == todayIso
    }

    fun daysUntilNextStreakFreeze(
        lastFreezeIso: String?,
        todayIso: String = LocalDate.now().toString()
    ): Int {
        if (lastFreezeIso.isNullOrBlank()) return 0
        return try {
            val lastDate = LocalDate.parse(lastFreezeIso)
            val today = LocalDate.parse(todayIso)
            val elapsed = ChronoUnit.DAYS.between(lastDate, today).toInt().coerceAtLeast(0)
            (WEEKLY_FREEZE_COOLDOWN_DAYS - elapsed).coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }
}
