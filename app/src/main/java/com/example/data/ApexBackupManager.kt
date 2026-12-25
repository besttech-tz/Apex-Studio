package com.example.data

import com.example.data.local.CalibrationProfileState
import com.example.data.local.TrainingEnvironment
import com.example.domain.AgeTier
import com.example.domain.AlarmDismissMission
import com.example.domain.AlarmSoundSource
import com.example.domain.BiologicalSex
import com.example.domain.BodyMeasurementEntry
import com.example.domain.CoachPersona
import com.example.domain.CoachVoiceGender
import com.example.domain.CurrentBfBracket
import com.example.domain.ExerciseLastLog
import com.example.domain.ExercisePrRecord
import com.example.domain.ExperienceLevel
import com.example.domain.GoalBfBracket
import com.example.domain.SavedGoToMeal
import com.example.domain.StrengthCurvePoint
import com.example.domain.WeeklyFrequency
import com.example.domain.WeeklySchedulePlanner
import com.example.domain.WorkoutAudioCoachMode
import com.example.domain.WorkoutHistoryRecord
import com.example.domain.WorkoutIntensityMode
import com.example.ui.theme.AppThemeMode
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RestoredBackupBundle(
    val schemaVersion: Int,
    val exportedAtEpochMs: Long,
    val userFirstName: String,
    val biologicalSex: BiologicalSex,
    val ageTier: AgeTier,
    val age: Int,
    val bodyweightKg: Float,
    val heightCm: Float,
    val measurementsKnown: Boolean,
    val experienceLevel: ExperienceLevel,
    val currentBfBracket: CurrentBfBracket,
    val goalBfBracket: GoalBfBracket,
    val selectedStartingShapeCardId: String,
    val selectedGoalCardId: String,
    val trainingEnvironment: TrainingEnvironment,
    val weeklyFrequency: WeeklyFrequency,
    val restDaysIso: Set<Int>,
    val planStartDateIso: String,
    val exercisesPerDay: Int,
    val workoutIntensity: WorkoutIntensityMode,
    val restDurationSeconds: Int,
    val includeWarmupAndStretch: Boolean,
    val audioCoachMode: WorkoutAudioCoachMode,
    val coachPersona: CoachPersona,
    val coachVoiceGender: CoachVoiceGender,
    val alarmSoundSource: AlarmSoundSource,
    val loudAlarmModeEnabled: Boolean,
    val persistentAlarmNagEnabled: Boolean,
    val use24HourClock: Boolean,
    val alarmSnoozeMinutes: Int,
    val workoutReminderEnabled: Boolean,
    val workoutReminderHour: Int,
    val workoutReminderMinute: Int,
    val appLanguageCode: String,
    val appThemeMode: AppThemeMode,
    val useMetricUnits: Boolean,
    val keepScreenAwake: Boolean,
    val vibrationEnabled: Boolean,
    val completedWorkoutsCount: Int,
    val lastSundayWeightKg: Float,
    val lastSundayWaistCm: Float,
    val workoutHistory: List<WorkoutHistoryRecord>,
    val exerciseLastLogs: List<ExerciseLastLog>,
    val exercisePrRecords: List<ExercisePrRecord> = emptyList(),
    val challengeCompletedDays: Map<String, Set<Int>>,
    val permanentExerciseSwaps: Map<String, String>,
    val muscleDifficultyOverrides: Map<String, ExperienceLevel>,
    val muscleMasteryStreaks: Map<String, Int>,
    val alarmDismissMission: AlarmDismissMission = AlarmDismissMission.STANDARD_TAP,
    val savedGoToMeals: List<SavedGoToMeal> = emptyList(),
    val lastStreakFreezeIso: String? = null,
    val streakFreezesUsedCount: Int = 0,
    val bodyMeasurementLogs: List<BodyMeasurementEntry> = emptyList(),
    val strengthCurvePoints: List<StrengthCurvePoint> = emptyList()
)

/**
 * Offline-first, zero-permission JSON Backup & Restore engine.
 * Works with Android Storage Access Framework (CreateDocument / OpenDocument) so users
 * own their workout history forever without cloud accounts or storage permissions.
 */
object ApexBackupManager {
    const val BACKUP_APP_SIGNATURE = "ApexCoach"
    const val BACKUP_SCHEMA_VERSION = 1

    private fun safeFiniteFloat(raw: Double, fallback: Float): Float =
        if (raw.isFinite()) raw.toFloat() else fallback

