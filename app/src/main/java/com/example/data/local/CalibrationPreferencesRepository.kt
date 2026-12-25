package com.example.data.local

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AgeTier
import com.example.domain.AlarmDismissMission
import com.example.domain.AlarmSoundSource
import com.example.domain.ApexPlanTier
import com.example.domain.BiologicalSex
import com.example.domain.CoachPersona
import com.example.domain.CoachVoiceGender
import com.example.domain.CurrentBfBracket
import com.example.domain.DailyReadinessState
import com.example.domain.ExerciseLastLog
import com.example.domain.ExercisePrRecord
import com.example.domain.ExperienceLevel
import com.example.domain.GoalBfBracket
import com.example.domain.ProgressPhotoEntry
import com.example.domain.SavedGoToMeal
import com.example.domain.StructuralWeakpoint
import com.example.domain.SupplementPreference
import com.example.domain.WeeklyFrequency
import com.example.domain.WeeklySchedulePlanner
import com.example.domain.WorkoutAudioCoachMode
import com.example.domain.WorkoutHistoryRecord
import com.example.domain.WorkoutIntensityMode
import com.example.data.RestoredBackupBundle
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

private val Context.calibrationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "apex_calibration_preferences"
)

enum class TrainingEnvironment(
    val id: String,
    val shortTitle: String,
    val subtitle: String
) {
    GYM(
        id = "GYM",
        shortTitle = "AT THE GYM",
        subtitle = "Machines & DBs"
    ),
    HOME(
        id = "HOME",
        shortTitle = "AT HOME",
        subtitle = "Zero Equipment"
    );

    companion object {
        fun fromId(raw: String?): TrainingEnvironment =
            entries.firstOrNull { it.id == raw } ?: GYM
    }
}

data class CalibrationProfileState(
    val biologicalSex: BiologicalSex = BiologicalSex.MALE,
    val ageTier: AgeTier = AgeTier.UNDER_30,
    val experienceLevel: ExperienceLevel = ExperienceLevel.NEW_BEGINNER,
    val weeklyFrequency: WeeklyFrequency = WeeklyFrequency.FIVE_DAYS,
    val restDaysIso: Set<Int> = WeeklySchedulePlanner.defaultRestDaysFor(WeeklyFrequency.FIVE_DAYS),
    val currentSpecimenPhotoPath: String? = null,
    val targetBenchmarkPhotoPath: String? = null,
    val currentBfBracket: CurrentBfBracket = CurrentBfBracket.BF_24_28,
    val goalBfBracket: GoalBfBracket = GoalBfBracket.GOAL_10_12,
    val selectedStartingShapeCardId: String = "shape_2_soft_midsection",
    val selectedGoalCardId: String = "goal_2_vtaper",
    val bodyweightKg: Float = 84.0f,
    val heightCm: Float = 178.0f,
    val age: Int = 28,
    val selectedWeakpointIds: Set<String> = StructuralWeakpoint.entries.map { it.id }.toSet(),
    val activeCombatDayIndex: Int = 0,
    val backgroundAlarmsArmed: Boolean = false,
    // Training Environment (Active Effective Mode + Permanent Profile + Today-Only Override)
    val trainingEnvironment: TrainingEnvironment = TrainingEnvironment.GYM,
    val permanentTrainingEnvironment: TrainingEnvironment = trainingEnvironment,
    val todayTemporaryEnvironmentOverride: TrainingEnvironment? = null,
    // Phase 1: Pre-Session Briefing (30 Mins Prior)
    val preWaterElectrolyteChecked: Boolean = false,
    val preProteinCarbChecked: Boolean = false,
    val preEquipmentScoutedChecked: Boolean = false,
    // Phase 3: Post-Session & Daily Lockdown + Protein Floor & Anti-Junk Shield
    val postWorkoutProtein40gChecked: Boolean = false,
    val supplementPreference: SupplementPreference = SupplementPreference.WITH_SUPPLEMENTS,
    val creatine5gChecked: Boolean = false,
    val consumedProteinGrams: Int = 0,
    val breakfastProteinGrams: Int = 0,
    val lunchProteinGrams: Int = 0,
    val snackProteinGrams: Int = 0,
    val dinnerProteinGrams: Int = 0,
    val extraFoodTableProteinGrams: Int = 0,
    val consumedCaloriesKcal: Int = 0,
    val loggedFoodItemCountsToday: Map<String, Int> = emptyMap(),
    val waterMilliliters: Int = 0,
    val voiceCoachEnabled: Boolean = true,
    val steps10kChecked: Boolean = false,
    val zeroLiquidSugarChecked: Boolean = false,
    val zeroCandySweetsChecked: Boolean = false,
    val zeroFriedJunkChecked: Boolean = false,
    val kitchenClosedBy8pmChecked: Boolean = false,
    val cravingsDefeatedToday: Int = 0,
    val persistedCompletedSetKeys: Set<String> = emptySet(),
    // Weekly Physical Audit persisted in DataStore
    val lastSundayWeightKg: Float = 84.0f,
    val lastSundayWaistCm: Float = 89.8f,
    // 4-Week Progressive Track & Custom Reminder Schedule
    val completedWorkoutsCount: Int = 0,
    val weekRotationOverride: Int? = null, // 1..4 viewed week on 4-Week Track (null = auto)
    val morningReminderEnabled: Boolean = false,
    val morningReminderHour: Int = 8,
    val morningReminderMinute: Int = 0,
    val workoutReminderEnabled: Boolean = true,
    val workoutReminderHour: Int = 17,
    val workoutReminderMinute: Int = 30,
    val eveningReminderEnabled: Boolean = false,
    val eveningReminderHour: Int = 20,
    val eveningReminderMinute: Int = 30,
    val loudAlarmModeEnabled: Boolean = true,
    val persistentAlarmNagEnabled: Boolean = true,
    val use24HourClock: Boolean = false,
    val alarmSnoozeMinutes: Int = 10,
    val customAlarmToneUri: String = "",
    val customAlarmToneTitle: String = "Default Alarm Sound",
    val alarmSoundSource: AlarmSoundSource = AlarmSoundSource.PHONE_RINGTONE,
    val coachPersona: CoachPersona = CoachPersona.MILITARY_DRILL,
    val coachVoiceGender: CoachVoiceGender = CoachVoiceGender.AUTO,
    // Settings, Language, Theme, Units, Display, Haptics & Session Customization
    val appLanguageCode: String = "en",
    val appThemeMode: AppThemeMode = AppThemeMode.DARK,
    val useMetricUnits: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val measurementsKnown: Boolean = true,
    val exercisesPerDay: Int = 5,
    val workoutIntensity: WorkoutIntensityMode = WorkoutIntensityMode.MODERATE,
    val restDurationSeconds: Int = 90,
    val includeWarmupAndStretch: Boolean = true,
    val autoPlayWorkoutMusic: Boolean = false,
    val audioCoachMode: WorkoutAudioCoachMode = WorkoutAudioCoachMode.VOICE_ONLY,
    val userFirstName: String = "",
    val planStartDateIso: String = "",
    val workoutHistory: List<WorkoutHistoryRecord> = emptyList(),
    val challengeCompletedDays: Map<String, Set<Int>> = emptyMap(),
    val muscleDifficultyOverrides: Map<String, ExperienceLevel> = emptyMap(),
    val permanentExerciseSwaps: Map<String, String> = emptyMap(),
    val lastWorkoutFeedbackNote: String? = null,
    val dailyReadiness: DailyReadinessState = DailyReadinessState.NORMAL,
    val exerciseLastLogs: Map<String, ExerciseLastLog> = emptyMap(),
    val exercisePrRecords: Map<String, ExercisePrRecord> = emptyMap(),
    val muscleMasteryStreaks: Map<String, Int> = emptyMap(),
    // Sprint 3: Wake-Up Alarm Mission, Saved Go-To Meals, Progress Photos, Weekly Streak Freeze
    val alarmDismissMission: AlarmDismissMission = AlarmDismissMission.STANDARD_TAP,
    val savedGoToMeals: List<SavedGoToMeal> = emptyList(),
    val progressPhotos: List<ProgressPhotoEntry> = emptyList(),
    val lastStreakFreezeIso: String? = null,
    val streakFreezesUsedCount: Int = 0,
    // Sprint 4: Google Play Billing Entitlement, Onboarding Paywall & Daily Free Energy
    val apexPlanTier: ApexPlanTier = ApexPlanTier.FREE,
    val dailyFreeEnergyUsed: Int = 0,
    val hasSeenOnboardingPaywall: Boolean = false,
    val lastReviewPromptEpochMs: Long = 0L,
    val reviewPromptCount: Int = 0,
    // Retention Telemetry: Body Tape Measurements & Chronological Strength Curve Points
    val bodyMeasurementLogs: List<com.example.domain.BodyMeasurementEntry> = emptyList(),
    val strengthCurvePoints: List<com.example.domain.StrengthCurvePoint> = emptyList()
) {
    val phase1CompletedCount: Int
        get() = listOf(
            preWaterElectrolyteChecked,
            preProteinCarbChecked,
            preEquipmentScoutedChecked
        ).count { it }

    val phase3CompletedCount: Int
        get() = listOf(
            postWorkoutProtein40gChecked,
            steps10kChecked,
            zeroLiquidSugarChecked,
            kitchenClosedBy8pmChecked
        ).count { it }

    val cleanRestraintLockedCount: Int
        get() = listOf(
            zeroCandySweetsChecked,
            zeroLiquidSugarChecked,
            zeroFriedJunkChecked,
            kitchenClosedBy8pmChecked
        ).count { it }

    val isTodayEnvironmentOverridden: Boolean
        get() = todayTemporaryEnvironmentOverride != null &&
            todayTemporaryEnvironmentOverride != permanentTrainingEnvironment
}

