package com.example

import com.example.data.local.CalibrationProfileState
import com.example.data.local.WeeklyAuditEntity
import com.example.domain.AgeTier
import com.example.domain.BiologicalSex
import com.example.domain.CalibrationCalculator
import com.example.domain.ChallengeRoadmapEngine
import com.example.domain.CombatSplitCatalog
import com.example.domain.CurrentBfBracket
import com.example.domain.ExerciseLastLog
import com.example.domain.ExperienceLevel
import com.example.domain.GoalBfBracket
import com.example.domain.MetabolicDirection
import com.example.domain.ProgressiveLoadEngine
import com.example.domain.Sprint3IntelligenceEngine
import com.example.domain.WeeklyFrequency
import com.example.domain.WorkoutHistoryRecord
import com.example.domain.WorkoutIntensityMode
import com.example.domain.WorkoutPerformanceEngine
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 1 Scientific & Algorithmic Hardening Verification Suite.
 * Covers all P0 metabolic, female physiology, PR, report card, timeline,
 * Week B rotation, and progressive load fixes.
 */
class Phase1AlgorithmHardeningTest {

    @Test
    fun mifflinStJeorDoesNotDoublePenalizeAge45Plus() {
        val weightKg = 80f
        val heightCm = 178f
        val age = 52
        // Pure Mifflin-St Jeor for male: 10*80 + 6.25*178 - 5*52 + 5 = 800 + 1112.5 - 260 + 5 = 1657.5 -> 1658
        val expectedBmr = ((10f * weightKg) + (6.25f * heightCm) - (5f * age) + 5f).roundToInt()

        val report = CalibrationCalculator.computeGapReport(
            weightKg = weightKg,
            heightCm = heightCm,
            age = age,
            currentBracket = CurrentBfBracket.BF_24_28,
            goalBracket = GoalBfBracket.GOAL_10_12,
            selectedWeakpointIds = emptySet(),
            biologicalSex = BiologicalSex.MALE,
            ageTier = AgeTier.AGE_45_PLUS,
            daysPerWeek = 4
        )

        assertEquals(1.00f, AgeTier.UNDER_30.metabolicFactor, 0.0001f)
        assertEquals(1.00f, AgeTier.AGE_30_45.metabolicFactor, 0.0001f)
        assertEquals(1.00f, AgeTier.AGE_45_PLUS.metabolicFactor, 0.0001f)
        assertEquals(expectedBmr, report.bmrKcal)
    }

    @Test
    fun tdeeAndProgramTitleScaleWithWeeklyTrainingFrequency() {
        fun reportForDays(days: Int) = CalibrationCalculator.computeGapReport(
            weightKg = 78f,
            heightCm = 178f,
            age = 28,
            currentBracket = CurrentBfBracket.BF_24_28,
            goalBracket = GoalBfBracket.GOAL_10_12,
            selectedWeakpointIds = emptySet(),
            biologicalSex = BiologicalSex.MALE,
            daysPerWeek = days
        )

        val d3 = reportForDays(3)
        val d4 = reportForDays(4)
        val d5 = reportForDays(5)
        val d6 = reportForDays(6)

        assertTrue("Expected 3d TDEE < 4d TDEE", d3.estimatedTdeeKcal < d4.estimatedTdeeKcal)
        assertTrue("Expected 4d TDEE < 5d TDEE", d4.estimatedTdeeKcal < d5.estimatedTdeeKcal)
        assertTrue("Expected 5d TDEE < 6d TDEE", d5.estimatedTdeeKcal < d6.estimatedTdeeKcal)

        assertTrue("3-day title should reflect 3-Day", d3.programTitle.contains("3-Day"))
        assertTrue("6-day title should reflect 6-Day", d6.programTitle.contains("6-Day"))
    }

