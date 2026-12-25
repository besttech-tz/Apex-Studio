package com.example

import com.example.data.local.TrainingEnvironment
import com.example.domain.AgeTier
import com.example.domain.ApexCoachIntelligence
import com.example.domain.BiologicalSex
import com.example.domain.ChallengeRoadmapEngine
import com.example.domain.CombatSplitCatalog
import com.example.domain.ExerciseAnimationType
import com.example.domain.ExperienceLevel
import com.example.domain.FoodIntelligenceCatalog
import com.example.domain.FuelAndRestraintCatalog
import com.example.domain.HomeWorkoutCatalog
import com.example.domain.MetabolicDirection
import com.example.domain.MuscleRecoveryZone
import com.example.domain.RecoveryReadinessTier
import com.example.domain.Sprint3IntelligenceEngine
import com.example.domain.SupplementPreference
import com.example.domain.TargetExerciseDirectory
import com.example.domain.WeeklyFrequency
import com.example.domain.WeeklySchedulePlanner
import com.example.domain.WorkoutHistoryRecord
import com.example.ui.components.resolveLiveCoachGuide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 2 Scientific Honesty, Recovery Intelligence, Nutrition Scaling & Coaching Hardening Suite.
 */
class Phase2ScientificHardeningTest {

    @Test
    fun muscleRecoveryHeatmapSeparatesPushPullUpperCoreAndFullBodyAccurately() {
        val nowMs = 1_797_600_000_000L
        val fourHoursAgo = nowMs - 4L * 3_600_000L

        fun record(title: String) = WorkoutHistoryRecord(
            id = "w1",
            dateIso = "2026-12-19",
            epochMs = fourHoursAgo,
            title = title,
            durationMinutes = 35,
            setsCompleted = 14,
            estimatedKcal = 250
        )

        // 1. Upper Push must fatigue Chest/Shoulders/Arms, NEVER Back or Legs
        val pushMap = Sprint3IntelligenceEngine.computeMuscleRecoveryHeatmap(
            listOf(record("Upper Push Chest & Triceps")),
            nowEpochMs = nowMs
        ).associateBy { it.zone }
        assertEquals(RecoveryReadinessTier.FATIGUED, pushMap[MuscleRecoveryZone.CHEST]!!.tier)
        assertEquals(RecoveryReadinessTier.FATIGUED, pushMap[MuscleRecoveryZone.SHOULDERS]!!.tier)
        assertEquals(RecoveryReadinessTier.FATIGUED, pushMap[MuscleRecoveryZone.ARMS]!!.tier)
        assertEquals("Upper Push must NOT fatigue Back", RecoveryReadinessTier.FRESH, pushMap[MuscleRecoveryZone.BACK]!!.tier)
        assertEquals("Upper Push must NOT fatigue Legs", RecoveryReadinessTier.FRESH, pushMap[MuscleRecoveryZone.LEGS]!!.tier)

        // 2. Upper Pull must fatigue Back/Arms, NEVER Chest or Legs
        val pullMap = Sprint3IntelligenceEngine.computeMuscleRecoveryHeatmap(
            listOf(record("Upper Pull Back & Biceps")),
            nowEpochMs = nowMs
        ).associateBy { it.zone }
        assertEquals(RecoveryReadinessTier.FATIGUED, pullMap[MuscleRecoveryZone.BACK]!!.tier)
        assertEquals(RecoveryReadinessTier.FATIGUED, pullMap[MuscleRecoveryZone.ARMS]!!.tier)
        assertEquals("Upper Pull must NOT fatigue Chest", RecoveryReadinessTier.FRESH, pullMap[MuscleRecoveryZone.CHEST]!!.tier)
        assertEquals("Upper Pull must NOT fatigue Legs", RecoveryReadinessTier.FRESH, pullMap[MuscleRecoveryZone.LEGS]!!.tier)

        // 3. Athletic Core must fatigue Core, NEVER Legs
        val coreMap = Sprint3IntelligenceEngine.computeMuscleRecoveryHeatmap(
            listOf(record("Athletic Core & Abs")),
            nowEpochMs = nowMs
        ).associateBy { it.zone }
        assertEquals(RecoveryReadinessTier.FATIGUED, coreMap[MuscleRecoveryZone.CORE]!!.tier)
        assertEquals("Athletic Core must NOT fatigue Legs", RecoveryReadinessTier.FRESH, coreMap[MuscleRecoveryZone.LEGS]!!.tier)

        // 4. Generic Upper Body Strength fatigues all 4 upper zones, leaves Legs/Core fresh
        val upperMap = Sprint3IntelligenceEngine.computeMuscleRecoveryHeatmap(
            listOf(record("Upper Body Strength")),
            nowEpochMs = nowMs
        ).associateBy { it.zone }
        assertEquals(RecoveryReadinessTier.FATIGUED, upperMap[MuscleRecoveryZone.CHEST]!!.tier)
        assertEquals(RecoveryReadinessTier.FATIGUED, upperMap[MuscleRecoveryZone.BACK]!!.tier)
        assertEquals(RecoveryReadinessTier.FATIGUED, upperMap[MuscleRecoveryZone.SHOULDERS]!!.tier)
        assertEquals(RecoveryReadinessTier.FATIGUED, upperMap[MuscleRecoveryZone.ARMS]!!.tier)
        assertEquals(RecoveryReadinessTier.FRESH, upperMap[MuscleRecoveryZone.LEGS]!!.tier)
        assertEquals(RecoveryReadinessTier.FRESH, upperMap[MuscleRecoveryZone.CORE]!!.tier)

        // 5. Full-Body fatigues all 6 zones
        val fullMap = Sprint3IntelligenceEngine.computeMuscleRecoveryHeatmap(
            listOf(record("Full-Body Strength Foundation")),
            nowEpochMs = nowMs
        )
        assertTrue(fullMap.all { it.tier == RecoveryReadinessTier.FATIGUED })
    }

