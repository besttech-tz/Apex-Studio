package com.example.domain

import com.example.data.local.TrainingEnvironment
import com.example.system.ExerciseAnimationMediaResolver

enum class MuscleGroupKey(val id: String, val displayLabel: String) {
    CHEST("CHEST", "Chest"),
    BACK("BACK", "Back & Lats"),
    SHOULDERS("SHOULDERS", "Shoulders"),
    ARMS("ARMS", "Arms"),
    LEGS("LEGS", "Legs & Quads"),
    GLUTES("GLUTES", "Glutes & Hips"),
    ABS_CORE("ABS_CORE", "Abs & Core"),
    FAT_BURN("FAT_BURN", "Fat Burn & Conditioning"),
    CALISTHENICS("CALISTHENICS", "Calisthenics"),
    POSTURE_MOBILITY("POSTURE_MOBILITY", "Posture & Mobility"),
    PELVIC_STAMINA("PELVIC_STAMINA", "Pelvic Floor & Control"),
    ATHLETIC_STAMINA("ATHLETIC_STAMINA", "Athletic Stamina & Conditioning"),
    FULL_BODY("FULL_BODY", "Full Body");

    companion object {
        fun fromId(id: String?): MuscleGroupKey? =
            entries.firstOrNull { it.id == id }
    }
}

enum class WorkoutFeedbackRating(val id: String, val label: String, val subtitle: String) {
    TOO_SIMPLE("TOO_SIMPLE", "Too Simple", "Step up exercises next time"),
    RIGHT_FIT("RIGHT_FIT", "Right Fit", "Keep level & build steadily"),
    TOO_HARD("TOO_HARD", "Too Hard", "Ease exercises for safer form");

    companion object {
        fun fromId(id: String?): WorkoutFeedbackRating =
            entries.firstOrNull { it.id == id } ?: RIGHT_FIT
    }
}

enum class SwapReasonCategory(val badge: String, val shortHint: String) {
    PRESCRIBED("Best Match", "Primary move for your level & location"),
    EQUIPMENT_MISSING("Equipment Missing / Busy", "Same muscle using simpler gear"),
    TOO_HARD("Too Hard / Can't Do Yet", "Easier progression to build safely"),
    JOINT_FRIENDLY("Joint-Friendly Angle", "Lower stress on shoulders, knees or back"),
    TOO_EASY("Too Easy / Challenge Me", "Harder biomechanical progression")
}

data class ReasonSwapOption(
    val reason: SwapReasonCategory,
    val name: String,
    val modality: String,
    val animationType: ExerciseAnimationType,
    val formCue: String,
    val reasonNote: String,
    val isBodyweight: Boolean,
    val loadMultiplier: Float = 1.0f
)

data class ResearchedMove(
    val name: String,
    val targetMuscle: String,
    val animationType: ExerciseAnimationType,
    val repsOrTime: String,
    val isTimedSeconds: Boolean = false,
    val sets: Int = 3,
    val defaultLoadKg: Float = 0f,
    val formCue: String,
    val modality: String
)

/**
 * Unified Sports-Science Exercise Matrix powering:
 * 1. Strict 2-Mode Separation:
 *    - GYM: Best commercial-gym machines, cables, barbells, dumbbells & gym bars first.
 *    - HOME: 100% zero-equipment bodyweight floor/wall/chair progressions (never dumbbells/machines).
 * 2. True Skill-Tier Exercise Selection (Beginner vs Intermediate vs Expert — distinct movements, not just rep tweaks).
 * 3. Smart 4-Reason Exercise Swapping (Equipment Missing, Too Hard, Joint-Friendly, Too Easy).
 * 4. Per-Muscle Effort Calibration (Too Simple / Right Fit / Too Hard).
 */
object ExerciseResearchMatrix {

    fun inferMuscleGroup(titleOrId: String, targetMuscle: String = ""): MuscleGroupKey {
        val primaryText = titleOrId.lowercase()
        val text = "$primaryText ${targetMuscle.lowercase()}"
        val tokens = text.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }.toSet()