    @Test
    fun underweightFemaleSelectingFatLossStaysAtMaintenanceWithSafeProteinAndCalorieFloor() {
        val report = CalibrationCalculator.computeGapReport(
            weightKg = 49f,
            heightCm = 165f,
            age = 24,
            currentBracket = CurrentBfBracket.FEMALE_BF_LEAN_BASE,
            goalBracket = GoalBfBracket.FEMALE_GOAL_SIMPLE_FAT_LOSS,
            selectedWeakpointIds = emptySet(),
            biologicalSex = BiologicalSex.FEMALE,
            startingShapeId = "shape_5_underweight",
            goalCardId = "goal_1_fat_loss",
            measurementsKnown = true,
            daysPerWeek = 4
        )

        assertEquals(MetabolicDirection.BODY_RECOMP, report.metabolicDirection)
        assertTrue(
            "Underweight user picking fat loss must NEVER receive a negative calorie delta (was ${report.calorieAdjustmentDeltaKcal})",
            report.calorieAdjustmentDeltaKcal >= 0
        )
        assertEquals(49f, report.targetBodyweightKg, 0.01f)
        assertEquals(0f, report.fatMassToShedKg, 0.01f)
        assertTrue(
            "49kg female protein floor should be reasonable (~85-105g), not forced to 120g (was ${report.dailyProteinFloorGrams})",
            report.dailyProteinFloorGrams in 85..105
        )
        assertTrue(
            "Stagnation ceiling must never drop below female 1300 kcal clinical floor",
            report.stagnationAdjustedCeilingKcal >= 1300
        )
    }

    @Test
    fun femaleBracketsAndHourglassFocusSummaryArePhysiologicallyAccurate() {
        assertEquals(37.0f, CurrentBfBracket.FEMALE_BF_32_PLUS.bodyFatPercent, 0.01f)
        assertEquals(30.0f, CurrentBfBracket.FEMALE_BF_25_29.bodyFatPercent, 0.01f)
        assertEquals(25.0f, CurrentBfBracket.FEMALE_BF_20_24.bodyFatPercent, 0.01f)
        assertEquals(20.0f, CurrentBfBracket.FEMALE_BF_LEAN_BASE.bodyFatPercent, 0.01f)
        assertTrue(CurrentBfBracket.FEMALE_BF_LEAN_BASE.bfTag.contains("18–21%"))

        val report = CalibrationCalculator.computeGapReport(
            weightKg = 56f,
            heightCm = 164f,
            age = 26,
            currentBracket = CurrentBfBracket.FEMALE_BF_20_24,
            goalBracket = GoalBfBracket.FEMALE_GOAL_HOURGLASS,
            selectedWeakpointIds = emptySet(),
            biologicalSex = BiologicalSex.FEMALE,
            daysPerWeek = 4
        )

        assertFalse(
            "Female hourglass focus must not contain male chest-armor copy",
            report.priorityFocusSummary.contains("Chest", ignoreCase = true)
        )
        assertTrue(
            "Female hourglass focus should reference glute/waist sculpt",
            report.priorityFocusSummary.contains("Glute", ignoreCase = true)
        )
    }

    @Test
    fun highBmiClass3ObesityRaisesEffectiveBodyFatFloorInsteadOfCappingAt32Pct() {
        val highBmiReport = CalibrationCalculator.computeGapReport(
            weightKg = 140f,
            heightCm = 175f,
            age = 35,
            currentBracket = CurrentBfBracket.BF_30_PLUS,
            goalBracket = GoalBfBracket.GOAL_LEAN_FLAT,
            selectedWeakpointIds = emptySet(),
            biologicalSex = BiologicalSex.MALE,
            measurementsKnown = true,
            daysPerWeek = 4
        )

        // At 140kg / 1.75m (BMI 45.7), raw 32% would wrongly claim 95.2 kg LBM.
        // With Deurenberg floor capped at 46%, fat mass should be > 55 kg and LBM < 85 kg.
        assertTrue(
            "High BMI fat mass should reflect >40% BF (was ${highBmiReport.currentFatMassKg} kg)",
            highBmiReport.currentFatMassKg > 55f
        )
        assertTrue(
            "High BMI LBM should be realistic (<85 kg, was ${highBmiReport.leanBodyMassKg} kg)",
            highBmiReport.leanBodyMassKg < 85f
        )
    }