    @Test
    fun dailyMealPropositionScalesDownForSmallUsersWithoutForcing110gFloor() {
        val slots = FuelAndRestraintCatalog.buildDailyMealProposition(
            targetProteinGrams = 90,
            targetCaloriesKcal = 1350,
            direction = MetabolicDirection.CUT_FAT,
            supplementPref = SupplementPreference.WITH_SUPPLEMENTS
        )

        val totalProtein = slots.sumOf { it.proteinGrams }
        val totalKcal = slots.sumOf { it.approxCalories }
        assertEquals("Small user 90g protein target must not be inflated to 110g", 90, totalProtein)
        assertEquals("Small user 1350 kcal target must stay aligned", 1350, totalKcal)

        val snack = slots.first { it.slotKey == "snack" }
        assertTrue(
            "21g protein snack should prescribe 1 scoop whey, not 1.5 scoops (got ${snack.menuDescription})",
            snack.menuDescription.startsWith("1 scoop Whey Isolate")
        )
        assertFalse(
            "Supplement note must not hardcode male 180g-210g range",
            SupplementPreference.WITH_SUPPLEMENTS.shortNote.contains("180g")
        )
    }

    @Test
    fun nutritionAndTrainingCopyContainsZeroPseudoscientificOrSpotReductionClaims() {
        val junkTexts = FuelAndRestraintCatalog.JUNK_SABOTAGE_ITEMS.joinToString(" ") { it.brutalTruth }
        assertFalse("Must not contain 'seed oils' myth", junkTexts.contains("seed oils", ignoreCase = true))
        assertFalse("Must not contain fabricated '12 minutes' claim", junkTexts.contains("12 minutes", ignoreCase = true))

        val (_, cutMotivation) = FuelAndRestraintCatalog.buildLiveCoachMotivation(
            direction = MetabolicDirection.CUT_FAT,
            consumedProtein = 20,
            targetProtein = 140,
            cleanRulesLockedCount = 0,
            cravingsDefeated = 0
        )
        assertFalse("Must not claim fabricated '90%' binge stat", cutMotivation.contains("90%"))

        val foodTexts = FoodIntelligenceCatalog.FOOD_ENCYCLOPEDIA.joinToString(" ") { it.biologicalBenefit } +
            " " + FoodIntelligenceCatalog.FOOD_COMBINATIONS.joinToString(" ") { it.whyItWorksBiologically } +
            " " + FoodIntelligenceCatalog.INTAKE_MANAGEMENT_RULES.joinToString(" ") { it.coreRule }
        assertFalse("Must not claim insulin locks fat cells", foodTexts.contains("locking fat cells", ignoreCase = true))
        assertFalse("Must not claim ~30% hunger cut stat", foodTexts.contains("30%"))

        val squatFatBurnCue = WeeklySchedulePlanner.plainPurposeForExercise("Goblet Squat", "Quads", "Belly Fat Burn")
        val reverseCrunchCue = WeeklySchedulePlanner.plainPurposeForExercise("Reverse Crunches", "Abs", "Belly Fat Burn")
        val whyBellyWorks = WeeklySchedulePlanner.plainWhyWorkoutWorks("14-Day Waist Shred") ?: ""
        assertFalse("Must not claim '3× more calories'", squatFatBurnCue.contains("3×"))
        assertFalse("Must not claim '3× more calories'", whyBellyWorks.contains("3×"))
        assertFalse("Must not claim reverse crunches directly flatten belly", reverseCrunchCue.contains("Directly flattens"))

        // Honest adult bone limits on height & jawline target packs
        val jawGroup = TargetExerciseDirectory.ALL_GROUPS.first { it.id == "target_ex_jaw_neck_tongue" }
        val heightGroup = TargetExerciseDirectory.ALL_GROUPS.first { it.id == "target_ex_height" }
        assertTrue(jawGroup.expectedResultsTimeline.contains("jawbone", ignoreCase = true))
        assertTrue(heightGroup.expectedResultsTimeline.contains("bone", ignoreCase = true))
    }

