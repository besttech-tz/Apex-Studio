package com.example.domain

import com.example.data.local.TrainingEnvironment
import com.example.system.ExerciseAnimationMediaResolver
import java.util.concurrent.ConcurrentHashMap

/**
 * Muscle-focus tabs shown on the clean Training Home dashboard (matching the
 * Body Focus -> Beginner / Intermediate / Advanced 3-tier progression layout).
 */
enum class BodyFocusTierTab(
    val id: String,
    val label: String,
    val primaryGroup: MuscleGroupKey,
    val secondaryGroup: MuscleGroupKey,
    val category: SpecialtyTrackCategory,
    val goalFocus: PackGoalFocus,
    val badgeColorHex: Long
) {
    ABS(
        id = "abs",
        label = "Abs",
        primaryGroup = MuscleGroupKey.ABS_CORE,
        secondaryGroup = MuscleGroupKey.FAT_BURN,
        category = SpecialtyTrackCategory.CORE_WAIST,
        goalFocus = PackGoalFocus.CORE_WAIST_CINCH,
        badgeColorHex = 0xFF1D63ED
    ),
    ARM(
        id = "arm",
        label = "Arm",
        primaryGroup = MuscleGroupKey.ARMS,
        secondaryGroup = MuscleGroupKey.SHOULDERS,
        category = SpecialtyTrackCategory.ARMS_POSTURE,
        goalFocus = PackGoalFocus.MUSCLE_HYPERTROPHY,
        badgeColorHex = 0xFF0F766E
    ),
    CHEST(
        id = "chest",
        label = "Chest",
        primaryGroup = MuscleGroupKey.CHEST,
        secondaryGroup = MuscleGroupKey.ARMS,
        category = SpecialtyTrackCategory.MUSCLE_FOCUS,
        goalFocus = PackGoalFocus.MUSCLE_HYPERTROPHY,
        badgeColorHex = 0xFF1E3A8A
    ),
    LEG(
        id = "leg",
        label = "Leg",
        primaryGroup = MuscleGroupKey.LEGS,
        secondaryGroup = MuscleGroupKey.GLUTES,
        category = SpecialtyTrackCategory.MUSCLE_FOCUS,
        goalFocus = PackGoalFocus.MUSCLE_HYPERTROPHY,
        badgeColorHex = 0xFF0369A1
    ),
    GLUTES(
        id = "glutes",
        label = "Glutes",
        primaryGroup = MuscleGroupKey.GLUTES,
        secondaryGroup = MuscleGroupKey.LEGS,
        category = SpecialtyTrackCategory.MUSCLE_FOCUS,
        goalFocus = PackGoalFocus.GLUTES_CURVES,
        badgeColorHex = 0xFFBE185D
    ),
    SHOULDER_BACK(
        id = "shoulder_back",
        label = "Shoulder & Back",
        primaryGroup = MuscleGroupKey.BACK,
        secondaryGroup = MuscleGroupKey.SHOULDERS,
        category = SpecialtyTrackCategory.STRENGTH_GRIP,
        goalFocus = PackGoalFocus.MUSCLE_HYPERTROPHY,
        badgeColorHex = 0xFF334155
    ),
    CALISTHENICS(
        id = "calisthenics",
        label = "Calisthenics",
        primaryGroup = MuscleGroupKey.CALISTHENICS,
        secondaryGroup = MuscleGroupKey.ABS_CORE,
        category = SpecialtyTrackCategory.CALISTHENICS,
        goalFocus = PackGoalFocus.CALISTHENICS_CONTROL,
        badgeColorHex = 0xFF9A3412
    );

    companion object {
        fun tabsForEnvironment(environment: TrainingEnvironment): List<BodyFocusTierTab> =
            if (environment == TrainingEnvironment.GYM) {
                entries.filterNot { it == CALISTHENICS }
            } else {
                entries
            }
    }
}

/**
 * 2-row Quick Filter chips shown below Body Focus on the Training Home.
 */
enum class QuickFilterTag(
    val id: String,
    val label: String,
    val subtitle: String,
    val rowGroup: Int
) {
    WARM_UP("warm_up", "Warm-Up", "Joint openers & blood-flow prep", 1),
    UNDER_10_MIN("under_10", "< 10 mins", "Fast, zero-excuse mini sessions", 1),
    BEGINNER("beginner", "Beginner", "Low-impact, joint-friendly progressions", 1),
    BURN_FAT("burn_fat", "Burn Fat", "High-output metabolic circuits", 1),
    NO_JUMPING("no_jumping", "No Jumping", "Apartment & knee-friendly routines", 2),
    ADVANCED("advanced", "Advanced", "High-tension strength & skill packs", 2),
    STRETCH("stretch", "Stretch", "Deep decompression & flexibility", 2),
    POSTURE_RELIEF("posture", "Posture & Relief", "Neck, spine & desk-slouch reset", 2)
}