    @Test
    fun honestTimelineDifferentiatesFemaleMuscleRateAndObesePowerMassDuration() {
        val femaleMass = CalibrationCalculator.computeHonestTimeline(
            startingShapeId = "shape_4_average_untrained",
            goalCardId = "goal_4_power_mass",
            daysPerWeek = 4,
            biologicalSex = BiologicalSex.FEMALE
        )
        val maleMass = CalibrationCalculator.computeHonestTimeline(
            startingShapeId = "shape_4_average_untrained",
            goalCardId = "goal_4_power_mass",
            daysPerWeek = 4,
            biologicalSex = BiologicalSex.MALE
        )

        assertTrue(
            "Female mass timeline should cite 0.35–0.55 kg/month",
            femaleMass.honestTruthBody.contains("0.35–0.55")
        )
        assertTrue(
            "Male mass timeline should cite 0.6–0.9 kg/month",
            maleMass.honestTruthBody.contains("0.6–0.9")
        )

        val obeseFatLoss = CalibrationCalculator.computeHonestTimeline(
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_1_fat_loss",
            daysPerWeek = 4,
            weightKg = 130f,
            heightCm = 175f,
            measurementsKnown = true,
            biologicalSex = BiologicalSex.MALE
        )
        val obesePowerMass = CalibrationCalculator.computeHonestTimeline(
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_4_power_mass",
            daysPerWeek = 4,
            weightKg = 130f,
            heightCm = 175f,
            measurementsKnown = true,
            biologicalSex = BiologicalSex.MALE
        )
        val obesePowerMassNoBmi = CalibrationCalculator.computeHonestTimeline(
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_4_power_mass",
            daysPerWeek = 4,
            measurementsKnown = false,
            biologicalSex = BiologicalSex.MALE
        )

        assertTrue(
            "Obese -> Power Mass must take longer than Obese -> Fat Loss",
            obesePowerMass.minWeeks > obeseFatLoss.minWeeks
        )
        assertTrue(
            "High BMI (42.4) must add bmiExtraWeeks even for goal_4_power_mass",
            obesePowerMass.minWeeks > obesePowerMassNoBmi.minWeeks
        )
    }

    @Test
    fun bulkingStagnationTracksWeightGainAndNudgesCaloriesUpNeverDown() {
        val dayMs = 24L * 60L * 60L * 1000L
        val t0 = 1_700_000_000_000L
        val t15 = t0 + 15L * dayMs

        // Gainer gaining +0.8 kg over 15 days while waist ticks up +0.4 cm -> NOT stagnant!
        val gainingLogs = listOf(
            WeeklyAuditEntity(id = 2, recordedDateIso = "2026-01-16", recordedEpochMs = t15, morningDryWeightKg = 64.8f, navelCircumferenceCm = 77.4f),
            WeeklyAuditEntity(id = 1, recordedDateIso = "2026-01-01", recordedEpochMs = t0, morningDryWeightKg = 64.0f, navelCircumferenceCm = 77.0f)
        )
        val gainingAudit = CalibrationCalculator.evaluateStagnation(
            logsDesc = gainingLogs,
            metabolicDirection = MetabolicDirection.GAIN_LEAN_MASS
        )
        assertFalse("Bulker gaining +0.8 kg must NOT be flagged stagnant", gainingAudit.isStagnant14Days)

        // Gainer with flat weight (+0.05 kg over 15 days) -> IS stagnant!
        val flatLogs = listOf(
            WeeklyAuditEntity(id = 2, recordedDateIso = "2026-01-16", recordedEpochMs = t15, morningDryWeightKg = 64.05f, navelCircumferenceCm = 77.0f),
            WeeklyAuditEntity(id = 1, recordedDateIso = "2026-01-01", recordedEpochMs = t0, morningDryWeightKg = 64.0f, navelCircumferenceCm = 77.0f)
        )
        val flatAudit = CalibrationCalculator.evaluateStagnation(
            logsDesc = flatLogs,
            metabolicDirection = MetabolicDirection.GAIN_LEAN_MASS
        )
        assertTrue("Bulker with flat scale weight over 15 days should be flagged stagnant", flatAudit.isStagnant14Days)

        val bulkReport = CalibrationCalculator.computeGapReport(
            weightKg = 60f,
            heightCm = 178f,
            age = 22,
            currentBracket = CurrentBfBracket.BF_15,
            goalBracket = GoalBfBracket.GOAL_MASS_SIZE,
            selectedWeakpointIds = emptySet(),
            biologicalSex = BiologicalSex.MALE,
            daysPerWeek = 4
        )
        assertEquals(MetabolicDirection.GAIN_LEAN_MASS, bulkReport.metabolicDirection)
        assertTrue(
            "Bulking stagnation adjustment must nudge calories UP (+150), not cut",
            bulkReport.stagnationAdjustedCeilingKcal == bulkReport.caloricDeficitCeilingKcal + 150
        )
    }

