package com.example.domain

import com.example.data.local.CalibrationProfileState
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Persisted Body Tape Measurement check-in (cm stored canonically; displayed in cm or inches).
 */
data class BodyMeasurementEntry(
    val id: String,
    val dateIso: String,
    val waistCm: Float,
    val chestCm: Float = 0f,
    val armsCm: Float = 0f,
    val thighsCm: Float = 0f
) {
    fun encode(): String {
        val safeId = id.replace("|", "").trim()
        val safeDate = dateIso.replace("|", "").trim()
        return listOf(
            safeId,
            safeDate,
            String.format(Locale.US, "%.1f", waistCm.coerceIn(0f, 220f)),
            String.format(Locale.US, "%.1f", chestCm.coerceIn(0f, 220f)),
            String.format(Locale.US, "%.1f", armsCm.coerceIn(0f, 90f)),
            String.format(Locale.US, "%.1f", thighsCm.coerceIn(0f, 130f))
        ).joinToString("|")
    }

    companion object {
        fun decode(raw: String): BodyMeasurementEntry? {
            val parts = raw.split("|")
            if (parts.size < 3) return null
            val id = parts[0].trim()
            val date = parts[1].trim()
            val waist = parts[2].toFloatOrNull() ?: return null
            val chest = parts.getOrNull(3)?.toFloatOrNull() ?: 0f
            val arms = parts.getOrNull(4)?.toFloatOrNull() ?: 0f
            val thighs = parts.getOrNull(5)?.toFloatOrNull() ?: 0f
            if (id.isBlank() || date.isBlank() || waist <= 0f) return null
            return BodyMeasurementEntry(
                id = id,
                dateIso = date,
                waistCm = waist.coerceIn(40f, 220f),
                chestCm = chest.coerceIn(0f, 220f),
                armsCm = arms.coerceIn(0f, 90f),
                thighsCm = thighs.coerceIn(0f, 130f)
            )
        }
    }
}

/**
 * Single chronological strength point for an exercise's Strength Curve (Epley estimated 1RM).
 */
data class StrengthCurvePoint(
    val dateIso: String,
    val exerciseKey: String,
    val weightKg: Float,
    val reps: Int,
    val estimated1RmKg: Float
) {
    fun encode(): String {
        val safeDate = dateIso.replace("|", "").trim()
        val safeKey = exerciseKey.replace("|", " ").trim()
        val wStr = String.format(Locale.US, "%.1f", weightKg.coerceAtLeast(0f))
        val rmStr = String.format(Locale.US, "%.1f", estimated1RmKg.coerceAtLeast(0f))
        return "$safeDate|$safeKey|$wStr|${reps.coerceAtLeast(1)}|$rmStr"
    }

    companion object {
        fun decode(raw: String): StrengthCurvePoint? {
            val parts = raw.split("|")
            if (parts.size < 5) return null
            val date = parts[0].trim()
            val key = parts[1].trim()
            val weight = parts[2].toFloatOrNull() ?: return null
            val reps = parts[3].toIntOrNull() ?: return null
            val rm = parts[4].toFloatOrNull() ?: return null
            if (date.isBlank() || key.isBlank() || reps <= 0) return null
            return StrengthCurvePoint(
                dateIso = date,
                exerciseKey = key,
                weightKg = weight.coerceAtLeast(0f),
                reps = reps.coerceAtLeast(1),
                estimated1RmKg = rm.coerceAtLeast(0f)
            )
        }
    }
}

enum class DisciplineRank(
    val tierNumber: Int,
    val title: String,
    val minWorkouts: Int
) {
    RECRUIT(1, "RECRUIT", 0),
    OPERATOR(2, "OPERATOR", 3),
    VANGUARD(3, "VANGUARD", 10),
    APEX_STRIKER(4, "APEX STRIKER", 25),
    COMMANDER(5, "COMMANDER", 50),
    TITAN(6, "TITAN", 100);

    fun nextRank(): DisciplineRank? = entries.firstOrNull { it.tierNumber == this.tierNumber + 1 }
}

data class DisciplineBadgeStatus(
    val id: String,
    val title: String,
    val requirement: String,
    val unlocked: Boolean,
    val progressLabel: String
)

