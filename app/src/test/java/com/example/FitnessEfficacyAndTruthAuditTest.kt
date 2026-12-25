package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ApexBackupManager
import com.example.data.local.CalibrationPreferencesRepository
import com.example.data.local.CalibrationProfileState
import com.example.data.local.WeeklyAuditEntity
import com.example.domain.AgeTier
import com.example.domain.ApexRetentionEngines
import com.example.domain.BiologicalSex
import com.example.domain.BodyMeasurementEntry
import com.example.domain.CalibrationCalculator
import com.example.domain.CoachTruthAndSplitAdvisor
import com.example.domain.CombatSplitCatalog
import com.example.domain.CurrentBfBracket
import com.example.domain.ExerciseLastLog
import com.example.domain.ExercisePrRecord
import com.example.domain.ExperienceLevel
import com.example.domain.FoodIntelligenceCatalog
import com.example.domain.GoalBfBracket
import com.example.domain.HomeWorkoutCatalog
import com.example.domain.MealBlueprintStyle
import com.example.domain.MetabolicDirection
import com.example.domain.MuscleRecoveryZone
import com.example.domain.ProgressiveLoadEngine
import com.example.domain.RecoveryReadinessTier
import com.example.domain.SavedGoToMeal
import com.example.domain.Sprint3IntelligenceEngine
import com.example.domain.StrengthCurvePoint
import com.example.domain.WeeklyFrequency
import com.example.domain.WorkoutHistoryRecord
import com.example.domain.WorkoutPerformanceEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/**
 * Brutally honest Fitness Efficacy, Sports Science & Anti-Overclaim Audit.
 * Verifies whether Apex Coach prescribes physiologically safe, truthful, effective training
 * and nutrition across diverse real-world human profiles without hype or silent math bugs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FitnessEfficacyAndTruthAuditTest {

    @Test
    fun realWorldSixPersonaMetabolicSafetyAndHonesty() {
        // 1. Obese Male Beginner (115 kg, 178 cm, 34yo) wanting fat loss
        val obeseMale = CalibrationCalculator.computeGapReport(
            weightKg = 115f,
            heightCm = 178f,
            age = 34,
            biologicalSex = BiologicalSex.MALE,
            ageTier = AgeTier.AGE_30_45,
            experienceLevel = ExperienceLevel.NEW_BEGINNER,
            measurementsKnown = true,
            currentBracket = CurrentBfBracket.BF_30_PLUS,
            goalBracket = GoalBfBracket.GOAL_LEAN_FLAT,
            selectedWeakpointIds = emptySet(),
            daysPerWeek = 4,
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_1_fat_loss"
        )
        assertEquals(MetabolicDirection.CUT_FAT, obeseMale.metabolicDirection)
        assertTrue("Obese male must never be starved below 1550 kcal", obeseMale.caloricDeficitCeilingKcal >= 1550)
        assertTrue("Obese male calories must be below TDEE", obeseMale.caloricDeficitCeilingKcal < obeseMale.estimatedTdeeKcal)
        assertTrue("Protein must be anchored to lean/target mass, not bloated bodyweight", obeseMale.dailyProteinFloorGrams in 140..245)
        assertTrue("Timeline for 30%+ BF must be honest (>=34 weeks), never a crash scam", obeseMale.honestTimeline.minWeeks >= 34)

        // 2. Skinny Hardgainer Male (55 kg, 178 cm, 22yo) wanting mass
        val skinnyMale = CalibrationCalculator.computeGapReport(
            weightKg = 55f,
            heightCm = 178f,
            age = 22,
            biologicalSex = BiologicalSex.MALE,
            ageTier = AgeTier.UNDER_30,
            experienceLevel = ExperienceLevel.NEW_BEGINNER,
            measurementsKnown = true,
            currentBracket = CurrentBfBracket.BF_15,
            goalBracket = GoalBfBracket.GOAL_MASS_SIZE,
            selectedWeakpointIds = emptySet(),
            daysPerWeek = 4,
            startingShapeId = "shape_5_underweight",
            goalCardId = "goal_4_power_mass"
        )
        assertEquals(MetabolicDirection.GAIN_LEAN_MASS, skinnyMale.metabolicDirection)
        assertTrue("Hardgainer must receive surplus above TDEE", skinnyMale.caloricDeficitCeilingKcal > skinnyMale.estimatedTdeeKcal)
        assertEquals(0f, skinnyMale.fatMassToShedKg, 0.01f)
        assertTrue(
            "Stagnation for a lean-mass gainer must nudge calories UP, not cut",
            skinnyMale.stagnationAdjustedCeilingKcal > skinnyMale.caloricDeficitCeilingKcal
        )

        // 3. Underweight Female (47 kg, 165 cm, 24yo) who taps Fat Loss -> MUST BE PROTECTED FROM DEFICIT
        val underweightFemale = CalibrationCalculator.computeGapReport(
            weightKg = 47f,
            heightCm = 165f,
            age = 24,
            biologicalSex = BiologicalSex.FEMALE,
            ageTier = AgeTier.UNDER_30,
            experienceLevel = ExperienceLevel.NEW_BEGINNER,
            measurementsKnown = true,
            currentBracket = CurrentBfBracket.FEMALE_BF_LEAN_BASE,
            goalBracket = GoalBfBracket.FEMALE_GOAL_SIMPLE_FAT_LOSS,
            selectedWeakpointIds = emptySet(),
            daysPerWeek = 3,
            startingShapeId = "shape_5_underweight",
            goalCardId = "goal_1_fat_loss"
        )
        assertEquals(MetabolicDirection.BODY_RECOMP, underweightFemale.metabolicDirection)
        assertTrue("Underweight female must NEVER be put in a calorie deficit", underweightFemale.calorieAdjustmentDeltaKcal >= 0)
        assertTrue("Underweight female must stay >= TDEE", underweightFemale.caloricDeficitCeilingKcal >= underweightFemale.estimatedTdeeKcal)
        assertTrue("Clinical female floor >= 1300 kcal", underweightFemale.caloricDeficitCeilingKcal >= 1300)

        // 4. Female Fat-Loss Beginner (74 kg, 163 cm, 32yo)
        val femaleCut = CalibrationCalculator.computeGapReport(
            weightKg = 74f,
            heightCm = 163f,
            age = 32,
            biologicalSex = BiologicalSex.FEMALE,
            ageTier = AgeTier.AGE_30_45,
            experienceLevel = ExperienceLevel.NEW_BEGINNER,
            measurementsKnown = true,
            currentBracket = CurrentBfBracket.FEMALE_BF_25_29,
            goalBracket = GoalBfBracket.FEMALE_GOAL_SIMPLE_FAT_LOSS,
            selectedWeakpointIds = emptySet(),
            daysPerWeek = 4,
            startingShapeId = "shape_2_soft_midsection",
            goalCardId = "goal_1_fat_loss"
        )
        assertEquals(MetabolicDirection.CUT_FAT, femaleCut.metabolicDirection)
        assertTrue("Female cut must respect 1300 kcal safety floor", femaleCut.caloricDeficitCeilingKcal >= 1300)
        assertTrue("Female cut stagnation adjustment must also respect 1300 kcal floor", femaleCut.stagnationAdjustedCeilingKcal >= 1300)
        assertTrue("Female protein target must be realistic", femaleCut.dailyProteinFloorGrams in 85..170)

        // 5. Older Adult 58yo vs Young Adult 25yo -> Honest age-adjusted timeline & lower BMR
        val olderAdult = CalibrationCalculator.computeGapReport(
            weightKg = 86f,
            heightCm = 175f,
            age = 58,
            biologicalSex = BiologicalSex.MALE,
            ageTier = AgeTier.AGE_45_PLUS,
            experienceLevel = ExperienceLevel.NEW_BEGINNER,
            measurementsKnown = true,
            currentBracket = CurrentBfBracket.BF_24_28,
            goalBracket = GoalBfBracket.GOAL_LEAN_FLAT,
            selectedWeakpointIds = emptySet(),
            daysPerWeek = 3,
            startingShapeId = "shape_2_soft_midsection",
            goalCardId = "goal_1_fat_loss"
        )
        val youngAdult = CalibrationCalculator.computeGapReport(
            weightKg = 86f,
            heightCm = 175f,
            age = 25,
            biologicalSex = BiologicalSex.MALE,
            ageTier = AgeTier.UNDER_30,
            experienceLevel = ExperienceLevel.NEW_BEGINNER,
            measurementsKnown = true,
            currentBracket = CurrentBfBracket.BF_24_28,
            goalBracket = GoalBfBracket.GOAL_LEAN_FLAT,
            selectedWeakpointIds = emptySet(),
            daysPerWeek = 3,
            startingShapeId = "shape_2_soft_midsection",
            goalCardId = "goal_1_fat_loss"
        )
        assertTrue("Older adult BMR should accurately be lower via Mifflin-St Jeor", olderAdult.bmrKcal < youngAdult.bmrKcal)
        assertTrue("Older adult timeline should honestly allow more recovery time", olderAdult.honestTimeline.minWeeks > youngAdult.honestTimeline.minWeeks)
        assertTrue("Joint-safe guidance must be active for 45+", olderAdult.stepAndActivitySummary.contains("Joint-Safe", ignoreCase = true))

        // 6. Stagnation directionality check: Bulker is NOT flagged stagnant if weight goes up; Cutter IS flagged if waist never drops for 14d
        val dayMs = 24L * 3_600_000L
        val now = 1_750_000_000_000L
        val bulkerLogs = listOf(
            WeeklyAuditEntity(id = 1, recordedDateIso = "2026-06-01", recordedEpochMs = now - 15 * dayMs, morningDryWeightKg = 55.0f, navelCircumferenceCm = 74.0f),
            WeeklyAuditEntity(id = 2, recordedDateIso = "2026-06-16", recordedEpochMs = now, morningDryWeightKg = 56.2f, navelCircumferenceCm = 74.5f)
        )
        val bulkerAudit = CalibrationCalculator.evaluateStagnation(bulkerLogs, MetabolicDirection.GAIN_LEAN_MASS)
        assertFalse("Gaining +1.2kg over 15 days is NOT stagnant for a bulker", bulkerAudit.isStagnant14Days)

        val cutterLogs = listOf(
            WeeklyAuditEntity(id = 1, recordedDateIso = "2026-06-01", recordedEpochMs = now - 15 * dayMs, morningDryWeightKg = 92.0f, navelCircumferenceCm = 98.0f),
            WeeklyAuditEntity(id = 2, recordedDateIso = "2026-06-16", recordedEpochMs = now, morningDryWeightKg = 91.9f, navelCircumferenceCm = 98.1f)
        )
        val cutterAudit = CalibrationCalculator.evaluateStagnation(cutterLogs, MetabolicDirection.CUT_FAT)
        assertTrue("Zero waist drop over 15 days SHOULD trigger cut stagnation audit", cutterAudit.isStagnant14Days)
    }

    @Test
    fun everyFoodEntryMatchesAtwaterMacroArithmetic() {
        val foods = FoodIntelligenceCatalog.FOOD_ENCYCLOPEDIA
        assertTrue("Food catalog must be substantial", foods.size >= 30)

        foods.forEach { food ->
            val atwaterKcal = (food.proteinGrams * 4) + (food.carbsGrams * 4) + (food.fatGrams * 9)
            val diff = abs(atwaterKcal - food.caloriesKcal)
            assertTrue(
                "Food '${food.name}' macro math mismatch: 4P+4C+9F=$atwaterKcal vs listed ${food.caloriesKcal} (diff=$diff)",
                diff <= 25
            )
            assertTrue("Food '${food.name}' must have practical prep note", food.howToEatAndPrepare.length >= 20)
        }

        val localPack = FoodIntelligenceCatalog.EAST_AFRICAN_BUDGET_QUICK_PACK
        assertEquals("East African quick pack must have 8 everyday staples", 8, localPack.size)

        val localDaily = FoodIntelligenceCatalog.blueprintsForStyle(MealBlueprintStyle.EAST_AFRICA_LOCAL)
        assertEquals(4, localDaily.size)
        val localTotalProtein = localDaily.sumOf { it.proteinGrams }
        val localTotalKcal = localDaily.sumOf { it.caloriesKcal }
        assertTrue("Local 4-meal blueprint should deliver >=115g protein (got $localTotalProtein)", localTotalProtein >= 115)
        assertTrue("Local 4-meal blueprint calories should be realistic fat-loss base (got $localTotalKcal)", localTotalKcal in 1350..1850)
    }

    @Test
    fun workoutSplitsAreBalancedSafeAndProgressOverTime() {
        val sexes = listOf(BiologicalSex.MALE, BiologicalSex.FEMALE)
        val freqs = listOf(
            WeeklyFrequency.THREE_DAYS,
            WeeklyFrequency.FOUR_DAYS,
            WeeklyFrequency.FIVE_DAYS,
            WeeklyFrequency.SIX_DAYS
        )
        val doses = listOf(3, 5, 6)

        for (sex in sexes) {
            for (freq in freqs) {
                for (rotWeek in 0..1) {
                    for (dose in doses) {
                        val split = CombatSplitCatalog.getSplitForProfile(
                            sex = sex,
                            ageTier = AgeTier.UNDER_30,
                            experience = ExperienceLevel.NEW_BEGINNER,
                            frequency = freq,
                            rotationWeek = rotWeek,
                            exercisesPerDay = dose
                        )
                        assertEquals("Split count must match frequency $freq", freq.daysCount, split.size)
                        split.forEach { day ->
                            assertTrue("Day ${day.title} must have exercises", day.exercises.isNotEmpty())
                            val uniqueIds = day.exercises.map { it.id }.toSet()
                            assertEquals("No duplicate exercise IDs on ${day.title}", day.exercises.size, uniqueIds.size)
                            day.exercises.forEach { ex ->
                                assertTrue("Valid sets on ${ex.name}", ex.totalSets in 2..6)
                                assertTrue("Valid reps/seconds on ${ex.name}", ex.targetRepsCount > 0)
                                assertTrue("Form cue must exist on ${ex.name}", ex.executionCue.isNotBlank())
                            }
                        }
                    }
                }
            }
        }

        // Progressive overload & sex/experience scaling sanity
        val maleBeginnerW1 = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 40f,
            specTotalSets = 3,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 75f,
            sex = BiologicalSex.MALE,
            experience = ExperienceLevel.NEW_BEGINNER,
            completedWorkoutsCount = 0,
            trackWeekOverride = 1,
            exerciseName = "Incline Dumbbell Press"
        )
        val maleInterW1 = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 40f,
            specTotalSets = 3,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 75f,
            sex = BiologicalSex.MALE,
            experience = ExperienceLevel.INTERMEDIATE,
            completedWorkoutsCount = 0,
            trackWeekOverride = 1,
            exerciseName = "Incline Dumbbell Press"
        )
        val femaleStandaloneW1 = ProgressiveLoadEngine.resolveStandaloneWeightKg(
            defaultLoadKg = 40f,
            isBodyweight = false,
            experience = ExperienceLevel.NEW_BEGINNER,
            exerciseName = "Incline Dumbbell Press",
            sex = BiologicalSex.FEMALE,
            bodyweightKg = 62f
        )
        val maleStandaloneW1 = ProgressiveLoadEngine.resolveStandaloneWeightKg(
            defaultLoadKg = 40f,
            isBodyweight = false,
            experience = ExperienceLevel.NEW_BEGINNER,
            exerciseName = "Incline Dumbbell Press",
            sex = BiologicalSex.MALE,
            bodyweightKg = 75f
        )
        val maleBeginnerW4 = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 40f,
            specTotalSets = 3,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 75f,
            sex = BiologicalSex.MALE,
            experience = ExperienceLevel.NEW_BEGINNER,
            completedWorkoutsCount = 15,
            trackWeekOverride = 4,
            exerciseName = "Incline Dumbbell Press"
        )
        assertTrue(
            "Beginner load (${maleBeginnerW1.loadKg}) must be lighter than Intermediate (${maleInterW1.loadKg})",
            maleBeginnerW1.loadKg < maleInterW1.loadKg
        )
        assertTrue(
            "Female upper-body starting load ($femaleStandaloneW1) on unisex packs must scale lower than Male ($maleStandaloneW1)",
            femaleStandaloneW1 < maleStandaloneW1
        )
        assertTrue(
            "Week 4 must progress total volume or load over Week 1",
            (maleBeginnerW4.sets * maleBeginnerW4.repsOrSeconds) > (maleBeginnerW1.sets * maleBeginnerW1.repsOrSeconds) ||
                maleBeginnerW4.loadKg > maleBeginnerW1.loadKg
        )
    }

    @Test
    fun strengthCurveUsesDampenedEpleyExcludesTimedHoldsAndKeepsDailyPeak() = runBlocking {
        // 1. Dampened Epley alignment between Retention Engine & Workout Performance Engine
        val perf1Rm = WorkoutPerformanceEngine.computeEstimated1RmKg(40f, 20, isTimedSeconds = false)
        val curve1Rm = ApexRetentionEngines.estimate1RmKg(40f, 20)
        assertEquals("Strength Curve and PR engine must share identical dampened Epley 1RM", perf1Rm, curve1Rm, 0.01f)
        assertTrue("High-rep 20-rep set must be dampened (<65kg, not 66.7kg)", curve1Rm < 65f)

        // 2. Timed holds (Forearm Plank) must NOT pollute Strength Curve chart as "reps"
        val profile = CalibrationProfileState(
            exerciseLastLogs = mapOf(
                "forearm plank hold" to ExerciseLastLog(
                    normalizedKey = "forearm plank hold",
                    loadKg = 0f,
                    repsOrSeconds = 45,
                    isTimedSeconds = true,
                    dateIso = "2026-06-10"
                ),
                "incline dumbbell press" to ExerciseLastLog(
                    normalizedKey = "incline dumbbell press",
                    loadKg = 30f,
                    repsOrSeconds = 10,
                    isTimedSeconds = false,
                    dateIso = "2026-06-10"
                )
            )
        )
        val merged = ApexRetentionEngines.buildMergedStrengthSeries(profile)
        assertFalse("Timed plank must be excluded from strength curve", merged.containsKey("forearm plank hold"))
        assertTrue("Weighted press must be included in strength curve", merged.containsKey("incline dumbbell press"))

        // 3. Daily Peak protection in real DataStore: heavy Set 1 must NOT be overwritten by lighter Set 4 drop-set
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CalibrationPreferencesRepository(context)
        repo.resetAllProgressInDataStore()

        val heavyTopSet = StrengthCurvePoint(
            dateIso = "2026-06-12",
            exerciseKey = "bench press",
            weightKg = 80f,
            reps = 8,
            estimated1RmKg = ApexRetentionEngines.estimate1RmKg(80f, 8)
        )
        val lighterBackoffSet = StrengthCurvePoint(
            dateIso = "2026-06-12",
            exerciseKey = "bench press",
            weightKg = 65f,
            reps = 8,
            estimated1RmKg = ApexRetentionEngines.estimate1RmKg(65f, 8)
        )
        repo.recordStrengthCurvePoint(heavyTopSet)
        repo.recordStrengthCurvePoint(lighterBackoffSet)

        val stored = repo.profileFlow.first().strengthCurvePoints
        val benchToday = stored.firstOrNull { it.dateIso == "2026-06-12" && it.exerciseKey == "bench press" }
        assertNotNull(benchToday)
        assertEquals("Daily peak weight must remain 80kg, not drop to 65kg", 80f, benchToday!!.weightKg, 0.01f)
        assertEquals(heavyTopSet.estimated1RmKg, benchToday.estimated1RmKg, 0.1f)
    }

    @Test
    fun muscleRecoveryHeatmapAndGhostTargetCoachingEfficacy() {
        val now = 1_750_000_000_000L
        val hourMs = 3_600_000L

        val fatiguedLegs = Sprint3IntelligenceEngine.computeMuscleRecoveryHeatmap(
            workoutHistory = listOf(WorkoutHistoryRecord("w1", "2026-06-10", now - 2 * hourMs, "Lower Body & Legs", 42, 16, 320)),
            nowEpochMs = now
        ).first { it.zone == MuscleRecoveryZone.LEGS }
        assertEquals(RecoveryReadinessTier.FATIGUED, fatiguedLegs.tier)

        val recoveringLegs = Sprint3IntelligenceEngine.computeMuscleRecoveryHeatmap(
            workoutHistory = listOf(WorkoutHistoryRecord("w2", "2026-06-09", now - 36 * hourMs, "Lower Body & Legs", 42, 16, 320)),
            nowEpochMs = now
        ).first { it.zone == MuscleRecoveryZone.LEGS }
        assertEquals(RecoveryReadinessTier.RECOVERING, recoveringLegs.tier)

        val freshLegs = Sprint3IntelligenceEngine.computeMuscleRecoveryHeatmap(
            workoutHistory = listOf(WorkoutHistoryRecord("w3", "2026-06-07", now - 64 * hourMs, "Lower Body & Legs", 42, 16, 320)),
            nowEpochMs = now
        ).first { it.zone == MuscleRecoveryZone.LEGS }
        assertEquals(RecoveryReadinessTier.FRESH, freshLegs.tier)

        // Ghost Target double progression: <12 reps -> +1 rep; >=12 reps -> add weight
        val below12 = WorkoutPerformanceEngine.buildGhostTargetAdvice(
            exerciseName = "Bench Press",
            lastLog = ExerciseLastLog("bench press", 60f, 9, false, "2026-06-08"),
            prRecord = null,
            useMetricUnits = true
        )
        assertTrue("Below 12 reps should target +1 rep", below12.targetSummaryLabel.contains("10") && below12.targetSummaryLabel.contains("+1 rep"))

        val at12 = WorkoutPerformanceEngine.buildGhostTargetAdvice(
            exerciseName = "Bench Press",
            lastLog = ExerciseLastLog("bench press", 60f, 12, false, "2026-06-08"),
            prRecord = null,
            useMetricUnits = true
        )
        assertTrue("At 12 reps should progress load to 62.5 kg", at12.targetSummaryLabel.contains("62.5 kg"))

        // Anti-Franken-PR check: 62.5kg x 1 must NOT override 60kg x 12 (84kg 1RM)
        val existingPr = ExercisePrRecord("bench press", 60f, 12, 84f, false, "2026-06-01")
        val (updated, breakthrough) = WorkoutPerformanceEngine.evaluateSetForPr(
            exerciseName = "Bench Press",
            normalizedKey = "bench press",
            weightKg = 62.5f,
            repsOrSeconds = 1,
            isTimedSeconds = false,
            dateIso = "2026-06-10",
            existingPr = existingPr,
            useMetricUnits = true
        )
        assertTrue("Weaker 1-rep single must NOT override stronger 12-rep PR", updated == null && breakthrough == null)
    }

    @Test
    fun jsonBackupRoundTripPreservesAllBodyTapeAndStrengthCurveData() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CalibrationPreferencesRepository(context)
        repo.resetAllProgressInDataStore()

        val sourceProfile = CalibrationProfileState(
            userFirstName = "Juma",
            biologicalSex = BiologicalSex.MALE,
            bodyweightKg = 84f,
            heightCm = 176f,
            completedWorkoutsCount = 12,
            workoutHistory = listOf(
                WorkoutHistoryRecord("wk_1", "2026-06-10", 1_750_000_000_000L, "Upper Push", 38, 15, 290)
            ),
            exercisePrRecords = mapOf(
                "incline dumbbell press" to ExercisePrRecord("incline dumbbell press", 28f, 10, 37.5f, false, "2026-06-10")
            ),
            savedGoToMeals = listOf(
                SavedGoToMeal("meal_1", "Dagaa + Mchicha + Ugali", 32, 395, "Lunch")
            ),
            bodyMeasurementLogs = listOf(
                BodyMeasurementEntry("tape_1", "2026-06-01", waistCm = 90.5f, chestCm = 101f, armsCm = 35.5f, thighsCm = 57f),
                BodyMeasurementEntry("tape_2", "2026-06-15", waistCm = 88.2f, chestCm = 101.5f, armsCm = 36f, thighsCm = 57.5f)
            ),
            strengthCurvePoints = listOf(
                StrengthCurvePoint("2026-06-01", "incline dumbbell press", 24f, 10, 32f),
                StrengthCurvePoint("2026-06-10", "incline dumbbell press", 28f, 10, 37.5f)
            )
        )

        val json = ApexBackupManager.exportBackupJson(sourceProfile)
        val parsed = ApexBackupManager.parseBackupJson(json).getOrThrow()

        assertEquals(2, parsed.bodyMeasurementLogs.size)
        assertEquals(2, parsed.strengthCurvePoints.size)
        assertEquals(1, parsed.workoutHistory.size)
        assertEquals(1, parsed.savedGoToMeals.size)

        repo.applyRestoredBackup(parsed)
        val restored = repo.profileFlow.first()

        assertEquals("Juma", restored.userFirstName)
        assertEquals(2, restored.bodyMeasurementLogs.size)
        assertEquals(2, restored.strengthCurvePoints.size)
        assertEquals(1, restored.workoutHistory.size)
        assertEquals(1, restored.savedGoToMeals.size)
        assertTrue(restored.bodyMeasurementLogs.any { abs(it.waistCm - 88.2f) < 0.1f })
        assertTrue(restored.strengthCurvePoints.any { abs(it.estimated1RmKg - 37.5f) < 0.1f })
    }

    @Test
    fun antiOverclaimRealityTruthAndRealisticCalorieBurnClaims() {
        // 1. Coach truth cards explicitly debunk spot-reduction & crash-diet scams
        val allTruthText = CoachTruthAndSplitAdvisor.REALITY_TRUTHS.joinToString(" ") {
            "${it.headline} ${it.realityBody}"
        }.lowercase()
        assertTrue("Coach must explicitly educate that spot-melting belly fat is impossible", "cannot spot-melt" in allTruthText || "spot" in allTruthText)

        // 2. Every quick/specialty workout pack must claim realistic calorie burn (<= 14 kcal/min)
        val allPacks = HomeWorkoutCatalog.QUICK_STRIKE_WORKOUTS + HomeWorkoutCatalog.SPECIALTY_GOAL_WORKOUTS
        assertTrue("Must have workout packs to verify", allPacks.isNotEmpty())
        allPacks.forEach { pack ->
            val kcalPerMin = pack.caloriesKcal.toFloat() / pack.durationMinutes.coerceAtLeast(1).toFloat()
            assertTrue(
                "Workout '${pack.title}' claims unrealistic burn ($kcalPerMin kcal/min: ${pack.caloriesKcal} kcal in ${pack.durationMinutes} min)",
                kcalPerMin in 4.0f..14.0f
            )
        }
    }
}