    @Test
    fun prEnginePreventsFrankenPrAndFalseHeavierSingleOverrideAndDampensHighRep1Rm() {
        // 1. Dampened Epley at 30 reps: 60 * (1 + 21/30) = 102 kg (strictly < undampened 120 kg)
        val est30 = WorkoutPerformanceEngine.computeEstimated1RmKg(60f, 30, false)
        assertTrue("30-rep 1RM should be dampened below 2.0x weight (was $est30)", est30 < 110f && est30 > 95f)

        // 2. Franken-PR check: 100 kg x 1 baseline, then 80 kg x 10 (1RM 106.5 kg) beats it
        val (baseline100, event0) = WorkoutPerformanceEngine.evaluateSetForPr(
            exerciseName = "Barbell Bench Press",
            normalizedKey = "barbell_bench_press",
            weightKg = 100f,
            repsOrSeconds = 1,
            isTimedSeconds = false,
            dateIso = "2026-01-01",
            existingPr = null,
            useMetricUnits = true
        )
        assertNotNull(baseline100)
        assertNull(event0)

        val (pr80x10, event1) = WorkoutPerformanceEngine.evaluateSetForPr(
            exerciseName = "Barbell Bench Press",
            normalizedKey = "barbell_bench_press",
            weightKg = 80f,
            repsOrSeconds = 10,
            isTimedSeconds = false,
            dateIso = "2026-01-08",
            existingPr = baseline100,
            useMetricUnits = true
        )
        assertNotNull(pr80x10)
        assertNotNull(event1)
        assertEquals("PR weight must remain paired with winning set (80 kg, never spliced 100 kg)", 80f, pr80x10!!.bestWeightKg, 0.01f)
        assertEquals("PR reps must remain paired with winning set (10 reps)", 10, pr80x10.bestRepsOrSeconds)

        // 3. Heavier single (62.5 kg x 1, 1RM 62.5) must NOT beat 60 kg x 12 (1RM 84 kg)
        val (baseline60x12, _) = WorkoutPerformanceEngine.evaluateSetForPr(
            exerciseName = "Incline DB Press",
            normalizedKey = "incline_db_press",
            weightKg = 60f,
            repsOrSeconds = 12,
            isTimedSeconds = false,
            dateIso = "2026-01-01",
            existingPr = null,
            useMetricUnits = true
        )
        val (falsePr, falseEvent) = WorkoutPerformanceEngine.evaluateSetForPr(
            exerciseName = "Incline DB Press",
            normalizedKey = "incline_db_press",
            weightKg = 62.5f,
            repsOrSeconds = 1,
            isTimedSeconds = false,
            dateIso = "2026-01-02",
            existingPr = baseline60x12,
            useMetricUnits = true
        )
        assertNull("62.5 kg x 1 must NOT override 60 kg x 12 PR", falsePr)
        assertNull("62.5 kg x 1 must NOT trigger PR celebration", falseEvent)

        // 4. Light-load (<15 kg) Ghost Target steps by +1 kg instead of +2.5 kg
        val ghostLight = WorkoutPerformanceEngine.buildGhostTargetAdvice(
            exerciseName = "Lateral Raise",
            lastLog = ExerciseLastLog(
                normalizedKey = "lateral_raise",
                loadKg = 6f,
                repsOrSeconds = 12,
                isTimedSeconds = false,
                dateIso = "2026-01-01"
            ),
            prRecord = null,
            useMetricUnits = true
        )
        assertTrue(
            "6 kg lateral raise should step to 7 kg (+1 kg), not 8.5 kg (was ${ghostLight.targetSummaryLabel})",
            ghostLight.targetSummaryLabel.startsWith("7 kg")
        )
    }