        return when {
            // 0. Explicit Workout / Challenge Pack IDs & Pack Titles (checked BEFORE subtitle exercise keywords!)
            "track_male_dumbbell_upper_lower" in primaryText || "track_raw_strength" in primaryText ||
                "track_gym_functional_strength" in primaryText || "challenge_28d_full_body" in primaryText ||
                "challenge_14d_strength_power" in primaryText || "full-body compound" in primaryText ||
                "dumbbell muscle builder" in primaryText || "functional strength" in primaryText ->
                MuscleGroupKey.FULL_BODY
            "track_male_gym_fat_furnace" in primaryText || "track_zero_jump_fat_burn" in primaryText ||
                "track_female_gym_fat_burn_sculpt" in primaryText || "challenge_7d_fat_ignition" in primaryText ||
                "challenge_14d_fat_burnout" in primaryText || "challenge_21d_waist_shred" in primaryText ||
                "challenge_28d_home_lean" in primaryText ->
                MuscleGroupKey.FAT_BURN
            "track_female_toned_arms_posture" in primaryText || "track_female_home_arms_posture" in primaryText ||
                "challenge_7d_toned_arms_collarbone" in primaryText || "track_arms_3d_delts" in primaryText ||
                "track_male_home_arms_delts" in primaryText || "target_ex_arms" in primaryText ||
                "target_ex_grip" in primaryText || "track_grip_power" in primaryText ->
                MuscleGroupKey.ARMS
            "track_female_corset_waist" in primaryText || "track_male_gym_sixpack_core" in primaryText ||
                "challenge_7d_core_waist" in primaryText || "challenge_14d_flat_tummy_corset" in primaryText ||
                "target_ex_abs" in primaryText || "target_ex_waist" in primaryText ->
                MuscleGroupKey.ABS_CORE

            // 1. Specialized multi-day skill, pelvic-floor & athletic-stamina tracks (exact identifiers first)
            "calisthenics" in text || "planche" in text || "handstand" in text || "muscle-up" in text ||
                "front lever" in text || "human flag" in text || "l-sit" in text ||
                "stage 1" in text || "stage 2" in text || "stage 3" in text || "stage 4" in text ||
                "street-bar" in text || "street-workout" in text -> MuscleGroupKey.CALISTHENICS
            "kegel" in text || "pelvic" in text -> MuscleGroupKey.PELVIC_STAMINA
            ("stamina" in primaryText || "endurance" in primaryText || "conditioning" in primaryText) &&
                "calf" !in primaryText && "voice" !in primaryText && "grip" !in primaryText &&
                "squat" !in primaryText && "lunge" !in primaryText && "press" !in primaryText &&
                "row" !in primaryText && "pulldown" !in primaryText && "plank" !in primaryText ->
                MuscleGroupKey.ATHLETIC_STAMINA
            ("posture" in text || "stretch" in text || "mobility" in text || "height" in text ||
                "decompress" in text || "jawline" in text || "jaw_neck" in text || "mewing" in text ||
                "flexibility" in text || "voice" in primaryText || "diaphragm" in primaryText) &&
                "arm" !in primaryText && "corset" !in primaryText && "glute" !in primaryText && "booty" !in primaryText ->
                MuscleGroupKey.POSTURE_MOBILITY

            // 2. Unambiguous exercise-specific biomechanics (prevents 'Quad Isolation' -> 'lat', 'Chest-Supported Row' -> 'chest', 'Lateral Raise' -> 'lat')
            "chest-supported" in text && ("row" in tokens || "rows" in tokens) -> MuscleGroupKey.BACK
            "hip thrust" in text || "glute bridge" in text || "glute kickback" in text ||
                "abductor" in text || "hip abduction" in text || "booty" in text || "hourglass" in text -> MuscleGroupKey.GLUTES
            "leg extension" in text || "leg press" in text || "leg curl" in text || "hack squat" in text ||
                "romanian deadlift" in text || "rdl" in tokens || "hamstring" in text ||
                "quad" in tokens || "quads" in tokens || "calf" in tokens || "calves" in tokens ||
                "squat" in text || "lunge" in text ->
                if ("glute" in text && "quad" !in tokens && "quads" !in tokens && "leg extension" !in text && "leg press" !in text) {
                    MuscleGroupKey.GLUTES
                } else {
                    MuscleGroupKey.LEGS
                }
            "lateral raise" in text || "rear-delt" in text || "rear delt" in text ||
                "shoulder press" in text || "pike shoulder" in text || "shoulder" in text ||
                "delt" in text || "deltoid" in text -> MuscleGroupKey.SHOULDERS
            "pulldown" in text || "pull-up" in text || "pullup" in text || "chin-up" in text || "chinup" in text ||
                "face pull" in text || "v-taper" in text || "mid-back" in text || "upper-back" in text ||
                "rhomboid" in text || "doorframe" in text || "inverted row" in text || "table row" in text -> MuscleGroupKey.BACK
            "bicep" in text || "tricep" in text || "preacher" in text || "hammer curl" in text ||
                "ez-bar" in text || "forearm" in text || "pushdown" in text || "pressdown" in text -> MuscleGroupKey.ARMS
            "pec deck" in text || "bench press" in text || "chest press" in text || "incline press" in text ||
                "chest fly" in text || "chest dip" in text || "push-up" in text || "pushup" in text -> MuscleGroupKey.CHEST
            "belly-fat" in text || "fat burn" in text || "fat-burn" in text || "shred" in text ||
                "cardio" in text || "slim" in text || "weight loss" in text || "metabolic" in text ||
                "fat" in tokens -> MuscleGroupKey.FAT_BURN
            "crunch" in text || "plank" in text || "pallof" in text || "leg raise" in text ||
                "knee raise" in text || "toes-to-bar" in text || "dragon-flag" in text || "dragon flag" in text ||
                "vacuum" in text || "six-pack" in text || "oblique" in text -> MuscleGroupKey.ABS_CORE

            // 3. Whole-word muscle & pack tokens (NEVER raw substring matches like 'lat' in 'isolation' or 'ab' in 'cable')
            "glute" in tokens || "glutes" in tokens || "hip" in tokens || "hips" in tokens -> MuscleGroupKey.GLUTES
            "leg" in tokens || "legs" in tokens -> MuscleGroupKey.LEGS
            "chest" in tokens || "pec" in tokens || "pecs" in tokens -> MuscleGroupKey.CHEST
            "back" in tokens || "lat" in tokens || "lats" in tokens || "row" in tokens || "rows" in tokens -> MuscleGroupKey.BACK
            "arm" in tokens || "arms" in tokens || "curl" in tokens || "curls" in tokens || "grip" in tokens -> MuscleGroupKey.ARMS
            "ab" in tokens || "abs" in tokens || "core" in tokens || "waist" in tokens || "belly" in tokens || "tummy" in tokens -> MuscleGroupKey.ABS_CORE
            "burn" in tokens -> MuscleGroupKey.FAT_BURN
            else -> MuscleGroupKey.FULL_BODY
        }
    }

    fun resolveEffectiveLevel(
        globalLevel: ExperienceLevel,
        muscleGroup: MuscleGroupKey,
        perMuscleOverrides: Map<String, ExperienceLevel>
    ): ExperienceLevel = perMuscleOverrides[muscleGroup.id] ?: globalLevel

    fun calibrateLevelFromFeedback(
        currentLevel: ExperienceLevel,
        muscleGroup: MuscleGroupKey,
        rating: WorkoutFeedbackRating
    ): Pair<ExperienceLevel, String> {
        return when (rating) {
            WorkoutFeedbackRating.TOO_SIMPLE -> {
                val upgraded = when (currentLevel) {
                    ExperienceLevel.NEW_BEGINNER -> ExperienceLevel.BEGINNER_JOINT_SAFE
                    ExperienceLevel.BEGINNER_JOINT_SAFE -> ExperienceLevel.INTERMEDIATE
                    ExperienceLevel.INTERMEDIATE -> ExperienceLevel.INTERMEDIATE
                }
                val msg = if (upgraded != currentLevel) {
                    "${muscleGroup.displayLabel} upgraded to ${upgraded.label} — next session unlocks stronger exercises."
                } else {
                    "${muscleGroup.displayLabel} kept at Advanced with +1 rep / tighter tempo next session."
                }
                upgraded to msg
            }
            WorkoutFeedbackRating.RIGHT_FIT -> {
                currentLevel to "${muscleGroup.displayLabel} locked at ${currentLevel.label} — steady weekly progression active."
            }
            WorkoutFeedbackRating.TOO_HARD -> {
                val steppedDown = when (currentLevel) {
                    ExperienceLevel.INTERMEDIATE -> ExperienceLevel.BEGINNER_JOINT_SAFE
                    ExperienceLevel.BEGINNER_JOINT_SAFE -> ExperienceLevel.NEW_BEGINNER
                    ExperienceLevel.NEW_BEGINNER -> ExperienceLevel.NEW_BEGINNER
                }
                val msg = if (steppedDown != currentLevel) {
                    "${muscleGroup.displayLabel} adjusted to ${steppedDown.label} — next session uses safer, cleaner progressions."
                } else {
                    "${muscleGroup.displayLabel} kept at Beginner with extra recovery & joint-safe tempo."
                }
                steppedDown to msg
            }
        }
    }

    fun normalizeSwapKey(exerciseName: String): String =
        exerciseName.trim().lowercase().replace(Regex("\\s+"), " ")

    /**
     * Deep researched main-working-set rosters for EVERY MuscleGroup × Environment × Skill Tier.
     * Each returned list is guaranteed to have distinct exercise names AND distinct ExerciseDB GIFs.
     */
    fun getTieredMainMoves(
        group: MuscleGroupKey,
        environment: TrainingEnvironment,
        level: ExperienceLevel,
        isOverweightOrObese: Boolean = false
    ): List<ResearchedMove> {
        val raw = if (environment == TrainingEnvironment.GYM) {
            gymMovesFor(group, level, isOverweightOrObese)
        } else {
            homeMovesFor(group, level, isOverweightOrObese)
        }
        return ensureUniqueGifs(raw)
    }

    private fun gymMovesFor(
        group: MuscleGroupKey,
        level: ExperienceLevel,
        isOverweightOrObese: Boolean
    ): List<ResearchedMove> = when (group) {
        MuscleGroupKey.CHEST -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Flat Dumbbell Bench Press", "Mid Chest", ExerciseAnimationType.INCLINE_DB_PRESS, "12", false, 3, 16f, "Lower dumbbells smoothly to chest level at 45° elbow tuck and press tall.", "Flat Bench • Dumbbells"),
                ResearchedMove("30° Incline Dumbbell Press", "Upper Chest", ExerciseAnimationType.INCLINE_DB_PRESS, "12", false, 3, 14f, "Set bench to 30° and drive dumbbells smoothly over upper chest.", "30° Bench • Dumbbells"),
                ResearchedMove("Pec Deck Inner-Chest Fly", "Inner Chest", ExerciseAnimationType.INCLINE_DB_PRESS, "15", false, 3, 20f, "Maintain soft elbow bend and squeeze palms together 1s.", "Pec Deck Station"),
                ResearchedMove("Cable Tricep Rope Pushdown", "Triceps Lockout", ExerciseAnimationType.TRICEP_DIPS, "12", false, 3, 15f, "Pin elbows tight to ribs and flare rope cleanly at bottom.", "High Cable Pulley")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Flat Dumbbell Bench Press", "Mid Chest", ExerciseAnimationType.INCLINE_DB_PRESS, "10", false, 4, 18f, "Lower dumbbells 2s to chest level at 45° elbow tuck, press tall.", "Flat Bench • Dumbbells"),
                ResearchedMove("30° Incline Dumbbell Press", "Upper Chest", ExerciseAnimationType.INCLINE_DB_PRESS, "10", false, 4, 16f, "Set bench to 30° and drive cleanly through upper pecs.", "30° Bench • Dumbbells"),
                ResearchedMove("Pec Deck Inner-Chest Fly", "Chest Adduction", ExerciseAnimationType.INCLINE_DB_PRESS, "12", false, 3, 30f, "Slow 2s stretch out, crisp 1s inner-chest squeeze.", "Pec Deck Machine"),
                ResearchedMove("Seated Bench Tricep Dips", "Lower Chest & Triceps", ExerciseAnimationType.TRICEP_DIPS, "12", false, 3, 0f, "Keep torso upright near bench and drive cleanly through palms.", "Gym Flat Bench")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("30° Incline Dumbbell Press", "Upper Chest Mass", ExerciseAnimationType.INCLINE_DB_PRESS, "8", false, 4, 24f, "Controlled 3s eccentric stretch into explosive upper-chest drive.", "Heavy 30° Incline • DBs"),
                ResearchedMove("Flat Dumbbell Bench Press", "Mid Chest Power", ExerciseAnimationType.INCLINE_DB_PRESS, "8", false, 4, 26f, "1s pause at bottom stretch before driving powerfully to lockout.", "Flat Bench • Heavy DBs"),
                ResearchedMove("Pec Deck Inner-Chest Fly", "Deep Pec Stretch", ExerciseAnimationType.INCLINE_DB_PRESS, "12", false, 4, 42f, "Full controlled stretch and peak 2s contraction.", "Pec Deck / Cable Station"),
                ResearchedMove("Parallel-Bar Chest Dips", "Lower Chest & Triceps", ExerciseAnimationType.TRICEP_DIPS, "10", false, 4, 0f, "Lean torso 20° forward on parallel bars for deep lower-pec tension.", "Parallel Dip Station")
            )
        }

        MuscleGroupKey.BACK -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Wide-Grip Cable Lat Pulldown", "Lat Width", ExerciseAnimationType.LAT_PULLDOWN, "12", false, 3, 32f, "Lock thighs under pad and pull bar smoothly to upper chest.", "Cable Lat Tower"),
                ResearchedMove("Seated Cable Row", "Mid Back", ExerciseAnimationType.SEATED_CABLE_ROW, "12", false, 3, 30f, "Sit tall with chest proud and draw V-handle cleanly into lower ribs.", "Low Cable Row"),
                ResearchedMove("Cable Rear-Delt Face Pulls", "Posture & Rear Delts", ExerciseAnimationType.SEATED_CABLE_ROW, "15", false, 3, 12f, "Pull rope toward forehead with thumbs pointing back.", "High Cable Rope"),
                ResearchedMove("Standing Dumbbell Hammer Curl", "Biceps & Forearms", ExerciseAnimationType.INCLINE_DB_CURL, "12", false, 3, 8f, "Neutral thumbs-up grip with zero torso swinging.", "Dumbbells")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Wide-Grip Cable Lat Pulldown", "Upper Lat Sweep", ExerciseAnimationType.LAT_PULLDOWN, "10", false, 4, 40f, "Drive elbows down toward hips and pause 1s at collarbone.", "Cable Lat Tower"),
                ResearchedMove("Seated Cable Row", "Back Thickness", ExerciseAnimationType.SEATED_CABLE_ROW, "10", false, 4, 40f, "Sit tall and draw V-handle cleanly into lower ribs.", "Low Cable Row"),
                ResearchedMove("One-Arm Dumbbell Row", "Unilateral Lats", ExerciseAnimationType.SEATED_CABLE_ROW, "10", false, 3, 18f, "Support on bench and arc dumbbell back toward hip pocket.", "Bench • Dumbbell"),
                ResearchedMove("Cable Rear-Delt Face Pulls", "Upper Back Balance", ExerciseAnimationType.SEATED_CABLE_ROW, "15", false, 3, 16f, "Externally rotate at peak contraction for shoulder health.", "High Cable Rope")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Strict Pull-Ups & Chin-Ups", "Vertical Lat Power", ExerciseAnimationType.LAT_PULLDOWN, "8", false, 4, 0f, "Full dead-hang stretch to chest clearing the bar cleanly.", "Gym Pull-Up Rig"),
                ResearchedMove("Seated Cable Row", "Heavy Mid-Back", ExerciseAnimationType.SEATED_CABLE_ROW, "10", false, 4, 52f, "2s eccentric stretch forward, explosive squeeze into lower ribs.", "Low Cable Station"),
                ResearchedMove("Close-Grip Neutral Lat Pulldown", "Lower Lat Density", ExerciseAnimationType.LAT_PULLDOWN, "10", false, 4, 48f, "Full overhead lat stretch then drive elbows straight down.", "Neutral Pulldown Bar"),
                ResearchedMove("Rear-Delt Dumbbell Fly", "Rear Delts & Traps", ExerciseAnimationType.CABLE_LATERAL_RAISE, "12", false, 3, 10f, "Hinge smoothly and sweep dumbbells wide with straight wrists.", "Bench • Dumbbells")
            )
        }

        MuscleGroupKey.SHOULDERS -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Seated Dumbbell Shoulder Press", "Front & Mid Delts", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "12", false, 3, 10f, "Back supported on upright bench, press dumbbells smoothly overhead.", "Upright Bench • DBs"),
                ResearchedMove("Dumbbell Lateral Raise", "Side Delt Width", ExerciseAnimationType.CABLE_LATERAL_RAISE, "15", false, 3, 6f, "Stand tall with soft elbows, sweep dumbbells to shoulder height.", "Dumbbells"),
                ResearchedMove("Cable Rear-Delt Face Pulls", "Rear Delts", ExerciseAnimationType.SEATED_CABLE_ROW, "15", false, 3, 12f, "Pull rope cleanly to eye line with high elbows.", "High Cable Rope"),
                ResearchedMove("Cable Lateral Raise", "Side Delt Finish", ExerciseAnimationType.CABLE_LATERAL_RAISE, "14", false, 3, 6f, "Constant cable tension from hip to shoulder height.", "Low Cable Pulley")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Seated Dumbbell Shoulder Press", "Full Deltoid Mass", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "10", false, 4, 14f, "Keep forearms vertical and press smoothly overhead.", "Upright Bench • DBs"),
                ResearchedMove("Cable Lateral Raise", "Side Delt Cap", ExerciseAnimationType.CABLE_LATERAL_RAISE, "14", false, 4, 7.5f, "Constant cable tension from bottom stretch to shoulder height.", "Low Cable Pulley"),
                ResearchedMove("Cable Rear-Delt Face Pulls", "Rear Delts", ExerciseAnimationType.SEATED_CABLE_ROW, "15", false, 3, 18f, "Pause 1s with thumbs rotated back.", "High Cable Rope"),
                ResearchedMove("Dumbbell Lateral Raise", "Lateral Delt Finish", ExerciseAnimationType.CABLE_LATERAL_RAISE, "15", false, 3, 8f, "Slight forward torso lean, sweep arms out cleanly.", "Dumbbells")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Seated Dumbbell Shoulder Press", "Heavy Overhead Power", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "8", false, 4, 20f, "Controlled 2s lower to ear level, strong lockout.", "Upright Bench • Heavy DBs"),
                ResearchedMove("Cable Lateral Raise", "3D Side Delts", ExerciseAnimationType.CABLE_LATERAL_RAISE, "15", false, 4, 10f, "Behind-the-body pulley angle for maximum stretched lateral tension.", "Single-Arm Cable"),
                ResearchedMove("Rear-Delt Dumbbell Fly", "Posterior Deltoids", ExerciseAnimationType.CABLE_LATERAL_RAISE, "15", false, 4, 10f, "Chest supported on incline bench to isolate rear delts purely.", "Incline Bench • DBs"),
                ResearchedMove("Cable Rear-Delt Face Pulls", "Rotator Cuff & Traps", ExerciseAnimationType.SEATED_CABLE_ROW, "15", false, 3, 22f, "High-tension external rotation finish.", "High Cable Rope")
            )
        }

        MuscleGroupKey.ARMS -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("EZ-Bar Standing Bicep Curl", "Biceps Peak", ExerciseAnimationType.INCLINE_DB_CURL, "12", false, 3, 16f, "Angled EZ-bar grip keeps wrists comfortable while curling smoothly.", "EZ-Curl Bar"),
                ResearchedMove("Cable Tricep Rope Pushdown", "Triceps Lateral Head", ExerciseAnimationType.TRICEP_DIPS, "12", false, 3, 15f, "Lock elbows to ribs and extend cleanly to full lockout.", "High Cable Pulley"),
                ResearchedMove("Standing Dumbbell Hammer Curl", "Brachialis & Forearms", ExerciseAnimationType.INCLINE_DB_CURL, "12", false, 3, 8f, "Neutral grip to thicken arms and support elbow joints.", "Dumbbells"),
                ResearchedMove("Seated Tricep V-Bar Pressdown", "Triceps Lockout", ExerciseAnimationType.TRICEP_DIPS, "12", false, 3, 18f, "Solid V-bar handle for stable wrist alignment.", "V-Bar Cable")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("EZ-Bar Standing Bicep Curl", "Overall Biceps Mass", ExerciseAnimationType.INCLINE_DB_CURL, "10", false, 4, 22f, "Angled bar eases wrists while loading both biceps heads.", "EZ-Curl Bar"),
                ResearchedMove("Overhead Cable Tricep Extension", "Triceps Long Head", ExerciseAnimationType.TRICEP_DIPS, "12", false, 4, 20f, "Full overhead stretch behind head for maximum arm thickness.", "Rope Cable Pulley"),
                ResearchedMove("Incline Dumbbell Biceps Curl", "Stretched Biceps", ExerciseAnimationType.INCLINE_DB_CURL, "12", false, 3, 10f, "Sit back on 45° bench to stretch biceps long head at bottom.", "45° Bench • DBs"),
                ResearchedMove("Reverse-Grip Forearm Curl", "Forearms & Grip", ExerciseAnimationType.INCLINE_DB_CURL, "14", false, 3, 12f, "Overhand grip builds forearm density and wrist strength.", "EZ-Bar / Cable")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("EZ-Bar Standing Bicep Curl", "Heavy Biceps Load", ExerciseAnimationType.INCLINE_DB_CURL, "8", false, 4, 30f, "Strict torso, 3s eccentric lowering on every rep.", "Heavy EZ-Bar"),
                ResearchedMove("Parallel-Bar Tricep Dips", "Heavy Triceps Compound", ExerciseAnimationType.TRICEP_DIPS, "10", false, 4, 0f, "Keep torso upright to load all 3 tricep heads heavily.", "Parallel Dip Bars"),
                ResearchedMove("Incline Dumbbell Biceps Curl", "Long-Head Stretch", ExerciseAnimationType.INCLINE_DB_CURL, "10", false, 4, 14f, "Zero shoulder swing — pure stretched biceps contraction.", "45° Bench • DBs"),
                ResearchedMove("Overhead Cable Tricep Extension", "Long-Head Lockout", ExerciseAnimationType.TRICEP_DIPS, "12", false, 4, 26f, "Deep elbow flexion stretch into crisp overhead extension.", "Cable Rope")
            )
        }

        MuscleGroupKey.LEGS -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Sled 45° Leg Press", "Quads & Glutes", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 50f, "Keep lower back glued to seat and push through full foot.", "45° Leg Press Sled"),
                ResearchedMove("Seated Machine Leg Extension", "Quad Isolation", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 25f, "Smooth 1s pause at top lockout, zero jerky swinging.", "Leg Extension Machine"),
                ResearchedMove("Seated Machine Leg Curl", "Hamstrings", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 25f, "Pull heels smoothly under seat and hold 1s hamstring squeeze.", "Leg Curl Machine"),
                ResearchedMove("Standing Calf Raise", "Calves & Ankles", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 20f, "Full heel drop at bottom, tall 1s squeeze on balls of feet.", "Calf Raise Station")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Dumbbell Goblet Squat", "Quads & Core", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 4, 18f, "Hold dumbbell at chest, sit deep between heels with tall spine.", "Heavy Dumbbell"),
                ResearchedMove("Dumbbell Romanian Deadlift", "Hamstrings & Glutes", ExerciseAnimationType.BODYWEIGHT_SQUATS, "10", false, 4, 16f, "Hinge hips straight back keeping dumbbells grazing shins.", "Dumbbells"),
                ResearchedMove("Sled 45° Leg Press", "Lower-Body Volume", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 4, 80f, "Controlled 2s descent to 90° knees, powerful smooth drive.", "45° Leg Press"),
                ResearchedMove("Seated Machine Leg Curl", "Posterior Knee Strength", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 32f, "Slow 3s release on every rep.", "Leg Curl Machine")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Sled 45° Leg Press", "Heavy Quad Drive", ExerciseAnimationType.BODYWEIGHT_SQUATS, "10", false, 4, 110f, "Deep knee flexion with low foot placement, explosive controlled drive.", "Heavy 45° Leg Press"),
                ResearchedMove("Dumbbell Bulgarian Split Squat", "Unilateral Quads & Glutes", ExerciseAnimationType.FORWARD_LUNGES, "10", false, 4, 14f, "Back foot on bench, drop straight down into front hip.", "Bench • Dumbbells"),
                ResearchedMove("Dumbbell Romanian Deadlift", "Heavy Posterior Hinge", ExerciseAnimationType.BODYWEIGHT_SQUATS, "10", false, 4, 22f, "Deep hamstring stretch with braced neutral spine.", "Heavy Dumbbells"),
                ResearchedMove("Seated Machine Leg Extension", "Quad Peak Burnout", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 40f, "2s peak squeeze on every rep.", "Leg Extension Machine")
            )
        }

        MuscleGroupKey.GLUTES -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Dumbbell Glute Bridge", "Glute Max Activation", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 12f, "Drive through heels and squeeze glutes 2s at top.", "Mat • Dumbbell"),
                ResearchedMove("Dumbbell Reverse Lunges", "Single-Leg Glute Lift", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 3, 8f, "Step back smoothly with slight forward torso lean to fire front glute.", "Dumbbells"),
                ResearchedMove("Sled 45° Leg Press", "Glute & Leg Base", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 45f, "Place feet slightly higher on sled to bias glutes safely.", "45° Leg Press"),
                ResearchedMove("Standing Cable Glute Kickback", "Upper Glute Shelf", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 3, 10f, "Brace core flat and sweep heel smoothly behind you.", "Low Cable Ankle Cuff")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Barbell & Padded Hip Thrust", "Primary Glute Builder", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 4, 40f, "Upper back on bench, chin tucked, full 2s lockout squeeze.", "Bench • Barbell/Pad"),
                ResearchedMove("Dumbbell Romanian Deadlift", "Glute-Ham Tie-In", ExerciseAnimationType.BODYWEIGHT_SQUATS, "10", false, 4, 14f, "Push hips back smoothly until deep hamstring stretch.", "Dumbbells"),
                ResearchedMove("Dumbbell Reverse Lunges", "Single-Leg Glute Lift", ExerciseAnimationType.FORWARD_LUNGES, "10", false, 3, 10f, "Slight forward torso lean to load front glute deeply.", "Dumbbells"),
                ResearchedMove("Standing Cable Glute Kickback", "Upper Glute Shelf", ExerciseAnimationType.FORWARD_LUNGES, "15", false, 3, 12f, "Controlled 2s return on every rep with square hips.", "Low Cable Ankle Cuff")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Barbell & Bench Hip Thrust", "Heavy Glute Overload", ExerciseAnimationType.BODYWEIGHT_SQUATS, "10", false, 4, 65f, "Explosive drive up with hard 2s top squeeze.", "Bench • Heavy Barbell"),
                ResearchedMove("Dumbbell Bulgarian Split Squat", "Deep Glute Stretch", ExerciseAnimationType.FORWARD_LUNGES, "10", false, 4, 14f, "Long stance & slight forward hinge for maximum glute load.", "Bench • Dumbbells"),
                ResearchedMove("Dumbbell Romanian Deadlift", "Posterior Sculpt", ExerciseAnimationType.BODYWEIGHT_SQUATS, "10", false, 4, 20f, "3s controlled stretch down, crisp hip snap up.", "Heavy Dumbbells"),
                ResearchedMove("Standing Cable Glute Kickback", "Upper Shelf Isolation", ExerciseAnimationType.FORWARD_LUNGES, "15", false, 4, 15f, "Zero lower-back arch — pure glute peak.", "Cable Ankle Cuff")
            )
        }

        MuscleGroupKey.ABS_CORE -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Kneeling Cable Rope Crunch", "Upper Abs", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "15", false, 3, 18f, "Round ribs smoothly toward pelvis without pulling with arms.", "High Cable Rope"),
                ResearchedMove("Hanging Knee Raises", "Lower Abs", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "12", false, 3, 0f, "Grip bar firmly and curl pelvis gently upward on every knee raise.", "Pull-Up / Dip Bar"),
                ResearchedMove("Lying Straight Leg Raises", "Lower Core Control", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "12", false, 3, 0f, "Press lower back firmly into mat and lower legs smoothly.", "Gym Mat"),
                ResearchedMove("Forearm Front Plank Hold", "Deep Core Brace", ExerciseAnimationType.PLANK_HOLD, "35s", true, 3, 0f, "Squeeze glutes and pull elbows toward toes.", "Gym Mat")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Kneeling Cable Rope Crunch", "Weighted Six-Pack", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "15", false, 4, 28f, "Exhale fully at bottom contraction for dense ab walls.", "High Cable Rope"),
                ResearchedMove("Bench Reverse Crunches", "Lower Ab Tension", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "14", false, 4, 0f, "Grip bench edge behind head and curl hips cleanly off pad.", "Flat Gym Bench"),
                ResearchedMove("Weighted Ab Plank Hold", "Deep Core Brace", ExerciseAnimationType.PLANK_HOLD, "45s", true, 3, 0f, "Hold rigid straight line from shoulders to heels with deep transverse brace.", "Gym Mat"),
                ResearchedMove("Plank Shoulder Taps", "Anti-Rotation Waist Lock", ExerciseAnimationType.PLANK_HOLD, "40s", true, 3, 0f, "Keep hips square while alternating controlled shoulder taps.", "Gym Mat")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Kneeling Cable Rope Crunch", "Heavy Ab Hypertrophy", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "12", false, 4, 38f, "Heavy controlled spinal flexion with 1s bottom squeeze.", "Heavy High Cable"),
                ResearchedMove("Hanging Toes-to-Bar Raises", "Elite Lower Abs", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "10", false, 4, 0f, "Control the lowering phase with zero momentum.", "Gym Pull-Up Bar"),
                ResearchedMove("Lying Straight Leg Raises", "Lower Ab Control", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "15", false, 4, 0f, "3s eccentric descent keeping lower back glued to mat.", "Gym Mat"),
                ResearchedMove("Plank Shoulder Taps", "Dynamic Anti-Rotation", ExerciseAnimationType.PLANK_HOLD, "45s", true, 3, 0f, "Zero hip sway while alternating controlled taps.", "Gym Turf")
            )
        }

        MuscleGroupKey.FAT_BURN -> {
            if (level == ExperienceLevel.NEW_BEGINNER || isOverweightOrObese) {
                listOf(
                    ResearchedMove("Sled 45° Leg Press", "High-Burn Leg Drive", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 45f, "Joint-safe large-muscle calorie burn with zero knee impact.", "45° Leg Press"),
                    ResearchedMove("Flat Dumbbell Bench Press", "Upper Push Burn", ExerciseAnimationType.INCLINE_DB_PRESS, "15", false, 3, 14f, "Crisp 15-rep metabolic sets with short 45s rests.", "Flat Bench • Dumbbells"),
                    ResearchedMove("Seated Cable Row", "Back & Posture Burn", ExerciseAnimationType.SEATED_CABLE_ROW, "15", false, 3, 28f, "Strong upper-back pull keeping heart rate elevated.", "Low Cable Row"),
                    ResearchedMove("Hanging Knee Raises", "Waist Tightening", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "12", false, 3, 0f, "Controlled lower-ab curls to tighten midsection.", "Pull-Up / Dip Bar")
                )
            } else if (level == ExperienceLevel.BEGINNER_JOINT_SAFE) {
                listOf(
                    ResearchedMove("Dumbbell Goblet Squat", "Metabolic Lower Compound", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 4, 16f, "Deep crisp tempo keeping heart rate in fat-burn zone.", "Dumbbells"),
                    ResearchedMove("30° Incline Dumbbell Press", "Upper Metabolic Press", ExerciseAnimationType.INCLINE_DB_PRESS, "12", false, 4, 14f, "Full-range pressing paired with brisk rest periods.", "Bench • Dumbbells"),
                    ResearchedMove("Wide-Grip Cable Lat Pulldown", "Back Metabolic Pull", ExerciseAnimationType.LAT_PULLDOWN, "14", false, 4, 36f, "Strong full-stretch pulls preserving lean mass.", "Lat Pulldown"),
                    ResearchedMove("Dumbbell Reverse Lunges", "High-Output Conditioning", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 3, 10f, "Alternating steady lunges driving caloric expenditure.", "Dumbbells")
                )
            } else {
                listOf(
                    ResearchedMove("Dumbbell Bulgarian Split Squat", "Peak Metabolic Legs", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 4, 14f, "High-output unilateral work scorching calories & shaping legs.", "Bench • Dumbbells"),
                    ResearchedMove("Flat Dumbbell Bench Press", "Dense Upper Push", ExerciseAnimationType.INCLINE_DB_PRESS, "12", false, 4, 20f, "Fast-paced crisp working sets with 45s recovery.", "Bench • Dumbbells"),
                    ResearchedMove("Seated Cable Row", "Dense Upper Pull", ExerciseAnimationType.SEATED_CABLE_ROW, "12", false, 4, 46f, "Powerful back contractions maintaining metabolic output.", "Low Cable Station"),
                    ResearchedMove("Hanging Knee Raises", "Core Metabolic Finisher", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "15", false, 4, 0f, "Unbroken controlled core curls at high heart rate.", "Pull-Up Rig")
                )
            }
        }

        MuscleGroupKey.CALISTHENICS -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Box Incline Push-Ups", "Pushing Foundation", ExerciseAnimationType.INCLINE_PUSH_UPS, "12", false, 3, 0f, "Hands on gym plyo box, keep rigid straight plank line.", "Gym Plyo Box"),
                ResearchedMove("Active Dead Hang & Scapular Pull", "Bar Grip & Lats", ExerciseAnimationType.LAT_PULLDOWN, "25s", true, 3, 0f, "Hang from gym pull-up bar and depress shoulder blades cleanly.", "Gym Pull-Up Bar"),
                ResearchedMove("Inverted Bar Rows", "Horizontal Pull Strength", ExerciseAnimationType.DOORFRAME_ROW, "10", false, 3, 0f, "Set Smith/rack bar at waist height and pull chest to bar.", "Smith / Rack Bar"),
                ResearchedMove("Hanging Knee Raises", "Hollow Core Prep", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "12", false, 3, 0f, "Build clean hip-flexor and lower-ab control.", "Gym Pull-Up Bar")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Parallel-Bar Dips", "Bar Pushing Strength", ExerciseAnimationType.TRICEP_DIPS, "10", false, 4, 0f, "Lower cleanly to 90° elbows and lock out tall on dip bars.", "Parallel Dip Bars"),
                ResearchedMove("Chest-to-Bar Inverted Rows", "Bar Pull Control", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 4, 0f, "Body straight, pull chest all the way to the horizontal bar.", "Low Rack Bar"),
                ResearchedMove("Wall Handstand Hold & Press", "Overhead Balance", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "30s", true, 4, 0f, "Stack hips cleanly over wrists and press tall through shoulders.", "Gym Open Wall"),
                ResearchedMove("Hanging Knee Raises", "Bar Core Control", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "12", false, 4, 0f, "Strict controlled leg lift from dead hang with zero swing.", "Gym Pull-Up Bar")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Explosive Muscle-Up Bar Pulls", "Explosive Bar Power", ExerciseAnimationType.LAT_PULLDOWN, "6", false, 4, 0f, "Pull high in a C-arc toward lower ribs for muscle-up transition.", "Gym Pull-Up Bar"),
                ResearchedMove("Tuck Front Lever Hold", "Straight-Arm Pull", ExerciseAnimationType.DOORFRAME_ROW, "18s", true, 4, 0f, "Lock arms 100% straight and hold torso horizontal under bar.", "Gym Pull-Up Bar"),
                ResearchedMove("Pseudo-Planche Push-Ups", "Straight-Arm Lean", ExerciseAnimationType.STANDARD_PUSH_UPS, "10", false, 4, 0f, "Lean shoulders past wrists and press with protracted scapulae.", "Gym Turf / Parallettes"),
                ResearchedMove("Hanging Toes-to-Bar Raises", "Elite Core Compression", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "10", false, 4, 0f, "Touch toes smoothly to bar with locked legs.", "Gym Pull-Up Bar")
            )
        }

        MuscleGroupKey.POSTURE_MOBILITY -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Cable Rear-Delt Face Pulls", "Posture Realignment", ExerciseAnimationType.SEATED_CABLE_ROW, "15", false, 3, 12f, "Open rounded shoulders and strengthen upper-back posture.", "High Cable Rope"),
                ResearchedMove("Active Dead Hang & Spine Length", "Spinal Length", ExerciseAnimationType.LAT_PULLDOWN, "25s", true, 3, 0f, "Relax ribs and breathe deeply while lengthening vertebrae.", "Gym Pull-Up Bar"),
                ResearchedMove("Thoracic Pike-to-Cobra Flow", "Spine Mobility", ExerciseAnimationType.COBRA_STRETCH, "35s", true, 3, 0f, "Alternate smoothly between shoulder stretch and chest lift.", "Gym Mat"),
                ResearchedMove("Runner's Hip Flexor Lunge Stretch", "Hip Decompression", ExerciseAnimationType.FORWARD_LUNGES, "40s", true, 2, 0f, "Tuck tailbone under to open tight seated hip flexors.", "Gym Mat")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Seated Cable Row Posture Pull", "Upper-Back Posture", ExerciseAnimationType.SEATED_CABLE_ROW, "12", false, 3, 28f, "Sit tall and draw shoulder blades down and back cleanly.", "Low Cable Row"),
                ResearchedMove("Active Dead Hang", "Grip & Spine Relief", ExerciseAnimationType.LAT_PULLDOWN, "35s", true, 3, 0f, "Hang smoothly from bar and pack shoulders lightly.", "Gym Pull-Up Bar"),
                ResearchedMove("Dynamic Chest & Posture Opener", "Anterior Chest Release", ExerciseAnimationType.COBRA_STRETCH, "40s", true, 3, 0f, "Open tight pectoral fascia after pressing or desk hours.", "Gym Turf"),
                ResearchedMove("Kneeling Lat Lengthening Stretch", "Overhead Mobility", ExerciseAnimationType.COBRA_STRETCH, "40s", true, 2, 0f, "Sink hips back smoothly to lengthen tight lats.", "Gym Mat")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Rear-Delt Dumbbell Fly", "Posterior Alignment", ExerciseAnimationType.CABLE_LATERAL_RAISE, "15", false, 4, 10f, "Support chest on incline bench and sweep rear delts wide.", "Incline Bench • DBs"),
                ResearchedMove("Active Bar Hang & Spine Alignment", "Full-Body Hang", ExerciseAnimationType.LAT_PULLDOWN, "45s", true, 3, 0f, "Deep nasal breathing while suspended with relaxed lower back.", "Gym Pull-Up Bar"),
                ResearchedMove("Overhead Shoulder & Tricep Stretch", "Shoulder Range", ExerciseAnimationType.COBRA_STRETCH, "40s", true, 3, 0f, "Keep ribs tucked while lengthening overhead shoulder capsule.", "Gym Turf"),
                ResearchedMove("Thoracic Pike-to-Cobra Flow", "Dynamic Spine Extension", ExerciseAnimationType.COBRA_STRETCH, "45s", true, 3, 0f, "Controlled full-range thoracic extension and shoulder opener.", "Gym Mat")
            )
        }

        MuscleGroupKey.PELVIC_STAMINA -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Dumbbell Glute Bridge", "Pelvic Floor & Glute Base", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 12f, "Engage deep pelvic floor on each exhale at top hip lockout.", "Gym Mat • Light DB"),
                ResearchedMove("Dumbbell Sumo Squat", "Pelvic & Inner-Hip Stability", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 14f, "Wide stance with toes turned 30° out — hold dumbbell at center and drive through heels.", "Wide-Stance Dumbbell"),
                ResearchedMove("Kegel & Reverse Crunch Hold", "Deep Pelvic Control", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "35s", true, 3, 0f, "5s pelvic-floor lift + 5s full release with calm nasal breathing.", "Gym Mat"),
                ResearchedMove("Core Vacuum & Breath Hold", "Stamina & Breath Control", ExerciseAnimationType.PLANK_HOLD, "35s", true, 3, 0f, "Steady deep diaphragmatic breaths while braced.", "Gym Mat")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Barbell & Bench Hip Thrust", "Pelvic Floor & Glute Power", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 30f, "Hold 2s top squeeze while syncing exhale with pelvic lift.", "Bench • Barbell"),
                ResearchedMove("Dumbbell Sumo Squat", "Pelvic & Hip Stability", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 18f, "Wide stance with 1s bottom pause for deep hip-pelvic stabilization.", "Wide-Stance Dumbbell"),
                ResearchedMove("Kegel & Reverse Crunch Hold", "Endurance Control", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "45s", true, 3, 0f, "Steady rhythm alternating 5s contractions with full relaxation.", "Gym Mat"),
                ResearchedMove("Forearm Front Plank Hold", "Core & Breath Stamina", ExerciseAnimationType.PLANK_HOLD, "45s", true, 3, 0f, "Slow 4-second nasal inhales and 6-second controlled exhales.", "Gym Mat")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Barbell & Bench Hip Thrust", "Heavy Pelvic-Glute Drive", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 4, 50f, "Explosive hip drive with rock-solid pelvic-floor control.", "Bench • Barbell"),
                ResearchedMove("Standing Cable Glute Kickback", "Unilateral Pelvic Balance", ExerciseAnimationType.FORWARD_LUNGES, "15", false, 3, 12f, "Keep pelvis square while driving cleanly through upper glute.", "Low Cable Cuff"),
                ResearchedMove("Hanging Knee Raises", "Deep Lower-Core Stamina", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "15", false, 4, 0f, "Slow controlled pelvic tuck with zero hip swing.", "Pull-Up / Dip Bar"),
                ResearchedMove("Forearm Front Plank Hold", "Deep Core & Breath Lock", ExerciseAnimationType.PLANK_HOLD, "50s", true, 4, 0f, "Hold rigid straight-line brace while maintaining calm diaphragmatic breath.", "Gym Mat")
            )
        }

        MuscleGroupKey.ATHLETIC_STAMINA -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Sled 45° Leg Press", "Legs & Cardiac Output", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 45f, "Continuous smooth leg drive — inhale down, exhale driving through heels without locking knees.", "45° Leg Press Sled"),
                ResearchedMove("Seated Cable Row", "Upper-Back Aerobic Pull", ExerciseAnimationType.SEATED_CABLE_ROW, "15", false, 3, 28f, "Sit tall and row briskly to lower ribs to shunt blood cleanly between legs and upper body.", "Low Cable Row"),
                ResearchedMove("Flat Dumbbell Bench Press", "Upper Push Endurance", ExerciseAnimationType.INCLINE_DB_PRESS, "14", false, 3, 14f, "Controlled steady pressing cadence paired with active 45s nasal recovery.", "Flat Bench • Dumbbells"),
                ResearchedMove("Dumbbell Goblet Squat", "Full-Body Work Capacity", ExerciseAnimationType.BODYWEIGHT_SQUATS, "14", false, 3, 12f, "Hold dumbbell at chest and maintain an unbroken rhythmic squat cadence.", "Single Dumbbell"),
                ResearchedMove("Forearm Front Plank Hold", "Diaphragmatic Core Stamina", ExerciseAnimationType.PLANK_HOLD, "35s", true, 3, 0f, "Brace straight-line posture while slowing your breath rate under elevated heart rate.", "Gym Mat")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Dumbbell Goblet Squat", "Lower-Body Stamina Engine", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 4, 16f, "Deep continuous squat cadence building leg endurance and oxygen uptake.", "Heavy Dumbbell"),
                ResearchedMove("Seated Cable Row", "Upper Pull Work Capacity", ExerciseAnimationType.SEATED_CABLE_ROW, "14", false, 4, 36f, "Crisp upper-back pulls keeping posture proud as heart rate climbs.", "Low Cable Row"),
                ResearchedMove("30° Incline Dumbbell Press", "Upper Push Stamina", ExerciseAnimationType.INCLINE_DB_PRESS, "14", false, 3, 14f, "Smooth full-range upper-body pressing with brisk 45s rest intervals.", "30° Bench • Dumbbells"),
                ResearchedMove("Dumbbell Reverse Lunges", "Stride & Lung Endurance", ExerciseAnimationType.FORWARD_LUNGES, "14", false, 3, 10f, "Step back cleanly and drive through front heel with steady rhythmic breathing.", "Dumbbells"),
                ResearchedMove("Plank Shoulder Taps", "Core Conditioning Lock", ExerciseAnimationType.PLANK_HOLD, "40s", true, 3, 0f, "Lock hips level while controlling breathing under athletic fatigue.", "Gym Turf")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Dumbbell Bulgarian Split Squat", "High-Output Leg Stamina", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 4, 14f, "Unilateral leg drive building peak VO2 and local muscular stamina.", "Bench • Dumbbells"),
                ResearchedMove("Wide-Grip Cable Lat Pulldown", "Upper Pull Density", ExerciseAnimationType.LAT_PULLDOWN, "14", false, 4, 44f, "Full overhead lat stretch to collarbone keeping upper-body output dense.", "Cable Lat Tower"),
                ResearchedMove("Flat Dumbbell Bench Press", "Horizontal Push Density", ExerciseAnimationType.INCLINE_DB_PRESS, "12", false, 4, 20f, "Dense 12-rep pressing sets with disciplined 45s aerobic recovery.", "Flat Bench • Heavy DBs"),
                ResearchedMove("Dumbbell Romanian Deadlift", "Posterior-Chain Stamina", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 20f, "Hinge hips cleanly with braced flat spine to build posterior work capacity.", "Heavy Dumbbells"),
                ResearchedMove("Plank Shoulder Taps", "Athletic Core Finisher", ExerciseAnimationType.PLANK_HOLD, "50s", true, 4, 0f, "Zero hip sway — lock anti-rotation core stability at peak heart rate.", "Gym Turf")
            )
        }

        MuscleGroupKey.FULL_BODY -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Sled 45° Leg Press", "Lower-Body Base", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 45f, "Smooth full-foot drive building leg foundation safely.", "45° Leg Press"),
                ResearchedMove("Flat Dumbbell Bench Press", "Upper Push", ExerciseAnimationType.INCLINE_DB_PRESS, "12", false, 3, 16f, "Controlled dumbbell press on flat bench for balanced chest strength.", "Flat Bench • Dumbbells"),
                ResearchedMove("Wide-Grip Cable Lat Pulldown", "Upper Pull", ExerciseAnimationType.LAT_PULLDOWN, "12", false, 3, 32f, "Pull bar smoothly to upper chest.", "Cable Lat Tower"),
                ResearchedMove("Kneeling Cable Rope Crunch", "Core Control", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "15", false, 3, 18f, "Slow controlled rib-to-pelvis ab crunch.", "High Cable Rope")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Dumbbell Goblet Squat", "Legs & Core", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 4, 18f, "Full depth with tall chest.", "Dumbbells"),
                ResearchedMove("30° Incline Dumbbell Press", "Upper Push", ExerciseAnimationType.INCLINE_DB_PRESS, "10", false, 4, 16f, "Controlled stretch and strong press.", "30° Bench • DBs"),
                ResearchedMove("Seated Cable Row", "Upper Pull", ExerciseAnimationType.SEATED_CABLE_ROW, "12", false, 4, 38f, "Full shoulder-blade squeeze.", "Low Cable Row"),
                ResearchedMove("Cable Lateral Raise", "Shoulder Width", ExerciseAnimationType.CABLE_LATERAL_RAISE, "14", false, 3, 7.5f, "Smooth sweep to shoulder height.", "Cable Station")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Dumbbell Bulgarian Split Squat", "Unilateral Legs", ExerciseAnimationType.FORWARD_LUNGES, "10", false, 4, 14f, "Deep controlled front-leg drive.", "Bench • Heavy DBs"),
                ResearchedMove("Flat Dumbbell Bench Press", "Heavy Push", ExerciseAnimationType.INCLINE_DB_PRESS, "8", false, 4, 24f, "1s bottom pause, explosive drive.", "Flat Bench • DBs"),
                ResearchedMove("Wide-Grip Cable Lat Pulldown", "Heavy Pull", ExerciseAnimationType.LAT_PULLDOWN, "10", false, 4, 48f, "Full lat stretch to collarbone.", "Lat Pulldown"),
                ResearchedMove("Dumbbell Romanian Deadlift", "Posterior Chain", ExerciseAnimationType.BODYWEIGHT_SQUATS, "10", false, 4, 22f, "Hinge cleanly with flat neutral back.", "Heavy Dumbbells")
            )
        }
    }

    /**
     * 100% Pure No-Equipment Home Bodyweight Rosters (floor, wall, sturdy chair/step ONLY).
     * NEVER contains dumbbells, barbells, cables, machines, or pull-up bars!
     */
    private fun homeMovesFor(
        group: MuscleGroupKey,
        level: ExperienceLevel,
        isOverweightOrObese: Boolean
    ): List<ResearchedMove> = when (group) {
        MuscleGroupKey.CHEST -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Wall Push-Ups", "Mid Chest Intro", ExerciseAnimationType.INCLINE_PUSH_UPS, "12", false, 3, 0f, "Keep body rigid from head to heel and lower chest smoothly toward wall.", "No Equipment • Wall"),
                ResearchedMove("Elevated Incline Push-Ups", "Lower & Mid Chest", ExerciseAnimationType.INCLINE_PUSH_UPS, "10", false, 3, 0f, "Hands on sturdy table or couch edge; lower slowly with 45° elbows.", "No Equipment • Counter/Chair"),
                ResearchedMove("Kneeling Push-Ups", "Chest Strength Build", ExerciseAnimationType.KNEE_PUSH_UPS, "10", false, 3, 0f, "Straight line from knees to shoulders — full chest control.", "No Equipment • Floor"),
                ResearchedMove("Floor Tricep Dips", "Triceps Finish", ExerciseAnimationType.TRICEP_DIPS, "12", false, 3, 0f, "Fingers toward heels, bend elbows smoothly behind you.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Tempo Standard Push-Ups", "Mid Chest", ExerciseAnimationType.STANDARD_PUSH_UPS, "12", false, 4, 0f, "Lower for 3 full seconds, touch chest gently, drive up crisp.", "No Equipment • Floor"),
                ResearchedMove("Decline Push-Ups", "Upper Chest", ExerciseAnimationType.STANDARD_PUSH_UPS, "10", false, 4, 0f, "Elevate feet on sturdy chair/couch to target upper clavicular chest.", "No Equipment • Chair"),
                ResearchedMove("Diamond Close-Grip Push-Ups", "Inner Chest & Triceps", ExerciseAnimationType.STANDARD_PUSH_UPS, "10", false, 3, 0f, "Keep elbows tucked smoothly past ribs to squeeze inner pecs.", "No Equipment • Floor"),
                ResearchedMove("Chair Tricep Dips", "Lower Chest & Lockout", ExerciseAnimationType.TRICEP_DIPS, "12", false, 3, 0f, "Keep hips close to sturdy chair edge and lower to 90°.", "No Equipment • Chair")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Archer Push-Ups", "Unilateral Heavy Chest", ExerciseAnimationType.STANDARD_PUSH_UPS, "10", false, 4, 0f, "Shift bodyweight over one working arm while keeping assisting arm straight.", "No Equipment • Floor"),
                ResearchedMove("Wide-Span Tempo Push-Ups", "Full Pec Stretch Overload", ExerciseAnimationType.STANDARD_PUSH_UPS, "14", false, 4, 0f, "3s slow eccentric stretch with 1s bottom pause and crisp press.", "No Equipment • Floor"),
                ResearchedMove("Diamond Close-Grip Push-Ups", "Triceps & Inner Pec Burn", ExerciseAnimationType.STANDARD_PUSH_UPS, "12", false, 4, 0f, "Slow 3s descent into explosive crisp press.", "No Equipment • Floor"),
                ResearchedMove("Chair Chest-Lean Dips", "Lower Chest & Lockout", ExerciseAnimationType.TRICEP_DIPS, "14", false, 4, 0f, "Lean chest lightly forward over sturdy chair edge for deep lower-pec tension.", "No Equipment • Chair")
            )
        }

        MuscleGroupKey.BACK -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Doorframe Lat Rows", "Lat Width", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 3, 0f, "Grip sturdy doorframe, lean back cleanly, and pull chest forward.", "No Equipment • Doorframe"),
                ResearchedMove("Upper-Back Scapular Openers", "Mid Back & Posture", ExerciseAnimationType.COBRA_STRETCH, "15", false, 3, 0f, "Squeeze shoulder blades down and back for 2s each rep.", "No Equipment • Floor"),
                ResearchedMove("Bent-Knee Mid-Back Floor Rows", "Rhomboids & Rear Delts", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 3, 0f, "Drive elbows smoothly into floor to lift upper back with control.", "No Equipment • Floor"),
                ResearchedMove("Spine Cobra Back Extensions", "Lower Back & Posture", ExerciseAnimationType.COBRA_STRETCH, "12", false, 3, 0f, "Lift chest smoothly using back muscles without pushing hard with hands.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Table Inverted Rows", "Full Back Thickness", ExerciseAnimationType.DOORFRAME_ROW, "10", false, 4, 0f, "Lie under a sturdy table, grip edge firmly, pull sternum to edge.", "No Equipment • Sturdy Table"),
                ResearchedMove("Doorframe Single-Arm Lat Rows", "Lat Taper", ExerciseAnimationType.DOORFRAME_ROW, "10", false, 4, 0f, "Lean deeper into doorway and drive working elbow straight to hip.", "No Equipment • Doorframe"),
                ResearchedMove("Bent-Knee Mid-Back Squeeze Rows", "Mid-Back Density", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 3, 0f, "Hold 2 full seconds at peak shoulder-blade squeeze.", "No Equipment • Floor"),
                ResearchedMove("Forearm Front Plank Hold", "Spinal Bracing", ExerciseAnimationType.PLANK_HOLD, "40s", true, 3, 0f, "Brace entire posterior & core line tight.", "No Equipment • Floor")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Elevated Feet Table Rows", "Heavy Bodyweight Pull", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 4, 0f, "Prop heels on chair while rowing under sturdy table for maximum load.", "No Equipment • Table & Chair"),
                ResearchedMove("Doorframe Single-Arm Lat Rows", "Unilateral Heavy Pull", ExerciseAnimationType.DOORFRAME_ROW, "10", false, 4, 0f, "Deep lean, 3s eccentric lowering on every rep.", "No Equipment • Doorframe"),
                ResearchedMove("Bent-Knee Mid-Back Squeeze Rows", "Upper Back Control", ExerciseAnimationType.DOORFRAME_ROW, "15", false, 4, 0f, "Slow tempo squeeze targeting rhomboids and rear delts.", "No Equipment • Floor"),
                ResearchedMove("Plank Shoulder Taps", "Anti-Rotation Back/Core", ExerciseAnimationType.PLANK_HOLD, "45s", true, 3, 0f, "Keep shoulders packed down with zero hip twist.", "No Equipment • Floor")
            )
        }

        MuscleGroupKey.SHOULDERS -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Wall Push-Ups", "Front Shoulder Control", ExerciseAnimationType.INCLINE_PUSH_UPS, "14", false, 3, 0f, "Slow press keeping shoulders down away from ears.", "No Equipment • Wall"),
                ResearchedMove("Incline Pike Shoulder Hold", "Overhead Stability", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "25s", true, 3, 0f, "Hands on chair/couch, hips high, press tall through shoulders.", "No Equipment • Chair"),
                ResearchedMove("Upper-Back Scapular Openers", "Rear Delt Posture", ExerciseAnimationType.COBRA_STRETCH, "15", false, 3, 0f, "Squeeze rear delts smoothly on every rep.", "No Equipment • Floor"),
                ResearchedMove("Plank Shoulder Taps", "Shoulder Stability", ExerciseAnimationType.PLANK_HOLD, "30s", true, 3, 0f, "Slow alternating taps from knees or toes.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Pike Shoulder Press", "Vertical Deltoid Press", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "10", false, 4, 0f, "Hips high in inverted V, lower crown of head cleanly forward of hands.", "No Equipment • Floor"),
                ResearchedMove("Decline Push-Ups", "Front & Mid Delts", ExerciseAnimationType.STANDARD_PUSH_UPS, "12", false, 4, 0f, "Feet elevated on chair to shift load directly onto shoulders.", "No Equipment • Chair"),
                ResearchedMove("Plank Shoulder Taps", "Deltoid Endurance", ExerciseAnimationType.PLANK_HOLD, "40s", true, 3, 0f, "Control every tap without rocking hips.", "No Equipment • Floor"),
                ResearchedMove("Bent-Knee Mid-Back Squeeze Rows", "Rear Delt Balance", ExerciseAnimationType.DOORFRAME_ROW, "14", false, 3, 0f, "Keep elbows high and squeeze rear shoulders 1s.", "No Equipment • Floor")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Wall Handstand Hold & Press", "Inverted Shoulder Power", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "35s", true, 4, 0f, "Stack hips cleanly above wrists against wall and press tall.", "No Equipment • Wall"),
                ResearchedMove("Pseudo-Planche Push-Ups", "Front Delt Overload", ExerciseAnimationType.STANDARD_PUSH_UPS, "10", false, 4, 0f, "Shift shoulders well ahead of wrists for intense deltoid tension.", "No Equipment • Floor"),
                ResearchedMove("Chair Shoulder-Lean Dips", "Deltoid & Tricep Strength", ExerciseAnimationType.TRICEP_DIPS, "14", false, 4, 0f, "Controlled 3s lowering with strong overhead shoulder packing.", "No Equipment • Chair"),
                ResearchedMove("Plank Shoulder Taps", "High-Tension Finisher", ExerciseAnimationType.PLANK_HOLD, "50s", true, 3, 0f, "Strict hollow body with deliberate slow taps.", "No Equipment • Floor")
            )
        }

        MuscleGroupKey.ARMS -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Floor Tricep Dips", "Triceps Foundation", ExerciseAnimationType.TRICEP_DIPS, "12", false, 3, 0f, "Sit with knees bent, lift hips slightly, bend elbows back cleanly.", "No Equipment • Floor"),
                ResearchedMove("Elevated Incline Push-Ups", "Arm Pressing Base", ExerciseAnimationType.INCLINE_PUSH_UPS, "12", false, 3, 0f, "Hands slightly narrower than shoulders to load triceps.", "No Equipment • Chair/Table"),
                ResearchedMove("Doorframe Lat Rows", "Biceps & Pull Grip", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 3, 0f, "Focus on curling forearms cleanly as you pull chest toward frame.", "No Equipment • Doorframe"),
                ResearchedMove("Forearm Front Plank Hold", "Arm & Wrist Endurance", ExerciseAnimationType.PLANK_HOLD, "30s", true, 3, 0f, "Press forearms actively into floor.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Diamond Close-Grip Push-Ups", "Triceps Mass", ExerciseAnimationType.STANDARD_PUSH_UPS, "12", false, 4, 0f, "Hands close under chest, 2s lower, crisp lockout.", "No Equipment • Floor"),
                ResearchedMove("Chair Tricep Dips", "Triceps Deep Range", ExerciseAnimationType.TRICEP_DIPS, "12", false, 4, 0f, "Straighten legs further out to increase bodyweight load.", "No Equipment • Chair"),
                ResearchedMove("Table Inverted Rows", "Underhand Biceps Pull", ExerciseAnimationType.DOORFRAME_ROW, "10", false, 4, 0f, "Use underhand palms-up grip on sturdy table edge to isolate biceps.", "No Equipment • Sturdy Table"),
                ResearchedMove("Plank Shoulder Taps", "Arm Stability Burn", ExerciseAnimationType.PLANK_HOLD, "40s", true, 3, 0f, "Lock supporting elbow strong while tapping opposite shoulder.", "No Equipment • Floor")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Diamond Close-Grip Push-Ups", "Tempo Triceps Overload", ExerciseAnimationType.STANDARD_PUSH_UPS, "15", false, 4, 0f, "3s eccentric drop with 1s bottom pause.", "No Equipment • Floor"),
                ResearchedMove("Elevated Feet Table Rows", "Heavy Biceps Chin-Grip", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 4, 0f, "Underhand palms-up grip with heels elevated on chair.", "No Equipment • Table & Chair"),
                ResearchedMove("Chair Tricep Dips", "Slow Eccentric Dips", ExerciseAnimationType.TRICEP_DIPS, "15", false, 4, 0f, "3s lowering to 90°, crisp explosive press.", "No Equipment • Chair"),
                ResearchedMove("Pike Shoulder Press", "Overhead Triceps & Delts", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "12", false, 3, 0f, "Deep crown-to-floor stretch into full tricep lockout.", "No Equipment • Floor")
            )
        }

        MuscleGroupKey.LEGS -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Bodyweight Squats", "Quads & Glutes", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 0f, "Sit hips back smoothly to chair height and drive through mid-foot.", "No Equipment • Floor"),
                ResearchedMove("Floor Glute Bridge", "Hamstrings & Glutes", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 0f, "Dig heels into mat and squeeze glutes 2s at top.", "No Equipment • Floor"),
                ResearchedMove("Supported Step Lunges", "Single-Leg Balance", ExerciseAnimationType.FORWARD_LUNGES, "10", false, 3, 0f, "Touch wall or chair lightly for balance and lower gently.", "No Equipment • Floor"),
                ResearchedMove("Standing Calf Raises", "Calves & Ankle Power", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 0f, "Rise tall on toes and pause 1s at peak.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Bodyweight Squats", "Tempo Quad Volume", ExerciseAnimationType.BODYWEIGHT_SQUATS, "16", false, 4, 0f, "3s slow lower below parallel, crisp stand-up.", "No Equipment • Floor"),
                ResearchedMove("Reverse Lunges", "Knee-Safe Quads & Glutes", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 4, 0f, "Step straight back and drive powerfully through front heel.", "No Equipment • Floor"),
                ResearchedMove("Bulgarian Split Squats", "Single-Leg Power", ExerciseAnimationType.FORWARD_LUNGES, "10", false, 3, 0f, "Back foot on chair/couch, drop cleanly into front quad.", "No Equipment • Chair"),
                ResearchedMove("Standing Calf Raises", "Single-Leg Calf Burn", ExerciseAnimationType.BODYWEIGHT_SQUATS, "18", false, 3, 0f, "Full range of motion with 1s top squeeze.", "No Equipment • Step/Floor")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Box-Supported Pistol Squats", "Elite Single-Leg Quads", ExerciseAnimationType.BODYWEIGHT_SQUATS, "8", false, 4, 0f, "Lower smoothly on one leg to tap chair, then stand without momentum.", "No Equipment • Chair"),
                ResearchedMove("Tempo Deep Bodyweight Squats", "1.5-Rep Quad Overload", ExerciseAnimationType.BODYWEIGHT_SQUATS, "18", false, 4, 0f, "Drop deep, pulse halfway, drop again, then drive tall.", "No Equipment • Floor"),
                ResearchedMove("Walking Lunges", "High-Volume Leg Endurance", ExerciseAnimationType.FORWARD_LUNGES, "16", false, 4, 0f, "Long controlled strides keeping front knee stacked over ankle.", "No Equipment • Floor"),
                ResearchedMove("Standing Calf Raises", "Slow-Tempo Calves", ExerciseAnimationType.BODYWEIGHT_SQUATS, "20", false, 4, 0f, "2s squeeze at top, 3s slow lower.", "No Equipment • Floor")
            )
        }

        MuscleGroupKey.GLUTES -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Floor Glute Bridge", "Glute Foundation", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 0f, "Drive heels into mat and squeeze glutes 2s at top.", "No Equipment • Floor"),
                ResearchedMove("Standing Hip Abductions", "Outer Hips & Glute Med", ExerciseAnimationType.FORWARD_LUNGES, "15", false, 3, 0f, "Steady torso near wall, sweep leg smoothly out to side.", "No Equipment • Wall"),
                ResearchedMove("Standing Glute Kickbacks", "Upper Glute Shelf", ExerciseAnimationType.FORWARD_LUNGES, "14", false, 3, 0f, "Keep ribs down and squeeze upper glute at peak.", "No Equipment • Floor"),
                ResearchedMove("Bodyweight Squats", "Wide-Stance Glute Base", ExerciseAnimationType.BODYWEIGHT_SQUATS, "14", false, 3, 0f, "Toes slightly out, press knees wide as you rise.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Elevated Glute Hip Thrust", "High-Range Glutes", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 4, 0f, "Upper back against sturdy couch/chair, hold 2s top squeeze.", "No Equipment • Couch/Chair"),
                ResearchedMove("Reverse Lunges", "Glute-Biased Lunge", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 4, 0f, "Slight forward torso lean to stretch and fire front glute.", "No Equipment • Floor"),
                ResearchedMove("Standing Hip Abductions", "Side Hip Curve", ExerciseAnimationType.FORWARD_LUNGES, "16", false, 3, 0f, "Pause 1s at peak outward lift on every rep.", "No Equipment • Floor"),
                ResearchedMove("Standing Glute Kickbacks", "Upper Glute Finish", ExerciseAnimationType.FORWARD_LUNGES, "15", false, 3, 0f, "Controlled 2s lower without swinging torso.", "No Equipment • Floor")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Elevated Glute Hip Thrust", "Single-Leg Tempo Thrust", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 4, 0f, "Single-leg or 3s paused hip thrust against couch for intense burn.", "No Equipment • Couch/Chair"),
                ResearchedMove("Bulgarian Split Squats", "Deep Glute Stretch", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 4, 0f, "Long stride, hinge slightly forward at hip, drive through heel.", "No Equipment • Chair"),
                ResearchedMove("Standing Hip Abductions", "High-Tension Outer Hip", ExerciseAnimationType.FORWARD_LUNGES, "20", false, 4, 0f, "No rest at bottom — constant outer-glute tension.", "No Equipment • Floor"),
                ResearchedMove("Standing Glute Kickbacks", "Slow Peak Squeeze", ExerciseAnimationType.FORWARD_LUNGES, "18", false, 4, 0f, "2s peak squeeze on every single rep.", "No Equipment • Floor")
            )
        }

        MuscleGroupKey.ABS_CORE -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Abdominal Floor Crunches", "Upper Abs", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "14", false, 3, 0f, "Exhale as ribs curl smoothly toward pelvis — zero neck pulling.", "No Equipment • Floor"),
                ResearchedMove("Reverse Crunches", "Lower Abs", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "12", false, 3, 0f, "Curl tailbone gently off mat with knees bent.", "No Equipment • Floor"),
                ResearchedMove("Forearm Front Plank Hold", "Deep Core Brace", ExerciseAnimationType.PLANK_HOLD, "30s", true, 3, 0f, "Straight rigid body line from shoulders to heels.", "No Equipment • Floor"),
                ResearchedMove("Core Vacuum Hold", "Waist Tightening", ExerciseAnimationType.PLANK_HOLD, "30s", true, 3, 0f, "Draw navel gently inward while breathing calmly.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Lying Straight Leg Raises", "Lower Abs", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "12", false, 4, 0f, "Glue lower back to floor and lower straight legs slowly.", "No Equipment • Floor"),
                ResearchedMove("Abdominal Floor Crunches", "Tempo Upper Abs", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "18", false, 4, 0f, "1s pause at top crunch on every rep.", "No Equipment • Floor"),
                ResearchedMove("Plank Shoulder Taps", "Obliques & Anti-Rotation", ExerciseAnimationType.PLANK_HOLD, "40s", true, 4, 0f, "Lock hips completely still while tapping opposite shoulders.", "No Equipment • Floor"),
                ResearchedMove("Reverse Crunches", "Lower Core Burn", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "15", false, 3, 0f, "Slow 3s lowering phase.", "No Equipment • Floor")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Dragon-Flag Negative Leg Raises", "Elite Full Core", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "10", false, 4, 0f, "Lower rigid body line slowly for 4 full seconds with zero arch.", "No Equipment • Floor"),
                ResearchedMove("Seated Floor L-Sit Dip Hold", "Hip Flexors & Lower Abs", ExerciseAnimationType.TRICEP_DIPS, "25s", true, 4, 0f, "Hands beside thighs, press shoulders down and float heels off floor.", "No Equipment • Floor"),
                ResearchedMove("Plank Shoulder Taps", "High-Tension Obliques", ExerciseAnimationType.PLANK_HOLD, "50s", true, 4, 0f, "Narrow feet stance for maximum anti-rotation demand.", "No Equipment • Floor"),
                ResearchedMove("Core Vacuum & Power Plank", "Deep Transverse Finish", ExerciseAnimationType.PLANK_HOLD, "50s", true, 3, 0f, "Maximum full-body hollow tension.", "No Equipment • Floor")
            )
        }

        MuscleGroupKey.FAT_BURN -> {
            if (level == ExperienceLevel.NEW_BEGINNER || isOverweightOrObese) {
                listOf(
                    ResearchedMove("Step-Out Low-Impact Jacks", "Zero-Jump Heart Rate", ExerciseAnimationType.JUMPING_JACKS, "40s", true, 3, 0f, "Brisk stepping rhythm with overhead arms — zero knee pounding.", "No Equipment • Floor"),
                    ResearchedMove("Bodyweight Squats", "Large-Muscle Burn", ExerciseAnimationType.BODYWEIGHT_SQUATS, "14", false, 3, 0f, "Steady controlled squats firing quads and glutes.", "No Equipment • Floor"),
                    ResearchedMove("Elevated Incline Push-Ups", "Upper Metabolic Push", ExerciseAnimationType.INCLINE_PUSH_UPS, "12", false, 3, 0f, "Hands on sturdy table/couch for crisp breathing tempo.", "No Equipment • Chair"),
                    ResearchedMove("Forearm Front Plank Hold", "Waist Tightening", ExerciseAnimationType.PLANK_HOLD, "30s", true, 3, 0f, "Brace stomach flat and breathe steadily.", "No Equipment • Floor")
                )
            } else if (level == ExperienceLevel.BEGINNER_JOINT_SAFE) {
                listOf(
                    ResearchedMove("Jumping Jacks", "Cardio Ignition", ExerciseAnimationType.JUMPING_JACKS, "45s", true, 4, 0f, "Light crisp landings on balls of feet.", "No Equipment • Floor"),
                    ResearchedMove("Bodyweight Squats", "Metabolic Leg Drive", ExerciseAnimationType.BODYWEIGHT_SQUATS, "18", false, 4, 0f, "Crisp nonstop rhythm keeping heart rate high.", "No Equipment • Floor"),
                    ResearchedMove("Tempo Standard Push-Ups", "Upper-Body Burn", ExerciseAnimationType.STANDARD_PUSH_UPS, "14", false, 4, 0f, "Clean chest-to-floor reps with short rest.", "No Equipment • Floor"),
                    ResearchedMove("Reverse Lunges", "Posterior Fat Burn", ExerciseAnimationType.FORWARD_LUNGES, "14", false, 3, 0f, "Alternating legs smoothly at steady pace.", "No Equipment • Floor")
                )
            } else {
                listOf(
                    ResearchedMove("Star-Jump Conditioning", "High-Output Cardio", ExerciseAnimationType.JUMPING_JACKS, "45s", true, 4, 0f, "Explosive athletic rhythm with soft knee absorption.", "No Equipment • Floor"),
                    ResearchedMove("Bulgarian Split Squats", "Metabolic Single-Leg", ExerciseAnimationType.FORWARD_LUNGES, "14", false, 4, 0f, "High-demand single-leg work driving massive burn.", "No Equipment • Chair"),
                    ResearchedMove("Decline Push-Ups", "Upper Density", ExerciseAnimationType.STANDARD_PUSH_UPS, "15", false, 4, 0f, "Elevated feet push-ups maintaining high heart rate.", "No Equipment • Chair"),
                    ResearchedMove("Plank Shoulder Taps", "Core Metabolic Lock", ExerciseAnimationType.PLANK_HOLD, "50s", true, 4, 0f, "Brisk controlled core stabilizer finisher.", "No Equipment • Floor")
                )
            }
        }

        MuscleGroupKey.CALISTHENICS -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Elevated Incline Push-Ups", "Calisthenics Push Line", ExerciseAnimationType.INCLINE_PUSH_UPS, "12", false, 3, 0f, "Hollow body line on chair/table — zero sagging hips.", "No Equipment • Chair"),
                ResearchedMove("Doorframe Lat Rows", "No-Bar Pulling Base", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 3, 0f, "Build pulling strength anywhere using a sturdy doorframe.", "No Equipment • Doorframe"),
                ResearchedMove("Floor Tricep Dips", "Support Strength", ExerciseAnimationType.TRICEP_DIPS, "12", false, 3, 0f, "Press shoulders down tall away from ears.", "No Equipment • Floor"),
                ResearchedMove("Forearm Front Plank Hold", "Hollow Body Line", ExerciseAnimationType.PLANK_HOLD, "35s", true, 3, 0f, "Tuck tailbone and hold clean gymnastics line.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Archer Push-Ups", "Unilateral Calisthenics Push", ExerciseAnimationType.STANDARD_PUSH_UPS, "10", false, 4, 0f, "Shift weight cleanly onto one pressing arm each rep.", "No Equipment • Floor"),
                ResearchedMove("Table Inverted Rows", "No-Bar Horizontal Pull", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 4, 0f, "Body straight under sturdy table, chest to edge.", "No Equipment • Sturdy Table"),
                ResearchedMove("Wall Handstand Hold & Press", "Overhead Skill", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "30s", true, 4, 0f, "Walk feet up wall and lock shoulders tall.", "No Equipment • Wall"),
                ResearchedMove("Bulgarian Split Squats", "Single-Leg Pistol Prep", ExerciseAnimationType.FORWARD_LUNGES, "10", false, 4, 0f, "Deep single-leg control on sturdy chair.", "No Equipment • Chair")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Pseudo-Planche Push-Ups", "Planche Lean Power", ExerciseAnimationType.STANDARD_PUSH_UPS, "10", false, 4, 0f, "Lean shoulders past wrists with protracted upper back.", "No Equipment • Floor"),
                ResearchedMove("Wall Handstand Hold & Press", "Inverted Strength", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "40s", true, 4, 0f, "Full shoulder stack with controlled partial presses.", "No Equipment • Wall"),
                ResearchedMove("Seated Floor L-Sit Compression", "Floor L-Sit Skill", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "25s", true, 4, 0f, "Push floor down hard and lift locked straight legs.", "No Equipment • Floor"),
                ResearchedMove("Box-Supported Pistol Squats", "Single-Leg Mastery", ExerciseAnimationType.BODYWEIGHT_SQUATS, "8", false, 4, 0f, "Full single-leg squat control tapping chair lightly.", "No Equipment • Chair")
            )
        }

        MuscleGroupKey.POSTURE_MOBILITY -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Wall Push-Ups", "Scapular Control", ExerciseAnimationType.INCLINE_PUSH_UPS, "12", false, 3, 0f, "Protract and retract shoulder blades smoothly against wall.", "No Equipment • Wall"),
                ResearchedMove("Thoracic Pike-to-Cobra Flow", "Spine Decompression", ExerciseAnimationType.COBRA_STRETCH, "35s", true, 3, 0f, "Lengthen spine and open chest cleanly on every exhale.", "No Equipment • Floor"),
                ResearchedMove("Dynamic Chest & Posture Opener", "Shoulder Realignment", ExerciseAnimationType.COBRA_STRETCH, "40s", true, 3, 0f, "Sweep arms back smoothly to undo desk posture.", "No Equipment • Standing"),
                ResearchedMove("Runner's Hip Flexor Lunge Stretch", "Hip Release", ExerciseAnimationType.FORWARD_LUNGES, "40s", true, 2, 0f, "Gently tuck hips under for deep hip-flexor lengthening.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Upper-Back Scapular Openers", "Rear-Delt Alignment", ExerciseAnimationType.COBRA_STRETCH, "15", false, 3, 0f, "Squeeze shoulder blades down and back for 2s each rep.", "No Equipment • Floor"),
                ResearchedMove("Kneeling Lat Lengthening Stretch", "Overhead Mobility", ExerciseAnimationType.COBRA_STRETCH, "40s", true, 3, 0f, "Sink hips back gently to open shoulders and upper spine.", "No Equipment • Floor"),
                ResearchedMove("Dynamic Chest & Posture Opener", "Anterior Chest Release", ExerciseAnimationType.COBRA_STRETCH, "40s", true, 3, 0f, "Keep ribs tucked while opening tight pectoral muscles.", "No Equipment • Standing"),
                ResearchedMove("Overhead Shoulder & Tricep Stretch", "Shoulder Capsule", ExerciseAnimationType.COBRA_STRETCH, "40s", true, 2, 0f, "Breathe steadily as arms lengthen overhead.", "No Equipment • Standing")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Doorframe Lat Rows", "Active Posture Pulling", ExerciseAnimationType.DOORFRAME_ROW, "14", false, 4, 0f, "Pull shoulder blades tightly together to reinforce upright posture.", "No Equipment • Doorframe"),
                ResearchedMove("Thoracic Pike-to-Cobra Flow", "Deep Spine Extension", ExerciseAnimationType.COBRA_STRETCH, "45s", true, 3, 0f, "Flow cleanly between deep pike stretch and tall cobra lift.", "No Equipment • Floor"),
                ResearchedMove("Spine Cobra Back Extensions", "Erector Endurance", ExerciseAnimationType.COBRA_STRETCH, "15", false, 3, 0f, "Lift chest smoothly using upper-back muscles with minimal hand pressure.", "No Equipment • Floor"),
                ResearchedMove("Runner's Hip Flexor Lunge Stretch", "Deep Hip Opening", ExerciseAnimationType.FORWARD_LUNGES, "45s", true, 3, 0f, "Deep lunge posture stretch releasing lower-back tension.", "No Equipment • Floor")
            )
        }

        MuscleGroupKey.PELVIC_STAMINA -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Floor Glute Bridge", "Pelvic Floor Synergy", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 0f, "Lift pelvic floor smoothly on exhale as hips rise.", "No Equipment • Floor"),
                ResearchedMove("Kegel & Reverse Crunch Hold", "Deep Pelvic Stamina", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "35s", true, 3, 0f, "5s controlled lift + 5s full relaxation with calm breath.", "No Equipment • Floor"),
                ResearchedMove("Core Vacuum Hold", "Breath & Diaphragm", ExerciseAnimationType.PLANK_HOLD, "35s", true, 3, 0f, "Slow 4-second inhale, 6-second controlled exhale.", "No Equipment • Floor"),
                ResearchedMove("Runner's Hip Flexor Lunge Stretch", "Pelvic Blood Flow", ExerciseAnimationType.FORWARD_LUNGES, "40s", true, 2, 0f, "Release tight hip flexors restricting pelvic mobility.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Elevated Glute Hip Thrust", "High-Range Pelvic Power", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 0f, "Upper back on sturdy couch/chair, sync exhale with pelvic lift.", "No Equipment • Couch/Chair"),
                ResearchedMove("Kegel & Reverse Crunch Hold", "Pelvic Control", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "45s", true, 3, 0f, "Controlled 5s hold + 5s release with calm nasal cadence.", "No Equipment • Floor"),
                ResearchedMove("Standing Hip Abductions", "Pelvic-Hip Stability", ExerciseAnimationType.FORWARD_LUNGES, "16", false, 3, 0f, "Steady torso near wall, squeeze outer hip cleanly.", "No Equipment • Wall"),
                ResearchedMove("Forearm Front Plank Hold", "Core & Breath Stamina", ExerciseAnimationType.PLANK_HOLD, "45s", true, 3, 0f, "Brace gently while maintaining slow diaphragmatic breathing.", "No Equipment • Floor")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Elevated Glute Hip Thrust", "Single-Leg Pelvic Drive", ExerciseAnimationType.BODYWEIGHT_SQUATS, "14", false, 4, 0f, "2s top lockout squeeze with focused pelvic-floor engagement.", "No Equipment • Couch/Chair"),
                ResearchedMove("Standing Glute Kickbacks", "Pelvic-Glute Endurance", ExerciseAnimationType.FORWARD_LUNGES, "18", false, 4, 0f, "Keep pelvis square and exhale cleanly on each glute drive.", "No Equipment • Floor"),
                ResearchedMove("Lying Straight Leg Raises", "Deep Lower-Core Control", ExerciseAnimationType.ABDOMINAL_CRUNCHES, "14", false, 4, 0f, "Glue lower back to floor with calm steady exhalation.", "No Equipment • Floor"),
                ResearchedMove("Core Vacuum & Power Plank", "Peak Breath & Stamina", ExerciseAnimationType.PLANK_HOLD, "50s", true, 3, 0f, "Hold deep transverse brace with slow 6-second exhales.", "No Equipment • Floor")
            )
        }

        MuscleGroupKey.ATHLETIC_STAMINA -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Bodyweight Squats", "Lower-Body Oxygen Engine", ExerciseAnimationType.BODYWEIGHT_SQUATS, "15", false, 3, 0f, "Steady unbroken squats pumping blood smoothly through quads and glutes.", "No Equipment • Floor"),
                ResearchedMove("Elevated Incline Push-Ups", "Upper Push Stamina", ExerciseAnimationType.INCLINE_PUSH_UPS, "12", false, 3, 0f, "Hands on sturdy counter or couch edge — continuous smooth pressing cadence.", "No Equipment • Counter/Chair"),
                ResearchedMove("Supported Step Lunges", "Stride & Lung Endurance", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 3, 0f, "Alternating controlled steps keeping chest tall so lungs expand fully.", "No Equipment • Floor"),
                ResearchedMove("Doorframe Lat Rows", "Posture & Pull Stamina", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 3, 0f, "Lean back cleanly and pull chest forward to balance upper-body circulation.", "No Equipment • Doorframe"),
                ResearchedMove("Forearm Front Plank Hold", "Core & Breath Recovery", ExerciseAnimationType.PLANK_HOLD, "35s", true, 3, 0f, "Steady 4-second nasal inhales and exhales while bracing core tight.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Jumping Jacks", "Cardio Pulse Ignition", ExerciseAnimationType.JUMPING_JACKS, "45s", true, 4, 0f, "Light springy landings on balls of feet with steady 2-in / 2-out breathing.", "No Equipment • Floor"),
                ResearchedMove("Bodyweight Squats", "Leg Endurance Engine", ExerciseAnimationType.BODYWEIGHT_SQUATS, "18", false, 4, 0f, "Smooth continuous squats without pausing or locking knees hard at top.", "No Equipment • Floor"),
                ResearchedMove("Tempo Standard Push-Ups", "Upper Push Conditioning", ExerciseAnimationType.STANDARD_PUSH_UPS, "12", false, 3, 0f, "2-second lower, crisp press — shunts circulation between legs and upper body.", "No Equipment • Floor"),
                ResearchedMove("Reverse Lunges", "Athletic Stride Capacity", ExerciseAnimationType.FORWARD_LUNGES, "14", false, 3, 0f, "Step straight back and drive through front heel with tall posture.", "No Equipment • Floor"),
                ResearchedMove("Plank Shoulder Taps", "Core Conditioning Finisher", ExerciseAnimationType.PLANK_HOLD, "40s", true, 3, 0f, "Keep hips rock-steady while controlling your breathing under fatigue.", "No Equipment • Floor")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Jumping Jacks", "High-Output Cardio Engine", ExerciseAnimationType.JUMPING_JACKS, "50s", true, 4, 0f, "Crisp athletic footwork driving heart rate into peak aerobic conditioning.", "No Equipment • Floor"),
                ResearchedMove("Bulgarian Split Squats", "Unilateral Leg Stamina", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 4, 0f, "Back foot on chair — high-demand single-leg oxygen and leg endurance.", "No Equipment • Chair"),
                ResearchedMove("Decline Push-Ups", "Upper Push Density", ExerciseAnimationType.STANDARD_PUSH_UPS, "14", false, 4, 0f, "Feet elevated on chair, brisk controlled pressing maintaining upper output.", "No Equipment • Chair"),
                ResearchedMove("Walking Lunges", "Continuous Stride Stamina", ExerciseAnimationType.FORWARD_LUNGES, "16", false, 4, 0f, "Smooth unbroken strides keeping torso tall and breathing rhythmic.", "No Equipment • Floor"),
                ResearchedMove("Plank Shoulder Taps", "Peak Core Conditioning", ExerciseAnimationType.PLANK_HOLD, "50s", true, 4, 0f, "Zero hip sway while maintaining calm diaphragmatic control.", "No Equipment • Floor")
            )
        }

        MuscleGroupKey.FULL_BODY -> when (level) {
            ExperienceLevel.NEW_BEGINNER -> listOf(
                ResearchedMove("Bodyweight Squats", "Lower-Body Base", ExerciseAnimationType.BODYWEIGHT_SQUATS, "12", false, 3, 0f, "Controlled sit back with tall chest.", "No Equipment • Floor"),
                ResearchedMove("Elevated Incline Push-Ups", "Upper Push", ExerciseAnimationType.INCLINE_PUSH_UPS, "10", false, 3, 0f, "Hands on sturdy table/chair, straight body line.", "No Equipment • Chair"),
                ResearchedMove("Doorframe Lat Rows", "Upper Pull", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 3, 0f, "Pull elbows smoothly past ribs.", "No Equipment • Doorframe"),
                ResearchedMove("Forearm Front Plank Hold", "Core Brace", ExerciseAnimationType.PLANK_HOLD, "30s", true, 3, 0f, "Keep hips level and core tight.", "No Equipment • Floor")
            )
            ExperienceLevel.BEGINNER_JOINT_SAFE -> listOf(
                ResearchedMove("Bodyweight Squats", "Quad & Glute Drive", ExerciseAnimationType.BODYWEIGHT_SQUATS, "16", false, 4, 0f, "Full controlled depth.", "No Equipment • Floor"),
                ResearchedMove("Tempo Standard Push-Ups", "Chest & Arms", ExerciseAnimationType.STANDARD_PUSH_UPS, "12", false, 4, 0f, "3s lower, crisp press.", "No Equipment • Floor"),
                ResearchedMove("Table Inverted Rows", "Back Thickness", ExerciseAnimationType.DOORFRAME_ROW, "10", false, 4, 0f, "Pull sternum cleanly to sturdy table edge.", "No Equipment • Sturdy Table"),
                ResearchedMove("Reverse Lunges", "Single-Leg Balance", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 3, 0f, "Smooth alternating steps.", "No Equipment • Floor")
            )
            ExperienceLevel.INTERMEDIATE -> listOf(
                ResearchedMove("Bulgarian Split Squats", "Heavy Single-Leg", ExerciseAnimationType.FORWARD_LUNGES, "12", false, 4, 0f, "Back foot on chair, deep front-leg drive.", "No Equipment • Chair"),
                ResearchedMove("Archer Push-Ups", "Unilateral Push", ExerciseAnimationType.STANDARD_PUSH_UPS, "10", false, 4, 0f, "Load one chest side deeply per rep.", "No Equipment • Floor"),
                ResearchedMove("Elevated Feet Table Rows", "Heavy Back Pull", ExerciseAnimationType.DOORFRAME_ROW, "12", false, 4, 0f, "Heels elevated on chair while rowing under sturdy table.", "No Equipment • Table & Chair"),
                ResearchedMove("Pike Shoulder Press", "Vertical Shoulders", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "12", false, 4, 0f, "Deep controlled vertical press.", "No Equipment • Floor")
            )
        }
    }

    /**
     * Adapts any standalone Target Muscle Pack or QuickStrikeWorkout to strictly honor:
     * 1. Active Environment (`GYM` vs pure `HOME` no-equipment)
     * 2. Effective per-muscle ExperienceLevel (`Beginner` / `Intermediate` / `Expert`)
     * 3. Any saved permanent exercise swaps ("Always Use This Alternative")
     */
    fun adaptPackForEnvironmentAndLevel(
        workout: QuickStrikeWorkout,
        environment: TrainingEnvironment,
        level: ExperienceLevel,
        isOverweightOrObese: Boolean = false,
        permanentSwaps: Map<String, String> = emptyMap()
    ): List<ApexCoachMovementSpec> {
        // Keep specialized focused sub-goal packs intact (Jawline/Mewing, Voice/Breath, Grip/Forearms,
        // Calves, Hamstrings, Flat Waist Vacuum, Flexibility/Stretch, Height Posture, Zero-Jump, Sleek Arms)
        // while adapting any gym-equipment station cleanly to zero-equipment Home mode when needed!
        val idLower = workout.id.lowercase()
        val isSpecializedFocusedPack =
            "jaw" in idLower || "voice" in idLower || "mewing" in idLower || "rescue_5min" in idLower ||
                "grip" in idLower || "calves" in idLower || "hamstrings" in idLower ||
                "flexibility" in idLower || "evening_stretch" in idLower || "target_ex_height" in idLower ||
                "target_ex_waist" in idLower || "corset_waist" in idLower || "target_ex_kegel" in idLower ||
                "pelvic_kegel" in idLower || "zero_jump" in idLower ||
                "female_toned_arms_posture" in idLower || "female_home_arms_posture" in idLower
        if (isSpecializedFocusedPack) {
            val preserved = workout.exercises.mapIndexed { idx, rawSpec ->
                val envSpec = if (environment == TrainingEnvironment.HOME) {
                    adaptSpecializedSpecForHome(rawSpec)
                } else {
                    adaptSpecializedSpecForGym(rawSpec)
                }
                applyPermanentSwapToSpec(envSpec.copy(stationOrder = idx + 1), environment, level, permanentSwaps)
            }
            return deduplicateSpecGifs(preserved)
        }

        val group = inferMuscleGroup(workout.id + " " + workout.title, workout.subtitle + " " + workout.iconTag)
        val warmup = buildWarmupSpec(group, environment, isOverweightOrObese)
        val mainMoves = getTieredMainMoves(group, environment, level, isOverweightOrObese)
        val stretch = buildCooldownSpec(group, stationOrder = mainMoves.size + 2)

        val specs = buildList {
            add(warmup)
            mainMoves.forEachIndexed { idx, move ->
                val unitLabel = if (move.isTimedSeconds || move.repsOrTime.endsWith("s", ignoreCase = true)) "Hold" else "Reps"
                val baseSpec = ApexCoachMovementSpec(
                    id = "${workout.id}_${environment.id.lowercase()}_${level.id.lowercase()}_m${idx + 1}",
                    stationOrder = idx + 2,
                    name = move.name,
                    stationBadge = "MAIN ${idx + 1}",
                    targetMusclePill = move.targetMuscle,
                    setsAndRepsLabel = "${move.sets} Sets × ${move.repsOrTime} $unitLabel",
                    totalSets = move.sets,
                    defaultLoadKg = if (environment == TrainingEnvironment.HOME) 0f else move.defaultLoadKg,
                    formCueSummary = move.formCue,
                    animationType = move.animationType
                )
                add(applyPermanentSwapToSpec(baseSpec, environment, level, permanentSwaps))
            }
            add(stretch)
        }
        return deduplicateSpecGifs(specs)
    }

    fun applyPermanentSwapToSpec(
        spec: ApexCoachMovementSpec,
        environment: TrainingEnvironment,
        level: ExperienceLevel,
        permanentSwaps: Map<String, String>
    ): ApexCoachMovementSpec {
        val savedName = permanentSwaps[normalizeSwapKey(spec.name)] ?: return spec
        val match = buildReasonBasedSwaps(
            exerciseName = spec.name,
            targetMuscle = spec.targetMusclePill,
            environment = environment,
            level = level,
            animationType = spec.animationType,
            defaultLoadKg = spec.defaultLoadKg,
            formCue = spec.formCueSummary
        ).firstOrNull { it.name.equals(savedName, ignoreCase = true) }

        return if (match != null) {
            spec.copy(
                name = match.name,
                animationType = match.animationType,
                formCueSummary = match.formCue,
                defaultLoadKg = if (match.isBodyweight || environment == TrainingEnvironment.HOME) 0f else (spec.defaultLoadKg * match.loadMultiplier)
            )
        } else {
            spec.copy(name = savedName)
        }
    }

    private fun adaptSpecializedSpecForHome(spec: ApexCoachMovementSpec): ApexCoachMovementSpec {
        val lower = spec.name.lowercase()
        return when {
            "bar dead hang" in lower || "dead hang bar" in lower ->
                spec.copy(
                    name = "Doorframe Towel Pinch Hold",
                    defaultLoadKg = 0f,
                    formCueSummary = "Pinch towel or doorframe firmly with active shoulders and locked straight wrists.",
                    animationType = ExerciseAnimationType.DOORFRAME_ROW
                )
            "active bar dead hang" in lower ->
                spec.copy(
                    name = "Wall Spine Traction Reach",
                    defaultLoadKg = 0f,
                    formCueSummary = "Reach high up the wall and exhale deeply as ribs lift off the pelvis.",
                    animationType = ExerciseAnimationType.PIKE_SHOULDER_PRESS
                )
            "farmer" in lower ->
                spec.copy(
                    name = "Fingertip Power Plank Hold",
                    defaultLoadKg = 0f,
                    formCueSummary = "Brace tall on fingertips or fists to build crushing finger and forearm endurance.",
                    animationType = ExerciseAnimationType.PLANK_HOLD
                )
            "reverse-grip" in lower || "forearm curl" in lower ->
                spec.copy(
                    name = "Wall Wrist & Forearm Push-Ups",
                    defaultLoadKg = 0f,
                    formCueSummary = "Press away through palms and fingers against the wall to strengthen wrist extensors and flexors.",
                    animationType = ExerciseAnimationType.INCLINE_PUSH_UPS
                )
            "towel grip doorframe row" in lower ->
                spec.copy(
                    name = "Table Towel Grip Rows",
                    defaultLoadKg = 0f,
                    formCueSummary = "Grip sturdy table edge firmly and pull sternum cleanly upward.",
                    animationType = ExerciseAnimationType.DOORFRAME_ROW
                )
            "romanian deadlift" in lower || "rdl" in lower ->
                spec.copy(
                    name = "Single-Leg Bodyweight Hip Hinge",
                    defaultLoadKg = 0f,
                    formCueSummary = "Hinge hips straight back on one leg with flat spine until deep hamstring stretch.",
                    animationType = ExerciseAnimationType.FORWARD_LUNGES
                )
            "leg curl" in lower ->
                spec.copy(
                    name = "Elevated Heel-Slide Bridge",
                    defaultLoadKg = 0f,
                    formCueSummary = "Prop heels on low step or couch and curl hips high to load lower hamstrings.",
                    animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS
                )
            "weighted cable crunch" in lower || ("cable" in lower && "crunch" in lower) ->
                spec.copy(
                    name = "Reverse Crunches",
                    defaultLoadKg = 0f,
                    formCueSummary = "Curl tailbone smoothly off the mat and lower for 3 controlled seconds.",
                    animationType = ExerciseAnimationType.ABDOMINAL_CRUNCHES
                )
            "seated cable row" in lower ->
                spec.copy(
                    name = "Doorframe Lat Rows",
                    defaultLoadKg = 0f,
                    formCueSummary = "Sit back lightly holding doorframe and glide shoulder blades smoothly together.",
                    animationType = ExerciseAnimationType.DOORFRAME_ROW
                )
            "face pull" in lower ->
                spec.copy(
                    name = "Upper-Back Scapular Openers",
                    defaultLoadKg = 0f,
                    formCueSummary = "Draw elbows back and squeeze rear shoulders for 2 seconds.",
                    animationType = ExerciseAnimationType.COBRA_STRETCH
                )
            "lateral raise" in lower ->
                spec.copy(
                    name = "Plank Shoulder Taps",
                    defaultLoadKg = 0f,
                    formCueSummary = "Keep hips rock-steady while alternating crisp shoulder taps.",
                    animationType = ExerciseAnimationType.PLANK_HOLD
                )
            "pushdown" in lower ->
                spec.copy(
                    name = "Floor Tricep Dips",
                    defaultLoadKg = 0f,
                    formCueSummary = "Bend and lock elbows cleanly behind hips to tighten back of arms.",
                    animationType = ExerciseAnimationType.TRICEP_DIPS
                )
            "incline dumbbell press" in lower || "machine chest press" in lower ->
                spec.copy(
                    name = "Incline Push-Ups",
                    defaultLoadKg = 0f,
                    formCueSummary = "Hands shoulder-width on elevated edge — lower chest with control and press tall.",
                    animationType = ExerciseAnimationType.INCLINE_PUSH_UPS
                )
            "pec deck" in lower || "chest fly" in lower ->
                spec.copy(
                    name = "Wide-Stance Push-Ups",
                    defaultLoadKg = 0f,
                    formCueSummary = "Place hands slightly wider than shoulders and squeeze chest together at top.",
                    animationType = ExerciseAnimationType.STANDARD_PUSH_UPS
                )
            "lat pulldown" in lower || "pull-up & bar" in lower || "machine row" in lower ->
                spec.copy(
                    name = "Elevated Inverted Row",
                    defaultLoadKg = 0f,
                    formCueSummary = "Keep body straight and pull chest cleanly toward sturdy edge.",
                    animationType = ExerciseAnimationType.DOORFRAME_ROW
                )
            "shoulder press" in lower ->
                spec.copy(
                    name = "Pike Shoulder Push-Ups",
                    defaultLoadKg = 0f,
                    formCueSummary = "Lift hips into an inverted V and press floor firmly away.",
                    animationType = ExerciseAnimationType.PIKE_SHOULDER_PRESS
                )
            "dumbbell curl" in lower || "hammer curl" in lower || "cable curl" in lower ->
                spec.copy(
                    name = "Close-Grip Chin-Focus Row",
                    defaultLoadKg = 0f,
                    formCueSummary = "Pull chest smoothly upward while squeezing biceps at peak contraction.",
                    animationType = ExerciseAnimationType.DOORFRAME_ROW
                )
            "goblet squat" in lower || "leg press" in lower || "leg extension" in lower || "hack squat" in lower ->
                spec.copy(
                    name = "Bodyweight Squats",
                    defaultLoadKg = 0f,
                    formCueSummary = "Sit hips back to parallel depth and drive tall through your heels.",
                    animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS
                )
            "hip thrust" in lower || "hip abduction" in lower ->
                spec.copy(
                    name = "Floor Glute Bridge",
                    defaultLoadKg = 0f,
                    formCueSummary = "Drive through heels and hold peak glute squeeze for 2 full seconds.",
                    animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS
                )
            "dumbbell reverse lunge" in lower || "bulgarian" in lower || "dumbbell walking lunge" in lower ->
                spec.copy(
                    name = "Alternating Reverse Lunges",
                    defaultLoadKg = 0f,
                    formCueSummary = "Step backward smoothly and drive tall through your front heel.",
                    animationType = ExerciseAnimationType.FORWARD_LUNGES
                )
            spec.defaultLoadKg > 0f ->
                spec.copy(defaultLoadKg = 0f)
            else -> spec
        }
    }

    internal fun adaptSpecializedSpecForGym(spec: ApexCoachMovementSpec): ApexCoachMovementSpec {
        val lower = spec.name.lowercase()
        val badgeLower = spec.stationBadge.lowercase()
        if ("warm" in badgeLower || "stretch" in badgeLower || "cool" in badgeLower) {
            return spec
        }
        return when {
            "towel grip doorframe row" in lower || "doorframe posture row" in lower || "doorframe inverted row" in lower || "doorframe" in lower ->
                spec.copy(
                    name = "Seated Cable Row",
                    defaultLoadKg = 32f,
                    formCueSummary = "Sit tall with knees soft, pull handle to ribs, and squeeze shoulder blades 1s.",
                    animationType = ExerciseAnimationType.SEATED_CABLE_ROW
                )
            "standing single-leg calf raise" in lower ->
                spec.copy(
                    name = "Standing Machine Calf Raise",
                    defaultLoadKg = 45f,
                    formCueSummary = "Pause 2 full seconds on balls of feet at top and lower into full heel stretch.",
                    animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS
                )
            "split squat ankle" in lower || "deep split squat" in lower ->
                spec.copy(
                    name = "Dumbbell Goblet Split Squat",
                    defaultLoadKg = 14f,
                    formCueSummary = "Hold dumbbell at chest and glide front knee smoothly over toes with planted heel.",
                    animationType = ExerciseAnimationType.FORWARD_LUNGES
                )
            "tempo bodyweight squats" in lower || ("bodyweight squats" in lower) ->
                spec.copy(
                    name = "Dumbbell Goblet Squat",
                    defaultLoadKg = 20f,
                    formCueSummary = "Hold dumbbell against sternum and sit smoothly between heels with upright chest.",
                    animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS
                )
            "forward lunges" in lower || "walking lunges" in lower ->
                spec.copy(
                    name = "Dumbbell Walking Lunges",
                    defaultLoadKg = 12f,
                    formCueSummary = "Hold dumbbells at sides, step smoothly, and drive through front heel.",
                    animationType = ExerciseAnimationType.FORWARD_LUNGES
                )
            "heel-dug floor glute bridge" in lower || "floor glute bridge" in lower ->
                spec.copy(
                    name = "Barbell Hip Thrust",
                    defaultLoadKg = 40f,
                    formCueSummary = "Brace upper back on bench, drive through heels, and hold glute lockout 2s.",
                    animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS
                )
            "standard push-ups" in lower || "tempo standard push-ups" in lower ->
                spec.copy(
                    name = "Seated Machine Chest Press",
                    defaultLoadKg = 40f,
                    formCueSummary = "Pin shoulder blades to pad and press handles smoothly to chest squeeze.",
                    animationType = ExerciseAnimationType.INCLINE_DB_PRESS
                )
            "decline push-ups" in lower || "incline push-ups" in lower ->
                spec.copy(
                    name = "Cable Chest Fly",
                    defaultLoadKg = 16f,
                    formCueSummary = "Bring cable handles together in a controlled arc and squeeze inner chest 1s.",
                    animationType = ExerciseAnimationType.INCLINE_DB_PRESS
                )
            "pike shoulder push-ups" in lower ->
                spec.copy(
                    name = "Cable Lateral Raise",
                    defaultLoadKg = 8f,
                    formCueSummary = "Sweep cable out to shoulder height with soft elbow and zero torso swing.",
                    animationType = ExerciseAnimationType.CABLE_LATERAL_RAISE
                )
            "bench tricep dips" in lower || "floor tricep dips" in lower ->
                spec.copy(
                    name = "Overhead Cable Tricep Extension",
                    defaultLoadKg = 18f,
                    formCueSummary = "Keep elbows pointed forward and extend rope overhead to full tricep lockout.",
                    animationType = ExerciseAnimationType.TRICEP_DIPS
                )
            "standing glute kickbacks" in lower ->
                spec.copy(
                    name = "Cable Glute Kickbacks",
                    defaultLoadKg = 14f,
                    formCueSummary = "Attach ankle cuff, brace core, and kick heel smoothly back without arching spine.",
                    animationType = ExerciseAnimationType.FORWARD_LUNGES
                )
            else -> spec
        }
    }

    fun buildWarmupSpec(
        group: MuscleGroupKey,
        environment: TrainingEnvironment,
        isOverweightOrObese: Boolean
    ): ApexCoachMovementSpec {
        val isUpper = group in setOf(
            MuscleGroupKey.CHEST, MuscleGroupKey.BACK, MuscleGroupKey.SHOULDERS,
            MuscleGroupKey.ARMS, MuscleGroupKey.CALISTHENICS
        )
        return when {
            isUpper -> ApexCoachMovementSpec(
                id = "wu_${group.id.lowercase()}_${environment.id.lowercase()}",
                stationOrder = 1,
                name = "Dynamic Chest & Posture Opener",
                stationBadge = "WARM-UP",
                targetMusclePill = "Shoulders & Upper Back Prep",
                setsAndRepsLabel = "1 Set × 45s Flow",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = "Open chest smoothly and circle shoulders to warm joints before loading.",
                animationType = ExerciseAnimationType.COBRA_STRETCH
            )
            group in setOf(MuscleGroupKey.LEGS, MuscleGroupKey.GLUTES) ||
                (group == MuscleGroupKey.ATHLETIC_STAMINA && environment == TrainingEnvironment.GYM) -> ApexCoachMovementSpec(
                id = "wu_${group.id.lowercase()}_${environment.id.lowercase()}",
                stationOrder = 1,
                name = "Dynamic Squat Opener",
                stationBadge = "WARM-UP",
                targetMusclePill = "Hips, Knees & Heart Prep",
                setsAndRepsLabel = "1 Set × 45s Flow",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = "Half-depth controlled squats warming hips, knees, ankles and circulation smoothly.",
                animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS
            )
            group == MuscleGroupKey.ATHLETIC_STAMINA -> ApexCoachMovementSpec(
                id = "wu_athletic_stamina_home",
                stationOrder = 1,
                name = "Low-Impact Step Jacks",
                stationBadge = "WARM-UP",
                targetMusclePill = "Heart & Joint Prep",
                setsAndRepsLabel = "1 Set × 45s Flow",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = "Smooth side-to-side step jacks elevating heart rate progressively before work sets.",
                animationType = ExerciseAnimationType.JUMPING_JACKS
            )
            else -> ApexCoachMovementSpec(
                id = "wu_${group.id.lowercase()}_${environment.id.lowercase()}",
                stationOrder = 1,
                name = if (isOverweightOrObese) "Step-Out Pulse Raiser" else "Easy Jumping Jacks",
                stationBadge = "WARM-UP",
                targetMusclePill = "Full-Body Warm-Up",
                setsAndRepsLabel = "1 Set × 45s Flow",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = if (isOverweightOrObese) "Zero-jump stepping rhythm elevating heart rate safely." else "Light rhythmic warm-up raising circulation.",
                animationType = ExerciseAnimationType.JUMPING_JACKS
            )
        }
    }

    fun buildCooldownSpec(group: MuscleGroupKey, stationOrder: Int = 6): ApexCoachMovementSpec = when (group) {
        MuscleGroupKey.CHEST, MuscleGroupKey.SHOULDERS, MuscleGroupKey.ARMS, MuscleGroupKey.CALISTHENICS ->
            ApexCoachMovementSpec(
                id = "cd_${group.id.lowercase()}",
                stationOrder = stationOrder,
                name = "Overhead Shoulder & Tricep Stretch",
                stationBadge = "STRETCH",
                targetMusclePill = "Upper-Body Recovery",
                setsAndRepsLabel = "1 Set × 45s Hold",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = "Hold gentle stretch on each side with slow deep nasal breaths.",
                animationType = ExerciseAnimationType.COBRA_STRETCH
            )
        MuscleGroupKey.BACK ->
            ApexCoachMovementSpec(
                id = "cd_back",
                stationOrder = stationOrder,
                name = "Kneeling Lat & Back Stretch",
                stationBadge = "STRETCH",
                targetMusclePill = "Lat & Spine Release",
                setsAndRepsLabel = "1 Set × 45s Hold",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = "Reach arms forward and sink hips back gently to lengthen lats.",
                animationType = ExerciseAnimationType.COBRA_STRETCH
            )
        MuscleGroupKey.LEGS, MuscleGroupKey.GLUTES, MuscleGroupKey.ATHLETIC_STAMINA ->
            ApexCoachMovementSpec(
                id = "cd_lower",
                stationOrder = stationOrder,
                name = "Runner's Hip Flexor Lunge Stretch",
                stationBadge = "STRETCH",
                targetMusclePill = "Hips & Heart-Rate Recovery",
                setsAndRepsLabel = "1 Set × 45s Hold",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = "Sink hips forward gently and take slow 5-second exhales to bring pulse down.",
                animationType = ExerciseAnimationType.FORWARD_LUNGES
            )
        else ->
            ApexCoachMovementSpec(
                id = "cd_core",
                stationOrder = stationOrder,
                name = "Spine & Abdominal Cobra Stretch",
                stationBadge = "STRETCH",
                targetMusclePill = "Core & Spine Release",
                setsAndRepsLabel = "1 Set × 45s Hold",
                totalSets = 1,
                defaultLoadKg = 0f,
                formCueSummary = "Lift chest smoothly while relaxing shoulders down away from ears.",
                animationType = ExerciseAnimationType.COBRA_STRETCH
            )
    }

    /**
     * Smart 4-Reason Exercise Swap Engine:
     * Returns [Prescribed] + up to 4 fresh, movement-matched alternatives matching:
     * [Equipment Missing / Busy], [Too Hard / Can't Do Yet], [Joint-Friendly Angle], [Too Easy / Challenge Me]
     * strictly matching the user's Environment, excluding any exercises already in the current workout,
     * and guaranteeing distinct ExerciseDB GIFs across every swap option!
     */
    fun buildReasonBasedSwaps(
        exerciseName: String,
        targetMuscle: String,
        environment: TrainingEnvironment,
        level: ExperienceLevel,
        animationType: ExerciseAnimationType,
        defaultLoadKg: Float = 0f,
        formCue: String = "",
        excludedExerciseNames: Set<String> = emptySet()
    ): List<ReasonSwapOption> {
        val group = inferMuscleGroup(exerciseName, targetMuscle)
        val lower = "${exerciseName.lowercase()} ${targetMuscle.lowercase()}"
        val isHome = environment == TrainingEnvironment.HOME

        val prescribed = ReasonSwapOption(
            reason = SwapReasonCategory.PRESCRIBED,
            name = exerciseName,
            modality = if (isHome) "Home • No Equipment" else "Commercial Gym Standard",
            animationType = animationType,
            formCue = formCue.ifBlank { "Controlled tempo through full comfortable range of motion." },
            reasonNote = "Currently scheduled for your active level & location.",
            isBodyweight = isHome || defaultLoadKg <= 0f,
            loadMultiplier = 1.0f
        )

        val candidates = if (!isHome) {
            buildGymReasonCandidates(group, lower)
        } else {
            buildHomeReasonCandidates(group, lower)
        }

        val currentNorm = normalizeSwapKey(exerciseName)
        val excludedNorms = excludedExerciseNames
            .map { normalizeSwapKey(it) }
            .filter { it != currentNorm }
            .toSet()

        val prescribedGif = ExerciseAnimationMediaResolver.resolveStaticGifUrl(exerciseName, animationType)
        val usedNames = mutableSetOf(currentNorm)
        val usedGifs = mutableSetOf(prescribedGif)
        val usedReasons = mutableSetOf<SwapReasonCategory>()
        val selectedAlternatives = mutableListOf<ReasonSwapOption>()

        val reasonOrder = listOf(
            SwapReasonCategory.EQUIPMENT_MISSING,
            SwapReasonCategory.TOO_HARD,
            SwapReasonCategory.JOINT_FRIENDLY,
            SwapReasonCategory.TOO_EASY
        )

        fun tryAddOption(opt: ReasonSwapOption, allowDuplicateGif: Boolean = false, allowWorkoutOverlap: Boolean = false): Boolean {
            val norm = normalizeSwapKey(opt.name)
            if (norm in usedNames) return false
            if (!allowWorkoutOverlap && norm in excludedNorms) return false
            val gif = ExerciseAnimationMediaResolver.resolveStaticGifUrl(opt.name, opt.animationType)
            if (!allowDuplicateGif && gif in usedGifs) return false
            val assignedReason = if (opt.reason !in usedReasons) {
                opt.reason
            } else {
                reasonOrder.firstOrNull { it !in usedReasons } ?: opt.reason
            }
            usedNames += norm
            usedGifs += gif
            usedReasons += assignedReason
            selectedAlternatives += if (assignedReason == opt.reason) opt else opt.copy(reason = assignedReason)
            return true
        }

        // Pass 1: Strict — NOT in current workout AND unique GIF AND matching exact reason slot
        candidates.forEach { opt ->
            if (selectedAlternatives.size < 4 && opt.reason !in usedReasons) {
                tryAddOption(opt, allowDuplicateGif = false, allowWorkoutOverlap = false)
            }
        }
        // Pass 2: Fill remaining slots (< 4) with any non-workout, unique-GIF candidate from the same movement pool
        candidates.forEach { opt ->
            if (selectedAlternatives.size < 4) {
                tryAddOption(opt, allowDuplicateGif = false, allowWorkoutOverlap = false)
            }
        }
        // Pass 3: If an ultra-long workout exhausted unique GIFs, still prefer non-workout exercises over repeating workout moves
        if (selectedAlternatives.size < 3) {
            candidates.forEach { opt ->
                if (selectedAlternatives.size < 4) {
                    tryAddOption(opt, allowDuplicateGif = true, allowWorkoutOverlap = false)
                }
            }
        }
        // Pass 4: Last-resort safety net so the swap sheet is never empty
        if (selectedAlternatives.isEmpty()) {
            candidates.forEach { opt ->
                if (selectedAlternatives.size < 3) {
                    tryAddOption(opt, allowDuplicateGif = true, allowWorkoutOverlap = true)
                }
            }
        }

        val orderedAlts = selectedAlternatives.sortedBy { reasonOrder.indexOf(it.reason).let { idx -> if (idx < 0) 99 else idx } }
        return listOf(prescribed) + orderedAlts
    }

    /**
     * Dedicated GYM Substitute Vault (Z, Q, Y, T):
     * Strictly DISJOINT from the main challenge rosters (`gymMovesFor`) so swapping Exercise A
     * NEVER suggests Exercises B, C, D, or E from the same workout or challenge!
     */
    private fun buildGymReasonCandidates(group: MuscleGroupKey, lower: String): List<ReasonSwapOption> = when (group) {
        MuscleGroupKey.CHEST -> listOf(
            ReasonSwapOption(
                reason = SwapReasonCategory.EQUIPMENT_MISSING,
                name = "Low-to-High Cable Chest Fly",
                modality = "Dual Cable Pulleys",
                animationType = ExerciseAnimationType.INCLINE_DB_PRESS,
                formCue = "Sweep cables upward across lower-to-upper chest with a soft elbow bend.",
                reasonNote = "Bench or press machine busy? Constant cable tension hits the same pec fibers.",
                isBodyweight = false,
                loadMultiplier = 0.7f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.TOO_HARD,
                name = "Smith Machine Flat Bench Press",
                modality = "Guided Smith Rail • Stable",
                animationType = ExerciseAnimationType.INCLINE_DB_PRESS,
                formCue = "Fixed bar track removes stabilizer wobble so you press smoothly.",
                reasonNote = "Easier guided pressing path than free-weight benches or dips.",
                isBodyweight = false,
                loadMultiplier = 0.8f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.JOINT_FRIENDLY,
                name = "Dumbbell Chest Floor Press",
                modality = "Floor Stop • Shoulder-Safe",
                animationType = ExerciseAnimationType.INCLINE_DB_PRESS,
                formCue = "Floor stops elbows safely at parallel to protect anterior shoulder capsules.",
                reasonNote = "Limits over-extension at the bottom so tender shoulders stay pain-free.",
                isBodyweight = false,
                loadMultiplier = 0.75f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.TOO_EASY,
                name = "Decline Barbell Bench Press",
                modality = "Decline Bench • Heavy Pecs",
                animationType = ExerciseAnimationType.INCLINE_DB_PRESS,
                formCue = "Lower bar cleanly to lower sternum and drive powerfully to lockout.",
                reasonNote = "Stronger mechanical leverage for heavier chest overload.",
                isBodyweight = false,
                loadMultiplier = 1.05f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.JOINT_FRIENDLY,
                name = "Neutral-Grip Dumbbell Squeeze Press",
                modality = "Flat Bench • Inner Pec Lock",
                animationType = ExerciseAnimationType.INCLINE_DB_PRESS,
                formCue = "Press dumbbells tightly together palms-in to light up inner chest safely.",
                reasonNote = "Neutral wrist & shoulder angle with intense inner-pec contraction.",
                isBodyweight = false,
                loadMultiplier = 0.7f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.EQUIPMENT_MISSING,
                name = "Weighted Plate Chest Push-Ups",
                modality = "Gym Turf • Zero Bench",
                animationType = ExerciseAnimationType.STANDARD_PUSH_UPS,
                formCue = "Strict 3-second lowering on the turf — zero bench or rack required.",
                reasonNote = "Immediate chest press substitute when every bench is occupied.",
                isBodyweight = true,
                loadMultiplier = 0f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.TOO_HARD,
                name = "Assisted Dip Machine (Chest Lean)",
                modality = "Counterweighted Dip Rig",
                animationType = ExerciseAnimationType.TRICEP_DIPS,
                formCue = "Select counterweight support and lean slightly forward for controlled lower pecs.",
                reasonNote = "Lets you scale bodyweight load cleanly without shoulder strain.",
                isBodyweight = false,
                loadMultiplier = 0.7f
            )
        )

        MuscleGroupKey.BACK -> {
            val isVerticalPull = "pulldown" in lower || "pull-up" in lower || "chin-up" in lower || "dead hang" in lower || "lat width" in lower
            if (isVerticalPull) {
                listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Single-Arm Kneeling Cable Pulldown",
                        modality = "Single Cable Handle",
                        animationType = ExerciseAnimationType.LAT_PULLDOWN,
                        formCue = "Kneel tall and pull handle cleanly down to hip pocket for deep lat stretch.",
                        reasonNote = "Lat bar or pulldown machine busy? Any single cable stack works.",
                        isBodyweight = false,
                        loadMultiplier = 0.7f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Assisted Pull-Up Machine",
                        modality = "Counterweighted Rig",
                        animationType = ExerciseAnimationType.LAT_PULLDOWN,
                        formCue = "Use counterweight support to pull chest smoothly toward the bar.",
                        reasonNote = "Builds vertical lat power at a lighter, controlled load.",
                        isBodyweight = false,
                        loadMultiplier = 0.75f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Straight-Arm Cable Lat Pushdown",
                        modality = "High Cable • Bicep-Free Lats",
                        animationType = ExerciseAnimationType.SEATED_CABLE_ROW,
                        formCue = "Keep arms almost straight and sweep rope cleanly down to thighs.",
                        reasonNote = "Pure lat isolation with zero elbow or bicep-tendon strain.",
                        isBodyweight = false,
                        loadMultiplier = 0.55f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Weighted Eccentric Chin-Ups",
                        modality = "Pull-Up Bar • 4s Lower",
                        animationType = ExerciseAnimationType.DOORFRAME_ROW,
                        formCue = "Control a strict 4-second descent from chin over bar to full stretch.",
                        reasonNote = "Steps up vertical pulling stimulus with intense eccentric load.",
                        isBodyweight = true,
                        loadMultiplier = 0f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Half-Kneeling Dumbbell Pullover",
                        modality = "Bench • Single Dumbbell",
                        animationType = ExerciseAnimationType.LAT_PULLDOWN,
                        formCue = "Arc one dumbbell overhead and pull back over chest using pure lats.",
                        reasonNote = "Zero cable machine needed — deep overhead lat sweep.",
                        isBodyweight = false,
                        loadMultiplier = 0.55f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Underhand Reverse-Grip Lat Pulldown",
                        modality = "Supinated Cable Bar",
                        animationType = ExerciseAnimationType.LAT_PULLDOWN,
                        formCue = "Palms facing you recruits stronger leverage for smooth lower-lat pulls.",
                        reasonNote = "Easier leverage than wide overhand pulls.",
                        isBodyweight = false,
                        loadMultiplier = 0.85f
                    )
                )
            } else {
                listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "T-Bar Landmine Chest Row",
                        modality = "Landmine • V-Handle",
                        animationType = ExerciseAnimationType.SEATED_CABLE_ROW,
                        formCue = "Brace torso flat and row V-handle cleanly into mid-sternum.",
                        reasonNote = "Row machine or cable busy? Landmine sleeve builds thick mid-back.",
                        isBodyweight = false,
                        loadMultiplier = 0.9f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Single-Arm Low Cable Row",
                        modality = "Cable Handle • Controlled",
                        animationType = ExerciseAnimationType.DOORFRAME_ROW,
                        formCue = "Work one arm at a time with light pin control and full scapular glide.",
                        reasonNote = "Easier to feel mid-back squeeze without heavy bilateral fatigue.",
                        isBodyweight = false,
                        loadMultiplier = 0.65f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Seal Bench Dumbbell Row",
                        modality = "Prone Bench • Zero Spine Load",
                        animationType = ExerciseAnimationType.SEATED_CABLE_ROW,
                        formCue = "Lie chest-down on elevated bench so your lower back does zero bracing.",
                        reasonNote = "Completely eliminates lower-back fatigue while loading mid-back.",
                        isBodyweight = false,
                        loadMultiplier = 0.75f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Pendlay Barbell Floor Row",
                        modality = "Barbell • Explosive Pull",
                        animationType = ExerciseAnimationType.DOORFRAME_ROW,
                        formCue = "Pull cleanly from dead stop on floor to lower ribs with flat back.",
                        reasonNote = "Upgrades horizontal rowing to heavy athletic back power.",
                        isBodyweight = false,
                        loadMultiplier = 1.05f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Meadows Landmine Single-Arm Row",
                        modality = "Landmine Bar • Unilateral",
                        animationType = ExerciseAnimationType.DOORFRAME_ROW,
                        formCue = "Stand perpendicular to landmine sleeve and drive elbow high and back.",
                        reasonNote = "Deep lat and rhomboid overload using just one barbell end.",
                        isBodyweight = false,
                        loadMultiplier = 0.8f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Straight-Arm Cable Lat Pushdown",
                        modality = "High Cable • Spine-Safe",
                        animationType = ExerciseAnimationType.SEATED_CABLE_ROW,
                        formCue = "Keep torso upright and sweep bar straight down using pure lats.",
                        reasonNote = "Zero lower-back hinging required.",
                        isBodyweight = false,
                        loadMultiplier = 0.55f
                    )
                )
            }
        }

        MuscleGroupKey.SHOULDERS -> {
            val isLateralOrRear = "lateral" in lower || "rear" in lower || "face pull" in lower || "fly" in lower || "side delt" in lower
            if (isLateralOrRear) {
                listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "EZ-Bar Wide Upright Row",
                        modality = "EZ-Bar • Side Delts",
                        animationType = ExerciseAnimationType.CABLE_LATERAL_RAISE,
                        formCue = "Wide outside-shoulder grip pulling elbows cleanly to chest height.",
                        reasonNote = "Cable or raise machine busy? One EZ-bar hammers side delts cleanly.",
                        isBodyweight = false,
                        loadMultiplier = 0.85f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Seated Bent-Elbow Dumbbell Lateral Raise",
                        modality = "Bench • Shorter Lever",
                        animationType = ExerciseAnimationType.CABLE_LATERAL_RAISE,
                        formCue = "Slight 90° elbow bend shortens the lever for strict, wobble-free reps.",
                        reasonNote = "Easier control with zero lower-back swinging.",
                        isBodyweight = false,
                        loadMultiplier = 0.7f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Reverse Pec Deck Rear-Delt Machine",
                        modality = "Guided Reverse Fly",
                        animationType = ExerciseAnimationType.CABLE_LATERAL_RAISE,
                        formCue = "Chest supported on pad — sweep handles wide to sculpt rear & mid delts.",
                        reasonNote = "Zero shoulder impingement or rotator-cuff pinch.",
                        isBodyweight = false,
                        loadMultiplier = 0.75f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Leaning Single-Arm Dumbbell Lateral Raise",
                        modality = "Post Lean • Peak Stretch",
                        animationType = ExerciseAnimationType.CABLE_LATERAL_RAISE,
                        formCue = "Hold a rack post and lean out to keep peak tension through the entire arc.",
                        reasonNote = "Harder constant-tension challenge for 3D side delts.",
                        isBodyweight = false,
                        loadMultiplier = 0.85f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Cable Cross-Body Rear-Delt Sweep",
                        modality = "Dual Cable • Rotator Safe",
                        animationType = ExerciseAnimationType.SEATED_CABLE_ROW,
                        formCue = "Cross cable handles at shoulder height and sweep smoothly open.",
                        reasonNote = "Smooth cable path that protects tender shoulder joints.",
                        isBodyweight = false,
                        loadMultiplier = 0.55f
                    )
                )
            } else {
                listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Arnold Rotating Dumbbell Press",
                        modality = "Bench • Dumbbells Only",
                        animationType = ExerciseAnimationType.PIKE_SHOULDER_PRESS,
                        formCue = "Start palms facing you and rotate smoothly overhead to hit all 3 delt heads.",
                        reasonNote = "Shoulder machine taken? A single pair of dumbbells covers full delts.",
                        isBodyweight = false,
                        loadMultiplier = 0.8f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Smith Machine Seated Overhead Press",
                        modality = "Guided Smith Track",
                        animationType = ExerciseAnimationType.PIKE_SHOULDER_PRESS,
                        formCue = "Locked vertical rail lets you press smoothly without dumbbell wobble.",
                        reasonNote = "More stable than free-weight overhead presses.",
                        isBodyweight = false,
                        loadMultiplier = 0.8f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Half-Kneeling Landmine Overhead Press",
                        modality = "Landmine • Pain-Free Arc",
                        animationType = ExerciseAnimationType.PIKE_SHOULDER_PRESS,
                        formCue = "Angled pressing path eliminates overhead impingement on tight shoulders.",
                        reasonNote = "Gold-standard shoulder-safe press when vertical overhead pinches.",
                        isBodyweight = false,
                        loadMultiplier = 0.75f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Standing Barbell Military Press",
                        modality = "Strict Standing Bar",
                        animationType = ExerciseAnimationType.CABLE_LATERAL_RAISE,
                        formCue = "Brace glutes and abs rock-solid while pressing strictly overhead.",
                        reasonNote = "Upgrades overhead pressing to full-body barbell strength.",
                        isBodyweight = false,
                        loadMultiplier = 1.0f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "High-Incline Neutral-Grip Dumbbell Press",
                        modality = "75° Bench • Palms Facing",
                        animationType = ExerciseAnimationType.INCLINE_DB_PRESS,
                        formCue = "Palms-facing neutral grip keeps rotator cuffs open and comfortable.",
                        reasonNote = "Comfortable shoulder angle with full front-delt growth.",
                        isBodyweight = false,
                        loadMultiplier = 0.8f
                    )
                )
            }
        }

        MuscleGroupKey.ARMS -> {
            val isBiceps = "curl" in lower || "bicep" in lower || "preacher" in lower || "forearm" in lower || "hammer" in lower
            if (isBiceps) {
                listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Low-Cable Straight-Bar Bicep Curl",
                        modality = "Low Cable Pulley",
                        animationType = ExerciseAnimationType.INCLINE_DB_CURL,
                        formCue = "Pin elbows tight to ribs for smooth, nonstop cable bicep tension.",
                        reasonNote = "EZ-bar or dumbbell rack busy? Any low cable stack replaces it cleanly.",
                        isBodyweight = false,
                        loadMultiplier = 0.85f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Seated Dumbbell Concentration Curl",
                        modality = "Bench • Elbow Braced",
                        animationType = ExerciseAnimationType.INCLINE_DB_CURL,
                        formCue = "Brace elbow firmly against inner thigh for pure, controlled bicep peak.",
                        reasonNote = "Easiest isolation setup with zero body-swing.",
                        isBodyweight = false,
                        loadMultiplier = 0.65f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Spider Bench Dumbbell Curl",
                        modality = "Incline Pad • Wrist-Friendly",
                        animationType = ExerciseAnimationType.INCLINE_DB_CURL,
                        formCue = "Chest supported on incline pad — curl cleanly with zero lower-back pull.",
                        reasonNote = "Eliminates shoulder/back strain while locking pure bicep contraction.",
                        isBodyweight = false,
                        loadMultiplier = 0.7f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Bayesian Behind-Back Cable Curl",
                        modality = "Low Cable • Peak Stretch",
                        animationType = ExerciseAnimationType.INCLINE_DB_CURL,
                        formCue = "Step forward of cable pulley to overload the fully stretched bicep long head.",
                        reasonNote = "Higher hypertrophy demand at peak stretched leverage.",
                        isBodyweight = false,
                        loadMultiplier = 0.8f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Cross-Body Dumbbell Pinwheel Curl",
                        modality = "Dumbbells • Brachialis",
                        animationType = ExerciseAnimationType.INCLINE_DB_CURL,
                        formCue = "Curl neutral dumbbell smoothly across torso toward opposite shoulder.",
                        reasonNote = "Builds thick upper arms and forearms with zero bench or cable.",
                        isBodyweight = false,
                        loadMultiplier = 0.75f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Zottman Rotating Dumbbell Curl",
                        modality = "Dumbbells • Elbow Health",
                        animationType = ExerciseAnimationType.INCLINE_DB_CURL,
                        formCue = "Curl palms-up, rotate palms-down at top, and lower slowly for 3s.",
                        reasonNote = "Strengthens forearm extensors to keep elbow tendons resilient.",
                        isBodyweight = false,
                        loadMultiplier = 0.7f
                    )
                )
            } else {
                listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Dumbbell Seated Two-Hand French Press",
                        modality = "Single Dumbbell Only",
                        animationType = ExerciseAnimationType.COBRA_STRETCH,
                        formCue = "Cup one dumbbell overhead and extend smoothly to tall lockout.",
                        reasonNote = "Cable stack busy? One dumbbell nails the exact tricep long head.",
                        isBodyweight = false,
                        loadMultiplier = 0.7f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Assisted Machine Tricep Dips",
                        modality = "Counterweighted Dip Rig",
                        animationType = ExerciseAnimationType.TRICEP_DIPS,
                        formCue = "Keep torso upright on the assisted pad for clean controlled lockouts.",
                        reasonNote = "Dial down load cleanly when bodyweight dips feel too heavy.",
                        isBodyweight = false,
                        loadMultiplier = 0.75f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Single-Arm Reverse-Grip Cable Pushdown",
                        modality = "Single Handle • Elbow-Safe",
                        animationType = ExerciseAnimationType.TRICEP_DIPS,
                        formCue = "Underhand single-arm pressdown lets each elbow track its natural angle.",
                        reasonNote = "Eases elbow tendon stress while isolating the medial tricep head.",
                        isBodyweight = false,
                        loadMultiplier = 0.6f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "EZ-Bar Lying Skull Crusher",
                        modality = "Flat Bench • Heavy Triceps",
                        animationType = ExerciseAnimationType.TRICEP_DIPS,
                        formCue = "Lower EZ-bar cleanly behind forehead for deep stretch, drive to lockout.",
                        reasonNote = "Heavy free-weight compound upgrade for tricep mass.",
                        isBodyweight = false,
                        loadMultiplier = 0.9f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Dumbbell Bent-Over Tricep Kickback",
                        modality = "Light Dumbbell • Zero Pinch",
                        animationType = ExerciseAnimationType.TRICEP_DIPS,
                        formCue = "Lock upper arm parallel to floor and squeeze cleanly at full extension.",
                        reasonNote = "Zero overhead shoulder pressure or heavy joint compression.",
                        isBodyweight = false,
                        loadMultiplier = 0.45f
                    )
                )
            }
        }

        MuscleGroupKey.LEGS -> {
            val isCalf = "calf" in lower || "calves" in lower
            val isPosteriorLeg = "leg curl" in lower || "hamstring" in lower || "romanian" in lower || "rdl" in lower
            when {
                isCalf -> listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Seated Machine Calf Raise",
                        modality = "Seated Calf Pad",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Zero spinal load while deeply working lower calf soleus.",
                        reasonNote = "Removes shoulder/spine pressure during calf training.",
                        isBodyweight = false,
                        loadMultiplier = 0.8f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Leg-Press Sled Calf Press",
                        modality = "45° Leg Press Sled",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Place balls of feet on bottom sled edge with slight knee bend.",
                        reasonNote = "Calf machine busy? Press cleanly on any leg-press sled.",
                        isBodyweight = false,
                        loadMultiplier = 1.0f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Single-Leg Dumbbell Step Calf Raise",
                        modality = "Step Block • Unilateral",
                        animationType = ExerciseAnimationType.FORWARD_LUNGES,
                        formCue = "Full heel drop on one foot with 1s peak pause at top.",
                        reasonNote = "Doubles unilateral calf demand cleanly.",
                        isBodyweight = false,
                        loadMultiplier = 0.5f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Wall-Supported Bodyweight Calf Raise",
                        modality = "Floor • Balanced",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Touch wall lightly for steady balance and crisp ankle extension.",
                        reasonNote = "Lighter controlled calf progression.",
                        isBodyweight = true,
                        loadMultiplier = 0f
                    )
                )
                isPosteriorLeg -> listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Lying Prone Machine Leg Curl",
                        modality = "Prone Leg Curl Pad",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Press hips flat into bench and curl heels cleanly toward glutes.",
                        reasonNote = "Seated curl or DB area busy? Hits hamstrings at peak contraction.",
                        isBodyweight = false,
                        loadMultiplier = 0.85f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Stability-Ball Supine Hamstring Curl",
                        modality = "Gym Ball • Controlled",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Elevate hips and roll heels smoothly inward with zero lower-back strain.",
                        reasonNote = "Easier bodyweight-controlled hamstring alternative.",
                        isBodyweight = true,
                        loadMultiplier = 0f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "45° Back-Extension Hamstring Hinge",
                        modality = "Hyperextension Bench",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Pad below hip crease — hinge smoothly to stretch hamstrings spine-safe.",
                        reasonNote = "Zero axial spine compression while building strong posterior chain.",
                        isBodyweight = true,
                        loadMultiplier = 0f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Stiff-Legged Barbell Deadlift",
                        modality = "Barbell • Deep Stretch",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Soft locked knees, push hips straight back for maximum hamstring load.",
                        reasonNote = "Heavy posterior-chain strength progression.",
                        isBodyweight = false,
                        loadMultiplier = 1.1f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Kettlebell Hip-Hinge Swings",
                        modality = "Single Kettlebell",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Crisp hip snap firing hamstrings and glutes explosively.",
                        reasonNote = "Works in any open floor space with one kettlebell.",
                        isBodyweight = false,
                        loadMultiplier = 0.6f
                    )
                )
                else -> listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Linear Hack Squat Machine",
                        modality = "Guided Hack Sled",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Back flat on sled pad — descend deep and drive cleanly through quads.",
                        reasonNote = "Leg press or extension busy? Guided sled hammers all four quad heads.",
                        isBodyweight = false,
                        loadMultiplier = 0.9f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Smith Machine Controlled Box Squat",
                        modality = "Guided Rail • Bench Depth",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Tap flat bench softly for repeatable safe depth, then stand tall.",
                        reasonNote = "Removes balance fear and guards depth cleanly.",
                        isBodyweight = false,
                        loadMultiplier = 0.75f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Dumbbell Step-Ups on Gym Box",
                        modality = "Low Box • Knee-Safe",
                        animationType = ExerciseAnimationType.FORWARD_LUNGES,
                        formCue = "Drive straight through top foot with upright shin to spare knees.",
                        reasonNote = "Lowers patellar knee shear while sculpting quads and glutes.",
                        isBodyweight = false,
                        loadMultiplier = 0.5f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Heel-Elevated Dumbbell Front Squat",
                        modality = "Heel Plates • Deep Quads",
                        animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                        formCue = "Heels on small plates allow upright torso and intense quad stretch.",
                        reasonNote = "Higher quad hypertrophy tension than standard squats.",
                        isBodyweight = false,
                        loadMultiplier = 0.7f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Dumbbell Walking Stride Lunges",
                        modality = "Gym Turf • Dumbbells",
                        animationType = ExerciseAnimationType.FORWARD_LUNGES,
                        formCue = "Smooth alternating strides firing quads and glutes continuously.",
                        reasonNote = "Zero leg machine needed — pure lower-body conditioning.",
                        isBodyweight = false,
                        loadMultiplier = 0.55f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Front-Foot Elevated Split Squat",
                        modality = "Weight Plate • Deep Range",
                        animationType = ExerciseAnimationType.FORWARD_LUNGES,
                        formCue = "Front foot on plate unlocks deeper knee flexion and quad stretch.",
                        reasonNote = "Harder unilateral quad builder.",
                        isBodyweight = false,
                        loadMultiplier = 0.6f
                    )
                )
            }
        }

        MuscleGroupKey.GLUTES -> listOf(
            ReasonSwapOption(
                reason = SwapReasonCategory.EQUIPMENT_MISSING,
                name = "Dumbbell Glute Bridge",
                modality = "Mat • Single Dumbbell",
                animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                formCue = "Rest one dumbbell across hips, drive through heels, and hold top squeeze 2s.",
                reasonNote = "Hip-thrust machine or bench busy? One dumbbell on a mat nails glute max.",
                isBodyweight = false,
                loadMultiplier = 0.6f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.EQUIPMENT_MISSING,
                name = "45° Glute-Biased Back Extension",
                modality = "Hyperextension Bench",
                animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                formCue = "Round upper back slightly, turn toes out 30°, and squeeze glutes hard at top.",
                reasonNote = "Hip-thrust bench or cable taken? One of the strongest glute builders.",
                isBodyweight = true,
                loadMultiplier = 0f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.TOO_HARD,
                name = "Dumbbell Sumo Squat",
                modality = "Wide Stance • Single DB",
                animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                formCue = "Wide stance with toes flared 45° — simple stable setup firing glutes & inner thighs.",
                reasonNote = "Easier single-dumbbell setup than barbell thrusts or split squats.",
                isBodyweight = false,
                loadMultiplier = 0.65f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.JOINT_FRIENDLY,
                name = "Cable Pull-Through Hip Hinge",
                modality = "Low Cable Rope • Spine-Safe",
                animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                formCue = "Hinge hips back between knees and snap glutes forward with zero spine load.",
                reasonNote = "Zero knee compression or heavy barbell pressure on hips.",
                isBodyweight = false,
                loadMultiplier = 0.7f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.TOO_EASY,
                name = "B-Stance Single-Leg Hip Thrust",
                modality = "Bench • Unilateral Load",
                animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                formCue = "Kickstand one foot forward so 85% of the lockout drives through one glute.",
                reasonNote = "Intense unilateral glute overload without extra barbell plates.",
                isBodyweight = false,
                loadMultiplier = 0.75f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.JOINT_FRIENDLY,
                name = "Cable Side-Lying Hip Abduction",
                modality = "Low Cable Cuff • Outer Glute",
                animationType = ExerciseAnimationType.FORWARD_LUNGES,
                formCue = "Isolates upper-outer glute shelf cleanly with zero lower-back arch.",
                reasonNote = "Clean outer-glute shaping alternative.",
                isBodyweight = false,
                loadMultiplier = 0.35f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.EQUIPMENT_MISSING,
                name = "Dumbbell Curtsy Lunges",
                modality = "Dumbbells • Glute Medius",
                animationType = ExerciseAnimationType.FORWARD_LUNGES,
                formCue = "Step diagonally behind front heel to stretch outer glute deeply.",
                reasonNote = "Sculpts side glutes using only a pair of dumbbells.",
                isBodyweight = false,
                loadMultiplier = 0.5f
            )
        )

        MuscleGroupKey.CALISTHENICS -> {
            val isPullSkill = "pull" in lower || "row" in lower || "hang" in lower || "lever" in lower || "muscle-up" in lower
            if (isPullSkill) {
                listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "TRX / Ring Bodyweight Rows",
                        modality = "Gym Straps / Rings",
                        animationType = ExerciseAnimationType.DOORFRAME_ROW,
                        formCue = "Step feet closer to anchor to adjust load while pulling rings to ribs.",
                        reasonNote = "Pull-up rig or Smith bar busy? Straps build clean pulling strength.",
                        isBodyweight = true
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Band-Assisted Strict Pull-Ups",
                        modality = "Pull-Up Bar + Loop Band",
                        animationType = ExerciseAnimationType.LAT_PULLDOWN,
                        formCue = "Loop band under knee or foot to master full chin-over-bar range.",
                        reasonNote = "Exact vertical bar pattern with adjustable bodyweight relief.",
                        isBodyweight = true
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Neutral-Grip Commando Bar Pulls",
                        modality = "Parallel Handles • Shoulder-Safe",
                        animationType = ExerciseAnimationType.LAT_PULLDOWN,
                        formCue = "Palms facing each other protects shoulders and inner elbows on every pull.",
                        reasonNote = "Most comfortable wrist & shoulder grip for bar pulling.",
                        isBodyweight = true
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Archer Side-to-Side Bar Pull-Ups",
                        modality = "Pull-Up Bar • Unilateral",
                        animationType = ExerciseAnimationType.LAT_PULLDOWN,
                        formCue = "Pull toward one hand while extending opposite arm wide on the bar.",
                        reasonNote = "Steps up pulling toward one-arm bar strength.",
                        isBodyweight = true
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Negative 5-Second Slow Chin-Ups",
                        modality = "Pull-Up Bar • Eccentric",
                        animationType = ExerciseAnimationType.DOORFRAME_ROW,
                        formCue = "Step up to top position and resist gravity down for 5 full seconds.",
                        reasonNote = "Fastest proven bridge to strict unassisted pull-ups.",
                        isBodyweight = true
                    )
                )
            } else {
                listOf(
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Assisted Counterweight Dip Machine",
                        modality = "Guided Dip Station",
                        animationType = ExerciseAnimationType.TRICEP_DIPS,
                        formCue = "Select counterweight support to drill full-depth dipping mechanics cleanly.",
                        reasonNote = "Direct easier progression for bar dips and push skills.",
                        isBodyweight = false,
                        loadMultiplier = 0.7f
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.EQUIPMENT_MISSING,
                        name = "Straight-Bar Chest Dips",
                        modality = "Single Low Bar",
                        animationType = ExerciseAnimationType.STANDARD_PUSH_UPS,
                        formCue = "Press cleanly over a single straight bar — builds muscle-up lockout.",
                        reasonNote = "Parallel dip bars taken? Single bar transfers straight to bar skills.",
                        isBodyweight = true
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.JOINT_FRIENDLY,
                        name = "Neutral-Grip Parallettes Push-Ups",
                        modality = "Parallettes / Hex DBs",
                        animationType = ExerciseAnimationType.STANDARD_PUSH_UPS,
                        formCue = "Neutral wrists eliminate floor wrist-extension pain during push skills.",
                        reasonNote = "Protects wrists while keeping full deep calisthenics range.",
                        isBodyweight = true
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_EASY,
                        name = "Ring / TRX Suspended Push-Ups",
                        modality = "Gym Rings • High Stability",
                        animationType = ExerciseAnimationType.STANDARD_PUSH_UPS,
                        formCue = "Turn rings slightly outward at lockout for elite straight-arm stability.",
                        reasonNote = "Harder unstable bodyweight pressing challenge.",
                        isBodyweight = true
                    ),
                    ReasonSwapOption(
                        reason = SwapReasonCategory.TOO_HARD,
                        name = "Smith-Bar Elevated Push-Ups",
                        modality = "Adjustable Smith Height",
                        animationType = ExerciseAnimationType.INCLINE_PUSH_UPS,
                        formCue = "Set bar at hip height to reduce load while locking hollow-body form.",
                        reasonNote = "Fine-tune difficulty notch by notch.",
                        isBodyweight = true
                    )
                )
            }
        }

        MuscleGroupKey.ABS_CORE -> listOf(
            ReasonSwapOption(
                reason = SwapReasonCategory.TOO_HARD,
                name = "Seated Machine Ab Crunch",
                modality = "Guided Pin-Stack Abs",
                animationType = ExerciseAnimationType.ABDOMINAL_CRUNCHES,
                formCue = "Dial exact pin load and curl ribs smoothly toward pelvis.",
                reasonNote = "Easier supported setup than hanging or heavy cable core moves.",
                isBodyweight = false,
                loadMultiplier = 0.7f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.EQUIPMENT_MISSING,
                name = "Cable High-to-Low Woodchopper",
                modality = "Single Cable Handle",
                animationType = ExerciseAnimationType.PLANK_HOLD,
                formCue = "Rotate torso smoothly diagonally with arms long to carve obliques.",
                reasonNote = "Captain's chair or rope taken? Single cable builds deep waist control.",
                isBodyweight = false,
                loadMultiplier = 0.65f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.JOINT_FRIENDLY,
                name = "Supine Dead-Bug Core Brace",
                modality = "Gym Mat • Spine-Safe",
                animationType = ExerciseAnimationType.ABDOMINAL_CRUNCHES,
                formCue = "Glue lower back into mat while extending opposite arm and leg slowly.",
                reasonNote = "Zero neck pull or lower-back arching.",
                isBodyweight = true
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.TOO_EASY,
                name = "Ab-Wheel Controlled Knee Rollout",
                modality = "Ab Wheel • Anti-Extension",
                animationType = ExerciseAnimationType.PLANK_HOLD,
                formCue = "Tuck pelvis into hollow line and roll forward slowly without sagging hips.",
                reasonNote = "Elite full-abdominal anti-extension upgrade.",
                isBodyweight = true
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.EQUIPMENT_MISSING,
                name = "Decline Bench Sit-Up Hold",
                modality = "Decline Ab Bench",
                animationType = ExerciseAnimationType.ABDOMINAL_CRUNCHES,
                formCue = "Lower halfway with ribs tucked and pause 2s under peak ab tension.",
                reasonNote = "Strong upper-ab swap when cables are busy.",
                isBodyweight = true
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.EQUIPMENT_MISSING,
                name = "Weighted Plate Russian Twists",
                modality = "Mat • Light Plate",
                animationType = ExerciseAnimationType.ABDOMINAL_CRUNCHES,
                formCue = "Lean back 45° with tall chest and rotate plate smoothly hip to hip.",
                reasonNote = "Needs only one weight plate for intense oblique work.",
                isBodyweight = false,
                loadMultiplier = 0.5f
            )
        )

        else -> listOf(
            ReasonSwapOption(
                reason = SwapReasonCategory.EQUIPMENT_MISSING,
                name = "Kettlebell Tempo Goblet Swings",
                modality = "Single Kettlebell",
                animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                formCue = "Crisp hip-hinge rhythm driving heart rate and posterior power.",
                reasonNote = "Works in any corner when gym stations are busy.",
                isBodyweight = false,
                loadMultiplier = 0.55f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.JOINT_FRIENDLY,
                name = "Low-Impact Sled March & Drive",
                modality = "Turf • Zero Impact",
                animationType = ExerciseAnimationType.FORWARD_LUNGES,
                formCue = "Steady heavy strides driving big calorie burn with zero knee pounding.",
                reasonNote = "Protects knees and back while keeping metabolic output high.",
                isBodyweight = false,
                loadMultiplier = 0.8f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.TOO_HARD,
                name = "Cable Woodchopper Conditioning",
                modality = "Single Cable • Controlled",
                animationType = ExerciseAnimationType.PLANK_HOLD,
                formCue = "Controlled diagonal sweeps keeping heart rate steady at safe load.",
                reasonNote = "Easier adjustable resistance for steady conditioning.",
                isBodyweight = false,
                loadMultiplier = 0.6f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.TOO_EASY,
                name = "Step-Up Box Tempo Climbers",
                modality = "Plyo Box • High Output",
                animationType = ExerciseAnimationType.FORWARD_LUNGES,
                formCue = "Brisk alternating box step-ups keeping lungs and legs firing.",
                reasonNote = "Steps up athletic conditioning demand cleanly.",
                isBodyweight = true,
                loadMultiplier = 0f
            ),
            ReasonSwapOption(
                reason = SwapReasonCategory.EQUIPMENT_MISSING,
                name = "Supported Battle-Rope / Cable Pull Flow",
                modality = "High-Tempo Upper Pull",
                animationType = ExerciseAnimationType.SEATED_CABLE_ROW,
                formCue = "Alternating crisp pulls driving upper-body endurance and posture.",
                reasonNote = "Great metabolic upper-body substitute.",
                isBodyweight = false,
                loadMultiplier = 0.5f
            )
        )
    }

    /**
     * Dedicated HOME (100% Zero-Equipment) Substitute Vault (Z, Q, Y, T):
     * Strictly DISJOINT from the main challenge rosters (`homeMovesFor`) so swapping Exercise A
     * NEVER suggests Exercises B, C, D, or E from the same workout or challenge!
     */
    private fun buildHomeReasonCandidates(group: MuscleGroupKey, lower: String): List<ReasonSwapOption> {
        val isDiamondOrCloseGrip = "diamond" in lower || "close-grip" in lower || "close grip" in lower
        val isTricepDip = "dip" in lower
        val isOverheadPress = "pike" in lower || "handstand" in lower || group == MuscleGroupKey.SHOULDERS
        val isCardioJump = "jack" in lower || "star-jump" in lower || "cardio" in lower || group == MuscleGroupKey.FAT_BURN

        if (isDiamondOrCloseGrip) {
            return listOf(
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_HARD,
                    name = "Kneeling Close-Grip Push-Ups",
                    modality = "Floor • Easier Leverage",
                    animationType = ExerciseAnimationType.KNEE_PUSH_UPS,
                    formCue = "Same close-hand tricep & inner-chest press from knees with ~35% less load.",
                    reasonNote = "Exact same diamond pressing muscles at a much more manageable load.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.JOINT_FRIENDLY,
                    name = "Narrow Incline Push-Ups",
                    modality = "Chair/Counter • Wrist-Safe",
                    animationType = ExerciseAnimationType.INCLINE_PUSH_UPS,
                    formCue = "Hands narrow on sturdy chair or counter to unload wrists and elbows.",
                    reasonNote = "Keeps inner-chest & tricep focus without deep floor wrist pressure.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.EQUIPMENT_MISSING,
                    name = "Bodyweight Tricep Floor Extensions",
                    modality = "Pure Floor • Tricep Isolation",
                    animationType = ExerciseAnimationType.TRICEP_DIPS,
                    formCue = "Drop forearms softly toward mat then extend palms straight back up.",
                    reasonNote = "Isolates the exact same triceps on flat floor with zero plank wobble.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Single-Leg Elevated Chair Dips",
                    modality = "Sturdy Chair • Heavy Triceps",
                    animationType = ExerciseAnimationType.TRICEP_DIPS,
                    formCue = "Hover one heel off floor to increase bodyweight load on triceps cleanly.",
                    reasonNote = "Stronger tricep & lower-chest lockout challenge.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.JOINT_FRIENDLY,
                    name = "Wall Close-Grip Tricep Press",
                    modality = "Wall • Ultra-Gentle",
                    animationType = ExerciseAnimationType.INCLINE_PUSH_UPS,
                    formCue = "Keep hands narrow and elbows tucked straight down against the wall.",
                    reasonNote = "Safest fallback if wrists or elbows ache today.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Staggered-Hand Narrow Push-Ups",
                    modality = "Floor • Asymmetric Load",
                    animationType = ExerciseAnimationType.STANDARD_PUSH_UPS,
                    formCue = "Offset one hand slightly forward and tuck elbows past ribs.",
                    reasonNote = "Fresh unilateral tricep & inner-chest challenge.",
                    isBodyweight = true
                )
            )
        }

        if (isTricepDip) {
            return listOf(
                ReasonSwapOption(
                    reason = SwapReasonCategory.EQUIPMENT_MISSING,
                    name = "Bodyweight Tricep Floor Extensions",
                    modality = "Pure Floor • No Chair",
                    animationType = ExerciseAnimationType.TRICEP_DIPS,
                    formCue = "Lower elbows cleanly toward floor and press straight to lockout.",
                    reasonNote = "Zero chair needed — hits the exact same triceps purely on the floor.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_HARD,
                    name = "Kneeling Close-Grip Push-Ups",
                    modality = "Floor • Controlled Triceps",
                    animationType = ExerciseAnimationType.KNEE_PUSH_UPS,
                    formCue = "Tuck elbows past ribs to hit triceps without behind-the-back shoulder dip.",
                    reasonNote = "Easier to control and gentler on the front of the shoulders.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.JOINT_FRIENDLY,
                    name = "Narrow Incline Push-Ups",
                    modality = "Counter/Wall • Shoulder-Safe",
                    animationType = ExerciseAnimationType.INCLINE_PUSH_UPS,
                    formCue = "Replaces rear-shoulder dip extension with a clean forward tricep press.",
                    reasonNote = "Best choice if dips pinch the front of your shoulders.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Sphinx Forearm-to-Palm Press",
                    modality = "Floor • Heavy Tricep Lock",
                    animationType = ExerciseAnimationType.PLANK_HOLD,
                    formCue = "From forearm plank, press both elbows off floor simultaneously using triceps.",
                    reasonNote = "Harder pure-floor tricep isolation progression.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Staggered-Hand Narrow Push-Ups",
                    modality = "Floor • Full Bodyweight",
                    animationType = ExerciseAnimationType.STANDARD_PUSH_UPS,
                    formCue = "Offset narrow hands on floor for intense single-side tricep demand.",
                    reasonNote = "Tough floor tricep alternative.",
                    isBodyweight = true
                )
            )
        }

        if (isOverheadPress) {
            return listOf(
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_HARD,
                    name = "Couch-Elevated Pike Press",
                    modality = "Chair/Couch • Easier Angle",
                    animationType = ExerciseAnimationType.PIKE_SHOULDER_PRESS,
                    formCue = "Hands elevated on couch edge with hips high to dial back inverted load.",
                    reasonNote = "Reduces overhead bodyweight demand so form stays rock-solid.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.JOINT_FRIENDLY,
                    name = "Standing Wall-Slide Deltoid Press",
                    modality = "Wall • Zero Inversion",
                    animationType = ExerciseAnimationType.INCLINE_PUSH_UPS,
                    formCue = "Back flat against wall, glide wrists overhead to activate delts pain-free.",
                    reasonNote = "Zero upside-down pressure or wrist loading.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.EQUIPMENT_MISSING,
                    name = "Dolphin Forearm-to-Pike Press",
                    modality = "Pure Floor • Wrist-Free",
                    animationType = ExerciseAnimationType.COBRA_STRETCH,
                    formCue = "Press shoulders dynamically forward and back from forearm pike.",
                    reasonNote = "Zero chair or wall needed — intense deltoid burn without wrist bend.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Dive-Bomber Sweep Push-Ups",
                    modality = "Floor • Full Shoulder Arc",
                    animationType = ExerciseAnimationType.STANDARD_PUSH_UPS,
                    formCue = "Swoop chest low from high pike and reverse back through front delts.",
                    reasonNote = "Challenging full-range bodyweight shoulder press.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.EQUIPMENT_MISSING,
                    name = "Wall-Facing Shoulder Tap Hold",
                    modality = "Wall • Deltoid Stability",
                    animationType = ExerciseAnimationType.PLANK_HOLD,
                    formCue = "Shift weight calmly side to side to load each supporting shoulder.",
                    reasonNote = "Builds strong overhead stability cleanly.",
                    isBodyweight = true
                )
            )
        }

        if (isCardioJump) {
            return listOf(
                ReasonSwapOption(
                    reason = SwapReasonCategory.JOINT_FRIENDLY,
                    name = "High-Knee Tempo March",
                    modality = "Zero-Jump Cardio",
                    animationType = ExerciseAnimationType.JUMPING_JACKS,
                    formCue = "Drive knees briskly to hip height with tall posture and zero knee impact.",
                    reasonNote = "Protects knees and ankles while keeping heart rate in fat-burn zone.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.EQUIPMENT_MISSING,
                    name = "Shadow-Boxing Fast Feet Flow",
                    modality = "Small-Space Conditioning",
                    animationType = ExerciseAnimationType.JUMPING_JACKS,
                    formCue = "Crisp punch-and-pivot tempo burning calories silently in any room.",
                    reasonNote = "Apartment-friendly cardio with zero jumping noise.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_HARD,
                    name = "Standing Cross-Body Knee Drives",
                    modality = "Floor • Controlled Pace",
                    animationType = ExerciseAnimationType.FORWARD_LUNGES,
                    formCue = "Draw knee smoothly across toward opposite elbow at steady breath tempo.",
                    reasonNote = "Easier conditioning cadence combining cardio and core.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Burpee Step-Back Squat Thrusts",
                    modality = "Floor • High Output",
                    animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                    formCue = "Squat low, step crisply into tight plank, snap back and stand tall.",
                    reasonNote = "Higher full-body calorie burn without reckless landings.",
                    isBodyweight = true
                )
            )
        }

        return when (group) {
            MuscleGroupKey.CHEST, MuscleGroupKey.ARMS, MuscleGroupKey.CALISTHENICS -> listOf(
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_HARD,
                    name = "Half-Kneeling Slow Negative Push-Ups",
                    modality = "Floor • Controlled Regression",
                    animationType = ExerciseAnimationType.KNEE_PUSH_UPS,
                    formCue = "Lower slowly for 3 full seconds, pause softly, and press smoothly from knees.",
                    reasonNote = "Easier leverage that builds exact push-up strength fast.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.EQUIPMENT_MISSING,
                    name = "Hand-Release Floor Push-Ups",
                    modality = "Pure Floor • Zero Props",
                    animationType = ExerciseAnimationType.STANDARD_PUSH_UPS,
                    formCue = "Lower chest flat, lift palms 1 inch off floor, then press crisply tall.",
                    reasonNote = "Needs zero chair, bench, or wall — pure strict chest drive.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.JOINT_FRIENDLY,
                    name = "Countertop Wide-Grip Push-Ups",
                    modality = "Counter • Wrist & Shoulder Safe",
                    animationType = ExerciseAnimationType.INCLINE_PUSH_UPS,
                    formCue = "Elevated wide grip reduces wrist bend and front-shoulder load.",
                    reasonNote = "Comfortable chest stretch when floor pressing bothers wrists.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Plyometric Pause Push-Ups",
                    modality = "Floor • Explosive Chest",
                    animationType = ExerciseAnimationType.STANDARD_PUSH_UPS,
                    formCue = "Pause dead-still 2s at bottom, then drive up explosively.",
                    reasonNote = "Harder fast-twitch chest progression with zero gear.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Staggered-Hand Asymmetric Push-Ups",
                    modality = "Floor • Unilateral Focus",
                    animationType = ExerciseAnimationType.STANDARD_PUSH_UPS,
                    formCue = "Place one hand forward and one back to overload one pec side at a time.",
                    reasonNote = "Fresh unilateral chest stimulus without weights.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.JOINT_FRIENDLY,
                    name = "Wall Isometric Chest Squeeze",
                    modality = "Wall • Ultra-Gentle",
                    animationType = ExerciseAnimationType.INCLINE_PUSH_UPS,
                    formCue = "Press palms firmly into wall while squeezing chest tight for 3s per rep.",
                    reasonNote = "Safest chest option on sensitive joint days.",
                    isBodyweight = true
                )
            )

            MuscleGroupKey.BACK -> listOf(
                ReasonSwapOption(
                    reason = SwapReasonCategory.EQUIPMENT_MISSING,
                    name = "Prone Floor Towel Lat Pulls",
                    modality = "Floor + Towel • No Table",
                    animationType = ExerciseAnimationType.COBRA_STRETCH,
                    formCue = "Lie face-down, pull a taut towel overhead down to chest squeezing lats hard.",
                    reasonNote = "No sturdy table or doorframe nearby? Pure floor lat pulldown motion.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_HARD,
                    name = "Prone Y-T-W Scapular Raises",
                    modality = "Floor • Upper-Back Control",
                    animationType = ExerciseAnimationType.COBRA_STRETCH,
                    formCue = "Lift thumbs smoothly in Y, T, and W angles to fire mid-traps and rear delts.",
                    reasonNote = "Easier floor-only progression without pulling full bodyweight.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.JOINT_FRIENDLY,
                    name = "Reverse Snow-Angel Floor Sweeps",
                    modality = "Floor • Zero Grip Strain",
                    animationType = ExerciseAnimationType.COBRA_STRETCH,
                    formCue = "Hover arms cleanly off floor and sweep from hips to overhead slowly.",
                    reasonNote = "Ideal if wrists, forearms, or elbows feel fatigued.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Bed-Sheet Door Anchor Rows",
                    modality = "Knotted Sheet • Heavy Pull",
                    animationType = ExerciseAnimationType.DOORFRAME_ROW,
                    formCue = "Knot a sturdy sheet over top of closed door and row chest cleanly up.",
                    reasonNote = "Deep full-range bodyweight row with adjustable foot angle.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.EQUIPMENT_MISSING,
                    name = "Superman Hold & Elbow Pull-Back",
                    modality = "Pure Floor • Full Back",
                    animationType = ExerciseAnimationType.DOORFRAME_ROW,
                    formCue = "Lift chest lightly and drive elbows back toward ribs for a 2s squeeze.",
                    reasonNote = "Zero props needed — trains lats, mid-back, and posture together.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Underhand Supinated Table Rows",
                    modality = "Table • Bicep & Lat Power",
                    animationType = ExerciseAnimationType.DOORFRAME_ROW,
                    formCue = "Palms-up grip under sturdy table lets you pull deeper for peak back density.",
                    reasonNote = "Stronger pulling angle for thicker lats and biceps.",
                    isBodyweight = true
                )
            )

            MuscleGroupKey.LEGS, MuscleGroupKey.GLUTES -> {
                val isGluteFocus = group == MuscleGroupKey.GLUTES || "bridge" in lower || "thrust" in lower || "kickback" in lower || "abduction" in lower
                if (isGluteFocus) {
                    listOf(
                        ReasonSwapOption(
                            reason = SwapReasonCategory.EQUIPMENT_MISSING,
                            name = "Frog-Pump Supine Glute Bridges",
                            modality = "Pure Floor • High Glute Burn",
                            animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                            formCue = "Press soles of feet together, knees wide, and pump hips smoothly.",
                            reasonNote = "Zero couch or chair needed — fires glute max intensely on the floor.",
                            isBodyweight = true
                        ),
                        ReasonSwapOption(
                            reason = SwapReasonCategory.TOO_HARD,
                            name = "Glute Bridge Alternating March",
                            modality = "Floor • Controlled Unilateral",
                            animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                            formCue = "Hold hips level in bridge and lift one foot 2 inches at a time.",
                            reasonNote = "Easier controlled bridge progression building single-leg glute strength.",
                            isBodyweight = true
                        ),
                        ReasonSwapOption(
                            reason = SwapReasonCategory.JOINT_FRIENDLY,
                            name = "Side-Lying Clamshell Hip Openers",
                            modality = "Floor • Zero Knee Load",
                            animationType = ExerciseAnimationType.FORWARD_LUNGES,
                            formCue = "Stack hips and open top knee cleanly with a 2s outer-glute squeeze.",
                            reasonNote = "Best choice when knees, ankles, or lower back feel sensitive.",
                            isBodyweight = true
                        ),
                        ReasonSwapOption(
                            reason = SwapReasonCategory.TOO_EASY,
                            name = "Single-Leg Floor Glute Bridge",
                            modality = "Floor • Unilateral Lockout",
                            animationType = ExerciseAnimationType.FORWARD_LUNGES,
                            formCue = "Extend one leg straight and drive through planted heel for 2s top hold.",
                            reasonNote = "Doubles bodyweight glute demand with zero equipment.",
                            isBodyweight = true
                        ),
                        ReasonSwapOption(
                            reason = SwapReasonCategory.EQUIPMENT_MISSING,
                            name = "Quadruped Donkey Kick Pulses",
                            modality = "Mat • Upper Glute Shelf",
                            animationType = ExerciseAnimationType.FORWARD_LUNGES,
                            formCue = "Keep ribs tucked and press heel cleanly toward ceiling without arching back.",
                            reasonNote = "Pure floor glute-shelf isolation.",
                            isBodyweight = true
                        )
                    )
                } else {
                    listOf(
                        ReasonSwapOption(
                            reason = SwapReasonCategory.EQUIPMENT_MISSING,
                            name = "Lateral Side-to-Side Cossack Squats",
                            modality = "Pure Floor • Quads & Hips",
                            animationType = ExerciseAnimationType.FORWARD_LUNGES,
                            formCue = "Shift smoothly into one bent leg while keeping the straight heel planted.",
                            reasonNote = "Zero chair needed — builds strong quads and hip mobility together.",
                            isBodyweight = true
                        ),
                        ReasonSwapOption(
                            reason = SwapReasonCategory.TOO_HARD,
                            name = "Chair Box Touch-and-Go Squats",
                            modality = "Chair Target • Safe Depth",
                            animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                            formCue = "Tap sturdy chair seat lightly with glutes and drive straight back up.",
                            reasonNote = "Easier repeatable squat depth with built-in confidence.",
                            isBodyweight = true
                        ),
                        ReasonSwapOption(
                            reason = SwapReasonCategory.JOINT_FRIENDLY,
                            name = "Isometric Wall Sit Hold",
                            modality = "Wall • Zero Joint Impact",
                            animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
                            formCue = "Press lower back flat into wall with thighs near parallel and breathe steady.",
                            reasonNote = "Intense quad burn with zero repetitive knee bending.",
                            isBodyweight = true
                        ),
                        ReasonSwapOption(
                            reason = SwapReasonCategory.TOO_EASY,
                            name = "1.5-Rep Pulse Split Squats",
                            modality = "Floor • Heavy Single-Leg",
                            animationType = ExerciseAnimationType.FORWARD_LUNGES,
                            formCue = "Drop low, pulse halfway up, drop again, then stand — nonstop quad tension.",
                            reasonNote = "Steps up unilateral leg burn sharply without weights.",
                            isBodyweight = true
                        ),
                        ReasonSwapOption(
                            reason = SwapReasonCategory.JOINT_FRIENDLY,
                            name = "Alternating Curtsy Step Lunges",
                            modality = "Pure Floor • Glute & Quad",
                            animationType = ExerciseAnimationType.FORWARD_LUNGES,
                            formCue = "Controlled diagonal step-back protecting front knee tracking.",
                            reasonNote = "Smooth knee-friendly lower-body alternative.",
                            isBodyweight = true
                        )
                    )
                }
            }

            else -> listOf(
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_HARD,
                    name = "Alternating Heel-Tap Floor Crunches",
                    modality = "Floor • Controlled Core",
                    animationType = ExerciseAnimationType.ABDOMINAL_CRUNCHES,
                    formCue = "Hover shoulder blades gently and tap left and right heels smoothly.",
                    reasonNote = "Easier controlled core movement without hip-flexor takeover.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.JOINT_FRIENDLY,
                    name = "Supine Dead-Bug Core Control",
                    modality = "Floor • Neck & Spine Safe",
                    animationType = ExerciseAnimationType.ABDOMINAL_CRUNCHES,
                    formCue = "Press lower back flat into floor while extending opposite arm and leg.",
                    reasonNote = "Zero neck pull or lower-back arching.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.EQUIPMENT_MISSING,
                    name = "Slow Tempo Bicycle Crunches",
                    modality = "Pure Floor • Full Abs",
                    animationType = ExerciseAnimationType.ABDOMINAL_CRUNCHES,
                    formCue = "Rotate ribcage cleanly toward opposite knee with a 1s pause each side.",
                    reasonNote = "Hits upper abs, lower abs, and obliques together on any floor.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.TOO_EASY,
                    name = "Hollow-Body Isometric Hold",
                    modality = "Floor • Gymnastics Core",
                    animationType = ExerciseAnimationType.PLANK_HOLD,
                    formCue = "Glue lower back to floor, extend arms and legs long, and lock ribs down.",
                    reasonNote = "Harder full-trunk calisthenics core progression.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.JOINT_FRIENDLY,
                    name = "Side Forearm Plank Hip Lifts",
                    modality = "Floor • Deep Obliques",
                    animationType = ExerciseAnimationType.PLANK_HOLD,
                    formCue = "Stack shoulders cleanly and dip/lift hip smoothly to carve side waist.",
                    reasonNote = "Trains obliques cleanly with neutral spine.",
                    isBodyweight = true
                ),
                ReasonSwapOption(
                    reason = SwapReasonCategory.EQUIPMENT_MISSING,
                    name = "Slow-Mountain-Climber Knee Drives",
                    modality = "Floor • Dynamic Core",
                    animationType = ExerciseAnimationType.PLANK_HOLD,
                    formCue = "Drive each knee deliberately toward chest while keeping hips rock-steady.",
                    reasonNote = "Dynamic floor core alternative requiring zero gear.",
                    isBodyweight = true
                )
            )
        }
    }

    private fun ensureUniqueGifs(moves: List<ResearchedMove>): List<ResearchedMove> {
        val seenGifs = mutableSetOf<String>()
        val result = mutableListOf<ResearchedMove>()
        moves.forEach { m ->
            val gif = ExerciseAnimationMediaResolver.resolveStaticGifUrl(m.name, m.animationType)
            if (seenGifs.add(gif)) {
                result += m
            }
        }
        return result
    }

    fun deduplicateSpecGifs(specs: List<ApexCoachMovementSpec>): List<ApexCoachMovementSpec> {
        val seenGifs = mutableSetOf<String>()
        val seenNames = mutableSetOf<String>()
        return specs.filter { spec ->
            val normName = normalizeSwapKey(spec.name)
            val gif = ExerciseAnimationMediaResolver.resolveStaticGifUrl(spec.name, spec.animationType)
            seenNames.add(normName) && seenGifs.add(gif)
        }
    }
}
