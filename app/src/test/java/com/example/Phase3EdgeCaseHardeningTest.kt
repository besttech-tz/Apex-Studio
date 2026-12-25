package com.example

import com.example.data.ApexBackupManager
import com.example.data.local.CalibrationProfileState
import com.example.domain.BiologicalSex
import com.example.domain.CalibrationCalculator
import com.example.domain.CurrentBfBracket
import com.example.domain.ExercisePrRecord
import com.example.domain.ExperienceLevel
import com.example.domain.GoalBfBracket
import com.example.domain.SavedGoToMeal
import com.example.domain.UnitFormatter
import com.example.domain.WeeklyFrequency
import com.example.domain.WeeklySchedulePlanner
import com.example.domain.WorkoutPerformanceEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.util.Locale

/**
 * Phase 3 Edge-Case & Integrity Hardening Test Suite:
 * Verifies Streak Freeze bridging without fake inflation, locale-independent & NaN-safe unit
 * formatting, NaN/Infinity resilience in CalibrationCalculator & ApexBackupManager, and EZ-bar
 * warm-up ramp + plate loading accuracy.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase3EdgeCaseHardeningTest {

    @Test
    fun streakFreeze_zeroWorkouts_neverCreatesFakeOneDayStreak() {
        val friday = LocalDate.of(2026, 5, 15) // Friday (ISO 5)
        val streak = WeeklySchedulePlanner.computeStreakDays(
            completedDatesIso = emptySet(),
            restDaysIso = setOf(7),
            today = friday,
            protectedDatesIso = setOf(friday.toString(), friday.minusDays(1).toString())
        )
        assertEquals("0 workouts + freeze must never fabricate a 1-day streak", 0, streak)
    }

    @Test
    fun streakFreeze_bridgesMissedTrainingDayWithoutInflatingCount() {
        val mon = LocalDate.of(2026, 5, 11) // ISO 1
        val tue = LocalDate.of(2026, 5, 12) // ISO 2
        val wed = LocalDate.of(2026, 5, 13) // ISO 3
        val thu = LocalDate.of(2026, 5, 14) // ISO 4 (missed training day)
        val fri = LocalDate.of(2026, 5, 15) // ISO 5 (today, not yet logged)

        val completed = setOf(mon.toString(), tue.toString(), wed.toString())

        // With Thursday protected by Streak Freeze, streak stays at 3 (NOT 4)
        val preservedStreak = WeeklySchedulePlanner.computeStreakDays(
            completedDatesIso = completed,
            restDaysIso = setOf(7),
            today = fri,
            protectedDatesIso = setOf(thu.toString())
        )
        assertEquals("Streak Freeze should preserve 3-day streak without inflating to 4", 3, preservedStreak)

        // Without Streak Freeze on Thursday (a non-rest training day), streak breaks to 0
        val brokenStreak = WeeklySchedulePlanner.computeStreakDays(
            completedDatesIso = completed,
            restDaysIso = setOf(7),
            today = fri,
            protectedDatesIso = emptySet()
        )
        assertEquals("Unprotected missed training day should break streak to 0", 0, brokenStreak)
    }

    @Test
    fun unitFormatter_isLocaleIndependentAndNaNSafe() {
        val originalLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            assertEquals("75.5 kg", UnitFormatter.formatWeightOneDecimal(75.5f, useMetric = true))
            assertEquals("166.4 lb", UnitFormatter.formatWeightOneDecimal(75.5f, useMetric = false))
            assertEquals("85.2 cm", UnitFormatter.formatWaist(85.2f, useMetric = true))
            assertEquals("33.5 in", UnitFormatter.formatWaist(85.2f, useMetric = false))

            // NaN, Infinity, and negative inputs never throw and clamp cleanly to 0
            assertEquals("0.0 kg", UnitFormatter.formatWeightOneDecimal(Float.NaN, useMetric = true))
            assertEquals("0.0 lb", UnitFormatter.formatWeightOneDecimal(Float.POSITIVE_INFINITY, useMetric = false))
            assertEquals("0 kg", UnitFormatter.formatWeightRounded(-12f, useMetric = true))
            assertEquals("0 cm", UnitFormatter.formatHeight(Float.NaN, useMetric = true))
            assertEquals("0.0 cm", UnitFormatter.formatWaist(Float.NEGATIVE_INFINITY, useMetric = true))
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun calibrationCalculator_handlesNaNInfinityAndExtremeAgesSafely() {
        val maleBracket = CurrentBfBracket.entries.first { it.sex == BiologicalSex.MALE }
        val report = CalibrationCalculator.computeGapReport(
            weightKg = Float.NaN,
            heightCm = Float.POSITIVE_INFINITY,
            age = 99,
            currentBracket = maleBracket,
            goalBracket = GoalBfBracket.GOAL_10_12,
            selectedWeakpointIds = emptySet(),
            biologicalSex = BiologicalSex.MALE,
            experienceLevel = ExperienceLevel.INTERMEDIATE,
            daysPerWeek = 4
        )

        assertTrue("BMR must be finite and positive", report.bmrKcal in 900..4000)
        assertTrue("TDEE must be finite and positive", report.estimatedTdeeKcal >= report.bmrKcal)
        assertTrue("Daily calories must be finite and positive", report.caloricDeficitCeilingKcal >= 1200)
        assertTrue("Daily protein must be positive", report.dailyProteinFloorGrams in 60..320)
        assertTrue("Estimated weeks must be finite and non-negative", report.estimatedWeeks.isFinite() && report.estimatedWeeks >= 0f)

        val waterNaN = CalibrationCalculator.dailyWaterTargetMl(Float.NaN)
        val waterInf = CalibrationCalculator.dailyWaterTargetMl(Float.POSITIVE_INFINITY)
        assertTrue("Water target for NaN must clamp cleanly in 2000..4000", waterNaN in 2000..4000)
        assertTrue("Water target for Infinity must clamp cleanly in 2000..4000", waterInf in 2000..4000)
    }

    @Test
    fun backupManager_roundTripPreservesSprintDataAndRejectsCorruptJson() {
        val prRecord = ExercisePrRecord(
            normalizedKey = "barbell_bench_press",
            bestWeightKg = 100f,
            bestRepsOrSeconds = 5,
            bestEstimated1RmKg = 116.7f,
            isTimedSeconds = false,
            achievedDateIso = "2026-05-10"
        )
        val profile = CalibrationProfileState(
            userFirstName = "Alex",
            age = 88,
            bodyweightKg = 78.5f,
            heightCm = 179f,
            lastStreakFreezeIso = "2026-05-14",
            streakFreezesUsedCount = 2,
            exercisePrRecords = mapOf(prRecord.normalizedKey to prRecord),
            savedGoToMeals = listOf(
                SavedGoToMeal(
                    id = "meal_1",
                    name = "Chicken Rice Bowl",
                    proteinGrams = 48,
                    caloriesKcal = 620,
                    mealSlot = "Lunch"
                )
            )
        )

        val exported = ApexBackupManager.exportBackupJson(profile, exportedAtEpochMs = 1_700_000_000_000L)
        val parsedResult = ApexBackupManager.parseBackupJson(exported)
        assertTrue("Valid backup JSON must parse cleanly", parsedResult.isSuccess)

        val restored = parsedResult.getOrThrow()
        assertEquals("Age 88 must be preserved within 16..90 clamp", 88, restored.age)
        assertEquals("2026-05-14", restored.lastStreakFreezeIso)
        assertEquals(2, restored.streakFreezesUsedCount)
        assertEquals(1, restored.exercisePrRecords.size)
        assertEquals("barbell_bench_press", restored.exercisePrRecords.first().normalizedKey)
        assertEquals(1, restored.savedGoToMeals.size)
        assertEquals("Chicken Rice Bowl", restored.savedGoToMeals.first().name)

        // Corrupt JSON and wrong app signature must fail gracefully
        assertTrue(ApexBackupManager.parseBackupJson("{not valid json").isFailure)
        assertTrue(ApexBackupManager.parseBackupJson("""{"app":"OtherApp","schemaVersion":1,"profile":{}}""").isFailure)
        assertTrue(ApexBackupManager.parseBackupJson("""{"app":"ApexCoach","schemaVersion":1}""").isFailure)
    }

    @Test
    fun workoutPerformanceEngine_supportsEzBarWarmupRampAndExactPlateLoading() {
        val ezRamp = WorkoutPerformanceEngine.buildWarmupRamp(
            workingTotalWeight = 25f,
            barWeight = 7.5f,
            useMetricUnits = true
        )
        assertEquals(3, ezRamp.size)
        assertEquals(
            "Step 1 must respect 7.5 kg EZ-bar instead of forcing 10 kg floor",
            7.5f,
            ezRamp[0].loadValue,
            0.01f
        )
        assertTrue(
            "Warm-up steps must be monotonically non-decreasing up to working load",
            ezRamp[0].loadValue <= ezRamp[1].loadValue &&
                ezRamp[1].loadValue <= ezRamp[2].loadValue &&
                ezRamp[2].loadValue <= 25f
        )

        val plateResult = WorkoutPerformanceEngine.calculateBarbellPlates(
            targetTotalWeight = 62.5f,
            barWeight = 20f,
            useMetricUnits = true
        )
        assertEquals(62.5f, plateResult.achievableTotal, 0.01f)
        assertEquals(0f, plateResult.remainderPerSide, 0.01f)
    }
}
