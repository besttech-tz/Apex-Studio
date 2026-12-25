package com.example.domain

import com.example.data.local.TrainingEnvironment
import kotlin.math.roundToInt

/**
 * Daily physical readiness check-in on the Home Dashboard.
 * Automatically resets to NORMAL on a new calendar day so yesterday's fatigue never lingers.
 */
enum class DailyReadinessState(
    val id: String,
    val shortLabel: String,
    val statusSummary: String
) {
    FRESH(
        id = "FRESH",
        shortLabel = "Fresh",
        statusSummary = "Peak readiness • Push top-end target reps"
    ),
    NORMAL(
        id = "NORMAL",
        shortLabel = "Normal",
        statusSummary = "Steady energy • Standard coach prescription"
    ),
    LOW_ENERGY(
        id = "LOW_ENERGY",
        shortLabel = "Tired & Sore",
        statusSummary = "Recovery-aware • Trims 1 set & adds +15s rest so you stay consistent"
    );

    companion object {
        fun fromId(raw: String?): DailyReadinessState =
            entries.firstOrNull { it.id == raw } ?: NORMAL
    }
}

/**
 * Persisted memory of the user's most recent completed working set for a specific exercise.
 */
data class ExerciseLastLog(
    val normalizedKey: String,
    val loadKg: Float,
    val repsOrSeconds: Int,
    val isTimedSeconds: Boolean,
    val dateIso: String
) {
    fun encode(): String =
        "$normalizedKey|${"%.1f".format(java.util.Locale.US, loadKg)}|$repsOrSeconds|${if (isTimedSeconds) 1 else 0}|$dateIso"

    companion object {
        fun decode(raw: String): ExerciseLastLog? {
            val parts = raw.split("|")
            if (parts.size < 5) return null
            val key = parts[0].trim()
            val load = parts[1].toFloatOrNull() ?: return null
            val count = parts[2].toIntOrNull() ?: return null
            val timed = parts[3] == "1"
            val date = parts[4].trim()
            if (key.isBlank() || count <= 0) return null
            return ExerciseLastLog(
                normalizedKey = key,
                loadKg = load,
                repsOrSeconds = count,
                isTimedSeconds = timed,
                dateIso = date
            )
        }
    }
}

/**
 * Concrete "Last Time -> Today's Target" comparison surfaced on the active workout station.
 */
data class LastVsTodayComparison(
    val hasPriorHistory: Boolean,
    val badgeText: String,
    val suggestedRepsOrSeconds: Int,
    val suggestedLoadKg: Float
)

/**
 * Distinct 5-layer coaching profile for Beginner, Intermediate, and Advanced athletes.
 */
data class CoachTierProfile(
    val level: ExperienceLevel,
    val tierTitle: String,
    val roleBadge: String,
    val tempoLabel: String,
    val strengthRestSeconds: Int,
    val conditioningRestSeconds: Int,
    val coachingFocusLine: String
)

/**
 * Result of logging a session toward 3-session mastery graduation.
 */
data class MasteryGraduationOutcome(
    val muscleGroup: MuscleGroupKey,
    val previousLevel: ExperienceLevel,
    val updatedLevel: ExperienceLevel,
    val newStreakCount: Int,
    val graduated: Boolean,
    val coachMessage: String
)

/**
 * Smart, context-aware daily reminder payload generated from live training & nutrition state.
 */
data class SmartCoachReminderCopy(
    val title: String,
    val body: String,
    val shouldSkipDispatch: Boolean = false
)

/**
 * Real-life deterministic Personal Coach Engine (100% offline-capable, zero AI latency):
 * 1. Differentiates Beginner, Intermediate, and Advanced across tempo, rest, load, and voice cues.
 * 2. Remembers last-session performance per exercise and prescribes today's beat-your-last target.
 * 3. Adapts volume & rest to daily readiness (Fresh / Normal / Tired & Sore) and compresses workouts into
 *    8-minute Express sessions on busy days.
 * 4. Graduates muscle groups automatically after 3 consecutive clean sessions.
 * 5. Generates context-aware Morning, Workout, and Evening reminders that know if the user already trained.
 */
