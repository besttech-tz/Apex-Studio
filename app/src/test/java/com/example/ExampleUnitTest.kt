package com.example

import com.example.data.local.WeeklyAuditEntity
import com.example.domain.CalibrationCalculator
import com.example.domain.CombatSplitCatalog
import com.example.domain.CurrentBfBracket
import com.example.domain.ExperienceLevel
import com.example.domain.FuelAndRestraintCatalog
import com.example.domain.GoalBfBracket
import com.example.domain.HomeWorkoutCatalog
import com.example.domain.MetabolicDirection
import com.example.domain.ProgressiveLoadEngine
import com.example.domain.SpecialtyTrackCategory
import com.example.domain.SupplementPreference
import com.example.domain.WeeklySchedulePlanner
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.screens.SmartBodyMatcher
import com.example.ui.screens.buildFallbackVariantsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun calibrationCalculator_routesWeightDirectionAndUncappedProteinDynamically() {
        val athleticCutReport = CalibrationCalculator.computeGapReport(
            weightKg = 92.0f,
            heightCm = 180.0f,
            age = 30,
            currentBracket = CurrentBfBracket.BF_24_28,
            goalBracket = GoalBfBracket.GOAL_10_12,
            selectedWeakpointIds = emptySet()
        )
        assertEquals(MetabolicDirection.CUT_FAT, athleticCutReport.metabolicDirection)
        assertTrue(athleticCutReport.targetBodyweightKg < athleticCutReport.currentWeightKg)
        assertTrue(athleticCutReport.dailyProteinFloorGrams >= 170)
        assertEquals(athleticCutReport.estimatedTdeeKcal - 450, athleticCutReport.caloricDeficitCeilingKcal)

        val thinGainReport = CalibrationCalculator.computeGapReport(
            weightKg = 57.0f,
            heightCm = 178.0f,
            age = 24,
            currentBracket = CurrentBfBracket.BF_15,
            goalBracket = GoalBfBracket.GOAL_10_12,
            selectedWeakpointIds = emptySet()
        )
        assertEquals(MetabolicDirection.GAIN_LEAN_MASS, thinGainReport.metabolicDirection)
        assertTrue(thinGainReport.targetBodyweightKg > thinGainReport.currentWeightKg + 4.0f)
        assertEquals(thinGainReport.estimatedTdeeKcal + 300, thinGainReport.caloricDeficitCeilingKcal)

        val recompReport = CalibrationCalculator.computeGapReport(
            weightKg = 74.0f,
            heightCm = 178.0f,
            age = 27,
            currentBracket = CurrentBfBracket.BF_18_22,
            goalBracket = GoalBfBracket.GOAL_10_12,
            selectedWeakpointIds = emptySet()
        )
        assertEquals(MetabolicDirection.BODY_RECOMP, recompReport.metabolicDirection)
        assertEquals(recompReport.estimatedTdeeKcal - 250, recompReport.caloricDeficitCeilingKcal)
    }

    @Test
    fun smartBodyMatcher_exposesAllSixRealisticStartingBodiesAndFiveUnbiasedDirectGoals() {
        // All 6 realistic starting builds (including Short / Stocky Belly and Very Obese) are openly shown
        val startIds = SmartBodyMatcher.ALL_STARTING_BODIES.map { it.id }
        assertEquals(6, startIds.size)
        assertTrue(startIds.contains("shape_7_short_stocky"))
        assertTrue(startIds.contains("shape_1_high_bf"))
        assertEquals(6, SmartBodyMatcher.relevantStartingBodiesFor(70f, 178f, "shape_3_skinny_fat").size)

        // All 4 distinct target goals map 1-to-1 to the 4 unique target figures (0..3) with ZERO duplicate images or bias badges
        SmartBodyMatcher.ALL_STARTING_BODIES.forEach { start ->
            val targets = SmartBodyMatcher.targetBodiesForStartingShape(start.id)
            assertEquals(4, targets.size)
            assertEquals(
                listOf("goal_1_fat_loss", "goal_3_athletic", "goal_2_vtaper", "goal_4_power_mass"),
                targets.map { it.id }
            )
            assertEquals(
                4,
                targets.map { com.example.ui.components.PhysiqueSilhouettePreset.fromCardId(it.id).figureIndex }.toSet().size
            )
            assertEquals(4, targets.map { it.titleMale }.toSet().size)
            assertEquals(4, targets.map { it.titleFemale }.toSet().size)
            assertEquals(4, targets.map { it.musclesMale }.toSet().size)
            targets.forEach { goal ->
                assertEquals("Zero Recommended badges allowed on goals", "", goal.badgeText)
            }
        }

        // Short stocky helper check
        assertEquals("shape_7_short_stocky", SmartBodyMatcher.recommendStartingShapeId(weightKg = 76f, heightCm = 162f))
    }

    @Test
    fun workoutCoach_prescribesExactDecisiveRepsWithoutRanges() {
        val day1Exercises = CombatSplitCatalog.FOUR_DAY_SPLIT[0].exercises
        day1Exercises.forEachIndexed { idx, spec ->
            val level1Variants = buildFallbackVariantsFor(
                spec = spec,
                index = idx,
                dayIndex = 0,
                experienceLevel = ExperienceLevel.BEGINNER_JOINT_SAFE
            )
            val level2Variants = buildFallbackVariantsFor(
                spec = spec,
                index = idx,
                dayIndex = 0,
                experienceLevel = ExperienceLevel.INTERMEDIATE
            )
            (level1Variants + level2Variants).forEach { v ->
                assertFalse("No indecisive dash ranges allowed: ${v.setsAndRepsLabel}", v.setsAndRepsLabel.contains("–"))
                assertFalse("No indecisive hyphen ranges allowed: ${v.repPrescription}", v.repPrescription.contains("-"))
                assertTrue(v.cues.size >= 3)
                assertTrue(v.breathingPattern.isNotBlank())
                assertTrue(v.commonMistake.isNotBlank())
            }
        }
    }

    @Test
    fun fuelAndRestraintCatalog_scales200gMealPropositionAndFoodTable() {
        val mealPlanWithWhey = FuelAndRestraintCatalog.buildDailyMealProposition(
            targetProteinGrams = 200,
            targetCaloriesKcal = 2350,
            direction = MetabolicDirection.BODY_RECOMP,
            supplementPref = SupplementPreference.WITH_SUPPLEMENTS
        )
        assertEquals(4, mealPlanWithWhey.size)
        assertEquals(200, mealPlanWithWhey.sumOf { it.proteinGrams })
    }

    @Test
    fun stagnationDetector_flagsFourteenDaysWithoutWaistDrop() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 1_750_000_000_000L
        val stalledLogs = listOf(
            WeeklyAuditEntity(1, "2026-10-25", now - 15 * dayMs, 88.5f, 92.0f),
            WeeklyAuditEntity(2, "2026-11-01", now - 7 * dayMs, 88.3f, 92.1f),
            WeeklyAuditEntity(3, "2026-11-09", now, 88.2f, 92.0f)
        )
        assertTrue(CalibrationCalculator.evaluateStagnation(stalledLogs).isStagnant14Days)
    }

    @Test
    fun foodIntelligenceCatalog_mapsValidStudioPhotosAndCalculatesHealthyFatCarbSwap() {
        val entries = com.example.domain.FoodIntelligenceCatalog.FOOD_ENCYCLOPEDIA
        assertTrue(entries.size >= 16)
        entries.forEach { entry ->
            assertTrue(entry.photoGridIndex in 0..2)
            assertTrue(entry.photoQuadrant in 0..3)
        }

        val scenarios = com.example.domain.FoodIntelligenceCatalog.HIGH_FAT_MANAGEMENT_SCENARIOS
        assertEquals(4, scenarios.size)
        assertEquals(63, scenarios.first().carbGramsToTrim)
        assertEquals(5, com.example.domain.FoodIntelligenceCatalog.FOOD_COMBINATIONS.size)
        assertEquals(4, com.example.domain.FoodIntelligenceCatalog.INTAKE_MANAGEMENT_RULES.size)
    }

    @Test
    fun physiquePresetsAndBiomechanicalEngine_maintainDistinctMappings() {
        val distinctGoals = listOf("goal_1_fat_loss", "goal_3_athletic", "goal_2_vtaper", "goal_4_power_mass")
            .map { com.example.ui.components.PhysiqueSilhouettePreset.fromCardId(it) }
        assertEquals(4, distinctGoals.toSet().size)
        assertEquals(listOf(0, 1, 2, 3), distinctGoals.map { it.figureIndex })

        val distinctStarts = listOf(
            "shape_1_high_bf",
            "shape_2_soft_midsection",
            "shape_3_skinny_fat",
            "shape_4_average_untrained",
            "shape_5_underweight",
            "shape_7_short_stocky"
        ).map { com.example.ui.components.PhysiqueSilhouettePreset.fromCardId(it) }
        assertEquals(6, distinctStarts.toSet().size)
    }

    @Test
    fun exerciseIllustrationAtlas_coversAll17MovementsWithValidCropBounds() {
        com.example.domain.ExerciseAnimationType.entries.forEach { type ->
            val spec = com.example.ui.components.ExerciseIllustrationAtlas.resolveSpec(type)
            assertTrue("Invalid start X for $type", spec.startPose.minX >= 0f && spec.startPose.maxX <= 1f && spec.startPose.minX < spec.startPose.maxX)
            assertTrue("Invalid start Y for $type", spec.startPose.minY >= 0f && spec.startPose.maxY <= 1f && spec.startPose.minY < spec.startPose.maxY)
            assertTrue("Invalid peak X for $type", spec.peakPose.minX >= 0f && spec.peakPose.maxX <= 1f && spec.peakPose.minX < spec.peakPose.maxX)
            assertTrue("Invalid peak Y for $type", spec.peakPose.minY >= 0f && spec.peakPose.maxY <= 1f && spec.peakPose.minY < spec.peakPose.maxY)
            assertTrue(spec.defaultStartCue.isNotBlank())
            assertTrue(spec.defaultPeakCue.isNotBlank())
        }
    }

    @Test
    fun multiDaySplitAdvisor_calibrates3To6DaysWithWarmupPostStretchAndTruths() {
        val frequencies = com.example.domain.WeeklyFrequency.entries
        assertEquals(listOf(3, 4, 5, 6), frequencies.map { it.daysCount })

        com.example.domain.BiologicalSex.entries.forEach { sex ->
            frequencies.forEach { freq ->
                val split = CombatSplitCatalog.getSplitForProfile(
                    sex = sex,
                    ageTier = com.example.domain.AgeTier.UNDER_30,
                    experience = ExperienceLevel.INTERMEDIATE,
                    frequency = freq
                )
                assertEquals("Expected ${freq.daysCount} days for $sex / $freq", freq.daysCount, split.size)

                split.forEachIndexed { dayIdx, day ->
                    assertEquals(dayIdx, day.dayIndex)
                    assertTrue(day.title.isNotBlank())
                    assertEquals(5, day.exercises.size)

                    day.exercises.forEach { ex ->
                        assertFalse("No range allowed in ${ex.repPrescription}", ex.repPrescription.contains("–") || ex.repPrescription.contains("-"))
                    }

                    val warmups = com.example.domain.CoachTruthAndSplitAdvisor.getPreWorkoutWarmupSpecs(day)
                    val stretches = com.example.domain.CoachTruthAndSplitAdvisor.getPostWorkoutStretchSpecs(day)
                    assertEquals(2, warmups.size)
                    assertEquals(2, stretches.size)
                }
            }
        }

        val fiveDayMale = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FIVE_DAYS
        )
        assertEquals("Chest & Triceps", fiveDayMale[0].title)
        assertEquals("Back & Biceps", fiveDayMale[1].title)
        assertEquals("Legs & Stomach", fiveDayMale[2].title)

        val truths = com.example.domain.CoachTruthAndSplitAdvisor.REALITY_TRUTHS
        assertEquals(6, truths.size)
        truths.forEach {
            assertTrue(it.headline.isNotBlank())
            assertTrue(it.realityBody.isNotBlank())
            assertTrue(it.actionRule.isNotBlank())
        }

        val recompAdvice = com.example.domain.CoachTruthAndSplitAdvisor.adviseBestFrequency(
            direction = MetabolicDirection.BODY_RECOMP,
            experience = ExperienceLevel.INTERMEDIATE,
            selectedFrequency = com.example.domain.WeeklyFrequency.THREE_DAYS
        )
        assertEquals(com.example.domain.WeeklyFrequency.FIVE_DAYS, recompAdvice.recommendedFrequency)

        assertEquals(1, HomeWorkoutCatalog.QUICK_STRIKE_WORKOUTS.size)
    }

    @Test
    fun weeklySchedulePlanner_mapsMonToSunWithCustomFridayAndSundayRestDays() {
        val fiveDaySplit = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FIVE_DAYS
        )
        val defaultRest = WeeklySchedulePlanner.defaultRestDaysFor(
            com.example.domain.WeeklyFrequency.FIVE_DAYS
        )
        assertEquals(setOf(5, 7), defaultRest)

        val mondayRef = java.time.LocalDate.of(2026, 11, 9)
        val week = WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = fiveDaySplit,
            restDaysIso = defaultRest,
            referenceDate = mondayRef
        )
        assertEquals(7, week.size)
        assertFalse(week[0].isRestDay)
        assertFalse(week[1].isRestDay)
        assertFalse(week[2].isRestDay)
        assertFalse(week[3].isRestDay)
        assertTrue(week[4].isRestDay)
        assertFalse(week[5].isRestDay)
        assertTrue(week[6].isRestDay)
        assertEquals(4, week[5].assignedSplitIndex)

        val threeRest = WeeklySchedulePlanner.toggleRestDay(
            currentRestDays = defaultRest,
            dayIso = 3,
            fallbackFrequency = com.example.domain.WeeklyFrequency.FIVE_DAYS
        )
        assertEquals(setOf(3, 5, 7), threeRest)
        assertEquals(
            com.example.domain.WeeklyFrequency.FOUR_DAYS,
            WeeklySchedulePlanner.frequencyForRestDays(threeRest)
        )

        // Verify Wide-Grip Lat Pulldown maps to Lats (Back) and never Forearms & Grip!
        assertEquals(
            "Lats (Back)",
            WeeklySchedulePlanner.whatExerciseDealsWith("Wide-Grip Lat Pulldown", "Latissimus Dorsi")
        )

        val specialtyIds = HomeWorkoutCatalog.SPECIALTY_GOAL_WORKOUTS.map { it.id }.toSet()
        assertTrue(specialtyIds.contains("track_grip_power"))
        assertTrue(specialtyIds.contains("track_pelvic_kegel"))
        assertTrue(specialtyIds.contains("track_raw_strength"))

        // Verify 7-Day, 14-Day & 28-Day Challenges are registered in ALL_HUB_CATEGORY_WORKOUTS without rep ranges
        val challengeIds = HomeWorkoutCatalog.CHALLENGE_WORKOUTS.map { it.id }.toSet()
        assertTrue("Expected >= 11 challenges in CHALLENGE_WORKOUTS", challengeIds.size >= 11)
        assertTrue(challengeIds.contains("challenge_7d_core_waist"))
        assertTrue(challengeIds.contains("challenge_7d_pushup_chest"))
        assertTrue(challengeIds.contains("challenge_28d_full_body"))
        assertTrue(challengeIds.contains("challenge_28d_home_lean"))
        assertTrue(
            HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.any { it.category == SpecialtyTrackCategory.CHALLENGES }
        )

        HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.forEach { track ->
            track.exercises.forEach { ex ->
                assertFalse(
                    "Specialty/Challenge setsAndRepsLabel must be decisive without ranges: ${ex.setsAndRepsLabel}",
                    ex.setsAndRepsLabel.contains("–") || ex.setsAndRepsLabel.contains("-")
                )
            }
        }
    }

    @Test
    fun progressiveLoadEngine_tracksFourWeeksExplicitlyAndScalesStandaloneChallenges() {
        // Unified ExperienceLevel terminology across entire app ("Beginner", "Intermediate", "Advanced")
        assertEquals("Beginner", ExperienceLevel.NEW_BEGINNER.label)
        assertEquals("Intermediate", ExperienceLevel.BEGINNER_JOINT_SAFE.label)
        assertEquals("Advanced", ExperienceLevel.INTERMEDIATE.label)

        // Week 1 -> Week 2 -> Week 3 -> Week 4 progression on 5-day schedule
        val w1Status = ProgressiveLoadEngine.computeFourWeekTrack(completedWorkoutsCount = 0, daysPerWeek = 5)
        val w2Status = ProgressiveLoadEngine.computeFourWeekTrack(completedWorkoutsCount = 5, daysPerWeek = 5)
        val w3Status = ProgressiveLoadEngine.computeFourWeekTrack(completedWorkoutsCount = 10, daysPerWeek = 5)
        val w4Status = ProgressiveLoadEngine.computeFourWeekTrack(completedWorkoutsCount = 15, daysPerWeek = 5)

        assertEquals(1, w1Status.activeViewedWeek)
        assertEquals(0, w1Status.rotationIndex)
        assertEquals(2, w2Status.activeViewedWeek)
        assertEquals(0, w2Status.rotationIndex)
        assertEquals(3, w3Status.activeViewedWeek)
        assertEquals(1, w3Status.rotationIndex) // Rotates to fresh exercise angles in Week 3!
        assertEquals(4, w4Status.activeViewedWeek)
        assertEquals(1, w4Status.rotationIndex)

        val w1Target = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 20f,
            specTotalSets = 4,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 67f,
            sex = com.example.domain.BiologicalSex.MALE,
            experience = ExperienceLevel.NEW_BEGINNER,
            completedWorkoutsCount = 0,
            daysPerWeek = 5,
            trackWeekOverride = 1
        )
        val w2Target = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 20f,
            specTotalSets = 4,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 67f,
            sex = com.example.domain.BiologicalSex.MALE,
            experience = ExperienceLevel.NEW_BEGINNER,
            completedWorkoutsCount = 5,
            daysPerWeek = 5,
            trackWeekOverride = 2
        )
        val w3Target = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 20f,
            specTotalSets = 4,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 67f,
            sex = com.example.domain.BiologicalSex.MALE,
            experience = ExperienceLevel.NEW_BEGINNER,
            completedWorkoutsCount = 10,
            daysPerWeek = 5,
            trackWeekOverride = 3
        )
        val w4Target = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 20f,
            specTotalSets = 4,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 67f,
            sex = com.example.domain.BiologicalSex.MALE,
            experience = ExperienceLevel.NEW_BEGINNER,
            completedWorkoutsCount = 15,
            daysPerWeek = 5,
            trackWeekOverride = 4
        )

        // Never Trained (67 kg) starts at 3 full working sets with beginner-safe ~7 kg dumbbells in Week 1 (never 2-set exercises)
        assertEquals(3, w1Target.sets)
        assertTrue("Expected beginner-safe dumbbell weight <= 9 kg, got ${w1Target.loadKg}", w1Target.loadKg in 4f..9f)
        // Week 2 adds +2 reps per set while maintaining 3 solid sets
        assertEquals(w1Target.repsOrSeconds + 2, w2Target.repsOrSeconds)
        assertEquals(3, w2Target.sets)
        // Week 3 & Week 4 step up load safely and peak reps/sets in Week 4
        assertTrue(w3Target.loadKg >= w1Target.loadKg)
        assertTrue(w4Target.repsOrSeconds > w1Target.repsOrSeconds)
        assertTrue(w4Target.loadKg > w1Target.loadKg)
        assertEquals(4, w4Target.sets)

        // Standalone 7-Day / 28-Day Challenge scaling by user-selected challenge level
        val (firstTimeSets, firstTimeReps) = ProgressiveLoadEngine.scaleStandaloneChallengeMove(
            baseSets = 3,
            baseRepsOrSec = 14,
            isTimedSeconds = false,
            challengeLevel = ExperienceLevel.NEW_BEGINNER
        )
        val (advSets, advReps) = ProgressiveLoadEngine.scaleStandaloneChallengeMove(
            baseSets = 3,
            baseRepsOrSec = 14,
            isTimedSeconds = false,
            challengeLevel = ExperienceLevel.INTERMEDIATE
        )
        assertTrue(firstTimeSets < advSets)
        assertTrue(firstTimeReps < advReps)
    }

    @Test
    fun weeklyExerciseRotationAndRestDayFlows_rotateExercisesWithoutConfusingSchedule() {
        val weeks1To2Split = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.NEW_BEGINNER,
            frequency = com.example.domain.WeeklyFrequency.FIVE_DAYS,
            rotationWeek = 0
        )
        val weeks3To4Split = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.NEW_BEGINNER,
            frequency = com.example.domain.WeeklyFrequency.FIVE_DAYS,
            rotationWeek = 1
        )
        assertEquals(weeks1To2Split.size, weeks3To4Split.size)
        assertEquals("Chest & Triceps", weeks1To2Split[0].title)
        assertTrue(weeks1To2Split[0].exercises.map { it.name } != weeks3To4Split[0].exercises.map { it.name })
        weeks3To4Split.forEach { day ->
            day.exercises.forEach { ex ->
                assertFalse(ex.repPrescription.contains("–") || ex.repPrescription.contains("-"))
            }
        }

        val weekSlots = WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = weeks1To2Split,
            restDaysIso = setOf(5, 7),
            referenceDate = java.time.LocalDate.of(2026, 11, 9)
        )
        assertEquals("Chest", weekSlots[0].shortPillTag)
        assertEquals("Back", weekSlots[1].shortPillTag)
        assertEquals("Legs", weekSlots[2].shortPillTag)
        assertEquals("Rest", weekSlots[4].shortPillTag)
        assertEquals("Rest", weekSlots[6].shortPillTag)

        val fridayFlow = HomeWorkoutCatalog.getRestDayBloodFlowWorkout(dayOfWeekIso = 5, rotationWeek = 0)
        val sundayFlow = HomeWorkoutCatalog.getRestDayBloodFlowWorkout(dayOfWeekIso = 7, rotationWeek = 0)
        assertTrue(fridayFlow.id != sundayFlow.id)
        assertEquals(3, fridayFlow.exercises.size)
        assertEquals(3, sundayFlow.exercises.size)
        assertTrue(fridayFlow.exercises.all { it.totalSets == 1 && it.defaultLoadKg == 0f })
        assertTrue(sundayFlow.exercises.all { it.totalSets == 1 && it.defaultLoadKg == 0f })
    }

    @Test
    fun honestTimelineOptionalMeasurementsAndSettingsDose_workWithoutSugarcoating() {
        // 1. Optional weight/height visual baseline estimation
        val (stockyW, stockyH) = CalibrationCalculator.estimateBaselineFromVisualShape(
            startingShapeId = "shape_7_short_stocky",
            sex = com.example.domain.BiologicalSex.MALE
        )
        val (obeseW, obeseH) = CalibrationCalculator.estimateBaselineFromVisualShape(
            startingShapeId = "shape_1_high_bf",
            sex = com.example.domain.BiologicalSex.MALE
        )
        assertTrue(stockyH < obeseH)
        assertTrue(obeseW > stockyW)

        // 2. Honest un-sugarcoated timeline: Very Obese -> Lean Abs takes meaningfully longer than Average -> Fat Loss
        val obeseToAbs = CalibrationCalculator.computeHonestTimeline(
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_3_athletic",
            daysPerWeek = 4,
            weightKg = obeseW,
            heightCm = obeseH,
            measurementsKnown = false
        )
        val avgToFlatWaist = CalibrationCalculator.computeHonestTimeline(
            startingShapeId = "shape_4_average_untrained",
            goalCardId = "goal_1_fat_loss",
            daysPerWeek = 4,
            weightKg = 74f,
            heightCm = 176f,
            measurementsKnown = true
        )
        assertTrue("Very obese to abs must be >= 28 weeks, got ${obeseToAbs.minWeeks}", obeseToAbs.minWeeks >= 28)
        assertTrue(obeseToAbs.minWeeks > avgToFlatWaist.maxWeeks)
        assertTrue(obeseToAbs.monthsRangeLabel.contains("Months"))
        assertTrue(obeseToAbs.honestTruthBody.isNotBlank())

        // 3. Settings Daily Exercise Dose (3, 5, 6 exercises per day)
        listOf(3, 5, 6).forEach { count ->
            val split = CombatSplitCatalog.getSplitForProfile(
                sex = com.example.domain.BiologicalSex.MALE,
                ageTier = com.example.domain.AgeTier.UNDER_30,
                experience = ExperienceLevel.NEW_BEGINNER,
                frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
                exercisesPerDay = count
            )
            split.forEach { day ->
                assertEquals(count, day.exercises.size)
                day.exercises.forEach { ex ->
                    assertFalse(ex.repPrescription.contains("–") || ex.repPrescription.contains("-"))
                }
            }
        }

        // 4. 5-Minute Minimum Habit Rescue ("No-Zero-Day" Rule) + Multi-Language Strings
        val rescue = HomeWorkoutCatalog.LOW_ENERGY_RESCUE_WORKOUT
        assertEquals(5, rescue.durationMinutes)
        assertEquals(3, rescue.exercises.size)
        assertTrue(rescue.exercises.all { it.defaultLoadKg == 0f })

        assertEquals("Settings", stringsForLanguage(AppLanguage.ENGLISH).navSettings)
        assertEquals("Mipangilio", stringsForLanguage(AppLanguage.SWAHILI).navSettings)
        assertEquals("Réglages", stringsForLanguage(AppLanguage.FRENCH).navSettings)
        assertEquals("Ajustes", stringsForLanguage(AppLanguage.SPANISH).navSettings)

        assertEquals("80 kg", com.example.domain.UnitFormatter.formatWeightRounded(80f, useMetric = true))
        assertEquals("176 lb", com.example.domain.UnitFormatter.formatWeightRounded(80f, useMetric = false))
        assertEquals("180 cm", com.example.domain.UnitFormatter.formatHeight(180f, useMetric = true))
        assertEquals("5'11\"", com.example.domain.UnitFormatter.formatHeight(180f, useMetric = false))
    }

    @Test
    fun workoutIntensityAndFitnessMusicTracks_scaleExercisesSetsAndCaloriesAccurately() {
        val simple = com.example.domain.WorkoutIntensityMode.SIMPLE
        val moderate = com.example.domain.WorkoutIntensityMode.MODERATE
        val extensive = com.example.domain.WorkoutIntensityMode.EXTENSIVE

        assertEquals(3, simple.exercisesCount)
        assertEquals(5, moderate.exercisesCount)
        assertEquals(6, extensive.exercisesCount)
        assertEquals(simple, com.example.domain.WorkoutIntensityMode.fromExercisesCount(3))
        assertEquals(moderate, com.example.domain.WorkoutIntensityMode.fromExercisesCount(5))
        assertEquals(extensive, com.example.domain.WorkoutIntensityMode.fromExercisesCount(6))

        val simpleTarget = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 24f,
            specTotalSets = 4,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 78f,
            sex = com.example.domain.BiologicalSex.MALE,
            experience = ExperienceLevel.INTERMEDIATE,
            completedWorkoutsCount = 5,
            daysPerWeek = 5,
            trackWeekOverride = 2,
            intensityMode = simple
        )
        val moderateTarget = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 24f,
            specTotalSets = 4,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 78f,
            sex = com.example.domain.BiologicalSex.MALE,
            experience = ExperienceLevel.INTERMEDIATE,
            completedWorkoutsCount = 5,
            daysPerWeek = 5,
            trackWeekOverride = 2,
            intensityMode = moderate
        )
        val extensiveTarget = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 24f,
            specTotalSets = 4,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 78f,
            sex = com.example.domain.BiologicalSex.MALE,
            experience = ExperienceLevel.INTERMEDIATE,
            completedWorkoutsCount = 5,
            daysPerWeek = 5,
            trackWeekOverride = 2,
            intensityMode = extensive
        )

        assertTrue(simpleTarget.sets < moderateTarget.sets)
        assertTrue(extensiveTarget.sets >= moderateTarget.sets)
        assertTrue(simpleTarget.loadKg <= moderateTarget.loadKg)
        assertTrue(extensiveTarget.loadKg >= moderateTarget.loadKg)

        val simpleKcal = ProgressiveLoadEngine.estimateSessionCalories(simple, isHomeMode = false, bodyweightKg = 78f)
        val modKcal = ProgressiveLoadEngine.estimateSessionCalories(moderate, isHomeMode = false, bodyweightKg = 78f)
        val extKcal = ProgressiveLoadEngine.estimateSessionCalories(extensive, isHomeMode = false, bodyweightKg = 78f)
        assertTrue(simpleKcal < modKcal && modKcal < extKcal)

        val tracks = com.example.system.WorkoutMusicTrack.entries
        assertEquals(3, tracks.size)
        assertEquals(listOf(130, 108, 118), tracks.map { it.bpm })
        tracks.forEach { track ->
            assertFalse("No ugly BPM jargon allowed in track title: ${track.title}", track.title.contains("BPM", ignoreCase = true))
            assertFalse("No ugly BPM jargon allowed in track shortLabel: ${track.shortLabel}", track.shortLabel.contains("BPM", ignoreCase = true))
            assertFalse("No ugly BPM jargon allowed in track subtitle: ${track.vibeSubtitle}", track.vibeSubtitle.contains("BPM", ignoreCase = true))
        }

        // Verify 4 independent Motivation Audio & Coach modes (Both On, Music Only, Voice Only, Mute All)
        val both = com.example.domain.WorkoutAudioCoachMode.BOTH_ACTIVE
        val musicOnly = com.example.domain.WorkoutAudioCoachMode.MUSIC_ONLY
        val voiceOnly = com.example.domain.WorkoutAudioCoachMode.VOICE_ONLY
        val muted = com.example.domain.WorkoutAudioCoachMode.MUTED
        assertTrue(both.musicEnabled && both.voiceEnabled)
        assertTrue(musicOnly.musicEnabled && !musicOnly.voiceEnabled)
        assertTrue(!voiceOnly.musicEnabled && voiceOnly.voiceEnabled)
        assertTrue(!muted.musicEnabled && !muted.voiceEnabled)

        // Verify Beginners NEVER get forced into slow-motion TUT reps on push-ups/squats:
        // Beginners move at a crisp, natural rhythm while receiving longer pre-set setup time,
        // lighter loads, fewer starting bodyweight reps, and easier incline angles.
        assertTrue(
            ExperienceLevel.NEW_BEGINNER.bodyweightRepDurationMs <=
                ExperienceLevel.INTERMEDIATE.bodyweightRepDurationMs
        )
        assertTrue(
            ExperienceLevel.NEW_BEGINNER.strengthRepDurationMs <=
                ExperienceLevel.INTERMEDIATE.strengthRepDurationMs
        )
        assertTrue(ExperienceLevel.NEW_BEGINNER.bodyweightRepDurationMs in 1900L..2250L)
        assertTrue(
            ExperienceLevel.NEW_BEGINNER.prepLeadInMs >
                ExperienceLevel.INTERMEDIATE.prepLeadInMs
        )

        val beginnerBodyweightSquat = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 0f,
            specTotalSets = 3,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = true,
            bodyweightKg = 75f,
            sex = com.example.domain.BiologicalSex.MALE,
            experience = ExperienceLevel.NEW_BEGINNER,
            completedWorkoutsCount = 0,
            daysPerWeek = 4,
            trackWeekOverride = 1
        )
        val experiencedBodyweightSquat = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 0f,
            specTotalSets = 3,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = true,
            bodyweightKg = 75f,
            sex = com.example.domain.BiologicalSex.MALE,
            experience = ExperienceLevel.INTERMEDIATE,
            completedWorkoutsCount = 0,
            daysPerWeek = 4,
            trackWeekOverride = 1
        )
        assertTrue(beginnerBodyweightSquat.repsOrSeconds < experiencedBodyweightSquat.repsOrSeconds)

        // Verify continuous intermediate biomechanical contraction (no binary 0/1 start-end jump)
        val c0 = com.example.ui.components.computeBiomechanicalContraction(0.0f)
        val c15 = com.example.ui.components.computeBiomechanicalContraction(0.15f)
        val c30 = com.example.ui.components.computeBiomechanicalContraction(0.30f)
        val c50 = com.example.ui.components.computeBiomechanicalContraction(0.50f)
        val c75 = com.example.ui.components.computeBiomechanicalContraction(0.75f)
        assertTrue(c0 < 0.05f)
        assertTrue(c15 in 0.15f..0.40f)
        assertTrue(c30 in 0.60f..0.88f)
        assertTrue(c50 > 0.96f)
        assertTrue(c75 in 0.35f..0.65f)
    }

    @Test
    fun liveCoachGuide_all17MovementsHaveDirectionalPhysicalElevationAndDialogue() {
        for (type in com.example.domain.ExerciseAnimationType.entries) {
            val guide = com.example.ui.components.resolveLiveCoachGuide(type)
            assertTrue(guide.phaseOneCommand.isNotBlank())
            assertTrue(guide.phaseTwoCommand.isNotBlank())
            assertTrue(guide.phaseOneCoachDialogue.isNotBlank())
            assertTrue(guide.phaseTwoCoachDialogue.isNotBlank())
            assertTrue(guide.setupRule.length in 20..120)
        }
        // Squat & Push-Up start at TOP (1f -> 0f down, then 0f -> 1f drive UP)
        val squat = com.example.ui.components.resolveLiveCoachGuide(com.example.domain.ExerciseAnimationType.BODYWEIGHT_SQUATS)
        assertTrue(squat.startsAtTop)
        val pushup = com.example.ui.components.resolveLiveCoachGuide(com.example.domain.ExerciseAnimationType.STANDARD_PUSH_UPS)
        assertTrue(pushup.startsAtTop)

        // DB Press & DB Curl start at BOTTOM (0f -> 1f drive UP, then 1f -> 0f lower)
        val dbPress = com.example.ui.components.resolveLiveCoachGuide(com.example.domain.ExerciseAnimationType.INCLINE_DB_PRESS)
        assertTrue(!dbPress.startsAtTop)
        val dbCurl = com.example.ui.components.resolveLiveCoachGuide(com.example.domain.ExerciseAnimationType.INCLINE_DB_CURL)
        assertTrue(!dbCurl.startsAtTop)
    }

    @Test
    fun exerciseAnimationMediaResolver_everyWorkoutPlaylistResolvesDistinctUnifiedGifs() {
        val goals = listOf("goal_1_fat_loss", "goal_3_athletic", "goal_2_vtaper", "goal_4_power_mass")
        val starts = listOf("shape_5_underweight", "shape_4_average_untrained", "shape_1_high_bf")

        for (sex in com.example.domain.BiologicalSex.entries) {
            for (goalId in goals) {
                for (startId in starts) {
                    val split = CombatSplitCatalog.getSplitForProfile(
                        sex = sex,
                        ageTier = com.example.domain.AgeTier.UNDER_30,
                        experience = ExperienceLevel.NEW_BEGINNER,
                        frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
                        startingShapeId = startId,
                        goalCardId = goalId
                    )
                    for (day in split) {
                        for (env in com.example.data.local.TrainingEnvironment.entries) {
                            val warmups = com.example.domain.CoachTruthAndSplitAdvisor.getPreWorkoutWarmupSpecs(
                                day = day,
                                experience = ExperienceLevel.NEW_BEGINNER,
                                environment = env
                            )
                            val stretches = com.example.domain.CoachTruthAndSplitAdvisor.getPostWorkoutStretchSpecs(day)

                            val playlistPairs = buildList {
                                warmups.forEach { w ->
                                    val anim = com.example.ui.screens.inferGymAnimationForSpec(w, w.orderIndex, day.dayIndex)
                                    add(w.name to com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(w.name, anim))
                                }
                                day.exercises.forEachIndexed { idx, spec ->
                                    val variants = buildFallbackVariantsFor(
                                        spec = spec,
                                        index = idx,
                                        dayIndex = day.dayIndex,
                                        experienceLevel = ExperienceLevel.NEW_BEGINNER,
                                        sex = sex,
                                        daysPerWeek = 4,
                                        environment = env
                                    )
                                    assertEquals("Expected 3 swap options for ${spec.name} in $env", 3, variants.size)
                                    val swapOptionGifs = variants.map { v ->
                                        com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(v.name, v.animationType)
                                    }
                                    assertEquals(
                                        "All 3 Switch Exercise options must have distinct GIFs for ${spec.name} ($env): ${variants.map { it.name }} -> $swapOptionGifs",
                                        3,
                                        swapOptionGifs.distinct().size
                                    )

                                    val chosen = variants.first()
                                    add(chosen.name to swapOptionGifs.first())
                                }
                                stretches.forEach { s ->
                                    val anim = com.example.ui.screens.inferGymAnimationForSpec(s, s.orderIndex, day.dayIndex)
                                    add(s.name to com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(s.name, anim))
                                }
                            }

                            playlistPairs.forEach { (name, url) ->
                                assertTrue(
                                    "Expected multi-frame HD Muscle Guy GIF URL for $name, got $url",
                                    url.startsWith(com.example.system.ExerciseAnimationMediaResolver.HD_ANATOMICAL_GIF_BASE) &&
                                        url.endsWith(".gif")
                                )
                                val spec = com.example.system.ExerciseAnimationMediaResolver.resolveHybridSpec(
                                    name,
                                    com.example.domain.ExerciseAnimationType.BODYWEIGHT_SQUATS
                                )
                                assertTrue(
                                    "Expected ExerciseGymGifsDB v1.1.0 GIF URL for $name, got ${spec.animatedGifUrl}",
                                    spec.animatedGifUrl.startsWith(com.example.data.media.ExerciseMediaRepository.BASE_URL) &&
                                        spec.animatedGifUrl.endsWith(".gif")
                                )
                            }

                            val urls = playlistPairs.map { it.second }
                            assertEquals(
                                "Duplicate HD media found in $sex / $goalId / $startId / $env / ${day.title}: $playlistPairs",
                                playlistPairs.size,
                                urls.distinct().size
                            )
                        }
                    }
                }
            }
        }

        // Also verify all frequencies (3, 4, 5, 6 days) and Week B rotation
        for (sex in com.example.domain.BiologicalSex.entries) {
            for (freq in com.example.domain.WeeklyFrequency.entries) {
                for (rotation in listOf(0, 1)) {
                    for (exp in ExperienceLevel.entries) {
                        val split = CombatSplitCatalog.getSplitForProfile(
                            sex = sex,
                            ageTier = com.example.domain.AgeTier.UNDER_30,
                            experience = exp,
                            frequency = freq,
                            rotationWeek = rotation
                        )
                        for (day in split) {
                            for (env in com.example.data.local.TrainingEnvironment.entries) {
                                val warmups = com.example.domain.CoachTruthAndSplitAdvisor.getPreWorkoutWarmupSpecs(day, exp, env)
                                val stretches = com.example.domain.CoachTruthAndSplitAdvisor.getPostWorkoutStretchSpecs(day)
                                val playlistPairs = buildList {
                                    warmups.forEach { w ->
                                        val anim = com.example.ui.screens.inferGymAnimationForSpec(w, w.orderIndex, day.dayIndex)
                                        add(w.name to com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(w.name, anim))
                                    }
                                    day.exercises.forEachIndexed { idx, spec ->
                                        val chosen = buildFallbackVariantsFor(
                                            spec = spec,
                                            index = idx,
                                            dayIndex = day.dayIndex,
                                            experienceLevel = exp,
                                            sex = sex,
                                            daysPerWeek = freq.daysCount,
                                            environment = env
                                        ).first()
                                        add(chosen.name to com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(chosen.name, chosen.animationType))
                                    }
                                    stretches.forEach { s ->
                                        val anim = com.example.ui.screens.inferGymAnimationForSpec(s, s.orderIndex, day.dayIndex)
                                        add(s.name to com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(s.name, anim))
                                    }
                                }
                                assertEquals(
                                    "Duplicate GIF found in $sex / $freq / rot=$rotation / $exp / $env / ${day.title}: $playlistPairs",
                                    playlistPairs.size,
                                    playlistPairs.map { it.second }.distinct().size
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun beginnerPhysiology_adaptsAffordableKilogramsZeroJumpImpactAndJointSafeMovements() {
        // 1. Affordable light starter weights (2.0–4.0 kg) for isolation dumbbells + ±1 kg micro-steps under 12 kg
        val beginnerLatRaiseFemale = ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 8f,
            specTotalSets = 3,
            baseRepsOrSeconds = 12,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 58f,
            sex = com.example.domain.BiologicalSex.FEMALE,
            experience = ExperienceLevel.NEW_BEGINNER,
            completedWorkoutsCount = 0,
            daysPerWeek = 4,
            trackWeekOverride = 1
        )
        assertTrue(
            "Expected light affordable 2.0–3.5 kg dumbbells for first-time female lateral raise, got ${beginnerLatRaiseFemale.loadKg}",
            beginnerLatRaiseFemale.loadKg in 2.0f..3.5f
        )
        assertEquals(1f, ProgressiveLoadEngine.weightStepDeltaKg(beginnerLatRaiseFemale.loadKg), 0.001f)
        assertEquals(1f, ProgressiveLoadEngine.weightStepDeltaKg(12f), 0.001f)
        assertEquals(2f, ProgressiveLoadEngine.weightStepDeltaKg(16f), 0.001f)

        // 2. Home warm-up uses Low-Impact Step Jacks for NEW_BEGINNER; Gym warm-up NEVER uses Jumping Jacks!
        val day1 = CombatSplitCatalog.FOUR_DAY_SPLIT.first()
        val beginnerHomeWarmups = com.example.domain.CoachTruthAndSplitAdvisor.getPreWorkoutWarmupSpecs(
            day = day1,
            experience = ExperienceLevel.NEW_BEGINNER,
            environment = com.example.data.local.TrainingEnvironment.HOME
        )
        val gymWarmups = com.example.domain.CoachTruthAndSplitAdvisor.getPreWorkoutWarmupSpecs(
            day = day1,
            experience = ExperienceLevel.NEW_BEGINNER,
            environment = com.example.data.local.TrainingEnvironment.GYM
        )
        assertTrue(beginnerHomeWarmups.first().name.contains("Low-Impact Step Jacks"))
        assertEquals("00:30", beginnerHomeWarmups.first().repPrescription)
        assertTrue("Gym warm-up must NEVER use jumping jacks: ${gymWarmups.map { it.name }}", gymWarmups.none { "jack" in it.name.lowercase() })

        // 3. Home movement regressions for NEW_BEGINNER (Wall Push-Ups & Floor Tricep Dips in HOME mode)
        val athleticSplit = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.NEW_BEGINNER,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            goalCardId = "goal_3_athletic"
        )
        val allFourDaySpecs = athleticSplit.flatMap { day ->
            day.exercises.mapIndexed { idx, ex -> Triple(day.dayIndex, idx, ex) }
        }
        val (shDayIdx, shIdx, shoulderSpec) = allFourDaySpecs.first { (_, _, ex) ->
            ex.name.contains("Shoulder Press", ignoreCase = true)
        }
        val (dipDayIdx, dipIdx, dipSpec) = allFourDaySpecs.first { (_, _, ex) ->
            ex.name.contains("Dip", ignoreCase = true)
        }
        val shoulderHomeBeginner = buildFallbackVariantsFor(
            spec = shoulderSpec,
            index = shIdx,
            dayIndex = shDayIdx,
            experienceLevel = ExperienceLevel.NEW_BEGINNER,
            environment = com.example.data.local.TrainingEnvironment.HOME
        ).first()
        val tricepHomeBeginner = buildFallbackVariantsFor(
            spec = dipSpec,
            index = dipIdx,
            dayIndex = dipDayIdx,
            experienceLevel = ExperienceLevel.NEW_BEGINNER,
            environment = com.example.data.local.TrainingEnvironment.HOME
        ).first()
        assertEquals("Wall Push-Ups", shoulderHomeBeginner.name)
        assertEquals("Floor Tricep Dips", tricepHomeBeginner.name)

        // Unilateral split squats regress to rack-supported bodyweight balance mastery (0 kg) for NEW_BEGINNER in Gym
        val femaleSplit = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.FEMALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.NEW_BEGINNER,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS
        )
        val lungeSpec = femaleSplit.flatMap { it.exercises }.first {
            it.name.contains("Lunge", ignoreCase = true) || it.name.contains("Split Squat", ignoreCase = true)
        }
        val lungeGymBeginner = buildFallbackVariantsFor(
            spec = lungeSpec,
            index = 2,
            dayIndex = 2,
            experienceLevel = ExperienceLevel.NEW_BEGINNER,
            environment = com.example.data.local.TrainingEnvironment.GYM
        ).first()
        assertTrue("First-time beginner split squats must master bodyweight balance first", lungeGymBeginner.isBodyweight)

        // Standalone challenge regressions for NEW_BEGINNER
        val homeBurn = HomeWorkoutCatalog.QUICK_STRIKE_WORKOUTS.first()
        val jacksMove = homeBurn.exercises.first { it.animationType == com.example.domain.ExerciseAnimationType.JUMPING_JACKS }
        val regressedJacks = com.example.ui.screens.buildQuickStrikeVariant(jacksMove, ExperienceLevel.NEW_BEGINNER)
        assertEquals("Low-Impact Step Jacks", regressedJacks.name)

        val gripTrack = HomeWorkoutCatalog.SPECIALTY_GOAL_WORKOUTS.first { it.id == "track_grip_power" }
        val deadHangMove = gripTrack.exercises.first { it.name.contains("Dead Hang", ignoreCase = true) }
        val regressedHang = com.example.ui.screens.buildQuickStrikeVariant(deadHangMove, ExperienceLevel.NEW_BEGINNER)
        assertTrue(regressedHang.name.contains("Feet-Supported"))
    }

    @Test
    fun femaleBodyShapingAndWorkoutPhaseIdentity_curateFeminineCurvesAndDistinctPhaseHeaders() {
        val targets = SmartBodyMatcher.ALL_TARGET_GOALS
        assertEquals(
            listOf(
                "Slim Down & Flat Tummy",
                "Toned Waist & Sleek Shape",
                "Lifted Booty & Slim Waist",
                "Curvy Hourglass & Full Booty"
            ),
            targets.map { it.titleFemale }
        )
        targets.forEach { goal ->
            assertFalse(goal.titleFemale.contains("Strong & Powerful", ignoreCase = true))
            assertFalse(goal.musclesFemale.contains("Raw Strength", ignoreCase = true))
            val preset = com.example.ui.components.PhysiqueSilhouettePreset.fromCardId(goal.id)
            val femaleBadge = preset.badgeFor(com.example.domain.BiologicalSex.FEMALE)
            assertFalse(femaleBadge.contains("HEAVY MASS"))
            assertFalse(femaleBadge.contains("WIDE V-SHAPE"))
        }

        val femaleWorkoutIds = HomeWorkoutCatalog.workoutsForSex(com.example.domain.BiologicalSex.FEMALE).map { it.id }.toSet()
        assertTrue(femaleWorkoutIds.contains("challenge_7d_booty_lift"))
        assertTrue(femaleWorkoutIds.contains("challenge_28d_hourglass_curves"))
        assertTrue(femaleWorkoutIds.contains("track_glute_shelf_sculpt"))
        assertTrue(femaleWorkoutIds.contains("quick_slim_waist_legs"))
        assertFalse("Female hub should exclude male heavy chest push-up bulk challenge", femaleWorkoutIds.contains("challenge_7d_pushup_chest"))
        assertFalse("Female hub should exclude male forearm grip bulk track", femaleWorkoutIds.contains("track_grip_power"))

        val femaleGymBoosters = HomeWorkoutCatalog.dashboardBoostersForSex(
            com.example.domain.BiologicalSex.FEMALE,
            com.example.data.local.TrainingEnvironment.GYM
        ).map { it.id }
        assertTrue(femaleGymBoosters.contains("challenge_7d_booty_lift"))
        assertTrue(femaleGymBoosters.contains("track_glute_shelf_sculpt"))

        val pre = com.example.domain.SessionStageType.PRE_WARMUP
        val main = com.example.domain.SessionStageType.MAIN_WORKOUT
        val post = com.example.domain.SessionStageType.POST_STRETCH
        assertEquals("WARM-UP", pre.shortBadge)
        assertEquals("MAIN WORKOUT", main.shortBadge)
        assertEquals("COOL-DOWN", post.shortBadge)
        assertTrue(pre.phasePurposeSubtitle != main.phasePurposeSubtitle)
        assertTrue(main.phasePurposeSubtitle != post.phasePurposeSubtitle)
    }

    @Test
    fun physiologicalBlueprint_differentiatesSexStartingBodyGoalAndPureGymEquipment() {
        // 1. Slim Girl -> Curvy Hourglass vs Obese Woman -> Slim Down
        val slimGirlCurvy = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.FEMALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            startingShapeId = "shape_5_underweight",
            goalCardId = "goal_4_power_mass"
        )
        val obeseWomanSlim = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.FEMALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_1_fat_loss"
        )
        assertTrue(
            "Slim-to-Curvy Day 1 must differ from Obese-to-Slim Day 1",
            slimGirlCurvy[0].exercises.map { "${it.name}:${it.totalSets}x${it.targetRepsCount}" } !=
                obeseWomanSlim[0].exercises.map { "${it.name}:${it.totalSets}x${it.targetRepsCount}" }
        )
        assertEquals(4, slimGirlCurvy[0].exercises.first().totalSets)
        assertEquals(10, slimGirlCurvy[0].exercises.first().targetRepsCount)
        assertEquals(3, obeseWomanSlim[0].exercises.first().totalSets)
        assertEquals(15, obeseWomanSlim[0].exercises.first().targetRepsCount)

        // 2. Female vs Male with identical goal must have completely different workouts
        val maleMass = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            startingShapeId = "shape_5_underweight",
            goalCardId = "goal_4_power_mass"
        )
        assertTrue(slimGirlCurvy[0].title != maleMass[0].title)
        assertTrue(slimGirlCurvy[0].exercises.map { it.name } != maleMass[0].exercises.map { it.name })

        // 3. Male all 4 goals produce 4 distinct Day 1 prescriptions
        val maleGoalSignatures = listOf("goal_1_fat_loss", "goal_3_athletic", "goal_2_vtaper", "goal_4_power_mass").map { gId ->
            CombatSplitCatalog.getSplitForProfile(
                sex = com.example.domain.BiologicalSex.MALE,
                ageTier = com.example.domain.AgeTier.UNDER_30,
                experience = ExperienceLevel.INTERMEDIATE,
                frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
                startingShapeId = "shape_4_average_untrained",
                goalCardId = gId
            ).flatMap { d -> d.exercises.map { "${it.name}:${it.totalSets}x${it.targetRepsCount}" } }
        }
        assertEquals("All 4 Male goals must produce 4 distinct workout plans", 4, maleGoalSignatures.distinct().size)

        val femaleGoalSignatures = listOf("goal_1_fat_loss", "goal_3_athletic", "goal_2_vtaper", "goal_4_power_mass").map { gId ->
            CombatSplitCatalog.getSplitForProfile(
                sex = com.example.domain.BiologicalSex.FEMALE,
                ageTier = com.example.domain.AgeTier.UNDER_30,
                experience = ExperienceLevel.INTERMEDIATE,
                frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
                startingShapeId = "shape_4_average_untrained",
                goalCardId = gId
            ).flatMap { d -> d.exercises.map { "${it.name}:${it.totalSets}x${it.targetRepsCount}" } }
        }
        assertEquals("All 4 Female goals must produce 4 distinct workout plans", 4, femaleGoalSignatures.distinct().size)

        // 4. Strict Gym Environment Isolation: ZERO living-room floor push-ups, floor dips, floor crunches, doorframe rows, or backpack curls in GYM mode (even for NEW_BEGINNER!)
        val bannedHomeTermsInGym = listOf(
            "push-up", "pushup", "floor tricep dip", "floor abdominal", "doorframe", "backpack", "couch"
        )
        for (sex in com.example.domain.BiologicalSex.entries) {
            val gymSplit = CombatSplitCatalog.getSplitForProfile(
                sex = sex,
                ageTier = com.example.domain.AgeTier.UNDER_30,
                experience = ExperienceLevel.NEW_BEGINNER,
                frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS
            )
            gymSplit.forEach { day ->
                day.exercises.forEachIndexed { idx, spec ->
                    val gymOptions = buildFallbackVariantsFor(
                        spec = spec,
                        index = idx,
                        dayIndex = day.dayIndex,
                        experienceLevel = ExperienceLevel.NEW_BEGINNER,
                        sex = sex,
                        environment = com.example.data.local.TrainingEnvironment.GYM
                    )
                    assertEquals(3, gymOptions.size)
                    assertEquals(3, gymOptions.map { it.name }.distinct().size)
                    gymOptions.forEach { opt ->
                        val lower = opt.name.lowercase()
                        bannedHomeTermsInGym.forEach { banned ->
                            assertFalse(
                                "Home exercise '$banned' leaked into GYM option '${opt.name}' for ${spec.name}",
                                banned in lower
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun workoutPacksTaxonomy_adaptsAcrossGenderGoalsBodyFramesAndEquipmentWithoutEmptyCategories() {
        // 1. Rich catalog coverage and clean category taxonomy (no confusing "At Home" tab mixed with muscle groups)
        assertTrue(
            "Expected >= 30 structured workout packs, got ${HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.size}",
            HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.size >= 30
        )
        for (sex in com.example.domain.BiologicalSex.entries) {
            val cats = HomeWorkoutCatalog.categoriesForSex(sex)
            assertFalse("Internal HOME_BACKUP must not appear as a category chip", cats.contains(SpecialtyTrackCategory.HOME_BACKUP))
            assertTrue(cats.contains(SpecialtyTrackCategory.FOR_YOU))
            assertTrue(cats.contains(SpecialtyTrackCategory.MUSCLE_FOCUS))
            assertTrue(cats.contains(SpecialtyTrackCategory.ARMS_POSTURE))
            assertTrue(cats.contains(SpecialtyTrackCategory.CORE_WAIST))
            assertTrue(cats.contains(SpecialtyTrackCategory.FAT_BURN))
            assertTrue(cats.contains(SpecialtyTrackCategory.CHALLENGES))
            assertTrue(cats.contains(SpecialtyTrackCategory.VITALITY_KEGEL))
        }

        // 2. Strict Equipment Isolation under MATCHED filter (Gym vs Home) + Zero Empty Categories across all filters
        for (sex in com.example.domain.BiologicalSex.entries) {
            val gymMatchedAll = HomeWorkoutCatalog.workoutsForProfile(
                sex = sex,
                category = SpecialtyTrackCategory.ALL,
                equipmentFilter = com.example.domain.PackEquipmentFilter.MATCHED,
                activeEnvironment = com.example.data.local.TrainingEnvironment.GYM
            )
            assertTrue(gymMatchedAll.isNotEmpty())
            assertTrue(
                "GYM Matched filter must never leak NO_EQUIPMENT_HOME bedroom packs",
                gymMatchedAll.none { it.equipmentMode == com.example.domain.PackEquipmentMode.NO_EQUIPMENT_HOME }
            )

            val homeMatchedAll = HomeWorkoutCatalog.workoutsForProfile(
                sex = sex,
                category = SpecialtyTrackCategory.ALL,
                equipmentFilter = com.example.domain.PackEquipmentFilter.MATCHED,
                activeEnvironment = com.example.data.local.TrainingEnvironment.HOME
            )
            assertTrue(homeMatchedAll.isNotEmpty())
            assertTrue(
                "HOME Matched filter must never leak FULL_GYM or DUMBBELL_SMALL_GYM packs",
                homeMatchedAll.none {
                    it.equipmentMode == com.example.domain.PackEquipmentMode.FULL_GYM ||
                        it.equipmentMode == com.example.domain.PackEquipmentMode.DUMBBELL_SMALL_GYM
                }
            )

            for (env in com.example.data.local.TrainingEnvironment.entries) {
                for (eqFilter in com.example.domain.PackEquipmentFilter.entries) {
                    for (cat in HomeWorkoutCatalog.categoriesForSex(sex)) {
                        val packs = HomeWorkoutCatalog.workoutsForProfile(
                            sex = sex,
                            category = cat,
                            equipmentFilter = eqFilter,
                            activeEnvironment = env
                        )
                        assertTrue(
                            "Category $cat with equipmentFilter=$eqFilter in env=$env for sex=$sex must never be empty!",
                            packs.isNotEmpty()
                        )
                    }
                }
            }
        }

        // 3. Slim-to-Curvy Female vs Heavy-Frame Fat-Burn Ranking
        val slimFemaleCurvyPacks = HomeWorkoutCatalog.workoutsForProfile(
            sex = com.example.domain.BiologicalSex.FEMALE,
            goalCardId = "goal_4_power_mass",
            startingShapeId = "shape_5_underweight",
            category = SpecialtyTrackCategory.FOR_YOU,
            equipmentFilter = com.example.domain.PackEquipmentFilter.MATCHED,
            activeEnvironment = com.example.data.local.TrainingEnvironment.GYM
        )
        assertEquals(
            com.example.domain.PackGoalFocus.GLUTES_CURVES,
            slimFemaleCurvyPacks.first().goalFocus
        )

        val heavyMaleFatBurnPacks = HomeWorkoutCatalog.workoutsForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            goalCardId = "goal_1_fat_loss",
            startingShapeId = "shape_1_high_bf",
            category = SpecialtyTrackCategory.FOR_YOU,
            equipmentFilter = com.example.domain.PackEquipmentFilter.MATCHED,
            activeEnvironment = com.example.data.local.TrainingEnvironment.GYM
        )
        assertTrue(
            heavyMaleFatBurnPacks.first().goalFocus == com.example.domain.PackGoalFocus.FAT_LOSS_SLIMMING ||
                heavyMaleFatBurnPacks.first().id == "track_male_gym_fat_furnace"
        )

        // 4. Extra-Pack 3-Option Exercise Swap Coverage (Prescribed / Small-Gym Dumbbells / Joint-Easy Bodyweight)
        HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.forEach { pack ->
            pack.exercises.forEach { move ->
                val lowerBadge = move.stationBadge.lowercase()
                if (!("warm" in lowerBadge || "stretch" in lowerBadge || "cool" in lowerBadge)) {
                    val swapOptions = com.example.ui.screens.buildQuickStrikeVariantsList(move)
                    assertEquals("Expected 3 swap options for ${move.name} in ${pack.id}", 3, swapOptions.size)
                    assertEquals(
                        "Expected 3 distinct exercise names for ${move.name} (${swapOptions.map { it.name }})",
                        3,
                        swapOptions.map { it.name }.distinct().size
                    )
                }
            }
        }
    }

    @Test
    fun saturdayFirstTimeInstall_startsDayOneOnSaturdayAndMarksMonToFriPreStart() {
        val fourDaySplit = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.NEW_BEGINNER,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS
        )
        // 1. User installs app on Friday 2026-11-20 (ISO day 5, initially a Rest Day in default 4-day split)
        val fridayDate = java.time.LocalDate.of(2026, 11, 20)
        assertEquals(5, fridayDate.dayOfWeek.value)
        val defaultRest = WeeklySchedulePlanner.defaultRestDaysFor(com.example.domain.WeeklyFrequency.FOUR_DAYS)
        assertTrue("Friday is initially a rest day in default 4-day split", 5 in defaultRest)

        val fridayAdjustedRest = WeeklySchedulePlanner.ensureDayIsTrainingDay(
            currentRestDays = defaultRest,
            dayIso = fridayDate.dayOfWeek.value,
            fallbackFrequency = com.example.domain.WeeklyFrequency.FOUR_DAYS
        )
        assertFalse("Friday must be converted to an active training day", 5 in fridayAdjustedRest)

        // 2. User installs app on Saturday 2026-11-21 (ISO day 6) -> Mon..Fri are "—", Saturday is Day 1 (index 0), NEVER Day 6!
        val saturdayDate = java.time.LocalDate.of(2026, 11, 21)
        assertEquals(6, saturdayDate.dayOfWeek.value)
        val saturdayAdjustedRest = WeeklySchedulePlanner.ensureDayIsTrainingDay(
            currentRestDays = defaultRest,
            dayIso = saturdayDate.dayOfWeek.value,
            fallbackFrequency = com.example.domain.WeeklyFrequency.FOUR_DAYS
        )
        val week = WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = fourDaySplit,
            restDaysIso = saturdayAdjustedRest,
            referenceDate = saturdayDate,
            planStartDateIso = saturdayDate.toString(),
            activeSplitIndex = 0
        )
        assertEquals(7, week.size)
        (0..4).forEach { idx ->
            assertTrue("Expected slot $idx to be before plan start", week[idx].isBeforePlanStart)
            assertEquals("—", week[idx].shortPillTag)
            org.junit.Assert.assertNull(week[idx].assignedSplitIndex)
        }
        assertFalse(week[5].isBeforePlanStart)
        assertFalse(week[5].isRestDay)
        assertTrue(week[5].isToday)
        assertEquals("Saturday first-time user must start on Day 1 (index 0)", 0, week[5].assignedSplitIndex)

        // Start Monday option from Saturday resolves cleanly to Monday 2026-11-23
        assertEquals(
            java.time.LocalDate.of(2026, 11, 23),
            com.example.domain.PlanStartOption.START_MONDAY.resolveDate(saturdayDate)
        )

        // WorkoutHistoryRecord encode/decode & streak computation
        val records = listOf(
            com.example.domain.WorkoutHistoryRecord(
                id = "rec_1",
                dateIso = "2026-11-21",
                epochMs = 1_795_200_000_000L,
                title = "Day 1 • Chest & Triceps",
                durationMinutes = 35,
                setsCompleted = 14,
                estimatedKcal = 260
            ),
            com.example.domain.WorkoutHistoryRecord(
                id = "rec_2",
                dateIso = "2026-11-20",
                epochMs = 1_795_113_600_000L,
                title = "5-Min Habit Rescue",
                durationMinutes = 5,
                setsCompleted = 3,
                estimatedKcal = 40
            )
        )
        val encoded = records.map { it.encode() }
        val decoded = encoded.mapNotNull { com.example.domain.WorkoutHistoryRecord.decode(it) }
        assertEquals(2, decoded.size)
        assertEquals("Day 1 • Chest & Triceps", decoded.first().title)
        assertEquals(
            2,
            WeeklySchedulePlanner.computeStreakDays(
                completedDatesIso = decoded.map { it.dateIso }.toSet(),
                restDaysIso = emptySet(),
                today = saturdayDate
            )
        )
    }

    @Test
    fun workoutCoverResolver_enforcesStrict100PercentGenderSeparationAcrossAllScreens() {
        val femaleOnlyDrawables = setOf(
            R.drawable.img_female_home_1795026870729,
            R.drawable.img_female_stretch_1795026870917,
            R.drawable.img_cover_back_shoulders_1794761630996,
            R.drawable.img_cover_leg_day_power_1794761630544,
            R.drawable.img_cover_abs_core_1794570081800,
            R.drawable.img_calisthenics_female_handstand_1795114083854,
            R.drawable.img_calisthenics_female_bars_1795114084511
        )
        val maleOnlyDrawables = setOf(
            R.drawable.img_hero_idol_splash_1794508264671,
            R.drawable.img_workout_hub_banner_1794761668870,
            R.drawable.img_male_back_1795026866340,
            R.drawable.img_male_legs_1795026867840,
            R.drawable.img_male_abs_1795026870074,
            R.drawable.img_cover_chest_arms_1794570080759,
            R.drawable.img_cover_raw_strength_1794572460981,
            R.drawable.img_cover_gym_program_1794570078368,
            R.drawable.img_cover_home_wakeup_1794570079145,
            R.drawable.img_cover_grip_power_1794572439024,
            R.drawable.img_cover_core_vitality_1794572439738,
            R.drawable.img_cover_posture_stretch_1794570082806,
            R.drawable.img_calisthenics_male_bars_1795114084816,
            R.drawable.img_calisthenics_male_planche_1795114083910
        )

        // 1. Male profile NEVER sees a female athlete photo anywhere
        val maleSex = com.example.domain.BiologicalSex.MALE
        assertFalse(com.example.ui.components.WorkoutCoverResolver.bannerForSplash(maleSex) in femaleOnlyDrawables)
        assertFalse(com.example.ui.components.WorkoutCoverResolver.bannerForWorkoutHub(maleSex) in femaleOnlyDrawables)
        assertFalse(com.example.ui.components.WorkoutCoverResolver.bannerForProgress(maleSex) in femaleOnlyDrawables)
        assertFalse(com.example.ui.components.WorkoutCoverResolver.coverForRestDay(maleSex) in femaleOnlyDrawables)
        (1..5).forEach { step ->
            assertFalse(
                "Male onboarding step $step leaked female photo",
                com.example.ui.components.WorkoutCoverResolver.bannerForOnboardingStep(step, maleSex) in femaleOnlyDrawables
            )
        }
        val maleSplit = CombatSplitCatalog.getSplitForProfile(
            sex = maleSex,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FIVE_DAYS
        )
        maleSplit.forEach { day ->
            for (env in com.example.data.local.TrainingEnvironment.entries) {
                val res = com.example.ui.components.WorkoutCoverResolver.coverForScheduledDay(day, env, maleSex)
                assertFalse("Male scheduled day '${day.title}' ($env) leaked female photo!", res in femaleOnlyDrawables)
            }
        }
        HomeWorkoutCatalog.workoutsForSex(maleSex).forEach { pack ->
            val res = com.example.ui.components.WorkoutCoverResolver.coverForQuickWorkout(pack, maleSex)
            assertFalse("Male pack '${pack.id}' leaked female photo!", res in femaleOnlyDrawables)
        }

        // 2. Female profile NEVER sees a male athlete photo anywhere
        val femaleSex = com.example.domain.BiologicalSex.FEMALE
        assertFalse(com.example.ui.components.WorkoutCoverResolver.bannerForSplash(femaleSex) in maleOnlyDrawables)
        assertFalse(com.example.ui.components.WorkoutCoverResolver.bannerForWorkoutHub(femaleSex) in maleOnlyDrawables)
        assertFalse(com.example.ui.components.WorkoutCoverResolver.bannerForProgress(femaleSex) in maleOnlyDrawables)
        assertFalse(com.example.ui.components.WorkoutCoverResolver.coverForRestDay(femaleSex) in maleOnlyDrawables)
        (1..5).forEach { step ->
            assertFalse(
                "Female onboarding step $step leaked male photo",
                com.example.ui.components.WorkoutCoverResolver.bannerForOnboardingStep(step, femaleSex) in maleOnlyDrawables
            )
        }
        val femaleSplit = CombatSplitCatalog.getSplitForProfile(
            sex = femaleSex,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FIVE_DAYS
        )
        femaleSplit.forEach { day ->
            for (env in com.example.data.local.TrainingEnvironment.entries) {
                val res = com.example.ui.components.WorkoutCoverResolver.coverForScheduledDay(day, env, femaleSex)
                assertFalse("Female scheduled day '${day.title}' ($env) leaked male photo!", res in maleOnlyDrawables)
            }
        }
        HomeWorkoutCatalog.workoutsForSex(femaleSex).forEach { pack ->
            val res = com.example.ui.components.WorkoutCoverResolver.coverForQuickWorkout(pack, femaleSex)
            assertFalse("Female pack '${pack.id}' leaked male photo!", res in maleOnlyDrawables)
        }
    }

    @Test
    fun customCalendarStartDateAndExactReminderTimes_scheduleCleanlyAcrossWeeks() {
        val wedToday = java.time.LocalDate.of(2026, 11, 18) // Wednesday
        val customSaturday = java.time.LocalDate.of(2026, 11, 21) // Saturday same week
        val customNextThursday = java.time.LocalDate.of(2026, 11, 26) // Next week Thursday

        assertEquals(null, com.example.domain.PlanStartOption.matchOptionOrNull(customSaturday.toString(), wedToday))
        assertEquals("Starts Sat, Nov 21", com.example.domain.PlanStartOption.formatPlanStartSummary(customSaturday.toString(), wedToday))
        assertEquals("Starts Today (Wed, Nov 18)", com.example.domain.PlanStartOption.formatPlanStartSummary(wedToday.toString(), wedToday))

        val split = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.FEMALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.NEW_BEGINNER,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS
        )
        val ensuredRest = WeeklySchedulePlanner.ensureDayIsTrainingDay(
            currentRestDays = setOf(3, 5, 6),
            dayIso = customSaturday.dayOfWeek.value,
            fallbackFrequency = com.example.domain.WeeklyFrequency.FOUR_DAYS
        )
        assertFalse("Picked Saturday start date must be an active training day", 6 in ensuredRest)

        val sameWeekSlots = WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = split,
            restDaysIso = ensuredRest,
            referenceDate = wedToday,
            planStartDateIso = customSaturday.toString(),
            activeSplitIndex = 0
        )
        assertTrue(sameWeekSlots.subList(0, 5).all { it.isBeforePlanStart })
        assertFalse(sameWeekSlots[5].isBeforePlanStart)
        assertEquals(0, sameWeekSlots[5].assignedSplitIndex)

        val futureWeekSlots = WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = split,
            restDaysIso = ensuredRest,
            referenceDate = wedToday,
            planStartDateIso = customNextThursday.toString(),
            activeSplitIndex = 0
        )
        assertTrue(futureWeekSlots.all { it.isBeforePlanStart })
        assertEquals("Starts Thu, Nov 26", futureWeekSlots[0].outcomeTitle)

        // Exact user clock reminder formatting (08:00 AM, 09:00 PM, 06:45 AM)
        assertEquals("08:00 AM", com.example.system.ApexNotificationScheduler.formatTime12h(8, 0))
        assertEquals("09:00 PM", com.example.system.ApexNotificationScheduler.formatTime12h(21, 0))
        assertEquals("06:45 AM", com.example.system.ApexNotificationScheduler.formatTime12h(6, 45))
    }

    @Test
    fun allMaleAndFemaleSplitsAndPacks_haveAtLeastThreeWorkingSetsDistinctWarmupsAndZeroClonedDays() {
        // 1. Every scheduled main exercise across Male & Female, all levels, and all intensity modes prescribes >= 3 sets
        for (sex in com.example.domain.BiologicalSex.entries) {
            for (freq in com.example.domain.WeeklyFrequency.entries) {
                for (rot in listOf(0, 1)) {
                    for (goal in listOf("goal_1_fat_loss", "goal_2_vtaper", "goal_3_athletic", "goal_4_power_mass")) {
                        val split = CombatSplitCatalog.getSplitForProfile(
                            sex = sex,
                            ageTier = com.example.domain.AgeTier.UNDER_30,
                            experience = ExperienceLevel.NEW_BEGINNER,
                            frequency = freq,
                            rotationWeek = rot,
                            startingShapeId = "shape_4_average_untrained",
                            goalCardId = goal
                        )
                        // Verify ZERO cloned days within the same week (even in 5-day and 6-day Week B!)
                        val signatures = split.map { day -> day.exercises.map { it.name } }
                        assertEquals(
                            "Duplicate workout day found in $sex $freq rot=$rot goal=$goal: $signatures",
                            signatures.size,
                            signatures.toSet().size
                        )

                        split.forEach { day ->
                            day.exercises.forEach { ex ->
                                assertTrue("Main spec '${ex.name}' had <3 sets", ex.totalSets >= 3)
                                for (lvl in ExperienceLevel.entries) {
                                    for (mode in com.example.domain.WorkoutIntensityMode.entries) {
                                        val target = ProgressiveLoadEngine.computeTarget(
                                            defaultLoadKg = ex.defaultLoadKg,
                                            specTotalSets = ex.totalSets,
                                            baseRepsOrSeconds = ex.targetRepsCount,
                                            isTimedSeconds = ex.repPrescription.contains(":"),
                                            isBodyweight = ex.defaultLoadKg <= 0f,
                                            bodyweightKg = if (sex == com.example.domain.BiologicalSex.FEMALE) 60f else 75f,
                                            sex = sex,
                                            experience = lvl,
                                            completedWorkoutsCount = 0,
                                            daysPerWeek = freq.daysCount,
                                            trackWeekOverride = 1,
                                            intensityMode = mode
                                        )
                                        assertTrue(
                                            "Expected >= 3 working sets for ${ex.name} ($sex, $lvl, $mode), got ${target.sets}",
                                            target.sets >= 3
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Verify Gym Warm-Ups are genuinely tailored & distinct across Push, Pull, Legs, and Shoulders
        val maleFourDay = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS
        )
        val warmupPairs = maleFourDay.map { day ->
            com.example.domain.CoachTruthAndSplitAdvisor.getPreWorkoutWarmupSpecs(
                day = day,
                experience = ExperienceLevel.INTERMEDIATE,
                environment = com.example.data.local.TrainingEnvironment.GYM
            ).map { it.name }
        }
        assertEquals(
            "Expected 4 distinct warm-up pairings across 4-day split, got $warmupPairs",
            4,
            warmupPairs.toSet().size
        )

        // 3. Verify all Male & Female packs have >= 3 sets on working exercises (excluding pure flexibility pack)
        //    and 100% distinct GIFs inside every pack!
        val allPacks = (HomeWorkoutCatalog.workoutsForSex(com.example.domain.BiologicalSex.MALE) +
            HomeWorkoutCatalog.workoutsForSex(com.example.domain.BiologicalSex.FEMALE))
            .distinctBy { it.id }

        allPacks.forEach { pack ->
            val packGifs = pack.exercises.map { move ->
                com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(move.name, move.animationType)
            }
            assertEquals(
                "Duplicate GIF inside pack '${pack.id}' (${pack.title}): ${pack.exercises.map { it.name }}",
                packGifs.size,
                packGifs.toSet().size
            )
            if (pack.id != "track_full_body_evening_stretch") {
                pack.exercises.filter { it.totalSets > 1 }.forEach { move ->
                    assertTrue(
                        "Pack '${pack.id}' move '${move.name}' had only ${move.totalSets} sets",
                        move.totalSets >= 3
                    )
                }
            }
        }
    }

    @Test
    fun `verify all daily-life performance and sex-specific goal challenges and universal zero-to-hero ladders`() {
        val maleChallengeIds = HomeWorkoutCatalog.workoutsForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            goalCardId = "goal_3_athletic",
            startingShapeId = "shape_3_skinny_fat",
            category = com.example.domain.SpecialtyTrackCategory.CHALLENGES,
            equipmentFilter = com.example.domain.PackEquipmentFilter.ALL_EQUIPMENT,
            activeEnvironment = com.example.data.local.TrainingEnvironment.HOME
        ).map { it.id }.toSet()

        val femaleChallengeIds = HomeWorkoutCatalog.workoutsForProfile(
            sex = com.example.domain.BiologicalSex.FEMALE,
            goalCardId = "goal_3_athletic",
            startingShapeId = "shape_3_skinny_fat",
            category = com.example.domain.SpecialtyTrackCategory.CHALLENGES,
            equipmentFilter = com.example.domain.PackEquipmentFilter.ALL_EQUIPMENT,
            activeEnvironment = com.example.data.local.TrainingEnvironment.HOME
        ).map { it.id }.toSet()

        val sharedDailyGoalChallenges = listOf(
            "challenge_14d_flexibility_mobility",
            "challenge_14d_posture_height",
            "challenge_14d_kegel_pelvic",
            "challenge_14d_strength_power",
            "challenge_14d_pullup_vtaper_mastery",
            "challenge_14d_stamina_endurance",
            "challenge_7d_joint_balance_knees"
        )
        sharedDailyGoalChallenges.forEach { challengeId ->
            assertTrue("Expected Male CHALLENGES to include $challengeId", challengeId in maleChallengeIds)
            assertTrue("Expected Female CHALLENGES to include $challengeId", challengeId in femaleChallengeIds)
        }

        val femaleBodyContourChallenges = listOf(
            "challenge_14d_hips_wider_curves",
            "challenge_14d_flat_tummy_corset",
            "challenge_7d_toned_arms_collarbone",
            "challenge_7d_booty_lift",
            "challenge_28d_hourglass_curves"
        )
        femaleBodyContourChallenges.forEach { fId ->
            assertTrue("Expected Female CHALLENGES to include $fId", fId in femaleChallengeIds)
            assertFalse("Female contour challenge $fId must not leak into Male pool", fId in maleChallengeIds)
        }

        // Verify dedicated Pull-Up 0->Hero and sex-aware Kegel 0->Hero guides
        val pullUpGuide = com.example.domain.ExerciseZeroToHeroGuide.resolveGuide(
            exerciseName = "Pull-Up / Dead Hang",
            primaryMuscle = "Lats & Grip",
            sex = com.example.domain.BiologicalSex.MALE
        )
        assertEquals(4, pullUpGuide.zeroToHeroLadder.size)
        assertTrue(pullUpGuide.zeroToHeroLadder.first().title.contains("Hang", ignoreCase = true) ||
            pullUpGuide.zeroToHeroLadder.first().title.contains("Row", ignoreCase = true))
        assertEquals(3, pullUpGuide.failedSetRescueTips.size)

        val maleKegelGuide = com.example.domain.ExerciseZeroToHeroGuide.resolveGuide(
            exerciseName = "Kegel Squeeze & Hold",
            primaryMuscle = "Pelvic Floor",
            sex = com.example.domain.BiologicalSex.MALE
        )
        val femaleKegelGuide = com.example.domain.ExerciseZeroToHeroGuide.resolveGuide(
            exerciseName = "Kegel Squeeze & Hold",
            primaryMuscle = "Pelvic Floor",
            sex = com.example.domain.BiologicalSex.FEMALE
        )
        assertEquals(4, maleKegelGuide.zeroToHeroLadder.size)
        assertEquals(4, femaleKegelGuide.zeroToHeroLadder.size)
        assertTrue(
            "Expected sex-specific Kegel isolation cues for Male vs Female",
            maleKegelGuide.setupSteps != femaleKegelGuide.setupSteps
        )

        // Verify EVERY exercise in ALL splits and ALL packs resolves a complete 4-step 0->Hero ladder & 3 rescue tips
        for (sex in com.example.domain.BiologicalSex.entries) {
            val split = CombatSplitCatalog.getSplitForProfile(
                sex = sex,
                ageTier = com.example.domain.AgeTier.UNDER_30,
                experience = ExperienceLevel.BEGINNER_JOINT_SAFE,
                frequency = com.example.domain.WeeklyFrequency.FIVE_DAYS
            )
            split.flatMap { it.exercises }.forEach { ex ->
                val guide = com.example.domain.ExerciseZeroToHeroGuide.resolveGuide(
                    exerciseName = ex.name,
                    primaryMuscle = ex.primaryMuscle,
                    sex = sex
                )
                assertEquals("Expected 4 ladder steps for ${ex.name}", 4, guide.zeroToHeroLadder.size)
                assertTrue("Blank whyPeopleStruggle for ${ex.name}", guide.whyPeopleStruggle.isNotBlank())
                assertTrue("Expected >=3 rescue tips for ${ex.name}", guide.failedSetRescueTips.size >= 3)
            }

            HomeWorkoutCatalog.workoutsForSex(sex).flatMap { it.exercises }.forEach { move ->
                val guide = com.example.domain.ExerciseZeroToHeroGuide.resolveGuide(
                    exerciseName = move.name,
                    primaryMuscle = move.targetMusclePill,
                    sex = sex
                )
                assertEquals("Expected 4 ladder steps for ${move.name}", 4, guide.zeroToHeroLadder.size)
                assertEquals(
                    "Expected 4 distinct ladder titles for ${move.name}",
                    4,
                    guide.zeroToHeroLadder.map { it.title }.toSet().size
                )
                assertTrue("Expected >=3 rescue tips for ${move.name}", guide.failedSetRescueTips.size >= 3)
                assertTrue("Expected non-blank plainPurpose for ${move.name}", guide.plainPurpose.isNotBlank())
            }
        }
    }

    @Test
    fun `verify calisthenics across both genders and goals, deduplicated stretching, and plain-English exercise purposes`() {
        val maleCalisthenicsList = HomeWorkoutCatalog.workoutsForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            category = com.example.domain.SpecialtyTrackCategory.CALISTHENICS,
            equipmentFilter = com.example.domain.PackEquipmentFilter.ALL_EQUIPMENT,
            activeEnvironment = com.example.data.local.TrainingEnvironment.HOME
        )
        val maleCalisthenicsIds = maleCalisthenicsList.map { it.id }.toSet()

        val femaleCalisthenicsList = HomeWorkoutCatalog.workoutsForProfile(
            sex = com.example.domain.BiologicalSex.FEMALE,
            category = com.example.domain.SpecialtyTrackCategory.CALISTHENICS,
            equipmentFilter = com.example.domain.PackEquipmentFilter.ALL_EQUIPMENT,
            activeEnvironment = com.example.data.local.TrainingEnvironment.HOME
        )
        val femaleCalisthenicsIds = femaleCalisthenicsList.map { it.id }.toSet()

        // Both Male & Female receive all 4 progressive Calisthenics stages + 3 deep Calisthenics skill challenges!
        val sharedFourStageAndChallengeIds = listOf(
            "track_calisthenics_stage1_foundation",
            "track_gym_calisthenics_hybrid",
            "track_home_calisthenics_strength",
            "track_calisthenics_stage4_elite",
            "challenge_14d_calisthenics_mastery",
            "challenge_14d_handstand_lsit_skill",
            "challenge_28d_calisthenics_elite_skills",
            "track_calisthenics_fat_burn_flow"
        )
        sharedFourStageAndChallengeIds.forEach { calId ->
            assertTrue("Male Calisthenics must include $calId", calId in maleCalisthenicsIds)
            assertTrue("Female Calisthenics must include $calId", calId in femaleCalisthenicsIds)
        }
        assertEquals("Stage 1 must appear first in Calisthenics category", "track_calisthenics_stage1_foundation", maleCalisthenicsList[0].id)
        assertEquals("Stage 2 must appear second in Calisthenics category", "track_gym_calisthenics_hybrid", maleCalisthenicsList[1].id)
        assertEquals("Stage 3 must appear third in Calisthenics category", "track_home_calisthenics_strength", maleCalisthenicsList[2].id)
        assertEquals("Stage 4 must appear fourth in Calisthenics category", "track_calisthenics_stage4_elite", maleCalisthenicsList[3].id)

        assertTrue("Female Calisthenics must include Women's Calisthenics Flow", "track_female_calisthenics_sculpt" in femaleCalisthenicsIds)
        assertFalse("Male Calisthenics must not include Women's Calisthenics Flow", "track_female_calisthenics_sculpt" in maleCalisthenicsIds)

        // Verify Calisthenics skills open dedicated 0->Hero skill ladders (never misrouted to generic Pull-Up guidance!)
        val skillChecks = listOf(
            "Parallettes Planche Hold & Lean" to "Planche",
            "Wall Handstand Practice Press" to "Handstand",
            "Explosive Muscle-Up Bar Pull" to "Muscle-Up",
            "Tuck Front Lever Hold & Row" to "Front Lever",
            "Human-Flag Side Lever Hold" to "Human Flag",
            "Parallettes Straight-Leg L-Sit" to "L-Sit",
            "Single-Leg Pistol Squat" to "Pistol"
        )
        skillChecks.forEach { (moveName, expectedSkillKeyword) ->
            val guide = com.example.domain.ExerciseZeroToHeroGuide.resolveGuide(moveName, "Calisthenics")
            assertTrue(
                "Expected '$moveName' 0->Hero title '${guide.movementFamilyTitle}' to mention '$expectedSkillKeyword'",
                guide.movementFamilyTitle.contains(expectedSkillKeyword, ignoreCase = true)
            )
            assertFalse(
                "'$moveName' must NOT misroute to generic Pull-Up guidance!",
                guide.movementFamilyTitle.contains("First Pull-Up", ignoreCase = true)
            )
        }

        // Verify duplicate posture/stretching quick pack was consolidated cleanly
        val allIds = HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.map { it.id }.toSet()
        assertFalse("Duplicate quick_posture_reset should be consolidated", "quick_posture_reset" in allIds)
        val stretchFlow = HomeWorkoutCatalog.SPECIALTY_GOAL_WORKOUTS.first { it.id == "track_full_body_evening_stretch" }
        assertEquals("Full-Body Stretching & Flexibility Flow", stretchFlow.title)
        assertEquals("STRETCHING & FLEXIBILITY", stretchFlow.goalFocus.badge)

        // Verify Belly-Fat Shred Circuit combines high-calorie leg/back burners WITH direct lower-ab & waist moves
        val bellyShred = HomeWorkoutCatalog.SPECIALTY_GOAL_WORKOUTS.first { it.id == "track_male_gym_fat_furnace" }
        val bellyMoveNames = bellyShred.exercises.map { it.name }
        assertTrue(bellyMoveNames.any { it.contains("Goblet Squat", ignoreCase = true) })
        assertTrue(bellyMoveNames.any { it.contains("Knee Raise", ignoreCase = true) })
        assertTrue(bellyMoveNames.any { it.contains("Plank", ignoreCase = true) })

        val gobletInBellyPurpose = WeeklySchedulePlanner.plainPurposeForExercise(
            exerciseName = "Dumbbell Goblet Squat",
            primaryMuscle = "Legs",
            workoutContextTitle = bellyShred.title
        )
        assertTrue(
            "Goblet Squat inside Belly-Fat Shred must give honest high-energy fat-loss explanation without exaggerated 3x claims: $gobletInBellyPurpose",
            gobletInBellyPurpose.contains("energy output", ignoreCase = true) &&
                gobletInBellyPurpose.contains("fat loss", ignoreCase = true) &&
                !gobletInBellyPurpose.contains("3×", ignoreCase = true)
        )
        val whyBellyWorks = WeeklySchedulePlanner.plainWhyWorkoutWorks(bellyShred.title)
        org.junit.Assert.assertNotNull(whyBellyWorks)
        assertTrue(whyBellyWorks!!.contains("compound", ignoreCase = true) || whyBellyWorks.contains("calories", ignoreCase = true))
    }

    @Test
    fun `verify live silhouette math, honest 8-11 month obese timelines, 4 distinct calisthenics stage covers, and all 18 target exercise zones`() {
        // 1. Live Biometric Silhouette Math & SmartBodyMatcher accuracy:
        //    - 200 cm / 59 kg -> BMI 14.8 -> shape_5_underweight (Very Thin)
        //    - 165 cm / 67 kg -> BMI 24.6 -> shape_4_average_untrained (Normal / Everyday Build — NOT Overweight!)
        val ultraTallSlim = com.example.ui.components.BiometricSilhouetteMath.analyze(
            heightCm = 200f,
            weightKg = 59f,
            sex = com.example.domain.BiologicalSex.MALE
        )
        val everydayNormal = com.example.ui.components.BiometricSilhouetteMath.analyze(
            heightCm = 165f,
            weightKg = 67f,
            sex = com.example.domain.BiologicalSex.MALE
        )
        val heavyObese = com.example.ui.components.BiometricSilhouetteMath.analyze(
            heightCm = 165f,
            weightKg = 108f,
            sex = com.example.domain.BiologicalSex.MALE
        )
        assertEquals("shape_5_underweight", ultraTallSlim.matchedStartingShapeId)
        assertEquals("shape_4_average_untrained", everydayNormal.matchedStartingShapeId)
        assertEquals("shape_4_average_untrained", SmartBodyMatcher.recommendStartingShapeId(weightKg = 67f, heightCm = 165f))
        assertEquals("shape_1_high_bf", heavyObese.matchedStartingShapeId)
        assertTrue("200 cm silhouette must stand taller than 165 cm silhouette", ultraTallSlim.figureHeightRatio > everydayNormal.figureHeightRatio)
        assertTrue("108 kg waist width must be wider than 67 kg normal waist", heavyObese.waistWidthFactor > everydayNormal.waistWidthFactor)
        assertTrue("67 kg waist width must be wider than 59 kg/200 cm ultra-thin waist", everydayNormal.waistWidthFactor > ultraTallSlim.waistWidthFactor)

        // 2. Honest Un-Sugarcoated Transformation Timeline:
        //    Very Obese -> Slim Down / Fat Loss MUST be >= 34 weeks (8–11+ Months), NEVER 3–4 months!
        val veryObeseToSlim = CalibrationCalculator.computeHonestTimeline(
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_1_fat_loss",
            daysPerWeek = 4,
            weightKg = 112f,
            heightCm = 175f,
            measurementsKnown = true
        )
        assertTrue("Very Obese -> Slim must take >= 34 weeks, got ${veryObeseToSlim.minWeeks}", veryObeseToSlim.minWeeks >= 34)
        assertFalse("Very Obese -> Slim must NEVER claim 3–4 Months: ${veryObeseToSlim.monthsRangeLabel}", veryObeseToSlim.monthsRangeLabel.startsWith("3–4"))
        assertTrue(
            "Expected dynamic Midpoint milestone copy, got: ${veryObeseToSlim.monthThreeFourCheckpoint}",
            veryObeseToSlim.monthThreeFourCheckpoint.contains("Midpoint", ignoreCase = true) &&
                veryObeseToSlim.midpointRangeLabel.startsWith("Months")
        )

        // 3. All 4 Calisthenics Stages are Multi-Day Challenges (14, 14, 21, 28 days) with 4 completely distinct Male covers & 4 distinct Female covers!
        val stageIds = listOf(
            "track_calisthenics_stage1_foundation",
            "track_gym_calisthenics_hybrid",
            "track_home_calisthenics_strength",
            "track_calisthenics_stage4_elite"
        )
        val stageWorkouts = stageIds.map { sId ->
            HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.first { it.id == sId }
        }
        assertEquals(listOf(14, 14, 21, 28), stageWorkouts.map { it.resolvedChallengeDays })
        assertTrue(stageWorkouts.all { it.isMultiDayChallenge })

        val maleStageCovers = stageWorkouts.map {
            com.example.ui.components.WorkoutCoverResolver.coverForQuickWorkout(it, com.example.domain.BiologicalSex.MALE)
        }
        val femaleStageCovers = stageWorkouts.map {
            com.example.ui.components.WorkoutCoverResolver.coverForQuickWorkout(it, com.example.domain.BiologicalSex.FEMALE)
        }
        assertEquals("All 4 Male Calisthenics Stages must have 4 distinct covers!", 4, maleStageCovers.toSet().size)
        assertEquals("All 4 Female Calisthenics Stages must have 4 distinct covers!", 4, femaleStageCovers.toSet().size)

        // 4. Day-Scaled Fat Loss Challenges (7d vs 14d vs 21d vs 28d) + Deduplicated Kegel in Hub feed
        val challengeTitlesById = HomeWorkoutCatalog.CHALLENGE_WORKOUTS.associate { it.id to it.title }
        assertTrue(challengeTitlesById.containsKey("challenge_7d_fat_ignition"))
        assertTrue(challengeTitlesById.containsKey("challenge_14d_fat_burnout"))
        assertTrue(challengeTitlesById.containsKey("challenge_21d_waist_shred"))
        assertTrue(challengeTitlesById.containsKey("challenge_28d_home_lean"))
        assertEquals(
            4,
            listOf(
                challengeTitlesById["challenge_7d_fat_ignition"],
                challengeTitlesById["challenge_14d_fat_burnout"],
                challengeTitlesById["challenge_21d_waist_shred"],
                challengeTitlesById["challenge_28d_home_lean"]
            ).toSet().size
        )
        for (sex in com.example.domain.BiologicalSex.entries) {
            val sexFeedIds = HomeWorkoutCatalog.workoutsForSex(sex).map { it.id }.toSet()
            assertTrue("14-Day Kegel Challenge must remain in Hub feed", "challenge_14d_kegel_pelvic" in sexFeedIds)
            assertFalse("Duplicate standalone track_pelvic_kegel must not clutter Hub feed alongside 14d Kegel", "track_pelvic_kegel" in sexFeedIds)
        }

        // 5. All 18 Head-to-Toe TargetExerciseDirectory Categories (incl. Jawline/Neck/Tongue & Diaphragm/Voice Power)
        val allTargetGroups = com.example.domain.TargetExerciseDirectory.ALL_GROUPS
        assertEquals(18, allTargetGroups.size)
        val targetGroupIds = allTargetGroups.map { it.id }.toSet()
        assertTrue("Must include Jawline, Neck & Tongue Posture (Mewing)", "target_ex_jaw_neck_tongue" in targetGroupIds)
        assertTrue("Must include Diaphragm, Breath & Voice Power", "target_ex_voice_breath" in targetGroupIds)
        assertTrue("Must include Pelvic Floor & Kegel", "target_ex_kegel" in targetGroupIds)
        assertTrue("Must include Calisthenics Skill Lab", "target_ex_calisthenics" in targetGroupIds)

        val femaleOnlyDrawables = setOf(
            R.drawable.img_female_home_1795026870729,
            R.drawable.img_female_stretch_1795026870917,
            R.drawable.img_cover_back_shoulders_1794761630996,
            R.drawable.img_cover_leg_day_power_1794761630544,
            R.drawable.img_cover_abs_core_1794570081800,
            R.drawable.img_calisthenics_female_handstand_1795114083854,
            R.drawable.img_calisthenics_female_bars_1795114084511,
            R.drawable.img_focus_female_abs_waist_1795253810812
        )
        val maleOnlyDrawables = setOf(
            R.drawable.img_hero_idol_splash_1794508264671,
            R.drawable.img_workout_hub_banner_1794761668870,
            R.drawable.img_male_back_1795026866340,
            R.drawable.img_male_legs_1795026867840,
            R.drawable.img_male_abs_1795026870074,
            R.drawable.img_cover_chest_arms_1794570080759,
            R.drawable.img_cover_raw_strength_1794572460981,
            R.drawable.img_cover_gym_program_1794570078368,
            R.drawable.img_cover_home_wakeup_1794570079145,
            R.drawable.img_cover_grip_power_1794572439024,
            R.drawable.img_cover_core_vitality_1794572439738,
            R.drawable.img_cover_posture_stretch_1794570082806,
            R.drawable.img_calisthenics_male_bars_1795114084816,
            R.drawable.img_calisthenics_male_planche_1795114083910,
            R.drawable.img_focus_chest_pecs_1795253811417,
            R.drawable.img_focus_shoulders_delts_1795253811169,
            R.drawable.img_focus_arms_biceps_1795253811844,
            R.drawable.img_focus_sixpack_abs_1795253810817
        )

        assertEquals("All", com.example.domain.TargetBodyZone.ALL.shortLabel)
        val fiveKeyMuscleCovers = listOf(
            "target_ex_chest",
            "target_ex_shoulders",
            "target_ex_back",
            "target_ex_arms",
            "target_ex_abs"
        ).map { id ->
            val grp = allTargetGroups.first { it.id == id }
            com.example.ui.components.WorkoutCoverResolver.coverForQuickWorkout(
                grp.toQuickStrikeWorkout(),
                com.example.domain.BiologicalSex.MALE
            )
        }
        assertEquals("Chest, Shoulders, Back, Arms, and Abs must each have their own distinct cover image!", 5, fiveKeyMuscleCovers.toSet().size)

        allTargetGroups.forEach { group ->
            assertTrue("Blank expectedResultsTimeline on ${group.id}", group.expectedResultsTimeline.isNotBlank())
            val qs = group.toQuickStrikeWorkout()
            assertEquals("Target exercise group must not be marked as multi-day challenge", 0, qs.resolvedChallengeDays)
            assertFalse(qs.isMultiDayChallenge)

            val maleRes = com.example.ui.components.WorkoutCoverResolver.coverForQuickWorkout(qs, com.example.domain.BiologicalSex.MALE)
            val femaleRes = com.example.ui.components.WorkoutCoverResolver.coverForQuickWorkout(qs, com.example.domain.BiologicalSex.FEMALE)
            assertFalse("Male cover for ${group.id} leaked female drawable", maleRes in femaleOnlyDrawables)
            assertFalse("Female cover for ${group.id} leaked male drawable", femaleRes in maleOnlyDrawables)

            val gifs = group.exercises.map { m ->
                assertFalse("No dash range allowed in ${m.setsAndRepsLabel}", m.setsAndRepsLabel.contains("-") || m.setsAndRepsLabel.contains("–"))
                com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(m.name, m.animationType)
            }
            val nonBlankGifs = gifs.filter { it.isNotBlank() }
            assertEquals(
                "Duplicate GIF inside TargetExerciseGroup '${group.id}': ${group.exercises.map { it.name }} -> $gifs",
                nonBlankGifs.size,
                nonBlankGifs.toSet().size
            )

            group.exercises.forEach { m ->
                val lowerBadge = m.stationBadge.lowercase()
                if (!("warm" in lowerBadge || "stretch" in lowerBadge || "cool" in lowerBadge)) {
                    assertTrue("Working move '${m.name}' in ${group.id} must have >=3 sets", m.totalSets >= 3)
                    val swaps = com.example.ui.screens.buildQuickStrikeVariantsList(m)
                    assertEquals("Expected 3 distinct swap options for '${m.name}' in ${group.id}", 3, swaps.size)
                }
                val guide = com.example.domain.ExerciseZeroToHeroGuide.resolveGuide(m.name, m.targetMusclePill)
                assertEquals(4, guide.zeroToHeroLadder.size)
                assertTrue(guide.plainPurpose.isNotBlank())
            }
        }
    }

    @Test
    fun `verify unified photorealistic studio bodies, obese phase-1 fat-loss auto-selection, and distinct goal-tuned workouts`() {
        // 1. Anthropometrically realistic studio body selection (BMI + Ponderal Index + Sex-aware sprite sheets)
        val (slimPreset, slimScale) = com.example.ui.components.BiometricSilhouetteMath.resolvePhotorealisticStudioVisual(
            bmi = 14.8f, heightCm = 200f, weightKg = 59f, sex = com.example.domain.BiologicalSex.MALE
        )
        val (narrowMalePreset, _) = com.example.ui.components.BiometricSilhouetteMath.resolvePhotorealisticStudioVisual(
            bmi = 20.1f, heightCm = 180f, weightKg = 65f, sex = com.example.domain.BiologicalSex.MALE
        )
        val (solidCompactMalePreset, solidCompactScale) = com.example.ui.components.BiometricSilhouetteMath.resolvePhotorealisticStudioVisual(
            bmi = 24.9f, heightCm = 164f, weightKg = 67f, sex = com.example.domain.BiologicalSex.MALE
        )
        val (leanFemalePreset, _) = com.example.ui.components.BiometricSilhouetteMath.resolvePhotorealisticStudioVisual(
            bmi = 20.1f, heightCm = 180f, weightKg = 65f, sex = com.example.domain.BiologicalSex.FEMALE
        )
        val (overweightPreset, _) = com.example.ui.components.BiometricSilhouetteMath.resolvePhotorealisticStudioVisual(
            bmi = 26.8f, heightCm = 178f, weightKg = 85f, sex = com.example.domain.BiologicalSex.MALE
        )
        val (obesePreset, obeseScale) = com.example.ui.components.BiometricSilhouetteMath.resolvePhotorealisticStudioVisual(
            bmi = 35.3f, heightCm = 175f, weightKg = 108f, sex = com.example.domain.BiologicalSex.MALE
        )

        assertEquals(com.example.ui.components.PhysiqueSilhouettePreset.START_UNDERWEIGHT, slimPreset)
        assertEquals(com.example.ui.components.PhysiqueSilhouettePreset.START_SKINNY_FAT, narrowMalePreset)
        assertEquals(
            "164 cm / 67 kg Male (BMI 24.9, PI 15.2) must select solid everyday build (START_AVERAGE, idx 3), NOT thin START_SKINNY_FAT",
            com.example.ui.components.PhysiqueSilhouettePreset.START_AVERAGE,
            solidCompactMalePreset
        )
        assertTrue(
            "164 cm / 67 kg horizontal scale must stay natural and undistorted (<= 1.10f), was $solidCompactScale",
            solidCompactScale in 0.92f..1.10f
        )
        assertEquals(com.example.ui.components.PhysiqueSilhouettePreset.START_AVERAGE, leanFemalePreset)
        assertEquals(com.example.ui.components.PhysiqueSilhouettePreset.START_SOFT_MIDSECTION, overweightPreset)
        assertEquals(com.example.ui.components.PhysiqueSilhouettePreset.START_HIGH_BF, obesePreset)
        assertTrue(obeseScale > slimScale)

        val compactAnalysis = com.example.ui.components.BiometricSilhouetteMath.analyze(
            weightKg = 67f,
            heightCm = 164f,
            sex = com.example.domain.BiologicalSex.MALE
        )
        assertTrue(
            "Expected Solid Everyday Build label for 164cm/67kg, got '${compactAnalysis.frameBadge}'",
            compactAnalysis.frameBadge.contains("Solid Everyday Build", ignoreCase = true)
        )
        assertEquals(
            "Short/Stocky Belly must render the Overweight Belly figure (index 1), never a flat normal belly",
            1,
            com.example.ui.components.PhysiqueSilhouettePreset.START_SHORT_STOCKY.figureIndex
        )

        // 2. Step-3 Goal Auto-Tuning: Obese & Overweight profiles automatically default to Slim Down & Flat Stomach!
        assertEquals("goal_1_fat_loss", SmartBodyMatcher.recommendDefaultGoalIdForShape("shape_1_high_bf"))
        assertEquals("goal_1_fat_loss", SmartBodyMatcher.recommendDefaultGoalIdForShape("shape_2_soft_midsection"))
        assertEquals("goal_1_fat_loss", SmartBodyMatcher.recommendDefaultGoalIdForShape("shape_7_short_stocky"))
        assertEquals("goal_4_power_mass", SmartBodyMatcher.recommendDefaultGoalIdForShape("shape_5_underweight"))
        assertEquals("goal_3_athletic", SmartBodyMatcher.recommendDefaultGoalIdForShape("shape_3_skinny_fat"))
        assertEquals("goal_2_vtaper", SmartBodyMatcher.recommendDefaultGoalIdForShape("shape_4_average_untrained"))

        // 3. Genuinely Distinct Workouts by Goal & Starting Body (Obese Fat Loss vs Slim Mass vs Obese Phase-1 Override)
        val obeseFatLossSplit = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.NEW_BEGINNER,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_1_fat_loss"
        )
        val slimMassSplit = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            startingShapeId = "shape_5_underweight",
            goalCardId = "goal_4_power_mass"
        )
        val obesePowerMassPhase1Split = CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = ExperienceLevel.NEW_BEGINNER,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_4_power_mass"
        )

        val obeseFatLossMoves = obeseFatLossSplit.flatMap { it.exercises.map { ex -> ex.name } }
        val slimMassMoves = slimMassSplit.flatMap { it.exercises.map { ex -> ex.name } }

        // Obese Fat Loss uses high-calorie multi-joint compounds + waist core work — zero bro-split fluff!
        assertFalse("Fat-Loss split must not prescribe Pec Deck Fly", obeseFatLossMoves.any { it.contains("Pec Deck", ignoreCase = true) })
        assertFalse("Fat-Loss split must not waste Back day on Standing Hammer Curls", obeseFatLossMoves.any { it.contains("Standing Hammer Curl", ignoreCase = true) })
        assertTrue("Fat-Loss split must include Knee Raise core tightening on Day 1", obeseFatLossSplit[0].exercises.any { it.name.contains("Knee Raise", ignoreCase = true) })
        assertTrue("Fat-Loss split must prescribe 15-rep metabolic sets", obeseFatLossSplit[0].exercises.first().repPrescription.contains("15"))

        // Slim Power Mass uses 4x8 heavy hypertrophy
        assertTrue("Slim Power Mass split must prescribe 8-rep strength/mass sets", slimMassSplit[0].exercises.first().repPrescription.contains("8"))
        assertTrue(obeseFatLossMoves != slimMassMoves)

        // Even if an Obese user picks Power Mass as their ultimate goal, Phase 1 overrides premature 4x8 bulking with 3x12 joint-safe fat burn!
        assertTrue(
            "Obese Phase-1 Override must avoid 8-rep heavy bulk sets and use 12-rep fat-burn + muscle retention",
            obesePowerMassPhase1Split[0].exercises.first().repPrescription.contains("12")
        )
        assertTrue(
            "Obese Phase-1 Override must differ from Slim Power Mass split",
            obesePowerMassPhase1Split.flatMap { it.exercises.map { ex -> ex.name } } != slimMassMoves
        )

        val obeseBlueprint = CombatSplitCatalog.describeActiveBlueprint(
            sex = com.example.domain.BiologicalSex.MALE,
            startingShapeId = "shape_1_high_bf",
            goalCardId = "goal_1_fat_loss"
        )
        assertTrue(obeseBlueprint.headlineBadge.contains("Phase 1 Fat-Loss", ignoreCase = true))
        assertTrue(obeseBlueprint.repSchemeBadge.contains("3 Sets × 15 Reps"))
    }

    @Test
    fun `verify realistic 3-stage progression timeline across all current to target body pairs`() {
        val startShapes = listOf(
            "shape_6_very_obese",
            "shape_1_high_bf",
            "shape_2_soft_midsection",
            "shape_7_short_stocky",
            "shape_3_skinny_fat",
            "shape_4_average_untrained",
            "shape_5_underweight"
        )
        val goals = listOf(
            "goal_1_fat_loss",
            "goal_2_vtaper",
            "goal_3_athletic",
            "goal_4_power_mass",
            "goal_5_recomp"
        )

        startShapes.forEach { start ->
            goals.forEach { goal ->
                val est = CalibrationCalculator.computeHonestTimeline(
                    startingShapeId = start,
                    goalCardId = goal,
                    daysPerWeek = 4,
                    ageTier = com.example.domain.AgeTier.UNDER_30
                )
                assertTrue("Missing firstVisibleRangeLabel for $start -> $goal", est.firstVisibleRangeLabel.isNotBlank())
                assertTrue("Missing midpointRangeLabel for $start -> $goal", est.midpointRangeLabel.isNotBlank())
                assertTrue("Missing monthsRangeLabel for $start -> $goal", est.monthsRangeLabel.isNotBlank())
                assertTrue("minWeeks must be positive for $start -> $goal", est.minWeeks > 0)
                assertTrue("maxWeeks must exceed minWeeks for $start -> $goal", est.maxWeeks > est.minWeeks)
            }
        }

        val veryObeseToSlim = CalibrationCalculator.computeHonestTimeline(
            startingShapeId = "shape_6_very_obese",
            goalCardId = "goal_1_fat_loss",
            daysPerWeek = 4,
            ageTier = com.example.domain.AgeTier.UNDER_30
        )
        val normalToSlim = CalibrationCalculator.computeHonestTimeline(
            startingShapeId = "shape_4_average_untrained",
            goalCardId = "goal_1_fat_loss",
            daysPerWeek = 4,
            ageTier = com.example.domain.AgeTier.UNDER_30
        )

        assertTrue(
            "Very Obese -> Slim must take significantly longer than Normal -> Slim (${veryObeseToSlim.minWeeks} vs ${normalToSlim.minWeeks})",
            veryObeseToSlim.minWeeks >= 34 && veryObeseToSlim.minWeeks > normalToSlim.maxWeeks
        )
        assertTrue(
            "First visible change window must differentiate Very Obese from Normal start (${veryObeseToSlim.firstVisibleRangeLabel} vs ${normalToSlim.firstVisibleRangeLabel})",
            veryObeseToSlim.firstVisibleRangeLabel != normalToSlim.firstVisibleRangeLabel
        )
    }

    @Test
    fun `verify stage 2 calisthenics briefing and zero duplicate exercises, duplicate GIFs, or cloned packs across catalog`() {
        // 1. Stage 2 Calisthenics must NEVER trigger the pull-up tutorial banner!
        val stage2 = HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.first { it.id == "track_gym_calisthenics_hybrid" }
        assertTrue("Stage 2 title must clearly denote Stage 2 Calisthenics", stage2.title.contains("Stage 2", ignoreCase = true))
        val stage2Why = com.example.domain.WeeklySchedulePlanner.plainWhyWorkoutWorks(stage2.title).orEmpty()
        assertTrue(
            "Stage 2 explanation must describe Stage 2 Intermediate Calisthenics, got: $stage2Why",
            stage2Why.contains("Stage 2", ignoreCase = true)
        )
        assertFalse(
            "Stage 2 must NEVER show '0 to strict pull-ups' tutorial text, got: $stage2Why",
            stage2Why.contains("0 to strict pull-ups", ignoreCase = true)
        )
        assertTrue("Stage 2 must contain authentic intermediate moves (Dips, Archer Push-Ups, Wall Handstand)", stage2.exercises.any { it.name.contains("Dip", ignoreCase = true) })
        assertTrue("Stage 2 must contain Wall Handstand Hold & Press", stage2.exercises.any { it.name.contains("Handstand", ignoreCase = true) })

        // 2. Every single pack in HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS must have unique exercise names AND unique GIFs
        val gifIssues = mutableListOf<String>()
        val nameIssues = mutableListOf<String>()
        HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.forEach { pack ->
            val minExercises = if (pack.id == "rescue_5min_no_zero_day") 3 else 4
            assertTrue("Pack '${pack.id}' must have at least $minExercises exercises", pack.exercises.size >= minExercises)
            val normalizedNames = pack.exercises.map { it.name.trim().lowercase() }
            if (normalizedNames.size != normalizedNames.toSet().size) {
                nameIssues += "${pack.id}: ${pack.exercises.map { it.name }}"
            }
            val resolvedGifs = pack.exercises.map { ex ->
                com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(ex.name, ex.animationType)
            }
            if (resolvedGifs.size != resolvedGifs.toSet().size) {
                val dupPairs = pack.exercises.zip(resolvedGifs)
                    .groupBy { it.second }
                    .filter { it.value.size > 1 }
                    .entries.joinToString("; ") { (gif, items) -> "${items.map { it.first.name }} -> $gif" }
                gifIssues += "${pack.id}: $dupPairs"
            }
        }
        assertTrue("Duplicate exercise names inside packs:\n${nameIssues.joinToString("\n")}", nameIssues.isEmpty())
        assertTrue("Duplicate GIF animations inside packs:\n${gifIssues.joinToString("\n")}", gifIssues.isEmpty())

        // 3. Every category plan in HomeWorkoutCatalog.getPlanForCategory must have unique names and GIFs
        com.example.domain.BodyFocusCategory.entries.forEach { cat ->
            val plan = HomeWorkoutCatalog.getPlanForCategory(cat)
            val names = plan.exercises.map { it.name.trim().lowercase() }
            assertEquals("Duplicate exercise names in category $cat", names.size, names.toSet().size)
            val gifs = plan.exercises.map { ex ->
                com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(ex.name, ex.animationType)
            }
            assertEquals(
                "Duplicate GIFs in category $cat: ${plan.exercises.map { it.name }} -> $gifs",
                gifs.size,
                gifs.toSet().size
            )
        }

        // 4. Zero cloned packs across Male and Female catalogs (no two packs share the exact same exercise name set)
        listOf(com.example.domain.BiologicalSex.MALE, com.example.domain.BiologicalSex.FEMALE).forEach { sex ->
            val sexPacks = HomeWorkoutCatalog.workoutsForSex(sex)
            val signatureToIds = sexPacks.groupBy { pack ->
                pack.exercises.map { it.name.trim().lowercase() }.toSet()
            }.filter { it.value.size > 1 }
            assertTrue(
                "Found cloned packs with identical exercises for $sex: ${signatureToIds.values.map { list -> list.map { it.id } }}",
                signatureToIds.isEmpty()
            )
        }
    }

    @Test
    fun `exercise research matrix enforces strict Gym vs Home purity and distinct Beginner Intermediate Expert progressions`() {
        val forbiddenHomeGear = listOf("machine", "cable", "pulley", "barbell", "dumbbell", "pec deck", "hack squat", "leg press", "smith", "pulldown", "pull-up bar", "dip bar", "parallel bar")
        val forbiddenGymLivingRoom = listOf("wall push-up", "doorframe", "couch", "chair tricep", "floor push-up")

        for (group in com.example.domain.MuscleGroupKey.entries) {
            val gymBeg = com.example.domain.ExerciseResearchMatrix.getTieredMainMoves(group, com.example.data.local.TrainingEnvironment.GYM, ExperienceLevel.NEW_BEGINNER)
            val gymInt = com.example.domain.ExerciseResearchMatrix.getTieredMainMoves(group, com.example.data.local.TrainingEnvironment.GYM, ExperienceLevel.BEGINNER_JOINT_SAFE)
            val gymExp = com.example.domain.ExerciseResearchMatrix.getTieredMainMoves(group, com.example.data.local.TrainingEnvironment.GYM, ExperienceLevel.INTERMEDIATE)

            val homeBeg = com.example.domain.ExerciseResearchMatrix.getTieredMainMoves(group, com.example.data.local.TrainingEnvironment.HOME, ExperienceLevel.NEW_BEGINNER)
            val homeInt = com.example.domain.ExerciseResearchMatrix.getTieredMainMoves(group, com.example.data.local.TrainingEnvironment.HOME, ExperienceLevel.BEGINNER_JOINT_SAFE)
            val homeExp = com.example.domain.ExerciseResearchMatrix.getTieredMainMoves(group, com.example.data.local.TrainingEnvironment.HOME, ExperienceLevel.INTERMEDIATE)

            // Every tier must have >= 3 researched moves
            listOf(gymBeg, gymInt, gymExp, homeBeg, homeInt, homeExp).forEach { list ->
                assertTrue("Group $group must have >= 3 moves, got ${list.size}", list.size >= 3)
            }

            // HOME must NEVER prescribe commercial gym gear or non-zero external load
            listOf(homeBeg, homeInt, homeExp).forEach { homeList ->
                homeList.forEach { move ->
                    val lower = move.name.lowercase()
                    assertEquals("Home move '${move.name}' must have 0kg external load", 0f, move.defaultLoadKg, 0.001f)
                    forbiddenHomeGear.forEach { banned ->
                        assertFalse(
                            "HOME mode ($group) must NEVER contain gym gear '$banned' in '${move.name}'",
                            lower.contains(banned)
                        )
                    }
                }
            }

            // GYM hypertrophy groups must NEVER prescribe living-room wall/doorframe/couch filler
            if (group in setOf(com.example.domain.MuscleGroupKey.CHEST, com.example.domain.MuscleGroupKey.BACK, com.example.domain.MuscleGroupKey.SHOULDERS, com.example.domain.MuscleGroupKey.ARMS, com.example.domain.MuscleGroupKey.LEGS, com.example.domain.MuscleGroupKey.GLUTES)) {
                listOf(gymBeg, gymInt, gymExp).forEach { gymList ->
                    gymList.forEach { move ->
                        val lower = move.name.lowercase()
                        forbiddenGymLivingRoom.forEach { banned ->
                            assertFalse(
                                "GYM mode ($group) must NEVER contain living-room filler '$banned' in '${move.name}'",
                                lower.contains(banned)
                            )
                        }
                    }
                }
                // Gym and Home rosters for hypertrophy groups must be clearly distinct
                assertTrue(
                    "GYM and HOME rosters for $group must differ",
                    gymInt.map { it.name }.toSet() != homeInt.map { it.name }.toSet()
                )
            }

            // Beginner vs Expert must prescribe genuinely different exercises (not just rep tweaks)
            assertTrue(
                "GYM Beginner and Expert for $group must have different exercises",
                gymBeg.map { it.name }.toSet() != gymExp.map { it.name }.toSet()
            )
            assertTrue(
                "HOME Beginner and Expert for $group must have different exercises",
                homeBeg.map { it.name }.toSet() != homeExp.map { it.name }.toSet()
            )
        }
    }

    @Test
    fun `challenge roadmap engine builds non-repeating multi-day sessions with rest days, sequential unlock, benchmarks and zero duplicate GIFs`() {
        // Sequential unlock logic
        assertTrue(com.example.domain.ChallengeRoadmapEngine.isChallengeDayUnlocked(1, emptySet()))
        assertFalse(com.example.domain.ChallengeRoadmapEngine.isChallengeDayUnlocked(2, emptySet()))
        assertTrue(com.example.domain.ChallengeRoadmapEngine.isChallengeDayUnlocked(2, setOf(1)))
        assertFalse(com.example.domain.ChallengeRoadmapEngine.isChallengeDayUnlocked(3, setOf(1)))
        assertTrue(com.example.domain.ChallengeRoadmapEngine.isChallengeDayUnlocked(3, setOf(1, 2)))

        val multiDayChallenges = HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.filter { it.resolvedChallengeDays >= 7 }
        assertTrue("Expected multi-day challenges in catalog", multiDayChallenges.isNotEmpty())

        for (challenge in multiDayChallenges) {
            for (env in com.example.data.local.TrainingEnvironment.entries) {
                for (lvl in ExperienceLevel.entries) {
                    val roadmap = com.example.domain.ChallengeRoadmapEngine.buildChallengeRoadmap(
                        workout = challenge,
                        environment = env,
                        globalLevel = lvl,
                        isOverweightOrObese = false
                    )
                    assertEquals(challenge.resolvedChallengeDays, roadmap.size)

                    // Day 1 must be Baseline Benchmark, Final Day must be Final Benchmark & NOT a rest day
                    assertTrue("Day 1 must be benchmark for ${challenge.id}", roadmap.first().isBenchmarkDay)
                    assertFalse("Day 1 must not be rest day for ${challenge.id}", roadmap.first().isRestRecoveryDay)
                    assertTrue("Final day must be benchmark for ${challenge.id}", roadmap.last().isBenchmarkDay)
                    assertFalse("Final day must not be rest day for ${challenge.id}", roadmap.last().isRestRecoveryDay)

                    // Scheduled Rest / Active Recovery days must exist inside every 7+ day challenge
                    assertTrue(
                        "Challenge ${challenge.id} must include scheduled rest/recovery day(s)",
                        roadmap.any { it.isRestRecoveryDay }
                    )

                    // Day 1 vs Day 2 vs Day 3 active sessions must NOT repeat identical exercise sets
                    val activeDays = roadmap.filter { !it.isRestRecoveryDay }
                    if (activeDays.size >= 3) {
                        val d1 = activeDays[0].exercises.map { it.name }.toSet()
                        val d2 = activeDays[1].exercises.map { it.name }.toSet()
                        val d3 = activeDays[2].exercises.map { it.name }.toSet()
                        assertTrue("Day 1 and Day 2 must differ in ${challenge.id} ($env/$lvl)", d1 != d2)
                        assertTrue("Day 2 and Day 3 must differ in ${challenge.id} ($env/$lvl)", d2 != d3)
                    }

                    // Every single day in the roadmap must have 100% unique exercise names AND unique GIF URLs
                    roadmap.forEach { day ->
                        assertTrue("Day ${day.dayNumber} of ${challenge.id} must have >= 3 moves", day.exercises.size >= 3)
                        val names = day.exercises.map { it.name.trim().lowercase() }
                        assertEquals(
                            "Duplicate exercise names in ${challenge.id} Day ${day.dayNumber} ($env/$lvl): $names",
                            names.size,
                            names.toSet().size
                        )
                        val gifs = day.exercises.map { ex ->
                            com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(ex.name, ex.animationType)
                        }
                        assertEquals(
                            "Duplicate GIFs in ${challenge.id} Day ${day.dayNumber} ($env/$lvl): ${day.exercises.map { it.name }} -> $gifs",
                            gifs.size,
                            gifs.toSet().size
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `smart 4-reason swap engine, permanent swap persistence mapping, and per-muscle effort calibration work accurately`() {
        // 1. 4-Reason Swaps for GYM Chest Press
        val gymChestSwaps = com.example.domain.ExerciseResearchMatrix.buildReasonBasedSwaps(
            exerciseName = "30° Incline Dumbbell Press",
            targetMuscle = "Upper Chest",
            environment = com.example.data.local.TrainingEnvironment.GYM,
            level = ExperienceLevel.BEGINNER_JOINT_SAFE,
            animationType = com.example.domain.ExerciseAnimationType.INCLINE_DB_PRESS,
            defaultLoadKg = 18f
        )
        assertTrue("Expected at least 4 distinct swap options (Prescribed + reasons)", gymChestSwaps.size >= 4)
        assertEquals(com.example.domain.SwapReasonCategory.PRESCRIBED, gymChestSwaps.first().reason)
        assertTrue(gymChestSwaps.any { it.reason == com.example.domain.SwapReasonCategory.EQUIPMENT_MISSING })
        assertTrue(gymChestSwaps.any { it.reason == com.example.domain.SwapReasonCategory.JOINT_FRIENDLY })
        assertTrue(gymChestSwaps.any { it.reason == com.example.domain.SwapReasonCategory.TOO_EASY })
        // Unique names across swap sheet
        assertEquals(gymChestSwaps.size, gymChestSwaps.map { it.name.lowercase() }.distinct().size)

        // 2. Permanent Swap substitution works seamlessly
        val key = com.example.domain.ExerciseResearchMatrix.normalizeSwapKey("30° Incline Dumbbell Press")
        val baseSpec = com.example.domain.ApexCoachMovementSpec(
            id = "test_chest_1",
            stationOrder = 1,
            name = "30° Incline Dumbbell Press",
            stationBadge = "MAIN 1",
            targetMusclePill = "Upper Chest",
            setsAndRepsLabel = "3 Sets × 10 Reps",
            totalSets = 3,
            defaultLoadKg = 18f,
            formCueSummary = "Drive smoothly.",
            animationType = com.example.domain.ExerciseAnimationType.INCLINE_DB_PRESS
        )
        val swappedSpec = com.example.domain.ExerciseResearchMatrix.applyPermanentSwapToSpec(
            spec = baseSpec,
            environment = com.example.data.local.TrainingEnvironment.GYM,
            level = ExperienceLevel.BEGINNER_JOINT_SAFE,
            permanentSwaps = mapOf(key to "Seated Machine Chest Press")
        )
        assertEquals("Seated Machine Chest Press", swappedSpec.name)

        // 3. Per-Muscle Effort Calibration (Too Simple -> Upgrade, Too Hard -> Step Down, Right Fit -> Keep)
        val (upLvl, upMsg) = com.example.domain.ExerciseResearchMatrix.calibrateLevelFromFeedback(
            currentLevel = ExperienceLevel.NEW_BEGINNER,
            muscleGroup = com.example.domain.MuscleGroupKey.CHEST,
            rating = com.example.domain.WorkoutFeedbackRating.TOO_SIMPLE
        )
        assertEquals(ExperienceLevel.BEGINNER_JOINT_SAFE, upLvl)
        assertTrue(upMsg.contains("Chest"))

        val (downLvl, downMsg) = com.example.domain.ExerciseResearchMatrix.calibrateLevelFromFeedback(
            currentLevel = ExperienceLevel.INTERMEDIATE,
            muscleGroup = com.example.domain.MuscleGroupKey.LEGS,
            rating = com.example.domain.WorkoutFeedbackRating.TOO_HARD
        )
        assertEquals(ExperienceLevel.BEGINNER_JOINT_SAFE, downLvl)
        assertTrue(downMsg.contains("Legs"))

        val (sameLvl, _) = com.example.domain.ExerciseResearchMatrix.calibrateLevelFromFeedback(
            currentLevel = ExperienceLevel.BEGINNER_JOINT_SAFE,
            muscleGroup = com.example.domain.MuscleGroupKey.BACK,
            rating = com.example.domain.WorkoutFeedbackRating.RIGHT_FIT
        )
        assertEquals(ExperienceLevel.BEGINNER_JOINT_SAFE, sameLvl)
    }

    @Test
    fun `smart swap never misclassifies Quad Isolation or Lateral Raise, excludes current workout moves, and guarantees unique GIFs`() {
        // 1. Word-boundary muscle classification (fixes 'Quad IsoLATion' -> BACK, 'Chest-Supported Row' -> CHEST, 'Lateral Raise' -> BACK)
        assertEquals(
            com.example.domain.MuscleGroupKey.LEGS,
            com.example.domain.ExerciseResearchMatrix.inferMuscleGroup("Seated Machine Leg Extension", "Quad Isolation")
        )
        assertEquals(
            com.example.domain.MuscleGroupKey.BACK,
            com.example.domain.ExerciseResearchMatrix.inferMuscleGroup("Chest-Supported Machine Row", "Mid Back")
        )
        assertEquals(
            com.example.domain.MuscleGroupKey.SHOULDERS,
            com.example.domain.ExerciseResearchMatrix.inferMuscleGroup("Cable Lateral Raise", "Side Delt Cap")
        )
        assertEquals(
            com.example.domain.MuscleGroupKey.FAT_BURN,
            com.example.domain.ExerciseResearchMatrix.inferMuscleGroup("Gym Metabolic Belly-Fat Shred Circuit", "Fat Burn")
        )

        // 2. Leg Extension alternatives must ALL be leg/quad exercises (NEVER back rows or pulldowns!)
        val legExtWorkoutOthers = setOf("Sled 45° Leg Press", "Seated Machine Leg Curl", "Standing Calf Raise")
        val legExtSwaps = com.example.domain.ExerciseResearchMatrix.buildReasonBasedSwaps(
            exerciseName = "Seated Machine Leg Extension",
            targetMuscle = "Quad Isolation",
            environment = com.example.data.local.TrainingEnvironment.GYM,
            level = ExperienceLevel.NEW_BEGINNER,
            animationType = com.example.domain.ExerciseAnimationType.BODYWEIGHT_SQUATS,
            defaultLoadKg = 25f,
            excludedExerciseNames = legExtWorkoutOthers
        )
        val legAlts = legExtSwaps.drop(1)
        assertTrue("Expected at least 3 fresh leg alternatives", legAlts.size >= 3)
        legAlts.forEach { alt ->
            val lower = alt.name.lowercase()
            assertFalse("Leg Extension swap must NEVER suggest back exercise '${alt.name}'", "row" in lower || "pulldown" in lower || "pull-up" in lower)
            assertFalse("Leg Extension swap must NOT repeat active workout move '${alt.name}'", alt.name in legExtWorkoutOthers)
        }
        val legGifs = legExtSwaps.map {
            com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(it.name, it.animationType)
        }
        assertEquals("Every Leg Extension swap option must have a unique GIF", legGifs.size, legGifs.distinct().size)

        // 3. Lat Pulldown alternatives must exclude moves already in the current Back workout and have unique GIFs
        val backWorkoutOthers = setOf("Chest-Supported Machine Row", "Cable Rear-Delt Face Pulls", "Standing Dumbbell Hammer Curl")
        val latSwaps = com.example.domain.ExerciseResearchMatrix.buildReasonBasedSwaps(
            exerciseName = "Seated Machine Front Pulldown",
            targetMuscle = "Lat Width",
            environment = com.example.data.local.TrainingEnvironment.GYM,
            level = ExperienceLevel.NEW_BEGINNER,
            animationType = com.example.domain.ExerciseAnimationType.LAT_PULLDOWN,
            defaultLoadKg = 30f,
            excludedExerciseNames = backWorkoutOthers
        )
        val latAlts = latSwaps.drop(1)
        assertTrue("Expected at least 3 fresh lat alternatives", latAlts.size >= 3)
        latAlts.forEach { alt ->
            assertFalse("Lat swap must NOT repeat active workout move '${alt.name}'", alt.name in backWorkoutOthers)
        }
        val latGifs = latSwaps.map {
            com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(it.name, it.animationType)
        }
        assertEquals("Every Lat Pulldown swap option must have a unique GIF", latGifs.size, latGifs.distinct().size)

        // 4. Diamond Close-Grip Push-Ups (Home) must return direct close-grip/tricep substitutes only (never Pike Press or Plank Shoulder Taps)
        val pushWorkoutOthers = setOf("Tempo Standard Push-Ups", "Decline Push-Ups")
        val diamondSwaps = com.example.domain.ExerciseResearchMatrix.buildReasonBasedSwaps(
            exerciseName = "Diamond Close-Grip Push-Ups",
            targetMuscle = "Inner Chest & Triceps",
            environment = com.example.data.local.TrainingEnvironment.HOME,
            level = ExperienceLevel.BEGINNER_JOINT_SAFE,
            animationType = com.example.domain.ExerciseAnimationType.STANDARD_PUSH_UPS,
            excludedExerciseNames = pushWorkoutOthers
        )
        val diamondAlts = diamondSwaps.drop(1)
        val diamondAltNames = diamondAlts.map { it.name }
        assertTrue("Expected at least 3 direct Diamond Push-Up alternatives, got $diamondAltNames", diamondAlts.size >= 3)
        assertTrue(
            "Expected Kneeling Close-Grip Push-Ups as an easier substitute, got $diamondAltNames",
            "Kneeling Close-Grip Push-Ups" in diamondAltNames
        )
        assertTrue(
            "Expected Narrow Incline Push-Ups as a joint-friendly substitute, got $diamondAltNames",
            "Narrow Incline Push-Ups" in diamondAltNames
        )
        diamondAlts.forEach { alt ->
            val lower = alt.name.lowercase()
            assertFalse("Diamond Push-Up swap must NEVER suggest unrelated '${alt.name}'", "pike" in lower || "plank" in lower || "handstand" in lower)
            assertFalse("Diamond Push-Up swap must NOT repeat active workout move '${alt.name}'", alt.name in pushWorkoutOthers)
        }
        val diamondGifs = diamondSwaps.map {
            com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(it.name, it.animationType)
        }
        assertEquals("Every Diamond Push-Up swap option must have a unique GIF", diamondGifs.size, diamondGifs.distinct().size)
    }

    @Test
    fun `swapping Exercise A in ANY challenge or workout NEVER returns B C D E and always returns fresh disjoint substitutes Z Q Y T`() {
        val coreGroups = listOf(
            com.example.domain.MuscleGroupKey.CHEST,
            com.example.domain.MuscleGroupKey.BACK,
            com.example.domain.MuscleGroupKey.SHOULDERS,
            com.example.domain.MuscleGroupKey.ARMS,
            com.example.domain.MuscleGroupKey.LEGS,
            com.example.domain.MuscleGroupKey.GLUTES,
            com.example.domain.MuscleGroupKey.ABS_CORE,
            com.example.domain.MuscleGroupKey.CALISTHENICS,
            com.example.domain.MuscleGroupKey.FAT_BURN
        )

        for (env in com.example.data.local.TrainingEnvironment.entries) {
            for (group in coreGroups) {
                // Collect ALL exercises across ALL tiers for this challenge group (A, B, C, D, E...)
                val allChallengeExercises = ExperienceLevel.entries.flatMap { lvl ->
                    com.example.domain.ExerciseResearchMatrix.getTieredMainMoves(group, env, lvl)
                }
                val allChallengeNamesNorm = allChallengeExercises
                    .map { com.example.domain.ExerciseResearchMatrix.normalizeSwapKey(it.name) }
                    .toSet()

                for (move in allChallengeExercises.distinctBy { it.name }) {
                    val moveNorm = com.example.domain.ExerciseResearchMatrix.normalizeSwapKey(move.name)
                    val otherChallengeNames = allChallengeExercises
                        .filter { com.example.domain.ExerciseResearchMatrix.normalizeSwapKey(it.name) != moveNorm }
                        .map { it.name }
                        .toSet()

                    val swaps = com.example.domain.ExerciseResearchMatrix.buildReasonBasedSwaps(
                        exerciseName = move.name,
                        targetMuscle = move.targetMuscle,
                        environment = env,
                        level = ExperienceLevel.BEGINNER_JOINT_SAFE,
                        animationType = move.animationType,
                        defaultLoadKg = move.defaultLoadKg,
                        excludedExerciseNames = otherChallengeNames
                    )
                    val alts = swaps.drop(1)
                    assertTrue(
                        "[$env/$group] '${move.name}' must have >= 3 fresh alternatives, got ${alts.map { it.name }}",
                        alts.size >= 3
                    )
                    alts.forEach { alt ->
                        val altNorm = com.example.domain.ExerciseResearchMatrix.normalizeSwapKey(alt.name)
                        assertFalse(
                            "[$env/$group] Swapping '${move.name}' returned challenge exercise '${alt.name}'! Alternatives MUST be fresh Z/Q/Y/T moves, never B/C/D/E.",
                            altNorm in allChallengeNamesNorm
                        )
                    }
                    assertEquals(
                        "[$env/$group] '${move.name}' alternatives must have distinct names: ${alts.map { it.name }}",
                        alts.size,
                        alts.map { com.example.domain.ExerciseResearchMatrix.normalizeSwapKey(it.name) }.distinct().size
                    )
                }
            }
        }
    }

    @Test
    fun `body focus tier catalog builds 3 distinct Gym and Home tiers with 8-10 unique moves, unique GIFs, quick filters, and custom builder`() {
        val gymForbiddenTokens = listOf("barbell", "dumbbell", "cable", "machine", "smith", "pec deck", "kettlebell", "sled", "ez-bar")

        for (tab in com.example.domain.BodyFocusTierTab.entries) {
            for (env in com.example.data.local.TrainingEnvironment.entries) {
                val tiers = com.example.domain.BodyFocusTierCatalog.buildTieredPacksForTab(
                    tab = tab,
                    environment = env,
                    isOverweightOrObese = false
                )
                assertEquals("Expected 3 tiers for $tab ($env)", 3, tiers.size)
                assertEquals(listOf(1, 2, 3), tiers.map { it.boltCount })

                tiers.forEach { tierCard ->
                    val exList = tierCard.workout.exercises
                    assertTrue(
                        "Expected >= 7 distinct exercises in ${tierCard.workout.title} ($env), got ${exList.size}",
                        exList.size >= 7
                    )
                    val namesNorm = exList.map { com.example.domain.ExerciseResearchMatrix.normalizeSwapKey(it.name) }
                    assertEquals(
                        "Duplicate exercise names in ${tierCard.workout.title} ($env): $namesNorm",
                        namesNorm.size,
                        namesNorm.toSet().size
                    )
                    val gifs = exList.map { ex ->
                        com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(ex.name, ex.animationType)
                    }
                    assertEquals(
                        "Duplicate GIF URLs in ${tierCard.workout.title} ($env): ${exList.map { it.name }}",
                        gifs.size,
                        gifs.toSet().size
                    )
                    if (env == com.example.data.local.TrainingEnvironment.HOME) {
                        exList.forEach { ex ->
                            val lower = ex.name.lowercase()
                            assertTrue(
                                "HOME tier ${tierCard.workout.title} must not contain gym gear move '${ex.name}'",
                                gymForbiddenTokens.none { it in lower }
                            )
                            assertEquals(0f, ex.defaultLoadKg, 0.01f)
                        }
                    }
                }
            }
        }

        // Quick filters and Popular Goals return valid matching packs
        com.example.domain.QuickFilterTag.entries.forEach { tag ->
            val results = com.example.domain.BodyFocusTierCatalog.filterWorkoutsByTag(
                tag = tag,
                environment = com.example.data.local.TrainingEnvironment.HOME,
                sex = com.example.domain.BiologicalSex.MALE
            )
            assertTrue("Expected workouts for quick filter $tag", results.isNotEmpty())
        }

        // Custom workout builder produces valid Gym and Home libraries and executable QuickStrikeWorkout
        val homeLib = com.example.domain.BodyFocusTierCatalog.buildCustomWorkoutLibrary(com.example.data.local.TrainingEnvironment.HOME)
        assertTrue("Expected rich Home custom library", homeLib.size >= 15)
        val customPack = com.example.domain.BodyFocusTierCatalog.createCustomQuickStrikeWorkout(
            title = "My Morning Flow",
            selectedItems = homeLib.take(6),
            environment = com.example.data.local.TrainingEnvironment.HOME
        )
        assertEquals("My Morning Flow", customPack.title)
        assertEquals(6, customPack.exercises.size)
        assertTrue(customPack.exercises.all { it.defaultLoadKg == 0f })
    }

    @Test
    fun replaceExerciseDirectory_excludesWorkoutMovesAndRespectsModeAndFilters() {
        val homeLib = com.example.domain.BodyFocusTierCatalog.buildCustomWorkoutLibrary(
            com.example.data.local.TrainingEnvironment.HOME
        )
        assertTrue(homeLib.size >= 15)
        // Simulate current workout containing A, B, C, D, E
        val activeWorkoutMoves = homeLib.take(5).map { it.move.name }.toSet()
        val recommendedMoves = homeLib.drop(5).take(3).map { it.move.name }.toSet()

        val filteredAll = com.example.ui.components.ReplaceExerciseDirectoryHelper.buildFilteredDirectory(
            environment = com.example.data.local.TrainingEnvironment.HOME,
            excludedExerciseNames = activeWorkoutMoves,
            recommendedNames = recommendedMoves,
            activeMuscleFilters = emptySet(),
            searchQuery = ""
        )
        assertTrue("Expected fresh A-Z directory options", filteredAll.isNotEmpty())
        val returnedNamesNorm = filteredAll.map {
            com.example.domain.ExerciseResearchMatrix.normalizeSwapKey(it.move.name)
        }.toSet()
        (activeWorkoutMoves + recommendedMoves).forEach { forbidden ->
            val forbiddenNorm = com.example.domain.ExerciseResearchMatrix.normalizeSwapKey(forbidden)
            assertFalse(
                "Directory MUST NOT contain active workout or recommended exercise '$forbidden'",
                forbiddenNorm in returnedNamesNorm
            )
        }
        // Verify sorted alphabetically A..Z
        val sortedNames = filteredAll.map { it.move.name.lowercase() }
        assertEquals(sortedNames.sorted(), sortedNames)

        // Verify muscle filter narrows cleanly
        val chestOnly = com.example.ui.components.ReplaceExerciseDirectoryHelper.buildFilteredDirectory(
            environment = com.example.data.local.TrainingEnvironment.GYM,
            excludedExerciseNames = emptySet(),
            recommendedNames = emptySet(),
            activeMuscleFilters = setOf(com.example.domain.MuscleGroupKey.CHEST),
            searchQuery = ""
        )
        assertTrue(chestOnly.isNotEmpty())
        assertTrue(chestOnly.all { it.muscleGroup == com.example.domain.MuscleGroupKey.CHEST })
    }

    @Test
    fun workoutMusicEngineAndAudioSettings_supportVolumeLoopCyclingAndSoundControls() {
        // Music volume clamping, loop toggle, and next/prev track cycling
        com.example.system.WorkoutMusicEngine.setVolume(0.45f)
        assertEquals(0.45f, com.example.system.WorkoutMusicEngine.state.value.volume, 0.001f)
        com.example.system.WorkoutMusicEngine.setVolume(2.5f)
        assertEquals(1.0f, com.example.system.WorkoutMusicEngine.state.value.volume, 0.001f)

        val initialLoop = com.example.system.WorkoutMusicEngine.state.value.loopTrack
        com.example.system.WorkoutMusicEngine.toggleLoop()
        assertEquals(!initialLoop, com.example.system.WorkoutMusicEngine.state.value.loopTrack)
        com.example.system.WorkoutMusicEngine.toggleLoop()

        com.example.system.WorkoutMusicEngine.selectTrack(com.example.system.WorkoutMusicTrack.POWER_DRIVE, autoPlay = false)
        com.example.system.WorkoutMusicEngine.nextTrack(null)
        assertEquals(com.example.system.WorkoutMusicTrack.FOCUS_GROOVE, com.example.system.WorkoutMusicEngine.state.value.selectedTrack)
        com.example.system.WorkoutMusicEngine.previousTrack(null)
        assertEquals(com.example.system.WorkoutMusicTrack.POWER_DRIVE, com.example.system.WorkoutMusicEngine.state.value.selectedTrack)

        // Sound options settings toggles & sliders
        com.example.system.TacticalAudioHaptics.setMasterMuted(true)
        assertTrue(com.example.system.TacticalAudioHaptics.soundSettings.value.isMuted)
        com.example.system.TacticalAudioHaptics.setVoiceGuideEnabled(true)
        assertFalse(com.example.system.TacticalAudioHaptics.soundSettings.value.isMuted)
        assertTrue(com.example.system.TacticalAudioHaptics.soundSettings.value.voiceGuideEnabled)
        com.example.system.TacticalAudioHaptics.setCoachTipsEnabled(false)
        assertFalse(com.example.system.TacticalAudioHaptics.soundSettings.value.coachTipsEnabled)
        com.example.system.TacticalAudioHaptics.setCoachTipsEnabled(true)
        com.example.system.TacticalAudioHaptics.setVoiceVolume(0.65f)
        com.example.system.TacticalAudioHaptics.setSfxVolume(0.55f)
        assertEquals(0.65f, com.example.system.TacticalAudioHaptics.soundSettings.value.voiceVolume, 0.001f)
        assertEquals(0.55f, com.example.system.TacticalAudioHaptics.soundSettings.value.sfxVolume, 0.001f)
    }

    @Test
    fun multiFrameMuscleEngineAndClassicGymDefaults_traverseAll12FramesAndAvoidObscureContraptions() {
        // 1. Verify continuous 12-frame progression traverses start -> intermediate ascent -> peak -> intermediate return -> start
        val sampledFrames = (0..24).map { step ->
            com.example.ui.components.computeMultiFrameIndex(
                cycleProgress = step / 25f,
                frameCount = 12,
                isHoldMove = false
            )
        }
        assertEquals(0, sampledFrames.first())
        assertTrue("Must hit intermediate ascent frames 1..5: $sampledFrames", sampledFrames.any { it in 2..5 })
        assertTrue("Must hit peak frame 6 at rep turnaround: $sampledFrames", sampledFrames.contains(6))
        assertTrue("Must hit intermediate eccentric return frames 7..11: $sampledFrames", sampledFrames.any { it in 7..11 })
        assertTrue("Must render >= 10 distinct frames across a rep cycle: $sampledFrames", sampledFrames.distinct().size >= 10)

        // 2. Verify GIF89a pure-Kotlin coalescing decoder decodes multi-frame delta GIFs onto pure white
        val twoFrameDeltaGif = byteArrayOf(
            // Header GIF89a + 2x2 canvas + GCT flag (2 colors: white, red)
            'G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), '8'.code.toByte(), '9'.code.toByte(), 'a'.code.toByte(),
            0x02, 0x00, 0x02, 0x00, 0x80.toByte(), 0x00, 0x00,
            // GCT: color 0 = white (255,255,255), color 1 = red (220,30,30)
            0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xDC.toByte(), 0x1E, 0x1E,
            // GCE frame 0: disposal=1 (keep), delay=10cs, no transparency
            0x21, 0xF9.toByte(), 0x04, 0x04, 0x0A, 0x00, 0x00, 0x00,
            // Image descriptor frame 0 (9 bytes after 0x2C): (0,0) 2x2, imgPacked=0x00 -> pixels [1, 0, 0, 0]
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00, 0x02, 0x00, 0x00,
            // LZW minCodeSize=2, sub-block for [clear(4), 1, 0, 0, 0, eoi(5)] -> 0x05000C (3 bytes: 0x0C, 0x00, 0x05)
            0x02, 0x03, 0x0C, 0x00, 0x05, 0x00,
            // GCE frame 1: disposal=1 (keep), delay=10cs, transparentIndex=0
            0x21, 0xF9.toByte(), 0x04, 0x05, 0x0A, 0x00, 0x00, 0x00,
            // Image descriptor frame 1 (9 bytes after 0x2C): delta sub-rect (1,1) 1x1, imgPacked=0x00 -> pixel [1]
            0x2C, 0x01, 0x00, 0x01, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00,
            // LZW minCodeSize=2, [clear(4), 1, eoi(5)] -> 0x014C (2 bytes: 0x4C, 0x01)
            0x02, 0x02, 0x4C, 0x01, 0x00,
            // Trailer
            0x3B
        )
        val rawFrames = com.example.system.Gif89aFrameDecoder.decodeRawFrames(twoFrameDeltaGif)
        assertEquals(2, rawFrames.size)
        // Frame 0 has red at (0,0) and white at (1,1)
        assertEquals(0xFFDC1E1E.toInt(), rawFrames[0].pixels[0])
        assertEquals(0xFFFFFFFF.toInt(), rawFrames[0].pixels[3])
        // Frame 1 coalesced keeps red at (0,0) from Frame 0 AND adds red at delta (1,1)!
        assertEquals(0xFFDC1E1E.toInt(), rawFrames[1].pixels[0])
        assertEquals(0xFFDC1E1E.toInt(), rawFrames[1].pixels[3])

        // 3. Default GYM beginner plans prescribe recognizable classic gym exercises instead of obscure machines
        val bannedObscureDefaults = listOf(
            "machine lateral raise",
            "seated hip abductor machine",
            "assisted dip machine",
            "standing cable pallof",
            "captain's chair"
        )
        for (sex in com.example.domain.BiologicalSex.entries) {
            val defaultSplit = CombatSplitCatalog.getSplitForProfile(
                sex = sex,
                ageTier = com.example.domain.AgeTier.UNDER_30,
                experience = ExperienceLevel.NEW_BEGINNER,
                frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS
            )
            defaultSplit.forEach { day ->
                day.exercises.forEachIndexed { idx, spec ->
                    val primary = buildFallbackVariantsFor(
                        spec = spec,
                        index = idx,
                        dayIndex = day.dayIndex,
                        experienceLevel = ExperienceLevel.NEW_BEGINNER,
                        sex = sex,
                        environment = com.example.data.local.TrainingEnvironment.GYM
                    ).first()
                    val lowerName = primary.name.lowercase()
                    bannedObscureDefaults.forEach { obscure ->
                        assertFalse(
                            "Default GYM primary exercise should be classic & recognizable, got '${primary.name}'",
                            obscure in lowerName
                        )
                    }
                }
            }
        }
    }

    @Test
    fun gymAndHomeStaminaProfessionalCoachingAnd540pHdQuality_neverIncludeKegelFillerOrMismatchedCues() {
        // 1. Consistent >= 540p HD multi-frame target resolution (> 480p minimum)
        assertTrue(
            "HD pose render resolution must be >= 540p",
            com.example.system.ExerciseAnimationMediaResolver.HD_POSE_RENDER_PX >= 540
        )

        // 2. Athletic Stamina workouts & challenges NEVER route to Pelvic/Kegel floor tracks
        assertEquals(
            com.example.domain.MuscleGroupKey.ATHLETIC_STAMINA,
            com.example.domain.ExerciseResearchMatrix.inferMuscleGroup(
                "track_gym_athletic_stamina Gym Athletic Stamina & Conditioning",
                "Cardio endurance, lung capacity & full-body PHA stamina"
            )
        )
        assertEquals(
            com.example.domain.MuscleGroupKey.ATHLETIC_STAMINA,
            com.example.domain.ExerciseResearchMatrix.inferMuscleGroup(
                "challenge_14d_stamina_endurance 14-Day Increase Stamina & Cardio Challenge",
                "Athletic pacing & aerobic conditioning"
            )
        )
        assertEquals(
            com.example.domain.MuscleGroupKey.PELVIC_STAMINA,
            com.example.domain.ExerciseResearchMatrix.inferMuscleGroup(
                "track_pelvic_floor_control Pelvic Floor & Kegel Control",
                "Pelvic endurance"
            )
        )

        val gymStaminaPack = HomeWorkoutCatalog.SPECIALTY_GOAL_WORKOUTS.first { it.id == "track_gym_athletic_stamina" }
        for (env in com.example.data.local.TrainingEnvironment.entries) {
            for (lvl in ExperienceLevel.entries) {
                val adapted = com.example.domain.ExerciseResearchMatrix.adaptPackForEnvironmentAndLevel(
                    workout = gymStaminaPack,
                    environment = env,
                    level = lvl
                )
                assertTrue("Stamina workout ($env / $lvl) must have >= 6 stations", adapted.size >= 6)
                val gifUrls = adapted.map { ex ->
                    com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(ex.name, ex.animationType)
                }
                assertEquals(
                    "Every station in Stamina ($env / $lvl) must have a unique >=540p HD animation: ${adapted.map { it.name }}",
                    adapted.size,
                    gifUrls.distinct().size
                )
                adapted.forEach { move ->
                    val lower = move.name.lowercase()
                    assertFalse("Stamina workout must NEVER contain Kegel filler: ${move.name}", "kegel" in lower || "pelvic" in lower)
                    assertFalse("Stamina workout must NEVER contain Vacuum filler: ${move.name}", "vacuum" in lower)
                }
            }
        }

        val challenge14dStamina = HomeWorkoutCatalog.CHALLENGE_WORKOUTS.first { it.id == "challenge_14d_stamina_endurance" }
        for (env in com.example.data.local.TrainingEnvironment.entries) {
            val roadmap = com.example.domain.ChallengeRoadmapEngine.buildChallengeRoadmap(
                workout = challenge14dStamina,
                environment = env,
                globalLevel = ExperienceLevel.INTERMEDIATE
            )
            assertEquals(14, roadmap.size)
            roadmap.forEach { day ->
                day.exercises.forEach { ex ->
                    val lower = ex.name.lowercase()
                    assertFalse(
                        "14-Day Stamina Day ${day.dayNumber} ($env) must NEVER contain Kegel/Pelvic filler: ${ex.name}",
                        "kegel" in lower || "pelvic" in lower || "vacuum" in lower
                    )
                }
            }
        }

        // 3. buildQuickStrikeVariant accurately parses timed holds, warm-up flows, and multi-set reps
        val timedHoldSpec = com.example.domain.ApexCoachMovementSpec(
            id = "test_hold",
            stationOrder = 5,
            name = "Forearm Plank Bracing Hold",
            stationBadge = "CORE",
            targetMusclePill = "Core",
            setsAndRepsLabel = "3 Sets × 40s Hold",
            totalSets = 3,
            defaultLoadKg = 0f,
            formCueSummary = "Brace abs hard.",
            animationType = com.example.domain.ExerciseAnimationType.PLANK_HOLD
        )
        val timedHoldVariant = com.example.ui.screens.buildQuickStrikeVariant(timedHoldSpec, ExperienceLevel.INTERMEDIATE)
        assertTrue("40s Hold must parse as timed seconds", timedHoldVariant.isTimedSeconds)
        assertEquals(3, timedHoldVariant.totalSets)
        assertEquals(40, timedHoldVariant.targetRepsCount)

        val warmupFlowSpec = timedHoldSpec.copy(
            id = "test_flow",
            stationOrder = 1,
            name = "Thoracic Pike-to-Cobra Flow",
            setsAndRepsLabel = "1 Set × 45s Flow",
            totalSets = 1,
            animationType = com.example.domain.ExerciseAnimationType.COBRA_STRETCH
        )
        val warmupFlowVariant = com.example.ui.screens.buildQuickStrikeVariant(warmupFlowSpec, ExperienceLevel.NEW_BEGINNER)
        assertEquals("Warm-up flow name must not mutate under NEW_BEGINNER", "Thoracic Pike-to-Cobra Flow", warmupFlowVariant.name)
        assertTrue("45s Flow must parse as timed seconds", warmupFlowVariant.isTimedSeconds)
        assertEquals(1, warmupFlowVariant.totalSets)
        assertEquals(45, warmupFlowVariant.targetRepsCount)

        val multiRepSpec = timedHoldSpec.copy(
            id = "test_reps",
            stationOrder = 2,
            name = "Goblet Dumbbell Squat",
            setsAndRepsLabel = "4 Sets × 15 Reps",
            totalSets = 4,
            defaultLoadKg = 14f,
            animationType = com.example.domain.ExerciseAnimationType.BODYWEIGHT_SQUATS
        )
        val multiRepVariant = com.example.ui.screens.buildQuickStrikeVariant(multiRepSpec, ExperienceLevel.INTERMEDIATE)
        assertFalse("15 Reps must NOT parse as timed seconds", multiRepVariant.isTimedSeconds)
        assertEquals(4, multiRepVariant.totalSets)
        assertEquals(15, multiRepVariant.targetRepsCount)

        // 4. Movement-specific live coaching commands match the actual exercise biomechanics
        val rdlGuide = com.example.ui.components.resolveLiveCoachGuide(
            com.example.domain.ExerciseAnimationType.FORWARD_LUNGES,
            "Dumbbell Romanian Deadlift"
        )
        assertFalse("RDL must never coach DROP BACK KNEE: ${rdlGuide.phaseOneCommand}", "KNEE" in rdlGuide.phaseOneCommand)
        assertTrue("RDL must coach hip hinge: ${rdlGuide.phaseOneCommand}", "HINGE" in rdlGuide.phaseOneCommand)

        val legPressGuide = com.example.ui.components.resolveLiveCoachGuide(
            com.example.domain.ExerciseAnimationType.BODYWEIGHT_SQUATS,
            "Sled 45° Leg Press"
        )
        assertFalse("Leg Press must never coach SQUAT DOWN: ${legPressGuide.phaseOneCommand}", "SQUAT" in legPressGuide.phaseOneCommand)
        assertTrue("Leg Press must coach SLED/PRESS: ${legPressGuide.phaseTwoCommand}", "PRESS" in legPressGuide.phaseTwoCommand)

        val hipThrustGuide = com.example.ui.components.resolveLiveCoachGuide(
            com.example.domain.ExerciseAnimationType.BODYWEIGHT_SQUATS,
            "Barbell & Bench Hip Thrust"
        )
        assertTrue("Hip Thrust must coach DRIVE HIPS UP: ${hipThrustGuide.phaseOneCommand} / ${hipThrustGuide.phaseTwoCommand}",
            "HIPS" in hipThrustGuide.phaseOneCommand || "HIPS" in hipThrustGuide.phaseTwoCommand)

        val shoulderPressGuide = com.example.ui.components.resolveLiveCoachGuide(
            com.example.domain.ExerciseAnimationType.PIKE_SHOULDER_PRESS,
            "Seated Dumbbell Shoulder Press"
        )
        assertFalse("Seated DB Shoulder Press must never coach LOWER HEAD: ${shoulderPressGuide.phaseOneCommand}",
            "HEAD" in shoulderPressGuide.phaseOneCommand)

        val stretchGuide = com.example.ui.components.resolveLiveCoachGuide(
            com.example.domain.ExerciseAnimationType.LAT_PULLDOWN,
            "Kneeling Lat & Back Stretch"
        )
        assertTrue("Lat Stretch must be recognized as a hold stretch", stretchGuide.isHoldMove)

        // 5. All targeted challenges stay 100% faithful to what the challenge title means (never hijacked by subtitle words)
        val allChallenges = (HomeWorkoutCatalog.CHALLENGE_WORKOUTS + HomeWorkoutCatalog.FEMALE_SHAPING_WORKOUTS.filter { it.isMultiDayChallenge })
            .distinctBy { it.id }

        fun challengeById(id: String) = allChallenges.first { it.id == id }

        for (env in com.example.data.local.TrainingEnvironment.entries) {
            // Belly-bloat & Height Posture challenges must NEVER be hijacked into Kegels
            listOf("challenge_7d_fat_ignition", "challenge_14d_posture_height").forEach { cid ->
                val days = com.example.domain.ChallengeRoadmapEngine.buildChallengeRoadmap(
                    workout = challengeById(cid),
                    environment = env,
                    globalLevel = ExperienceLevel.BEGINNER_JOINT_SAFE
                )
                days.forEach { day ->
                    day.exercises.forEach { ex ->
                        val lower = ex.name.lowercase()
                        assertFalse("$cid Day ${day.dayNumber} ($env) must NEVER contain Kegel: ${ex.name}", "kegel" in lower)
                    }
                }
            }

            // Flexibility & Splits challenge must train posture/mobility on every active day (never Barbell Hip Thrusts or Curls)
            val flexDays = com.example.domain.ChallengeRoadmapEngine.buildChallengeRoadmap(
                workout = challengeById("challenge_14d_flexibility_mobility"),
                environment = env,
                globalLevel = ExperienceLevel.BEGINNER_JOINT_SAFE
            )
            flexDays.filter { !it.isRestRecoveryDay }.forEach { day ->
                assertEquals(
                    "Flexibility active day must focus on POSTURE_MOBILITY",
                    com.example.domain.MuscleGroupKey.POSTURE_MOBILITY,
                    day.primaryMuscleGroup
                )
            }

            // Focused body-part challenges keep their promised primary muscle on EVERY active day
            val strictChallengeGoals = listOf(
                "challenge_7d_pushup_chest" to setOf(com.example.domain.MuscleGroupKey.CHEST),
                "challenge_14d_pullup_vtaper_mastery" to setOf(com.example.domain.MuscleGroupKey.BACK),
                "challenge_7d_booty_lift" to setOf(com.example.domain.MuscleGroupKey.GLUTES),
                "challenge_14d_hips_wider_curves" to setOf(com.example.domain.MuscleGroupKey.GLUTES),
                "challenge_7d_core_waist" to setOf(com.example.domain.MuscleGroupKey.ABS_CORE),
                "challenge_14d_flat_tummy_corset" to setOf(com.example.domain.MuscleGroupKey.ABS_CORE),
                "challenge_7d_toned_arms_collarbone" to setOf(com.example.domain.MuscleGroupKey.ARMS, com.example.domain.MuscleGroupKey.SHOULDERS),
                "challenge_7d_joint_balance_knees" to setOf(com.example.domain.MuscleGroupKey.LEGS, com.example.domain.MuscleGroupKey.GLUTES)
            )
            strictChallengeGoals.forEach { (cid, allowedGroups) ->
                val days = com.example.domain.ChallengeRoadmapEngine.buildChallengeRoadmap(
                    workout = challengeById(cid),
                    environment = env,
                    globalLevel = ExperienceLevel.BEGINNER_JOINT_SAFE
                )
                days.filter { !it.isRestRecoveryDay }.forEach { day ->
                    assertTrue(
                        "$cid Day ${day.dayNumber} ($env) expected $allowedGroups but got ${day.primaryMuscleGroup}",
                        day.primaryMuscleGroup in allowedGroups
                    )
                }
            }

            // Calisthenics challenges stay calisthenics (never Cable Seated Row or Cable Lat Pulldown even in Gym mode)
            listOf("challenge_14d_calisthenics_mastery", "challenge_14d_handstand_lsit_skill", "challenge_28d_calisthenics_elite_skills").forEach { cid ->
                val days = com.example.domain.ChallengeRoadmapEngine.buildChallengeRoadmap(
                    workout = challengeById(cid),
                    environment = env,
                    globalLevel = ExperienceLevel.INTERMEDIATE
                )
                days.filter { !it.isRestRecoveryDay }.forEach { day ->
                    day.exercises.forEach { ex ->
                        val lower = ex.name.lowercase()
                        assertFalse("$cid Day ${day.dayNumber} ($env) must not prescribe cable machine '${ex.name}'", "cable" in lower)
                    }
                }
            }

            // Specialized Target Exercises preserve their sub-goal (Calves, Grip, Jaw/Mewing, Voice) with unique GIFs & 0kg Home load
            val calvesPack = com.example.domain.TargetExerciseDirectory.ALL_GROUPS.first { it.id == "target_ex_calves" }.toQuickStrikeWorkout()
            val adaptedCalves = com.example.domain.ExerciseResearchMatrix.adaptPackForEnvironmentAndLevel(calvesPack, env, ExperienceLevel.BEGINNER_JOINT_SAFE)
            assertTrue("Calves target pack must include calf raise", adaptedCalves.any { "calf" in it.name.lowercase() })

            val gripPack = com.example.domain.TargetExerciseDirectory.ALL_GROUPS.first { it.id == "target_ex_grip" }.toQuickStrikeWorkout()
            val adaptedGrip = com.example.domain.ExerciseResearchMatrix.adaptPackForEnvironmentAndLevel(gripPack, env, ExperienceLevel.BEGINNER_JOINT_SAFE)
            assertTrue("Grip target pack must include grip/hang/pinch/wrist work",
                adaptedGrip.any { val l = it.name.lowercase(); "hang" in l || "pinch" in l || "forearm" in l || "wrist" in l })
            if (env == com.example.data.local.TrainingEnvironment.HOME) {
                assertTrue("HOME Grip pack must have 0f load", adaptedGrip.all { it.defaultLoadKg == 0f })
            }

            val jawPack = com.example.domain.TargetExerciseDirectory.ALL_GROUPS.first { it.id == "target_ex_jaw_neck_tongue" }.toQuickStrikeWorkout()
            val adaptedJaw = com.example.domain.ExerciseResearchMatrix.adaptPackForEnvironmentAndLevel(jawPack, env, ExperienceLevel.BEGINNER_JOINT_SAFE)
            assertTrue("Jaw/Neck/Tongue pack must preserve Tongue Posture & Chin-Tuck", adaptedJaw.any { "tongue" in it.name.lowercase() })
        }
    }

    @Test
    fun apexCoachIntelligence_tunesBeginnerAmateurProfessional_remembersLastSet_graduatesAndCraftsSmartReminders() {
        val beg = com.example.domain.ApexCoachIntelligence.profileFor(ExperienceLevel.NEW_BEGINNER)
        val ama = com.example.domain.ApexCoachIntelligence.profileFor(ExperienceLevel.BEGINNER_JOINT_SAFE)
        val pro = com.example.domain.ApexCoachIntelligence.profileFor(ExperienceLevel.INTERMEDIATE)

        assertEquals("Beginner", beg.tierTitle)
        assertEquals("Intermediate", ama.tierTitle)
        assertEquals("Advanced", pro.tierTitle)
        assertTrue(beg.tempoLabel != ama.tempoLabel && ama.tempoLabel != pro.tempoLabel)

        // Smart rest intervals differentiate tiers & readiness
        val begRest = com.example.domain.ApexCoachIntelligence.recommendedRestSeconds(
            level = ExperienceLevel.NEW_BEGINNER,
            readiness = com.example.domain.DailyReadinessState.NORMAL,
            isQuickOrChallenge = false,
            isConditioningOrTimed = false
        )
        val amaRest = com.example.domain.ApexCoachIntelligence.recommendedRestSeconds(
            level = ExperienceLevel.BEGINNER_JOINT_SAFE,
            readiness = com.example.domain.DailyReadinessState.NORMAL,
            isQuickOrChallenge = false,
            isConditioningOrTimed = false
        )
        val tiredRest = com.example.domain.ApexCoachIntelligence.recommendedRestSeconds(
            level = ExperienceLevel.BEGINNER_JOINT_SAFE,
            readiness = com.example.domain.DailyReadinessState.LOW_ENERGY,
            isQuickOrChallenge = false,
            isConditioningOrTimed = false
        )
        assertEquals(70, begRest)
        assertEquals(55, amaRest)
        assertEquals(70, tiredRest)

        // Last Time vs. Today's Target progression memory
        val logKey = com.example.domain.ApexCoachIntelligence.normalizeExerciseKey("Dumbbell Bench Press")
        val savedLog = com.example.domain.ExerciseLastLog(
            normalizedKey = logKey,
            loadKg = 14f,
            repsOrSeconds = 10,
            isTimedSeconds = false,
            dateIso = "2026-11-22"
        )
        val decoded = com.example.domain.ExerciseLastLog.decode(savedLog.encode())
        assertEquals(savedLog, decoded)

        val comparison = com.example.domain.ApexCoachIntelligence.computeLastVsToday(
            exerciseName = "Dumbbell Bench Press",
            prescribedLoadKg = 14f,
            prescribedRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            readiness = com.example.domain.DailyReadinessState.NORMAL,
            lastLogs = mapOf(logKey to savedLog)
        )
        assertTrue(comparison.hasPriorHistory)
        assertEquals(11, comparison.suggestedRepsOrSeconds)
        assertTrue(comparison.badgeText.contains("Last: 14kg × 10"))
        assertTrue(comparison.badgeText.contains("Today: 14kg × 11"))

        // 3-Session Mastery Auto-Graduation (Beginner -> Intermediate -> Advanced)
        val s1 = com.example.domain.ApexCoachIntelligence.evaluateMasteryAfterSession(
            muscleGroup = com.example.domain.MuscleGroupKey.CHEST,
            currentLevel = ExperienceLevel.NEW_BEGINNER,
            currentStreak = 0
        )
        assertFalse(s1.graduated)
        assertEquals(1, s1.newStreakCount)
        assertEquals(ExperienceLevel.NEW_BEGINNER, s1.updatedLevel)

        val s3 = com.example.domain.ApexCoachIntelligence.evaluateMasteryAfterSession(
            muscleGroup = com.example.domain.MuscleGroupKey.CHEST,
            currentLevel = ExperienceLevel.NEW_BEGINNER,
            currentStreak = 2
        )
        assertTrue(s3.graduated)
        assertEquals(0, s3.newStreakCount)
        assertEquals(ExperienceLevel.BEGINNER_JOINT_SAFE, s3.updatedLevel)
        assertTrue(s3.coachMessage.contains("Intermediate"))

        // Busy-Day 8-Min Express Workout Compressor preserves scheduled muscles & Home 0kg safety
        val day1 = CombatSplitCatalog.FOUR_DAY_SPLIT.first()
        val expressHome = com.example.domain.ApexCoachIntelligence.buildExpressSessionFromScheduledDay(
            daySpec = day1,
            environment = com.example.data.local.TrainingEnvironment.HOME,
            level = ExperienceLevel.BEGINNER_JOINT_SAFE
        )
        assertEquals(8, expressHome.durationMinutes)
        assertEquals(4, expressHome.exercises.size) // 1 primer + 3 compounds
        assertTrue(expressHome.exercises.drop(1).all { it.totalSets == 2 && it.defaultLoadKg == 0f })

        // Context-Aware Smart Reminders adapt to whether user already trained today
        val untrainedWorkoutRem = com.example.domain.ApexCoachIntelligence.buildSmartReminderCopy(
            checkpointId = 1003,
            trainedToday = false,
            todayFocusTitle = "Chest & Triceps",
            coachTierTitle = "Intermediate",
            targetProteinGrams = 160,
            consumedProteinGrams = 70,
            streakDays = 4
        )
        assertTrue(untrainedWorkoutRem.body.contains("8-Min Express"))

        val trainedWorkoutRem = com.example.domain.ApexCoachIntelligence.buildSmartReminderCopy(
            checkpointId = 1003,
            trainedToday = true,
            todayFocusTitle = "Chest & Triceps",
            coachTierTitle = "Intermediate",
            targetProteinGrams = 160,
            consumedProteinGrams = 70,
            streakDays = 4
        )
        assertTrue(trainedWorkoutRem.title.contains("Session Banked"))
        assertTrue(trainedWorkoutRem.body.contains("90g protein"))

        val untrainedEveningRem = com.example.domain.ApexCoachIntelligence.buildSmartReminderCopy(
            checkpointId = 1004,
            trainedToday = false,
            todayFocusTitle = "Chest & Triceps",
            coachTierTitle = "Intermediate",
            targetProteinGrams = 160,
            consumedProteinGrams = 110,
            streakDays = 4
        )
        assertTrue(untrainedEveningRem.title.contains("Streak-Saver"))
    }

    @Test
    fun pass2_exerciseMediaRepository_parsesCatalogJsonAndMatchesMuscleAndEquipment() {
        assertEquals(
            "https://cdn.jsdelivr.net/gh/JahelCuadrado/ExerciseGymGifsDB@v1.1.0",
            com.example.data.media.ExerciseMediaRepository.BASE_URL
        )
        assertEquals(
            "/api/en/exercises.json",
            com.example.data.media.ExerciseMediaRepository.CATALOG_ENDPOINT
        )

        val sampleCatalogJson = """
            [
              {
                "id": "0025",
                "name": "barbell bench press",
                "target": "pectorals",
                "equipment": "barbell",
                "gifUrl": "/gifs/0025.gif"
              },
              {
                "id": "0289",
                "name": "dumbbell bench press",
                "target": "pectorals",
                "equipment": "dumbbell",
                "gifUrl": "/gifs/0289.gif"
              },
              {
                "id": "0662",
                "name": "push-up",
                "target": "pectorals",
                "equipment": "body weight",
                "gifUrl": "/gifs/0662.gif"
              }
            ]
        """.trimIndent()

        val parsed = com.example.data.media.ExerciseMediaRepository.parseCatalogJson(sampleCatalogJson)
        assertEquals(3, parsed.size)
        assertEquals(
            "https://cdn.jsdelivr.net/gh/JahelCuadrado/ExerciseGymGifsDB@v1.1.0/gifs/0025.gif",
            parsed.first().gifUrl
        )

        val matchedDb = com.example.data.media.ExerciseMediaRepository.matchFromCatalog(
            catalog = parsed,
            exerciseName = "Flat Dumbbell Bench Press",
            primaryMuscle = "Chest",
            equipmentHint = "Dumbbell"
        )
        assertEquals("0289", matchedDb?.id)

        val matchedHome = com.example.data.media.ExerciseMediaRepository.matchFromCatalog(
            catalog = parsed,
            exerciseName = "Standard Push-Ups",
            primaryMuscle = "Chest",
            equipmentHint = "Bodyweight"
        )
        assertEquals("0662", matchedHome?.id)
    }

    @Test
    fun pass2_strictGlobalEnvironmentIsolation_separatesGymAndHomeAcrossAllAppSurfaces() {
        val homeLivingRoomCovers = com.example.ui.components.WorkoutCoverResolver.HOME_LIVING_ROOM_DRAWABLES
        val commercialGymCovers = com.example.ui.components.WorkoutCoverResolver.COMMERCIAL_GYM_RACK_DRAWABLES
        val bannedGymEquipmentInHome = listOf("barbell", "cable", "machine", "smith", "ez-bar", "dumbbell", "kettlebell", "pec-deck", "pec deck", "pulldown")

        for (sex in com.example.domain.BiologicalSex.entries) {
            // 1. GYM Mode: Challenges, Workout Hub, Body Focus, Quick Filters, Popular Goals, Search, and Covers
            val gymChallenges = HomeWorkoutCatalog.challengesForEnvironment(
                sex = sex,
                environment = com.example.data.local.TrainingEnvironment.GYM
            )
            assertTrue(gymChallenges.isNotEmpty())
            assertTrue(
                "GYM challenges must exclude living-room/zero-equipment challenges: ${gymChallenges.map { it.id }}",
                gymChallenges.none { it.id in HomeWorkoutCatalog.HOME_EXCLUSIVE_WORKOUT_IDS }
            )
            gymChallenges.forEach { ch ->
                val cover = com.example.ui.components.WorkoutCoverResolver.coverForQuickWorkout(
                    ch,
                    sex,
                    com.example.data.local.TrainingEnvironment.GYM
                )
                assertFalse("Living-room cover leaked into GYM challenge ${ch.id}", cover in homeLivingRoomCovers)
            }

            com.example.domain.QuickFilterTag.entries.forEach { tag ->
                val filteredGym = com.example.domain.BodyFocusTierCatalog.filterWorkoutsByTag(
                    tag = tag,
                    environment = com.example.data.local.TrainingEnvironment.GYM,
                    sex = sex
                )
                assertTrue("GYM QuickFilter $tag must not be empty", filteredGym.isNotEmpty())
                assertTrue(
                    "GYM QuickFilter $tag leaked home-only workout: ${filteredGym.map { it.id }}",
                    filteredGym.none {
                        it.id in HomeWorkoutCatalog.HOME_EXCLUSIVE_WORKOUT_IDS ||
                            it.equipmentMode == com.example.domain.PackEquipmentMode.NO_EQUIPMENT_HOME
                    }
                )
            }

            // 2. HOME Mode: Strictly bodyweight / mat routines, 0 kg load, zero gym machines/cables/barbells, zero gym rack covers
            val homePool = HomeWorkoutCatalog.workoutsForEnvironment(
                sex = sex,
                environment = com.example.data.local.TrainingEnvironment.HOME
            )
            assertTrue(homePool.isNotEmpty())
            assertTrue(
                "HOME pool must exclude gym-exclusive packs: ${homePool.map { it.id }}",
                homePool.none { it.id in HomeWorkoutCatalog.GYM_EXCLUSIVE_WORKOUT_IDS }
            )
            homePool.forEach { pack ->
                pack.exercises.forEach { ex ->
                    assertEquals("HOME exercise '${ex.name}' in ${pack.id} must have 0f load", 0f, ex.defaultLoadKg, 0.001f)
                    val lower = ex.name.lowercase()
                    bannedGymEquipmentInHome.forEach { gear ->
                        assertFalse(
                            "Gym equipment '$gear' leaked into HOME workout '${pack.id}' exercise '${ex.name}'",
                            gear in lower
                        )
                    }
                }
                val cover = com.example.ui.components.WorkoutCoverResolver.coverForQuickWorkout(
                    pack,
                    sex,
                    com.example.data.local.TrainingEnvironment.HOME
                )
                assertFalse("Commercial gym rack cover leaked into HOME pack ${pack.id}", cover in commercialGymCovers)
            }

            assertFalse(
                com.example.ui.components.WorkoutCoverResolver.bannerForWorkoutHub(
                    sex,
                    com.example.data.local.TrainingEnvironment.HOME
                ) in commercialGymCovers
            )
            assertFalse(
                com.example.ui.components.WorkoutCoverResolver.bannerForWorkoutHub(
                    sex,
                    com.example.data.local.TrainingEnvironment.GYM
                ) in homeLivingRoomCovers
            )
        }
    }

    @Test
    fun pass4_streakBridgesMultiDayScheduledRestWeekendsAndBreaksOnMissedTrainingDay() {
        val restWeekend = setOf(6, 7) // Saturday (6) & Sunday (7)
        val thursday = java.time.LocalDate.of(2026, 11, 19)
        val friday = java.time.LocalDate.of(2026, 11, 20)
        val saturday = java.time.LocalDate.of(2026, 11, 21)
        val sunday = java.time.LocalDate.of(2026, 11, 22)
        val monday = java.time.LocalDate.of(2026, 11, 23)
        val tuesday = java.time.LocalDate.of(2026, 11, 24)

        val completed = setOf(thursday.toString(), friday.toString())

        // Saturday & Sunday (2-day rest window) and Monday morning before training MUST preserve streak = 2
        assertEquals(2, WeeklySchedulePlanner.computeStreakDays(completed, restWeekend, saturday))
        assertEquals(2, WeeklySchedulePlanner.computeStreakDays(completed, restWeekend, sunday))
        assertEquals(2, WeeklySchedulePlanner.computeStreakDays(completed, restWeekend, monday))

        // Completing Monday workout advances streak to 3
        val completedWithMon = completed + monday.toString()
        assertEquals(3, WeeklySchedulePlanner.computeStreakDays(completedWithMon, restWeekend, monday))

        // Missing Monday's scheduled workout breaks streak on Tuesday -> 0
        assertEquals(0, WeeklySchedulePlanner.computeStreakDays(completed, restWeekend, tuesday))
    }

    @Test
    fun pass4_dailyWaterTargetMl_roundsTo100MlAndClamps2000To4000() {
        assertEquals(2000, CalibrationCalculator.dailyWaterTargetMl(50f))   // 1750 -> clamped to 2000
        assertEquals(2200, CalibrationCalculator.dailyWaterTargetMl(64f))   // 2240 -> 2200
        assertEquals(2800, CalibrationCalculator.dailyWaterTargetMl(80f))   // 2800 -> 2800
        assertEquals(3000, CalibrationCalculator.dailyWaterTargetMl(85f))   // 2975 -> 3000
        assertEquals(4000, CalibrationCalculator.dailyWaterTargetMl(130f))  // 4550 -> clamped to 4000
    }

    @Test
    fun pass4_dynamicGifFuzzyMatching_enforcesEnvironmentIsolationAndHonestUnavailableFallbacks() {
        try {
            val catalogJson = """
                [
                  {
                    "id": "back/cable-bar-lateral-pulldown",
                    "name": "cable bar lateral pulldown",
                    "target": "lats",
                    "bodyPart": "back",
                    "equipment": "cable",
                    "gifUrl": "/back/cable-bar-lateral-pulldown.gif"
                  },
                  {
                    "id": "back/pull-up",
                    "name": "pull-up",
                    "target": "lats",
                    "bodyPart": "back",
                    "equipment": "body weight",
                    "gifUrl": "/back/pull-up.gif"
                  },
                  {
                    "id": "biceps/dumbbell-biceps-curl",
                    "name": "dumbbell biceps curl",
                    "target": "biceps",
                    "bodyPart": "upper arms",
                    "equipment": "dumbbell",
                    "gifUrl": "/biceps/dumbbell-biceps-curl.gif"
                  },
                  {
                    "id": "neck/side-push-neck-stretch",
                    "name": "side push neck stretch",
                    "target": "levator scapulae",
                    "bodyPart": "neck",
                    "equipment": "body weight",
                    "gifUrl": "/neck/side-push-neck-stretch.gif"
                  }
                ]
            """.trimIndent()
            val catalog = com.example.data.media.ExerciseMediaRepository.parseCatalogJson(catalogJson)

            // 1. HOME / Bodyweight pull-up NEVER matches cable pulldown
            val homePull = com.example.data.media.ExerciseMediaRepository.matchFromCatalog(
                catalog = catalog,
                exerciseName = "Typewriter Pull-Up",
                primaryMuscle = "Back",
                equipmentHint = "Home Bodyweight Bar"
            )
            assertEquals("back/pull-up", homePull?.id)

            // 2. HOME Backpack Curls NEVER match dumbbell curl hardware in dynamic catalog
            val homeBackpackCurl = com.example.data.media.ExerciseMediaRepository.matchFromCatalog(
                catalog = catalog,
                exerciseName = "Standing Backpack Curls",
                primaryMuscle = "Biceps",
                equipmentHint = "Home Bodyweight Loaded Backpack"
            )
            assertTrue("Home backpack curl must not resolve to gym dumbbell hardware", homeBackpackCurl == null)

            // 3. GYM Cable Pulldown resolves to cable hardware
            val gymPulldown = com.example.data.media.ExerciseMediaRepository.matchFromCatalog(
                catalog = catalog,
                exerciseName = "Wide-Grip Lat Pulldown",
                primaryMuscle = "Back",
                equipmentHint = "Gym Cable"
            )
            assertEquals("back/cable-bar-lateral-pulldown", gymPulldown?.id)

            // 4. Non-visual drills (Mewing, Vocal Humming, Sibilant Hiss, Kegel, unmapped Chin-Tuck) return blank gifUrl
            val nonVisualDrills = listOf(
                "Tongue-Roof Mewing Suction Hold",
                "Chest-Resonance Humming",
                "Sibilant Hiss Control",
                "Deep Pelvic Floor Kegel Squeeze",
                "Chin-Tuck Cervical Hold"
            )
            nonVisualDrills.forEach { drill ->
                val spec = com.example.data.media.ExerciseMediaRepository.resolveExerciseMedia(
                    exerciseName = drill,
                    primaryMuscle = "Posture",
                    equipmentHint = "Home Bodyweight"
                )
                assertEquals("Expected blank unavailable gifUrl for '$drill', got '${spec.gifUrl}'", "", spec.gifUrl)
            }

            // 5. Static fallback for Typewriter / Archer Pull-Up / Commando Pull-Up uses bodyweight pull-up (never cable pulldown)
            listOf("Typewriter Pull-Up", "Archer Pull-Up", "Commando Pull-Up").forEach { caliPull ->
                val spec = com.example.data.media.ExerciseMediaRepository.resolveExerciseMedia(
                    exerciseName = caliPull,
                    primaryMuscle = "Back",
                    equipmentHint = "Home Bodyweight"
                )
                assertFalse("Cable pulldown leaked into '$caliPull': ${spec.gifUrl}", "cable" in spec.gifUrl || "pulldown" in spec.gifUrl)
                assertEquals("body weight", spec.equipmentCategory)
            }
        } finally {
            com.example.data.media.ExerciseMediaRepository.clearCatalogCacheForTest()
        }
    }

    @Test
    fun performanceHotfix_cachesResolvedMediaInO1ByEnvironmentKey() {
        com.example.data.media.ExerciseMediaRepository.clearCatalogCacheForTest()
        try {
            val catalogJson = """
                [
                  {
                    "id": "chest/dumbbell-bench-press",
                    "name": "dumbbell bench press",
                    "target": "pectorals",
                    "bodyPart": "chest",
                    "equipment": "dumbbell",
                    "gifUrl": "/chest/dumbbell-bench-press.gif"
                  },
                  {
                    "id": "chest/push-up",
                    "name": "push-up",
                    "target": "pectorals",
                    "bodyPart": "chest",
                    "equipment": "body weight",
                    "gifUrl": "/chest/push-up.gif"
                  }
                ]
            """.trimIndent()
            // 1. Before catalog is loaded, resolveExerciseMedia returns lightweight fallback immediately without blocking
            val fallbackBeforeLoad = com.example.data.media.ExerciseMediaRepository.resolveExerciseMedia(
                exerciseName = "Dumbbell Bench Press",
                primaryMuscle = "Chest",
                environment = com.example.data.local.TrainingEnvironment.GYM
            )
            assertTrue(fallbackBeforeLoad.gifUrl.isNotBlank())

            // 2. Inject parsed catalog on JVM test thread and verify O(1) cache stores & returns identical instance per "${normalizedName}_${environment.name}"
            val parsed = com.example.data.media.ExerciseMediaRepository.parseCatalogJson(catalogJson)
            assertEquals(2, parsed.size)
            assertTrue(parsed.first().tokens.contains("dumbbell"))
            com.example.data.media.ExerciseMediaRepository.injectCatalogForTest(parsed)

            val dbGym1 = com.example.data.media.ExerciseMediaRepository.resolveExerciseMedia(
                exerciseName = "Dumbbell Bench Press",
                primaryMuscle = "Chest",
                environment = com.example.data.local.TrainingEnvironment.GYM
            )
            val dbGym2 = com.example.data.media.ExerciseMediaRepository.resolveExerciseMedia(
                exerciseName = "  dumbbell   bench-press ",
                primaryMuscle = "Chest",
                environment = com.example.data.local.TrainingEnvironment.GYM
            )
            org.junit.Assert.assertSame(
                "Expected O(1) resolvedMediaCache hit returning exact same catalog-matched instance",
                dbGym1,
                dbGym2
            )
            assertEquals("chest/dumbbell-bench-press", dbGym1.id)

            val homePush1 = com.example.data.media.ExerciseMediaRepository.resolveExerciseMedia(
                exerciseName = "Standard Push-Ups",
                primaryMuscle = "Chest",
                environment = com.example.data.local.TrainingEnvironment.HOME
            )
            assertEquals("chest/push-up", homePush1.id)

            val mewingFirst = com.example.data.media.ExerciseMediaRepository.resolveExerciseMedia(
                exerciseName = "Tongue-Roof Mewing Suction Hold",
                primaryMuscle = "Jawline",
                environment = com.example.data.local.TrainingEnvironment.HOME
            )
            val mewingSecond = com.example.data.media.ExerciseMediaRepository.resolveExerciseMedia(
                exerciseName = "  tongue-roof   mewing suction hold! ",
                primaryMuscle = "Jawline",
                environment = com.example.data.local.TrainingEnvironment.HOME
            )
            org.junit.Assert.assertSame(
                "Expected O(1) resolvedMediaCache hit returning exact same instance for normalized key + environment",
                mewingFirst,
                mewingSecond
            )
        } finally {
            com.example.data.media.ExerciseMediaRepository.clearCatalogCacheForTest()
        }
    }

    @Test
    fun pass5FoodCatalogAndGifCache_includesEastAfricanStaplesFourMealBlueprintsAndStrict50MbCap() {
        val byId = com.example.domain.FoodIntelligenceCatalog.FOOD_ENCYCLOPEDIA.associateBy { it.id }

        val requiredIds = listOf(
            "enc_dagaa_sardines",
            "enc_samaki_tilapia",
            "enc_canned_tuna_100",
            "enc_kuku_chicken",
            "enc_nyama_lean_beef",
            "enc_maini_beef_liver",
            "enc_mayai_2_boiled",
            "enc_whole_eggs",
            "enc_mtindi_fermented_milk",
            "enc_fresh_milk_maziwa",
            "enc_maharage_red_beans",
            "enc_dengu_lentils",
            "enc_mbaazi_pigeon_peas",
            "enc_chickpeas_njugu",
            "enc_soy_chunks",
            "enc_karanga_peanuts",
            "enc_small_ugali",
            "enc_steamed_wali_rice",
            "enc_viazi_vitamu_sweet_potato",
            "enc_mchicha_spinach"
        )

        requiredIds.forEach { id ->
            val item = byId[id]
            org.junit.Assert.assertNotNull("Missing required local/global food entry: $id", item)
            assertTrue("Expected positive calories on $id", item!!.caloriesKcal > 0)
            assertTrue("Expected valid photoGridIndex on $id", item.photoGridIndex in 0..2)
            assertTrue("Expected valid photoQuadrant on $id", item.photoQuadrant in 0..3)
        }

        assertEquals(28, byId.getValue("enc_dagaa_sardines").proteinGrams)
        assertEquals(170, byId.getValue("enc_dagaa_sardines").caloriesKcal)
        assertEquals(34, byId.getValue("enc_samaki_tilapia").proteinGrams)
        assertEquals(185, byId.getValue("enc_samaki_tilapia").caloriesKcal)
        assertEquals(15, byId.getValue("enc_maharage_red_beans").proteinGrams)
        assertEquals(18, byId.getValue("enc_dengu_lentils").proteinGrams)

        val localPlates = com.example.domain.FoodIntelligenceCatalog.blueprintsForStyle(
            com.example.domain.MealBlueprintStyle.EAST_AFRICA_LOCAL
        )
        val gymPlates = com.example.domain.FoodIntelligenceCatalog.blueprintsForStyle(
            com.example.domain.MealBlueprintStyle.STANDARD_GYM
        )
        assertEquals(4, localPlates.size)
        assertEquals(4, gymPlates.size)
        assertTrue(localPlates.sumOf { it.proteinGrams } >= 120)
        assertTrue(gymPlates.sumOf { it.proteinGrams } >= 130)

        assertEquals(50L * 1024L * 1024L, com.example.system.GifImageLoader.DISK_CACHE_MAX_BYTES)
        assertEquals(360, com.example.system.GifImageLoader.GIF_TARGET_SIZE_PX)
    }

    @Test
    fun pass5_stage3_experienceTerminology_gymLeakSealing_andAgeTierSync() {
        // 1. Unified ExperienceLevel labels: Beginner | Intermediate | Advanced (zero Amateur / Professional / Expert)
        val expectedLevels = listOf("Beginner", "Intermediate", "Advanced")
        assertEquals(expectedLevels, ExperienceLevel.entries.map { it.label })
        assertEquals(expectedLevels, ExperienceLevel.entries.map { it.challengeLabel })
        assertEquals(
            expectedLevels,
            ExperienceLevel.entries.map { com.example.domain.ApexCoachIntelligence.profileFor(it).tierTitle }
        )

        // 2. Age default 28 & AgeTier sync across 16..80
        assertEquals(28, com.example.domain.AgeTier.UNDER_30.representativeAge)
        assertEquals(28, com.example.data.local.CalibrationProfileState().age)
        assertEquals(com.example.domain.AgeTier.UNDER_30, com.example.domain.AgeTier.fromAge(16))
        assertEquals(com.example.domain.AgeTier.UNDER_30, com.example.domain.AgeTier.fromAge(28))
        assertEquals(com.example.domain.AgeTier.AGE_30_45, com.example.domain.AgeTier.fromAge(30))
        assertEquals(com.example.domain.AgeTier.AGE_30_45, com.example.domain.AgeTier.fromAge(45))
        assertEquals(com.example.domain.AgeTier.AGE_45_PLUS, com.example.domain.AgeTier.fromAge(46))
        assertEquals(com.example.domain.AgeTier.AGE_45_PLUS, com.example.domain.AgeTier.fromAge(80))

        // 3. Seal remaining Gym vs Home leaks: Calisthenics hidden in GYM across BodyFocus, Categories, Popular Goals, Search, Custom Library
        val gymTabs = com.example.domain.BodyFocusTierTab.tabsForEnvironment(com.example.data.local.TrainingEnvironment.GYM)
        val homeTabs = com.example.domain.BodyFocusTierTab.tabsForEnvironment(com.example.data.local.TrainingEnvironment.HOME)
        assertFalse(gymTabs.contains(com.example.domain.BodyFocusTierTab.CALISTHENICS))
        assertTrue(homeTabs.contains(com.example.domain.BodyFocusTierTab.CALISTHENICS))

        val customGymLibrary = com.example.domain.BodyFocusTierCatalog.buildCustomWorkoutLibrary(
            environment = com.example.data.local.TrainingEnvironment.GYM
        )
        assertTrue(customGymLibrary.none { it.muscleGroup == com.example.domain.MuscleGroupKey.CALISTHENICS })

        for (sex in com.example.domain.BiologicalSex.entries) {
            val gymCats = HomeWorkoutCatalog.categoriesForEnvironment(sex, com.example.data.local.TrainingEnvironment.GYM)
            val homeCats = HomeWorkoutCatalog.categoriesForEnvironment(sex, com.example.data.local.TrainingEnvironment.HOME)
            assertFalse(gymCats.contains(SpecialtyTrackCategory.CALISTHENICS))
            assertTrue(homeCats.contains(SpecialtyTrackCategory.CALISTHENICS))

            val gymWorkouts = HomeWorkoutCatalog.workoutsForEnvironment(sex, com.example.data.local.TrainingEnvironment.GYM)
            assertTrue(gymWorkouts.none { it.category == SpecialtyTrackCategory.CALISTHENICS })

            com.example.domain.PopularGoalTab.entries.forEach { goalTab ->
                val popGym = com.example.domain.BodyFocusTierCatalog.workoutsForPopularGoal(
                    goalTab = goalTab,
                    environment = com.example.data.local.TrainingEnvironment.GYM,
                    sex = sex
                )
                assertTrue(popGym.none { it.category == SpecialtyTrackCategory.CALISTHENICS })
            }

            val searchCaliGym = com.example.domain.BodyFocusTierCatalog.searchWorkouts(
                query = "calisthenics",
                environment = com.example.data.local.TrainingEnvironment.GYM,
                sex = sex
            )
            assertTrue(searchCaliGym.none { it.category == SpecialtyTrackCategory.CALISTHENICS })
        }

        // 4. Environment-matched 5-Min Finisher vs Home Habit Rescue
        val gymFinisher = HomeWorkoutCatalog.quickHabitFinisherForEnvironment(com.example.data.local.TrainingEnvironment.GYM)
        val homeRescue = HomeWorkoutCatalog.quickHabitFinisherForEnvironment(com.example.data.local.TrainingEnvironment.HOME)
        assertEquals("gym_5min_cable_core_finisher", gymFinisher.id)
        assertEquals(com.example.domain.PackEquipmentMode.FULL_GYM, gymFinisher.equipmentMode)
        assertEquals(HomeWorkoutCatalog.LOW_ENERGY_RESCUE_WORKOUT.id, homeRescue.id)
    }
}