enum class PopularGoalTab(val id: String, val label: String) {
    BUILD_MUSCLE("build_muscle", "Build Muscle"),
    BURN_FAT("burn_fat", "Burn Fat"),
    KEEP_FIT("keep_fit", "Keep Fit")
}

data class BodyFocusTierCardModel(
    val tab: BodyFocusTierTab,
    val tierName: String,
    val boltCount: Int,
    val experienceLevel: ExperienceLevel,
    val workout: QuickStrikeWorkout
)

data class CustomLibraryMoveItem(
    val id: String,
    val muscleGroup: MuscleGroupKey,
    val move: ResearchedMove
)

/**
 * Structured 8-10 Exercise Body-Focus Tier Engine, Quick Filter Matcher,
 * Popular Goal Curations, and Custom Workout Library Builder.
 *
 * CRITICAL DESIGN INVARIANTS:
 * 1. Strictly honors TrainingEnvironment.GYM (commercial gym equipment) vs
 *    TrainingEnvironment.HOME (100% zero-equipment bodyweight).
 * 2. Draws EXCLUSIVELY from ExerciseResearchMatrix.getTieredMainMoves + warmup/cooldown
 *    pools — NEVER from the disjoint substitute swap vault — preserving 0% overlap
 *    when the user swaps Exercise A for Z/Q/Y/T.
 * 3. Guarantees 100% unique exercise names AND unique GIF URLs inside every workout.
 */
object BodyFocusTierCatalog {

    private data class AuxiliaryMove(
        val name: String,
        val targetMuscle: String,
        val animationType: ExerciseAnimationType,
        val repsOrTime: String,
        val sets: Int,
        val formCue: String
    )

    private val EXTRA_WARMUP_POOL_GYM = listOf(
        AuxiliaryMove("Dynamic Scapular Back Opener", "Upper Back & Rotator Cuff", ExerciseAnimationType.DOORFRAME_ROW, "40s", 1, "Sweep shoulder blades smoothly back and down to prep pressing & pulling joints."),
        AuxiliaryMove("Standing Chest & Posture Opener", "Chest & Front Shoulders", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "40s", 1, "Open arms wide at shoulder height with tall ribs and smooth breathing."),
        AuxiliaryMove("Dynamic Squat Opener", "Hips, Knees & Ankles", ExerciseAnimationType.BODYWEIGHT_SQUATS, "45s", 1, "Sink calmly into comfortable squat depth to lubricate knees and hip capsules."),
        AuxiliaryMove("Cat-Cow Spine Wave", "Thoracic Spine & Core", ExerciseAnimationType.COBRA_STRETCH, "40s", 1, "Alternate gentle arch and round through the mid-back with nasal breaths.")
    )

    private val EXTRA_WARMUP_POOL_HOME = listOf(
        AuxiliaryMove("Low-Impact Step Jacks", "Full-Body Warm-Up", ExerciseAnimationType.JUMPING_JACKS, "45s", 1, "Step side-to-side smoothly while raising arms overhead to raise heart rate safely."),
        AuxiliaryMove("Dynamic Squat Opener", "Hips & Ankles", ExerciseAnimationType.BODYWEIGHT_SQUATS, "40s", 1, "Ease into smooth bodyweight squats with chest tall and heels grounded."),
        AuxiliaryMove("Standing Chest & Posture Opener", "Shoulders & Chest", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "40s", 1, "Sweep arms open cleanly and relax traps away from your ears."),
        AuxiliaryMove("Cat-Cow Spine Wave", "Spine & Core Prep", ExerciseAnimationType.COBRA_STRETCH, "40s", 1, "Move vertebrae one by one to wake up core stability before work sets.")
    )

    private val EXTRA_COOLDOWN_POOL = listOf(
        AuxiliaryMove("Cobra Abdominal Stretch", "Core & Hip Flexors", ExerciseAnimationType.COBRA_STRETCH, "40s", 1, "Press softly through palms, keep shoulders low, and take slow nasal breaths."),
        AuxiliaryMove("Runner's Hip Flexor Lunge Stretch", "Hip Flexors & Quads", ExerciseAnimationType.FORWARD_LUNGES, "45s", 1, "Tuck pelvis slightly and lean forward gently to release tight hip flexors."),
        AuxiliaryMove("Overhead Shoulder & Tricep Stretch", "Triceps & Lats", ExerciseAnimationType.PIKE_SHOULDER_PRESS, "40s", 1, "Reach one elbow tall and hold calm, pain-free tension across the upper arm."),
        AuxiliaryMove("Kneeling Lat & Back Stretch", "Lats & Mid-Back", ExerciseAnimationType.DOORFRAME_ROW, "40s", 1, "Sit hips back smoothly and lengthen arms forward to decompress the spine."),
        AuxiliaryMove("Standing Hamstring Reach Stretch", "Hamstrings & Lower Back", ExerciseAnimationType.BODYWEIGHT_SQUATS, "40s", 1, "Hinge smoothly with soft knees and breathe out into a relaxed posterior stretch.")
    )