object ApexCoachIntelligence {

    const val SESSIONS_TO_GRADUATE = 3

    fun profileFor(level: ExperienceLevel): CoachTierProfile = when (level) {
        ExperienceLevel.NEW_BEGINNER -> CoachTierProfile(
            level = level,
            tierTitle = "Beginner",
            roleBadge = "Foundation Coach",
            tempoLabel = "2s down • 1s up",
            strengthRestSeconds = 70,
            conditioningRestSeconds = 45,
            coachingFocusLine = "Joint-safe angles, calm setup time & posture-first cues"
        )
        ExperienceLevel.BEGINNER_JOINT_SAFE -> CoachTierProfile(
            level = level,
            tierTitle = "Intermediate",
            roleBadge = "Progressive Coach",
            tempoLabel = "2s down • 1s squeeze",
            strengthRestSeconds = 55,
            conditioningRestSeconds = 35,
            coachingFocusLine = "Crisp mind-muscle drive, peak squeeze & steady overload"
        )
        ExperienceLevel.INTERMEDIATE -> CoachTierProfile(
            level = level,
            tierTitle = "Advanced",
            roleBadge = "Performance Coach",
            tempoLabel = "3s eccentric • 1s pause • 1 RIR",
            strengthRestSeconds = 75,
            conditioningRestSeconds = 30,
            coachingFocusLine = "Strict eccentric control, bottom pause tension & high density"
        )
    }

    fun normalizeExerciseKey(exerciseName: String): String =
        ExerciseResearchMatrix.normalizeSwapKey(exerciseName)

    /**
     * Smart tier-tuned rest interval when the user hasn't manually forced a custom override in-session.
     */
    fun recommendedRestSeconds(
        level: ExperienceLevel,
        readiness: DailyReadinessState,
        isQuickOrChallenge: Boolean,
        isConditioningOrTimed: Boolean
    ): Int {
        val tier = profileFor(level)
        val base = when {
            isConditioningOrTimed -> tier.conditioningRestSeconds
            isQuickOrChallenge -> (tier.strengthRestSeconds - 15).coerceAtLeast(30)
            else -> tier.strengthRestSeconds
        }
        val readinessDelta = when (readiness) {
            DailyReadinessState.FRESH -> -5
            DailyReadinessState.NORMAL -> 0
            DailyReadinessState.LOW_ENERGY -> 15
        }
        return (base + readinessDelta).coerceIn(20, 120)
    }

    /**
     * Adjusts working sets and target reps/seconds when the user marks today's readiness as Fresh or Tired.
     */
    fun applyReadinessToVariant(
        variant: com.example.ui.screens.ExerciseFallbackVariant,
        readiness: DailyReadinessState,
        isMainWorkout: Boolean
    ): com.example.ui.screens.ExerciseFallbackVariant {
        if (!isMainWorkout || readiness == DailyReadinessState.NORMAL) return variant
        return when (readiness) {
            DailyReadinessState.FRESH -> {
                val bonus = if (variant.isTimedSeconds) 5 else 1
                val nextCount = (variant.targetRepsCount + bonus).coerceAtMost(if (variant.isTimedSeconds) 90 else 25)
                val repStr = if (variant.isTimedSeconds) {
                    String.format(java.util.Locale.US, "%02d:%02d", nextCount / 60, nextCount % 60)
                } else {
                    "$nextCount"
                }
                val unit = if (variant.isTimedSeconds) "Hold" else "Reps"
                variant.copy(
                    targetRepsCount = nextCount,
                    repPrescription = repStr,
                    setsAndRepsLabel = "${variant.totalSets} Sets × $repStr $unit"
                )
            }
            DailyReadinessState.LOW_ENERGY -> {
                val trimmedSets = (variant.totalSets - 1).coerceAtLeast(2)
                val easedCount = if (variant.isTimedSeconds) {
                    ((variant.targetRepsCount * 0.85f).roundToInt() / 5 * 5).coerceAtLeast(15)
                } else {
                    (variant.targetRepsCount * 0.85f).roundToInt().coerceAtLeast(6)
                }
                val repStr = if (variant.isTimedSeconds) {
                    String.format(java.util.Locale.US, "%02d:%02d", easedCount / 60, easedCount % 60)
                } else {
                    "$easedCount"
                }
                val unit = if (variant.isTimedSeconds) "Hold" else "Reps"
                variant.copy(
                    totalSets = trimmedSets,
                    targetRepsCount = easedCount,
                    repPrescription = repStr,
                    setsAndRepsLabel = "$trimmedSets Sets × $repStr $unit"
                )
            }
            DailyReadinessState.NORMAL -> variant
        }
    }

