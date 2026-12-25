package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.system.ApexNotificationScheduler
import com.example.system.TacticalAudioHaptics
import com.example.system.WorkoutAlarmService
import com.example.system.WorkoutMusicEngine
import com.example.system.configureAppCheck
import com.example.ui.ApexNavDestination
import com.example.ui.ApexRoutes
import com.example.ui.ApexViewModel
import com.example.ui.WorkoutOriginPage
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.screens.CalibrationGapScreen
import com.example.ui.screens.CombatDeckScreen
import com.example.ui.screens.FoodIntelligenceScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.PlanCalibrationHubScreen
import com.example.ui.screens.ReportProgressScreen
import com.example.ui.theme.ApexProtocolTheme
import com.example.ui.theme.HomeBackground
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftPillSurface
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate

private object ApexEngineRoutes {
    const val ROUTE_DASHBOARD = ApexRoutes.ROUTE_HOME_DASHBOARD
    const val ROUTE_ACTIVE_SESSION = ApexRoutes.ROUTE_ACTIVE_WORKOUT_COACH
    const val ROUTE_FOOD_GUIDE = "food_guide"
    const val ROUTE_PROGRESS_LEDGER = "progress_ledger"
    const val ROUTE_SETTINGS_HUB = ApexRoutes.ROUTE_BODY_CALIBRATION
}

class MainActivity : ComponentActivity() {
    private val openWorkoutFromAlarmState = mutableStateOf(false)
    private val openRemindersFromAlarmState = mutableStateOf(false)