class CalibrationPreferencesRepository(
    private val appContext: Context,
    var todayDateProvider: () -> String = { LocalDate.now().toString() }
) {

    private object Keys {
        val BIOLOGICAL_SEX = stringPreferencesKey("biological_sex")
        val AGE_TIER = stringPreferencesKey("age_tier")
        val EXPERIENCE_LEVEL = stringPreferencesKey("experience_level")
        val SPECIMEN_PHOTO_PATH = stringPreferencesKey("specimen_photo_path")
        val BENCHMARK_PHOTO_PATH = stringPreferencesKey("benchmark_photo_path")
        val CURRENT_BF_BRACKET = stringPreferencesKey("current_bf_bracket")
        val GOAL_BF_BRACKET = stringPreferencesKey("goal_bf_bracket")
        val STARTING_SHAPE_CARD_ID = stringPreferencesKey("starting_shape_card_id")
        val GOAL_CARD_ID = stringPreferencesKey("goal_card_id")
        val BODYWEIGHT_KG = floatPreferencesKey("bodyweight_kg")
        val HEIGHT_CM = floatPreferencesKey("height_cm")
        val AGE_YEARS = intPreferencesKey("age_years")
        val PRIORITY_WEAKPOINTS = stringSetPreferencesKey("priority_weakpoints")
        val ACTIVE_COMBAT_DAY = intPreferencesKey("active_combat_day")
        val ALARMS_ARMED = booleanPreferencesKey("alarms_armed")
        val TRAINING_ENVIRONMENT = stringPreferencesKey("training_environment")
        val TEMP_ENV_OVERRIDE_MODE = stringPreferencesKey("temp_env_override_mode_v1")
        val TEMP_ENV_OVERRIDE_DATE_ISO = stringPreferencesKey("temp_env_override_date_iso_v1")
        val PRE_WATER_ELECTROLYTE_CHECKED = booleanPreferencesKey("pre_water_electrolyte_checked")
        val PRE_PROTEIN_CARB_CHECKED = booleanPreferencesKey("pre_protein_carb_checked")
        val PRE_EQUIPMENT_SCOUTED_CHECKED = booleanPreferencesKey("pre_equipment_scouted_checked")
        val POST_WORKOUT_PROTEIN_40G_CHECKED = booleanPreferencesKey("post_workout_protein_40g_checked")
        val SUPPLEMENT_PREFERENCE = stringPreferencesKey("supplement_preference")
        val CREATINE_5G_CHECKED = booleanPreferencesKey("creatine_5g_checked")
        val CONSUMED_PROTEIN_GRAMS = intPreferencesKey("consumed_protein_grams")
        val BREAKFAST_PROTEIN_GRAMS = intPreferencesKey("breakfast_protein_grams")
        val LUNCH_PROTEIN_GRAMS = intPreferencesKey("lunch_protein_grams")
        val SNACK_PROTEIN_GRAMS = intPreferencesKey("snack_protein_grams")
        val DINNER_PROTEIN_GRAMS = intPreferencesKey("dinner_protein_grams")
        val EXTRA_FOOD_TABLE_PROTEIN_GRAMS = intPreferencesKey("extra_food_table_protein_grams")
        val WATER_MILLILITERS = intPreferencesKey("water_milliliters")
        val VOICE_COACH_ENABLED = booleanPreferencesKey("voice_coach_enabled")
        val STEPS_10K_CHECKED = booleanPreferencesKey("steps_10k_checked")
        val ZERO_LIQUID_SUGAR_CHECKED = booleanPreferencesKey("zero_liquid_sugar_checked")
        val ZERO_CANDY_SWEETS_CHECKED = booleanPreferencesKey("zero_candy_sweets_checked")
        val ZERO_FRIED_JUNK_CHECKED = booleanPreferencesKey("zero_fried_junk_checked")
        val KITCHEN_CLOSED_8PM_CHECKED = booleanPreferencesKey("kitchen_closed_8pm_checked")
        val CRAVINGS_DEFEATED_TODAY = intPreferencesKey("cravings_defeated_today")
        val COMPLETED_SET_KEYS = stringSetPreferencesKey("completed_set_keys")
        val LAST_SUNDAY_WEIGHT_KG = floatPreferencesKey("last_sunday_weight_kg")
        val LAST_SUNDAY_WAIST_CM = floatPreferencesKey("last_sunday_waist_cm")
        val WEEKLY_FREQUENCY = stringPreferencesKey("weekly_frequency")
        val REST_DAYS_ISO = stringSetPreferencesKey("rest_days_iso")
        val COMPLETED_WORKOUTS_COUNT = intPreferencesKey("completed_workouts_count")
        val WEEK_ROTATION_OVERRIDE = intPreferencesKey("week_rotation_override_v2")
        val ALARMS_ARMED_V2 = booleanPreferencesKey("alarms_armed_opt_in_v2")
        val MORNING_REM_ENABLED = booleanPreferencesKey("morning_rem_enabled")
        val MORNING_REM_HOUR = intPreferencesKey("morning_rem_hour")
        val MORNING_REM_MIN = intPreferencesKey("morning_rem_min")
        val WORKOUT_REM_ENABLED = booleanPreferencesKey("workout_rem_enabled")
        val WORKOUT_REM_HOUR = intPreferencesKey("workout_rem_hour")
        val WORKOUT_REM_MIN = intPreferencesKey("workout_rem_min")
        val EVENING_REM_ENABLED = booleanPreferencesKey("evening_rem_enabled")
        val EVENING_REM_HOUR = intPreferencesKey("evening_rem_hour")
        val EVENING_REM_MIN = intPreferencesKey("evening_rem_min")
        val LOUD_ALARM_MODE_ENABLED = booleanPreferencesKey("loud_alarm_mode_enabled_v1")
        val PERSISTENT_ALARM_NAG_ENABLED = booleanPreferencesKey("persistent_alarm_nag_enabled_v1")
        val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock_v1")
        val ALARM_SNOOZE_MINUTES = intPreferencesKey("alarm_snooze_minutes_v1")
        val CUSTOM_ALARM_TONE_URI = stringPreferencesKey("custom_alarm_tone_uri_v1")
        val CUSTOM_ALARM_TONE_TITLE = stringPreferencesKey("custom_alarm_tone_title_v1")
        val ALARM_SOUND_SOURCE = stringPreferencesKey("alarm_sound_source_v1")
        val COACH_PERSONA_ID = stringPreferencesKey("coach_persona_id_v1")
        val COACH_VOICE_GENDER = stringPreferencesKey("coach_voice_gender_v1")
        val APP_LANGUAGE_CODE = stringPreferencesKey("app_language_code")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode_v1")
        val USE_METRIC_UNITS = booleanPreferencesKey("use_metric_units")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val MEASUREMENTS_KNOWN = booleanPreferencesKey("measurements_known")
        val EXERCISES_PER_DAY = intPreferencesKey("exercises_per_day")
        val WORKOUT_INTENSITY_MODE = stringPreferencesKey("workout_intensity_mode")
        val REST_DURATION_SECONDS = intPreferencesKey("rest_duration_seconds")
        val INCLUDE_WARMUP_STRETCH = booleanPreferencesKey("include_warmup_stretch")
        val AUTO_PLAY_WORKOUT_MUSIC = booleanPreferencesKey("auto_play_workout_music")
        val AUDIO_COACH_MODE = stringPreferencesKey("audio_coach_mode_v1")
        val USER_FIRST_NAME = stringPreferencesKey("user_first_name_v1")
        val PLAN_START_DATE_ISO = stringPreferencesKey("plan_start_date_iso_v1")
        val WORKOUT_HISTORY_RECORDS = stringPreferencesKey("workout_history_records_v1")
        val CHALLENGE_COMPLETED_DAYS = stringSetPreferencesKey("challenge_completed_days_v1")
        val MUSCLE_DIFFICULTY_OVERRIDES = stringSetPreferencesKey("muscle_difficulty_overrides_v1")
        val PERMANENT_EXERCISE_SWAPS = stringSetPreferencesKey("permanent_exercise_swaps_v1")
        val LAST_WORKOUT_FEEDBACK_NOTE = stringPreferencesKey("last_workout_feedback_note_v1")
        val DAILY_READINESS_STATE = stringPreferencesKey("daily_readiness_state_v1")
        val DAILY_READINESS_DATE_ISO = stringPreferencesKey("daily_readiness_date_iso_v1")
        val EXERCISE_LAST_LOGS = stringSetPreferencesKey("exercise_last_logs_v1")
        val EXERCISE_PR_RECORDS = stringSetPreferencesKey("exercise_pr_records_v1")
        val MUSCLE_MASTERY_STREAKS = stringSetPreferencesKey("muscle_mastery_streaks_v1")
        val DAILY_METRICS_DATE_ISO = stringPreferencesKey("daily_metrics_date_iso")
        val LOGGED_MEAL_SLOTS = stringSetPreferencesKey("logged_meal_slots")
        val CRAVING_SHIELD_COUNT = intPreferencesKey("craving_shield_count")
        val SUPPLEMENT_CHECKED_IDS = stringSetPreferencesKey("supplement_checked_ids")
        val CONSUMED_CALORIES_KCAL = intPreferencesKey("consumed_calories_kcal")
        val FOOD_ITEM_COUNTS_TODAY = stringSetPreferencesKey("food_item_counts_today")
        val ALARM_DISMISS_MISSION = stringPreferencesKey("alarm_dismiss_mission_v1")
        val SAVED_GOTO_MEALS = stringSetPreferencesKey("saved_goto_meals_v1")
        val PROGRESS_PHOTOS = stringSetPreferencesKey("progress_photos_v1")
        val LAST_STREAK_FREEZE_ISO = stringPreferencesKey("last_streak_freeze_iso_v1")
        val STREAK_FREEZES_USED_COUNT = intPreferencesKey("streak_freezes_used_count_v1")
        val APEX_PLAN_TIER = stringPreferencesKey("apex_plan_tier_v1")
        val DAILY_FREE_ENERGY_USED = intPreferencesKey("daily_free_energy_used_v1")
        val HAS_SEEN_ONBOARDING_PAYWALL = booleanPreferencesKey("has_seen_onboarding_paywall_v1")
        val LAST_REVIEW_PROMPT_EPOCH_MS = longPreferencesKey("last_review_prompt_epoch_ms_v1")
        val REVIEW_PROMPT_COUNT = intPreferencesKey("review_prompt_count_v1")
        val BODY_MEASUREMENT_LOGS = stringSetPreferencesKey("body_measurement_logs_v1")
        val STRENGTH_CURVE_POINTS = stringSetPreferencesKey("strength_curve_points_v1")
    }

    private fun ensureDailyMetricsCurrentInEdit(
        prefs: MutablePreferences,
        todayIso: String = currentTodayIso()
    ): Boolean {
        val storedDate = prefs[Keys.DAILY_METRICS_DATE_ISO]
        if (storedDate != todayIso) {
            prefs[Keys.DAILY_FREE_ENERGY_USED] = 0
            prefs[Keys.CONSUMED_PROTEIN_GRAMS] = 0
            prefs[Keys.BREAKFAST_PROTEIN_GRAMS] = 0
            prefs[Keys.LUNCH_PROTEIN_GRAMS] = 0
            prefs[Keys.SNACK_PROTEIN_GRAMS] = 0
            prefs[Keys.DINNER_PROTEIN_GRAMS] = 0
            prefs[Keys.EXTRA_FOOD_TABLE_PROTEIN_GRAMS] = 0
            prefs[Keys.CONSUMED_CALORIES_KCAL] = 0
            prefs[Keys.FOOD_ITEM_COUNTS_TODAY] = emptySet()
            prefs[Keys.WATER_MILLILITERS] = 0
            prefs[Keys.LOGGED_MEAL_SLOTS] = emptySet()
            prefs[Keys.CRAVINGS_DEFEATED_TODAY] = 0
            prefs[Keys.CRAVING_SHIELD_COUNT] = 0
            prefs[Keys.SUPPLEMENT_CHECKED_IDS] = emptySet()
            prefs[Keys.CREATINE_5G_CHECKED] = false
            prefs[Keys.POST_WORKOUT_PROTEIN_40G_CHECKED] = false
            prefs[Keys.PRE_WATER_ELECTROLYTE_CHECKED] = false
            prefs[Keys.PRE_PROTEIN_CARB_CHECKED] = false
            prefs[Keys.PRE_EQUIPMENT_SCOUTED_CHECKED] = false
            prefs[Keys.STEPS_10K_CHECKED] = false
            prefs[Keys.ZERO_LIQUID_SUGAR_CHECKED] = false
            prefs[Keys.ZERO_CANDY_SWEETS_CHECKED] = false
            prefs[Keys.ZERO_FRIED_JUNK_CHECKED] = false
            prefs[Keys.KITCHEN_CLOSED_8PM_CHECKED] = false
            prefs[Keys.DAILY_METRICS_DATE_ISO] = todayIso
            return true
        }
        return false
    }

    suspend fun ensureDailyMetricsFresh(todayIso: String = currentTodayIso()): Boolean =
        withContext(Dispatchers.IO) {
            val currentSnapshot = appContext.calibrationDataStore.data.first()
            if (currentSnapshot[Keys.DAILY_METRICS_DATE_ISO] == todayIso) {
                return@withContext false
            }
            var didReset = false
            appContext.calibrationDataStore.edit { prefs ->
                didReset = ensureDailyMetricsCurrentInEdit(prefs, todayIso)
            }
            didReset
        }

    // Pure read-only projection: NEVER calls dataStore.edit inside Flow operators or Composables!
    val profileFlow: Flow<CalibrationProfileState> = appContext.calibrationDataStore.data.map { prefs ->
        val todayIso = currentTodayIso()
        val storedMetricsDate = prefs[Keys.DAILY_METRICS_DATE_ISO]
        val isFreshToday = storedMetricsDate == null || storedMetricsDate == todayIso
        val sex = BiologicalSex.fromId(prefs[Keys.BIOLOGICAL_SEX])
        val ageTier = AgeTier.fromId(prefs[Keys.AGE_TIER])
        val experience = ExperienceLevel.fromId(prefs[Keys.EXPERIENCE_LEVEL])
        val weeklyFreq = prefs[Keys.WEEKLY_FREQUENCY]?.let { WeeklyFrequency.fromId(it) }
            ?: WeeklyFrequency.FIVE_DAYS
        val rawRestDays = prefs[Keys.REST_DAYS_ISO]
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            .orEmpty()
        val resolvedRestDays = if (rawRestDays.size == (7 - weeklyFreq.daysCount)) {
            WeeklySchedulePlanner.normalizeRestDays(rawRestDays, weeklyFreq)
        } else {
            WeeklySchedulePlanner.defaultRestDaysFor(weeklyFreq)
        }
        val defaultWeakpoints = StructuralWeakpoint.entries.map { it.id }.toSet()

        val defaultWeight = if (sex == BiologicalSex.FEMALE) 64.0f else 84.0f
        val defaultHeight = if (sex == BiologicalSex.FEMALE) 165.0f else 178.0f
        val bodyweight = prefs[Keys.BODYWEIGHT_KG] ?: defaultWeight
        val currentBracket = CurrentBfBracket.fromId(prefs[Keys.CURRENT_BF_BRACKET], sex)
        val goalBracket = GoalBfBracket.fromId(prefs[Keys.GOAL_BF_BRACKET], sex)

        val defaultStartCardId = when (currentBracket) {
            CurrentBfBracket.BF_30_PLUS, CurrentBfBracket.FEMALE_BF_32_PLUS -> "shape_1_high_bf"
            CurrentBfBracket.BF_24_28, CurrentBfBracket.FEMALE_BF_25_29 -> "shape_2_soft_midsection"
            CurrentBfBracket.BF_15, CurrentBfBracket.FEMALE_BF_LEAN_BASE -> "shape_5_underweight"
            else -> "shape_3_skinny_fat"
        }
        val defaultGoalCardId = when (goalBracket) {
            GoalBfBracket.GOAL_LEAN_FLAT, GoalBfBracket.FEMALE_GOAL_SIMPLE_FAT_LOSS -> "goal_1_fat_loss"
            GoalBfBracket.GOAL_MASS_SIZE, GoalBfBracket.FEMALE_GOAL_HOURGLASS -> "goal_4_power_mass"
            else -> "goal_2_vtaper"
        }

        CalibrationProfileState(
            biologicalSex = sex,
            ageTier = ageTier,
            experienceLevel = experience,
            weeklyFrequency = weeklyFreq,
            restDaysIso = resolvedRestDays,
            currentSpecimenPhotoPath = prefs[Keys.SPECIMEN_PHOTO_PATH],
            targetBenchmarkPhotoPath = prefs[Keys.BENCHMARK_PHOTO_PATH],
            currentBfBracket = currentBracket,
            goalBfBracket = goalBracket,
            selectedStartingShapeCardId = prefs[Keys.STARTING_SHAPE_CARD_ID] ?: defaultStartCardId,
            selectedGoalCardId = prefs[Keys.GOAL_CARD_ID] ?: defaultGoalCardId,
            bodyweightKg = bodyweight,
            heightCm = prefs[Keys.HEIGHT_CM] ?: defaultHeight,
            age = prefs[Keys.AGE_YEARS] ?: ageTier.representativeAge,
            selectedWeakpointIds = prefs[Keys.PRIORITY_WEAKPOINTS] ?: defaultWeakpoints,
            activeCombatDayIndex = (prefs[Keys.ACTIVE_COMBAT_DAY] ?: 0).coerceIn(0, 5),
            backgroundAlarmsArmed = prefs[Keys.ALARMS_ARMED_V2] ?: false,
            trainingEnvironment = run {
                val permEnv = TrainingEnvironment.fromId(prefs[Keys.TRAINING_ENVIRONMENT])
                val todayIso = currentTodayIso()
                val overrideDate = prefs[Keys.TEMP_ENV_OVERRIDE_DATE_ISO].orEmpty()
                val rawOverride = prefs[Keys.TEMP_ENV_OVERRIDE_MODE]
                if (overrideDate == todayIso && !rawOverride.isNullOrBlank()) {
                    TrainingEnvironment.fromId(rawOverride)
                } else {
                    permEnv
                }
            },
            permanentTrainingEnvironment = TrainingEnvironment.fromId(prefs[Keys.TRAINING_ENVIRONMENT]),
            todayTemporaryEnvironmentOverride = run {
                val permEnv = TrainingEnvironment.fromId(prefs[Keys.TRAINING_ENVIRONMENT])
                val todayIso = currentTodayIso()
                val overrideDate = prefs[Keys.TEMP_ENV_OVERRIDE_DATE_ISO].orEmpty()
                val rawOverride = prefs[Keys.TEMP_ENV_OVERRIDE_MODE]
                if (overrideDate == todayIso && !rawOverride.isNullOrBlank()) {
                    TrainingEnvironment.fromId(rawOverride).takeIf { it != permEnv }
                } else {
                    null
                }
            },
            preWaterElectrolyteChecked = if (isFreshToday) (prefs[Keys.PRE_WATER_ELECTROLYTE_CHECKED] ?: false) else false,
            preProteinCarbChecked = if (isFreshToday) (prefs[Keys.PRE_PROTEIN_CARB_CHECKED] ?: false) else false,
            preEquipmentScoutedChecked = if (isFreshToday) (prefs[Keys.PRE_EQUIPMENT_SCOUTED_CHECKED] ?: false) else false,
            postWorkoutProtein40gChecked = if (isFreshToday) (prefs[Keys.POST_WORKOUT_PROTEIN_40G_CHECKED] ?: false) else false,
            supplementPreference = SupplementPreference.fromId(prefs[Keys.SUPPLEMENT_PREFERENCE]),
            creatine5gChecked = if (isFreshToday) (prefs[Keys.CREATINE_5G_CHECKED] ?: false) else false,
            consumedProteinGrams = if (isFreshToday) (prefs[Keys.CONSUMED_PROTEIN_GRAMS] ?: 0).coerceIn(0, 400) else 0,
            breakfastProteinGrams = if (isFreshToday) (prefs[Keys.BREAKFAST_PROTEIN_GRAMS] ?: 0).coerceIn(0, 150) else 0,
            lunchProteinGrams = if (isFreshToday) (prefs[Keys.LUNCH_PROTEIN_GRAMS] ?: 0).coerceIn(0, 150) else 0,
            snackProteinGrams = if (isFreshToday) (prefs[Keys.SNACK_PROTEIN_GRAMS] ?: 0).coerceIn(0, 150) else 0,
            dinnerProteinGrams = if (isFreshToday) (prefs[Keys.DINNER_PROTEIN_GRAMS] ?: 0).coerceIn(0, 150) else 0,
            extraFoodTableProteinGrams = if (isFreshToday) (prefs[Keys.EXTRA_FOOD_TABLE_PROTEIN_GRAMS] ?: 0).coerceIn(0, 500) else 0,
            consumedCaloriesKcal = if (isFreshToday) (prefs[Keys.CONSUMED_CALORIES_KCAL] ?: 0).coerceIn(0, 12000) else 0,
            loggedFoodItemCountsToday = if (isFreshToday) {
                prefs[Keys.FOOD_ITEM_COUNTS_TODAY]
                    ?.mapNotNull { raw ->
                        val split = raw.split("=")
                        val count = split.getOrNull(1)?.toIntOrNull()
                        if (split.size == 2 && split[0].isNotBlank() && count != null && count > 0) {
                            split[0] to count.coerceIn(1, 99)
                        } else null
                    }
                    ?.toMap()
                    .orEmpty()
            } else {
                emptyMap()
            },
            waterMilliliters = if (isFreshToday) (prefs[Keys.WATER_MILLILITERS] ?: 0).coerceIn(0, 6000) else 0,
            voiceCoachEnabled = prefs[Keys.VOICE_COACH_ENABLED] ?: true,
            steps10kChecked = if (isFreshToday) (prefs[Keys.STEPS_10K_CHECKED] ?: false) else false,
            zeroLiquidSugarChecked = if (isFreshToday) (prefs[Keys.ZERO_LIQUID_SUGAR_CHECKED] ?: false) else false,
            zeroCandySweetsChecked = if (isFreshToday) (prefs[Keys.ZERO_CANDY_SWEETS_CHECKED] ?: false) else false,
            zeroFriedJunkChecked = if (isFreshToday) (prefs[Keys.ZERO_FRIED_JUNK_CHECKED] ?: false) else false,
            kitchenClosedBy8pmChecked = if (isFreshToday) (prefs[Keys.KITCHEN_CLOSED_8PM_CHECKED] ?: false) else false,
            cravingsDefeatedToday = if (isFreshToday) {
                (prefs[Keys.CRAVINGS_DEFEATED_TODAY] ?: prefs[Keys.CRAVING_SHIELD_COUNT] ?: 0).coerceIn(0, 99)
            } else {
                0
            },
            persistedCompletedSetKeys = prefs[Keys.COMPLETED_SET_KEYS] ?: emptySet(),
            lastSundayWeightKg = prefs[Keys.LAST_SUNDAY_WEIGHT_KG] ?: bodyweight,
            lastSundayWaistCm = prefs[Keys.LAST_SUNDAY_WAIST_CM] ?: 89.8f,
            completedWorkoutsCount = (prefs[Keys.COMPLETED_WORKOUTS_COUNT] ?: 0).coerceAtLeast(0),
            weekRotationOverride = (prefs[Keys.WEEK_ROTATION_OVERRIDE] ?: -1).takeIf { it in 1..4 },
            morningReminderEnabled = prefs[Keys.MORNING_REM_ENABLED] ?: false,
            morningReminderHour = (prefs[Keys.MORNING_REM_HOUR] ?: 8).coerceIn(0, 23),
            morningReminderMinute = (prefs[Keys.MORNING_REM_MIN] ?: 0).coerceIn(0, 59),
            workoutReminderEnabled = prefs[Keys.WORKOUT_REM_ENABLED] ?: true,
            workoutReminderHour = (prefs[Keys.WORKOUT_REM_HOUR] ?: 17).coerceIn(0, 23),
            workoutReminderMinute = (prefs[Keys.WORKOUT_REM_MIN] ?: 30).coerceIn(0, 59),
            eveningReminderEnabled = prefs[Keys.EVENING_REM_ENABLED] ?: false,
            eveningReminderHour = (prefs[Keys.EVENING_REM_HOUR] ?: 20).coerceIn(0, 23),
            eveningReminderMinute = (prefs[Keys.EVENING_REM_MIN] ?: 30).coerceIn(0, 59),
            loudAlarmModeEnabled = prefs[Keys.LOUD_ALARM_MODE_ENABLED] ?: true,
            persistentAlarmNagEnabled = prefs[Keys.PERSISTENT_ALARM_NAG_ENABLED] ?: true,
            use24HourClock = prefs[Keys.USE_24_HOUR_CLOCK] ?: false,
            alarmSnoozeMinutes = (prefs[Keys.ALARM_SNOOZE_MINUTES] ?: 10).coerceIn(5, 30),
            customAlarmToneUri = prefs[Keys.CUSTOM_ALARM_TONE_URI].orEmpty(),
            customAlarmToneTitle = prefs[Keys.CUSTOM_ALARM_TONE_TITLE]?.ifBlank { "Default Alarm Sound" } ?: "Default Alarm Sound",
            alarmSoundSource = AlarmSoundSource.fromId(prefs[Keys.ALARM_SOUND_SOURCE]),
            coachPersona = CoachPersona.fromId(prefs[Keys.COACH_PERSONA_ID]),
            coachVoiceGender = CoachVoiceGender.fromId(prefs[Keys.COACH_VOICE_GENDER]),
            appLanguageCode = prefs[Keys.APP_LANGUAGE_CODE] ?: "en",
            appThemeMode = AppThemeMode.fromId(prefs[Keys.APP_THEME_MODE]),
            useMetricUnits = prefs[Keys.USE_METRIC_UNITS] ?: true,
            keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            measurementsKnown = prefs[Keys.MEASUREMENTS_KNOWN] ?: true,
            exercisesPerDay = (prefs[Keys.EXERCISES_PER_DAY] ?: 5).let { if (it in listOf(3, 5, 6)) it else 5 },
            workoutIntensity = prefs[Keys.WORKOUT_INTENSITY_MODE]?.let { WorkoutIntensityMode.fromId(it) }
                ?: WorkoutIntensityMode.fromExercisesCount(
                    (prefs[Keys.EXERCISES_PER_DAY] ?: 5).let { if (it in listOf(3, 5, 6)) it else 5 }
                ),
            restDurationSeconds = (prefs[Keys.REST_DURATION_SECONDS] ?: 90).coerceIn(30, 180),
            includeWarmupAndStretch = prefs[Keys.INCLUDE_WARMUP_STRETCH] ?: true,
            autoPlayWorkoutMusic = prefs[Keys.AUTO_PLAY_WORKOUT_MUSIC] ?: false,
            audioCoachMode = prefs[Keys.AUDIO_COACH_MODE]?.let { WorkoutAudioCoachMode.fromId(it) }
                ?: run {
                    val voiceOn = prefs[Keys.VOICE_COACH_ENABLED] ?: true
                    val musicOn = prefs[Keys.AUTO_PLAY_WORKOUT_MUSIC] ?: false
                    when {
                        musicOn && voiceOn -> WorkoutAudioCoachMode.BOTH_ACTIVE
                        musicOn && !voiceOn -> WorkoutAudioCoachMode.MUSIC_ONLY
                        !musicOn && voiceOn -> WorkoutAudioCoachMode.VOICE_ONLY
                        else -> WorkoutAudioCoachMode.MUTED
                    }
                },
            userFirstName = prefs[Keys.USER_FIRST_NAME]?.trim().orEmpty(),
            planStartDateIso = prefs[Keys.PLAN_START_DATE_ISO]?.trim().orEmpty(),
            workoutHistory = prefs[Keys.WORKOUT_HISTORY_RECORDS]
                ?.lineSequence()
                ?.mapNotNull { line -> line.takeIf { it.isNotBlank() }?.let(WorkoutHistoryRecord::decode) }
                ?.sortedByDescending { it.epochMs }
                ?.toList()
                .orEmpty(),
            challengeCompletedDays = prefs[Keys.CHALLENGE_COMPLETED_DAYS]
                ?.mapNotNull { entry ->
                    val split = entry.split(":")
                    if (split.size == 2) {
                        val dayNum = split[1].toIntOrNull()
                        if (dayNum != null) split[0] to dayNum else null
                    } else null
                }
                ?.groupBy({ it.first }, { it.second })
                ?.mapValues { (_, days) -> days.toSet() }
                .orEmpty(),
            muscleDifficultyOverrides = prefs[Keys.MUSCLE_DIFFICULTY_OVERRIDES]
                ?.mapNotNull { entry ->
                    val split = entry.split("=")
                    if (split.size == 2 && split[0].isNotBlank()) {
                        split[0] to ExperienceLevel.fromId(split[1])
                    } else null
                }
                ?.toMap()
                .orEmpty(),
            permanentExerciseSwaps = prefs[Keys.PERMANENT_EXERCISE_SWAPS]
                ?.mapNotNull { entry ->
                    val split = entry.split("=>")
                    if (split.size == 2 && split[0].isNotBlank() && split[1].isNotBlank()) {
                        split[0] to split[1]
                    } else null
                }
                ?.toMap()
                .orEmpty(),
            lastWorkoutFeedbackNote = prefs[Keys.LAST_WORKOUT_FEEDBACK_NOTE]?.takeIf { it.isNotBlank() },
            dailyReadiness = run {
                val savedDate = prefs[Keys.DAILY_READINESS_DATE_ISO].orEmpty()
                if (savedDate == todayIso) {
                    DailyReadinessState.fromId(prefs[Keys.DAILY_READINESS_STATE])
                } else {
                    DailyReadinessState.NORMAL
                }
            },
            exerciseLastLogs = prefs[Keys.EXERCISE_LAST_LOGS]
                ?.mapNotNull { ExerciseLastLog.decode(it) }
                ?.associateBy { it.normalizedKey }
                .orEmpty(),
            exercisePrRecords = prefs[Keys.EXERCISE_PR_RECORDS]
                ?.mapNotNull { ExercisePrRecord.decode(it) }
                ?.associateBy { it.normalizedKey }
                .orEmpty(),
            muscleMasteryStreaks = prefs[Keys.MUSCLE_MASTERY_STREAKS]
                ?.mapNotNull { entry ->
                    val split = entry.split("=")
                    val count = split.getOrNull(1)?.toIntOrNull()
                    if (split.size == 2 && split[0].isNotBlank() && count != null) {
                        split[0] to count.coerceIn(0, 10)
                    } else null
                }
                ?.toMap()
                .orEmpty(),
            alarmDismissMission = AlarmDismissMission.fromId(prefs[Keys.ALARM_DISMISS_MISSION]),
            savedGoToMeals = prefs[Keys.SAVED_GOTO_MEALS]
                ?.mapNotNull { SavedGoToMeal.decode(it) }
                ?.sortedBy { it.name.lowercase() }
                .orEmpty(),
            progressPhotos = prefs[Keys.PROGRESS_PHOTOS]
                ?.mapNotNull { ProgressPhotoEntry.decode(it) }
                ?.sortedBy { it.dateIso }
                .orEmpty(),
            lastStreakFreezeIso = prefs[Keys.LAST_STREAK_FREEZE_ISO]?.takeIf { it.isNotBlank() },
            streakFreezesUsedCount = (prefs[Keys.STREAK_FREEZES_USED_COUNT] ?: 0).coerceAtLeast(0),
            apexPlanTier = ApexPlanTier.fromId(prefs[Keys.APEX_PLAN_TIER]),
            dailyFreeEnergyUsed = if (isFreshToday) {
                (prefs[Keys.DAILY_FREE_ENERGY_USED] ?: 0).coerceIn(0, 99)
            } else {
                0
            },
            hasSeenOnboardingPaywall = prefs[Keys.HAS_SEEN_ONBOARDING_PAYWALL] ?: false,
            lastReviewPromptEpochMs = (prefs[Keys.LAST_REVIEW_PROMPT_EPOCH_MS] ?: 0L).coerceAtLeast(0L),
            reviewPromptCount = (prefs[Keys.REVIEW_PROMPT_COUNT] ?: 0).coerceAtLeast(0),
            bodyMeasurementLogs = prefs[Keys.BODY_MEASUREMENT_LOGS]
                ?.mapNotNull { com.example.domain.BodyMeasurementEntry.decode(it) }
                ?.sortedByDescending { it.dateIso + it.id }
                .orEmpty(),
            strengthCurvePoints = prefs[Keys.STRENGTH_CURVE_POINTS]
                ?.mapNotNull { com.example.domain.StrengthCurvePoint.decode(it) }
                ?.sortedBy { it.dateIso }
                .orEmpty()
        )
    }

    suspend fun updateWeeklyFrequency(frequency: WeeklyFrequency) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.WEEKLY_FREQUENCY] = frequency.id
            val existing = prefs[Keys.REST_DAYS_ISO]
                ?.mapNotNull { it.toIntOrNull() }
                ?.filter { it in 1..7 }
                ?.toSet()
                .orEmpty()
            val targetRestCount = 7 - frequency.daysCount
            val nextRest = if (existing.size == targetRestCount) {
                existing
            } else {
                WeeklySchedulePlanner.defaultRestDaysFor(frequency)
            }
            prefs[Keys.REST_DAYS_ISO] = nextRest.map { it.toString() }.toSet()
        }
    }

    suspend fun toggleRestDayIso(dayIso: Int) {
        appContext.calibrationDataStore.edit { prefs ->
            val currentFreq = prefs[Keys.WEEKLY_FREQUENCY]?.let { WeeklyFrequency.fromId(it) }
                ?: WeeklyFrequency.FIVE_DAYS
            val currentRest = prefs[Keys.REST_DAYS_ISO]
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet()
                .orEmpty()
            val updatedRest = WeeklySchedulePlanner.toggleRestDay(currentRest, dayIso, currentFreq)
            val newFreq = WeeklySchedulePlanner.frequencyForRestDays(updatedRest)
            prefs[Keys.REST_DAYS_ISO] = updatedRest.map { it.toString() }.toSet()
            prefs[Keys.WEEKLY_FREQUENCY] = newFreq.id
            val activeIdx = prefs[Keys.ACTIVE_COMBAT_DAY] ?: 0
            if (activeIdx >= newFreq.daysCount) {
                prefs[Keys.ACTIVE_COMBAT_DAY] = 0
            }
        }
    }

    suspend fun updateBiologicalSex(sex: BiologicalSex) {
        appContext.calibrationDataStore.edit { prefs ->
            val previousSex = BiologicalSex.fromId(prefs[Keys.BIOLOGICAL_SEX])
            prefs[Keys.BIOLOGICAL_SEX] = sex.id
            prefs[Keys.CURRENT_BF_BRACKET] = CurrentBfBracket.defaultForSex(sex).id
            prefs[Keys.GOAL_BF_BRACKET] = GoalBfBracket.defaultForSex(sex).id

            if (previousSex != sex) {
                val currentWeight = prefs[Keys.BODYWEIGHT_KG]
                if (sex == BiologicalSex.FEMALE && (currentWeight == null || currentWeight > 78f)) {
                    prefs[Keys.BODYWEIGHT_KG] = 64.0f
                    prefs[Keys.HEIGHT_CM] = 165.0f
                } else if (sex == BiologicalSex.MALE && (currentWeight == null || currentWeight < 70f)) {
                    prefs[Keys.BODYWEIGHT_KG] = 84.0f
                    prefs[Keys.HEIGHT_CM] = 178.0f
                }
            }
        }
    }

    suspend fun updateAgeTier(ageTier: AgeTier) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.AGE_TIER] = ageTier.id
            prefs[Keys.AGE_YEARS] = ageTier.representativeAge
        }
    }

    suspend fun updateAge(age: Int) {
        val safeAge = age.coerceIn(16, 80)
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.AGE_YEARS] = safeAge
            prefs[Keys.AGE_TIER] = AgeTier.fromAge(safeAge).id
        }
    }

    suspend fun updateExperienceLevel(experience: ExperienceLevel) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.EXPERIENCE_LEVEL] = experience.id
        }
    }

    suspend fun updateCurrentBracket(bracket: CurrentBfBracket) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.CURRENT_BF_BRACKET] = bracket.id
        }
    }

    suspend fun updateGoalBracket(bracket: GoalBfBracket) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.GOAL_BF_BRACKET] = bracket.id
        }
    }

    suspend fun updateBiometrics(weightKg: Float, heightCm: Float, age: Int) {
        val safeAge = age.coerceIn(16, 90)
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.BODYWEIGHT_KG] = weightKg.coerceIn(40f, 220f)
            prefs[Keys.HEIGHT_CM] = heightCm.coerceIn(130f, 230f)
            prefs[Keys.AGE_YEARS] = safeAge
            prefs[Keys.AGE_TIER] = AgeTier.fromAge(safeAge).id
        }
    }

    suspend fun toggleWeakpoint(weakpointId: String) {
        appContext.calibrationDataStore.edit { prefs ->
            val current = prefs[Keys.PRIORITY_WEAKPOINTS]
                ?: StructuralWeakpoint.entries.map { it.id }.toSet()
            val updated = if (weakpointId in current && current.size > 1) {
                current - weakpointId
            } else {
                current + weakpointId
            }
            prefs[Keys.PRIORITY_WEAKPOINTS] = updated
        }
    }

    suspend fun updateActiveCombatDay(dayIndex: Int) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_COMBAT_DAY] = dayIndex.coerceIn(0, 5)
        }
    }

    suspend fun setAlarmsArmed(armed: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.ALARMS_ARMED_V2] = armed
        }
    }

    suspend fun updateTrainingEnvironment(environment: TrainingEnvironment) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.TRAINING_ENVIRONMENT] = environment.id
            prefs.remove(Keys.TEMP_ENV_OVERRIDE_MODE)
            prefs.remove(Keys.TEMP_ENV_OVERRIDE_DATE_ISO)
        }
    }

    suspend fun setTemporaryTodayEnvironmentOverride(
        overrideEnvironment: TrainingEnvironment?,
        dateIsoOverride: String? = null
    ) {
        val targetDateIso = dateIsoOverride ?: currentTodayIso()
        appContext.calibrationDataStore.edit { prefs ->
            val permEnv = TrainingEnvironment.fromId(prefs[Keys.TRAINING_ENVIRONMENT])
            if (overrideEnvironment == null || overrideEnvironment == permEnv) {
                prefs.remove(Keys.TEMP_ENV_OVERRIDE_MODE)
                prefs.remove(Keys.TEMP_ENV_OVERRIDE_DATE_ISO)
            } else {
                prefs[Keys.TEMP_ENV_OVERRIDE_MODE] = overrideEnvironment.id
                prefs[Keys.TEMP_ENV_OVERRIDE_DATE_ISO] = targetDateIso
            }
        }
    }

    private fun currentTodayIso(): String = todayDateProvider()

    private fun updateSupplementSet(
        prefs: MutablePreferences,
        id: String,
        checked: Boolean
    ) {
        val existing = prefs[Keys.SUPPLEMENT_CHECKED_IDS] ?: emptySet()
        prefs[Keys.SUPPLEMENT_CHECKED_IDS] = if (checked) existing + id else existing - id
    }

    suspend fun setPreWaterElectrolyteChecked(checked: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.PRE_WATER_ELECTROLYTE_CHECKED] = checked
            updateSupplementSet(prefs, "pre_water_electrolyte", checked)
        }
    }

    suspend fun setPreProteinCarbChecked(checked: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.PRE_PROTEIN_CARB_CHECKED] = checked
            updateSupplementSet(prefs, "pre_protein_carb", checked)
        }
    }

    suspend fun setPreEquipmentScoutedChecked(checked: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.PRE_EQUIPMENT_SCOUTED_CHECKED] = checked
            updateSupplementSet(prefs, "pre_equipment_scouted", checked)
        }
    }

    suspend fun setPostWorkoutProtein40gChecked(checked: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.POST_WORKOUT_PROTEIN_40G_CHECKED] = checked
            updateSupplementSet(prefs, "post_workout_protein_40g", checked)
        }
    }

    suspend fun updateConsumedProteinGrams(grams: Int) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.CONSUMED_PROTEIN_GRAMS] = grams.coerceIn(0, 400)
        }
    }

    suspend fun setSteps10kChecked(checked: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.STEPS_10K_CHECKED] = checked
        }
    }

    suspend fun setZeroLiquidSugarChecked(checked: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.ZERO_LIQUID_SUGAR_CHECKED] = checked
        }
    }

    suspend fun setKitchenClosedBy8pmChecked(checked: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.KITCHEN_CLOSED_8PM_CHECKED] = checked
        }
    }

    suspend fun saveSundayAuditSnapshot(
        weightKg: Float,
        waistCm: Float,
        syncBodyweight: Boolean = true
    ) {
        appContext.calibrationDataStore.edit { prefs ->
            val safeWeight = weightKg.coerceIn(40f, 220f)
            prefs[Keys.LAST_SUNDAY_WEIGHT_KG] = safeWeight
            prefs[Keys.LAST_SUNDAY_WAIST_CM] = waistCm.coerceIn(50f, 180f)
            if (syncBodyweight) {
                prefs[Keys.BODYWEIGHT_KG] = safeWeight
                prefs[Keys.MEASUREMENTS_KNOWN] = true
            }
        }
    }

    suspend fun setExerciseSetCompletedInDataStore(setKey: String, isCompleted: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_SET_KEYS] ?: emptySet()
            prefs[Keys.COMPLETED_SET_KEYS] = if (isCompleted) {
                current + setKey
            } else {
                current - setKey
            }
        }
    }

    suspend fun clearDaySetsInDataStore(dayIdPrefix: String) {
        appContext.calibrationDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_SET_KEYS] ?: emptySet()
            prefs[Keys.COMPLETED_SET_KEYS] = current.filterNot { it.startsWith(dayIdPrefix) }.toSet()
        }
    }

    suspend fun persistPickedPhoto(slotNumber: Int, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(appContext.filesDir, "specimen_slots").apply { mkdirs() }
            val destFile = File(dir, "slot_${slotNumber}_${System.currentTimeMillis()}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            val savedPath = destFile.absolutePath
            appContext.calibrationDataStore.edit { prefs ->
                if (slotNumber == 1) {
                    prefs[Keys.SPECIMEN_PHOTO_PATH] = savedPath
                } else {
                    prefs[Keys.BENCHMARK_PHOTO_PATH] = savedPath
                }
            }
            savedPath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun clearPickedPhoto(slotNumber: Int) {
        appContext.calibrationDataStore.edit { prefs ->
            if (slotNumber == 1) {
                prefs.remove(Keys.SPECIMEN_PHOTO_PATH)
            } else {
                prefs.remove(Keys.BENCHMARK_PHOTO_PATH)
            }
        }
    }

    suspend fun updateSelectedShapeCardIds(startCardId: String?, goalCardId: String?) {
        appContext.calibrationDataStore.edit { prefs ->
            if (startCardId != null) prefs[Keys.STARTING_SHAPE_CARD_ID] = startCardId
            if (goalCardId != null) prefs[Keys.GOAL_CARD_ID] = goalCardId
        }
    }

    suspend fun updateSupplementPreference(preference: SupplementPreference) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.SUPPLEMENT_PREFERENCE] = preference.id
        }
    }

    suspend fun setCreatine5gChecked(checked: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.CREATINE_5G_CHECKED] = checked
            updateSupplementSet(prefs, "creatine_5g", checked)
        }
    }

    suspend fun setZeroCandySweetsChecked(checked: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.ZERO_CANDY_SWEETS_CHECKED] = checked
        }
    }

    suspend fun setZeroFriedJunkChecked(checked: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.ZERO_FRIED_JUNK_CHECKED] = checked
        }
    }

    suspend fun incrementCravingsDefeated() {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            val current = prefs[Keys.CRAVINGS_DEFEATED_TODAY] ?: prefs[Keys.CRAVING_SHIELD_COUNT] ?: 0
            val next = (current + 1).coerceIn(0, 99)
            prefs[Keys.CRAVINGS_DEFEATED_TODAY] = next
            prefs[Keys.CRAVING_SHIELD_COUNT] = next
        }
    }

    suspend fun addFoodTableProtein(grams: Int): Int {
        var updatedTotal = 0
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            val extra = ((prefs[Keys.EXTRA_FOOD_TABLE_PROTEIN_GRAMS] ?: 0) + grams).coerceIn(0, 500)
            prefs[Keys.EXTRA_FOOD_TABLE_PROTEIN_GRAMS] = extra
            val b = prefs[Keys.BREAKFAST_PROTEIN_GRAMS] ?: 0
            val l = prefs[Keys.LUNCH_PROTEIN_GRAMS] ?: 0
            val s = prefs[Keys.SNACK_PROTEIN_GRAMS] ?: 0
            val d = prefs[Keys.DINNER_PROTEIN_GRAMS] ?: 0
            updatedTotal = (b + l + s + d + extra).coerceIn(0, 600)
            prefs[Keys.CONSUMED_PROTEIN_GRAMS] = updatedTotal
        }
        return updatedTotal
    }

    suspend fun recordFoodIntakeDelta(
        foodId: String,
        proteinDelta: Int,
        caloriesDelta: Int,
        itemCountDelta: Int = 1
    ): Pair<Int, Int> {
        var updatedProtein = 0
        var updatedCalories = 0
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            val extra = ((prefs[Keys.EXTRA_FOOD_TABLE_PROTEIN_GRAMS] ?: 0) + proteinDelta).coerceIn(0, 500)
            prefs[Keys.EXTRA_FOOD_TABLE_PROTEIN_GRAMS] = extra
            val b = prefs[Keys.BREAKFAST_PROTEIN_GRAMS] ?: 0
            val l = prefs[Keys.LUNCH_PROTEIN_GRAMS] ?: 0
            val s = prefs[Keys.SNACK_PROTEIN_GRAMS] ?: 0
            val d = prefs[Keys.DINNER_PROTEIN_GRAMS] ?: 0
            updatedProtein = (b + l + s + d + extra).coerceIn(0, 600)
            prefs[Keys.CONSUMED_PROTEIN_GRAMS] = updatedProtein

            updatedCalories = ((prefs[Keys.CONSUMED_CALORIES_KCAL] ?: 0) + caloriesDelta).coerceIn(0, 12000)
            prefs[Keys.CONSUMED_CALORIES_KCAL] = updatedCalories

            val cleanFoodId = foodId.trim()
            if (cleanFoodId.isNotEmpty() && itemCountDelta != 0) {
                val existingSet = prefs[Keys.FOOD_ITEM_COUNTS_TODAY] ?: emptySet()
                val existingMap = existingSet.mapNotNull { raw ->
                    val split = raw.split("=")
                    val cnt = split.getOrNull(1)?.toIntOrNull()
                    if (split.size == 2 && split[0].isNotBlank() && cnt != null) split[0] to cnt else null
                }.toMap().toMutableMap()
                val nextCount = ((existingMap[cleanFoodId] ?: 0) + itemCountDelta).coerceIn(0, 99)
                if (nextCount <= 0) {
                    existingMap.remove(cleanFoodId)
                } else {
                    existingMap[cleanFoodId] = nextCount
                }
                prefs[Keys.FOOD_ITEM_COUNTS_TODAY] = existingMap.entries
                    .map { "${it.key}=${it.value}" }
                    .toSet()
            }
        }
        return updatedProtein to updatedCalories
    }

    suspend fun logMealProtein(mealTag: String, grams: Int): Int {
        var updatedTotal = 0
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            val normalizedSlot = mealTag.trim().lowercase()
            val existingSlots = prefs[Keys.LOGGED_MEAL_SLOTS] ?: emptySet()
            var slotActive = false
            when (normalizedSlot) {
                "breakfast" -> {
                    val prev = prefs[Keys.BREAKFAST_PROTEIN_GRAMS] ?: 0
                    val nextVal = if (prev > 0) 0 else grams
                    prefs[Keys.BREAKFAST_PROTEIN_GRAMS] = nextVal
                    slotActive = nextVal > 0
                }
                "lunch" -> {
                    val prev = prefs[Keys.LUNCH_PROTEIN_GRAMS] ?: 0
                    val nextVal = if (prev > 0) 0 else grams
                    prefs[Keys.LUNCH_PROTEIN_GRAMS] = nextVal
                    slotActive = nextVal > 0
                }
                "snack" -> {
                    val prev = prefs[Keys.SNACK_PROTEIN_GRAMS] ?: 0
                    val nextVal = if (prev > 0) 0 else grams
                    prefs[Keys.SNACK_PROTEIN_GRAMS] = nextVal
                    slotActive = nextVal > 0
                }
                "dinner" -> {
                    val prev = prefs[Keys.DINNER_PROTEIN_GRAMS] ?: 0
                    val nextVal = if (prev > 0) 0 else grams
                    prefs[Keys.DINNER_PROTEIN_GRAMS] = nextVal
                    slotActive = nextVal > 0
                }
            }
            if (normalizedSlot in setOf("breakfast", "lunch", "snack", "dinner")) {
                prefs[Keys.LOGGED_MEAL_SLOTS] = if (slotActive) {
                    existingSlots + normalizedSlot
                } else {
                    existingSlots - normalizedSlot
                }
            }
            val b = prefs[Keys.BREAKFAST_PROTEIN_GRAMS] ?: 0
            val l = prefs[Keys.LUNCH_PROTEIN_GRAMS] ?: 0
            val s = prefs[Keys.SNACK_PROTEIN_GRAMS] ?: 0
            val d = prefs[Keys.DINNER_PROTEIN_GRAMS] ?: 0
            val extra = prefs[Keys.EXTRA_FOOD_TABLE_PROTEIN_GRAMS] ?: 0
            updatedTotal = (b + l + s + d + extra).coerceIn(0, 400)
            prefs[Keys.CONSUMED_PROTEIN_GRAMS] = updatedTotal
        }
        return updatedTotal
    }

    suspend fun addWaterMilliliters(additionalMl: Int) {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            val current = prefs[Keys.WATER_MILLILITERS] ?: 0
            prefs[Keys.WATER_MILLILITERS] = (current + additionalMl).coerceIn(0, 6000)
        }
    }

    suspend fun resetWaterMilliliters() {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.WATER_MILLILITERS] = 0
        }
    }

    suspend fun resetDailyNutrition() {
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            prefs[Keys.CONSUMED_PROTEIN_GRAMS] = 0
            prefs[Keys.BREAKFAST_PROTEIN_GRAMS] = 0
            prefs[Keys.LUNCH_PROTEIN_GRAMS] = 0
            prefs[Keys.SNACK_PROTEIN_GRAMS] = 0
            prefs[Keys.DINNER_PROTEIN_GRAMS] = 0
            prefs[Keys.EXTRA_FOOD_TABLE_PROTEIN_GRAMS] = 0
            prefs[Keys.CONSUMED_CALORIES_KCAL] = 0
            prefs[Keys.FOOD_ITEM_COUNTS_TODAY] = emptySet()
            prefs[Keys.LOGGED_MEAL_SLOTS] = emptySet()
            prefs[Keys.WATER_MILLILITERS] = 0
            prefs[Keys.CREATINE_5G_CHECKED] = false
            updateSupplementSet(prefs, "creatine_5g", false)
        }
    }

    suspend fun setVoiceCoachEnabled(enabled: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.VOICE_COACH_ENABLED] = enabled
            val currentMode = prefs[Keys.AUDIO_COACH_MODE]?.let { WorkoutAudioCoachMode.fromId(it) }
                ?: WorkoutAudioCoachMode.VOICE_ONLY
            val nextMode = when {
                enabled && currentMode.musicEnabled -> WorkoutAudioCoachMode.BOTH_ACTIVE
                enabled && !currentMode.musicEnabled -> WorkoutAudioCoachMode.VOICE_ONLY
                !enabled && currentMode.musicEnabled -> WorkoutAudioCoachMode.MUSIC_ONLY
                else -> WorkoutAudioCoachMode.MUTED
            }
            prefs[Keys.AUDIO_COACH_MODE] = nextMode.id
        }
    }

    suspend fun incrementCompletedWorkoutsCount() {
        appContext.calibrationDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_WORKOUTS_COUNT] ?: 0
            prefs[Keys.COMPLETED_WORKOUTS_COUNT] = (current + 1).coerceIn(0, 9999)
            prefs.remove(Keys.WEEK_ROTATION_OVERRIDE)
        }
    }

    suspend fun setWeekRotationOverride(weekOrNull: Int?) {
        appContext.calibrationDataStore.edit { prefs ->
            if (weekOrNull == null || weekOrNull !in 1..4) {
                prefs.remove(Keys.WEEK_ROTATION_OVERRIDE)
            } else {
                prefs[Keys.WEEK_ROTATION_OVERRIDE] = weekOrNull
            }
        }
    }

    suspend fun updateReminderSchedule(
        checkpointId: Int,
        hourOfDay: Int,
        minute: Int,
        enabled: Boolean
    ) {
        val safeH = ((hourOfDay % 24) + 24) % 24
        val safeM = ((minute % 60) + 60) % 60
        appContext.calibrationDataStore.edit { prefs ->
            when (checkpointId) {
                1001 -> {
                    prefs[Keys.MORNING_REM_HOUR] = safeH
                    prefs[Keys.MORNING_REM_MIN] = safeM
                    prefs[Keys.MORNING_REM_ENABLED] = enabled
                }
                1003 -> {
                    prefs[Keys.WORKOUT_REM_HOUR] = safeH
                    prefs[Keys.WORKOUT_REM_MIN] = safeM
                    prefs[Keys.WORKOUT_REM_ENABLED] = enabled
                }
                1004 -> {
                    prefs[Keys.EVENING_REM_HOUR] = safeH
                    prefs[Keys.EVENING_REM_MIN] = safeM
                    prefs[Keys.EVENING_REM_ENABLED] = enabled
                }
            }
        }
    }

    suspend fun setLoudAlarmMode(enabled: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.LOUD_ALARM_MODE_ENABLED] = enabled
        }
    }

    suspend fun setPersistentAlarmNagEnabled(enabled: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.PERSISTENT_ALARM_NAG_ENABLED] = enabled
        }
    }

    suspend fun setUse24HourClock(use24Hour: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.USE_24_HOUR_CLOCK] = use24Hour
        }
    }

    suspend fun setAlarmSnoozeMinutes(minutes: Int) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.ALARM_SNOOZE_MINUTES] = minutes.coerceIn(5, 30)
        }
    }

    suspend fun setCustomAlarmTone(uriString: String, title: String) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_ALARM_TONE_URI] = uriString.trim()
            prefs[Keys.CUSTOM_ALARM_TONE_TITLE] = title.trim().ifBlank { "Default Alarm Sound" }
        }
    }

    suspend fun setAlarmSoundSource(source: AlarmSoundSource) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.ALARM_SOUND_SOURCE] = source.id
        }
    }

    suspend fun setCoachPersona(persona: CoachPersona) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.COACH_PERSONA_ID] = persona.id
        }
    }

    suspend fun setCoachVoiceGender(gender: CoachVoiceGender) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.COACH_VOICE_GENDER] = gender.id
        }
    }

    suspend fun updateAppLanguageCode(code: String) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE_CODE] = code
        }
    }

    suspend fun updateAppThemeMode(mode: AppThemeMode) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.APP_THEME_MODE] = mode.id
        }
    }

    suspend fun setMeasurementsKnown(known: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.MEASUREMENTS_KNOWN] = known
        }
    }

    suspend fun updateExercisesPerDay(count: Int) {
        val safeCount = when {
            count <= 3 -> 3
            count >= 6 -> 6
            else -> 5
        }
        val syncedMode = WorkoutIntensityMode.fromExercisesCount(safeCount)
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.EXERCISES_PER_DAY] = safeCount
            prefs[Keys.WORKOUT_INTENSITY_MODE] = syncedMode.id
        }
    }

    suspend fun updateWorkoutIntensity(mode: WorkoutIntensityMode) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.WORKOUT_INTENSITY_MODE] = mode.id
            prefs[Keys.EXERCISES_PER_DAY] = mode.exercisesCount
            prefs[Keys.REST_DURATION_SECONDS] = mode.restSecondsDefault
        }
    }

    suspend fun setAutoPlayWorkoutMusic(enabled: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.AUTO_PLAY_WORKOUT_MUSIC] = enabled
            val currentMode = prefs[Keys.AUDIO_COACH_MODE]?.let { WorkoutAudioCoachMode.fromId(it) }
                ?: WorkoutAudioCoachMode.VOICE_ONLY
            val nextMode = when {
                enabled && currentMode.voiceEnabled -> WorkoutAudioCoachMode.BOTH_ACTIVE
                enabled && !currentMode.voiceEnabled -> WorkoutAudioCoachMode.MUSIC_ONLY
                !enabled && currentMode.voiceEnabled -> WorkoutAudioCoachMode.VOICE_ONLY
                else -> WorkoutAudioCoachMode.MUTED
            }
            prefs[Keys.AUDIO_COACH_MODE] = nextMode.id
        }
    }

    suspend fun updateAudioCoachMode(mode: WorkoutAudioCoachMode) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.AUDIO_COACH_MODE] = mode.id
            prefs[Keys.VOICE_COACH_ENABLED] = mode.voiceEnabled
            prefs[Keys.AUTO_PLAY_WORKOUT_MUSIC] = mode.musicEnabled
        }
    }

    suspend fun updateRestDurationSeconds(seconds: Int) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.REST_DURATION_SECONDS] = seconds.coerceIn(30, 180)
        }
    }

    suspend fun setIncludeWarmupAndStretch(included: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.INCLUDE_WARMUP_STRETCH] = included
        }
    }

    suspend fun setUseMetricUnits(metric: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.USE_METRIC_UNITS] = metric
        }
    }

    suspend fun setKeepScreenAwake(awake: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.KEEP_SCREEN_AWAKE] = awake
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_ENABLED] = enabled
        }
    }

    suspend fun updateUserFirstName(name: String) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.USER_FIRST_NAME] = name.trim().take(28)
        }
    }

    suspend fun updatePlanStartDate(
        startDateIso: String,
        ensureTrainingDayIso: Int? = null
    ) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.PLAN_START_DATE_ISO] = startDateIso.trim()
            prefs[Keys.ACTIVE_COMBAT_DAY] = 0
            if (ensureTrainingDayIso != null && ensureTrainingDayIso in 1..7) {
                val currentFreq = prefs[Keys.WEEKLY_FREQUENCY]?.let { WeeklyFrequency.fromId(it) }
                    ?: WeeklyFrequency.FIVE_DAYS
                val currentRest = prefs[Keys.REST_DAYS_ISO]
                    ?.mapNotNull { it.toIntOrNull() }
                    ?.toSet()
                    .orEmpty()
                val updatedRest = WeeklySchedulePlanner.ensureDayIsTrainingDay(
                    currentRestDays = currentRest,
                    dayIso = ensureTrainingDayIso,
                    fallbackFrequency = currentFreq
                )
                val newFreq = WeeklySchedulePlanner.frequencyForRestDays(updatedRest)
                prefs[Keys.REST_DAYS_ISO] = updatedRest.map { it.toString() }.toSet()
                prefs[Keys.WEEKLY_FREQUENCY] = newFreq.id
            }
        }
    }

    suspend fun appendWorkoutHistoryRecord(record: WorkoutHistoryRecord) {
        appContext.calibrationDataStore.edit { prefs ->
            val existing = prefs[Keys.WORKOUT_HISTORY_RECORDS]
                ?.lineSequence()
                ?.mapNotNull { line -> line.takeIf { it.isNotBlank() }?.let(WorkoutHistoryRecord::decode) }
                ?.toList()
                .orEmpty()
            val updated = (listOf(record) + existing.filterNot { it.id == record.id })
                .sortedByDescending { it.epochMs }
                .take(80)
            prefs[Keys.WORKOUT_HISTORY_RECORDS] = updated.joinToString("\n") { it.encode() }
        }
    }

    suspend fun markChallengeDayCompleted(challengeId: String, dayNumber: Int) {
        if (challengeId.isBlank() || dayNumber < 1) return
        appContext.calibrationDataStore.edit { prefs ->
            val current = prefs[Keys.CHALLENGE_COMPLETED_DAYS] ?: emptySet()
            prefs[Keys.CHALLENGE_COMPLETED_DAYS] = current + "$challengeId:$dayNumber"
        }
    }

    suspend fun updateMuscleDifficultyOverride(
        muscleGroupId: String,
        level: ExperienceLevel,
        feedbackNote: String
    ) {
        if (muscleGroupId.isBlank()) return
        appContext.calibrationDataStore.edit { prefs ->
            val existing = prefs[Keys.MUSCLE_DIFFICULTY_OVERRIDES]
                ?.filterNot { it.startsWith("$muscleGroupId=") }
                ?.toSet()
                .orEmpty()
            prefs[Keys.MUSCLE_DIFFICULTY_OVERRIDES] = existing + "$muscleGroupId=${level.id}"
            prefs[Keys.LAST_WORKOUT_FEEDBACK_NOTE] = feedbackNote.take(160)
        }
    }

    suspend fun savePermanentExerciseSwap(originalKey: String, replacementName: String) {
        val normKey = originalKey.trim().lowercase().replace(Regex("\\s+"), " ")
        val cleanReplacement = replacementName.trim()
        if (normKey.isBlank() || cleanReplacement.isBlank()) return
        appContext.calibrationDataStore.edit { prefs ->
            val existing = prefs[Keys.PERMANENT_EXERCISE_SWAPS]
                ?.filterNot { it.startsWith("$normKey=>") }
                ?.toSet()
                .orEmpty()
            prefs[Keys.PERMANENT_EXERCISE_SWAPS] = existing + "$normKey=>$cleanReplacement"
        }
    }

    suspend fun clearPermanentExerciseSwaps() {
        appContext.calibrationDataStore.edit { prefs ->
            prefs.remove(Keys.PERMANENT_EXERCISE_SWAPS)
        }
    }

    suspend fun updateDailyReadiness(readiness: DailyReadinessState) {
        val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.DAILY_READINESS_STATE] = readiness.id
            prefs[Keys.DAILY_READINESS_DATE_ISO] = todayIso
        }
    }

    suspend fun recordExerciseLastPerformance(log: ExerciseLastLog) {
        if (log.normalizedKey.isBlank() || log.repsOrSeconds <= 0) return
        appContext.calibrationDataStore.edit { prefs ->
            val existing = prefs[Keys.EXERCISE_LAST_LOGS]
                ?.filterNot { it.startsWith("${log.normalizedKey}|") }
                ?.take(220)
                ?.toSet()
                .orEmpty()
            prefs[Keys.EXERCISE_LAST_LOGS] = existing + log.encode()
        }
    }

    suspend fun recordExercisePrRecord(record: ExercisePrRecord) {
        if (record.normalizedKey.isBlank() || record.bestRepsOrSeconds <= 0) return
        appContext.calibrationDataStore.edit { prefs ->
            val existing = prefs[Keys.EXERCISE_PR_RECORDS]
                ?.filterNot { it.startsWith("${record.normalizedKey}|") }
                ?.take(220)
                ?.toSet()
                .orEmpty()
            prefs[Keys.EXERCISE_PR_RECORDS] = existing + record.encode()
        }
    }

    suspend fun updateMuscleMasteryAndOverride(
        muscleGroupId: String,
        level: ExperienceLevel,
        newStreakCount: Int,
        feedbackNote: String
    ) {
        if (muscleGroupId.isBlank()) return
        appContext.calibrationDataStore.edit { prefs ->
            val existingOverrides = prefs[Keys.MUSCLE_DIFFICULTY_OVERRIDES]
                ?.filterNot { it.startsWith("$muscleGroupId=") }
                ?.toSet()
                .orEmpty()
            prefs[Keys.MUSCLE_DIFFICULTY_OVERRIDES] = existingOverrides + "$muscleGroupId=${level.id}"

            val existingStreaks = prefs[Keys.MUSCLE_MASTERY_STREAKS]
                ?.filterNot { it.startsWith("$muscleGroupId=") }
                ?.toSet()
                .orEmpty()
            prefs[Keys.MUSCLE_MASTERY_STREAKS] = existingStreaks + "$muscleGroupId=${newStreakCount.coerceIn(0, 10)}"
            prefs[Keys.LAST_WORKOUT_FEEDBACK_NOTE] = feedbackNote.take(160)
        }
    }

    suspend fun updateAlarmDismissMission(mission: AlarmDismissMission) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.ALARM_DISMISS_MISSION] = mission.id
        }
    }

    suspend fun saveGoToMeal(meal: SavedGoToMeal) {
        appContext.calibrationDataStore.edit { prefs ->
            val existing = prefs[Keys.SAVED_GOTO_MEALS]
                ?.filterNot { it.startsWith("${meal.id}|") }
                .orEmpty()
                .toSet()
            prefs[Keys.SAVED_GOTO_MEALS] = existing + meal.encode()
        }
    }

    suspend fun deleteGoToMeal(mealId: String) {
        appContext.calibrationDataStore.edit { prefs ->
            val filtered = prefs[Keys.SAVED_GOTO_MEALS]
                ?.filterNot { it.startsWith("$mealId|") }
                .orEmpty()
                .toSet()
            prefs[Keys.SAVED_GOTO_MEALS] = filtered
        }
    }

    suspend fun addProgressPhotoFromUri(
        uri: Uri,
        weightKg: Float,
        label: String
    ): ProgressPhotoEntry? = withContext(Dispatchers.IO) {
        try {
            val photoDir = File(appContext.filesDir, "progress_photos").apply { mkdirs() }
            val photoId = "photo_${System.currentTimeMillis()}"
            val destFile = File(photoDir, "$photoId.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            val todayIso = currentTodayIso()
            val entry = ProgressPhotoEntry(
                id = photoId,
                dateIso = todayIso,
                filePath = destFile.absolutePath,
                weightKg = weightKg,
                label = label.ifBlank { todayIso }
            )
            appContext.calibrationDataStore.edit { prefs ->
                val existing = prefs[Keys.PROGRESS_PHOTOS].orEmpty()
                prefs[Keys.PROGRESS_PHOTOS] = existing + entry.encode()
            }
            entry
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteProgressPhoto(photoId: String) {
        var filePathToDelete: String? = null
        appContext.calibrationDataStore.edit { prefs ->
            val current = prefs[Keys.PROGRESS_PHOTOS].orEmpty()
            val target = current.mapNotNull { ProgressPhotoEntry.decode(it) }.firstOrNull { it.id == photoId }
            filePathToDelete = target?.filePath
            prefs[Keys.PROGRESS_PHOTOS] = current.filterNot { it.startsWith("$photoId|") }.toSet()
        }
        withContext(Dispatchers.IO) {
            runCatching { filePathToDelete?.let { File(it).delete() } }
        }
    }

    suspend fun activateWeeklyStreakFreeze(todayIso: String = currentTodayIso()) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.LAST_STREAK_FREEZE_ISO] = todayIso
            val used = (prefs[Keys.STREAK_FREEZES_USED_COUNT] ?: 0).coerceAtLeast(0)
            prefs[Keys.STREAK_FREEZES_USED_COUNT] = used + 1
        }
    }

    suspend fun updateApexPlanTier(tier: ApexPlanTier) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.APEX_PLAN_TIER] = tier.id
        }
    }

    suspend fun consumeDailyFreeEnergy(amount: Int = 1) {
        if (amount <= 0) return
        appContext.calibrationDataStore.edit { prefs ->
            ensureDailyMetricsCurrentInEdit(prefs)
            val current = (prefs[Keys.DAILY_FREE_ENERGY_USED] ?: 0).coerceIn(0, 99)
            prefs[Keys.DAILY_FREE_ENERGY_USED] = (current + amount).coerceIn(0, 99)
        }
    }

    suspend fun setHasSeenOnboardingPaywall(seen: Boolean) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEN_ONBOARDING_PAYWALL] = seen
        }
    }

    suspend fun recordReviewPromptDisplayed(nowEpochMs: Long = System.currentTimeMillis()) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.LAST_REVIEW_PROMPT_EPOCH_MS] = nowEpochMs
            val current = (prefs[Keys.REVIEW_PROMPT_COUNT] ?: 0).coerceAtLeast(0)
            prefs[Keys.REVIEW_PROMPT_COUNT] = current + 1
        }
    }

    suspend fun addBodyMeasurementEntry(entry: com.example.domain.BodyMeasurementEntry) {
        appContext.calibrationDataStore.edit { prefs ->
            val existing = prefs[Keys.BODY_MEASUREMENT_LOGS].orEmpty()
            prefs[Keys.BODY_MEASUREMENT_LOGS] = (existing + entry.encode()).take(60).toSet()
        }
    }

    suspend fun deleteBodyMeasurementEntry(entryId: String) {
        appContext.calibrationDataStore.edit { prefs ->
            val filtered = prefs[Keys.BODY_MEASUREMENT_LOGS]
                ?.filterNot { it.startsWith("$entryId|") }
                .orEmpty()
                .toSet()
            prefs[Keys.BODY_MEASUREMENT_LOGS] = filtered
        }
    }

    suspend fun recordStrengthCurvePoint(point: com.example.domain.StrengthCurvePoint) {
        appContext.calibrationDataStore.edit { prefs ->
            val existing = prefs[Keys.STRENGTH_CURVE_POINTS].orEmpty()
            val prefix = "${point.dateIso}|${point.exerciseKey}|"
            val existingSameDay = existing
                .firstOrNull { it.startsWith(prefix) }
                ?.let { com.example.domain.StrengthCurvePoint.decode(it) }
            // Keep the daily peak performance so lighter back-off / drop-sets never overwrite a heavier top set.
            if (existingSameDay != null && existingSameDay.estimated1RmKg > point.estimated1RmKg) {
                return@edit
            }
            val cleaned = existing.filterNot { it.startsWith(prefix) }.toSet()
            prefs[Keys.STRENGTH_CURVE_POINTS] = (cleaned + point.encode()).take(200).toSet()
        }
    }

    suspend fun resetAllProgressInDataStore() {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.COMPLETED_SET_KEYS] = emptySet()
            prefs[Keys.COMPLETED_WORKOUTS_COUNT] = 0
            prefs.remove(Keys.WEEK_ROTATION_OVERRIDE)
            prefs.remove(Keys.WORKOUT_HISTORY_RECORDS)
            prefs.remove(Keys.CHALLENGE_COMPLETED_DAYS)
            prefs.remove(Keys.MUSCLE_DIFFICULTY_OVERRIDES)
            prefs.remove(Keys.PERMANENT_EXERCISE_SWAPS)
            prefs.remove(Keys.LAST_WORKOUT_FEEDBACK_NOTE)
            prefs.remove(Keys.DAILY_READINESS_STATE)
            prefs.remove(Keys.DAILY_READINESS_DATE_ISO)
            prefs.remove(Keys.TEMP_ENV_OVERRIDE_MODE)
            prefs.remove(Keys.TEMP_ENV_OVERRIDE_DATE_ISO)
            prefs.remove(Keys.EXERCISE_LAST_LOGS)
            prefs.remove(Keys.EXERCISE_PR_RECORDS)
            prefs.remove(Keys.MUSCLE_MASTERY_STREAKS)
            prefs.remove(Keys.LAST_STREAK_FREEZE_ISO)
            prefs.remove(Keys.STREAK_FREEZES_USED_COUNT)
            prefs.remove(Keys.BODY_MEASUREMENT_LOGS)
            prefs.remove(Keys.STRENGTH_CURVE_POINTS)
            prefs[Keys.CONSUMED_PROTEIN_GRAMS] = 0
            prefs[Keys.BREAKFAST_PROTEIN_GRAMS] = 0
            prefs[Keys.LUNCH_PROTEIN_GRAMS] = 0
            prefs[Keys.SNACK_PROTEIN_GRAMS] = 0
            prefs[Keys.DINNER_PROTEIN_GRAMS] = 0
            prefs[Keys.EXTRA_FOOD_TABLE_PROTEIN_GRAMS] = 0
            prefs[Keys.CONSUMED_CALORIES_KCAL] = 0
            prefs[Keys.FOOD_ITEM_COUNTS_TODAY] = emptySet()
            prefs[Keys.WATER_MILLILITERS] = 0
            prefs[Keys.STEPS_10K_CHECKED] = false
            prefs[Keys.ZERO_LIQUID_SUGAR_CHECKED] = false
            prefs[Keys.ZERO_CANDY_SWEETS_CHECKED] = false
            prefs[Keys.ZERO_FRIED_JUNK_CHECKED] = false
            prefs[Keys.KITCHEN_CLOSED_8PM_CHECKED] = false
            prefs[Keys.POST_WORKOUT_PROTEIN_40G_CHECKED] = false
            prefs[Keys.CREATINE_5G_CHECKED] = false
            prefs[Keys.CRAVINGS_DEFEATED_TODAY] = 0
            prefs[Keys.CRAVING_SHIELD_COUNT] = 0
            prefs[Keys.LOGGED_MEAL_SLOTS] = emptySet()
            prefs[Keys.SUPPLEMENT_CHECKED_IDS] = emptySet()
            prefs[Keys.DAILY_METRICS_DATE_ISO] = currentTodayIso()
        }
    }

    suspend fun applyRestoredBackup(bundle: RestoredBackupBundle) {
        appContext.calibrationDataStore.edit { prefs ->
            prefs[Keys.USER_FIRST_NAME] = bundle.userFirstName
            prefs[Keys.BIOLOGICAL_SEX] = bundle.biologicalSex.id
            prefs[Keys.AGE_TIER] = bundle.ageTier.id
            prefs[Keys.AGE_YEARS] = bundle.age
            prefs[Keys.BODYWEIGHT_KG] = bundle.bodyweightKg
            prefs[Keys.HEIGHT_CM] = bundle.heightCm
            prefs[Keys.MEASUREMENTS_KNOWN] = bundle.measurementsKnown
            prefs[Keys.EXPERIENCE_LEVEL] = bundle.experienceLevel.id
            prefs[Keys.CURRENT_BF_BRACKET] = bundle.currentBfBracket.id
            prefs[Keys.GOAL_BF_BRACKET] = bundle.goalBfBracket.id
            prefs[Keys.STARTING_SHAPE_CARD_ID] = bundle.selectedStartingShapeCardId
            prefs[Keys.GOAL_CARD_ID] = bundle.selectedGoalCardId
            prefs[Keys.TRAINING_ENVIRONMENT] = bundle.trainingEnvironment.id
            prefs.remove(Keys.TEMP_ENV_OVERRIDE_MODE)
            prefs.remove(Keys.TEMP_ENV_OVERRIDE_DATE_ISO)
            prefs[Keys.WEEKLY_FREQUENCY] = bundle.weeklyFrequency.id
            prefs[Keys.REST_DAYS_ISO] = bundle.restDaysIso.map { it.toString() }.toSet()
            prefs[Keys.PLAN_START_DATE_ISO] = bundle.planStartDateIso
            prefs[Keys.EXERCISES_PER_DAY] = bundle.exercisesPerDay
            prefs[Keys.WORKOUT_INTENSITY_MODE] = bundle.workoutIntensity.id
            prefs[Keys.REST_DURATION_SECONDS] = bundle.restDurationSeconds
            prefs[Keys.INCLUDE_WARMUP_STRETCH] = bundle.includeWarmupAndStretch
            prefs[Keys.AUDIO_COACH_MODE] = bundle.audioCoachMode.id
            prefs[Keys.VOICE_COACH_ENABLED] = bundle.audioCoachMode.voiceEnabled
            prefs[Keys.AUTO_PLAY_WORKOUT_MUSIC] = bundle.audioCoachMode.musicEnabled
            prefs[Keys.COACH_PERSONA_ID] = bundle.coachPersona.id
            prefs[Keys.COACH_VOICE_GENDER] = bundle.coachVoiceGender.id
            prefs[Keys.ALARM_SOUND_SOURCE] = bundle.alarmSoundSource.id
            prefs[Keys.LOUD_ALARM_MODE_ENABLED] = bundle.loudAlarmModeEnabled
            prefs[Keys.PERSISTENT_ALARM_NAG_ENABLED] = bundle.persistentAlarmNagEnabled
            prefs[Keys.USE_24_HOUR_CLOCK] = bundle.use24HourClock
            prefs[Keys.ALARM_SNOOZE_MINUTES] = bundle.alarmSnoozeMinutes
            prefs[Keys.WORKOUT_REM_ENABLED] = bundle.workoutReminderEnabled
            prefs[Keys.WORKOUT_REM_HOUR] = bundle.workoutReminderHour
            prefs[Keys.WORKOUT_REM_MIN] = bundle.workoutReminderMinute
            prefs[Keys.APP_LANGUAGE_CODE] = bundle.appLanguageCode
            prefs[Keys.APP_THEME_MODE] = bundle.appThemeMode.id
            prefs[Keys.USE_METRIC_UNITS] = bundle.useMetricUnits
            prefs[Keys.KEEP_SCREEN_AWAKE] = bundle.keepScreenAwake
            prefs[Keys.VIBRATION_ENABLED] = bundle.vibrationEnabled
            prefs[Keys.COMPLETED_WORKOUTS_COUNT] = bundle.completedWorkoutsCount
            prefs[Keys.LAST_SUNDAY_WEIGHT_KG] = bundle.lastSundayWeightKg
            prefs[Keys.LAST_SUNDAY_WAIST_CM] = bundle.lastSundayWaistCm
            prefs[Keys.WORKOUT_HISTORY_RECORDS] = bundle.workoutHistory.joinToString("\n") { it.encode() }
            prefs[Keys.EXERCISE_LAST_LOGS] = bundle.exerciseLastLogs.map { it.encode() }.toSet()
            prefs[Keys.EXERCISE_PR_RECORDS] = bundle.exercisePrRecords.map { it.encode() }.toSet()
            prefs[Keys.CHALLENGE_COMPLETED_DAYS] = bundle.challengeCompletedDays
                .flatMap { (cid, days) -> days.map { d -> "$cid:$d" } }
                .toSet()
            prefs[Keys.PERMANENT_EXERCISE_SWAPS] = bundle.permanentExerciseSwaps
                .map { (orig, repl) -> "$orig=>$repl" }
                .toSet()
            prefs[Keys.MUSCLE_DIFFICULTY_OVERRIDES] = bundle.muscleDifficultyOverrides
                .map { (m, lvl) -> "$m=${lvl.id}" }
                .toSet()
            prefs[Keys.MUSCLE_MASTERY_STREAKS] = bundle.muscleMasteryStreaks
                .map { (m, streak) -> "$m=$streak" }
                .toSet()
            prefs[Keys.ALARM_DISMISS_MISSION] = bundle.alarmDismissMission.id
            prefs[Keys.SAVED_GOTO_MEALS] = bundle.savedGoToMeals.map { it.encode() }.toSet()
            if (!bundle.lastStreakFreezeIso.isNullOrBlank()) {
                prefs[Keys.LAST_STREAK_FREEZE_ISO] = bundle.lastStreakFreezeIso
            } else {
                prefs.remove(Keys.LAST_STREAK_FREEZE_ISO)
            }
            prefs[Keys.STREAK_FREEZES_USED_COUNT] = bundle.streakFreezesUsedCount.coerceAtLeast(0)
            prefs[Keys.BODY_MEASUREMENT_LOGS] = bundle.bodyMeasurementLogs.map { it.encode() }.take(60).toSet()
            prefs[Keys.STRENGTH_CURVE_POINTS] = bundle.strengthCurvePoints.map { it.encode() }.take(200).toSet()
        }
    }
}