    private val tieredPacksCache = ConcurrentHashMap<String, List<BodyFocusTierCardModel>>()
    private val popularGoalsCache = ConcurrentHashMap<String, List<QuickStrikeWorkout>>()

    fun warmUpTierCatalogs() {
        for (env in TrainingEnvironment.entries) {
            for (tab in BodyFocusTierTab.entries) {
                buildTieredPacksForTab(tab, env, isOverweightOrObese = false)
            }
            for (sex in BiologicalSex.entries) {
                for (goal in PopularGoalTab.entries) {
                    workoutsForPopularGoal(goal, env, sex)
                }
            }
        }
    }

    /**
     * Returns the 3 stacked cards (Beginner ⚡, Intermediate ⚡⚡, Advanced ⚡⚡⚡)
     * for the active Body Focus tab and Gym vs Home mode.
     * Each card packs 8–10 distinct exercises (Warm-Up + Main + Cool-Down) with zero repeats.
     */
    fun buildTieredPacksForTab(
        tab: BodyFocusTierTab,
        environment: TrainingEnvironment,
        isOverweightOrObese: Boolean = false,
        permanentSwaps: Map<String, String> = emptyMap()
    ): List<BodyFocusTierCardModel> {
        val cacheKey = if (permanentSwaps.isEmpty()) {
            "${tab.name}_${environment.name}_$isOverweightOrObese"
        } else {
            null
        }
        if (cacheKey != null) {
            tieredPacksCache[cacheKey]?.let { return it }
        }

        val tiers = listOf(
            Triple("Beginner", 1, ExperienceLevel.NEW_BEGINNER),
            Triple("Intermediate", 2, ExperienceLevel.BEGINNER_JOINT_SAFE),
            Triple("Advanced", 3, ExperienceLevel.INTERMEDIATE)
        )
        val computed = tiers.mapIndexed { tierIdx, (tierName, bolts, expLevel) ->
            val targetMainCount = when (bolts) {
                1 -> 5
                2 -> 6
                else -> 6
            }
            val specs = assembleFullDepthWorkoutSpecs(
                packId = "bf_${tab.id}_${environment.id.lowercase()}_t$bolts",
                primaryGroup = tab.primaryGroup,
                secondaryGroup = tab.secondaryGroup,
                environment = environment,
                level = expLevel,
                targetMainCount = targetMainCount,
                warmupCount = 2,
                cooldownCount = if (bolts >= 2) 2 else 1,
                tierIndex = tierIdx,
                isOverweightOrObese = isOverweightOrObese,
                permanentSwaps = permanentSwaps
            )
            val estMinutes = when (bolts) {
                1 -> (specs.size * 2).coerceIn(14, 18)
                2 -> (specs.size * 2 + 2).coerceIn(18, 24)
                else -> (specs.size * 2 + 5).coerceIn(22, 28)
            }
            val estKcal = (estMinutes * if (tab == BodyFocusTierTab.ABS || tab == BodyFocusTierTab.LEG) 9 else 8)
                .coerceIn(110, 290)
            val envLabel = if (environment == TrainingEnvironment.GYM) "Gym" else "Home"
            val title = "${tab.label} $tierName"
            val subtitle = "$envLabel • ${specs.size} distinct moves • Zero repeats"

            val workout = QuickStrikeWorkout(
                id = "bf_${tab.id}_${environment.id.lowercase()}_t$bolts",
                title = title,
                subtitle = subtitle,
                durationLabel = "$estMinutes mins",
                durationMinutes = estMinutes,
                caloriesKcal = estKcal,
                iconTag = "${tab.label.uppercase()} • ${tierName.uppercase()}",
                badgeColorHex = tab.badgeColorHex,
                exercises = specs,
                category = tab.category,
                equipmentMode = if (environment == TrainingEnvironment.GYM) {
                    PackEquipmentMode.FULL_GYM
                } else {
                    PackEquipmentMode.NO_EQUIPMENT_HOME
                },
                goalFocus = tab.goalFocus,
                audienceTag = "$tierName • $envLabel",
                expectedResultsTimeline = when (bolts) {
                    1 -> "2–3 weeks: stronger base control & cleaner technique"
                    2 -> "4–6 weeks: noticeable muscle density & stamina jump"
                    else -> "6–10 weeks: sharper definition & peak strength output"
                }
            )
            BodyFocusTierCardModel(
                tab = tab,
                tierName = tierName,
                boltCount = bolts,
                experienceLevel = expLevel,
                workout = workout
            )
        }
        if (cacheKey != null) {
            tieredPacksCache[cacheKey] = computed
        }
        return computed
    }