    fun suggestedBackupFilename(nowMs: Long = System.currentTimeMillis()): String {
        val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
        return "apex-coach-backup-$dateStamp.json"
    }

    fun exportBackupJson(
        profile: CalibrationProfileState,
        exportedAtEpochMs: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject().apply {
            put("app", BACKUP_APP_SIGNATURE)
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAtEpochMs", exportedAtEpochMs)
        }

        val profileObj = JSONObject().apply {
            put("userFirstName", profile.userFirstName)
            put("biologicalSex", profile.biologicalSex.id)
            put("ageTier", profile.ageTier.id)
            put("age", profile.age)
            put("bodyweightKg", profile.bodyweightKg.toDouble())
            put("heightCm", profile.heightCm.toDouble())
            put("measurementsKnown", profile.measurementsKnown)
            put("experienceLevel", profile.experienceLevel.id)
            put("currentBfBracket", profile.currentBfBracket.id)
            put("goalBfBracket", profile.goalBfBracket.id)
            put("selectedStartingShapeCardId", profile.selectedStartingShapeCardId)
            put("selectedGoalCardId", profile.selectedGoalCardId)
            put("trainingEnvironment", profile.permanentTrainingEnvironment.id)
            put("weeklyFrequency", profile.weeklyFrequency.id)
            put("restDaysIso", JSONArray(profile.restDaysIso.sorted()))
            put("planStartDateIso", profile.planStartDateIso)
            put("exercisesPerDay", profile.exercisesPerDay)
            put("workoutIntensity", profile.workoutIntensity.id)
            put("restDurationSeconds", profile.restDurationSeconds)
            put("includeWarmupAndStretch", profile.includeWarmupAndStretch)
            put("audioCoachMode", profile.audioCoachMode.id)
            put("coachPersona", profile.coachPersona.id)
            put("coachVoiceGender", profile.coachVoiceGender.id)
            put("alarmSoundSource", profile.alarmSoundSource.id)
            put("loudAlarmModeEnabled", profile.loudAlarmModeEnabled)
            put("persistentAlarmNagEnabled", profile.persistentAlarmNagEnabled)
            put("use24HourClock", profile.use24HourClock)
            put("alarmSnoozeMinutes", profile.alarmSnoozeMinutes)
            put("workoutReminderEnabled", profile.workoutReminderEnabled)
            put("workoutReminderHour", profile.workoutReminderHour)
            put("workoutReminderMinute", profile.workoutReminderMinute)
            put("appLanguageCode", profile.appLanguageCode)
            put("appThemeMode", profile.appThemeMode.id)
            put("useMetricUnits", profile.useMetricUnits)
            put("keepScreenAwake", profile.keepScreenAwake)
            put("vibrationEnabled", profile.vibrationEnabled)
            put("completedWorkoutsCount", profile.completedWorkoutsCount)
            put("lastSundayWeightKg", profile.lastSundayWeightKg.toDouble())
            put("lastSundayWaistCm", profile.lastSundayWaistCm.toDouble())
        }
        root.put("profile", profileObj)

        val historyArray = JSONArray()
        profile.workoutHistory.forEach { rec ->
            historyArray.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("dateIso", rec.dateIso)
                    put("epochMs", rec.epochMs)
                    put("title", rec.title)
                    put("durationMinutes", rec.durationMinutes)
                    put("setsCompleted", rec.setsCompleted)
                    put("estimatedKcal", rec.estimatedKcal)
                }
            )
        }
        root.put("workoutHistory", historyArray)

        val exerciseLogsArray = JSONArray()
        profile.exerciseLastLogs.values.forEach { log ->
            exerciseLogsArray.put(
                JSONObject().apply {
                    put("normalizedKey", log.normalizedKey)
                    put("loadKg", log.loadKg.toDouble())
                    put("repsOrSeconds", log.repsOrSeconds)
                    put("isTimedSeconds", log.isTimedSeconds)
                    put("dateIso", log.dateIso)
                }
            )
        }
        root.put("exerciseLastLogs", exerciseLogsArray)

        val prRecordsArray = JSONArray()
        profile.exercisePrRecords.values.forEach { pr ->
            prRecordsArray.put(
                JSONObject().apply {
                    put("normalizedKey", pr.normalizedKey)
                    put("bestWeightKg", pr.bestWeightKg.toDouble())
                    put("bestRepsOrSeconds", pr.bestRepsOrSeconds)
                    put("bestEstimated1RmKg", pr.bestEstimated1RmKg.toDouble())
                    put("isTimedSeconds", pr.isTimedSeconds)
                    put("achievedDateIso", pr.achievedDateIso)
                }
            )
        }
        root.put("exercisePrRecords", prRecordsArray)

        val challengesObj = JSONObject()
        profile.challengeCompletedDays.forEach { (challengeId, days) ->
            challengesObj.put(challengeId, JSONArray(days.sorted()))
        }
        root.put("challengeCompletedDays", challengesObj)

        val swapsObj = JSONObject()
        profile.permanentExerciseSwaps.forEach { (orig, replacement) ->
            swapsObj.put(orig, replacement)
        }
        root.put("permanentExerciseSwaps", swapsObj)

        val overridesObj = JSONObject()
        profile.muscleDifficultyOverrides.forEach { (muscleId, level) ->
            overridesObj.put(muscleId, level.id)
        }
        root.put("muscleDifficultyOverrides", overridesObj)

        val streaksObj = JSONObject()
        profile.muscleMasteryStreaks.forEach { (muscleId, streak) ->
            streaksObj.put(muscleId, streak)
        }
        root.put("muscleMasteryStreaks", streaksObj)

        profileObj.put("alarmDismissMission", profile.alarmDismissMission.id)
        profileObj.put("lastStreakFreezeIso", profile.lastStreakFreezeIso.orEmpty())
        profileObj.put("streakFreezesUsedCount", profile.streakFreezesUsedCount)

        val savedMealsArray = JSONArray()
        profile.savedGoToMeals.forEach { meal ->
            savedMealsArray.put(
                JSONObject().apply {
                    put("id", meal.id)
                    put("name", meal.name)
                    put("proteinGrams", meal.proteinGrams)
                    put("caloriesKcal", meal.caloriesKcal)
                    put("mealSlot", meal.mealSlot)
                }
            )
        }
        root.put("savedGoToMeals", savedMealsArray)

        val bodyMeasurementsArray = JSONArray()
        profile.bodyMeasurementLogs.forEach { entry ->
            bodyMeasurementsArray.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("dateIso", entry.dateIso)
                    put("waistCm", entry.waistCm.toDouble())
                    put("chestCm", entry.chestCm.toDouble())
                    put("armsCm", entry.armsCm.toDouble())
                    put("thighsCm", entry.thighsCm.toDouble())
                }
            )
        }
        root.put("bodyMeasurementLogs", bodyMeasurementsArray)

        val strengthCurveArray = JSONArray()
        profile.strengthCurvePoints.forEach { pt ->
            strengthCurveArray.put(
                JSONObject().apply {
                    put("dateIso", pt.dateIso)
                    put("exerciseKey", pt.exerciseKey)
                    put("weightKg", pt.weightKg.toDouble())
                    put("reps", pt.reps)
                    put("estimated1RmKg", pt.estimated1RmKg.toDouble())
                }
            )
        }
        root.put("strengthCurvePoints", strengthCurveArray)

        return root.toString(2)
    }

    fun parseBackupJson(rawJson: String): Result<RestoredBackupBundle> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "Backup file is empty." }
        require(trimmed.length <= 2_000_000) { "Backup file is too large to be a valid Apex Coach backup." }

        val root = JSONObject(trimmed)
        val appSig = root.optString("app", "")
        require(appSig == BACKUP_APP_SIGNATURE) {
            "Not a valid Apex Coach backup file."
        }
        val schemaVersion = root.optInt("schemaVersion", 0)
        require(schemaVersion >= 1) {
            "Unsupported backup schema version."
        }
        val exportedAt = root.optLong("exportedAtEpochMs", 0L)
        val p = root.optJSONObject("profile")
            ?: throw IllegalArgumentException("Backup file is missing profile data.")

        val sex = BiologicalSex.fromId(p.optString("biologicalSex"))
        val age = p.optInt("age", 28).coerceIn(16, 90)
        val ageTier = AgeTier.fromId(p.optString("ageTier").ifBlank { AgeTier.fromAge(age).id })
        val freq = WeeklyFrequency.fromId(p.optString("weeklyFrequency", WeeklyFrequency.FIVE_DAYS.id))
        val parsedRestDays = mutableSetOf<Int>()
        val restArr = p.optJSONArray("restDaysIso")
        if (restArr != null) {
            for (i in 0 until restArr.length()) {
                val d = restArr.optInt(i, -1)
                if (d in 1..7) parsedRestDays.add(d)
            }
        }
        val resolvedRestDays = if (parsedRestDays.size == (7 - freq.daysCount)) {
            WeeklySchedulePlanner.normalizeRestDays(parsedRestDays, freq)
        } else {
            WeeklySchedulePlanner.defaultRestDaysFor(freq)
        }

        val bodyweight = safeFiniteFloat(p.optDouble("bodyweightKg", 80.0), 80f).coerceIn(40f, 220f)
        val height = safeFiniteFloat(p.optDouble("heightCm", 175.0), 175f).coerceIn(130f, 230f)

        val historyList = mutableListOf<WorkoutHistoryRecord>()
        val historyArr = root.optJSONArray("workoutHistory")
        if (historyArr != null) {
            for (i in 0 until historyArr.length()) {
                val obj = historyArr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val dateIso = obj.optString("dateIso").trim()
                val title = obj.optString("title").trim()
                if (id.isNotBlank() && dateIso.isNotBlank() && title.isNotBlank()) {
                    historyList.add(
                        WorkoutHistoryRecord(
                            id = id,
                            dateIso = dateIso,
                            epochMs = obj.optLong("epochMs", 0L),
                            title = title,
                            durationMinutes = obj.optInt("durationMinutes", 20).coerceIn(1, 240),
                            setsCompleted = obj.optInt("setsCompleted", 1).coerceIn(1, 200),
                            estimatedKcal = obj.optInt("estimatedKcal", 80).coerceIn(10, 3000)
                        )
                    )
                }
            }
        }

        val logsList = mutableListOf<ExerciseLastLog>()
        val logsArr = root.optJSONArray("exerciseLastLogs")
        if (logsArr != null) {
            for (i in 0 until logsArr.length()) {
                val obj = logsArr.optJSONObject(i) ?: continue
                val key = obj.optString("normalizedKey").trim()
                val reps = obj.optInt("repsOrSeconds", 0)
                if (key.isNotBlank() && reps > 0) {
                    logsList.add(
                        ExerciseLastLog(
                            normalizedKey = key,
                            loadKg = safeFiniteFloat(obj.optDouble("loadKg", 0.0), 0f).coerceAtLeast(0f),
                            repsOrSeconds = reps.coerceIn(1, 600),
                            isTimedSeconds = obj.optBoolean("isTimedSeconds", false),
                            dateIso = obj.optString("dateIso", "")
                        )
                    )
                }
            }
        }

        val prList = mutableListOf<ExercisePrRecord>()
        val prArr = root.optJSONArray("exercisePrRecords")
        if (prArr != null) {
            for (i in 0 until prArr.length()) {
                val obj = prArr.optJSONObject(i) ?: continue
                val key = obj.optString("normalizedKey").trim()
                val bestReps = obj.optInt("bestRepsOrSeconds", 0)
                if (key.isNotBlank() && bestReps > 0) {
                    prList.add(
                        ExercisePrRecord(
                            normalizedKey = key,
                            bestWeightKg = safeFiniteFloat(obj.optDouble("bestWeightKg", 0.0), 0f).coerceAtLeast(0f),
                            bestRepsOrSeconds = bestReps.coerceIn(1, 600),
                            bestEstimated1RmKg = safeFiniteFloat(obj.optDouble("bestEstimated1RmKg", 0.0), 0f).coerceAtLeast(0f),
                            isTimedSeconds = obj.optBoolean("isTimedSeconds", false),
                            achievedDateIso = obj.optString("achievedDateIso", "")
                        )
                    )
                }
            }
        }

        val challengesMap = mutableMapOf<String, Set<Int>>()
        val challengesObj = root.optJSONObject("challengeCompletedDays")
        if (challengesObj != null) {
            val keys = challengesObj.keys()
            while (keys.hasNext()) {
                val cid = keys.next()
                val arr = challengesObj.optJSONArray(cid) ?: continue
                val daySet = mutableSetOf<Int>()
                for (i in 0 until arr.length()) {
                    val day = arr.optInt(i, -1)
                    if (day >= 1) daySet.add(day)
                }
                if (cid.isNotBlank() && daySet.isNotEmpty()) {
                    challengesMap[cid] = daySet
                }
            }
        }

        val swapsMap = mutableMapOf<String, String>()
        val swapsObj = root.optJSONObject("permanentExerciseSwaps")
        if (swapsObj != null) {
            val keys = swapsObj.keys()
            while (keys.hasNext()) {
                val orig = keys.next()
                val replacement = swapsObj.optString(orig).trim()
                if (orig.isNotBlank() && replacement.isNotBlank()) {
                    swapsMap[orig] = replacement
                }
            }
        }

        val overridesMap = mutableMapOf<String, ExperienceLevel>()
        val overridesObj = root.optJSONObject("muscleDifficultyOverrides")
        if (overridesObj != null) {
            val keys = overridesObj.keys()
            while (keys.hasNext()) {
                val muscleId = keys.next()
                val levelId = overridesObj.optString(muscleId)
                if (muscleId.isNotBlank() && levelId.isNotBlank()) {
                    overridesMap[muscleId] = ExperienceLevel.fromId(levelId)
                }
            }
        }

        val streaksMap = mutableMapOf<String, Int>()
        val streaksObj = root.optJSONObject("muscleMasteryStreaks")
        if (streaksObj != null) {
            val keys = streaksObj.keys()
            while (keys.hasNext()) {
                val muscleId = keys.next()
                if (muscleId.isNotBlank()) {
                    streaksMap[muscleId] = streaksObj.optInt(muscleId, 0).coerceIn(0, 10)
                }
            }
        }

        val savedMealsList = mutableListOf<SavedGoToMeal>()
        val mealsArr = root.optJSONArray("savedGoToMeals")
        if (mealsArr != null) {
            for (i in 0 until mealsArr.length()) {
                val obj = mealsArr.optJSONObject(i) ?: continue
                val mid = obj.optString("id").trim()
                val mname = obj.optString("name").trim()
                if (mid.isNotBlank() && mname.isNotBlank()) {
                    savedMealsList.add(
                        SavedGoToMeal(
                            id = mid,
                            name = mname,
                            proteinGrams = obj.optInt("proteinGrams", 20).coerceIn(0, 250),
                            caloriesKcal = obj.optInt("caloriesKcal", 250).coerceIn(0, 3000),
                            mealSlot = obj.optString("mealSlot", "Meal").ifBlank { "Meal" }
                        )
                    )
                }
            }
        }

        val bodyMeasurementsList = mutableListOf<BodyMeasurementEntry>()
        val bodyArr = root.optJSONArray("bodyMeasurementLogs")
        if (bodyArr != null) {
            for (i in 0 until bodyArr.length()) {
                val obj = bodyArr.optJSONObject(i) ?: continue
                val bid = obj.optString("id").trim()
                val bdate = obj.optString("dateIso").trim()
                val waist = safeFiniteFloat(obj.optDouble("waistCm", 0.0), 0f)
                if (bid.isNotBlank() && bdate.isNotBlank() && waist > 0f) {
                    bodyMeasurementsList.add(
                        BodyMeasurementEntry(
                            id = bid,
                            dateIso = bdate,
                            waistCm = waist.coerceIn(40f, 220f),
                            chestCm = safeFiniteFloat(obj.optDouble("chestCm", 0.0), 0f).coerceIn(0f, 220f),
                            armsCm = safeFiniteFloat(obj.optDouble("armsCm", 0.0), 0f).coerceIn(0f, 90f),
                            thighsCm = safeFiniteFloat(obj.optDouble("thighsCm", 0.0), 0f).coerceIn(0f, 130f)
                        )
                    )
                }
            }
        }

        val strengthPointsList = mutableListOf<StrengthCurvePoint>()
        val strengthArr = root.optJSONArray("strengthCurvePoints")
        if (strengthArr != null) {
            for (i in 0 until strengthArr.length()) {
                val obj = strengthArr.optJSONObject(i) ?: continue
                val sdate = obj.optString("dateIso").trim()
                val skey = obj.optString("exerciseKey").trim()
                val sreps = obj.optInt("reps", 0)
                if (sdate.isNotBlank() && skey.isNotBlank() && sreps > 0) {
                    strengthPointsList.add(
                        StrengthCurvePoint(
                            dateIso = sdate,
                            exerciseKey = skey,
                            weightKg = safeFiniteFloat(obj.optDouble("weightKg", 0.0), 0f).coerceAtLeast(0f),
                            reps = sreps.coerceIn(1, 600),
                            estimated1RmKg = safeFiniteFloat(obj.optDouble("estimated1RmKg", 0.0), 0f).coerceAtLeast(0f)
                        )
                    )
                }
            }
        }

        RestoredBackupBundle(
            schemaVersion = schemaVersion,
            exportedAtEpochMs = exportedAt,
            userFirstName = p.optString("userFirstName", "").trim().take(28),
            biologicalSex = sex,
            ageTier = ageTier,
            age = age,
            bodyweightKg = bodyweight,
            heightCm = height,
            measurementsKnown = p.optBoolean("measurementsKnown", true),
            experienceLevel = ExperienceLevel.fromId(p.optString("experienceLevel")),
            currentBfBracket = CurrentBfBracket.fromId(p.optString("currentBfBracket"), sex),
            goalBfBracket = GoalBfBracket.fromId(p.optString("goalBfBracket"), sex),
            selectedStartingShapeCardId = p.optString("selectedStartingShapeCardId", "shape_2_soft_midsection"),
            selectedGoalCardId = p.optString("selectedGoalCardId", "goal_2_vtaper"),
            trainingEnvironment = TrainingEnvironment.fromId(p.optString("trainingEnvironment")),
            weeklyFrequency = freq,
            restDaysIso = resolvedRestDays,
            planStartDateIso = p.optString("planStartDateIso", "").trim(),
            exercisesPerDay = p.optInt("exercisesPerDay", 5).let { if (it in listOf(3, 5, 6)) it else 5 },
            workoutIntensity = WorkoutIntensityMode.fromId(p.optString("workoutIntensity")),
            restDurationSeconds = p.optInt("restDurationSeconds", 90).coerceIn(30, 180),
            includeWarmupAndStretch = p.optBoolean("includeWarmupAndStretch", true),
            audioCoachMode = WorkoutAudioCoachMode.fromId(p.optString("audioCoachMode")),
            coachPersona = CoachPersona.fromId(p.optString("coachPersona")),
            coachVoiceGender = CoachVoiceGender.fromId(p.optString("coachVoiceGender")),
            alarmSoundSource = AlarmSoundSource.fromId(p.optString("alarmSoundSource")),
            loudAlarmModeEnabled = p.optBoolean("loudAlarmModeEnabled", true),
            persistentAlarmNagEnabled = p.optBoolean("persistentAlarmNagEnabled", true),
            use24HourClock = p.optBoolean("use24HourClock", false),
            alarmSnoozeMinutes = p.optInt("alarmSnoozeMinutes", 10).coerceIn(5, 30),
            workoutReminderEnabled = p.optBoolean("workoutReminderEnabled", true),
            workoutReminderHour = p.optInt("workoutReminderHour", 17).coerceIn(0, 23),
            workoutReminderMinute = p.optInt("workoutReminderMinute", 30).coerceIn(0, 59),
            appLanguageCode = p.optString("appLanguageCode", "en").ifBlank { "en" },
            appThemeMode = AppThemeMode.fromId(p.optString("appThemeMode")),
            useMetricUnits = p.optBoolean("useMetricUnits", true),
            keepScreenAwake = p.optBoolean("keepScreenAwake", true),
            vibrationEnabled = p.optBoolean("vibrationEnabled", true),
            completedWorkoutsCount = p.optInt("completedWorkoutsCount", historyList.size).coerceAtLeast(0),
            lastSundayWeightKg = safeFiniteFloat(p.optDouble("lastSundayWeightKg", bodyweight.toDouble()), bodyweight).coerceIn(40f, 220f),
            lastSundayWaistCm = safeFiniteFloat(p.optDouble("lastSundayWaistCm", 89.8), 89.8f).coerceIn(50f, 180f),
            workoutHistory = historyList.sortedByDescending { it.epochMs }.take(80),
            exerciseLastLogs = logsList.take(220),
            exercisePrRecords = prList.take(220),
            challengeCompletedDays = challengesMap,
            permanentExerciseSwaps = swapsMap,
            muscleDifficultyOverrides = overridesMap,
            muscleMasteryStreaks = streaksMap,
            alarmDismissMission = AlarmDismissMission.fromId(p.optString("alarmDismissMission")),
            savedGoToMeals = savedMealsList.take(40),
            lastStreakFreezeIso = p.optString("lastStreakFreezeIso", "").takeIf { it.isNotBlank() },
            streakFreezesUsedCount = p.optInt("streakFreezesUsedCount", 0).coerceAtLeast(0),
            bodyMeasurementLogs = bodyMeasurementsList.take(60),
            strengthCurvePoints = strengthPointsList.take(200)
        )
    }
}