    private fun handleAlarmLaunchIntent(intent: android.content.Intent?) {
        if (intent == null) return
        val checkpointId = intent.getIntExtra(
            ApexNotificationScheduler.EXTRA_CHECKPOINT_ID,
            ApexNotificationScheduler.ID_WORKOUT_TIME
        )
        if (intent.getBooleanExtra(WorkoutAlarmActivity.EXTRA_OPEN_WORKOUT_FROM_ALARM, false)) {
            ApexNotificationScheduler.cancelPendingFollowUpNags(this, checkpointId)
            WorkoutAlarmService.stopRinging(this)
            openWorkoutFromAlarmState.value = true
        }
        if (intent.getBooleanExtra(WorkoutAlarmActivity.EXTRA_OPEN_REMINDERS_FROM_ALARM, false)) {
            ApexNotificationScheduler.cancelPendingFollowUpNags(this, checkpointId)
            WorkoutAlarmService.stopRinging(this)
            openRemindersFromAlarmState.value = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        handleAlarmLaunchIntent(intent)
        setContent {
            val context = LocalContext.current
            val viewModel: ApexViewModel = viewModel(
                factory = ApexViewModel.Factory(context)
            )
            val uiStateForTheme by viewModel.uiState.collectAsStateWithLifecycle()
            ApexProtocolTheme(themeMode = uiStateForTheme.profile.appThemeMode) {
                ApexProtocolApp(
                    viewModel = viewModel,
                    openWorkoutFromAlarm = openWorkoutFromAlarmState.value,
                    onConsumedOpenWorkoutFromAlarm = { openWorkoutFromAlarmState.value = false },
                    openRemindersFromAlarm = openRemindersFromAlarmState.value,
                    onConsumedOpenRemindersFromAlarm = { openRemindersFromAlarmState.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAlarmLaunchIntent(intent)
    }

    override fun onStop() {
        if (WorkoutMusicEngine.state.value.isPlaying) {
            WorkoutMusicEngine.stop()
        }
        TacticalAudioHaptics.stopActiveSessionAudio()
        super.onStop()
    }

    override fun onDestroy() {
        if (WorkoutMusicEngine.state.value.isPlaying) {
            WorkoutMusicEngine.stop()
        }
        TacticalAudioHaptics.stopActiveSessionAudio()
        super.onDestroy()
    }
}

@Composable
fun ApexProtocolApp(
    viewModel: ApexViewModel,
    openWorkoutFromAlarm: Boolean = false,
    onConsumedOpenWorkoutFromAlarm: () -> Unit = {},
    openRemindersFromAlarm: Boolean = false,
    onConsumedOpenRemindersFromAlarm: () -> Unit = {}
) {
    val context = LocalContext.current
    val onboardingPrefs = remember(context) {
        context.getSharedPreferences("apex_onboarding_studio_v12", Context.MODE_PRIVATE)
    }
    var hasAcceptedProtocol by remember {
        mutableStateOf(onboardingPrefs.getBoolean("profile_accepted", false))
    }

    LaunchedEffect(Unit) {
        com.example.system.ExerciseAnimationMediaResolver.prefetchAllExercises(context)
        com.example.domain.HomeWorkoutCatalog.warmUpAllCatalogsAsync()
        if (!onboardingPrefs.getBoolean("fresh_slate_seeded_v12", false)) {
            onboardingPrefs.edit().putBoolean("fresh_slate_seeded_v12", true).apply()
            if (!hasAcceptedProtocol) {
                viewModel.resetForFreshBeginning()
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val restTimerState by viewModel.restTimerState.collectAsStateWithLifecycle()
    val progressionOffsets by viewModel.exerciseProgressionOffsets.collectAsStateWithLifecycle()
    val sessionExerciseWeights by viewModel.sessionExerciseWeights.collectAsStateWithLifecycle()
    val sessionPrEvents by viewModel.sessionPrEvents.collectAsStateWithLifecycle()
    val settingsInitialTab by viewModel.settingsInitialTab.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val paywallVisible by viewModel.paywallVisible.collectAsStateWithLifecycle()
    val paywallHighlightedFeature by viewModel.paywallHighlightedFeature.collectAsStateWithLifecycle()
    var paywallTriggeredFromOnboarding by rememberSaveable { mutableStateOf(false) }

    val appStrings = remember(uiState.profile.appLanguageCode) {
        stringsForLanguage(AppLanguage.fromCode(uiState.profile.appLanguageCode))
    }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    var pendingReminderAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        val action = pendingReminderAction
        pendingReminderAction = null
        action?.invoke()
    }

    fun runWithNotificationPermissionIfNeeded(onProceed: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            pendingReminderAction = onProceed
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onProceed()
        }
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        // =========================================================================
        // FIRST-LAUNCH INSTALLATION FLOW
        // =========================================================================
        if (!hasAcceptedProtocol) {
            CalibrationGapScreen(
                uiState = uiState,
                onSelectBiologicalSex = viewModel::selectBiologicalSex,
                onSelectAgeTier = viewModel::selectAgeTier,
                onUpdateAge = viewModel::updateAge,
                onSelectExperienceLevel = viewModel::selectExperienceLevel,
                onSetMeasurementsKnown = viewModel::setMeasurementsKnown,
                onSelectVisualStartingBody = viewModel::selectVisualStartingBody,
                onSelectWeeklyFrequency = viewModel::selectWeeklyFrequency,
                onToggleRestDay = viewModel::toggleRestDay,
                onSelectTrainingEnvironment = viewModel::selectTrainingEnvironment,
                onUpdateUserFirstName = viewModel::updateUserFirstName,
                onSelectPlanStartOption = viewModel::selectPlanStartOption,
                onSelectCustomStartDate = viewModel::selectCustomPlanStartDate,
                onSelectFreeTimeReminder = { hour, minute, enabled ->
                    if (enabled) {
                        runWithNotificationPermissionIfNeeded {
                            viewModel.updateCustomReminder(
                                com.example.system.ApexNotificationScheduler.ID_WORKOUT_TIME,
                                hour,
                                minute,
                                true
                            )
                        }
                    } else {
                        viewModel.updateCustomReminder(
                            com.example.system.ApexNotificationScheduler.ID_WORKOUT_TIME,
                            hour,
                            minute,
                            false
                        )
                        viewModel.toggleBackgroundAlarms(false)
                    }
                },
                onSetUse24HourClock = viewModel::setUse24HourClock,
                onSelectCoachPersona = viewModel::setCoachPersona,
                onSelectCoachVoiceGender = viewModel::setCoachVoiceGender,
                onPreviewCoachPersona = viewModel::previewCoachPersona,
                onPickSpecimenPhoto = { uri -> viewModel.onPhotoPicked(1, uri) },
                onPickBenchmarkPhoto = { uri -> viewModel.onPhotoPicked(2, uri) },
                onClearPhotoSlot = viewModel::clearPickedPhoto,
                onSelectCurrentBracket = viewModel::selectCurrentBfBracket,
                onSelectGoalBracket = viewModel::selectGoalBfBracket,
                onUpdateSelectedShapeCardIds = viewModel::updateSelectedShapeCardIds,
                onUpdateBiometrics = viewModel::updateBiometrics,
                onSetUseMetricUnits = viewModel::setUseMetricUnits,
                onToggleWeakpoint = viewModel::toggleWeakpoint,
                onLockInProtocolAndViewWorkout = {
                    hasAcceptedProtocol = true
                    onboardingPrefs.edit().putBoolean("profile_accepted", true).apply()
                    viewModel.lockInOnboardingAndStartPlan()
                    if (!uiState.profile.apexPlanTier.isPro) {
                        paywallTriggeredFromOnboarding = true
                        viewModel.openProPaywall(null)
                    }
                },
                onStartProTrialFromOnboarding = {
                    hasAcceptedProtocol = true
                    onboardingPrefs.edit().putBoolean("profile_accepted", true).apply()
                    paywallTriggeredFromOnboarding = true
                    viewModel.lockInOnboardingAndStartPlan()
                    viewModel.openProPaywall(null)
                }
            )
            return@CompositionLocalProvider
        }

        // =========================================================================
        // MAIN 5-TAB APPLICATION SHELL: [ Dashboard | Workout | Food Guide | Progress | Settings ]
        // =========================================================================
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: ApexEngineRoutes.ROUTE_DASHBOARD

        fun navigateToRoute(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val musicState by WorkoutMusicEngine.state.collectAsStateWithLifecycle()
        val activeAlarm by WorkoutAlarmService.activeAlarm.collectAsStateWithLifecycle()
        var isLiveWorkoutActive by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(currentRoute) {
            if (currentRoute != ApexEngineRoutes.ROUTE_ACTIVE_SESSION) {
                isLiveWorkoutActive = false
            }
        }

        LaunchedEffect(openWorkoutFromAlarm) {
            if (openWorkoutFromAlarm) {
                viewModel.openWorkoutHub()
                navigateToRoute(ApexEngineRoutes.ROUTE_ACTIVE_SESSION)
                onConsumedOpenWorkoutFromAlarm()
            }
        }

        LaunchedEffect(openRemindersFromAlarm) {
            if (openRemindersFromAlarm) {
                viewModel.setSettingsInitialTab(0)
                viewModel.selectDestination(ApexNavDestination.CALIBRATION)
                navigateToRoute(ApexEngineRoutes.ROUTE_SETTINGS_HUB)
                onConsumedOpenRemindersFromAlarm()
            }
        }

        // If an alarm is actively ringing while the app is visible (or user tapped the app icon
        // while hearing the alarm), immediately present the full-screen reminder/alarm screen so
        // the alarm can NEVER ring invisibly in the background without clear user controls.
        val ringingPayload = activeAlarm
        if (ringingPayload != null) {
            WorkoutAlarmScreen(
                timeLabel = ringingPayload.timeLabel,
                title = ringingPayload.title,
                body = ringingPayload.body,
                snoozeMinutes = ringingPayload.snoozeMinutes,
                attemptNumber = ringingPayload.attemptNumber,
                use24HourClock = ringingPayload.use24HourClock,
                requireConfirmDismiss = ringingPayload.requireConfirmDismiss,
                personaId = ringingPayload.personaId,
                dismissMission = uiState.profile.alarmDismissMission,
                onStartWorkout = {
                    ApexNotificationScheduler.cancelPendingFollowUpNags(context, ringingPayload.checkpointId)
                    WorkoutAlarmService.stopRinging(context)
                    viewModel.openWorkoutHub()
                    navigateToRoute(ApexEngineRoutes.ROUTE_ACTIVE_SESSION)
                },
                onSnooze = {
                    WorkoutAlarmService.stopRinging(context)
                    ApexNotificationScheduler.scheduleSnoozeAlarm(
                        context = context,
                        checkpointId = ringingPayload.checkpointId,
                        snoozeMinutes = ringingPayload.snoozeMinutes
                    )
                },
                onOpenReminders = {
                    ApexNotificationScheduler.cancelPendingFollowUpNags(context, ringingPayload.checkpointId)
                    WorkoutAlarmService.stopRinging(context)
                    viewModel.setSettingsInitialTab(0)
                    viewModel.selectDestination(ApexNavDestination.CALIBRATION)
                    navigateToRoute(ApexEngineRoutes.ROUTE_SETTINGS_HUB)
                },
                onDismiss = {
                    ApexNotificationScheduler.cancelPendingFollowUpNags(context, ringingPayload.checkpointId)
                    WorkoutAlarmService.stopRinging(context)
                }
            )
            return@CompositionLocalProvider
        }

        val hideBottomNav = currentRoute == ApexEngineRoutes.ROUTE_ACTIVE_SESSION && isLiveWorkoutActive
        val shouldKeepScreenOn = uiState.profile.keepScreenAwake || hideBottomNav

        LaunchedEffect(shouldKeepScreenOn) {
            val window = (context as? Activity)?.window
            if (shouldKeepScreenOn) {
                window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        val handleSelectTopLevelRoute: (String) -> Unit = { route ->
            if (!(route == currentRoute && route != ApexEngineRoutes.ROUTE_ACTIVE_SESSION)) {
                if (musicState.isPlaying) {
                    WorkoutMusicEngine.stop()
                }
                if (currentRoute == ApexEngineRoutes.ROUTE_ACTIVE_SESSION && route != ApexEngineRoutes.ROUTE_ACTIVE_SESSION) {
                    TacticalAudioHaptics.stopActiveSessionAudio()
                    com.example.system.WorkoutSessionNotificationManager.cancelActiveWorkoutNotification(context)
                }
                when (route) {
                    ApexEngineRoutes.ROUTE_DASHBOARD -> {
                        viewModel.selectDestination(ApexNavDestination.HOME_DASHBOARD)
                    }
                    ApexEngineRoutes.ROUTE_ACTIVE_SESSION ->
                        viewModel.openWorkoutHub()
                    ApexEngineRoutes.ROUTE_SETTINGS_HUB -> {
                        viewModel.setSettingsInitialTab(0)
                        viewModel.selectDestination(ApexNavDestination.CALIBRATION)
                    }
                    else -> {
                        TacticalAudioHaptics.triggerClickPulse(context)
                    }
                }
                if (route != currentRoute) {
                    navigateToRoute(route)
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(HomeBackground)
        ) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HomeBackground),
                containerColor = HomeBackground,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!hideBottomNav && !useNavigationRail) {
                        ApexEngineBottomNavigationDock(
                            currentRoute = currentRoute,
                            onSelectRoute = handleSelectTopLevelRoute
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(HomeBackground)
                ) {
                    if (useNavigationRail && !hideBottomNav) {
                        ApexEngineNavigationRail(
                            currentRoute = currentRoute,
                            onSelectRoute = handleSelectTopLevelRoute
                        )
                        VerticalDivider(thickness = 1.dp, color = SubtleDivider)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(HomeBackground),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .background(HomeBackground)
                        ) {
                            if (musicState.isPlaying && currentRoute != ApexEngineRoutes.ROUTE_ACTIVE_SESSION) {
                                GlobalActiveAudioTopBar(
                                    trackTitle = musicState.activeTrackTitle,
                                    onPauseAudio = {
                                        WorkoutMusicEngine.togglePlayPause(context)
                                        TacticalAudioHaptics.stopActiveSessionAudio()
                                    },
                                    onStopAudio = {
                                        WorkoutMusicEngine.stop()
                                        TacticalAudioHaptics.stopActiveSessionAudio()
                                    }
                                )
                            }

                            NavHost(
                                navController = navController,
                                startDestination = ApexEngineRoutes.ROUTE_DASHBOARD,
                                enterTransition = { fadeIn(animationSpec = tween(120)) },
                                exitTransition = { fadeOut(animationSpec = tween(120)) },
                                popEnterTransition = { fadeIn(animationSpec = tween(120)) },
                                popExitTransition = { fadeOut(animationSpec = tween(120)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(HomeBackground)
                            ) {
                // 1. DASHBOARD
                composable(ApexEngineRoutes.ROUTE_DASHBOARD) {
                    HomeDashboardScreen(
                        uiState = uiState,
                        restTimerState = restTimerState,
                        progressionOffsets = progressionOffsets,
                        onSelectTrainingEnvironment = viewModel::selectTrainingEnvironment,
                        onToggleTemporaryTodayEnvironment = viewModel::toggleTemporaryTodayEnvironment,
                        onSelectWorkoutIntensity = viewModel::selectWorkoutIntensity,
                        onSelectExperienceLevel = viewModel::selectExperienceLevel,
                        onSelectDailyReadiness = viewModel::selectDailyReadiness,
                        onToggleRestDay = viewModel::toggleRestDay,
                        onSelectRotationWeek = viewModel::selectRotationWeek,
                        onOpenWorkoutHubClick = {
                            viewModel.openWorkoutHub()
                            navigateToRoute(ApexEngineRoutes.ROUTE_ACTIVE_SESSION)
                        },
                        onTogglePreWaterElectrolyte = viewModel::togglePreWaterElectrolyte,
                        onTogglePreProteinCarb = viewModel::togglePreProteinCarb,
                        onTogglePreEquipmentScouted = viewModel::togglePreEquipmentScouted,
                        onToggleSetCompleted = viewModel::onSetClicked,
                        onStartNinetySecRest = { exerciseName, setNumber ->
                            viewModel.startNinetySecondRestEngine(
                                exerciseName = exerciseName,
                                setNumber = setNumber
                            )
                        },
                        onAdjustRestMillis = viewModel::adjustRestTimerMillis,
                        onForceZeroRestAlarm = viewModel::forceCompleteRestTimerToZero,
                        onDismissRestTimer = viewModel::dismissRestTimer,
                        onTogglePostWorkoutProtein40g = viewModel::togglePostWorkoutProtein40g,
                        onStartWorkoutClick = {
                            viewModel.openScheduledWorkoutBriefing(origin = WorkoutOriginPage.DASHBOARD)
                            navigateToRoute(ApexEngineRoutes.ROUTE_ACTIVE_SESSION)
                        },
                        onStartQuickStrikeWorkout = { qs ->
                            viewModel.startQuickStrikeWorkout(qs, origin = WorkoutOriginPage.DASHBOARD)
                            navigateToRoute(ApexEngineRoutes.ROUTE_ACTIVE_SESSION)
                        },
                        onResumeMidwayWorkout = {
                            viewModel.resumeMidwayWorkout(origin = WorkoutOriginPage.DASHBOARD)
                            navigateToRoute(ApexEngineRoutes.ROUTE_ACTIVE_SESSION)
                        },
                        onRestartMidwayWorkout = {
                            viewModel.restartMidwayWorkoutFresh(origin = WorkoutOriginPage.DASHBOARD)
                            navigateToRoute(ApexEngineRoutes.ROUTE_ACTIVE_SESSION)
                        },
                        onCompleteMidwayWorkout = {
                            viewModel.completeMidwayWorkoutNow()
                        },
                        onOpenFoodGuideClick = {
                            navigateToRoute(ApexEngineRoutes.ROUTE_FOOD_GUIDE)
                        },
                        onRecalibrateClick = {
                            viewModel.setSettingsInitialTab(0)
                            viewModel.selectDestination(ApexNavDestination.CALIBRATION)
                            navigateToRoute(ApexEngineRoutes.ROUTE_SETTINGS_HUB)
                        },
                        onSelectCombatDay = viewModel::selectCombatDay,
                        onAddProteinGrams = viewModel::addProteinGrams,
                        onLogMealProtein = viewModel::logMealProtein,
                        onAddFoodItemProtein = viewModel::addFoodItemProtein,
                        onSelectSupplementPreference = viewModel::selectSupplementPreference,
                        onToggleCreatine5g = viewModel::toggleCreatine5g,
                        onAddWater = viewModel::addWater500ml,
                        onAddWaterMl = viewModel::addWaterMl,
                        onResetWater = viewModel::resetWater,
                        onResetProteinGrams = viewModel::resetDailyNutrition,
                        onToggleSteps10k = viewModel::toggleSteps10k,
                        onToggleZeroLiquidSugar = viewModel::toggleZeroSugarZeroFried,
                        onToggleZeroCandy = viewModel::toggleZeroCandySweets,
                        onToggleZeroFriedJunk = viewModel::toggleZeroFriedJunk,
                        onToggleKitchenClosed8pm = viewModel::toggleKitchenClosedBy8pm,
                        onDefeatCraving = viewModel::recordCravingDefeated,
                        onToggleBackgroundAlarms = viewModel::toggleBackgroundAlarms,
                        onTestCheckpointAlarm = viewModel::testFireCheckpointDispatch,
                        onSubmitWeeklyAudit = viewModel::submitWeeklyAudit,
                        onSimulateStagnation = viewModel::simulateStagnationScenario,
                        onLogProgressiveDrop = viewModel::logProgressiveDropScenario,
                        onActivateWeeklyStreakFreeze = viewModel::activateWeeklyStreakFreeze,
                        onOpenProPaywall = {
                            paywallTriggeredFromOnboarding = false
                            viewModel.openProPaywall()
                        }
                    )
                }

                // 2. WORKOUT (BRIEFING -> ACTIVE COACH -> RECOVERY)
                composable(ApexEngineRoutes.ROUTE_ACTIVE_SESSION) {
                    CombatDeckScreen(
                        uiState = uiState,
                        restTimerState = restTimerState,
                        progressionOffsets = progressionOffsets,
                        onSelectDay = viewModel::selectCombatDay,
                        onSelectTrainingEnvironment = viewModel::selectTrainingEnvironment,
                        onSelectWorkoutIntensity = viewModel::selectWorkoutIntensity,
                        onSelectAudioCoachMode = viewModel::selectAudioCoachMode,
                        onToggleRestDay = viewModel::toggleRestDay,
                        onSelectRotationWeek = viewModel::selectRotationWeek,
                        onStartQuickStrikeFromHub = { track ->
                            viewModel.startQuickStrikeWorkout(track, origin = WorkoutOriginPage.WORKOUT_HUB)
                        },
                        onOpenScheduledBriefingFromHub = { idx ->
                            viewModel.openScheduledWorkoutBriefing(idx, origin = WorkoutOriginPage.WORKOUT_HUB)
                        },
                        onReturnToWorkoutHub = viewModel::returnToWorkoutHub,
                        onSelectExperienceLevel = viewModel::selectExperienceLevel,
                        onToggleSet = viewModel::onSetClicked,
                        onLogSetAndRest = viewModel::logNextSetAndStartRest,
                        onStartManualRest = {
                            viewModel.startNinetySecondRestEngine(
                                exerciseName = uiState.activeCombatDay.exercises.first().name,
                                setNumber = 1
                            )
                        },
                        onRecordSetEffortAndProgression = viewModel::recordSetEffortAndProgression,
                        onAdjustRestMillis = viewModel::adjustRestTimerMillis,
                        onForceZeroRestAlarm = viewModel::forceCompleteRestTimerToZero,
                        onDismissRestTimer = viewModel::dismissRestTimer,
                        onResetDay = viewModel::resetActiveCombatDay,
                        onScheduledWorkoutCompleted = viewModel::completeScheduledDayAndAdvance,
                        onRescueWorkoutCompleted = viewModel::recordQuickRescueCompleted,
                        onQuickPackOrChallengeCompleted = viewModel::recordQuickPackOrChallengeCompleted,
                        onSaveMidwayWorkout = viewModel::saveMidwayWorkout,
                        onClearMidwayWorkout = viewModel::clearMidwayWorkout,
                        onResumeMidwayFromHub = {
                            viewModel.resumeMidwayWorkout(origin = WorkoutOriginPage.WORKOUT_HUB)
                        },
                        onRestartMidwayFromHub = {
                            viewModel.restartMidwayWorkoutFresh(origin = WorkoutOriginPage.WORKOUT_HUB)
                        },
                        onCompleteMidwayFromHub = {
                            viewModel.completeMidwayWorkoutNow()
                        },
                        onRecordWorkoutFeedback = viewModel::recordWorkoutEffortFeedback,
                        onRecordExercisePerformance = viewModel::recordExercisePerformanceLog,
                        sessionExerciseWeights = sessionExerciseWeights,
                        onUpdateSessionExerciseWeightKg = viewModel::updateSessionExerciseWeightKg,
                        onRecordLiveSetCompleted = viewModel::recordLiveWorkoutSetCompleted,
                        onSavePermanentExerciseSwap = viewModel::savePermanentExerciseSwap,
                        onCompleteChallengeRestDay = viewModel::completeChallengeRestDay,
                        sessionPrEvents = sessionPrEvents,
                        onClearSessionPrEvents = viewModel::clearSessionPrEvents,
                        onRecordSmartReviewPromptShown = viewModel::recordSmartReviewPromptShown,
                        onLiveWorkoutActiveChanged = { active ->
                            isLiveWorkoutActive = active
                        },
                        onConsumeDailyEnergyOrOpenPaywall = viewModel::consumeDailyEnergyOrOpenPaywall,
                        onOpenProPaywallForFeature = { gate ->
                            paywallTriggeredFromOnboarding = false
                            viewModel.openProPaywall(gate)
                        },
                        onNavigateBackHome = {
                            isLiveWorkoutActive = false
                            WorkoutMusicEngine.stop()
                            TacticalAudioHaptics.stopActiveSessionAudio()
                            com.example.system.WorkoutSessionNotificationManager.cancelActiveWorkoutNotification(context)
                            viewModel.clearQuickStrikeWorkout()
                            viewModel.selectDestination(ApexNavDestination.HOME_DASHBOARD)
                            navigateToRoute(ApexEngineRoutes.ROUTE_DASHBOARD)
                        }
                    )
                }

                // 3. VISUAL FOOD GUIDE
                composable(ApexEngineRoutes.ROUTE_FOOD_GUIDE) {
                    FoodIntelligenceScreen(
                        uiState = uiState,
                        onAddFoodItemProtein = viewModel::addFoodItemProtein,
                        onLogFoodEntry = viewModel::logFoodCatalogEntry,
                        onUndoFoodEntry = viewModel::undoFoodCatalogEntry,
                        onAddWaterMl = viewModel::addWaterMl,
                        onResetWater = viewModel::resetWater,
                        onResetDailyNutrition = viewModel::resetDailyNutrition,
                        onSaveCustomGoToMeal = viewModel::saveCustomGoToMeal,
                        onDeleteGoToMeal = viewModel::deleteGoToMeal,
                        onLogSavedGoToMeal = viewModel::logSavedGoToMeal,
                        onLogProteinGapSuggestion = viewModel::logProteinGapSuggestion,
                        onOpenProPaywallForFeature = { gate ->
                            paywallTriggeredFromOnboarding = false
                            viewModel.openProPaywall(gate)
                        }
                    )
                }

                // 4. PROGRESS & WEEKLY CHECK-IN
                composable(ApexEngineRoutes.ROUTE_PROGRESS_LEDGER) {
                    ReportProgressScreen(
                        uiState = uiState,
                        onAddProteinGrams = viewModel::addProteinGrams,
                        onResetProteinGrams = { viewModel.setProteinGrams(0) },
                        onToggleSteps10k = viewModel::toggleSteps10k,
                        onToggleZeroLiquidSugar = viewModel::toggleZeroSugarZeroFried,
                        onToggleZeroCandy = viewModel::toggleZeroCandySweets,
                        onToggleZeroFriedJunk = viewModel::toggleZeroFriedJunk,
                        onToggleKitchenClosed8pm = viewModel::toggleKitchenClosedBy8pm,
                        onDefeatCraving = viewModel::recordCravingDefeated,
                        onSubmitWeeklyAudit = viewModel::submitWeeklyAudit,
                        onSubmitWeeklyCheckIn = viewModel::submitWeeklyCheckIn,
                        onSimulateStagnation = viewModel::simulateStagnationScenario,
                        onLogProgressiveDrop = viewModel::logProgressiveDropScenario,
                        onImportProgressPhotoUri = { uri -> viewModel.importProgressPhotoFromUri(uri) },
                        onDeleteProgressPhoto = viewModel::deleteProgressPhoto,
                        onActivateWeeklyStreakFreeze = viewModel::activateWeeklyStreakFreeze,
                        onLogStrengthCurvePoint = viewModel::logStrengthCurvePoint,
                        onAddBodyMeasurement = viewModel::addBodyMeasurementEntry,
                        onDeleteBodyMeasurement = viewModel::deleteBodyMeasurementEntry,
                        onOpenProPaywallForFeature = { gate ->
                            paywallTriggeredFromOnboarding = false
                            viewModel.openProPaywall(gate)
                        },
                        onOpenPlanSettings = {
                            viewModel.setSettingsInitialTab(1)
                            viewModel.selectDestination(ApexNavDestination.CALIBRATION)
                            navigateToRoute(ApexEngineRoutes.ROUTE_SETTINGS_HUB)
                        }
                    )
                }

                // 5. DEDICATED APPLICATION SETTINGS TAB (+ MY PLAN SUB-SCREEN)
                composable(ApexEngineRoutes.ROUTE_SETTINGS_HUB) {
                    PlanCalibrationHubScreen(
                        uiState = uiState,
                        initialTab = settingsInitialTab,
                        onTabChanged = viewModel::setSettingsInitialTab,
                        onSelectAppLanguage = viewModel::selectAppLanguage,
                        onSelectAppThemeMode = viewModel::setAppThemeMode,
                        onSetUseMetricUnits = viewModel::setUseMetricUnits,
                        onSetKeepScreenAwake = viewModel::setKeepScreenAwake,
                        onSetVibrationEnabled = viewModel::setVibrationEnabled,
                        onExportBackupToUri = viewModel::exportBackupToUri,
                        onRestoreBackupFromUri = viewModel::restoreBackupFromUri,
                        onClearExerciseCache = viewModel::clearExerciseCache,
                        onClearTodayDailyLogs = viewModel::clearTodayDailyLogs,
                        onClearPermanentExerciseSwaps = viewModel::clearPermanentExerciseSwaps,
                        onResetAllAppProgress = {
                            viewModel.resetAllAppProgress()
                            onboardingPrefs.edit().putBoolean("profile_accepted", false).apply()
                            hasAcceptedProtocol = false
                        },
                        onSetMeasurementsKnown = viewModel::setMeasurementsKnown,
                        onSelectVisualStartingBody = viewModel::selectVisualStartingBody,
                        onSelectExercisesPerDay = viewModel::selectExercisesPerDay,
                        onSelectWorkoutIntensity = viewModel::selectWorkoutIntensity,
                        onSelectRestDurationSeconds = viewModel::selectRestDurationSeconds,
                        onSetIncludeWarmupAndStretch = viewModel::setIncludeWarmupAndStretch,
                        onSetVoiceCoachEnabled = viewModel::setVoiceCoachEnabled,
                        onSetAutoPlayWorkoutMusic = viewModel::setAutoPlayWorkoutMusic,
                        onSelectAudioCoachMode = viewModel::selectAudioCoachMode,
                        onUpdateBiometrics = viewModel::updateBiometrics,
                        onSelectBiologicalSex = viewModel::selectBiologicalSex,
                        onSelectCurrentBracket = viewModel::selectCurrentBfBracket,
                        onSelectGoalBracket = viewModel::selectGoalBfBracket,
                        onUpdateSelectedShapeCardIds = viewModel::updateSelectedShapeCardIds,
                        onSelectWeeklyFrequency = viewModel::selectWeeklyFrequency,
                        onToggleRestDay = viewModel::toggleRestDay,
                        onSelectPlanStartOption = viewModel::selectPlanStartOption,
                        onSelectCustomStartDate = viewModel::selectCustomPlanStartDate,
                        onSelectTrainingEnvironment = viewModel::selectTrainingEnvironment,
                        onSelectExperienceLevel = viewModel::selectExperienceLevel,
                        onSelectRotationWeek = viewModel::selectRotationWeek,
                        onToggleBackgroundAlarms = { armed ->
                            if (armed) {
                                runWithNotificationPermissionIfNeeded {
                                    viewModel.toggleBackgroundAlarms(true)
                                }
                            } else {
                                viewModel.toggleBackgroundAlarms(false)
                            }
                        },
                        onUpdateCustomReminder = { checkpointId, hour, minute, enabled ->
                            if (enabled) {
                                runWithNotificationPermissionIfNeeded {
                                    viewModel.updateCustomReminder(checkpointId, hour, minute, true)
                                }
                            } else {
                                viewModel.updateCustomReminder(checkpointId, hour, minute, false)
                            }
                        },
                        onSetLoudAlarmMode = viewModel::setLoudAlarmMode,
                        onSetPersistentAlarmNag = viewModel::setPersistentAlarmNagEnabled,
                        onSetUse24HourClock = viewModel::setUse24HourClock,
                        onSetAlarmSnoozeMinutes = viewModel::setAlarmSnoozeMinutes,
                        onSetCustomAlarmTone = viewModel::setCustomAlarmTone,
                        onSetCustomAlarmAudioFile = viewModel::setCustomAlarmAudioFile,
                        onSetAlarmSoundSource = viewModel::setAlarmSoundSource,
                        onSetAlarmDismissMission = viewModel::setAlarmDismissMission,
                        onSetCoachPersona = viewModel::setCoachPersona,
                        onSetCoachVoiceGender = viewModel::setCoachVoiceGender,
                        onPreviewCoachPersona = viewModel::previewCoachPersona,
                        onTestCheckpointAlarm = { checkpoint ->
                            runWithNotificationPermissionIfNeeded {
                                viewModel.testFireCheckpointDispatch(checkpoint)
                            }
                        },
                        onScheduleQuickBackgroundTestAlarm = {
                            runWithNotificationPermissionIfNeeded {
                                viewModel.scheduleQuickBackgroundTestAlarm(15)
                            }
                        },
                        onOpenProPaywall = {
                            paywallTriggeredFromOnboarding = false
                            viewModel.openProPaywall()
                        },
                        onOpenProPaywallForFeature = { gate ->
                            paywallTriggeredFromOnboarding = false
                            viewModel.openProPaywall(gate)
                        },
                        onRestorePurchases = viewModel::restoreBillingPurchases,
                        onRerunFullOnboardingWizard = {
                            onboardingPrefs.edit().putBoolean("profile_accepted", false).apply()
                            hasAcceptedProtocol = false
                        }
                    )
                }
                            }
                        }
                    }
                }
            }
        }

        // Global Soft Paywall Overlay (End-of-Onboarding + Settings Upgrade)
        if (paywallVisible) {
            com.example.ui.components.ApexProPaywallDialog(
                userFirstName = uiState.profile.userFirstName,
                activeTier = uiState.profile.apexPlanTier,
                billingState = billingState,
                highlightedFeature = paywallHighlightedFeature,
                isFromOnboarding = paywallTriggeredFromOnboarding,
                onSelectPlanAndPurchase = { option ->
                    val activity = context as? Activity
                    if (activity != null) {
                        viewModel.launchBillingPurchase(activity, option)
                    }
                },
                onRestorePurchases = viewModel::restoreBillingPurchases,
                onDismiss = {
                    val wasOnboarding = paywallTriggeredFromOnboarding
                    paywallTriggeredFromOnboarding = false
                    viewModel.dismissProPaywall(markOnboardingSeen = wasOnboarding)
                }
            )
        }
    }
}

@Composable
private fun GlobalActiveAudioTopBar(
    trackTitle: String,
    onPauseAudio: () -> Unit,
    onStopAudio: () -> Unit
) {
    Surface(
        color = Color(0xFF0F172A),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .consumeWindowInsets(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag("global_audio_top_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "Workout Audio Playing",
                    tint = Color(0xFF60A5FA),
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WORKOUT AUDIO PLAYING",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF93C5FD),
                        letterSpacing = 0.3.sp,
                        maxLines = 1
                    )
                    Text(
                        text = trackTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onPauseAudio,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_global_audio_pause")
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = "Pause workout audio",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onStopAudio,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_global_audio_stop")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Stop workout audio",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ApexEngineBottomNavigationDock(
    currentRoute: String,
    onSelectRoute: (String) -> Unit
) {
    val strings = LocalAppStrings.current

    data class NavDockItem(
        val route: String,
        val tagKey: String,
        val label: String,
        val icon: ImageVector
    )

    val navItems = listOf(
        NavDockItem(ApexEngineRoutes.ROUTE_DASHBOARD, "dashboard", strings.navDashboard, Icons.Default.Dashboard),
        NavDockItem(ApexEngineRoutes.ROUTE_ACTIVE_SESSION, "workout", strings.navWorkout, Icons.Default.FitnessCenter),
        NavDockItem(ApexEngineRoutes.ROUTE_FOOD_GUIDE, "food_guide", strings.navFoodGuide, Icons.Default.Restaurant),
        NavDockItem(ApexEngineRoutes.ROUTE_PROGRESS_LEDGER, "progress", strings.navProgress, Icons.Default.BarChart),
        NavDockItem(ApexEngineRoutes.ROUTE_SETTINGS_HUB, "settings", strings.navSettings, Icons.Default.Settings)
    )

    Surface(
        color = PureWhiteCard,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, spotColor = Color(0x1A0F172A))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(thickness = 1.dp, color = SubtleDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val isSelected = currentRoute == item.route
                    val activeTint = if (isSelected) TextPrimarySlate else TextSecondarySlate

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .testTag("nav_dock_${item.tagKey}")
                            .clickable { onSelectRoute(item.route) }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (isSelected) SoftPillSurface else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = activeTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            fontSize = 12.sp,
                            color = activeTint,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApexEngineNavigationRail(
    currentRoute: String,
    onSelectRoute: (String) -> Unit
) {
    val strings = LocalAppStrings.current

    data class NavRailEntry(
        val route: String,
        val tagKey: String,
        val label: String,
        val icon: ImageVector
    )

    val navItems = listOf(
        NavRailEntry(ApexEngineRoutes.ROUTE_DASHBOARD, "dashboard", strings.navDashboard, Icons.Default.Dashboard),
        NavRailEntry(ApexEngineRoutes.ROUTE_ACTIVE_SESSION, "workout", strings.navWorkout, Icons.Default.FitnessCenter),
        NavRailEntry(ApexEngineRoutes.ROUTE_FOOD_GUIDE, "food_guide", strings.navFoodGuide, Icons.Default.Restaurant),
        NavRailEntry(ApexEngineRoutes.ROUTE_PROGRESS_LEDGER, "progress", strings.navProgress, Icons.Default.BarChart),
        NavRailEntry(ApexEngineRoutes.ROUTE_SETTINGS_HUB, "settings", strings.navSettings, Icons.Default.Settings)
    )

    NavigationRail(
        containerColor = PureWhiteCard,
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("apex_tablet_navigation_rail")
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        navItems.forEach { item ->
            val isSelected = currentRoute == item.route
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelectRoute(item.route) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = TextPrimarySlate,
                    selectedTextColor = TextPrimarySlate,
                    unselectedIconColor = TextSecondarySlate,
                    unselectedTextColor = TextSecondarySlate,
                    indicatorColor = SoftPillSurface
                ),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 56.dp)
                    .testTag("nav_dock_${item.tagKey}")
            )
        }
    }
}