    /**
     * Assembles a full 8–10 exercise workout (Warm-Up + Main + Cool-Down) with 100% unique
     * names and GIF URLs, strictly respecting Gym vs Home and never pulling from the
     * disjoint substitute vault.
     */
    fun assembleFullDepthWorkoutSpecs(
        packId: String,
        primaryGroup: MuscleGroupKey,
        secondaryGroup: MuscleGroupKey,
        environment: TrainingEnvironment,
        level: ExperienceLevel,
        targetMainCount: Int = 5,
        warmupCount: Int = 2,
        cooldownCount: Int = 1,
        tierIndex: Int = 0,
        isOverweightOrObese: Boolean = false,
        permanentSwaps: Map<String, String> = emptyMap()
    ): List<ApexCoachMovementSpec> {
        val usedNames = mutableSetOf<String>()
        val usedGifs = mutableSetOf<String>()

        fun reserveIfUnique(name: String, animationType: ExerciseAnimationType): Boolean {
            val norm = ExerciseResearchMatrix.normalizeSwapKey(name)
            val gif = ExerciseAnimationMediaResolver.resolveStaticGifUrl(name, animationType)
            if (norm in usedNames || gif in usedGifs) return false
            usedNames += norm
            usedGifs += gif
            return true
        }

        // 1. Warm-Up Prep (1-2 distinct mobility openers)
        val warmups = mutableListOf<ApexCoachMovementSpec>()
        val primaryWarmup = ExerciseResearchMatrix.buildWarmupSpec(primaryGroup, environment, isOverweightOrObese)
        if (reserveIfUnique(primaryWarmup.name, primaryWarmup.animationType)) {
            warmups += primaryWarmup.copy(id = "${packId}_wu_1", stationOrder = 1)
        }
        val extraWarmupSource = if (environment == TrainingEnvironment.GYM) EXTRA_WARMUP_POOL_GYM else EXTRA_WARMUP_POOL_HOME
        for (candidate in extraWarmupSource) {
            if (warmups.size >= warmupCount) break
            if (reserveIfUnique(candidate.name, candidate.animationType)) {
                warmups += ApexCoachMovementSpec(
                    id = "${packId}_wu_${warmups.size + 1}",
                    stationOrder = warmups.size + 1,
                    name = candidate.name,
                    stationBadge = "WARM-UP ${warmups.size + 1}",
                    targetMusclePill = candidate.targetMuscle,
                    setsAndRepsLabel = "1 Set × ${candidate.repsOrTime}",
                    totalSets = candidate.sets,
                    defaultLoadKg = 0f,
                    formCueSummary = candidate.formCue,
                    animationType = candidate.animationType
                )
            }
        }

        // 2. Main Workout (5-6 distinct exercises from getTieredMainMoves only)
        val primaryPool = ExerciseResearchMatrix.getTieredMainMoves(primaryGroup, environment, level, isOverweightOrObese)
        val secondaryPool = ExerciseResearchMatrix.getTieredMainMoves(secondaryGroup, environment, level, isOverweightOrObese)
        val adjacentLevel = when (level) {
            ExperienceLevel.NEW_BEGINNER -> ExperienceLevel.BEGINNER_JOINT_SAFE
            ExperienceLevel.BEGINNER_JOINT_SAFE -> ExperienceLevel.INTERMEDIATE
            ExperienceLevel.INTERMEDIATE -> ExperienceLevel.BEGINNER_JOINT_SAFE
        }
        val adjacentPrimaryPool = ExerciseResearchMatrix.getTieredMainMoves(primaryGroup, environment, adjacentLevel, isOverweightOrObese)
        val synergistGroup = when (primaryGroup) {
            MuscleGroupKey.CHEST -> MuscleGroupKey.SHOULDERS
            MuscleGroupKey.ARMS -> MuscleGroupKey.CHEST
            MuscleGroupKey.LEGS -> MuscleGroupKey.GLUTES
            MuscleGroupKey.GLUTES -> MuscleGroupKey.LEGS
            MuscleGroupKey.BACK -> MuscleGroupKey.ARMS
            MuscleGroupKey.SHOULDERS -> MuscleGroupKey.CHEST
            MuscleGroupKey.CALISTHENICS -> MuscleGroupKey.SHOULDERS
            else -> MuscleGroupKey.FULL_BODY
        }
        val synergistPool = ExerciseResearchMatrix.getTieredMainMoves(
            group = synergistGroup,
            environment = environment,
            level = level,
            isOverweightOrObese = isOverweightOrObese
        )
        val fallbackFullBody = ExerciseResearchMatrix.getTieredMainMoves(
            group = MuscleGroupKey.FULL_BODY,
            environment = environment,
            level = level,
            isOverweightOrObese = isOverweightOrObese
        )

        val pickedMain = mutableListOf<ResearchedMove>()
        fun tryPickMain(move: ResearchedMove) {
            if (pickedMain.size >= targetMainCount) return
            if (reserveIfUnique(move.name, move.animationType)) {
                pickedMain += move
            }
        }

        val shift = tierIndex
        rotate(primaryPool, shift).forEach { tryPickMain(it) }
        rotate(secondaryPool, shift).take(2).forEach { tryPickMain(it) }
        rotate(adjacentPrimaryPool, shift + 1).forEach { tryPickMain(it) }
        rotate(secondaryPool, shift + 1).forEach { tryPickMain(it) }
        rotate(synergistPool, shift).forEach { tryPickMain(it) }
        rotate(fallbackFullBody, shift).forEach { tryPickMain(it) }

        val mainSpecs = pickedMain.mapIndexed { idx, move ->
            val unitLabel = if (move.isTimedSeconds || move.repsOrTime.endsWith("s", ignoreCase = true)) "Hold" else "Reps"
            val load = if (environment == TrainingEnvironment.HOME) 0f else move.defaultLoadKg
            val baseSpec = ApexCoachMovementSpec(
                id = "${packId}_m${idx + 1}",
                stationOrder = warmups.size + idx + 1,
                name = move.name,
                stationBadge = "MAIN ${idx + 1}",
                targetMusclePill = move.targetMuscle,
                setsAndRepsLabel = "${move.sets} Sets × ${move.repsOrTime} $unitLabel",
                totalSets = move.sets,
                defaultLoadKg = load,
                formCueSummary = move.formCue,
                animationType = move.animationType
            )
            ExerciseResearchMatrix.applyPermanentSwapToSpec(
                spec = baseSpec,
                environment = environment,
                level = level,
                permanentSwaps = permanentSwaps
            )
        }

        // 3. Cool-Down Stretch (1-2 distinct static stretches)
        val cooldowns = mutableListOf<ApexCoachMovementSpec>()
        val primaryCooldown = ExerciseResearchMatrix.buildCooldownSpec(primaryGroup, stationOrder = warmups.size + mainSpecs.size + 1)
        if (reserveIfUnique(primaryCooldown.name, primaryCooldown.animationType)) {
            cooldowns += primaryCooldown.copy(id = "${packId}_cd_1", stationOrder = warmups.size + mainSpecs.size + 1)
        }
        for (candidate in EXTRA_COOLDOWN_POOL) {
            if (cooldowns.size >= cooldownCount) break
            if (reserveIfUnique(candidate.name, candidate.animationType)) {
                cooldowns += ApexCoachMovementSpec(
                    id = "${packId}_cd_${cooldowns.size + 1}",
                    stationOrder = warmups.size + mainSpecs.size + cooldowns.size + 1,
                    name = candidate.name,
                    stationBadge = "STRETCH ${cooldowns.size + 1}",
                    targetMusclePill = candidate.targetMuscle,
                    setsAndRepsLabel = "1 Set × ${candidate.repsOrTime} Hold",
                    totalSets = candidate.sets,
                    defaultLoadKg = 0f,
                    formCueSummary = candidate.formCue,
                    animationType = candidate.animationType
                )
            }
        }

        return ExerciseResearchMatrix.deduplicateSpecGifs(warmups + mainSpecs + cooldowns)
    }