    /**
     * Computes "Last Time vs. Today's Target" using the user's real persisted exercise history.
     */
    fun computeLastVsToday(
        exerciseName: String,
        prescribedLoadKg: Float,
        prescribedRepsOrSeconds: Int,
        isTimedSeconds: Boolean,
        isBodyweight: Boolean,
        readiness: DailyReadinessState,
        lastLogs: Map<String, ExerciseLastLog>
    ): LastVsTodayComparison {
        val key = normalizeExerciseKey(exerciseName)
        val prev = lastLogs[key]
        val formatWeight: (Float) -> String = { kg ->
            if (kg <= 0f || isBodyweight) "BW"
            else if (kg % 1f == 0f) "${kg.roundToInt()}kg"
            else "${"%.1f".format(java.util.Locale.US, kg)}kg"
        }

        if (prev == null || prev.isTimedSeconds != isTimedSeconds) {
            val todaySpec = if (isTimedSeconds) {
                "${prescribedRepsOrSeconds}s"
            } else if (isBodyweight || prescribedLoadKg <= 0f) {
                "$prescribedRepsOrSeconds reps"
            } else {
                "${formatWeight(prescribedLoadKg)} × $prescribedRepsOrSeconds"
            }
            return LastVsTodayComparison(
                hasPriorHistory = false,
                badgeText = "Baseline • Target $todaySpec",
                suggestedRepsOrSeconds = prescribedRepsOrSeconds,
                suggestedLoadKg = prescribedLoadKg
            )
        }

        val lastSpec = if (isTimedSeconds) {
            "${prev.repsOrSeconds}s"
        } else if (isBodyweight || prev.loadKg <= 0f) {
            "${prev.repsOrSeconds} reps"
        } else {
            "${formatWeight(prev.loadKg)} × ${prev.repsOrSeconds}"
        }

        // Progressive overload rule: on NORMAL/FRESH days, nudge +1 rep or +5s over last clean log
        // (unless load already stepped up above last session's load). On LOW_ENERGY days, match or ease slightly.
        val loadSteppedUp = !isBodyweight && prescribedLoadKg > prev.loadKg + 0.4f
        val targetCount = when {
            readiness == DailyReadinessState.LOW_ENERGY ->
                prescribedRepsOrSeconds.coerceAtMost(prev.repsOrSeconds)
            loadSteppedUp ->
                prescribedRepsOrSeconds
            isTimedSeconds ->
                maxOf(prescribedRepsOrSeconds, (prev.repsOrSeconds + 5).coerceAtMost(90))
            else ->
                maxOf(prescribedRepsOrSeconds, (prev.repsOrSeconds + 1).coerceAtMost(25))
        }
        val targetLoad = if (isBodyweight) 0f else maxOf(prescribedLoadKg, prev.loadKg)
        val todaySpec = if (isTimedSeconds) {
            "${targetCount}s"
        } else if (isBodyweight || targetLoad <= 0f) {
            "$targetCount reps"
        } else {
            "${formatWeight(targetLoad)} × $targetCount"
        }

        return LastVsTodayComparison(
            hasPriorHistory = true,
            badgeText = "Last: $lastSpec  →  Today: $todaySpec",
            suggestedRepsOrSeconds = targetCount,
            suggestedLoadKg = targetLoad
        )
    }

