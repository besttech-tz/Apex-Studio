package com.example.domain

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Compact persisted Personal Record (PR) snapshot for a normalized exercise key.
 * Stored cleanly in Preferences DataStore + exported in ApexBackupManager JSON.
 */
data class ExercisePrRecord(
    val normalizedKey: String,
    val bestWeightKg: Float,
    val bestRepsOrSeconds: Int,
    val bestEstimated1RmKg: Float,
    val isTimedSeconds: Boolean,
    val achievedDateIso: String
) {
    fun encode(): String {
        val safeKey = normalizedKey.replace("|", " ").trim()
        val safeDate = achievedDateIso.replace("|", "").trim()
        val timedFlag = if (isTimedSeconds) 1 else 0
        val wStr = String.format(java.util.Locale.US, "%.2f", bestWeightKg.coerceAtLeast(0f))
        val rmStr = String.format(java.util.Locale.US, "%.2f", bestEstimated1RmKg.coerceAtLeast(0f))
        return "$safeKey|$wStr|$bestRepsOrSeconds|$rmStr|$timedFlag|$safeDate"
    }

    companion object {
        fun decode(raw: String): ExercisePrRecord? {
            val parts = raw.split("|")
            if (parts.size < 6) return null
            val key = parts[0].trim()
            val weight = parts[1].toFloatOrNull() ?: return null
            val reps = parts[2].toIntOrNull() ?: return null
            val rm = parts[3].toFloatOrNull() ?: return null
            val timed = parts[4].trim() == "1"
            val date = parts[5].trim()
            if (key.isBlank() || reps <= 0) return null
            return ExercisePrRecord(
                normalizedKey = key,
                bestWeightKg = weight.coerceAtLeast(0f),
                bestRepsOrSeconds = reps.coerceAtLeast(1),
                bestEstimated1RmKg = rm.coerceAtLeast(0f),
                isTimedSeconds = timed,
                achievedDateIso = date
            )
        }
    }
}

data class GhostTargetAdvice(
    val hasHistory: Boolean,
    val lastSummaryLabel: String,
    val targetSummaryLabel: String,
    val estimated1RmLabel: String?,
    val allTimePrLabel: String?
)

data class PrBreakthroughEvent(
    val exerciseName: String,
    val normalizedKey: String,
    val newBestLabel: String,
    val previousBestLabel: String,
    val estimated1RmKg: Float,
    val improvementTag: String,
    val updatedRecord: ExercisePrRecord
)

enum class WorkoutTimeBudget(
    val id: String,
    val chipLabel: String,
    val title: String,
    val targetMinutes: Int,
    val maxExercises: Int,
    val maxSetsPerExercise: Int,
    val recommendedRestSec: Int
) {
    FULL_PLAN(
        id = "FULL_PLAN",
        chipLabel = "Full Plan",
        title = "Scheduled Plan",
        targetMinutes = 0,
        maxExercises = 12,
        maxSetsPerExercise = 6,
        recommendedRestSec = 90
    ),
    EXPRESS_15(
        id = "EXPRESS_15",
        chipLabel = "15m",
        title = "15m Express",
        targetMinutes = 15,
        maxExercises = 3,
        maxSetsPerExercise = 2,
        recommendedRestSec = 45
    ),
    FOCUSED_30(
        id = "FOCUSED_30",
        chipLabel = "30m",
        title = "30m Focused",
        targetMinutes = 30,
        maxExercises = 4,
        maxSetsPerExercise = 3,
        recommendedRestSec = 60
    ),
    FULL_45(
        id = "FULL_45",
        chipLabel = "45m",
        title = "45m Complete",
        targetMinutes = 45,
        maxExercises = 6,
        maxSetsPerExercise = 4,
        recommendedRestSec = 75
    );

    companion object {
        fun fromId(raw: String?): WorkoutTimeBudget =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: FULL_PLAN
    }
}

data class BarbellPlateSpec(
    val weightValue: Float,
    val label: String,
    val colorHex: Long,
    val heightRatio: Float
)

data class PlateCount(
    val spec: BarbellPlateSpec,
    val countPerSide: Int
)

data class PlateCalculationResult(
    val targetTotal: Float,
    val achievableTotal: Float,
    val barWeight: Float,
    val perSideLoad: Float,
    val platesPerSide: List<PlateCount>,
    val unitLabel: String,
    val remainderPerSide: Float
) {
    fun formatPerSideSummary(): String {
        if (platesPerSide.isEmpty()) return "Empty bar ($barWeight $unitLabel)"
        return platesPerSide.joinToString(" + ") { "${it.countPerSide}×${it.spec.label}" }
    }
}