    /**
     * Filters and ranks workouts for any Quick Filter chip on the Training Home.
     */
    fun filterWorkoutsByTag(
        tag: QuickFilterTag,
        environment: TrainingEnvironment,
        sex: BiologicalSex,
        isOverweightOrObese: Boolean = false
    ): List<QuickStrikeWorkout> {
        val baseCatalog = HomeWorkoutCatalog.workoutsForEnvironment(sex, environment)
        val beginnerTierPacks = BodyFocusTierTab.entries.take(5).map { tab ->
            buildTieredPacksForTab(tab, environment, isOverweightOrObese).first().workout
        }
        val advancedTierPacks = BodyFocusTierTab.entries.take(5).map { tab ->
            buildTieredPacksForTab(tab, environment, isOverweightOrObese).last().workout
        }

        val matches = when (tag) {
            QuickFilterTag.WARM_UP -> {
                val quickWarmupPack = QuickStrikeWorkout(
                    id = "qf_full_warmup_${environment.id.lowercase()}",
                    title = if (environment == TrainingEnvironment.GYM) "Pre-Gym Joint & Mobility Warm-Up" else "5-Min Full-Body Home Warm-Up",
                    subtitle = "Lubricate shoulders, spine, hips & knees before work sets",
                    durationLabel = "6 mins",
                    durationMinutes = 6,
                    caloriesKcal = 45,
                    iconTag = "WARM-UP",
                    badgeColorHex = 0xFFEA580C,
                    exercises = (if (environment == TrainingEnvironment.GYM) EXTRA_WARMUP_POOL_GYM else EXTRA_WARMUP_POOL_HOME)
                        .mapIndexed { idx, m ->
                            ApexCoachMovementSpec(
                                id = "qf_wu_${idx + 1}",
                                stationOrder = idx + 1,
                                name = m.name,
                                stationBadge = "WARM-UP ${idx + 1}",
                                targetMusclePill = m.targetMuscle,
                                setsAndRepsLabel = "1 Set × ${m.repsOrTime}",
                                totalSets = 1,
                                defaultLoadKg = 0f,
                                formCueSummary = m.formCue,
                                animationType = m.animationType
                            )
                        },
                    category = SpecialtyTrackCategory.VITALITY_KEGEL,
                    equipmentMode = if (environment == TrainingEnvironment.GYM) PackEquipmentMode.FULL_GYM else PackEquipmentMode.NO_EQUIPMENT_HOME,
                    goalFocus = PackGoalFocus.MOBILITY_VITALITY
                )
                listOf(quickWarmupPack) + baseCatalog.filter {
                    "warm" in it.title.lowercase() || "morning" in it.title.lowercase() || "stretch" in it.title.lowercase()
                }
            }
            QuickFilterTag.UNDER_10_MIN -> {
                val expressLead = if (environment == TrainingEnvironment.GYM) {
                    QuickStrikeWorkout(
                        id = "qf_gym_express_8min",
                        title = "8-Min Gym Express Full-Body",
                        subtitle = "Fast machine & dumbbell compound circuit when short on time",
                        durationLabel = "8 mins",
                        durationMinutes = 8,
                        caloriesKcal = 95,
                        iconTag = "GYM EXPRESS",
                        badgeColorHex = 0xFF2563EB,
                        exercises = listOf(
                            ApexCoachMovementSpec(
                                id = "qf_ge_1",
                                stationOrder = 1,
                                name = "Dumbbell Goblet Squat",
                                stationBadge = "1. LEGS & CORE",
                                targetMusclePill = "Quads & Glutes",
                                setsAndRepsLabel = "2 Sets × 12 Reps",
                                totalSets = 2,
                                defaultLoadKg = 18f,
                                formCueSummary = "Hold dumbbell at sternum and sit smoothly between heels.",
                                animationType = ExerciseAnimationType.BODYWEIGHT_SQUATS
                            ),
                            ApexCoachMovementSpec(
                                id = "qf_ge_2",
                                stationOrder = 2,
                                name = "Seated Machine Chest Press",
                                stationBadge = "2. UPPER PUSH",
                                targetMusclePill = "Chest & Triceps",
                                setsAndRepsLabel = "2 Sets × 12 Reps",
                                totalSets = 2,
                                defaultLoadKg = 35f,
                                formCueSummary = "Pin shoulder blades back and press handles cleanly.",
                                animationType = ExerciseAnimationType.INCLINE_DB_PRESS
                            ),
                            ApexCoachMovementSpec(
                                id = "qf_ge_3",
                                stationOrder = 3,
                                name = "Wide-Grip Lat Pulldown",
                                stationBadge = "3. UPPER PULL",
                                targetMusclePill = "Lats & Mid-Back",
                                setsAndRepsLabel = "2 Sets × 12 Reps",
                                totalSets = 2,
                                defaultLoadKg = 40f,
                                formCueSummary = "Drive elbows down toward hips with tall chest.",
                                animationType = ExerciseAnimationType.LAT_PULLDOWN
                            )
                        ),
                        category = SpecialtyTrackCategory.MUSCLE_FOCUS,
                        equipmentMode = PackEquipmentMode.FULL_GYM,
                        goalFocus = PackGoalFocus.MUSCLE_HYPERTROPHY
                    )
                } else {
                    HomeWorkoutCatalog.LOW_ENERGY_RESCUE_WORKOUT
                }
                listOf(expressLead) + baseCatalog.filter { it.durationMinutes <= 12 }
            }
            QuickFilterTag.BEGINNER -> {
                beginnerTierPacks + baseCatalog.filter {
                    "beginner" in it.audienceTag.lowercase() || "all levels" in it.audienceTag.lowercase() || "stage 1" in it.title.lowercase()
                }
            }
            QuickFilterTag.BURN_FAT -> {
                baseCatalog.filter {
                    it.goalFocus == PackGoalFocus.FAT_LOSS_SLIMMING ||
                        "fat" in it.title.lowercase() || "burn" in it.title.lowercase() || "shred" in it.title.lowercase()
                }
            }
            QuickFilterTag.NO_JUMPING -> {
                baseCatalog.filter { w ->
                    w.exercises.none { ex ->
                        val n = ex.name.lowercase()
                        "jump" in n || "burpee" in n || "sprint" in n
                    }
                }
            }
            QuickFilterTag.ADVANCED -> {
                advancedTierPacks + baseCatalog.filter {
                    "stage 3" in it.title.lowercase() || "stage 4" in it.title.lowercase() ||
                        "elite" in it.title.lowercase() || "intermediate" in it.audienceTag.lowercase()
                }
            }
            QuickFilterTag.STRETCH -> {
                val deepStretchPack = QuickStrikeWorkout(
                    id = "qf_deep_stretch_reset_${environment.id.lowercase()}",
                    title = if (environment == TrainingEnvironment.GYM) {
                        "Post-Gym Mobility & Deep Stretch"
                    } else {
                        "Full-Body Home Stretch & Release"
                    },
                    subtitle = "Calm static holds for hips, chest, lats & hamstrings",
                    durationLabel = "8 mins",
                    durationMinutes = 8,
                    caloriesKcal = 35,
                    iconTag = "STRETCH",
                    badgeColorHex = 0xFF0D9488,
                    exercises = EXTRA_COOLDOWN_POOL.mapIndexed { idx, m ->
                        ApexCoachMovementSpec(
                            id = "qf_st_${idx + 1}",
                            stationOrder = idx + 1,
                            name = m.name,
                            stationBadge = "STRETCH ${idx + 1}",
                            targetMusclePill = m.targetMuscle,
                            setsAndRepsLabel = "1 Set × ${m.repsOrTime} Hold",
                            totalSets = 1,
                            defaultLoadKg = 0f,
                            formCueSummary = m.formCue,
                            animationType = m.animationType
                        )
                    },
                    category = SpecialtyTrackCategory.VITALITY_KEGEL,
                    equipmentMode = if (environment == TrainingEnvironment.GYM) {
                        PackEquipmentMode.FULL_GYM
                    } else {
                        PackEquipmentMode.NO_EQUIPMENT_HOME
                    },
                    goalFocus = PackGoalFocus.MOBILITY_VITALITY
                )
                listOf(deepStretchPack) + baseCatalog.filter {
                    "stretch" in it.title.lowercase() || "mobility" in it.title.lowercase() || "flexibility" in it.title.lowercase()
                }
            }
            QuickFilterTag.POSTURE_RELIEF -> {
                baseCatalog.filter {
                    it.goalFocus == PackGoalFocus.TONE_POSTURE ||
                        it.goalFocus == PackGoalFocus.MOBILITY_VITALITY ||
                        "posture" in it.title.lowercase() || "height" in it.title.lowercase() ||
                        "neck" in it.title.lowercase() || "relief" in it.title.lowercase()
                }
            }
        }

        return matches
            .distinctBy { it.id }
            .take(10)
    }