    /**
     * Shapes how the live coach speaks & cues the athlete during the set so Beginners get calm
     * setup/posture safety, Amateurs get muscle-drive cues, and Professionals get elite tension/RIR cues.
     */
    fun tierTunedLiveCue(
        level: ExperienceLevel,
        baseCue: String,
        isPeakPhase: Boolean,
        isFinalRep: Boolean
    ): String = when (level) {
        ExperienceLevel.NEW_BEGINNER -> when {
            isFinalRep -> "Final rep — keep shoulders calm and breathe out smoothly!"
            isPeakPhase -> "$baseCue Keep joints stacked & steady."
            else -> baseCue
        }
        ExperienceLevel.BEGINNER_JOINT_SAFE -> when {
            isFinalRep -> "Final rep — full range and 1-second squeeze!"
            isPeakPhase -> "$baseCue Lock that 1s peak contraction."
            else -> baseCue
        }
        ExperienceLevel.INTERMEDIATE -> when {
            isFinalRep -> "Final rep — 3s eccentric control, zero momentum!"
            isPeakPhase -> "$baseCue Own the pause — 1 RIR intensity."
            else -> "3s eccentric • $baseCue"
        }
    }

    /**
     * Evaluates 3-session mastery progression when a workout finishes or feedback is submitted.
     */
    fun evaluateMasteryAfterSession(
        muscleGroup: MuscleGroupKey,
        currentLevel: ExperienceLevel,
        currentStreak: Int,
        feedbackRating: WorkoutFeedbackRating? = null
    ): MasteryGraduationOutcome {
        val groupLabel = muscleGroup.id.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

        if (feedbackRating == WorkoutFeedbackRating.TOO_HARD) {
            val steppedDown = when (currentLevel) {
                ExperienceLevel.INTERMEDIATE -> ExperienceLevel.BEGINNER_JOINT_SAFE
                ExperienceLevel.BEGINNER_JOINT_SAFE -> ExperienceLevel.NEW_BEGINNER
                ExperienceLevel.NEW_BEGINNER -> ExperienceLevel.NEW_BEGINNER
            }
            val tierName = profileFor(steppedDown).tierTitle
            return MasteryGraduationOutcome(
                muscleGroup = muscleGroup,
                previousLevel = currentLevel,
                updatedLevel = steppedDown,
                newStreakCount = 0,
                graduated = false,
                coachMessage = "Coach adjusted $groupLabel to $tierName tier — joint-friendly load & recovery locked in."
            )
        }

        if (feedbackRating == WorkoutFeedbackRating.TOO_SIMPLE) {
            val promoted = when (currentLevel) {
                ExperienceLevel.NEW_BEGINNER -> ExperienceLevel.BEGINNER_JOINT_SAFE
                ExperienceLevel.BEGINNER_JOINT_SAFE -> ExperienceLevel.INTERMEDIATE
                ExperienceLevel.INTERMEDIATE -> ExperienceLevel.INTERMEDIATE
            }
            val tierName = profileFor(promoted).tierTitle
            return MasteryGraduationOutcome(
                muscleGroup = muscleGroup,
                previousLevel = currentLevel,
                updatedLevel = promoted,
                newStreakCount = 0,
                graduated = promoted != currentLevel,
                coachMessage = if (promoted != currentLevel) {
                    "Graduated $groupLabel to $tierName tier! Next session unlocks stricter tempo & progression."
                } else {
                    "$groupLabel stays at Advanced tier — add +2kg or +1 rep next session."
                }
            )
        }

        // Standard clean completion or RIGHT_FIT feedback -> increment mastery streak toward 3-session graduation
        val nextStreak = currentStreak + 1
        if (nextStreak >= SESSIONS_TO_GRADUATE && currentLevel != ExperienceLevel.INTERMEDIATE) {
            val promoted = when (currentLevel) {
                ExperienceLevel.NEW_BEGINNER -> ExperienceLevel.BEGINNER_JOINT_SAFE
                ExperienceLevel.BEGINNER_JOINT_SAFE -> ExperienceLevel.INTERMEDIATE
                ExperienceLevel.INTERMEDIATE -> ExperienceLevel.INTERMEDIATE
            }
            val fromTitle = profileFor(currentLevel).tierTitle
            val toTitle = profileFor(promoted).tierTitle
            return MasteryGraduationOutcome(
                muscleGroup = muscleGroup,
                previousLevel = currentLevel,
                updatedLevel = promoted,
                newStreakCount = 0,
                graduated = true,
                coachMessage = "3 clean $groupLabel sessions banked! Coach graduated $groupLabel from $fromTitle to $toTitle."
            )
        }

        val remaining = (SESSIONS_TO_GRADUATE - nextStreak).coerceAtLeast(1)
        val nextTierTitle = when (currentLevel) {
            ExperienceLevel.NEW_BEGINNER -> "Intermediate"
            ExperienceLevel.BEGINNER_JOINT_SAFE -> "Advanced"
            ExperienceLevel.INTERMEDIATE -> "Advanced"
        }
        val msg = if (currentLevel == ExperienceLevel.INTERMEDIATE) {
            "$groupLabel locked at Advanced tier — clean execution banked."
        } else {
            "$groupLabel session $nextStreak/$SESSIONS_TO_GRADUATE clean — $remaining more to graduate to $nextTierTitle!"
        }
        return MasteryGraduationOutcome(
            muscleGroup = muscleGroup,
            previousLevel = currentLevel,
            updatedLevel = currentLevel,
            newStreakCount = nextStreak.coerceAtMost(SESSIONS_TO_GRADUATE),
            graduated = false,
            coachMessage = msg
        )
    }