data class WarmupRampStep(
    val stepIndex: Int,
    val label: String,
    val loadValue: Float,
    val unitLabel: String,
    val repsTarget: Int,
    val percentLabel: String,
    val note: String
)

/**
 * Pure domain math engine for Sprint 2 athletic progression:
 * - Estimated 1RM (Epley formula)
 * - Beat-Last-Week Ghost Targets
 * - Real-time Personal Record (PR) detection
 * - 15m / 30m / 45m Time-Budget Workout Reshaper
 * - Barbell Plate Calculator + Smart Warm-Up Ramp
 */
object WorkoutPerformanceEngine {

    private const val KG_TO_LB = 2.2046226f

    private val METRIC_PLATES = listOf(
        BarbellPlateSpec(25f, "25", 0xFFDC2626L, 1.00f),
        BarbellPlateSpec(20f, "20", 0xFF2563EBL, 0.96f),
        BarbellPlateSpec(15f, "15", 0xFFEAB308L, 0.88f),
        BarbellPlateSpec(10f, "10", 0xFF16A34AL, 0.80f),
        BarbellPlateSpec(5f, "5", 0xFF94A3B8L, 0.68f),
        BarbellPlateSpec(2.5f, "2.5", 0xFF475569L, 0.58f),
        BarbellPlateSpec(1.25f, "1.25", 0xFF64748BL, 0.50f)
    )

    private val IMPERIAL_PLATES = listOf(
        BarbellPlateSpec(45f, "45", 0xFF2563EBL, 1.00f),
        BarbellPlateSpec(35f, "35", 0xFFEAB308L, 0.92f),
        BarbellPlateSpec(25f, "25", 0xFF16A34AL, 0.84f),
        BarbellPlateSpec(10f, "10", 0xFF94A3B8L, 0.72f),
        BarbellPlateSpec(5f, "5", 0xFF475569L, 0.62f),
        BarbellPlateSpec(2.5f, "2.5", 0xFF64748BL, 0.52f)
    )

    /**
     * Dampened Epley 1RM formula:
     * - Standard Epley weight * (1 + reps / 30) for 1..12 reps (validated strength/hypertrophy zone).
     * - Above 12 reps, marginal reps are dampened by 50% so 25–30 rep endurance sets don't
     *   artificially inflate estimated 1RM by 25–30%.
     * Returns 0f for unweighted/timed movements.
     */
    fun computeEstimated1RmKg(weightKg: Float, reps: Int, isTimedSeconds: Boolean = false): Float {
        if (isTimedSeconds || weightKg <= 0f || reps <= 0) return 0f
        if (reps == 1) return roundToHalf(weightKg)
        val cappedReps = reps.coerceAtMost(30)
        val effectiveReps = if (cappedReps <= 12) {
            cappedReps.toFloat()
        } else {
            12f + (cappedReps - 12) * 0.5f
        }
        val raw = weightKg * (1f + effectiveReps / 30f)
        return roundToHalf(raw)
    }

    fun formatWeightValue(weightKg: Float, useMetricUnits: Boolean): String {
        val value = if (useMetricUnits) weightKg else weightKg * KG_TO_LB
        val rounded = roundToHalf(value)
        val unit = if (useMetricUnits) "kg" else "lb"
        return if (abs(rounded - rounded.roundToInt()) < 0.05f) {
            "${rounded.roundToInt()} $unit"
        } else {
            String.format(java.util.Locale.US, "%.1f %s", rounded, unit)
        }
    }

    fun formatSetPerformance(
        weightKg: Float,
        repsOrSeconds: Int,
        isTimedSeconds: Boolean,
        useMetricUnits: Boolean
    ): String {
        return when {
            isTimedSeconds && weightKg > 0.5f ->
                "${formatWeightValue(weightKg, useMetricUnits)} × ${repsOrSeconds}s"
            isTimedSeconds ->
                "${repsOrSeconds}s hold"
            weightKg > 0.5f ->
                "${formatWeightValue(weightKg, useMetricUnits)} × $repsOrSeconds"
            else ->
                "$repsOrSeconds reps"
        }
    }