    /**
     * Returns curated Popular Goal packs strictly filtered to the active Gym or Home environment.
     */
    fun workoutsForPopularGoal(
        goalTab: PopularGoalTab,
        environment: TrainingEnvironment,
        sex: BiologicalSex
    ): List<QuickStrikeWorkout> {
        val cacheKey = "${goalTab.name}_${environment.name}_${sex.name}"
        popularGoalsCache[cacheKey]?.let { return it }

        val envPool = HomeWorkoutCatalog.workoutsForEnvironment(sex, environment)
        val tiered = BodyFocusTierTab.entries.take(5).map { tab ->
            buildTieredPacksForTab(tab, environment)[1].workout
        }
        val combined = (envPool + tiered).distinctBy { it.id }
        val computed = when (goalTab) {
            PopularGoalTab.BUILD_MUSCLE -> combined.filter {
                it.goalFocus == PackGoalFocus.MUSCLE_HYPERTROPHY ||
                    it.goalFocus == PackGoalFocus.GLUTES_CURVES ||
                    it.category == SpecialtyTrackCategory.MUSCLE_FOCUS ||
                    it.category == SpecialtyTrackCategory.STRENGTH_GRIP
            }
            PopularGoalTab.BURN_FAT -> combined.filter {
                it.goalFocus == PackGoalFocus.FAT_LOSS_SLIMMING ||
                    it.goalFocus == PackGoalFocus.CORE_WAIST_CINCH ||
                    "fat" in it.title.lowercase() || "shred" in it.title.lowercase()
            }
            PopularGoalTab.KEEP_FIT -> combined.filter {
                it.goalFocus == PackGoalFocus.TONE_POSTURE ||
                    it.goalFocus == PackGoalFocus.MOBILITY_VITALITY ||
                    it.category == SpecialtyTrackCategory.STAMINA_ENDURANCE ||
                    (environment != TrainingEnvironment.GYM && it.category == SpecialtyTrackCategory.CALISTHENICS) ||
                    it.category == SpecialtyTrackCategory.VITALITY_KEGEL
            }
        }.distinctBy { it.id }.take(6)
        popularGoalsCache[cacheKey] = computed
        return computed
    }