    /**
     * Compresses today's scheduled muscle split into an 8-Minute Express Coach Session
     * (1 quick primer + top 3 compound exercises × 2 crisp sets) so busy workdays never break streaks.
     */
    fun buildExpressSessionFromScheduledDay(
        daySpec: CombatDaySpec,
        environment: TrainingEnvironment,
        level: ExperienceLevel
    ): QuickStrikeWorkout {
        val headline = WeeklySchedulePlanner.benefitHeadlineForDay(daySpec)
        val primer = ApexCoachMovementSpec(
            id = "express_primer_${daySpec.id}",
            stationOrder = 1,
            name = "Arm Circles & Torso Opener",
            stationBadge = "WARM-UP 1/1",
            targetMusclePill = "Joint Prep",
            setsAndRepsLabel = "1 Set × 00:25 Hold",
            totalSets = 1,
            defaultLoadKg = 0f,
            formCueSummary = "Open chest, loosen shoulders & hips, steady nasal breath.",
            animationType = ExerciseAnimationType.JUMPING_JACKS
        )

        val coreCompounds = daySpec.exercises.take(3).mapIndexed { index, spec ->
            val group = ExerciseResearchMatrix.inferMuscleGroup(spec.name, spec.primaryMuscle)
            val homeMatch = if (environment == TrainingEnvironment.HOME) {
                ExerciseResearchMatrix.getTieredMainMoves(
                    group = group,
                    environment = TrainingEnvironment.HOME,
                    level = level
                ).getOrNull(index)
            } else {
                null
            }
            val adaptedName = homeMatch?.name ?: spec.name
            val adaptedAnim = homeMatch?.animationType ?: when (group) {
                MuscleGroupKey.CHEST -> if (environment == TrainingEnvironment.HOME) ExerciseAnimationType.STANDARD_PUSH_UPS else ExerciseAnimationType.INCLINE_DB_PRESS
                MuscleGroupKey.BACK -> if (environment == TrainingEnvironment.HOME) ExerciseAnimationType.DOORFRAME_ROW else ExerciseAnimationType.SEATED_CABLE_ROW
                MuscleGroupKey.SHOULDERS -> if (environment == TrainingEnvironment.HOME) ExerciseAnimationType.PIKE_SHOULDER_PRESS else ExerciseAnimationType.CABLE_LATERAL_RAISE
                MuscleGroupKey.ARMS -> if (environment == TrainingEnvironment.HOME) ExerciseAnimationType.TRICEP_DIPS else ExerciseAnimationType.INCLINE_DB_CURL
                MuscleGroupKey.LEGS, MuscleGroupKey.GLUTES -> ExerciseAnimationType.BODYWEIGHT_SQUATS
                MuscleGroupKey.ABS_CORE -> ExerciseAnimationType.ABDOMINAL_CRUNCHES
                else -> ExerciseAnimationType.BODYWEIGHT_SQUATS
            }
            val reps = spec.targetRepsCount.coerceIn(8, 15)
            ApexCoachMovementSpec(
                id = "express_${daySpec.id}_$index",
                stationOrder = index + 2,
                name = adaptedName,
                stationBadge = "MAIN ${index + 1}/3",
                targetMusclePill = spec.primaryMuscle.ifBlank { spec.targetMuscle },
                setsAndRepsLabel = "2 Sets × $reps Reps",
                totalSets = 2,
                defaultLoadKg = if (environment == TrainingEnvironment.HOME) 0f else spec.defaultLoadKg,
                formCueSummary = homeMatch?.formCue ?: spec.executionCue,
                animationType = adaptedAnim
            )
        }

        return QuickStrikeWorkout(
            id = "express_scheduled_${daySpec.id}_${environment.id.lowercase()}",
            title = "8-Min Express: $headline",
            subtitle = "Busy-day coach compression • Top 3 priority stations × 2 crisp sets",
            durationLabel = "8 MIN EXPRESS",
            durationMinutes = 8,
            caloriesKcal = 55,
            iconTag = "EXPRESS",
            badgeColorHex = 0xFF1D4ED8,
            exercises = listOf(primer) + coreCompounds,
            equipmentMode = if (environment == TrainingEnvironment.HOME) {
                PackEquipmentMode.NO_EQUIPMENT_HOME
            } else {
                PackEquipmentMode.FULL_GYM
            }
        )
    }