data class DisciplineProfileSummary(
    val currentRank: DisciplineRank,
    val nextRank: DisciplineRank?,
    val workoutsCompleted: Int,
    val progressToNextRank: Float,
    val workoutsRemainingForNextRank: Int,
    val badges: List<DisciplineBadgeStatus>,
    val unlockedCount: Int
)

enum class GuidedMobilityRoutineType(
    val id: String,
    val titleEn: String,
    val titleSw: String,
    val subtitleEn: String,
    val subtitleSw: String,
    val durationLabel: String
) {
    WARMUP_4M(
        id = "warmup_4m",
        titleEn = "4-Min Dynamic Warm-Up",
        titleSw = "Pasha Mwili Dakika 4",
        subtitleEn = "Joint activation & heart-rate ramp before training",
        subtitleSw = "Fungua viungo na uandae mwili kabla ya mazoezi",
        durationLabel = "4 MIN"
    ),
    COOLDOWN_4M(
        id = "cooldown_4m",
        titleEn = "4-Min Stretch Cool-Down",
        titleSw = "Nyosha Misuli Dakika 4",
        subtitleEn = "Release tight muscles & accelerate recovery",
        subtitleSw = "Punguza maumivu ya misuli na uharakishe kupumzika",
        durationLabel = "4 MIN"
    )
}

data class MobilityMovementStep(
    val id: String,
    val name: String,
    val durationSeconds: Int,
    val focusArea: String,
    val coachingCue: String
)

object ApexRetentionEngines {

    fun estimate1RmKg(weightKg: Float, reps: Int): Float {
        if (weightKg <= 0f) return reps.toFloat().coerceAtLeast(1f)
        return WorkoutPerformanceEngine.computeEstimated1RmKg(
            weightKg = weightKg,
            reps = reps,
            isTimedSeconds = false
        )
    }

    fun computeWaistToHeightRatio(waistCm: Float, heightCm: Float): Float? {
        if (waistCm <= 0f || heightCm <= 80f) return null
        return ((waistCm / heightCm) * 100f).roundToInt() / 100f
    }

    fun waistToHeightCategory(ratio: Float): String = when {
        ratio < 0.43f -> "Ultra Lean"
        ratio < 0.50f -> "Athletic Lean"
        ratio < 0.55f -> "Healthy Zone"
        else -> "Fat-Loss Priority"
    }

    /**
     * Merges persisted strength curve logs with existing PR / Last-Log snapshots so
     * users immediately see their tracked lifts even before logging multiple sessions.
     * Excludes timed isometric holds (e.g., Planks) so reps/kg strength curves stay accurate.
     */
    fun buildMergedStrengthSeries(profile: CalibrationProfileState): Map<String, List<StrengthCurvePoint>> {
        val grouped = linkedMapOf<String, MutableList<StrengthCurvePoint>>()

        profile.strengthCurvePoints.forEach { pt ->
            grouped.getOrPut(pt.exerciseKey) { mutableListOf() }.add(pt)
        }

        profile.exercisePrRecords.values.forEach { pr ->
            if (pr.isTimedSeconds) return@forEach
            val list = grouped.getOrPut(pr.normalizedKey) { mutableListOf() }
            val rmValue = if (pr.bestWeightKg > 0f) pr.bestEstimated1RmKg else pr.bestRepsOrSeconds.toFloat()
            val alreadyExists = list.any {
                it.dateIso == pr.achievedDateIso && kotlin.math.abs(it.estimated1RmKg - rmValue) < 0.2f
            }
            if (!alreadyExists && rmValue > 0f) {
                list.add(
                    StrengthCurvePoint(
                        dateIso = pr.achievedDateIso.ifBlank { "PR" },
                        exerciseKey = pr.normalizedKey,
                        weightKg = pr.bestWeightKg,
                        reps = pr.bestRepsOrSeconds,
                        estimated1RmKg = rmValue
                    )
                )
            }
        }

        profile.exerciseLastLogs.values.forEach { last ->
            if (last.isTimedSeconds) return@forEach
            val list = grouped.getOrPut(last.normalizedKey) { mutableListOf() }
            val rm = estimate1RmKg(last.loadKg, last.repsOrSeconds)
            val alreadyExists = list.any {
                it.dateIso == last.dateIso && kotlin.math.abs(it.estimated1RmKg - rm) < 0.2f
            }
            if (!alreadyExists && rm > 0f) {
                list.add(
                    StrengthCurvePoint(
                        dateIso = last.dateIso.ifBlank { "Last" },
                        exerciseKey = last.normalizedKey,
                        weightKg = last.loadKg,
                        reps = last.repsOrSeconds,
                        estimated1RmKg = rm
                    )
                )
            }
        }

        return grouped.mapValues { (_, pts) ->
            pts.sortedBy { it.dateIso }.takeLast(14)
        }.filterValues { it.isNotEmpty() }
    }