    @Test
    fun weeklyCoachReportCardNeverGradesZeroSessionsAboveOneSession() {
        val now = 1_700_000_000_000L
        val baseProfile = CalibrationProfileState(
            weeklyFrequency = WeeklyFrequency.FOUR_DAYS,
            consumedProteinGrams = 160,
            workoutHistory = emptyList()
        )

        val zeroCard = Sprint3IntelligenceEngine.buildWeeklyCoachReportCard(
            profile = baseProfile,
            currentStreakDays = 0,
            dailyProteinFloorG = 160,
            nowEpochMs = now
        )

        val oneSessionProfile = baseProfile.copy(
            workoutHistory = listOf(
                WorkoutHistoryRecord(
                    id = "s1",
                    dateIso = "2026-01-01",
                    epochMs = now - 3_600_000L,
                    title = "Upper Push",
                    setsCompleted = 12,
                    durationMinutes = 35,
                    estimatedKcal = 280
                )
            )
        )
        val oneCard = Sprint3IntelligenceEngine.buildWeeklyCoachReportCard(
            profile = oneSessionProfile,
            currentStreakDays = 1,
            dailyProteinFloorG = 160,
            nowEpochMs = now
        )

        val fourSessionsProfile = baseProfile.copy(
            workoutHistory = (1..4).map { idx ->
                WorkoutHistoryRecord(
                    id = "s$idx",
                    dateIso = "2026-01-0$idx",
                    epochMs = now - (idx * 24L * 3_600_000L),
                    title = "Session $idx",
                    setsCompleted = 15,
                    durationMinutes = 40,
                    estimatedKcal = 340
                )
            }
        )
        val fourCard = Sprint3IntelligenceEngine.buildWeeklyCoachReportCard(
            profile = fourSessionsProfile,
            currentStreakDays = 4,
            dailyProteinFloorG = 160,
            nowEpochMs = now
        )

        assertEquals("0 sessions must grade D", "D", zeroCard.grade)
        assertTrue("1 session must grade C or C+ (was ${oneCard.grade})", oneCard.grade in setOf("C", "C+"))
        assertTrue("4/4 sessions with protein + streak must grade A or A+ (was ${fourCard.grade})", fourCard.grade in setOf("A", "A+"))
    }

    @Test
    fun challengeScaleRepsOrTimeParsesRangesAndTimersCleanly() {
        assertEquals("13", ChallengeRoadmapEngine.scaleRepsOrTime("10–12", isTimed = false, bump = 1))
        assertEquals("14", ChallengeRoadmapEngine.scaleRepsOrTime("10-12", isTimed = false, bump = 2))
        assertEquals("50s", ChallengeRoadmapEngine.scaleRepsOrTime("00:45", isTimed = true, bump = 1))
        assertEquals("70s", ChallengeRoadmapEngine.scaleRepsOrTime("01:00", isTimed = true, bump = 2))
        assertEquals("45s", ChallengeRoadmapEngine.scaleRepsOrTime("40s", isTimed = true, bump = 1))
    }