    /**
     * Builds the Beat-Last-Week Ghost Target banner for the currently active exercise.
     */
    fun buildGhostTargetAdvice(
        exerciseName: String,
        lastLog: ExerciseLastLog?,
        prRecord: ExercisePrRecord?,
        useMetricUnits: Boolean
    ): GhostTargetAdvice {
        val prLabel = prRecord?.let { pr ->
            formatSetPerformance(
                weightKg = pr.bestWeightKg,
                repsOrSeconds = pr.bestRepsOrSeconds,
                isTimedSeconds = pr.isTimedSeconds,
                useMetricUnits = useMetricUnits
            )
        }
        val rmLabel = prRecord?.takeIf { !it.isTimedSeconds && it.bestEstimated1RmKg > 0f }?.let { pr ->
            "Est. 1RM ${formatWeightValue(pr.bestEstimated1RmKg, useMetricUnits)}"
        } ?: lastLog?.takeIf { !it.isTimedSeconds && it.loadKg > 0f }?.let { log ->
            val est = computeEstimated1RmKg(log.loadKg, log.repsOrSeconds, false)
            if (est > 0f) "Est. 1RM ${formatWeightValue(est, useMetricUnits)}" else null
        }

        if (lastLog == null || lastLog.repsOrSeconds <= 0) {
            return GhostTargetAdvice(
                hasHistory = false,
                lastSummaryLabel = "First logged baseline",
                targetSummaryLabel = "Complete Set 1 cleanly to lock your benchmark",
                estimated1RmLabel = rmLabel,
                allTimePrLabel = prLabel
            )
        }

        val lastLabel = formatSetPerformance(
            weightKg = lastLog.loadKg,
            repsOrSeconds = lastLog.repsOrSeconds,
            isTimedSeconds = lastLog.isTimedSeconds,
            useMetricUnits = useMetricUnits
        )

        val targetLabel = when {
            lastLog.isTimedSeconds -> {
                val nextSec = lastLog.repsOrSeconds + 5
                if (lastLog.loadKg > 0.5f) {
                    "${formatWeightValue(lastLog.loadKg, useMetricUnits)} × ${nextSec}s (+5s)"
                } else {
                    "${nextSec}s hold (+5s)"
                }
            }
            lastLog.loadKg > 0.5f -> {
                if (lastLog.repsOrSeconds >= 12) {
                    val nextWeightLabel = if (useMetricUnits) {
                        // Proportional increment: +1.0 kg on light isolations (<15 kg), +2.5 kg on heavier lifts
                        val incKg = if (lastLog.loadKg < 15f) 1.0f else 2.5f
                        formatWeightValue(roundToHalf(lastLog.loadKg + incKg), true)
                    } else {
                        // Compute clean imperial increments directly in lb (+2.5 lb light / +5 lb heavy)
                        val currentLb = roundToHalf(lastLog.loadKg * KG_TO_LB)
                        val incLb = if (lastLog.loadKg < 15f) 2.5f else 5.0f
                        val nextLb = roundToHalf(currentLb + incLb)
                        if (abs(nextLb - nextLb.roundToInt()) < 0.05f) {
                            "${nextLb.roundToInt()} lb"
                        } else {
                            String.format(java.util.Locale.US, "%.1f lb", nextLb)
                        }
                    }
                    "$nextWeightLabel × ${lastLog.repsOrSeconds - 2}"
                } else {
                    "${formatWeightValue(lastLog.loadKg, useMetricUnits)} × ${lastLog.repsOrSeconds + 1} (+1 rep)"
                }
            }
            else -> {
                "${lastLog.repsOrSeconds + 1} reps (+1 rep)"
            }
        }

        return GhostTargetAdvice(
            hasHistory = true,
            lastSummaryLabel = lastLabel,
            targetSummaryLabel = targetLabel,
            estimated1RmLabel = rmLabel,
            allTimePrLabel = prLabel
        )
    }