    fun formatExerciseDisplayName(normalizedKey: String): String =
        normalizedKey
            .replace("_", " ")
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { token ->
                token.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                }
            }

    /**
     * Computes live tactical Discipline Rank & 8 merit-based Unlockable Badges from real user telemetry.
     */
    fun computeDisciplineProfile(
        profile: CalibrationProfileState,
        currentStreakDays: Int,
        dailyProteinFloorG: Int
    ): DisciplineProfileSummary {
        val workouts = profile.completedWorkoutsCount.coerceAtLeast(profile.workoutHistory.size)
        val currentRank = DisciplineRank.entries.lastOrNull { workouts >= it.minWorkouts } ?: DisciplineRank.RECRUIT
        val nextRank = currentRank.nextRank()
        val progressToNext = if (nextRank == null) {
            1f
        } else {
            val span = (nextRank.minWorkouts - currentRank.minWorkouts).coerceAtLeast(1)
            ((workouts - currentRank.minWorkouts).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
        val remaining = if (nextRank == null) 0 else (nextRank.minWorkouts - workouts).coerceAtLeast(0)

        val prCount = profile.exercisePrRecords.size
        val alarmMissionArmed = profile.alarmDismissMission != AlarmDismissMission.STANDARD_TAP
        val proteinFloorMet = dailyProteinFloorG > 0 && profile.consumedProteinGrams >= dailyProteinFloorG
        val trackingCount = profile.bodyMeasurementLogs.size + profile.progressPhotos.size

        val badges = listOf(
            DisciplineBadgeStatus(
                id = "badge_first_blood",
                title = "First Blood",
                requirement = "Complete 1 workout",
                unlocked = workouts >= 1,
                progressLabel = "${workouts.coerceAtMost(1)}/1"
            ),
            DisciplineBadgeStatus(
                id = "badge_iron_week",
                title = "Iron Week",
                requirement = "7-day streak",
                unlocked = currentStreakDays >= 7,
                progressLabel = "${currentStreakDays.coerceAtMost(7)}/7d"
            ),
            DisciplineBadgeStatus(
                id = "badge_unbreakable_30",
                title = "Unbreakable",
                requirement = "20+ workouts",
                unlocked = workouts >= 20 || currentStreakDays >= 30,
                progressLabel = "${workouts.coerceAtMost(20)}/20"
            ),
            DisciplineBadgeStatus(
                id = "badge_pr_breaker",
                title = "PR Breaker",
                requirement = "Hit 1 Personal Record",
                unlocked = prCount >= 1,
                progressLabel = "${prCount.coerceAtMost(1)}/1 PR"
            ),
            DisciplineBadgeStatus(
                id = "badge_pr_machine",
                title = "PR Machine",
                requirement = "Break 5 Personal Records",
                unlocked = prCount >= 5,
                progressLabel = "${prCount.coerceAtMost(5)}/5 PR"
            ),
            DisciplineBadgeStatus(
                id = "badge_no_excuses_alarm",
                title = "No Excuses",
                requirement = "Arm Shake or Math Alarm",
                unlocked = alarmMissionArmed,
                progressLabel = if (alarmMissionArmed) "ARMED" else "OFF"
            ),
            DisciplineBadgeStatus(
                id = "badge_protein_floor",
                title = "Fuel Locked",
                requirement = "Hit daily protein floor",
                unlocked = proteinFloorMet,
                progressLabel = if (proteinFloorMet) "HIT" else "${profile.consumedProteinGrams}/${dailyProteinFloorG}g"
            ),
            DisciplineBadgeStatus(
                id = "badge_telemetry_pro",
                title = "Body Telemetry",
                requirement = "Log tape or progress photo",
                unlocked = trackingCount >= 1,
                progressLabel = if (trackingCount >= 1) "LOGGED" else "0/1"
            )
        )

        return DisciplineProfileSummary(
            currentRank = currentRank,
            nextRank = nextRank,
            workoutsCompleted = workouts,
            progressToNextRank = progressToNext,
            workoutsRemainingForNextRank = remaining,
            badges = badges,
            unlockedCount = badges.count { it.unlocked }
        )
    }

    fun stepsForMobilityRoutine(type: GuidedMobilityRoutineType): List<MobilityMovementStep> = when (type) {
        GuidedMobilityRoutineType.WARMUP_4M -> listOf(
            MobilityMovementStep("wu_1", "Neck & Shoulder Rolls", 30, "Upper Back & Neck", "Big slow shoulder circles backward. Open your chest and breathe deep."),
            MobilityMovementStep("wu_2", "Dynamic Arm Circles", 30, "Shoulders & Rotators", "15 seconds forward, 15 seconds backward. Keep arms straight and controlled."),
            MobilityMovementStep("wu_3", "Standing Torso Twists", 30, "Thoracic Spine", "Rotate smoothly side to side, pivoting your back heel to warm your core."),
            MobilityMovementStep("wu_4", "World's Greatest Stretch", 30, "Hips & T-Spine", "Step into a deep lunge, plant one hand, and reach the opposite arm skyward."),
            MobilityMovementStep("wu_5", "Bodyweight Good Mornings", 30, "Hamstrings & Glutes", "Hinge at the hips with a flat back until you feel a clean hamstring stretch."),
            MobilityMovementStep("wu_6", "Deep Squat Pry & Reach", 30, "Hips & Ankles", "Drop into a controlled bodyweight squat, press knees out with elbows, stand tall."),
            MobilityMovementStep("wu_7", "High-Knee March", 30, "Heart Rate Ramp", "Drive knees to waist height with strong arm swings to raise core temperature."),
            MobilityMovementStep("wu_8", "Scapular Push-Up Prep", 30, "Chest & Core Brace", "In plank or against a wall, squeeze shoulder blades together then push apart.")
        )
        GuidedMobilityRoutineType.COOLDOWN_4M -> listOf(
            MobilityMovementStep("cd_1", "Chest & Shoulder Opener", 30, "Pecs & Front Delts", "Clasp hands behind your back or brace on a doorway. Lift chest and inhale slowly."),
            MobilityMovementStep("cd_2", "Child's Pose Lat Stretch", 30, "Lats & Lower Back", "Sink hips toward heels and reach fingertips forward to lengthen your spine."),
            MobilityMovementStep("cd_3", "Cat-Cow Spine Release", 30, "Full Spine", "Alternate arching and rounding your back slowly in rhythm with long exhales."),
            MobilityMovementStep("cd_4", "Half-Kneeling Hip Flexor", 30, "Hip Flexors", "Tuck your pelvis forward in a lunge to release tight front hips. Switch halfway."),
            MobilityMovementStep("cd_5", "Seated Hamstring Fold", 30, "Hamstrings & Calves", "Extend legs forward, keep spine long, and reach gently toward your shins."),
            MobilityMovementStep("cd_6", "Figure-4 Glute Stretch", 30, "Glutes & Piriformis", "Cross ankle over opposite knee and pull gently toward your chest. Switch at 15s."),
            MobilityMovementStep("cd_7", "Overhead Triceps & Side Bend", 30, "Triceps & Obliques", "Reach one elbow overhead and lean slightly to the opposite side. Switch at 15s."),
            MobilityMovementStep("cd_8", "Box Breathing Downshift", 30, "Nervous System", "Inhale 4 seconds, hold 4, exhale 4, hold 4. Lock in recovery mode.")
        )
    }
}