    @Test
    fun legPressCueExpressCaloriesMorningReminderAndChallengeVarietyAreHardened() {
        // 1. Leg Press biomechanical command
        val legPressGuide = resolveLiveCoachGuide(ExerciseAnimationType.BODYWEIGHT_SQUATS, "Sled 45° Leg Press")
        assertTrue(
            "Leg Press must coach PRESS/SLED (got ${legPressGuide.phaseTwoCommand})",
            "PRESS" in legPressGuide.phaseTwoCommand && "SLED" in legPressGuide.phaseTwoCommand
        )

        // 2. Express 8-min realistic calorie estimate
        val sampleDay = CombatSplitCatalog.getSplitForProfile(
            sex = BiologicalSex.MALE,
            ageTier = AgeTier.UNDER_30,
            experience = ExperienceLevel.BEGINNER_JOINT_SAFE,
            frequency = WeeklyFrequency.FOUR_DAYS
        ).first()
        val express = ApexCoachIntelligence.buildExpressSessionFromScheduledDay(
            daySpec = sampleDay,
            environment = TrainingEnvironment.HOME,
            level = ExperienceLevel.BEGINNER_JOINT_SAFE
        )
        assertTrue("8-min Express session calories should be realistic (45..65 kcal, got ${express.caloriesKcal})", express.caloriesKcal in 45..65)

        // 3. Dynamic morning reminder protein bolus for small female (90g target -> ~23g, NOT 35g)
        val morningCopy = ApexCoachIntelligence.buildSmartReminderCopy(
            checkpointId = 1001,
            trainedToday = false,
            todayFocusTitle = "Glute & Posture",
            coachTierTitle = "Beginner",
            targetProteinGrams = 90,
            consumedProteinGrams = 0,
            streakDays = 2
        )
        assertTrue("Morning bolus should scale to ~23g for 90g target (got ${morningCopy.body})", morningCopy.body.contains("23g protein"))
        assertFalse("Morning bolus must not hardcode 35g for a 90g target", morningCopy.body.contains("35g protein"))

        // 4. Flat Tummy Corset Challenge Day 1, Day 2, Day 3 must all be distinct on GYM/INTERMEDIATE
        val corsetChallenge = (HomeWorkoutCatalog.CHALLENGE_WORKOUTS + HomeWorkoutCatalog.FEMALE_SHAPING_WORKOUTS)
            .first { it.id == "challenge_14d_flat_tummy_corset" }
        val roadmap = ChallengeRoadmapEngine.buildChallengeRoadmap(
            workout = corsetChallenge,
            environment = TrainingEnvironment.GYM,
            globalLevel = ExperienceLevel.INTERMEDIATE,
            isOverweightOrObese = false
        )
        val activeDays = roadmap.filterNot { it.isRestRecoveryDay }
        val d1 = activeDays[0].exercises.map { it.name }.toSet()
        val d2 = activeDays[1].exercises.map { it.name }.toSet()
        val d3 = activeDays[2].exercises.map { it.name }.toSet()
        assertNotEquals("Day 1 and Day 2 must differ", d1, d2)
        assertNotEquals("Day 2 and Day 3 must differ", d2, d3)
    }
}