    /**
     * Evaluates a newly logged set against the user's previous PR record.
     * - If the user has NO prior PR record, returns null for celebration (stores baseline silently)
     *   UNLESS `existingPr != null` and the new set meaningfully beats it!
     * - Returns both the updated PR record to persist and an optional [PrBreakthroughEvent] when a prior record was beaten.
     */
    fun evaluateSetForPr(
        exerciseName: String,
        normalizedKey: String,
        weightKg: Float,
        repsOrSeconds: Int,
        isTimedSeconds: Boolean,
        dateIso: String,
        existingPr: ExercisePrRecord?,
        useMetricUnits: Boolean
    ): Pair<ExercisePrRecord?, PrBreakthroughEvent?> {
        if (normalizedKey.isBlank() || repsOrSeconds <= 0) return null to null
        val safeLoad = weightKg.coerceAtLeast(0f)
        val new1Rm = computeEstimated1RmKg(safeLoad, repsOrSeconds, isTimedSeconds)
        val candidate = ExercisePrRecord(
            normalizedKey = normalizedKey,
            bestWeightKg = safeLoad,
            bestRepsOrSeconds = repsOrSeconds,
            bestEstimated1RmKg = new1Rm,
            isTimedSeconds = isTimedSeconds,
            achievedDateIso = dateIso
        )

        // First time logging this exercise -> silently establish baseline PR without false celebration spam
        if (existingPr == null) {
            return candidate to null
        }

        val brokeRecord: Boolean
        val improvementTag: String

        if (isTimedSeconds) {
            val betterWeight = safeLoad > existingPr.bestWeightKg + 0.4f && repsOrSeconds >= existingPr.bestRepsOrSeconds
            val betterTime = repsOrSeconds > existingPr.bestRepsOrSeconds && safeLoad >= existingPr.bestWeightKg - 0.1f
            brokeRecord = betterWeight || betterTime
            improvementTag = when {
                betterWeight -> "+${formatWeightValue(safeLoad - existingPr.bestWeightKg, useMetricUnits)}"
                betterTime -> "+${repsOrSeconds - existingPr.bestRepsOrSeconds}s"
                else -> ""
            }
        } else if (safeLoad > 0.5f || existingPr.bestWeightKg > 0.5f) {
            val prev1Rm = existingPr.bestEstimated1RmKg.takeIf { it > 0f }
                ?: computeEstimated1RmKg(existingPr.bestWeightKg, existingPr.bestRepsOrSeconds, false)
            val better1Rm = new1Rm > prev1Rm + 0.4f
            val sameLoadMoreReps = abs(safeLoad - existingPr.bestWeightKg) <= 0.4f &&
                repsOrSeconds > existingPr.bestRepsOrSeconds
            // Heavier load only counts as a PR if it matches/beats 1RM (prevents 62.5kg×1 overriding 60kg×12)
            val heavierAtMatchedStrength = safeLoad > existingPr.bestWeightKg + 0.4f &&
                new1Rm >= prev1Rm - 0.4f
            brokeRecord = better1Rm || sameLoadMoreReps || heavierAtMatchedStrength
            improvementTag = when {
                safeLoad > existingPr.bestWeightKg + 0.4f && brokeRecord ->
                    "+${formatWeightValue(safeLoad - existingPr.bestWeightKg, useMetricUnits)} load"
                sameLoadMoreReps ->
                    "+${repsOrSeconds - existingPr.bestRepsOrSeconds} rep${if (repsOrSeconds - existingPr.bestRepsOrSeconds > 1) "s" else ""}"
                better1Rm ->
                    "+${formatWeightValue(new1Rm - prev1Rm, useMetricUnits)} 1RM"
                else -> ""
            }
        } else {
            // Bodyweight reps
            brokeRecord = repsOrSeconds > existingPr.bestRepsOrSeconds
            val diff = repsOrSeconds - existingPr.bestRepsOrSeconds
            improvementTag = if (diff > 0) "+$diff rep${if (diff > 1) "s" else ""}" else ""
        }

        if (!brokeRecord) return null to null

        val prevLabel = formatSetPerformance(
            weightKg = existingPr.bestWeightKg,
            repsOrSeconds = existingPr.bestRepsOrSeconds,
            isTimedSeconds = existingPr.isTimedSeconds,
            useMetricUnits = useMetricUnits
        )
        val newLabel = formatSetPerformance(
            weightKg = safeLoad,
            repsOrSeconds = repsOrSeconds,
            isTimedSeconds = isTimedSeconds,
            useMetricUnits = useMetricUnits
        )

        // Always persist the ACTUAL paired (weight, reps, 1RM) of the PR-winning set —
        // never splice maxWeight from one session with reps from another ("Franken-PR").
        val updatedPr = ExercisePrRecord(
            normalizedKey = normalizedKey,
            bestWeightKg = safeLoad,
            bestRepsOrSeconds = repsOrSeconds,
            bestEstimated1RmKg = new1Rm,
            isTimedSeconds = isTimedSeconds,
            achievedDateIso = dateIso
        )

        return updatedPr to PrBreakthroughEvent(
            exerciseName = exerciseName,
            normalizedKey = normalizedKey,
            newBestLabel = newLabel,
            previousBestLabel = prevLabel,
            estimated1RmKg = updatedPr.bestEstimated1RmKg,
            improvementTag = improvementTag,
            updatedRecord = updatedPr
        )
    }

