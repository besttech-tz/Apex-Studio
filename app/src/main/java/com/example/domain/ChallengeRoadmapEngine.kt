package com.example.domain

import com.example.data.local.TrainingEnvironment

data class ChallengeDayPlan(
    val dayNumber: Int,
    val weekNumber: Int,
    val dayTitle: String,
    val dayFocusSubtitle: String,
    val isRestRecoveryDay: Boolean,
    val isBenchmarkDay: Boolean,
    val benchmarkPrompt: String?,
    val estimatedMinutes: Int,
    val estimatedKcal: Int,
    val primaryMuscleGroup: MuscleGroupKey,
    val exercises: List<ApexCoachMovementSpec>
)

private data class DaySlotTemplate(
    val title: String,
    val focusSubtitle: String,
    val primaryGroup: MuscleGroupKey,
    val secondaryGroup: MuscleGroupKey? = null,
    val isRestDay: Boolean = false,
    val variationOffset: Int = 0
)

/**
 * Multi-Day Challenge Roadmap Engine:
 * Generates distinct, non-repeating day-by-day workouts for every 7-, 14-, 21-, and 28-day challenge,
 * strictly separating GYM (commercial equipment) vs HOME (zero-equipment bodyweight),
 * incorporating scheduled Rest / Active Recovery days, Day 1 Baseline, Final Day Benchmark,
 * Week 2-4 progressive overload, and sequential day unlocking.
 */
object ChallengeRoadmapEngine {

    fun isChallengeDayUnlocked(dayNumber: Int, completedDays: Set<Int>): Boolean {
        if (dayNumber <= 1) return true
        return (dayNumber - 1) in completedDays || dayNumber in completedDays
    }

    fun nextActionableDay(totalDays: Int, completedDays: Set<Int>): Int {
        val safeTotal = totalDays.coerceAtLeast(1)
        return (1..safeTotal).firstOrNull { it !in completedDays } ?: safeTotal
    }

    fun buildChallengeRoadmap(
        workout: QuickStrikeWorkout,
        environment: TrainingEnvironment,
        globalLevel: ExperienceLevel,
        isOverweightOrObese: Boolean = false,
        perMuscleOverrides: Map<String, ExperienceLevel> = emptyMap(),
        permanentSwaps: Map<String, String> = emptyMap()
    ): List<ChallengeDayPlan> {
        val totalDays = workout.resolvedChallengeDays.coerceAtLeast(1)
        if (totalDays <= 1) {
            val group = ExerciseResearchMatrix.inferMuscleGroup(workout.id + " " + workout.title, workout.subtitle + " " + workout.iconTag)
            val effLevel = ExerciseResearchMatrix.resolveEffectiveLevel(globalLevel, group, perMuscleOverrides)
            val adapted = ExerciseResearchMatrix.adaptPackForEnvironmentAndLevel(
                workout = workout,
                environment = environment,
                level = effLevel,
                isOverweightOrObese = isOverweightOrObese,
                permanentSwaps = permanentSwaps
            )
            return listOf(
                ChallengeDayPlan(
                    dayNumber = 1,
                    weekNumber = 1,
                    dayTitle = workout.title,
                    dayFocusSubtitle = workout.subtitle,
                    isRestRecoveryDay = false,
                    isBenchmarkDay = false,
                    benchmarkPrompt = null,
                    estimatedMinutes = workout.durationMinutes,
                    estimatedKcal = workout.caloriesKcal,
                    primaryMuscleGroup = group,
                    exercises = adapted
                )
            )
        }

        val archetype = resolveChallengeArchetype(workout)
        val caliStage = parseCalisthenicsStage(workout.id, workout.title)
        val weekCycle = buildWeeklyCycleTemplates(archetype, caliStage)

        return (1..totalDays).map { dayNum ->
            val weekNum = ((dayNum - 1) / 7) + 1
            val dayInWeek = ((dayNum - 1) % 7) // 0..6
            val isFirstDay = dayNum == 1
            val isFinalDay = dayNum == totalDays
            val baseTemplate = weekCycle[dayInWeek]

            // Ensure Final Day is ALWAYS an active Benchmark Test, never a rest day
            val isRest = if (isFinalDay) false else baseTemplate.isRestDay

            val resolvedGroup = if (isFinalDay) {
                archetype.defaultMuscleGroup
            } else {
                baseTemplate.primaryGroup
            }
            val effectiveLevel = ExerciseResearchMatrix.resolveEffectiveLevel(
                globalLevel = globalLevel,
                muscleGroup = resolvedGroup,
                perMuscleOverrides = perMuscleOverrides
            )

            // Apply progressive level bump for Calisthenics Stage 3/4 if user is still at default
            val stageAdjustedLevel = adjustLevelForCalisthenicsStage(effectiveLevel, caliStage)

            if (isRest) {
                val recoveryMoves = buildRestRecoveryMobilitySpecs(
                    workoutId = workout.id,
                    dayNum = dayNum,
                    focusGroup = archetype.defaultMuscleGroup
                )
                ChallengeDayPlan(
                    dayNumber = dayNum,
                    weekNumber = weekNum,
                    dayTitle = "Active Recovery & Mobility",
                    dayFocusSubtitle = "Scheduled muscle repair day — optional 8-min stretch or log rest to unlock Day ${dayNum + 1}.",
                    isRestRecoveryDay = true,
                    isBenchmarkDay = false,
                    benchmarkPrompt = null,
                    estimatedMinutes = 8,
                    estimatedKcal = 35,
                    primaryMuscleGroup = MuscleGroupKey.POSTURE_MOBILITY,
                    exercises = recoveryMoves
                )
            } else {
                val dayTitle = when {
                    isFirstDay -> "Baseline: ${baseTemplate.title}"
                    isFinalDay -> "Final Benchmark: ${archetype.benchmarkTitle}"
                    weekNum == 1 -> baseTemplate.title
                    weekNum == 2 -> "${baseTemplate.title} • Volume Build"
                    weekNum == 3 -> "${baseTemplate.title} • Density Push"
                    else -> "${baseTemplate.title} • Peak Output"
                }

                val dayFocus = when {
                    isFirstDay -> "Day 1 Baseline — lock clean form & set your starting numbers."
                    isFinalDay -> "Final Day Test — compare your form, stamina & reps against Day 1!"
                    else -> "${baseTemplate.focusSubtitle} (Week $weekNum progression)"
                }

                val benchmarkPrompt = when {
                    isFirstDay -> "DAY 1 BASELINE: Complete clean reps and remember how today felt — you'll re-test on Day $totalDays."
                    isFinalDay -> "FINAL BENCHMARK: Re-test your Day 1 foundation at peak strength and endurance."
                    else -> null
                }

                val exercises = assembleDistinctDayExercises(
                    workoutId = workout.id,
                    dayNum = dayNum,
                    weekNum = weekNum,
                    template = baseTemplate,
                    archetype = archetype,
                    caliStage = caliStage,
                    environment = environment,
                    level = stageAdjustedLevel,
                    isOverweightOrObese = isOverweightOrObese,
                    isFinalBenchmark = isFinalDay,
                    permanentSwaps = permanentSwaps
                )

                val estMins = (exercises.sumOf { it.totalSets } * 1.35f).toInt().coerceIn(12, 34)
                val estKcal = (estMins * if (archetype == ChallengeArchetype.FAT_LOSS) 10 else 8).coerceIn(95, 340)

                ChallengeDayPlan(
                    dayNumber = dayNum,
                    weekNumber = weekNum,
                    dayTitle = dayTitle,
                    dayFocusSubtitle = dayFocus,
                    isRestRecoveryDay = false,
                    isBenchmarkDay = isFirstDay || isFinalDay,
                    benchmarkPrompt = benchmarkPrompt,
                    estimatedMinutes = estMins,
                    estimatedKcal = estKcal,
                    primaryMuscleGroup = resolvedGroup,
                    exercises = exercises
                )
            }
        }
    }