    /**
     * Live search across Body Focus tiered packs + environment-matched catalog workouts.
     */
    fun searchWorkouts(
        query: String,
        environment: TrainingEnvironment,
        sex: BiologicalSex
    ): List<QuickStrikeWorkout> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()
        val tiered = BodyFocusTierTab.tabsForEnvironment(environment).flatMap { tab ->
            buildTieredPacksForTab(tab, environment).map { it.workout }
        }
        val all = (tiered + HomeWorkoutCatalog.workoutsForEnvironment(sex, environment)).distinctBy { it.id }
        return all.filter { w ->
            q in w.title.lowercase() ||
                q in w.subtitle.lowercase() ||
                q in w.iconTag.lowercase() ||
                w.exercises.any { ex -> q in ex.name.lowercase() || q in ex.targetMusclePill.lowercase() }
        }.take(12)
    }

    /**
     * Deduplicated exercise library for the Custom Workout Builder strictly filtered
     * to the active Gym or Home environment.
     */
    fun buildCustomWorkoutLibrary(
        environment: TrainingEnvironment,
        isOverweightOrObese: Boolean = false
    ): List<CustomLibraryMoveItem> {
        val groups = buildList {
            add(MuscleGroupKey.CHEST)
            add(MuscleGroupKey.BACK)
            add(MuscleGroupKey.SHOULDERS)
            add(MuscleGroupKey.ARMS)
            add(MuscleGroupKey.LEGS)
            add(MuscleGroupKey.GLUTES)
            add(MuscleGroupKey.ABS_CORE)
            if (environment != TrainingEnvironment.GYM) {
                add(MuscleGroupKey.CALISTHENICS)
            }
            add(MuscleGroupKey.FAT_BURN)
        }
        val seenNames = mutableSetOf<String>()
        val items = mutableListOf<CustomLibraryMoveItem>()
        for (group in groups) {
            for (lvl in ExperienceLevel.entries) {
                val moves = ExerciseResearchMatrix.getTieredMainMoves(group, environment, lvl, isOverweightOrObese)
                for (m in moves) {
                    val key = ExerciseResearchMatrix.normalizeSwapKey(m.name)
                    if (seenNames.add(key)) {
                        items += CustomLibraryMoveItem(
                            id = "lib_${group.id.lowercase()}_${items.size}",
                            muscleGroup = group,
                            move = m
                        )
                    }
                }
            }
        }
        return items
    }

    /**
     * Packages user-selected custom exercises into an executable QuickStrikeWorkout.
     */
    fun createCustomQuickStrikeWorkout(
        title: String,
        selectedItems: List<CustomLibraryMoveItem>,
        environment: TrainingEnvironment
    ): QuickStrikeWorkout {
        val safeTitle = title.trim().ifBlank {
            if (environment == TrainingEnvironment.GYM) "My Custom Gym Session" else "My Custom Home Session"
        }
        val cleanItems = selectedItems.ifEmpty {
            buildCustomWorkoutLibrary(environment).take(5)
        }
        val specs = cleanItems.mapIndexed { idx, item ->
            val m = item.move
            val unitLabel = if (m.isTimedSeconds || m.repsOrTime.endsWith("s", ignoreCase = true)) "Hold" else "Reps"
            ApexCoachMovementSpec(
                id = "custom_ex_${idx + 1}",
                stationOrder = idx + 1,
                name = m.name,
                stationBadge = "CUSTOM ${idx + 1}",
                targetMusclePill = m.targetMuscle,
                setsAndRepsLabel = "${m.sets} Sets × ${m.repsOrTime} $unitLabel",
                totalSets = m.sets,
                defaultLoadKg = if (environment == TrainingEnvironment.HOME) 0f else m.defaultLoadKg,
                formCueSummary = m.formCue,
                animationType = m.animationType
            )
        }
        val totalSets = specs.sumOf { it.totalSets }
        val estMins = (totalSets * 1.4f).toInt().coerceIn(8, 45)
        val estKcal = (estMins * 8).coerceIn(60, 380)
        return QuickStrikeWorkout(
            id = "custom_workout_${System.currentTimeMillis()}",
            title = safeTitle,
            subtitle = "${if (environment == TrainingEnvironment.GYM) "Gym" else "Home"} • ${specs.size} custom exercises",
            durationLabel = "$estMins mins",
            durationMinutes = estMins,
            caloriesKcal = estKcal,
            iconTag = "CUSTOM WORKOUT",
            badgeColorHex = 0xFF0F172A,
            exercises = specs,
            category = SpecialtyTrackCategory.HOME_BACKUP,
            equipmentMode = if (environment == TrainingEnvironment.GYM) {
                PackEquipmentMode.FULL_GYM
            } else {
                PackEquipmentMode.NO_EQUIPMENT_HOME
            },
            goalFocus = PackGoalFocus.MUSCLE_HYPERTROPHY,
            audienceTag = "Custom • ${if (environment == TrainingEnvironment.GYM) "Gym" else "Home"}"
        )
    }

    private fun <T> rotate(list: List<T>, offset: Int): List<T> {
        if (list.size <= 1) return list
        val shift = ((offset % list.size) + list.size) % list.size
        return list.drop(shift) + list.take(shift)
    }
}