    /**
     * Reshapes any exercise list cleanly to fit a 15m / 30m / 45m time budget
     * while preserving top priority compound movements first.
     */
    fun reshapeExercisesForBudget(
        exercises: List<CombatExerciseSpec>,
        budget: WorkoutTimeBudget
    ): List<CombatExerciseSpec> {
        if (budget == WorkoutTimeBudget.FULL_PLAN || exercises.isEmpty()) return exercises
        return exercises
            .take(budget.maxExercises.coerceAtLeast(1))
            .map { spec ->
                spec.copy(
                    totalSets = spec.totalSets.coerceAtMost(budget.maxSetsPerExercise).coerceAtLeast(1)
                )
            }
    }

    fun estimateDurationMinutes(
        exercises: List<CombatExerciseSpec>,
        budget: WorkoutTimeBudget,
        includeWarmupAndStretch: Boolean
    ): Int {
        if (budget != WorkoutTimeBudget.FULL_PLAN) {
            return budget.targetMinutes
        }
        val totalSets = exercises.sumOf { it.totalSets }.coerceAtLeast(1)
        val rawMins = (totalSets * 2.1f).roundToInt() + if (includeWarmupAndStretch) 5 else 0
        return rawMins.coerceIn(10, 65)
    }

    /**
     * Solves exact per-side barbell plate loading for a target total weight (kg or lb).
     */
    fun calculateBarbellPlates(
        targetTotalWeight: Float,
        barWeight: Float,
        useMetricUnits: Boolean
    ): PlateCalculationResult {
        val unitLabel = if (useMetricUnits) "kg" else "lb"
        val safeBar = barWeight.coerceAtLeast(0f)
        val safeTarget = targetTotalWeight.coerceAtLeast(safeBar)
        val platesCatalog = if (useMetricUnits) METRIC_PLATES else IMPERIAL_PLATES
        var remainingPerSide = ((safeTarget - safeBar) / 2f).coerceAtLeast(0f)
        val resultPlates = mutableListOf<PlateCount>()

        platesCatalog.forEach { plate ->
            if (remainingPerSide + 0.001f >= plate.weightValue) {
                val count = ((remainingPerSide + 0.001f) / plate.weightValue).toInt()
                if (count > 0) {
                    resultPlates.add(PlateCount(plate, count))
                    remainingPerSide -= count * plate.weightValue
                }
            }
        }

        val loadedPerSide = resultPlates.sumOf { (it.spec.weightValue * it.countPerSide).toDouble() }.toFloat()
        val achievableTotal = safeBar + loadedPerSide * 2f

        return PlateCalculationResult(
            targetTotal = safeTarget,
            achievableTotal = achievableTotal,
            barWeight = safeBar,
            perSideLoad = loadedPerSide,
            platesPerSide = resultPlates,
            unitLabel = unitLabel,
            remainderPerSide = remainingPerSide.coerceAtLeast(0f)
        )
    }

    /**
     * Generates a 3-step progressive warm-up ramp leading cleanly into the user's working set weight.
     */
    fun buildWarmupRamp(
        workingTotalWeight: Float,
        barWeight: Float,
        useMetricUnits: Boolean
    ): List<WarmupRampStep> {
        val unit = if (useMetricUnits) "kg" else "lb"
        val stepIncrement = if (useMetricUnits) 2.5f else 5f
        val safeBar = barWeight.coerceAtLeast(if (useMetricUnits) 5f else 10f)
        val safeWork = workingTotalWeight.coerceAtLeast(safeBar)

        fun roundToStep(value: Float): Float {
            val clamped = value.coerceIn(safeBar, safeWork)
            return ((clamped / stepIncrement).roundToInt() * stepIncrement).coerceAtLeast(safeBar)
        }

        val set1Load = safeBar
        val set2Load = roundToStep(safeWork * 0.55f)
        val set3Load = roundToStep(safeWork * 0.78f)

        return listOf(
            WarmupRampStep(
                stepIndex = 1,
                label = "Groove Pattern",
                loadValue = set1Load,
                unitLabel = unit,
                repsTarget = 10,
                percentLabel = "Bar",
                note = "Controlled tempo — open joints & dial bar path"
            ),
            WarmupRampStep(
                stepIndex = 2,
                label = "Neural Primer",
                loadValue = set2Load,
                unitLabel = unit,
                repsTarget = 6,
                percentLabel = "55%",
                note = "Crisp, explosive concentric — zero fatigue"
            ),
            WarmupRampStep(
                stepIndex = 3,
                label = "Potentiation Set",
                loadValue = set3Load,
                unitLabel = unit,
                repsTarget = 3,
                percentLabel = "78%",
                note = "Brace core like working load — rest 90s then attack"
            )
        )
    }

    private fun roundToHalf(value: Float): Float =
        ((value * 2f).roundToInt() / 2f).coerceAtLeast(0f)
}