    /**
     * Context-aware Morning, Workout, and Evening coach reminders.
     */
    fun buildSmartReminderCopy(
        checkpointId: Int,
        trainedToday: Boolean,
        todayFocusTitle: String,
        coachTierTitle: String,
        targetProteinGrams: Int,
        consumedProteinGrams: Int,
        streakDays: Int
    ): SmartCoachReminderCopy {
        val cleanFocus = todayFocusTitle.ifBlank { "Full Body Strength" }
        val safeTargetP = targetProteinGrams.coerceAtLeast(85)
        val morningBolus = (safeTargetP / 4.0f).roundToInt().coerceIn(20, 45)
        val remainingProtein = (safeTargetP - consumedProteinGrams.coerceAtLeast(0)).coerceAtLeast(0)

        return when (checkpointId) {
            1001 -> SmartCoachReminderCopy(
                title = "Morning Coach Brief • $cleanFocus",
                body = "Today's plan: $cleanFocus ($coachTierTitle). Start with 500ml water + ${morningBolus}g protein toward your ${safeTargetP}g daily target."
            )
            1003 -> if (trainedToday) {
                val streakTag = if (streakDays > 0) "${streakDays}-day streak locked! " else ""
                SmartCoachReminderCopy(
                    title = "Session Banked Today ✓",
                    body = "${streakTag}You already crushed today's workout. Keep hydrating and hit your remaining ${remainingProtein}g protein."
                )
            } else {
                SmartCoachReminderCopy(
                    title = "Time to Train: $cleanFocus",
                    body = "$coachTierTitle session is ready. Short on time? Tap '8-Min Express' on Home to hit your top 3 moves and keep your streak."
                )
            }
            else -> if (!trainedToday) {
                SmartCoachReminderCopy(
                    title = "8-Min Streak-Saver Rescue",
                    body = "Busy day? Run your 8-Minute Express session before bed so your habit stays unbroken, then wind down cleanly."
                )
            } else {
                val proteinPhrase = if (remainingProtein > 15) {
                    "Close out your remaining ${remainingProtein}g protein"
                } else {
                    "Daily protein target nailed"
                }
                SmartCoachReminderCopy(
                    title = "Evening Recovery & Muscle Repair",
                    body = "$proteinPhrase, skip late sugar, and aim for 7.5h+ sleep so today's muscles rebuild stronger."
                )
            }
        }
    }
}

val ExperienceLevel.coachTierTitle: String
    get() = ApexCoachIntelligence.profileFor(this).tierTitle

val ExperienceLevel.coachRoleBadge: String
    get() = ApexCoachIntelligence.profileFor(this).roleBadge

val ExperienceLevel.coachTempoLabel: String
    get() = ApexCoachIntelligence.profileFor(this).tempoLabel