    private enum class ChallengeArchetype(
        val defaultMuscleGroup: MuscleGroupKey,
        val benchmarkTitle: String
    ) {
        FAT_LOSS(MuscleGroupKey.FAT_BURN, "Full-Body Burnout Test"),
        CHEST_PUSH(MuscleGroupKey.CHEST, "Chest & Pressing Peak"),
        CALISTHENICS(MuscleGroupKey.CALISTHENICS, "Bodyweight Mastery Test"),
        GLUTES_CURVES(MuscleGroupKey.GLUTES, "Glute & Waist Sculpt Peak"),
        ABS_CORE(MuscleGroupKey.ABS_CORE, "Core & Waist Endurance Test"),
        BACK_PULL(MuscleGroupKey.BACK, "V-Taper Pulling Power"),
        ARMS_SHOULDERS(MuscleGroupKey.ARMS, "Arms & Shoulders Finisher"),
        LEGS_POWER(MuscleGroupKey.LEGS, "Lower-Body Strength Test"),
        POSTURE_MOBILITY(MuscleGroupKey.POSTURE_MOBILITY, "Posture & Alignment Check"),
        PELVIC_STAMINA(MuscleGroupKey.PELVIC_STAMINA, "Pelvic Control Benchmark"),
        ATHLETIC_STAMINA(MuscleGroupKey.ATHLETIC_STAMINA, "Peak Stamina & Conditioning Test"),
        FULL_BODY_STRENGTH(MuscleGroupKey.FULL_BODY, "Total-Body Transformation Test")
    }

    private fun resolveChallengeArchetype(workout: QuickStrikeWorkout): ChallengeArchetype {
        val idTitle = "${workout.id.lowercase()} ${workout.title.lowercase()}"
        val fullText = "$idTitle ${workout.subtitle.lowercase()} ${workout.iconTag.lowercase()}"
        return when {
            "calisthenics" in idTitle || "stage 1" in idTitle || "stage 2" in idTitle ||
                "stage 3" in idTitle || "stage 4" in idTitle || "planche" in idTitle ||
                "handstand" in idTitle || "muscle-up" in idTitle || "front lever" in idTitle ||
                "street-bar" in idTitle || "street-workout" in idTitle || "l-sit" in idTitle ->
                ChallengeArchetype.CALISTHENICS
            "kegel" in idTitle || "pelvic" in idTitle ->
                ChallengeArchetype.PELVIC_STAMINA
            "stamina" in idTitle || "endurance" in idTitle || "conditioning" in idTitle ->
                ChallengeArchetype.ATHLETIC_STAMINA
            "flexibility" in idTitle || "posture" in idTitle || "height" in idTitle ||
                "splits" in idTitle || "mobility" in idTitle ->
                ChallengeArchetype.POSTURE_MOBILITY
            "joint_balance" in idTitle || "knees" in idTitle || "leg" in idTitle ||
                "quad" in idTitle || "squat" in idTitle ->
                ChallengeArchetype.LEGS_POWER
            "toned_arms" in idTitle || "collarbone" in idTitle || "arm" in idTitle ||
                "bicep" in idTitle || "tricep" in idTitle || "shoulder" in idTitle ->
                ChallengeArchetype.ARMS_SHOULDERS
            "glute" in idTitle || "booty" in idTitle || "hourglass" in idTitle ||
                "hips_wider" in idTitle || "curves" in idTitle ->
                ChallengeArchetype.GLUTES_CURVES
            "core_waist" in idTitle || "flat_tummy" in idTitle || "corset" in idTitle ||
                "six-pack" in idTitle || "6-pack" in idTitle || "waist-tightening" in idTitle ||
                ("abs" in idTitle && "fat" !in idTitle) ->
                ChallengeArchetype.ABS_CORE
            "pushup_chest" in idTitle || "push-up" in idTitle || "chest" in idTitle || "pec" in idTitle ->
                ChallengeArchetype.CHEST_PUSH
            "pullup" in idTitle || "pull-up" in idTitle || "vtaper" in idTitle ||
                "v-taper" in idTitle || "back" in idTitle || "lat" in idTitle ->
                ChallengeArchetype.BACK_PULL
            "full_body" in idTitle || "full-body" in idTitle || "strength_power" in idTitle ||
                "recomp" in idTitle ->
                ChallengeArchetype.FULL_BODY_STRENGTH
            "fat" in idTitle || "shred" in idTitle || "burn" in idTitle || "bloat" in idTitle ||
                "slim" in idTitle || "home_lean" in idTitle ->
                ChallengeArchetype.FAT_LOSS
            // Fallback for custom challenges
            "kegel" in fullText -> ChallengeArchetype.PELVIC_STAMINA
            "stamina" in fullText -> ChallengeArchetype.ATHLETIC_STAMINA
            "glute" in fullText || "booty" in fullText -> ChallengeArchetype.GLUTES_CURVES
            "six-pack" in fullText || "abs" in fullText -> ChallengeArchetype.ABS_CORE
            "chest" in fullText || "push-up" in fullText -> ChallengeArchetype.CHEST_PUSH
            "back" in fullText || "pull-up" in fullText -> ChallengeArchetype.BACK_PULL
            "fat" in fullText || "burn" in fullText -> ChallengeArchetype.FAT_LOSS
            else -> ChallengeArchetype.FULL_BODY_STRENGTH
        }
    }