    @Test
    fun weekBRotationFixesInverted3DayMachineLogicAndPreservesFatLossAndJointSafety() {
        // 1. ExperienceLevel.isBeginnerSafe should only lock NEW_BEGINNER, not BEGINNER_JOINT_SAFE (displayed as Intermediate)
        assertTrue(ExperienceLevel.NEW_BEGINNER.isBeginnerSafe)
        assertFalse(ExperienceLevel.BEGINNER_JOINT_SAFE.isBeginnerSafe)
        assertFalse(ExperienceLevel.INTERMEDIATE.isBeginnerSafe)

        // 2. 3-day Week B Day C: joint-safe user (NEW_BEGINNER) MUST get Machine Shoulder Press (fixing `!useGuided` inversion)
        val threeDayBeginnerWeekB = CombatSplitCatalog.getSplitForProfile(
            sex = BiologicalSex.MALE,
            ageTier = AgeTier.AGE_45_PLUS,
            experience = ExperienceLevel.NEW_BEGINNER,
            frequency = WeeklyFrequency.THREE_DAYS,
            rotationWeek = 1,
            startingShapeId = "shape_4_average_untrained",
            goalCardId = "goal_2_vtaper"
        )
        val dayCNames = threeDayBeginnerWeekB[2].exercises.map { it.name.lowercase() }
        assertTrue(
            "3-Day Week B Day C for Age 45+ beginner must include Machine Shoulder Press (got $dayCNames)",
            dayCNames.any { "machine shoulder press" in it }
        )

        // 3. Obese male Fat Loss in Week B: Day 2 must NOT inject bicep curls; Day 3 must NOT prescribe free-weight RDL
        val obeseFatLossWeekB = CombatSplitCatalog.getSplitForProfile(
            sex = BiologicalSex.MALE,
            ageTier = AgeTier.UNDER_30,
            experience = ExperienceLevel.BEGINNER_JOINT_SAFE,
            frequency = WeeklyFrequency.FOUR_DAYS,
            rotationWeek = 1,
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_1_fat_loss"
        )
        val day2Names = obeseFatLossWeekB[1].exercises.map { it.name.lowercase() }
        val day3Names = obeseFatLossWeekB[2].exercises.map { it.name.lowercase() }

        assertFalse(
            "Obese Fat Loss Week B Day 2 must NOT inject isolation bicep curls (got $day2Names)",
            day2Names.any { "bicep" in it || "curl" in it }
        )
        assertFalse(
            "Obese Fat Loss Week B Day 3 must NOT prescribe free-weight RDL (got $day3Names)",
            day3Names.any { "romanian deadlift" in it }
        )
    }

    @Test
    fun progressiveLoadExtensiveAddsFifthSetAndStandaloneScalesBySex() {
        val moderate4 = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 40f,
            specTotalSets = 4,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 80f,
            sex = BiologicalSex.MALE,
            experience = ExperienceLevel.INTERMEDIATE,
            completedWorkoutsCount = 0,
            intensityMode = WorkoutIntensityMode.MODERATE
        )
        val extensive4 = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 40f,
            specTotalSets = 4,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 80f,
            sex = BiologicalSex.MALE,
            experience = ExperienceLevel.INTERMEDIATE,
            completedWorkoutsCount = 0,
            intensityMode = WorkoutIntensityMode.EXTENSIVE
        )

        assertEquals(4, moderate4.sets)
        assertEquals("EXTENSIVE mode on a 4-set exercise must prescribe 5 sets", 5, extensive4.sets)

        // Sex-scaled standalone weights
        val maleBench = ProgressiveLoadEngine.resolveStandaloneWeightKg(
            defaultLoadKg = 40f,
            experience = ExperienceLevel.INTERMEDIATE,
            exerciseName = "Incline Dumbbell Bench Press",
            sex = BiologicalSex.MALE,
            bodyweightKg = 80f
        )
        val femaleBench = ProgressiveLoadEngine.resolveStandaloneWeightKg(
            defaultLoadKg = 40f,
            experience = ExperienceLevel.INTERMEDIATE,
            exerciseName = "Incline Dumbbell Bench Press",
            sex = BiologicalSex.FEMALE,
            bodyweightKg = 62f
        )
        val femaleSquat = ProgressiveLoadEngine.resolveStandaloneWeightKg(
            defaultLoadKg = 40f,
            experience = ExperienceLevel.INTERMEDIATE,
            exerciseName = "Goblet Squat",
            sex = BiologicalSex.FEMALE,
            bodyweightKg = 62f
        )

        assertEquals(40f, maleBench, 0.5f)
        assertTrue(
            "Female upper-body load should scale to ~62% of male (~25 kg, was $femaleBench)",
            abs(femaleBench - 25f) <= 1.0f
        )
        assertTrue(
            "Female lower-body load should scale to ~80% of male (~32 kg, was $femaleSquat)",
            abs(femaleSquat - 32f) <= 1.0f
        )
    }
}
