package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ApexRepository
import com.example.data.local.ApexDatabase
import com.example.data.local.CalibrationPreferencesRepository
import com.example.data.local.CalibrationProfileState
import com.example.data.local.CombatSetLogEntity
import com.example.data.local.DailyComplianceEntity
import com.example.data.local.WeeklyAuditEntity
import com.example.domain.AgeTier
import com.example.domain.AlarmSoundSource
import com.example.domain.BiologicalSex
import com.example.domain.CalibrationCalculator
import com.example.domain.CalibrationGapReport
import com.example.domain.CoachPersona
import com.example.domain.CoachVoiceGender
import com.example.domain.CombatDaySpec
import com.example.domain.CombatExerciseSpec
import com.example.domain.CombatSplitCatalog
import com.example.domain.CurrentBfBracket
import com.example.domain.DayScheduleSlot
import com.example.domain.ExperienceLevel
import com.example.domain.ExerciseAnimationType
import com.example.domain.FourWeekTrackStatus
import com.example.domain.GoalBfBracket
import com.example.domain.PlanStartOption
import com.example.domain.ProgressiveLoadEngine
import com.example.domain.QuickStrikeWorkout
import com.example.domain.SessionStageType
import com.example.domain.WeeklyFrequency
import com.example.domain.WeeklySchedulePlanner
import com.example.domain.PrBreakthroughEvent
import com.example.domain.WorkoutAudioCoachMode
import com.example.domain.WorkoutHistoryRecord
import com.example.domain.WorkoutIntensityMode
import com.example.domain.WorkoutPerformanceEngine
import com.example.domain.StagnationAuditResult
import java.time.LocalDate
import com.example.data.ApexBackupManager
import com.example.domain.ApexBillingPlanOption
import com.example.domain.ApexMonetizationEngine
import com.example.domain.ApexPlanTier
import com.example.domain.ApexProFeatureGate
import com.example.system.ApexBillingManager
import com.example.system.ApexBillingUiState
import com.example.system.ApexNotificationScheduler
import com.example.system.GifImageLoader
import com.example.system.OperationalCheckpoint
import com.example.system.TacticalAudioHaptics
import com.example.system.WorkoutMusicEngine
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object ApexRoutes {
    const val ROUTE_HOME_DASHBOARD = "home_dashboard"
    const val ROUTE_ACTIVE_WORKOUT_COACH = "active_workout_coach"
    const val ROUTE_BODY_CALIBRATION = "body_calibration"
}

enum class ApexNavDestination(
    val index: Int,
    val route: String,
    val code: String,
    val label: String
) {
    HOME_DASHBOARD(0, ApexRoutes.ROUTE_HOME_DASHBOARD, "[01]", "HOME DASHBOARD"),
    COMBAT_DECK(1, ApexRoutes.ROUTE_ACTIVE_WORKOUT_COACH, "[02]", "ACTIVE WORKOUT"),
    CALIBRATION(2, ApexRoutes.ROUTE_BODY_CALIBRATION, "[03]", "CALIBRATION")
}