    private fun parseCalisthenicsStage(id: String, title: String): Int {
        val text = "${id.lowercase()} ${title.lowercase()}"
        return when {
            "stage_4" in text || "stage 4" in text || "planche" in text || "muscle-up" in text || "front lever" in text -> 4
            "stage_3" in text || "stage 3" in text || "handstand" in text || "l-sit" in text || "pistol" in text -> 3
            "stage_2" in text || "stage 2" in text -> 2
            "stage_1" in text || "stage 1" in text -> 1
            else -> 0
        }
    }

    private fun adjustLevelForCalisthenicsStage(base: ExperienceLevel, stage: Int): ExperienceLevel = when (stage) {
        1 -> base
        2 -> if (base == ExperienceLevel.NEW_BEGINNER) ExperienceLevel.BEGINNER_JOINT_SAFE else base
        3, 4 -> ExperienceLevel.INTERMEDIATE
        else -> base
    }

    private fun buildWeeklyCycleTemplates(
        archetype: ChallengeArchetype,
        caliStage: Int
    ): List<DaySlotTemplate> = when (archetype) {
        ChallengeArchetype.FAT_LOSS -> listOf(
            DaySlotTemplate("Full-Body Metabolic Ignite", "Large compound movers to spike calorie burn", MuscleGroupKey.FAT_BURN, MuscleGroupKey.FULL_BODY, false, 0),
            DaySlotTemplate("Lower-Body & Core Furnace", "Legs, glutes and deep waist tightening", MuscleGroupKey.FAT_BURN, MuscleGroupKey.LEGS, false, 1),
            DaySlotTemplate("Upper Push-Pull Density", "Metabolic upper-body & core calorie circuit", MuscleGroupKey.FAT_BURN, MuscleGroupKey.CHEST, false, 2),
            DaySlotTemplate("Active Recovery & Mobility", "Joint decompression and nervous system reset", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("Glute, Posterior & Waist", "Hip drive and metabolic waist tightening", MuscleGroupKey.FAT_BURN, MuscleGroupKey.GLUTES, false, 3),
            DaySlotTemplate("High-Output Conditioning", "Athletic stamina & fat-oxidation intervals", MuscleGroupKey.FAT_BURN, MuscleGroupKey.ATHLETIC_STAMINA, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Deep muscular recovery for next week", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )

        ChallengeArchetype.CHEST_PUSH -> listOf(
            DaySlotTemplate("Chest Primary Pressing", "Mid & upper chest strength mechanics", MuscleGroupKey.CHEST, MuscleGroupKey.SHOULDERS, false, 0),
            DaySlotTemplate("Push-Up & Tricep Lockout", "Chest endurance and crisp elbow lockout power", MuscleGroupKey.CHEST, MuscleGroupKey.ARMS, false, 1),
            DaySlotTemplate("Upper-Chest & Shoulder Drive", "Clavicular upper pec shelf and front delt stability", MuscleGroupKey.CHEST, MuscleGroupKey.SHOULDERS, false, 2),
            DaySlotTemplate("Shoulder Mobility & Rest", "Rotator cuff decompression and recovery", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("Inner-Chest Squeeze & Stretch", "Deep pec stretch, adduction and control", MuscleGroupKey.CHEST, MuscleGroupKey.ARMS, false, 3),
            DaySlotTemplate("Chest Volume & Core Brace", "High-tension pressing endurance & rigid core line", MuscleGroupKey.CHEST, MuscleGroupKey.ABS_CORE, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Tissue remodeling for chest hypertrophy", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )

        ChallengeArchetype.CALISTHENICS -> when (caliStage) {
            1 -> listOf(
                DaySlotTemplate("Push Mechanics & Scapula", "Clean bodyweight pressing lines and core alignment", MuscleGroupKey.CALISTHENICS, MuscleGroupKey.ABS_CORE, false, 0),
                DaySlotTemplate("Bar & Bodyweight Pull Control", "Hanging grip and horizontal bodyweight pull strength", MuscleGroupKey.CALISTHENICS, null, false, 1),
                DaySlotTemplate("Hollow Core & Single-Leg Base", "Hollow-body tension and athletic balance", MuscleGroupKey.CALISTHENICS, MuscleGroupKey.ABS_CORE, false, 2),
                DaySlotTemplate("Wrist, Shoulder & Hip Prep", "Joint prep essential for calisthenics progress", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
                DaySlotTemplate("Isometric Holds & Support", "Straight-arm support strength and full-body control", MuscleGroupKey.CALISTHENICS, null, false, 3),
                DaySlotTemplate("Calisthenics Flow Circuit", "Smooth bodyweight endurance and coordination", MuscleGroupKey.CALISTHENICS, MuscleGroupKey.ABS_CORE, false, 4),
                DaySlotTemplate("Scheduled Rest & Reset", "Tendon recovery for stronger Stage 2 transition", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
            )
            2 -> listOf(
                DaySlotTemplate("Stage 2 Push & Dip Power", "Deep bodyweight pressing, dips and lockout", MuscleGroupKey.CALISTHENICS, null, false, 0),
                DaySlotTemplate("Stage 2 Bar Pull & Control", "Inverted rows, dead hangs and bodyweight pulling", MuscleGroupKey.CALISTHENICS, MuscleGroupKey.ABS_CORE, false, 1),
                DaySlotTemplate("Handstand Prep & Compression", "Wall inversion balance plus core compression", MuscleGroupKey.CALISTHENICS, null, false, 2),
                DaySlotTemplate("Tendon & Mobility Reset", "Active wrist, elbow and thoracic recovery", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
                DaySlotTemplate("Pike Press & Straight-Arm Core", "Overhead strength prep for handstand & L-sit", MuscleGroupKey.CALISTHENICS, MuscleGroupKey.ABS_CORE, false, 3),
                DaySlotTemplate("Full-Body Calisthenics Density", "High-tension compound bodyweight control", MuscleGroupKey.CALISTHENICS, null, false, 4),
                DaySlotTemplate("Scheduled Rest & Reset", "CNS and joint recovery before next week", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
            )
            else -> listOf(
                DaySlotTemplate("Skill Push: Handstand & Planche", "Advanced overhead & straight-arm pressing strength", MuscleGroupKey.CALISTHENICS, null, false, 0),
                DaySlotTemplate("Skill Pull: Lever & Explosive Bar", "Front lever tension and explosive bar pull mechanics", MuscleGroupKey.CALISTHENICS, MuscleGroupKey.ABS_CORE, false, 1),
                DaySlotTemplate("Core Compression & L-Sit Power", "Strict hanging/floor L-sit and dragon-core tension", MuscleGroupKey.CALISTHENICS, MuscleGroupKey.ABS_CORE, false, 2),
                DaySlotTemplate("Joint & Tendon Recovery", "Wrist, rotator-cuff and hamstring decompression", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
                DaySlotTemplate("Pseudo-Planche & Balance Mastery", "Protracted straight-arm lean & single-leg control", MuscleGroupKey.CALISTHENICS, null, false, 3),
                DaySlotTemplate("Elite Street-Workout Flow", "Explosive bodyweight strength-endurance sets", MuscleGroupKey.CALISTHENICS, MuscleGroupKey.ABS_CORE, false, 4),
                DaySlotTemplate("Scheduled Rest & Reset", "Full tendon & nervous system restoration", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
            )
        }

        ChallengeArchetype.GLUTES_CURVES -> listOf(
            DaySlotTemplate("Glute Thrust & Hip Hinge", "Heavy glute maximus activation and lift", MuscleGroupKey.GLUTES, MuscleGroupKey.LEGS, false, 0),
            DaySlotTemplate("Outer Hip Curve & Waist Cinch", "Side-glute roundness paired with tight waist core", MuscleGroupKey.GLUTES, MuscleGroupKey.ABS_CORE, false, 1),
            DaySlotTemplate("Upper Glute Shelf & Unilateral", "Upper-shelf kickbacks and single-leg control", MuscleGroupKey.GLUTES, MuscleGroupKey.LEGS, false, 2),
            DaySlotTemplate("Hip Opener & Recovery", "Deep hip-flexor and glute stretch reset", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("Glute Volume & Hamstring Tie-In", "High-tension glute-hamstring sculpt session", MuscleGroupKey.GLUTES, MuscleGroupKey.LEGS, false, 3),
            DaySlotTemplate("Hourglass Glute & Waist Sculpt", "Lifted booty endurance + cinched midsection", MuscleGroupKey.GLUTES, MuscleGroupKey.ABS_CORE, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Rebuild stronger glute fibers overnight", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )

        ChallengeArchetype.ABS_CORE -> listOf(
            DaySlotTemplate("Lower Abs & Pelvic Curl", "Deep lower-ab engagement without neck strain", MuscleGroupKey.ABS_CORE, null, false, 0),
            DaySlotTemplate("Obliques & Waist Tapering", "Anti-rotation planks and tight side-waist lines", MuscleGroupKey.ABS_CORE, null, false, 1),
            DaySlotTemplate("Core & Belly-Fat Burn", "High-density abdominal control + cardio pulse", MuscleGroupKey.ABS_CORE, MuscleGroupKey.FAT_BURN, false, 2),
            DaySlotTemplate("Spine Decompression & Rest", "Core recovery and deep diaphragmatic breathing", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("Upper Six-Pack & Vacuum Lock", "Crisp rib-to-pelvis crunches & transverse cinch", MuscleGroupKey.ABS_CORE, null, false, 3),
            DaySlotTemplate("Athletic Core Endurance", "Sustained core bracing and lower-tummy stamina", MuscleGroupKey.ABS_CORE, null, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Abdominal recovery for sharper weekly control", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )

        ChallengeArchetype.BACK_PULL -> listOf(
            DaySlotTemplate("Lat Width & Vertical Pull", "Wide upper-back sweep and clean pulling lines", MuscleGroupKey.BACK, MuscleGroupKey.ARMS, false, 0),
            DaySlotTemplate("Mid-Back Thickness & Rear Delts", "Rowing power and sculpted rear shoulders", MuscleGroupKey.BACK, MuscleGroupKey.SHOULDERS, false, 1),
            DaySlotTemplate("Dead-Hang Grip & Scapular Pull", "Grip endurance and active shoulder-blade control", MuscleGroupKey.BACK, MuscleGroupKey.CALISTHENICS, false, 2),
            DaySlotTemplate("Thoracic & Lat Mobility", "Lat lengthening and posture decompression", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("V-Taper Pull + Bicep Density", "Superset back angles with strict arm control", MuscleGroupKey.BACK, MuscleGroupKey.ARMS, false, 3),
            DaySlotTemplate("High-Volume Pulling Stamina", "Sustained upper-back posture and pulling endurance", MuscleGroupKey.BACK, MuscleGroupKey.POSTURE_MOBILITY, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Grip and lat tissue repair", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )

        ChallengeArchetype.ARMS_SHOULDERS -> listOf(
            DaySlotTemplate("Biceps Peak & Triceps Tone", "Balanced front-and-back arm sculpting", MuscleGroupKey.ARMS, MuscleGroupKey.SHOULDERS, false, 0),
            DaySlotTemplate("3D Shoulder Caps & Collarbone", "Sleek lateral width and clean overhead control", MuscleGroupKey.SHOULDERS, MuscleGroupKey.ARMS, false, 1),
            DaySlotTemplate("Triceps Tighten & Swan Posture", "Firm back-of-arms and open upper-back alignment", MuscleGroupKey.ARMS, MuscleGroupKey.POSTURE_MOBILITY, false, 2),
            DaySlotTemplate("Elbow & Shoulder Recovery", "Joint prep and mobility reset", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("Sculpted Delts & Forearm Line", "High-rep shoulder caps and crisp arm endurance", MuscleGroupKey.SHOULDERS, MuscleGroupKey.ARMS, false, 3),
            DaySlotTemplate("Arms & Shoulders Density Finish", "Complete upper-arm and collarbone definition", MuscleGroupKey.ARMS, MuscleGroupKey.SHOULDERS, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Full recovery for arm & shoulder tone", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )

        ChallengeArchetype.LEGS_POWER -> listOf(
            DaySlotTemplate("Quad Strength & Knee Tracking", "Controlled squat mechanics and knee stability", MuscleGroupKey.LEGS, MuscleGroupKey.GLUTES, false, 0),
            DaySlotTemplate("Glute Drive & Hamstring Armor", "Hip-hinge support protecting knees and hips", MuscleGroupKey.GLUTES, MuscleGroupKey.LEGS, false, 1),
            DaySlotTemplate("Single-Leg Balance & Ankles", "Unilateral leg control, calves and joint stability", MuscleGroupKey.LEGS, MuscleGroupKey.GLUTES, false, 2),
            DaySlotTemplate("Hip & Ankle Mobility Rest", "Deep lower-body stretch and recovery", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("Split-Stance & Outer-Hip Control", "Eliminate left-right imbalances and knee valgus", MuscleGroupKey.GLUTES, MuscleGroupKey.LEGS, false, 3),
            DaySlotTemplate("Lower-Body Stamina & Calves", "High-rep leg endurance and Achilles spring", MuscleGroupKey.LEGS, MuscleGroupKey.GLUTES, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Deep lower-body muscle restoration", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )

        ChallengeArchetype.POSTURE_MOBILITY -> listOf(
            DaySlotTemplate("Spine Decompression & Chest Open", "Reverse desk slouch and open anterior chain", MuscleGroupKey.POSTURE_MOBILITY, null, false, 0),
            DaySlotTemplate("Upper-Back & Neck Alignment", "Strengthen mid-traps, scapula and tall neck line", MuscleGroupKey.POSTURE_MOBILITY, null, false, 1),
            DaySlotTemplate("Deep Hip Flexor & Split Mobility", "Unlock tight sitting hips and hamstring length", MuscleGroupKey.POSTURE_MOBILITY, null, false, 2),
            DaySlotTemplate("Deep Breathing & Gentle Reset", "Nervous system recovery and full-body stretch", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("Thoracic Extension & Tall Frame", "Decompress vertebrae and lock upright posture", MuscleGroupKey.POSTURE_MOBILITY, null, false, 3),
            DaySlotTemplate("Full-Body Flexibility Flow", "Head-to-toe joint range and alignment polish", MuscleGroupKey.POSTURE_MOBILITY, null, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Integration and restorative recovery", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )

        ChallengeArchetype.PELVIC_STAMINA -> listOf(
            DaySlotTemplate("Pelvic Floor Control & Breath", "Mind-muscle activation and controlled holds", MuscleGroupKey.PELVIC_STAMINA, MuscleGroupKey.ABS_CORE, false, 0),
            DaySlotTemplate("Pelvic-Glute Synergy & Blood Flow", "Hip bridge synergy supporting deep pelvic tone", MuscleGroupKey.PELVIC_STAMINA, MuscleGroupKey.GLUTES, false, 1),
            DaySlotTemplate("Deep Core & Diaphragm Sync", "Breathing cadence under steady pelvic-core control", MuscleGroupKey.PELVIC_STAMINA, MuscleGroupKey.ABS_CORE, false, 2),
            DaySlotTemplate("Relaxation & Pelvic Release", "Down-training tension for balanced pelvic tone", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("Endurance Holds & Pulse Rhythm", "Longer isometric control and crisp full release", MuscleGroupKey.PELVIC_STAMINA, MuscleGroupKey.GLUTES, false, 3),
            DaySlotTemplate("Pelvic Stability & Posture", "Hip alignment and controlled deep core support", MuscleGroupKey.PELVIC_STAMINA, MuscleGroupKey.ABS_CORE, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Complete pelvic and nervous system recovery", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )

        ChallengeArchetype.ATHLETIC_STAMINA -> listOf(
            DaySlotTemplate("Full-Body PHA Stamina Engine", "Peripheral Heart Action circuit shunting blood lower-to-upper", MuscleGroupKey.ATHLETIC_STAMINA, MuscleGroupKey.FULL_BODY, false, 0),
            DaySlotTemplate("Lower-Body Stride & Lung Capacity", "Continuous leg endurance and oxygen uptake", MuscleGroupKey.ATHLETIC_STAMINA, MuscleGroupKey.LEGS, false, 1),
            DaySlotTemplate("Upper Push-Pull Work Capacity", "Sustained upper-body and cardio work capacity", MuscleGroupKey.ATHLETIC_STAMINA, MuscleGroupKey.BACK, false, 2),
            DaySlotTemplate("Active Recovery & Mobility", "Joint decompression and aerobic parasympathetic reset", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("Metabolic Density Conditioning", "High-output multi-joint muscular endurance", MuscleGroupKey.ATHLETIC_STAMINA, MuscleGroupKey.FAT_BURN, false, 3),
            DaySlotTemplate("Athletic Core & Pace Control", "Breathing control under sustained full-body fatigue", MuscleGroupKey.ATHLETIC_STAMINA, MuscleGroupKey.ABS_CORE, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Mitochondrial and muscular recovery before next week", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )

        ChallengeArchetype.FULL_BODY_STRENGTH -> listOf(
            DaySlotTemplate("Full-Body Compound Foundations", "Balanced lower drive, upper press & upper pull", MuscleGroupKey.FULL_BODY, MuscleGroupKey.ABS_CORE, false, 0),
            DaySlotTemplate("Upper Push-Pull Strength", "Chest pressing paired with lat & mid-back rows", MuscleGroupKey.CHEST, MuscleGroupKey.BACK, false, 1),
            DaySlotTemplate("Lower-Body Squat & Posterior", "Quads, glutes and hamstrings power foundation", MuscleGroupKey.LEGS, MuscleGroupKey.GLUTES, false, 2),
            DaySlotTemplate("Active Recovery & Mobility", "Joint care and muscular supercompensation", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0),
            DaySlotTemplate("Total-Body Strength Density", "Multi-joint compound overload + core lock", MuscleGroupKey.FULL_BODY, MuscleGroupKey.SHOULDERS, false, 3),
            DaySlotTemplate("Athletic Hybrid & Conditioning", "Full-body work capacity and muscular definition", MuscleGroupKey.FULL_BODY, MuscleGroupKey.FAT_BURN, false, 4),
            DaySlotTemplate("Scheduled Rest & Reset", "Restorative recovery before next week", MuscleGroupKey.POSTURE_MOBILITY, null, true, 0)
        )
    }

    private fun assembleDistinctDayExercises(
        workoutId: String,
        dayNum: Int,
        weekNum: Int,
        template: DaySlotTemplate,
        archetype: ChallengeArchetype,
        caliStage: Int,
        environment: TrainingEnvironment,
        level: ExperienceLevel,
        isOverweightOrObese: Boolean,
        isFinalBenchmark: Boolean,
        permanentSwaps: Map<String, String>
    ): List<ApexCoachMovementSpec> {
        // Calisthenics challenges stay strictly bodyweight/bar-based even when the user's global toggle is GYM
        val effectiveEnv = if (archetype == ChallengeArchetype.CALISTHENICS) {
            TrainingEnvironment.HOME
        } else {
            environment
        }
        val primaryPool = ExerciseResearchMatrix.getTieredMainMoves(
            group = template.primaryGroup,
            environment = effectiveEnv,
            level = level,
            isOverweightOrObese = isOverweightOrObese
        )
        val secondaryPool = template.secondaryGroup?.let {
            ExerciseResearchMatrix.getTieredMainMoves(
                group = it,
                environment = effectiveEnv,
                level = level,
                isOverweightOrObese = isOverweightOrObese
            )
        }.orEmpty()

        // Adjacent tier pool of the SAME primary group for authentic goal-matched day variation
        val altLevel = when (level) {
            ExperienceLevel.NEW_BEGINNER -> ExperienceLevel.BEGINNER_JOINT_SAFE
            ExperienceLevel.BEGINNER_JOINT_SAFE -> if (weekNum >= 3) ExperienceLevel.INTERMEDIATE else ExperienceLevel.NEW_BEGINNER
            ExperienceLevel.INTERMEDIATE -> ExperienceLevel.BEGINNER_JOINT_SAFE
        }
        val variationPool = ExerciseResearchMatrix.getTieredMainMoves(
            group = template.primaryGroup,
            environment = effectiveEnv,
            level = altLevel,
            isOverweightOrObese = isOverweightOrObese
        )

        val rotationShift = (weekNum - 1) + template.variationOffset + caliStage
        val rotatedPrimary = rotateList(primaryPool, rotationShift)
        val rotatedSecondary = rotateList(secondaryPool, rotationShift + 1)
        val rotatedVariation = rotateList(variationPool, rotationShift + 2)

        val pickedMain = mutableListOf<ResearchedMove>()
        val usedNames = mutableSetOf<String>()
        val usedGifs = mutableSetOf<String>()

        fun tryAdd(move: ResearchedMove): Boolean {
            val norm = ExerciseResearchMatrix.normalizeSwapKey(move.name)
            val gif = com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(move.name, move.animationType)
            if (norm in usedNames || gif in usedGifs) return false
            usedNames += norm
            usedGifs += gif
            pickedMain += move
            return true
        }

        val warmup = ExerciseResearchMatrix.buildWarmupSpec(template.primaryGroup, environment, isOverweightOrObese)
        val warmupGif = com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(warmup.name, warmup.animationType)
        usedNames += ExerciseResearchMatrix.normalizeSwapKey(warmup.name)
        usedGifs += warmupGif

        // Keep 4/5 or 5/5 main moves strictly in the challenge's primary group before adding at most 1 synergist
        val targetMainMoves = 5
        val useVariationMix = (weekNum >= 2 || template.variationOffset % 2 == 1) && !isFinalBenchmark
        if (useVariationMix) {
            rotatedPrimary.take(3).forEach { tryAdd(it) }
            rotatedVariation.firstOrNull { tryAdd(it) }
            rotatedPrimary.forEach { if (pickedMain.size < 4) tryAdd(it) }
        } else {
            rotatedPrimary.take(4).forEach { tryAdd(it) }
        }
        if (template.secondaryGroup == null) {
            rotatedVariation.forEach {
                if (pickedMain.size < targetMainMoves) tryAdd(it)
            }
        }
        if (pickedMain.size < targetMainMoves) {
            rotatedSecondary.firstOrNull { tryAdd(it) }
        }
        rotatedVariation.forEach {
            if (pickedMain.size < targetMainMoves) tryAdd(it)
        }
        rotatedSecondary.forEach {
            if (pickedMain.size < targetMainMoves) tryAdd(it)
        }
        if (pickedMain.size < targetMainMoves) {
            val synergistGroup = when (template.primaryGroup) {
                MuscleGroupKey.CHEST -> MuscleGroupKey.SHOULDERS
                MuscleGroupKey.BACK -> MuscleGroupKey.ARMS
                MuscleGroupKey.SHOULDERS -> MuscleGroupKey.CHEST
                MuscleGroupKey.ARMS -> MuscleGroupKey.SHOULDERS
                MuscleGroupKey.LEGS -> MuscleGroupKey.GLUTES
                MuscleGroupKey.GLUTES -> MuscleGroupKey.LEGS
                MuscleGroupKey.ATHLETIC_STAMINA -> MuscleGroupKey.FAT_BURN
                MuscleGroupKey.CALISTHENICS -> MuscleGroupKey.SHOULDERS
                MuscleGroupKey.ABS_CORE -> MuscleGroupKey.FAT_BURN
                else -> MuscleGroupKey.FULL_BODY
            }
            val synergistPool = ExerciseResearchMatrix.getTieredMainMoves(
                group = synergistGroup,
                environment = effectiveEnv,
                level = level,
                isOverweightOrObese = isOverweightOrObese
            )
            synergistPool.forEach { if (pickedMain.size < targetMainMoves) tryAdd(it) }
        }
        if (pickedMain.size < targetMainMoves) {
            val fullBodyPool = ExerciseResearchMatrix.getTieredMainMoves(
                group = MuscleGroupKey.FULL_BODY,
                environment = effectiveEnv,
                level = level,
                isOverweightOrObese = isOverweightOrObese
            )
            fullBodyPool.forEach { if (pickedMain.size < targetMainMoves) tryAdd(it) }
        }

        // Progressive overload scaling across Weeks 1..4 (and Final Benchmark peak)
        val extraSets = when {
            isFinalBenchmark -> 1
            weekNum >= 3 -> 1
            else -> 0
        }
        val repBump = when {
            isFinalBenchmark -> 2
            weekNum == 2 -> 1
            weekNum == 3 -> 2
            weekNum >= 4 -> 3
            else -> 0
        }
        val loadScale = when {
            isFinalBenchmark -> 1.12f
            weekNum == 2 -> 1.05f
            weekNum == 3 -> 1.08f
            weekNum >= 4 -> 1.12f
            else -> 1.0f
        }

        val cooldown = ExerciseResearchMatrix.buildCooldownSpec(template.primaryGroup, stationOrder = pickedMain.size + 2)
        val cooldownGif = com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(cooldown.name, cooldown.animationType)
        usedNames += ExerciseResearchMatrix.normalizeSwapKey(cooldown.name)
        usedGifs += cooldownGif

        val secondaryCooldownCandidates = listOf(
            ApexCoachMovementSpec(
                id = "${workoutId}_d${dayNum}_cd2",
                stationOrder = pickedMain.size + 3,
                name = "Runner's Hip Flexor Lunge Stretch",
                stationBadge = "STRETCH 2",
                targetMusclePill = "Hips & Lower Back Release",
                setsAndRepsLabel = "1 Set × 40s Hold",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = "Sink gently forward and breathe out slowly to release tight hip flexors.",
                animationType = ExerciseAnimationType.FORWARD_LUNGES
            ),
            ApexCoachMovementSpec(
                id = "${workoutId}_d${dayNum}_cd2",
                stationOrder = pickedMain.size + 3,
                name = "Overhead Shoulder & Tricep Stretch",
                stationBadge = "STRETCH 2",
                targetMusclePill = "Shoulders & Triceps Release",
                setsAndRepsLabel = "1 Set × 40s Hold",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = "Lengthen arms calmly overhead with relaxed ribs and nasal exhales.",
                animationType = ExerciseAnimationType.PIKE_SHOULDER_PRESS
            ),
            ApexCoachMovementSpec(
                id = "${workoutId}_d${dayNum}_cd2",
                stationOrder = pickedMain.size + 3,
                name = "Cobra Abdominal Stretch",
                stationBadge = "STRETCH 2",
                targetMusclePill = "Core & Spine Decompression",
                setsAndRepsLabel = "1 Set × 40s Hold",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = "Lift chest smoothly while keeping shoulders down away from your ears.",
                animationType = ExerciseAnimationType.COBRA_STRETCH
            )
        )
        val extraCooldown = secondaryCooldownCandidates.firstOrNull { cand ->
            val n = ExerciseResearchMatrix.normalizeSwapKey(cand.name)
            val g = com.example.system.ExerciseAnimationMediaResolver.resolveStaticGifUrl(cand.name, cand.animationType)
            n !in usedNames && g !in usedGifs
        }

        val finalSpecs = buildList {
            add(warmup.copy(id = "${workoutId}_d${dayNum}_wu", stationOrder = 1))
            pickedMain.forEachIndexed { idx, move ->
                val progressedReps = scaleRepsOrTime(move.repsOrTime, move.isTimedSeconds, repBump)
                val progressedSets = (move.sets + extraSets).coerceIn(2, 5)
                val unitLabel = if (move.isTimedSeconds || progressedReps.endsWith("s", ignoreCase = true)) "Hold" else "Reps"
                val progressedLoad = if (environment == TrainingEnvironment.HOME || move.defaultLoadKg <= 0f) {
                    0f
                } else {
                    (((move.defaultLoadKg * loadScale) / 2f).toInt() * 2f).coerceAtLeast(move.defaultLoadKg)
                }
                val baseSpec = ApexCoachMovementSpec(
                    id = "${workoutId}_d${dayNum}_${environment.id.lowercase()}_m${idx + 1}",
                    stationOrder = idx + 2,
                    name = move.name,
                    stationBadge = if (isFinalBenchmark) "TEST ${idx + 1}" else "MAIN ${idx + 1}",
                    targetMusclePill = move.targetMuscle,
                    setsAndRepsLabel = "$progressedSets Sets × $progressedReps $unitLabel",
                    totalSets = progressedSets,
                    defaultLoadKg = progressedLoad,
                    formCueSummary = move.formCue,
                    animationType = move.animationType
                )
                add(
                    ExerciseResearchMatrix.applyPermanentSwapToSpec(
                        spec = baseSpec,
                        environment = environment,
                        level = level,
                        permanentSwaps = permanentSwaps
                    )
                )
            }
            add(cooldown.copy(id = "${workoutId}_d${dayNum}_cd", stationOrder = pickedMain.size + 2))
            if (extraCooldown != null) {
                add(extraCooldown.copy(stationOrder = pickedMain.size + 3))
            }
        }

        return ExerciseResearchMatrix.deduplicateSpecGifs(finalSpecs)
    }

    private fun buildRestRecoveryMobilitySpecs(
        workoutId: String,
        dayNum: Int,
        focusGroup: MuscleGroupKey
    ): List<ApexCoachMovementSpec> {
        val raw = listOf(
            ApexCoachMovementSpec(
                id = "${workoutId}_d${dayNum}_rec_1",
                stationOrder = 1,
                name = "Cat-Cow Spine Wave",
                stationBadge = "MOBILITY 1",
                targetMusclePill = "Spine & Posture Release",
                setsAndRepsLabel = "2 Sets × 45s Flow",
                totalSets = 2,
                defaultLoadKg = 0f,
                formCueSummary = "Inhale arching smoothly, exhale rounding slowly to nourish spinal discs.",
                animationType = ExerciseAnimationType.COBRA_STRETCH
            ),
            ApexCoachMovementSpec(
                id = "${workoutId}_d${dayNum}_rec_2",
                stationOrder = 2,
                name = "Runner's Hip Flexor Lunge Stretch",
                stationBadge = "MOBILITY 2",
                targetMusclePill = "Hips & Pelvis Release",
                setsAndRepsLabel = "2 Sets × 45s Hold",
                totalSets = 2,
                defaultLoadKg = 0f,
                formCueSummary = "Gently sink hips forward and breathe deeply — unlocks tight lower back.",
                animationType = ExerciseAnimationType.FORWARD_LUNGES
            ),
            ApexCoachMovementSpec(
                id = "${workoutId}_d${dayNum}_rec_3",
                stationOrder = 3,
                name = if (focusGroup in setOf(MuscleGroupKey.CHEST, MuscleGroupKey.SHOULDERS, MuscleGroupKey.ARMS, MuscleGroupKey.CALISTHENICS)) {
                    "Overhead Shoulder & Tricep Stretch"
                } else {
                    "Kneeling Lat Lengthening Stretch"
                },
                stationBadge = "MOBILITY 3",
                targetMusclePill = "Recovery & Flexibility",
                setsAndRepsLabel = "2 Sets × 45s Hold",
                totalSets = 2,
                defaultLoadKg = 0f,
                formCueSummary = "Hold gentle, pain-free tension with slow 4-second nasal exhales.",
                animationType = ExerciseAnimationType.COBRA_STRETCH
            ),
            ApexCoachMovementSpec(
                id = "${workoutId}_d${dayNum}_rec_4",
                stationOrder = 4,
                name = "Box-Breath Forearm Plank Reset",
                stationBadge = "BREATHWORK",
                targetMusclePill = "Diaphragm & Nervous System Reset",
                setsAndRepsLabel = "2 Sets × 30s Hold",
                totalSets = 2,
                defaultLoadKg = 0f,
                formCueSummary = "Slow exhales lower cortisol so muscles rebuild faster for tomorrow.",
                animationType = ExerciseAnimationType.PLANK_HOLD
            )
        )
        return ExerciseResearchMatrix.deduplicateSpecGifs(raw)
    }

    private fun <T> rotateList(list: List<T>, offset: Int): List<T> {
        if (list.size <= 1) return list
        val shift = ((offset % list.size) + list.size) % list.size
        return list.drop(shift) + list.take(shift)
    }

    internal fun scaleRepsOrTime(raw: String, isTimed: Boolean, bump: Int): String {
        val trimmed = raw.trim()
        if (bump <= 0) return trimmed

        // Handle MM:SS timer strings (e.g. "00:45" or "01:00")
        val mmssMatch = Regex("^(\\d{1,2}):(\\d{2})$").find(trimmed)
        if (mmssMatch != null) {
            val mins = mmssMatch.groupValues[1].toIntOrNull() ?: 0
            val secs = mmssMatch.groupValues[2].toIntOrNull() ?: 0
            val totalSec = ((mins * 60) + secs + bump * 5).coerceAtMost(90)
            return "${totalSec}s"
        }

        // Extract individual numeric tokens rather than concatenating all digits (fixes "10–12" -> "1012" bug)
        val numbers = Regex("\\d+").findAll(trimmed).mapNotNull { it.value.toIntOrNull() }.toList()
        if (numbers.isEmpty()) return trimmed

        val baseValue = numbers.last()
        return if (isTimed || trimmed.endsWith("s", ignoreCase = true)) {
            "${(baseValue + bump * 5).coerceAtMost(90)}s"
        } else {
            "${(baseValue + bump).coerceAtMost(25)}"
        }
    }
}