data class RestTimerState(
    val isActive: Boolean = false,
    val remainingMillis: Long = 90_000L,
    val totalMillis: Long = 90_000L,
    val exerciseName: String = "",
    val setNumber: Int = 1,
    val completedAlertActive: Boolean = false
) {
    val remainingSeconds: Int
        get() = ((remainingMillis + 999L) / 1000L).toInt().coerceAtLeast(0)

    val progressFraction: Float
        get() = if (totalMillis > 0L) {
            (remainingMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val formattedClock: String
        get() {
            val totalSec = remainingMillis / 1000L
            val mins = totalSec / 60L
            val secs = totalSec % 60L
            val tenths = (remainingMillis % 1000L) / 100L
            return String.format("%02d:%02d.%d", mins, secs, tenths)
        }
}

enum class WorkoutOriginPage {
    DASHBOARD,
    WORKOUT_HUB
}

enum class WorkoutLaunchMode {
    HUB,
    OVERVIEW,
    RESUME_ACTIVE,
    RESTART_FRESH
}

data class MidwayWorkoutSnapshot(
    val sessionKey: String,
    val isQuickStrike: Boolean,
    val quickStrike: QuickStrikeWorkout? = null,
    val scheduledDayIndex: Int = 0,
    val scheduledDayId: String = "",
    val workoutTitle: String,
    val currentExerciseName: String,
    val currentExerciseAnim: ExerciseAnimationType,
    val stageType: SessionStageType,
    val playlistIndex: Int,
    val totalPlaylistCount: Int,
    val stageLocalIndex: Int,
    val stageTotalCount: Int,
    val currentSetNumber: Int,
    val totalSetsForCurrent: Int,
    val mainWorkoutFinished: Boolean,
    val totalCompletedSetsCount: Int = 0,
    val totalAccumulatedVolumeKg: Float = 0f,
    val swappedVariantsMap: Map<String, Int> = emptyMap(),
    val originPage: WorkoutOriginPage = WorkoutOriginPage.DASHBOARD
) {
    val progressFraction: Float
        get() = if (totalPlaylistCount > 0) {
            val completedSetsFraction = (currentSetNumber - 1).coerceAtLeast(0).toFloat() /
                totalSetsForCurrent.coerceAtLeast(1).toFloat()
            ((playlistIndex.toFloat() + completedSetsFraction) / totalPlaylistCount.toFloat())
                .coerceIn(0.06f, 0.98f)
        } else {
            0f
        }
}

data class ApexUiState(
    val profile: CalibrationProfileState = CalibrationProfileState(),
    val gapReport: CalibrationGapReport = CalibrationCalculator.computeGapReport(
        weightKg = 84.0f,
        heightCm = 178.0f,
        age = 28,
        currentBracket = CurrentBfBracket.BF_24_28,
        goalBracket = GoalBfBracket.GOAL_10_12,
        selectedWeakpointIds = emptySet(),
        biologicalSex = BiologicalSex.MALE,
        ageTier = AgeTier.UNDER_30,
        experienceLevel = ExperienceLevel.NEW_BEGINNER
    ),
    val activeRotationWeek: Int = 0,
    val fourWeekTrack: FourWeekTrackStatus = ProgressiveLoadEngine.computeFourWeekTrack(
        completedWorkoutsCount = 0,
        daysPerWeek = 5
    ),
    val availableCombatDays: List<CombatDaySpec> = CombatSplitCatalog.FOUR_DAY_SPLIT,
    val activeCombatDay: CombatDaySpec = CombatSplitCatalog.FOUR_DAY_SPLIT.first(),
    val weekSchedule: List<DayScheduleSlot> = WeeklySchedulePlanner.buildWeekSchedule(
        splitDays = CombatSplitCatalog.FOUR_DAY_SPLIT,
        restDaysIso = WeeklySchedulePlanner.defaultRestDaysFor(WeeklyFrequency.FOUR_DAYS)
    ),
    val completedSetKeys: Set<String> = emptySet(),
    val setLoadsMap: Map<String, Float> = emptyMap(),
    val todayCompliance: DailyComplianceEntity = DailyComplianceEntity(dateIso = "2026-11-10"),
    val complianceHistory: List<DailyComplianceEntity> = emptyList(),
    val weeklyAudits: List<WeeklyAuditEntity> = emptyList(),
    val stagnationResult: StagnationAuditResult = StagnationAuditResult(
        isStagnant14Days = false,
        spanDays = 0,
        baselineWaistCm = null,
        latestWaistCm = null,
        waistDeltaCm = 0f,
        latestWeightKg = null
    ),
    val lastDispatchStatusMessage: String? = null,
    val activeQuickStrike: QuickStrikeWorkout? = null,
    val openBriefingDirectly: Boolean = false,
    val workoutOriginPage: WorkoutOriginPage = WorkoutOriginPage.DASHBOARD,
    val workoutLaunchMode: WorkoutLaunchMode = WorkoutLaunchMode.HUB,
    val workoutLaunchNonce: Long = 0L,
    val midwayWorkout: MidwayWorkoutSnapshot? = null,
    val currentStreakDays: Int = 0
)

class ApexViewModel(
    private val appContext: Context,
    private val repository: ApexRepository
) : ViewModel() {

    private data class WorkoutSessionNavState(
        val activeQuickStrike: QuickStrikeWorkout? = null,
        val openBriefingDirectly: Boolean = false,
        val originPage: WorkoutOriginPage = WorkoutOriginPage.DASHBOARD,
        val launchMode: WorkoutLaunchMode = WorkoutLaunchMode.HUB,
        val launchNonce: Long = 0L,
        val midwayWorkout: MidwayWorkoutSnapshot? = null
    )

    private val _currentDestination = MutableStateFlow(ApexNavDestination.HOME_DASHBOARD)
    val currentDestination: StateFlow<ApexNavDestination> = _currentDestination.asStateFlow()

    private val _restTimerState = MutableStateFlow(RestTimerState())
    val restTimerState: StateFlow<RestTimerState> = _restTimerState.asStateFlow()

    private val _dispatchBannerMessage = MutableStateFlow<String?>(null)
    private val _sessionNavState = MutableStateFlow(WorkoutSessionNavState())
    private val _sessionPrEvents = MutableStateFlow<List<PrBreakthroughEvent>>(emptyList())
    val sessionPrEvents: StateFlow<List<PrBreakthroughEvent>> = _sessionPrEvents.asStateFlow()
    private val _settingsInitialTab = MutableStateFlow(0)
    val settingsInitialTab: StateFlow<Int> = _settingsInitialTab.asStateFlow()
    private val _paywallVisible = MutableStateFlow(false)
    val paywallVisible: StateFlow<Boolean> = _paywallVisible.asStateFlow()
    private val _paywallHighlightedFeature = MutableStateFlow<ApexProFeatureGate?>(null)
    val paywallHighlightedFeature: StateFlow<ApexProFeatureGate?> = _paywallHighlightedFeature.asStateFlow()
    private var restTimerJob: Job? = null

    private val billingManager = ApexBillingManager(appContext) { verifiedTier ->
        viewModelScope.launch {
            repository.updateApexPlanTier(verifiedTier)
        }
    }
    val billingState: StateFlow<ApexBillingUiState> = billingManager.billingState

    @Volatile
    private var lastSyncedCoachContextKey: String = ""

    init {
        TacticalAudioHaptics.initVoiceCoach(appContext)
        billingManager.startConnection()
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeededTelemetryHistory()
            ApexNotificationScheduler.ensureNotificationChannel(appContext)
            ApexNotificationScheduler.syncScheduledRemindersIfArmed(appContext)
        }
    }

    override fun onCleared() {
        billingManager.endConnection()
        super.onCleared()
    }

    val uiState: StateFlow<ApexUiState> = combine(
        combine(
            repository.calibrationProfileFlow,
            repository.allSetLogsFlow,
            repository.allDailyComplianceFlow,
            repository.allWeeklyAuditsFlow
        ) { profile, setLogs, complianceList, auditList ->
            QuadrupleData(profile, setLogs, complianceList, auditList)
        },
        _dispatchBannerMessage,
        _sessionNavState
    ) { core, dispatchMsg, sessionNav ->
        val profile = core.profile
        TacticalAudioHaptics.isVoiceCoachMuted = !profile.audioCoachMode.voiceEnabled
        TacticalAudioHaptics.isVibrationMuted = !profile.vibrationEnabled
        TacticalAudioHaptics.syncCoachPersonaProfile(profile.coachPersona, profile.coachVoiceGender)
        TacticalAudioHaptics.syncCoachSpeechSpeed(profile.experienceLevel)
        WorkoutMusicEngine.setMusicAllowed(profile.audioCoachMode.musicEnabled)
        WorkoutMusicEngine.setAutoPlayDuringSets(profile.audioCoachMode.musicEnabled && profile.autoPlayWorkoutMusic)
        if (!profile.audioCoachMode.musicEnabled) {
            WorkoutMusicEngine.stop()
        }
        val setLogs = core.setLogs
        val complianceList = core.complianceList
        val auditList = core.auditList
        val gapReport = CalibrationCalculator.computeGapReport(
            weightKg = profile.bodyweightKg,
            heightCm = profile.heightCm,
            age = profile.age,
            currentBracket = profile.currentBfBracket,
            goalBracket = profile.goalBfBracket,
            selectedWeakpointIds = profile.selectedWeakpointIds,
            biologicalSex = profile.biologicalSex,
            ageTier = profile.ageTier,
            experienceLevel = profile.experienceLevel,
            startingShapeId = profile.selectedStartingShapeCardId,
            goalCardId = profile.selectedGoalCardId,
            measurementsKnown = profile.measurementsKnown,
            daysPerWeek = profile.weeklyFrequency.daysCount
        )
        val fourWeekTrack = ProgressiveLoadEngine.computeFourWeekTrack(
            completedWorkoutsCount = profile.completedWorkoutsCount,
            daysPerWeek = profile.weeklyFrequency.daysCount,
            viewedWeekOverride = profile.weekRotationOverride
        )
        val activeRotationWeek = fourWeekTrack.rotationIndex
        val splitDays = CombatSplitCatalog.getSplitForProfile(
            sex = profile.biologicalSex,
            ageTier = profile.ageTier,
            experience = profile.experienceLevel,
            frequency = profile.weeklyFrequency,
            rotationWeek = activeRotationWeek,
            exercisesPerDay = profile.exercisesPerDay,
            startingShapeId = profile.selectedStartingShapeCardId,
            goalCardId = profile.selectedGoalCardId,
            currentBracket = profile.currentBfBracket,
            goalBracket = profile.goalBfBracket
        )
        val activeDay = splitDays.getOrElse(profile.activeCombatDayIndex) {
            splitDays.first()
        }
        val roomCompletedKeys = setLogs.filter { it.isCompleted }.map { it.setKey }.toSet()
        val mergedCompletedKeys = roomCompletedKeys + profile.persistedCompletedSetKeys
        val loadsMap = setLogs.associate { it.setKey to it.loadKg }
        val weekSchedule = WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = splitDays,
            restDaysIso = profile.restDaysIso,
            completedSetKeys = mergedCompletedKeys,
            planStartDateIso = profile.planStartDateIso.ifBlank { null },
            activeSplitIndex = profile.activeCombatDayIndex
        )

        val todayIso = repository.todayIso()
        val roomTodayComp = complianceList.firstOrNull { it.dateIso == todayIso }
        val todayComp = DailyComplianceEntity(
            dateIso = todayIso,
            steps10kReached = profile.steps10kChecked || (roomTodayComp?.steps10kReached == true),
            zeroSugarZeroFried = profile.zeroLiquidSugarChecked || (roomTodayComp?.zeroSugarZeroFried == true),
            proteinFloorLocked = (profile.consumedProteinGrams >= gapReport.dailyProteinFloorGrams) ||
                (roomTodayComp?.proteinFloorLocked == true),
            kitchenClosedBy8pm = profile.kitchenClosedBy8pmChecked || (roomTodayComp?.kitchenClosedBy8pm == true)
        )

        val stagnation = CalibrationCalculator.evaluateStagnation(
            logsDesc = auditList,
            metabolicDirection = gapReport.metabolicDirection
        )
        val completedDatesIso = profile.workoutHistory.map { it.dateIso }.toSet()
        val protectedDatesIso = setOfNotNull(profile.lastStreakFreezeIso?.takeIf { it.isNotBlank() })
        val streakDays = WeeklySchedulePlanner.computeStreakDays(
            completedDatesIso = completedDatesIso,
            restDaysIso = profile.restDaysIso,
            protectedDatesIso = protectedDatesIso
        )

        val lastTrainedDateIso = profile.workoutHistory.firstOrNull()?.dateIso.orEmpty()
        val todayFocusTitle = WeeklySchedulePlanner.benefitHeadlineForDay(activeDay)
        val tierTitle = com.example.domain.ApexCoachIntelligence.profileFor(profile.experienceLevel).tierTitle
        val coachContextKey = "$lastTrainedDateIso|$todayFocusTitle|$tierTitle|${gapReport.dailyProteinFloorGrams}|${profile.consumedProteinGrams}|$streakDays|${profile.userFirstName}"
        if (coachContextKey != lastSyncedCoachContextKey) {
            lastSyncedCoachContextKey = coachContextKey
            viewModelScope.launch(Dispatchers.IO) {
                ApexNotificationScheduler.syncLiveCoachContextSnapshot(
                    context = appContext,
                    lastTrainedDateIso = lastTrainedDateIso,
                    todayFocusTitle = todayFocusTitle,
                    coachTierTitle = tierTitle,
                    targetProteinGrams = gapReport.dailyProteinFloorGrams,
                    consumedProteinGrams = profile.consumedProteinGrams,
                    streakDays = streakDays,
                    userFirstName = profile.userFirstName
                )
            }
        }

        ApexUiState(
            profile = profile,
            gapReport = gapReport,
            activeRotationWeek = activeRotationWeek,
            fourWeekTrack = fourWeekTrack,
            availableCombatDays = splitDays,
            activeCombatDay = activeDay,
            weekSchedule = weekSchedule,
            completedSetKeys = mergedCompletedKeys,
            setLoadsMap = loadsMap,
            todayCompliance = todayComp,
            complianceHistory = complianceList.take(7),
            weeklyAudits = auditList,
            stagnationResult = stagnation,
            lastDispatchStatusMessage = dispatchMsg,
            activeQuickStrike = sessionNav.activeQuickStrike,
            openBriefingDirectly = sessionNav.openBriefingDirectly,
            workoutOriginPage = sessionNav.originPage,
            workoutLaunchMode = sessionNav.launchMode,
            workoutLaunchNonce = sessionNav.launchNonce,
            midwayWorkout = sessionNav.midwayWorkout,
            currentStreakDays = streakDays
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ApexUiState()
    )

    private data class QuadrupleData(
        val profile: CalibrationProfileState,
        val setLogs: List<CombatSetLogEntity>,
        val complianceList: List<DailyComplianceEntity>,
        val auditList: List<WeeklyAuditEntity>
    )

    fun startQuickStrikeWorkout(
        workout: QuickStrikeWorkout,
        origin: WorkoutOriginPage = WorkoutOriginPage.DASHBOARD
    ) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        _sessionNavState.update { state ->
            state.copy(
                activeQuickStrike = workout,
                openBriefingDirectly = true,
                originPage = origin,
                launchMode = WorkoutLaunchMode.OVERVIEW,
                launchNonce = state.launchNonce + 1L
            )
        }
        _currentDestination.value = ApexNavDestination.COMBAT_DECK
    }

    fun openScheduledWorkoutBriefing(
        dayIndex: Int? = null,
        origin: WorkoutOriginPage = WorkoutOriginPage.DASHBOARD
    ) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        if (dayIndex != null) {
            viewModelScope.launch {
                repository.updateActiveCombatDay(dayIndex)
            }
        }
        _sessionNavState.update { state ->
            state.copy(
                activeQuickStrike = null,
                openBriefingDirectly = true,
                originPage = origin,
                launchMode = WorkoutLaunchMode.OVERVIEW,
                launchNonce = state.launchNonce + 1L
            )
        }
        _currentDestination.value = ApexNavDestination.COMBAT_DECK
    }

    fun openWorkoutHub() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        if (WorkoutMusicEngine.state.value.isPlaying) {
            WorkoutMusicEngine.stop()
        }
        _sessionNavState.update { state ->
            val alreadyCleanHub = state.activeQuickStrike == null &&
                !state.openBriefingDirectly &&
                state.launchMode == WorkoutLaunchMode.HUB &&
                state.originPage == WorkoutOriginPage.WORKOUT_HUB
            if (alreadyCleanHub) {
                state
            } else {
                state.copy(
                    activeQuickStrike = null,
                    openBriefingDirectly = false,
                    originPage = WorkoutOriginPage.WORKOUT_HUB,
                    launchMode = WorkoutLaunchMode.HUB,
                    launchNonce = state.launchNonce + 1L
                )
            }
        }
        _currentDestination.value = ApexNavDestination.COMBAT_DECK
    }

    fun returnToWorkoutHub() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        WorkoutMusicEngine.stop()
        _sessionNavState.update { state ->
            state.copy(
                activeQuickStrike = null,
                openBriefingDirectly = false,
                originPage = WorkoutOriginPage.WORKOUT_HUB,
                launchMode = WorkoutLaunchMode.HUB,
                launchNonce = state.launchNonce + 1L
            )
        }
    }

    fun clearQuickStrikeWorkout() {
        _sessionNavState.update { state ->
            state.copy(
                activeQuickStrike = null,
                openBriefingDirectly = false,
                launchMode = WorkoutLaunchMode.HUB
            )
        }
    }

    fun saveMidwayWorkout(snapshot: MidwayWorkoutSnapshot) {
        _sessionNavState.update { state ->
            state.copy(midwayWorkout = snapshot)
        }
    }

    fun clearMidwayWorkout() {
        _sessionNavState.update { state ->
            state.copy(midwayWorkout = null)
        }
    }

    fun resumeMidwayWorkout(origin: WorkoutOriginPage) {
        val snapshot = _sessionNavState.value.midwayWorkout ?: return
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        if (!snapshot.isQuickStrike) {
            viewModelScope.launch {
                repository.updateActiveCombatDay(snapshot.scheduledDayIndex)
            }
        }
        _sessionNavState.update { state ->
            state.copy(
                activeQuickStrike = if (snapshot.isQuickStrike) snapshot.quickStrike else null,
                openBriefingDirectly = false,
                originPage = origin,
                launchMode = WorkoutLaunchMode.RESUME_ACTIVE,
                launchNonce = state.launchNonce + 1L
            )
        }
        _currentDestination.value = ApexNavDestination.COMBAT_DECK
    }

    fun restartMidwayWorkoutFresh(origin: WorkoutOriginPage) {
        val snapshot = _sessionNavState.value.midwayWorkout ?: return
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        dismissRestTimer()
        viewModelScope.launch {
            if (!snapshot.isQuickStrike) {
                repository.updateActiveCombatDay(snapshot.scheduledDayIndex)
                if (snapshot.scheduledDayId.isNotBlank()) {
                    repository.resetCombatDay(snapshot.scheduledDayId)
                }
            }
        }
        _sessionNavState.update { state ->
            state.copy(
                activeQuickStrike = if (snapshot.isQuickStrike) snapshot.quickStrike else null,
                openBriefingDirectly = false,
                originPage = origin,
                launchMode = WorkoutLaunchMode.RESTART_FRESH,
                launchNonce = state.launchNonce + 1L,
                midwayWorkout = null
            )
        }
        _currentDestination.value = ApexNavDestination.COMBAT_DECK
    }

    fun completeMidwayWorkoutNow() {
        val snapshot = _sessionNavState.value.midwayWorkout ?: return
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        WorkoutMusicEngine.stop()
        dismissRestTimer()
        _sessionNavState.update { state ->
            state.copy(
                activeQuickStrike = null,
                openBriefingDirectly = false,
                launchMode = WorkoutLaunchMode.HUB,
                midwayWorkout = null
            )
        }
        val days = uiState.value.availableCombatDays
        val setsDone = snapshot.totalCompletedSetsCount.coerceAtLeast(snapshot.totalPlaylistCount.coerceAtLeast(4))
        val estMins = (setsDone * 2).coerceIn(6, 45)
        val estKcal = (setsDone * 12).coerceIn(45, 420)
        viewModelScope.launch {
            repository.incrementCompletedWorkoutsCount()
            val nowMs = System.currentTimeMillis()
            repository.appendWorkoutHistoryRecord(
                WorkoutHistoryRecord(
                    id = "hist_$nowMs",
                    dateIso = repository.todayIso(),
                    epochMs = nowMs,
                    title = snapshot.workoutTitle,
                    durationMinutes = estMins,
                    setsCompleted = setsDone,
                    estimatedKcal = estKcal
                )
            )
            if (!snapshot.isQuickStrike && days.isNotEmpty()) {
                val nextIdx = (snapshot.scheduledDayIndex + 1) % days.size
                repository.updateActiveCombatDay(nextIdx)
            }
            _dispatchBannerMessage.value = "Workout marked complete: ${snapshot.workoutTitle}"
        }
    }

    fun selectDestination(destination: ApexNavDestination) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        if (destination != ApexNavDestination.COMBAT_DECK) {
            _sessionNavState.update { state ->
                if (state.activeQuickStrike == null && !state.openBriefingDirectly && state.launchMode == WorkoutLaunchMode.HUB) {
                    state
                } else {
                    state.copy(
                        activeQuickStrike = null,
                        openBriefingDirectly = false,
                        launchMode = WorkoutLaunchMode.HUB
                    )
                }
            }
        }
        _currentDestination.value = destination
    }

    // Biological Calibration Switches
    fun selectBiologicalSex(sex: BiologicalSex) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateBiologicalSex(sex)
        }
    }

    fun selectAgeTier(ageTier: AgeTier) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateAgeTier(ageTier)
        }
    }

    fun selectExperienceLevel(experience: ExperienceLevel) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateExperienceLevel(experience)
        }
    }

    fun selectWeeklyFrequency(frequency: WeeklyFrequency) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateWeeklyFrequency(frequency)
            if (uiState.value.profile.activeCombatDayIndex >= frequency.daysCount) {
                repository.updateActiveCombatDay(0)
            }
        }
    }

    fun toggleRestDay(dayIso: Int) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.toggleRestDayIso(dayIso)
        }
    }

    fun updateUserFirstName(name: String) {
        viewModelScope.launch {
            repository.updateUserFirstName(name)
        }
    }

    fun selectPlanStartOption(option: PlanStartOption) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val targetDate = option.resolveDate(LocalDate.now())
        val targetDayIso = targetDate.dayOfWeek.value
        viewModelScope.launch {
            repository.updatePlanStartDate(
                startDateIso = targetDate.toString(),
                ensureTrainingDayIso = targetDayIso
            )
        }
    }

    fun selectCustomPlanStartDate(date: LocalDate) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val today = LocalDate.now()
        val safeDate = if (date.isBefore(today)) today else date
        val targetDayIso = safeDate.dayOfWeek.value
        viewModelScope.launch {
            repository.updatePlanStartDate(
                startDateIso = safeDate.toString(),
                ensureTrainingDayIso = targetDayIso
            )
            _dispatchBannerMessage.value = PlanStartOption.formatPlanStartSummary(safeDate.toString(), today)
        }
    }

    fun ensurePlanStartInitializedOnOnboardingLock() {
        val currentStart = uiState.value.profile.planStartDateIso
        if (currentStart.isBlank()) {
            val today = LocalDate.now()
            viewModelScope.launch(Dispatchers.IO) {
                repository.updatePlanStartDate(
                    startDateIso = today.toString(),
                    ensureTrainingDayIso = today.dayOfWeek.value
                )
            }
        }
    }

    fun lockInOnboardingAndStartPlan() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        _currentDestination.value = ApexNavDestination.HOME_DASHBOARD
        val currentProfile = uiState.value.profile
        val currentStart = currentProfile.planStartDateIso
        viewModelScope.launch(Dispatchers.IO) {
            if (currentStart.isBlank()) {
                val today = LocalDate.now()
                repository.updatePlanStartDate(
                    startDateIso = today.toString(),
                    ensureTrainingDayIso = today.dayOfWeek.value
                )
            } else if (currentProfile.activeCombatDayIndex != 0) {
                repository.updateActiveCombatDay(0)
            }
        }
    }

    fun selectRotationWeek(weekNumber: Int) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val tier = uiState.value.profile.apexPlanTier
        if (weekNumber > 1 && !ApexMonetizationEngine.isRotationWeekUnlocked(weekNumber, tier)) {
            openProPaywall(ApexProFeatureGate.UNLIMITED_ENERGY_AND_PROGRESSION)
            return
        }
        viewModelScope.launch {
            if (weekNumber <= 0) {
                repository.setWeekRotationOverride(null)
            } else {
                repository.setWeekRotationOverride(weekNumber.coerceIn(1, 4))
            }
        }
    }

    private val _exerciseProgressionOffsets = MutableStateFlow<Map<String, Float>>(emptyMap())
    val exerciseProgressionOffsets: StateFlow<Map<String, Float>> = _exerciseProgressionOffsets.asStateFlow()

    private val _sessionExerciseWeights = MutableStateFlow<Map<String, Float>>(emptyMap())
    val sessionExerciseWeights: StateFlow<Map<String, Float>> = _sessionExerciseWeights.asStateFlow()

    fun recordSetEffortAndProgression(exerciseId: String, deltaKg: Float) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        _exerciseProgressionOffsets.update { current ->
            val prev = current[exerciseId] ?: 0f
            current + (exerciseId to (prev + deltaKg))
        }
    }

    fun updateSessionExerciseWeightKg(exerciseName: String, targetWeightKg: Float) {
        val normKey = com.example.domain.ApexCoachIntelligence.normalizeExerciseKey(exerciseName)
        if (normKey.isBlank()) return
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val clamped = ((targetWeightKg.coerceAtLeast(2.5f) * 2f).let { kotlin.math.round(it) } / 2f)
        _sessionExerciseWeights.update { current ->
            current + (normKey to clamped)
        }
    }

    fun selectCurrentBfBracket(bracket: CurrentBfBracket) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateCurrentBracket(bracket)
        }
    }

    fun selectGoalBfBracket(bracket: GoalBfBracket) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateGoalBracket(bracket)
        }
    }

    fun updateAge(age: Int) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateAge(age)
        }
    }

    fun updateBiometrics(weightKg: Float, heightCm: Float, age: Int) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateBiometrics(weightKg, heightCm, age)
        }
    }

    fun toggleWeakpoint(weakpointId: String) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.toggleWeakpoint(weakpointId)
        }
    }

    fun onPhotoPicked(slotNumber: Int, uri: Uri?) {
        if (uri == null) return
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        viewModelScope.launch {
            repository.persistPickedPhoto(slotNumber, uri)
        }
    }

    fun clearPickedPhoto(slotNumber: Int) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.clearPickedPhoto(slotNumber)
        }
    }

    // Active Workout Coach & 90-Second Rest Engine Actions
    fun selectCombatDay(dayIndex: Int) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateActiveCombatDay(dayIndex)
        }
    }

    fun completeScheduledDayAndAdvance(
        setsCompletedOverride: Int? = null,
        estimatedKcalOverride: Int? = null
    ) {
        val days = uiState.value.availableCombatDays
        if (days.isEmpty()) return
        val activeDay = uiState.value.activeCombatDay
        val currentIdx = activeDay.dayIndex
        val nextIdx = (currentIdx + 1) % days.size
        val cleanTitle = WeeklySchedulePlanner.benefitHeadlineForDay(activeDay)
        val totalSets = setsCompletedOverride ?: activeDay.exercises.sumOf { it.totalSets }.coerceAtLeast(8)
        val estMins = (activeDay.exercises.size * 5).coerceIn(15, 45)
        val estKcal = estimatedKcalOverride ?: (totalSets * 13).coerceIn(110, 420)
        viewModelScope.launch {
            repository.incrementCompletedWorkoutsCount()
            val nowMs = System.currentTimeMillis()
            repository.appendWorkoutHistoryRecord(
                WorkoutHistoryRecord(
                    id = "hist_$nowMs",
                    dateIso = repository.todayIso(),
                    epochMs = nowMs,
                    title = "Day ${currentIdx + 1}: $cleanTitle",
                    durationMinutes = estMins,
                    setsCompleted = totalSets,
                    estimatedKcal = estKcal
                )
            )
            advanceMasteryStreakForWorkout(activeDay.title, cleanTitle)
            repository.updateActiveCombatDay(nextIdx)
        }
    }

    fun recordQuickRescueCompleted() {
        viewModelScope.launch {
            repository.incrementCompletedWorkoutsCount()
            val nowMs = System.currentTimeMillis()
            repository.appendWorkoutHistoryRecord(
                WorkoutHistoryRecord(
                    id = "hist_$nowMs",
                    dateIso = repository.todayIso(),
                    epochMs = nowMs,
                    title = "5-Min Minimum Habit Rescue",
                    durationMinutes = 5,
                    setsCompleted = 3,
                    estimatedKcal = 45
                )
            )
        }
    }

    fun recordQuickPackOrChallengeCompleted(
        workout: QuickStrikeWorkout,
        challengeDayNumber: Int? = null,
        setsCompleted: Int = workout.exercises.sumOf { it.totalSets }.coerceAtLeast(3),
        estimatedKcal: Int = workout.caloriesKcal
    ) {
        viewModelScope.launch {
            repository.incrementCompletedWorkoutsCount()
            if (workout.id.startsWith("challenge_") && challengeDayNumber != null) {
                repository.markChallengeDayCompleted(workout.id, challengeDayNumber)
            }
            val nowMs = System.currentTimeMillis()
            val displayTitle = if (workout.id.startsWith("challenge_") && challengeDayNumber != null) {
                "${workout.title} • Day $challengeDayNumber"
            } else {
                workout.title
            }
            repository.appendWorkoutHistoryRecord(
                WorkoutHistoryRecord(
                    id = "hist_$nowMs",
                    dateIso = repository.todayIso(),
                    epochMs = nowMs,
                    title = displayTitle,
                    durationMinutes = workout.durationMinutes,
                    setsCompleted = setsCompleted,
                    estimatedKcal = estimatedKcal
                )
            )
            advanceMasteryStreakForWorkout(workout.title, workout.subtitle)
        }
    }

    private suspend fun advanceMasteryStreakForWorkout(primaryTitle: String, secondarySubtitle: String) {
        val profile = uiState.value.profile
        val group = com.example.domain.ExerciseResearchMatrix.inferMuscleGroup(primaryTitle, secondarySubtitle)
        val currentEffective = com.example.domain.ExerciseResearchMatrix.resolveEffectiveLevel(
            globalLevel = profile.experienceLevel,
            muscleGroup = group,
            perMuscleOverrides = profile.muscleDifficultyOverrides
        )
        val currentStreak = profile.muscleMasteryStreaks[group.id] ?: 0
        val outcome = com.example.domain.ApexCoachIntelligence.evaluateMasteryAfterSession(
            muscleGroup = group,
            currentLevel = currentEffective,
            currentStreak = currentStreak,
            feedbackRating = null
        )
        repository.updateMuscleMasteryAndOverride(
            muscleGroupId = group.id,
            level = outcome.updatedLevel,
            newStreakCount = outcome.newStreakCount,
            feedbackNote = outcome.coachMessage
        )
        if (outcome.graduated) {
            _dispatchBannerMessage.value = outcome.coachMessage
        }
    }

    fun onSetClicked(
        dayId: String,
        exerciseId: String,
        exerciseName: String,
        setNumber: Int,
        defaultLoadKg: Float
    ) {
        val key = CombatSetLogEntity.buildKey(dayId, exerciseId, setNumber)
        val currentlyCompleted = key in uiState.value.completedSetKeys
        val newCompletedState = !currentlyCompleted

        viewModelScope.launch {
            repository.setExerciseSetCompletion(
                dayId = dayId,
                exerciseId = exerciseId,
                setNumber = setNumber,
                loadKg = defaultLoadKg,
                isCompleted = newCompletedState
            )
        }

        if (newCompletedState) {
            TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
            startNinetySecondRestEngine(exerciseName = exerciseName, setNumber = setNumber)
        } else {
            TacticalAudioHaptics.triggerClickPulse(appContext)
        }
    }

    fun logNextSetAndStartRest(exercise: CombatExerciseSpec) {
        val dayId = uiState.value.activeCombatDay.id
        val completedKeys = uiState.value.completedSetKeys
        val nextSetNumber = (1..exercise.totalSets).firstOrNull { setNum ->
            CombatSetLogEntity.buildKey(dayId, exercise.id, setNum) !in completedKeys
        } ?: exercise.totalSets

        viewModelScope.launch {
            repository.setExerciseSetCompletion(
                dayId = dayId,
                exerciseId = exercise.id,
                setNumber = nextSetNumber,
                loadKg = exercise.defaultLoadKg,
                isCompleted = true
            )
        }
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        startNinetySecondRestEngine(exerciseName = exercise.name, setNumber = nextSetNumber)
    }

    fun resetActiveCombatDay() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val dayId = uiState.value.activeCombatDay.id
        viewModelScope.launch {
            repository.resetCombatDay(dayId)
        }
        dismissRestTimer()
    }

    fun recordLiveWorkoutSetCompleted(
        dayId: String,
        exerciseId: String,
        setNumber: Int,
        loadKg: Float
    ) {
        viewModelScope.launch {
            repository.setExerciseSetCompletion(
                dayId = dayId,
                exerciseId = exerciseId,
                setNumber = setNumber,
                loadKg = loadKg.coerceAtLeast(0f),
                isCompleted = true
            )
        }
    }

    @Volatile
    private var restTimerEndRealtimeMs: Long = 0L

    fun startNinetySecondRestEngine(
        exerciseName: String,
        setNumber: Int,
        durationMillis: Long = uiState.value.profile.restDurationSeconds * 1000L
    ) {
        restTimerJob?.cancel()
        val safeDuration = durationMillis.coerceAtLeast(1_000L)
        restTimerEndRealtimeMs = android.os.SystemClock.elapsedRealtime() + safeDuration
        _restTimerState.value = RestTimerState(
            isActive = true,
            remainingMillis = safeDuration,
            totalMillis = safeDuration,
            exerciseName = exerciseName,
            setNumber = setNumber,
            completedAlertActive = false
        )

        restTimerJob = viewModelScope.launch {
            var lastWholeSecond = (safeDuration / 1000L).toInt()
            while (true) {
                val nextRemaining = (restTimerEndRealtimeMs - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                val currentWholeSecond = ((nextRemaining + 999L) / 1000L).toInt()

                if (currentWholeSecond != lastWholeSecond && currentWholeSecond in 1..3) {
                    TacticalAudioHaptics.triggerCountdownTick(appContext)
                    TacticalAudioHaptics.triggerCountdownVoice(appContext, currentWholeSecond)
                }
                lastWholeSecond = currentWholeSecond

                _restTimerState.update { state ->
                    state.copy(remainingMillis = nextRemaining)
                }
                if (nextRemaining <= 0L) break
                delay(100L)
            }
            TacticalAudioHaptics.triggerRestCompleteAlarm(appContext)
            TacticalAudioHaptics.triggerRestCompleteVoice(appContext, exerciseName)
            _restTimerState.update { state ->
                state.copy(
                    remainingMillis = 0L,
                    completedAlertActive = true
                )
            }
        }
    }

    fun adjustRestTimerMillis(deltaMillis: Long) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val now = android.os.SystemClock.elapsedRealtime()
        val currentRem = (restTimerEndRealtimeMs - now).coerceAtLeast(0L)
        val adjusted = (currentRem + deltaMillis).coerceIn(0L, 300_000L)
        restTimerEndRealtimeMs = now + adjusted
        _restTimerState.update { state ->
            val newTotal = maxOf(state.totalMillis, adjusted)
            state.copy(
                remainingMillis = adjusted,
                totalMillis = newTotal,
                completedAlertActive = adjusted == 0L
            )
        }
    }

    fun forceCompleteRestTimerToZero() {
        restTimerJob?.cancel()
        TacticalAudioHaptics.triggerRestCompleteAlarm(appContext)
        _restTimerState.update { state ->
            state.copy(
                isActive = true,
                remainingMillis = 0L,
                completedAlertActive = true
            )
        }
    }

    fun dismissRestTimer() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        restTimerJob?.cancel()
        _restTimerState.value = RestTimerState(isActive = false)
    }

    // Home Dashboard: Daily Protein Progress & Compliance Actions
    fun addProteinGrams(deltaGrams: Int) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val current = uiState.value.profile.consumedProteinGrams
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        val updated = (current + deltaGrams).coerceIn(0, 400)
        viewModelScope.launch {
            repository.updateConsumedProteinGrams(updated, floor)
        }
    }

    fun setProteinGrams(grams: Int) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        viewModelScope.launch {
            repository.updateConsumedProteinGrams(grams.coerceIn(0, 400), floor)
        }
    }

    fun toggleSteps10k() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val next = !uiState.value.todayCompliance.steps10kReached
        viewModelScope.launch {
            repository.setSteps10kChecked(next)
        }
    }

    fun toggleZeroSugarZeroFried() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val next = !uiState.value.todayCompliance.zeroSugarZeroFried
        viewModelScope.launch {
            repository.setZeroLiquidSugarChecked(next)
        }
    }

    fun toggleProteinFloorLocked() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        val currentlyLocked = uiState.value.todayCompliance.proteinFloorLocked
        val nextGrams = if (currentlyLocked) 0 else floor
        viewModelScope.launch {
            repository.updateConsumedProteinGrams(nextGrams, floor)
        }
    }

    fun selectTrainingEnvironment(environment: com.example.data.local.TrainingEnvironment) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.setTrainingEnvironment(environment)
        }
    }

    fun toggleTemporaryTodayEnvironment() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val profile = uiState.value.profile
        val nextOverride = if (profile.isTodayEnvironmentOverridden) {
            null
        } else {
            if (profile.permanentTrainingEnvironment == com.example.data.local.TrainingEnvironment.GYM) {
                com.example.data.local.TrainingEnvironment.HOME
            } else {
                com.example.data.local.TrainingEnvironment.GYM
            }
        }
        viewModelScope.launch {
            repository.setTemporaryTodayEnvironmentOverride(nextOverride)
        }
    }

    fun togglePreWaterElectrolyte() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val next = !uiState.value.profile.preWaterElectrolyteChecked
        viewModelScope.launch {
            repository.setPreWaterElectrolyteChecked(next)
        }
    }

    fun togglePreProteinCarb() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val next = !uiState.value.profile.preProteinCarbChecked
        viewModelScope.launch {
            repository.setPreProteinCarbChecked(next)
        }
    }

    fun togglePreEquipmentScouted() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val next = !uiState.value.profile.preEquipmentScoutedChecked
        viewModelScope.launch {
            repository.setPreEquipmentScoutedChecked(next)
        }
    }

    fun togglePostWorkoutProtein40g() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val next = !uiState.value.profile.postWorkoutProtein40gChecked
        val currentProtein = uiState.value.profile.consumedProteinGrams
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        viewModelScope.launch {
            repository.setPostWorkoutProtein40gChecked(next)
            val delta = if (next) 40 else -40
            repository.updateConsumedProteinGrams((currentProtein + delta).coerceIn(0, 400), floor)
        }
    }

    fun toggleKitchenClosedBy8pm() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val next = !uiState.value.todayCompliance.kitchenClosedBy8pm
        viewModelScope.launch {
            repository.setKitchenClosedBy8pmChecked(next)
        }
    }

    fun logMealProtein(mealTag: String, grams: Int) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        viewModelScope.launch {
            repository.logMealProtein(mealTag, grams, floor)
        }
    }

    fun addFoodItemProtein(foodName: String, grams: Int) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        viewModelScope.launch {
            repository.addFoodTableProtein(grams, floor)
            _dispatchBannerMessage.value = "+${grams}g protein logged ($foodName)"
        }
    }

    fun logFoodCatalogEntry(
        foodId: String,
        foodName: String,
        proteinGrams: Int,
        caloriesKcal: Int
    ) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        viewModelScope.launch {
            repository.recordFoodIntakeDelta(
                foodId = foodId,
                proteinDelta = proteinGrams,
                caloriesDelta = caloriesKcal,
                itemCountDelta = 1,
                dailyFloorGrams = floor
            )
        }
    }

    fun undoFoodCatalogEntry(
        foodId: String,
        proteinGrams: Int,
        caloriesKcal: Int
    ) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        viewModelScope.launch {
            repository.recordFoodIntakeDelta(
                foodId = foodId,
                proteinDelta = -proteinGrams,
                caloriesDelta = -caloriesKcal,
                itemCountDelta = -1,
                dailyFloorGrams = floor
            )
        }
    }

    fun selectSupplementPreference(preference: com.example.domain.SupplementPreference) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateSupplementPreference(preference)
        }
    }

    fun toggleCreatine5g() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val next = !uiState.value.profile.creatine5gChecked
        viewModelScope.launch {
            repository.setCreatine5gChecked(next)
        }
    }

    fun toggleZeroCandySweets() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val next = !uiState.value.profile.zeroCandySweetsChecked
        viewModelScope.launch {
            repository.setZeroCandySweetsChecked(next)
        }
    }

    fun toggleZeroFriedJunk() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val next = !uiState.value.profile.zeroFriedJunkChecked
        viewModelScope.launch {
            repository.setZeroFriedJunkChecked(next)
        }
    }

    fun recordCravingDefeated(swapProteinGrams: Int = 0) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        TacticalAudioHaptics.triggerCravingDefeatedVoice(appContext)
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        viewModelScope.launch {
            repository.incrementCravingsDefeated()
            if (swapProteinGrams > 0) {
                repository.addFoodTableProtein(swapProteinGrams, floor)
            }
            _dispatchBannerMessage.value = if (swapProteinGrams > 0) {
                "Craving defeated! +${swapProteinGrams}g clean swap logged"
            } else {
                "Craving defeated! Clean streak protected"
            }
        }
    }

    fun updateSelectedShapeCardIds(startCardId: String?, goalCardId: String?) {
        viewModelScope.launch {
            repository.updateSelectedShapeCardIds(startCardId, goalCardId)
        }
    }

    fun addWater500ml() {
        addWaterMl(500)
    }

    fun addWaterMl(ml: Int) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        viewModelScope.launch {
            repository.addWaterMilliliters(ml)
        }
    }

    fun resetWater() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.resetWaterMilliliters()
        }
    }

    fun resetDailyNutrition() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.resetDailyNutrition()
        }
    }

    fun toggleVoiceCoach() {
        setVoiceCoachEnabled(!uiState.value.profile.voiceCoachEnabled)
    }

    fun setVoiceCoachEnabled(enabled: Boolean) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        TacticalAudioHaptics.isVoiceCoachMuted = !enabled
        viewModelScope.launch {
            repository.setVoiceCoachEnabled(enabled)
        }
    }

    fun setSettingsInitialTab(tabIndex: Int) {
        _settingsInitialTab.value = tabIndex.coerceIn(0, 1)
    }

    fun selectAppLanguage(language: AppLanguage) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        ApexNotificationScheduler.setAppLanguageCodeInPrefs(appContext, language.code)
        viewModelScope.launch {
            repository.updateAppLanguageCode(language.code)
        }
    }

    fun setMeasurementsKnown(known: Boolean) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val currentProfile = uiState.value.profile
        viewModelScope.launch {
            repository.setMeasurementsKnown(known)
            if (!known) {
                val (estW, estH) = CalibrationCalculator.estimateBaselineFromVisualShape(
                    startingShapeId = currentProfile.selectedStartingShapeCardId,
                    sex = currentProfile.biologicalSex
                )
                repository.updateBiometrics(estW, estH, currentProfile.age)
            }
        }
    }

    fun selectVisualStartingBody(
        shapeId: String,
        bracket: CurrentBfBracket,
        goalIdToKeep: String? = null
    ) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val currentProfile = uiState.value.profile
        viewModelScope.launch {
            repository.updateCurrentBracket(bracket)
            repository.updateSelectedShapeCardIds(shapeId, goalIdToKeep)
            if (!currentProfile.measurementsKnown) {
                val (estW, estH) = CalibrationCalculator.estimateBaselineFromVisualShape(
                    startingShapeId = shapeId,
                    sex = currentProfile.biologicalSex
                )
                repository.updateBiometrics(estW, estH, currentProfile.age)
            }
        }
    }

    fun selectExercisesPerDay(count: Int) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateExercisesPerDay(count)
        }
    }

    fun selectWorkoutIntensity(mode: WorkoutIntensityMode) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateWorkoutIntensity(mode)
        }
    }

    fun setAutoPlayWorkoutMusic(enabled: Boolean) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        WorkoutMusicEngine.setAutoPlayDuringSets(enabled)
        if (enabled) {
            WorkoutMusicEngine.setMusicAllowed(true)
        }
        viewModelScope.launch {
            repository.setAutoPlayWorkoutMusic(enabled)
        }
    }

    fun selectAudioCoachMode(mode: WorkoutAudioCoachMode) {
        TacticalAudioHaptics.isVoiceCoachMuted = !mode.voiceEnabled
        WorkoutMusicEngine.setMusicAllowed(mode.musicEnabled)
        WorkoutMusicEngine.setAutoPlayDuringSets(mode.musicEnabled)
        TacticalAudioHaptics.triggerClickPulse(appContext)
        if (!mode.musicEnabled) {
            WorkoutMusicEngine.stop()
        }
        viewModelScope.launch {
            repository.updateAudioCoachMode(mode)
        }
    }

    fun selectRestDurationSeconds(seconds: Int) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateRestDurationSeconds(seconds)
        }
    }

    fun setIncludeWarmupAndStretch(included: Boolean) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.setIncludeWarmupAndStretch(included)
        }
    }

    fun setUseMetricUnits(metric: Boolean) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.setUseMetricUnits(metric)
        }
    }

    fun setKeepScreenAwake(awake: Boolean) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.setKeepScreenAwake(awake)
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        TacticalAudioHaptics.isVibrationMuted = !enabled
        if (enabled) {
            TacticalAudioHaptics.triggerClickPulse(appContext)
        }
        viewModelScope.launch {
            repository.setVibrationEnabled(enabled)
        }
    }

    fun clearTodayDailyLogs() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.resetDailyNutrition()
            repository.setSteps10kChecked(false)
            repository.setZeroLiquidSugarChecked(false)
            repository.setKitchenClosedBy8pmChecked(false)
            _dispatchBannerMessage.value = "Today's daily logs cleared"
        }
    }

    fun resetAllAppProgress() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        WorkoutMusicEngine.stop()
        dismissRestTimer()
        _exerciseProgressionOffsets.value = emptyMap()
        _sessionExerciseWeights.value = emptyMap()
        _sessionNavState.value = WorkoutSessionNavState()
        viewModelScope.launch {
            repository.resetAllProgressData()
            repository.updateActiveCombatDay(0)
            _dispatchBannerMessage.value = null
        }
    }

    fun resetForFreshBeginning() {
        WorkoutMusicEngine.stop()
        dismissRestTimer()
        _exerciseProgressionOffsets.value = emptyMap()
        _sessionExerciseWeights.value = emptyMap()
        _sessionNavState.value = WorkoutSessionNavState()
        _dispatchBannerMessage.value = null
        viewModelScope.launch {
            repository.resetAllProgressData()
            repository.updateActiveCombatDay(0)
        }
    }

    fun submitWeeklyAudit(dryWeightKg: Float, navelCm: Float) {
        submitWeeklyCheckIn(
            dryWeightKg = dryWeightKg,
            navelCm = navelCm,
            feelTag = "WEEKLY CHECK-IN",
            syncBodyweight = true
        )
    }

    fun submitWeeklyCheckIn(
        dryWeightKg: Float,
        navelCm: Float,
        feelTag: String,
        syncBodyweight: Boolean = true
    ) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        viewModelScope.launch {
            repository.logWeeklyAudit(
                morningDryWeightKg = dryWeightKg,
                navelCircumferenceCm = navelCm,
                auditTag = feelTag,
                syncBodyweight = syncBodyweight
            )
            _dispatchBannerMessage.value = "Weekly check-in saved"
        }
    }

    fun simulateStagnationScenario() {
        TacticalAudioHaptics.triggerRestCompleteAlarm(appContext)
        val weight = uiState.value.profile.bodyweightKg
        val currentWaist = uiState.value.weeklyAudits.firstOrNull()?.navelCircumferenceCm ?: 92.0f
        viewModelScope.launch {
            repository.simulateFourteenDayStagnation(
                currentWeightKg = weight,
                stalledWaistCm = currentWaist
            )
        }
    }

    fun logProgressiveDropScenario() {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val latestWeight = uiState.value.weeklyAudits.firstOrNull()?.morningDryWeightKg
            ?: uiState.value.profile.bodyweightKg
        val latestWaist = uiState.value.weeklyAudits.firstOrNull()?.navelCircumferenceCm ?: 92.0f
        viewModelScope.launch {
            repository.logWeeklyAudit(
                morningDryWeightKg = (latestWeight - 0.5f).coerceAtLeast(50f),
                navelCircumferenceCm = (latestWaist - 0.7f).coerceAtLeast(65f),
                auditTag = "PROGRESSIVE DROP"
            )
        }
    }

    fun deleteAuditEntry(id: Long) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.deleteWeeklyAudit(id)
        }
    }

    fun toggleBackgroundAlarms(armed: Boolean) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        viewModelScope.launch {
            repository.setAlarmsArmed(armed)
            ApexNotificationScheduler.setArmedInPrefs(appContext, armed)
            val profile = uiState.value.profile
            if (armed) {
                syncProfileRemindersToScheduler(profile)
                ApexNotificationScheduler.scheduleAllDailyOperations(appContext)
                val formatted = ApexNotificationScheduler.formatTime(
                    profile.workoutReminderHour,
                    profile.workoutReminderMinute,
                    profile.use24HourClock
                )
                val countdown = ApexNotificationScheduler.formatCountdownUntil(
                    ApexNotificationScheduler.computeNextTriggerMillis(
                        profile.workoutReminderHour,
                        profile.workoutReminderMinute
                    )
                )
                _dispatchBannerMessage.value = "Workout alarm armed for $formatted ($countdown)"
            } else {
                ApexNotificationScheduler.cancelAllDailyOperations(appContext)
                _dispatchBannerMessage.value = "Workout alarm off"
            }
        }
    }

    fun updateCustomReminder(
        checkpointId: Int,
        hourOfDay: Int,
        minute: Int,
        enabled: Boolean
    ) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val safeH = ((hourOfDay % 24) + 24) % 24
        val safeM = ((minute % 60) + 60) % 60
        viewModelScope.launch {
            val profile = uiState.value.profile
            repository.updateReminderSchedule(checkpointId, safeH, safeM, enabled)
            // Always sync the other two checkpoints from profile first so stale SharedPreferences
            // flags (like an old Morning Check-In) can never fire unexpectedly.
            syncProfileRemindersToScheduler(profile)
            ApexNotificationScheduler.saveCustomCheckpointConfig(appContext, checkpointId, safeH, safeM, enabled)
            if (enabled || profile.backgroundAlarmsArmed) {
                if (!profile.backgroundAlarmsArmed && enabled) {
                    repository.setAlarmsArmed(true)
                }
                ApexNotificationScheduler.setArmedInPrefs(appContext, true)
                ApexNotificationScheduler.scheduleAllDailyOperations(appContext)
            }
            val formatted = ApexNotificationScheduler.formatTime(safeH, safeM, profile.use24HourClock)
            val countdown = ApexNotificationScheduler.formatCountdownUntil(
                ApexNotificationScheduler.computeNextTriggerMillis(safeH, safeM)
            )
            _dispatchBannerMessage.value = if (enabled) {
                if (!ApexNotificationScheduler.canScheduleExactAlarms(appContext)) {
                    "Alarm set for $formatted ($countdown) — allow Exact Alarms below for on-time ringing"
                } else {
                    "Alarm set for $formatted • rings $countdown"
                }
            } else {
                "Reminder turned off"
            }
        }
    }

    fun setLoudAlarmMode(enabled: Boolean) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.setLoudAlarmMode(enabled)
            ApexNotificationScheduler.setLoudAlarmModeInPrefs(appContext, enabled)
            _dispatchBannerMessage.value = if (enabled) {
                "Loud ringing alarm mode active"
            } else {
                "Quiet notification mode active"
            }
        }
    }

    fun setPersistentAlarmNagEnabled(enabled: Boolean) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.setPersistentAlarmNagEnabled(enabled)
            ApexNotificationScheduler.setPersistentNagEnabledInPrefs(appContext, enabled)
            _dispatchBannerMessage.value = if (enabled) {
                "Relentless Coach Alarm ON — voice callouts, 2-tap dismiss & 3x follow-up active"
            } else {
                "Standard single-ring alarm mode active"
            }
        }
    }

    fun setUse24HourClock(use24Hour: Boolean) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.setUse24HourClock(use24Hour)
            ApexNotificationScheduler.setUse24HourClockInPrefs(appContext, use24Hour)
            _dispatchBannerMessage.value = if (use24Hour) {
                "Clock format set to 24-hour (e.g. 21:00)"
            } else {
                "Clock format set to 12-hour (e.g. 09:00 PM)"
            }
        }
    }

    fun setAlarmSnoozeMinutes(minutes: Int) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val safe = minutes.coerceIn(5, 30)
        viewModelScope.launch {
            repository.setAlarmSnoozeMinutes(safe)
            ApexNotificationScheduler.setSnoozeMinutesInPrefs(appContext, safe)
            _dispatchBannerMessage.value = "Alarm snooze set to $safe min"
        }
    }

    fun setCustomAlarmTone(uriString: String, title: String) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val cleanTitle = title.trim().ifBlank { "Default Alarm Sound" }
        viewModelScope.launch {
            repository.setCustomAlarmTone(uriString, cleanTitle)
            repository.setAlarmSoundSource(AlarmSoundSource.PHONE_RINGTONE)
            ApexNotificationScheduler.setCustomAlarmToneInPrefs(appContext, uriString, cleanTitle)
            ApexNotificationScheduler.setAlarmSoundSourceInPrefs(appContext, AlarmSoundSource.PHONE_RINGTONE)
            _dispatchBannerMessage.value = "Phone ringtone selected: $cleanTitle"
        }
    }

    fun setCustomAlarmAudioFile(uriString: String, title: String) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val cleanTitle = title.trim().ifBlank { "Custom Audio Track" }
        viewModelScope.launch {
            repository.setCustomAlarmTone(uriString, cleanTitle)
            repository.setAlarmSoundSource(AlarmSoundSource.DEVICE_AUDIO_FILE)
            ApexNotificationScheduler.setCustomAlarmToneInPrefs(appContext, uriString, cleanTitle)
            ApexNotificationScheduler.setAlarmSoundSourceInPrefs(appContext, AlarmSoundSource.DEVICE_AUDIO_FILE)
            _dispatchBannerMessage.value = "Alarm audio file selected: $cleanTitle"
        }
    }

    fun setAlarmSoundSource(source: AlarmSoundSource) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.setAlarmSoundSource(source)
            ApexNotificationScheduler.setAlarmSoundSourceInPrefs(appContext, source)
            _dispatchBannerMessage.value = when (source) {
                AlarmSoundSource.PERSONA_SOUNDSCAPE ->
                    "Alarm sound: Clean Built-in Pulse"
                AlarmSoundSource.PHONE_RINGTONE ->
                    "Alarm sound: Phone Alarm Ringtone"
                AlarmSoundSource.DEVICE_AUDIO_FILE ->
                    "Alarm sound: Custom Audio / MP3"
            }
        }
    }

    fun setCoachPersona(persona: CoachPersona) {
        if (!ApexMonetizationEngine.isPersonaUnlocked(persona, uiState.value.profile.apexPlanTier)) {
            openProPaywall(ApexProFeatureGate.PREMIUM_COACH_PERSONAS)
            return
        }
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val gender = uiState.value.profile.coachVoiceGender
        TacticalAudioHaptics.syncCoachPersonaProfile(persona, gender)
        viewModelScope.launch {
            repository.setCoachPersona(persona)
            ApexNotificationScheduler.setCoachPersonaInPrefs(appContext, persona)
            _dispatchBannerMessage.value = "Coach voice set to ${persona.title}"
        }
    }

    fun setCoachVoiceGender(gender: CoachVoiceGender) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val persona = uiState.value.profile.coachPersona
        TacticalAudioHaptics.syncCoachPersonaProfile(persona, gender)
        viewModelScope.launch {
            repository.setCoachVoiceGender(gender)
            ApexNotificationScheduler.setCoachVoiceGenderInPrefs(appContext, gender)
            _dispatchBannerMessage.value = "Coach voice set to ${gender.label}"
        }
    }

    fun previewCoachPersona(persona: CoachPersona, gender: CoachVoiceGender) {
        if (!ApexMonetizationEngine.isPersonaUnlocked(persona, uiState.value.profile.apexPlanTier)) {
            openProPaywall(ApexProFeatureGate.PREMIUM_COACH_PERSONAS)
            return
        }
        TacticalAudioHaptics.triggerClickPulse(appContext)
        TacticalAudioHaptics.previewCoachPersona(
            context = appContext,
            persona = persona,
            gender = gender,
            userName = uiState.value.profile.userFirstName
        )
        _dispatchBannerMessage.value = "Previewing ${persona.title} (${gender.label})..."
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateAppThemeMode(mode)
            _dispatchBannerMessage.value = when (mode) {
                AppThemeMode.SYSTEM -> "Appearance: Follow system theme"
                AppThemeMode.LIGHT -> "Appearance: Clean Light Studio"
                AppThemeMode.DARK -> "Appearance: Obsidian Dark"
            }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val snapshot = uiState.value.profile
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val json = ApexBackupManager.exportBackupJson(snapshot)
                appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                    stream.flush()
                } ?: error("Could not open selected destination file.")
                snapshot.workoutHistory.size to snapshot.exerciseLastLogs.size
            }
            withContext(Dispatchers.Main) {
                _dispatchBannerMessage.value = result.fold(
                    onSuccess = { (workouts, logs) ->
                        "Backup saved ($workouts workouts, $logs lift logs)"
                    },
                    onFailure = { err ->
                        "Backup export failed: ${err.message ?: "Unable to write file"}"
                    }
                )
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val raw = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Could not read selected backup file.")
                val bundle = ApexBackupManager.parseBackupJson(raw).getOrThrow()
                repository.applyRestoredBackup(bundle)
                ApexNotificationScheduler.setCoachPersonaInPrefs(appContext, bundle.coachPersona)
                ApexNotificationScheduler.setCoachVoiceGenderInPrefs(appContext, bundle.coachVoiceGender)
                ApexNotificationScheduler.setAlarmSoundSourceInPrefs(appContext, bundle.alarmSoundSource)
                ApexNotificationScheduler.setLoudAlarmModeInPrefs(appContext, bundle.loudAlarmModeEnabled)
                ApexNotificationScheduler.setPersistentNagEnabledInPrefs(appContext, bundle.persistentAlarmNagEnabled)
                ApexNotificationScheduler.setUse24HourClockInPrefs(appContext, bundle.use24HourClock)
                ApexNotificationScheduler.setSnoozeMinutesInPrefs(appContext, bundle.alarmSnoozeMinutes)
                bundle
            }
            withContext(Dispatchers.Main) {
                _dispatchBannerMessage.value = result.fold(
                    onSuccess = { bundle ->
                        "Backup restored (${bundle.workoutHistory.size} workouts, ${bundle.exerciseLastLogs.size} lift logs)"
                    },
                    onFailure = { err ->
                        "Restore failed: ${err.message ?: "Invalid backup file"}"
                    }
                )
            }
        }
    }

    fun clearExerciseCache(onCleared: (Long) -> Unit = {}) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch(Dispatchers.IO) {
            val freed = GifImageLoader.clearExerciseCache(appContext)
            val remaining = GifImageLoader.getDiskCacheSizeBytes(appContext)
            withContext(Dispatchers.Main) {
                onCleared(remaining)
                _dispatchBannerMessage.value = if (freed > 0L) {
                    "Cleared ${GifImageLoader.formatCacheSize(freed)} of cached exercise previews"
                } else {
                    "Exercise preview cache is already empty"
                }
            }
        }
    }

    fun scheduleQuickBackgroundTestAlarm(delaySeconds: Int = 15) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        syncProfileRemindersToScheduler(uiState.value.profile)
        val triggerAt = ApexNotificationScheduler.scheduleQuickTestAlarmInSeconds(
            context = appContext,
            delaySeconds = delaySeconds
        )
        _dispatchBannerMessage.value = if (triggerAt > 0L) {
            "Background test armed! Leave the app or lock your phone — alarm rings in ${delaySeconds}s."
        } else {
            "Could not arm background test alarm. Check Exact Alarm permission below."
        }
    }

    private fun syncProfileRemindersToScheduler(profile: CalibrationProfileState) {
        ApexNotificationScheduler.saveCustomCheckpointConfig(
            appContext,
            ApexNotificationScheduler.ID_MORNING_PROTEIN,
            profile.morningReminderHour,
            profile.morningReminderMinute,
            profile.morningReminderEnabled
        )
        ApexNotificationScheduler.saveCustomCheckpointConfig(
            appContext,
            ApexNotificationScheduler.ID_WORKOUT_TIME,
            profile.workoutReminderHour,
            profile.workoutReminderMinute,
            profile.workoutReminderEnabled
        )
        ApexNotificationScheduler.saveCustomCheckpointConfig(
            appContext,
            ApexNotificationScheduler.ID_EVENING_RESET,
            profile.eveningReminderHour,
            profile.eveningReminderMinute,
            profile.eveningReminderEnabled
        )
        ApexNotificationScheduler.setLoudAlarmModeInPrefs(appContext, profile.loudAlarmModeEnabled)
        ApexNotificationScheduler.setPersistentNagEnabledInPrefs(appContext, profile.persistentAlarmNagEnabled)
        ApexNotificationScheduler.setUse24HourClockInPrefs(appContext, profile.use24HourClock)
        ApexNotificationScheduler.setSnoozeMinutesInPrefs(appContext, profile.alarmSnoozeMinutes)
        ApexNotificationScheduler.setCustomAlarmToneInPrefs(
            appContext,
            profile.customAlarmToneUri,
            profile.customAlarmToneTitle
        )
        ApexNotificationScheduler.setAlarmSoundSourceInPrefs(appContext, profile.alarmSoundSource)
        ApexNotificationScheduler.setCoachPersonaInPrefs(appContext, profile.coachPersona)
        ApexNotificationScheduler.setCoachVoiceGenderInPrefs(appContext, profile.coachVoiceGender)
    }

    fun testFireCheckpointDispatch(checkpoint: OperationalCheckpoint) {
        syncProfileRemindersToScheduler(uiState.value.profile)
        val posted = ApexNotificationScheduler.triggerAlarmOrNotification(appContext, checkpoint)
        _dispatchBannerMessage.value = if (posted) {
            if (uiState.value.profile.loudAlarmModeEnabled) {
                "Ringing test alarm (${checkpoint.timeLabel})..."
            } else {
                "Reminder sent: ${checkpoint.timeLabel} • ${checkpoint.title}"
            }
        } else {
            "Allow notifications to preview alerts (${checkpoint.timeLabel})"
        }
    }

    fun recordWorkoutEffortFeedback(
        workoutTitle: String,
        targetMuscle: String,
        rating: com.example.domain.WorkoutFeedbackRating
    ): String {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val profile = uiState.value.profile
        val group = com.example.domain.ExerciseResearchMatrix.inferMuscleGroup(workoutTitle, targetMuscle)
        val currentEffective = com.example.domain.ExerciseResearchMatrix.resolveEffectiveLevel(
            globalLevel = profile.experienceLevel,
            muscleGroup = group,
            perMuscleOverrides = profile.muscleDifficultyOverrides
        )
        val currentStreak = profile.muscleMasteryStreaks[group.id] ?: 0
        val outcome = com.example.domain.ApexCoachIntelligence.evaluateMasteryAfterSession(
            muscleGroup = group,
            currentLevel = currentEffective,
            currentStreak = currentStreak,
            feedbackRating = rating
        )
        viewModelScope.launch {
            repository.updateMuscleMasteryAndOverride(
                muscleGroupId = group.id,
                level = outcome.updatedLevel,
                newStreakCount = outcome.newStreakCount,
                feedbackNote = outcome.coachMessage
            )
            if (group == com.example.domain.MuscleGroupKey.FULL_BODY && outcome.updatedLevel != profile.experienceLevel) {
                repository.updateExperienceLevel(outcome.updatedLevel)
            }
            _dispatchBannerMessage.value = outcome.coachMessage
        }
        return outcome.coachMessage
    }

    fun selectDailyReadiness(readiness: com.example.domain.DailyReadinessState) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.updateDailyReadiness(readiness)
            _dispatchBannerMessage.value = "Today's coach tuned for ${readiness.shortLabel} readiness"
        }
    }

    fun clearSessionPrEvents() {
        _sessionPrEvents.value = emptyList()
    }

    fun recordExercisePerformanceLog(
        exerciseName: String,
        loadKg: Float,
        repsOrSeconds: Int,
        isTimedSeconds: Boolean
    ) {
        val normKey = com.example.domain.ApexCoachIntelligence.normalizeExerciseKey(exerciseName)
        if (normKey.isBlank() || repsOrSeconds <= 0) return
        val safeLoad = loadKg.coerceAtLeast(0f)
        if (safeLoad > 0f) {
            _sessionExerciseWeights.update { current ->
                current + (normKey to safeLoad)
            }
        }
        val profile = uiState.value.profile
        val todayIso = repository.todayIso()
        val existingPr = profile.exercisePrRecords[normKey]
        val (updatedPr, breakthrough) = WorkoutPerformanceEngine.evaluateSetForPr(
            exerciseName = exerciseName,
            normalizedKey = normKey,
            weightKg = safeLoad,
            repsOrSeconds = repsOrSeconds,
            isTimedSeconds = isTimedSeconds,
            dateIso = todayIso,
            existingPr = existingPr,
            useMetricUnits = profile.useMetricUnits
        )
        if (breakthrough != null) {
            _sessionPrEvents.update { existing ->
                val withoutDup = existing.filterNot { it.normalizedKey == breakthrough.normalizedKey }
                listOf(breakthrough) + withoutDup
            }
            TacticalAudioHaptics.triggerPrCelebrationVoice(
                context = appContext,
                exerciseName = exerciseName,
                newBestLabel = breakthrough.newBestLabel,
                userName = profile.userFirstName
            )
            _dispatchBannerMessage.value = "NEW PR • $exerciseName: ${breakthrough.newBestLabel} (${breakthrough.improvementTag})"
        }
        viewModelScope.launch {
            repository.recordExerciseLastPerformance(
                com.example.domain.ExerciseLastLog(
                    normalizedKey = normKey,
                    loadKg = safeLoad,
                    repsOrSeconds = repsOrSeconds,
                    isTimedSeconds = isTimedSeconds,
                    dateIso = todayIso
                )
            )
            if (!isTimedSeconds) {
                repository.recordStrengthCurvePoint(
                    com.example.domain.StrengthCurvePoint(
                        dateIso = todayIso,
                        exerciseKey = normKey,
                        weightKg = safeLoad,
                        reps = repsOrSeconds.coerceAtLeast(1),
                        estimated1RmKg = com.example.domain.ApexRetentionEngines.estimate1RmKg(
                            safeLoad,
                            repsOrSeconds
                        )
                    )
                )
            }
            if (updatedPr != null) {
                repository.recordExercisePrRecord(updatedPr)
            }
        }
    }

    fun savePermanentExerciseSwap(originalExerciseName: String, replacementExerciseName: String) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val key = com.example.domain.ExerciseResearchMatrix.normalizeSwapKey(originalExerciseName)
        viewModelScope.launch {
            repository.savePermanentExerciseSwap(key, replacementExerciseName)
            _dispatchBannerMessage.value = "Saved swap: Always use $replacementExerciseName"
        }
    }

    fun clearPermanentExerciseSwaps() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.clearPermanentExerciseSwaps()
            _dispatchBannerMessage.value = "All saved exercise swaps reset to default"
        }
    }

    fun completeChallengeRestDay(challengeId: String, dayNumber: Int, challengeTitle: String) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        viewModelScope.launch {
            repository.markChallengeDayCompleted(challengeId, dayNumber)
            val nowMs = System.currentTimeMillis()
            repository.appendWorkoutHistoryRecord(
                WorkoutHistoryRecord(
                    id = "rest_${challengeId}_d${dayNumber}_$nowMs",
                    dateIso = repository.todayIso(),
                    epochMs = nowMs,
                    title = "$challengeTitle • Day $dayNumber Recovery",
                    durationMinutes = 8,
                    setsCompleted = 1,
                    estimatedKcal = 35
                )
            )
            _dispatchBannerMessage.value = "Recovery logged — Day ${dayNumber + 1} is now unlocked!"
        }
    }

    fun setAlarmDismissMission(mission: com.example.domain.AlarmDismissMission) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        ApexNotificationScheduler.setAlarmDismissMissionInPrefs(appContext, mission)
        viewModelScope.launch {
            repository.updateAlarmDismissMission(mission)
            _dispatchBannerMessage.value = "Wake-up alarm mission: ${mission.title}"
        }
    }

    fun saveCustomGoToMeal(
        name: String,
        proteinGrams: Int,
        caloriesKcal: Int,
        mealSlot: String
    ) {
        val cleanName = name.trim().take(38)
        if (cleanName.isBlank()) return
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val meal = com.example.domain.SavedGoToMeal(
            id = "meal_${System.currentTimeMillis()}",
            name = cleanName,
            proteinGrams = proteinGrams.coerceIn(0, 250),
            caloriesKcal = caloriesKcal.coerceIn(0, 3000),
            mealSlot = mealSlot.ifBlank { "Meal" }
        )
        viewModelScope.launch {
            repository.saveGoToMeal(meal)
            _dispatchBannerMessage.value = "Saved go-to meal: ${meal.name} (${meal.proteinGrams}g P)"
        }
    }

    fun deleteGoToMeal(mealId: String) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.deleteGoToMeal(mealId)
        }
    }

    fun logSavedGoToMeal(meal: com.example.domain.SavedGoToMeal) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        viewModelScope.launch {
            repository.recordFoodIntakeDelta(
                foodId = meal.id,
                proteinDelta = meal.proteinGrams,
                caloriesDelta = meal.caloriesKcal,
                itemCountDelta = 1,
                dailyFloorGrams = floor
            )
            _dispatchBannerMessage.value = "Logged ${meal.name} (+${meal.proteinGrams}g P • ${meal.caloriesKcal} kcal)"
        }
    }

    fun logProteinGapSuggestion(suggestion: com.example.domain.ProteinGapSuggestion) {
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        val floor = uiState.value.gapReport.dailyProteinFloorGrams
        viewModelScope.launch {
            repository.recordFoodIntakeDelta(
                foodId = suggestion.id,
                proteinDelta = suggestion.proteinGrams,
                caloriesDelta = suggestion.caloriesKcal,
                itemCountDelta = 1,
                dailyFloorGrams = floor
            )
            _dispatchBannerMessage.value = "Protein gap closed: +${suggestion.proteinGrams}g (${suggestion.title})"
        }
    }

    fun importProgressPhotoFromUri(uri: android.net.Uri, label: String = "") {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        val currentWeight = uiState.value.profile.bodyweightKg
        viewModelScope.launch {
            val saved = repository.addProgressPhotoFromUri(
                uri = uri,
                weightKg = currentWeight,
                label = label.ifBlank { repository.todayIso() }
            )
            _dispatchBannerMessage.value = if (saved != null) {
                "Progress photo saved privately on device (${saved.dateIso})"
            } else {
                "Could not import selected photo"
            }
        }
    }

    fun deleteProgressPhoto(photoId: String) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.deleteProgressPhoto(photoId)
            _dispatchBannerMessage.value = "Progress photo removed"
        }
    }

    fun activateWeeklyStreakFreeze() {
        val profile = uiState.value.profile
        val todayIso = repository.todayIso()
        if (!com.example.domain.Sprint3IntelligenceEngine.isWeeklyStreakFreezeAvailable(profile.lastStreakFreezeIso, todayIso)) {
            val daysLeft = com.example.domain.Sprint3IntelligenceEngine.daysUntilNextStreakFreeze(profile.lastStreakFreezeIso, todayIso)
            _dispatchBannerMessage.value = "Weekly Streak Freeze refills in $daysLeft day${if (daysLeft == 1) "" else "s"}"
            return
        }
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        viewModelScope.launch {
            repository.activateWeeklyStreakFreeze(todayIso)
            _dispatchBannerMessage.value = "Streak Freeze armed for today — your streak is protected"
        }
    }

    fun consumeDailyEnergyOrOpenPaywall(amount: Int = 1): Boolean {
        return true
    }

    fun openProPaywall(highlightedFeature: ApexProFeatureGate? = null) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        _paywallHighlightedFeature.value = highlightedFeature
        _paywallVisible.value = true
        billingManager.clearStatusMessage()
        billingManager.startConnection()
    }

    fun dismissProPaywall(markOnboardingSeen: Boolean = false) {
        _paywallVisible.value = false
        _paywallHighlightedFeature.value = null
        billingManager.clearStatusMessage()
        val profile = uiState.value.profile
        val needsPersonaRevert = !profile.apexPlanTier.isPro &&
            !com.example.domain.ApexMonetizationEngine.isPersonaUnlocked(profile.coachPersona, profile.apexPlanTier)
        val needsMissionRevert = !profile.apexPlanTier.isPro &&
            !com.example.domain.ApexMonetizationEngine.isAlarmMissionUnlocked(profile.alarmDismissMission, profile.apexPlanTier)
        viewModelScope.launch {
            if (markOnboardingSeen) {
                repository.setHasSeenOnboardingPaywall(true)
            }
            if (needsPersonaRevert) {
                val safePersona = com.example.domain.ApexMonetizationEngine.fallbackFreePersona(profile.coachPersona)
                TacticalAudioHaptics.syncCoachPersonaProfile(safePersona, profile.coachVoiceGender)
                repository.setCoachPersona(safePersona)
                ApexNotificationScheduler.setCoachPersonaInPrefs(appContext, safePersona)
                _dispatchBannerMessage.value =
                    "Active coach set to ${safePersona.title} (Free) — upgrade anytime to unlock all 5 voices"
            }
            if (needsMissionRevert) {
                ApexNotificationScheduler.setAlarmDismissMissionInPrefs(
                    appContext,
                    com.example.domain.AlarmDismissMission.STANDARD_TAP
                )
                repository.updateAlarmDismissMission(com.example.domain.AlarmDismissMission.STANDARD_TAP)
            }
        }
    }

    fun launchBillingPurchase(activity: android.app.Activity, option: ApexBillingPlanOption) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        billingManager.launchPurchaseFlow(activity, option)
    }

    fun restoreBillingPurchases() {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        billingManager.refreshOwnedPurchases(showFeedbackIfNone = true)
    }

    fun recordSmartReviewPromptShown() {
        viewModelScope.launch {
            repository.recordReviewPromptDisplayed(System.currentTimeMillis())
        }
    }

    fun addBodyMeasurementEntry(
        waistCm: Float,
        chestCm: Float,
        armsCm: Float,
        thighsCm: Float
    ) {
        if (waistCm <= 0f) return
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        viewModelScope.launch {
            val todayIso = repository.todayIso()
            val entry = com.example.domain.BodyMeasurementEntry(
                id = "tape_${System.currentTimeMillis()}",
                dateIso = todayIso,
                waistCm = waistCm,
                chestCm = chestCm,
                armsCm = armsCm,
                thighsCm = thighsCm
            )
            repository.addBodyMeasurementEntry(entry)
            _dispatchBannerMessage.value = "Body tape measurements logged ($todayIso)"
        }
    }

    fun deleteBodyMeasurementEntry(entryId: String) {
        TacticalAudioHaptics.triggerClickPulse(appContext)
        viewModelScope.launch {
            repository.deleteBodyMeasurementEntry(entryId)
            _dispatchBannerMessage.value = "Measurement entry removed"
        }
    }

    fun logStrengthCurvePoint(
        exerciseName: String,
        weightKg: Float,
        reps: Int
    ) {
        val cleanName = exerciseName.trim()
        if (cleanName.isBlank()) return
        TacticalAudioHaptics.triggerSetLoggedPulse(appContext)
        viewModelScope.launch {
            val todayIso = repository.todayIso()
            val normalizedKey = com.example.domain.ApexCoachIntelligence.normalizeExerciseKey(cleanName)
            val est1Rm = com.example.domain.ApexRetentionEngines.estimate1RmKg(weightKg, reps)
            repository.recordStrengthCurvePoint(
                com.example.domain.StrengthCurvePoint(
                    dateIso = todayIso,
                    exerciseKey = normalizedKey,
                    weightKg = weightKg,
                    reps = reps.coerceAtLeast(1),
                    estimated1RmKg = est1Rm
                )
            )
            _dispatchBannerMessage.value = "Strength point saved for $cleanName"
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            val db = ApexDatabase.getInstance(appCtx)
            val prefs = CalibrationPreferencesRepository(appCtx)
            val repo = ApexRepository(db.apexDao(), prefs)
            return ApexViewModel(appCtx, repo) as T
        }
    }
}
