package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.CalibrationProfileState
import com.example.data.local.TrainingEnvironment
import com.example.domain.ApexCoachIntelligence
import com.example.domain.ApexCoachMovementSpec
import com.example.domain.ApexMonetizationEngine
import com.example.domain.BiologicalSex
import com.example.domain.BodyFocusCategory
import com.example.domain.CalibrationCalculator
import com.example.domain.CombatDaySpec
import com.example.domain.DailyReadinessState
import com.example.domain.DayScheduleSlot
import com.example.domain.ExerciseResearchMatrix
import com.example.domain.ExperienceLevel
import com.example.domain.FourWeekTrackStatus
import com.example.domain.HomeWorkoutCatalog
import com.example.domain.ProgressiveLoadEngine
import com.example.domain.QuickStrikeWorkout
import com.example.domain.SupplementPreference
import com.example.domain.WeeklySchedulePlanner
import com.example.domain.WorkoutIntensityMode
import com.example.domain.WorkoutPerformanceEngine
import com.example.system.OperationalCheckpoint
import com.example.system.TacticalAudioHaptics
import com.example.system.WorkoutMusicEngine
import com.example.system.WorkoutSessionNotificationManager
import com.example.ui.ApexUiState
import com.example.ui.RestTimerState
import com.example.ui.components.ExerciseMasteryCoachDialog
import com.example.ui.components.FastDrawableImage
import com.example.ui.components.FitnessAtmosphericContainer
import com.example.ui.components.MidwayWorkoutResumeCard
import com.example.ui.components.WorkoutCoverResolver
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.IsApexDarkTheme
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftPillSurface
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TextMutedSlate
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber
import com.example.ui.theme.TimerAmberLight
import java.time.LocalDate

private val DashInk: Color get() = TextPrimarySlate
private val DashBodySlate: Color get() = TextSecondarySlate
private val DashMutedSlate: Color get() = TextMutedSlate
private val DashHairline: Color get() = CardBorderLight
private val DashDivider: Color get() = SubtleDivider
private val DashSubtleBox: Color get() = InnerFrameSurface
private val DashTodaySoftTint: Color get() = if (IsApexDarkTheme) Color(0xFF172540) else Color(0xFFEFF6FF)
private val DashEmerald = Color(0xFF10B981)
private val DashCrimson = Color(0xFFEF4444)

/**
 * DECISIVE DAILY MISSION DASHBOARD (TAB 1):
 * Focused strictly on today's execution without Tab 2 browsing duplication:
 * 1. Top Header: Greeting + Streak badge + single Environment pill (Gym Mode / Home Mode) + Settings button.
 * 2. Conditional MidwayWorkoutResumeCard (only when a session is paused mid-workout).
 * 3. Weekly 7-Day Calendar Strip (with a clear persistent indicator for TODAY vs. any tapped day).
 * 4. De-Cluttered Today's Primary Guided Workout Hero Card + Adjust Today ModalBottomSheet.
 * 5. Today's Fuel & Discipline Summary Card (Protein bar, Calorie bar, Water bar, Steps check).
 */
@Composable
fun HomeDashboardScreen(
    uiState: ApexUiState,
    restTimerState: RestTimerState = RestTimerState(),
    progressionOffsets: Map<String, Float> = emptyMap(),
    selectedCategory: BodyFocusCategory = BodyFocusCategory.ABS,
    onSelectCategory: (BodyFocusCategory) -> Unit = {},
    onSelectTrainingEnvironment: (TrainingEnvironment) -> Unit = {},
    onToggleTemporaryTodayEnvironment: () -> Unit = {},
    onSelectWorkoutIntensity: (WorkoutIntensityMode) -> Unit = {},
    onSelectExperienceLevel: (ExperienceLevel) -> Unit = {},
    onSelectDailyReadiness: (DailyReadinessState) -> Unit = {},
    onToggleRestDay: (Int) -> Unit = {},
    onSelectRotationWeek: (Int) -> Unit = {},
    onOpenWorkoutHubClick: () -> Unit = {},
    onTogglePreWaterElectrolyte: () -> Unit = {},
    onTogglePreProteinCarb: () -> Unit = {},
    onTogglePreEquipmentScouted: () -> Unit = {},
    onToggleSetCompleted: (String, String, String, Int, Float) -> Unit = { _, _, _, _, _ -> },
    onStartNinetySecRest: (String, Int) -> Unit = { _, _ -> },
    onAdjustRestMillis: (Long) -> Unit = {},
    onForceZeroRestAlarm: () -> Unit = {},
    onDismissRestTimer: () -> Unit = {},
    onTogglePostWorkoutProtein40g: () -> Unit = {},
    onOpenChallengePlan: () -> Unit = {},
    onOpenCategoryPlan: (BodyFocusCategory) -> Unit = {},
    onStartWorkoutClick: () -> Unit = {},
    onStartQuickStrikeWorkout: (QuickStrikeWorkout) -> Unit = {},
    onResumeMidwayWorkout: () -> Unit = {},
    onRestartMidwayWorkout: () -> Unit = {},
    onCompleteMidwayWorkout: () -> Unit = {},
    onOpenFoodGuideClick: () -> Unit = {},
    onRecalibrateClick: () -> Unit = {},
    onSelectCombatDay: (Int) -> Unit = {},
    onAddProteinGrams: (Int) -> Unit = {},
    onLogMealProtein: (String, Int) -> Unit = { _, _ -> },
    onAddFoodItemProtein: (String, Int) -> Unit = { _, _ -> },
    onSelectSupplementPreference: (SupplementPreference) -> Unit = {},
    onToggleCreatine5g: () -> Unit = {},
    onAddWater: () -> Unit = {},
    onAddWaterMl: (Int) -> Unit = { onAddWater() },
    onResetWater: () -> Unit = {},
    onResetProteinGrams: () -> Unit = {},
    onToggleSteps10k: () -> Unit = {},
    onToggleZeroCandy: () -> Unit = {},
    onToggleZeroLiquidSugar: () -> Unit = {},
    onToggleZeroFriedJunk: () -> Unit = {},
    onToggleKitchenClosed8pm: () -> Unit = {},
    onDefeatCraving: (Int) -> Unit = {},
    onToggleBackgroundAlarms: (Boolean) -> Unit = {},
    onTestCheckpointAlarm: (OperationalCheckpoint) -> Unit = {},
    onSubmitWeeklyAudit: (Float, Float) -> Unit = { _, _ -> },
    onSimulateStagnation: () -> Unit = {},
    onLogProgressiveDrop: () -> Unit = {},
    onActivateWeeklyStreakFreeze: () -> Unit = {},
    onOpenProPaywall: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val profile = uiState.profile
    val report = uiState.gapReport
    val compliance = uiState.todayCompliance
    val weekSchedule = uiState.weekSchedule
    val fourWeekTrack = uiState.fourWeekTrack
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        WorkoutMusicEngine.stop()
        TacticalAudioHaptics.stopActiveSessionAudio()
        WorkoutSessionNotificationManager.cancelActiveWorkoutNotification(context)
    }

    val todayIsoNumber = remember { LocalDate.now().dayOfWeek.value }
    val defaultDayIso = remember(weekSchedule, todayIsoNumber) {
        val todaySlot = weekSchedule.firstOrNull { it.dayOfWeekIso == todayIsoNumber }
        if (todaySlot != null && todaySlot.isBeforePlanStart) {
            weekSchedule.firstOrNull { !it.isBeforePlanStart && !it.isRestDay }?.dayOfWeekIso
                ?: weekSchedule.firstOrNull { !it.isBeforePlanStart }?.dayOfWeekIso
                ?: todayIsoNumber
        } else {
            todayIsoNumber
        }
    }
    var selectedDayIso by rememberSaveable(profile.planStartDateIso) { mutableIntStateOf(defaultDayIso) }
    var isEditingRestDays by rememberSaveable { mutableStateOf(false) }
    var showAdjustTodaySheet by rememberSaveable { mutableStateOf(false) }
    var activeMobilityRoutine by remember { mutableStateOf<com.example.domain.GuidedMobilityRoutineType?>(null) }

    activeMobilityRoutine?.let { routine ->
        com.example.ui.components.GuidedMobilityPlayerDialog(
            routineType = routine,
            voiceCoachEnabled = profile.voiceCoachEnabled,
            appLanguageCode = profile.appLanguageCode,
            onDismiss = { activeMobilityRoutine = null }
        )
    }

    val selectedSlot = weekSchedule.firstOrNull { it.dayOfWeekIso == selectedDayIso }
        ?: weekSchedule.firstOrNull { it.isToday }
        ?: weekSchedule.first()

    val greetingTitle = if (profile.userFirstName.isNotBlank()) {
        "Hi, ${profile.userFirstName}"
    } else {
        "Apex Coach"
    }

    if (showAdjustTodaySheet) {
        val activeDaySpecForSheet = selectedSlot.assignedDaySpec ?: uiState.activeCombatDay
        AdjustTodayBottomSheet(
            profile = profile,
            workoutDaySpec = activeDaySpecForSheet,
            onDismiss = { showAdjustTodaySheet = false },
            onSelectDailyReadiness = onSelectDailyReadiness,
            onSelectWorkoutIntensity = onSelectWorkoutIntensity,
            onToggleTemporaryTodayEnvironment = onToggleTemporaryTodayEnvironment,
            onStartExpressWorkout = { expressSession ->
                showAdjustTodaySheet = false
                onStartQuickStrikeWorkout(expressSession)
            },
            onLaunchMobilityRoutine = { routine ->
                showAdjustTodaySheet = false
                activeMobilityRoutine = routine
            }
        )
    }

    FitnessAtmosphericContainer(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .testTag("home_dashboard_list"),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // 1. Calm Executive Top Bar: Crest + Greeting/Status on Left, Clean Pro + Settings on Right
            val activeEnvStatusText = when {
                profile.isTodayEnvironmentOverridden && profile.trainingEnvironment == TrainingEnvironment.HOME -> "Home"
                profile.isTodayEnvironmentOverridden && profile.trainingEnvironment == TrainingEnvironment.GYM -> "Gym"
                profile.trainingEnvironment == TrainingEnvironment.GYM -> "Gym"
                else -> "Home"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FastDrawableImage(
                        resId = R.drawable.img_apex_emblem_unisex_1797800768497,
                        contentDescription = "Apex Coach Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.dp, DashHairline, CircleShape)
                            .testTag("img_apex_header_crest")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = greetingTitle,
                            fontSize = 21.sp,
                            color = DashInk,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.testTag("badge_dashboard_streak"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (uiState.currentStreakDays > 0) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = TimerAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = if (uiState.currentStreakDays > 0) {
                                    "${uiState.currentStreakDays}d streak • Week ${fourWeekTrack.activeViewedWeek} • $activeEnvStatusText"
                                } else {
                                    "Week ${fourWeekTrack.activeViewedWeek} of 4 • $activeEnvStatusText"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = DashBodySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("env_status_indicator")
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!profile.apexPlanTier.isPro) {
                        Surface(
                            onClick = onOpenProPaywall,
                            shape = RoundedCornerShape(999.dp),
                            color = PureWhiteCard,
                            border = BorderStroke(1.dp, TimerAmber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_home_pro_pill")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "PRO",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = TimerAmber,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("badge_home_pro_active")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Apex Pro Active",
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "PRO",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                    color = Color(0xFF10B981),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onRecalibrateClick,
                        modifier = Modifier
                            .size(48.dp)
                            .background(PureWhiteCard, CircleShape)
                            .border(1.dp, DashHairline, CircleShape)
                            .testTag("btn_recalibrate_physique")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = strings.navSettings,
                            tint = DashInk,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // 2. Conditional MidwayWorkoutResumeCard (only if a session is paused mid-workout)
            uiState.midwayWorkout?.let { midwaySnapshot ->
                MidwayWorkoutResumeCard(
                    snapshot = midwaySnapshot,
                    onContinueWorkout = onResumeMidwayWorkout,
                    onStartNewWorkout = onRestartMidwayWorkout,
                    onMarkWorkoutComplete = onCompleteMidwayWorkout
                )
            }

            // 3. Weekly 7-Day Calendar Strip (with persistent TODAY indicator vs. any tapped day)
            CleanWeeklyCalendarCard(
                weekSchedule = weekSchedule,
                restDaysIso = profile.restDaysIso,
                fourWeekTrack = fourWeekTrack,
                selectedDayIso = selectedSlot.dayOfWeekIso,
                isEditingRestDays = isEditingRestDays,
                isProUnlocked = profile.apexPlanTier.isPro,
                onToggleEditMode = { isEditingRestDays = !isEditingRestDays },
                onSelectRotationWeek = onSelectRotationWeek,
                onSelectCalendarDay = { slot ->
                    if (isEditingRestDays) {
                        onToggleRestDay(slot.dayOfWeekIso)
                    } else {
                        selectedDayIso = slot.dayOfWeekIso
                        if (slot.assignedSplitIndex != null) {
                            onSelectCombatDay(slot.assignedSplitIndex)
                        }
                    }
                }
            )

            // 4. Today's Primary Guided Workout Hero Card (de-cluttered)
            if (selectedSlot.isBeforePlanStart) {
                PreStartReadyHeroCard(
                    selectedSlot = selectedSlot,
                    previewDaySpec = uiState.activeCombatDay,
                    profile = profile,
                    onOpenAdjustToday = { showAdjustTodaySheet = true },
                    onStartDayOneEarly = {
                        onSelectCombatDay(0)
                        onStartWorkoutClick()
                    }
                )
            } else if (selectedSlot.isRestDay || selectedSlot.assignedDaySpec == null) {
                val restFlowWorkout = remember(selectedSlot.dayOfWeekIso, fourWeekTrack.rotationIndex) {
                    HomeWorkoutCatalog.getRestDayBloodFlowWorkout(
                        dayOfWeekIso = selectedSlot.dayOfWeekIso,
                        rotationWeek = fourWeekTrack.rotationIndex
                    )
                }
                RestDayRecoveryHeroCard(
                    selectedSlot = selectedSlot,
                    sex = profile.biologicalSex,
                    dailyProteinGrams = report.dailyProteinFloorGrams,
                    restFlowWorkout = restFlowWorkout,
                    onOpenAdjustToday = { showAdjustTodaySheet = true },
                    onStartLightBloodFlow = { onStartQuickStrikeWorkout(restFlowWorkout) }
                )
            } else {
                val workoutDaySpec = selectedSlot.assignedDaySpec
                PrimaryGuidedWorkoutHeroCard(
                    selectedSlot = selectedSlot,
                    workoutDaySpec = workoutDaySpec,
                    profile = profile,
                    fourWeekTrack = fourWeekTrack,
                    progressionOffsets = progressionOffsets,
                    startWorkoutLabel = strings.startWorkoutCta,
                    onOpenAdjustToday = { showAdjustTodaySheet = true },
                    onStartMyWorkout = {
                        onSelectCombatDay(workoutDaySpec.dayIndex)
                        onStartWorkoutClick()
                    }
                )
            }

            // 3. Today's Fuel & Discipline Summary Card (Protein bar, Calorie bar, Water bar, Steps check)
            // (Warm-Up & Stretch routines live cleanly inside Adjust Today sheet to keep Home strictly 3 calm zones)
            CleanDailyTargetsSheet(
                sectionTitle = strings.dailyTargetsTitle,
                consumedProteinGrams = profile.consumedProteinGrams,
                targetProteinGrams = report.dailyProteinFloorGrams,
                consumedCaloriesKcal = profile.consumedCaloriesKcal,
                targetCaloriesKcal = report.caloricDeficitCeilingKcal,
                waterMilliliters = profile.waterMilliliters,
                targetWaterMl = CalibrationCalculator.dailyWaterTargetMl(profile.bodyweightKg),
                steps10kChecked = compliance.steps10kReached,
                onAddProteinGrams = onAddProteinGrams,
                onResetProteinGrams = onResetProteinGrams,
                onAddWaterMl = onAddWaterMl,
                onResetWater = onResetWater,
                onToggleSteps10k = onToggleSteps10k,
                onOpenFoodGuideClick = onOpenFoodGuideClick
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun CleanWeeklyCalendarCard(
    weekSchedule: List<DayScheduleSlot>,
    restDaysIso: Set<Int>,
    fourWeekTrack: FourWeekTrackStatus,
    selectedDayIso: Int,
    isEditingRestDays: Boolean,
    isProUnlocked: Boolean = true,
    onToggleEditMode: () -> Unit,
    onSelectRotationWeek: (Int) -> Unit,
    onSelectCalendarDay: (DayScheduleSlot) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_calendar_streak_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isEditingRestDays) {
                        "Tap days to set Rest"
                    } else {
                        "This Week"
                    },
                    fontSize = 14.sp,
                    color = DashInk,
                    fontWeight = FontWeight.Bold
                )

                if (!isEditingRestDays) {
                    val nextWeek = (fourWeekTrack.activeViewedWeek % 4) + 1
                    Surface(
                        onClick = { onSelectRotationWeek(nextWeek) },
                        shape = RoundedCornerShape(999.dp),
                        color = PureWhiteCard,
                        border = BorderStroke(1.dp, DashHairline),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_dashboard_week_rotation")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Week ${fourWeekTrack.activeViewedWeek} of 4",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 11.5.sp,
                                color = DashInk,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!isProUnlocked) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Weeks 2 to 4 unlock with Pro",
                                    tint = TimerAmber,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleEditMode() }
                    .padding(horizontal = 8.dp)
                    .testTag("btn_toggle_rest_day_editor")
            ) {
                Text(
                    text = if (isEditingRestDays) {
                        "Done"
                    } else {
                        "Rest: ${WeeklySchedulePlanner.formatRestDaysSummary(restDaysIso)}"
                    },
                    fontSize = 12.sp,
                    color = DashBodySlate,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekSchedule.forEach { slot ->
                val isSelected = !isEditingRestDays && slot.dayOfWeekIso == selectedDayIso
                val isTodayUnselected = !isEditingRestDays && slot.isToday && !isSelected
                val isLightPastOrPreStart = !isEditingRestDays &&
                    !isSelected &&
                    !slot.isToday &&
                    (slot.isBeforePlanStart || (slot.isPastThisWeek && !slot.isCompleted))

                val pillBg = when {
                    isEditingRestDays && slot.isRestDay -> DashInk
                    isSelected -> DashInk
                    isTodayUnselected -> PrimaryActionBlue.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
                val primaryTextCol = when {
                    (isEditingRestDays && slot.isRestDay) || isSelected -> OnInvertedInk
                    isTodayUnselected -> PrimaryActionBlue
                    isLightPastOrPreStart -> DashMutedSlate.copy(alpha = 0.55f)
                    slot.isRestDay -> DashMutedSlate
                    else -> DashInk
                }
                val subTextCol = when {
                    (isEditingRestDays && slot.isRestDay) || isSelected -> OnInvertedInk.copy(alpha = 0.80f)
                    isTodayUnselected -> PrimaryActionBlue
                    isLightPastOrPreStart -> DashMutedSlate.copy(alpha = 0.50f)
                    slot.isRestDay -> DashMutedSlate
                    else -> DashBodySlate
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dash_calendar_day_${slot.dayOfWeekIso}")
                ) {
                    Surface(
                        onClick = { onSelectCalendarDay(slot) },
                        enabled = isEditingRestDays || !slot.isBeforePlanStart,
                        shape = RoundedCornerShape(14.dp),
                        color = pillBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 64.dp)
                            .testTag("calendar_day_${slot.shortLabel.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (slot.isToday) {
                                Text(
                                    text = "TODAY",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.3.sp,
                                    color = if (isSelected) OnInvertedInk else PrimaryActionBlue,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("calendar_today_indicator")
                                )
                            } else {
                                Text(
                                    text = slot.shortLabel.take(1).uppercase(),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp,
                                    color = subTextCol,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "${slot.dayOfMonth}",
                                fontSize = 15.sp,
                                fontFamily = JetBrainsMonoFamily,
                                color = primaryTextCol,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            // Whisper-clean status dot instead of cramped 3rd text line
                            val dotColor = when {
                                slot.isCompleted -> DashEmerald
                                isSelected -> OnInvertedInk.copy(alpha = 0.75f)
                                slot.isToday -> PrimaryActionBlue
                                slot.isRestDay -> Color.Transparent
                                slot.isBeforePlanStart -> Color.Transparent
                                else -> DashBodySlate.copy(alpha = 0.35f)
                            }
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreStartReadyHeroCard(
    selectedSlot: DayScheduleSlot,
    previewDaySpec: CombatDaySpec,
    profile: CalibrationProfileState,
    onOpenAdjustToday: () -> Unit,
    onStartDayOneEarly: () -> Unit
) {
    val coverRes = WorkoutCoverResolver.coverForScheduledDay(
        previewDaySpec,
        profile.trainingEnvironment,
        profile.biologicalSex
    )
    val dayOneTitle = WeeklySchedulePlanner.benefitHeadlineForDay(previewDaySpec)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(20.dp), spotColor = Color(0x100F172A))
            .clip(RoundedCornerShape(20.dp))
            .testTag("card_todays_workout_hero"),
        shape = RoundedCornerShape(20.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, DashHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                FastDrawableImage(
                    resId = coverRes,
                    contentDescription = dayOneTitle,
                    alignment = Alignment.TopCenter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${selectedSlot.fullDayName.uppercase()}  •  PRE-START",
                    fontSize = 12.sp,
                    color = DashBodySlate,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp
                )
                Text(
                    text = selectedSlot.outcomeTitle,
                    fontSize = 20.sp,
                    color = DashInk,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Day 1 ($dayOneTitle) is queued for your chosen start date — or jump in early below.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = DashBodySlate
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onStartDayOneEarly,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("btn_hero_start_workout"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryActionBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Preview Day 1",
                            fontSize = 14.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    AdjustTodayOutlineButton(onClick = onOpenAdjustToday)
                }
            }
        }
    }
}

@Composable
private fun RestDayRecoveryHeroCard(
    selectedSlot: DayScheduleSlot,
    sex: BiologicalSex = BiologicalSex.MALE,
    dailyProteinGrams: Int,
    restFlowWorkout: QuickStrikeWorkout,
    onOpenAdjustToday: () -> Unit,
    onStartLightBloodFlow: () -> Unit
) {
    var selectedRestMove by remember { mutableStateOf<ApexCoachMovementSpec?>(null) }

    selectedRestMove?.let { move ->
        ExerciseMasteryCoachDialog(
            exerciseName = move.name,
            primaryMuscle = move.targetMusclePill,
            animationType = move.animationType,
            sex = sex,
            existingCues = listOf(move.formCueSummary),
            onDismiss = { selectedRestMove = null }
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(20.dp), spotColor = Color(0x100F172A))
            .clip(RoundedCornerShape(20.dp))
            .testTag("card_todays_workout_hero"),
        shape = RoundedCornerShape(20.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, DashHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                FastDrawableImage(
                    resId = WorkoutCoverResolver.coverForRestDay(sex),
                    contentDescription = "Rest Day Recovery",
                    alignment = Alignment.TopCenter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${selectedSlot.fullDayName.uppercase()}  •  REST DAY",
                        fontSize = 12.sp,
                        color = DashBodySlate,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        text = "Rest & Muscle Recovery",
                        fontSize = 21.sp,
                        lineHeight = 26.sp,
                        color = DashInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "No lifting today. Let your muscles rebuild and hit ${dailyProteinGrams}g protein.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Normal,
                        color = DashBodySlate
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DashSubtleBox)
                        .border(1.dp, InnerFrameBorder, RoundedCornerShape(14.dp))
                ) {
                    restFlowWorkout.exercises.forEachIndexed { idx, move ->
                        if (idx > 0) {
                            HorizontalDivider(color = DashDivider)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { selectedRestMove = move }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("dash_rest_pose_card_$idx"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. ${move.name}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DashInk,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp)
                            )
                            Text(
                                text = "1 × ${move.setsAndRepsLabel}",
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                                color = DashBodySlate,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onStartLightBloodFlow,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("btn_hero_start_workout"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryActionBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Start Recovery Flow",
                            fontSize = 14.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    AdjustTodayOutlineButton(onClick = onOpenAdjustToday)
                }
            }
        }
    }
}

/**
 * DE-CLUTTERED PRIMARY GUIDED WORKOUT HERO CARD:
 * - Clean 180.dp cover photo (Alignment.TopCenter) with a single metadata pill (~35 min • 5 Exercises).
 * - Schedule eyebrow (MONDAY • WEEK 1 OF 4), Workout Title, and Target Muscles.
 * - Clean vertical preview list of today's exercises (full readable names, tabular 3 × 10 • 40 kg).
 * - Action Row: Primary Royal Blue (#2563EB, 56.dp) ▶ START WORKOUT + Secondary Neutral Outline (48.dp) Adjust Today.
 */
@Composable
private fun PrimaryGuidedWorkoutHeroCard(
    selectedSlot: DayScheduleSlot,
    workoutDaySpec: CombatDaySpec,
    profile: CalibrationProfileState,
    fourWeekTrack: FourWeekTrackStatus,
    progressionOffsets: Map<String, Float>,
    startWorkoutLabel: String = "START WORKOUT",
    onOpenAdjustToday: () -> Unit,
    onStartMyWorkout: () -> Unit
) {
    val environment = profile.trainingEnvironment
    val intensityMode = profile.workoutIntensity
    val coverRes = WorkoutCoverResolver.coverForScheduledDay(
        workoutDaySpec,
        environment,
        profile.biologicalSex
    )
    val headline = WeeklySchedulePlanner.benefitHeadlineForDay(workoutDaySpec)
    var selectedDashVariant by remember { mutableStateOf<ExerciseFallbackVariant?>(null) }

    selectedDashVariant?.let { coachVar ->
        ExerciseMasteryCoachDialog(
            exerciseName = coachVar.name,
            primaryMuscle = coachVar.primaryMuscle,
            animationType = coachVar.animationType,
            sex = profile.biologicalSex,
            existingCues = coachVar.cues,
            existingBreathing = coachVar.breathingPattern,
            existingMistake = coachVar.commonMistake,
            onDismiss = { selectedDashVariant = null }
        )
    }

    val visibleExercises = remember(workoutDaySpec.exercises, intensityMode) {
        val count = when (intensityMode) {
            WorkoutIntensityMode.SIMPLE -> 3
            WorkoutIntensityMode.MODERATE -> 5
            WorkoutIntensityMode.EXTENSIVE -> 6
        }
        workoutDaySpec.exercises.take(count)
    }
    val durationMinutes = intensityMode.estMinutes
    var isPreviewExpanded by rememberSaveable(workoutDaySpec.dayIndex, selectedSlot.dayOfWeekIso) {
        mutableStateOf(false)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(22.dp), spotColor = Color(0x1C000000))
            .clip(RoundedCornerShape(22.dp))
            .testTag("card_todays_workout_hero"),
        shape = RoundedCornerShape(22.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, DashHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Cinematic Cover Photo (Alignment.TopCenter, 192.dp) with a single metadata pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(192.dp)
            ) {
                FastDrawableImage(
                    resId = coverRes,
                    contentDescription = headline,
                    alignment = Alignment.TopCenter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x26090D16),
                                    Color.Transparent,
                                    Color(0xBA090D16)
                                )
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.64f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("hero_cover_metadata_pill")
                ) {
                    Text(
                        text = "~$durationMinutes min • ${visibleExercises.size} Exercises",
                        fontSize = 12.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // 2. Clean Body: Eyebrow, Title, Target Muscles, Vertical Exercise List & Action Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val muscleFocusTags = remember(workoutDaySpec) {
                    workoutDaySpec.exercises
                        .map { WeeklySchedulePlanner.whatExerciseDealsWith(it.name, it.primaryMuscle) }
                        .distinct()
                        .take(3)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${selectedSlot.fullDayName.uppercase()} • WEEK ${fourWeekTrack.activeViewedWeek} OF 4",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = DashBodySlate,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )

                    Text(
                        text = headline,
                        fontSize = 21.sp,
                        lineHeight = 26.sp,
                        color = DashInk,
                        fontWeight = FontWeight.Bold
                    )

                    if (muscleFocusTags.isNotEmpty()) {
                        Text(
                            text = muscleFocusTags.joinToString("  •  "),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Normal,
                            color = DashBodySlate,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Action Row FIRST: Immediate uncluttered Start Workout CTA + Adjust Today
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onStartMyWorkout,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("btn_hero_start_workout"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryActionBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = startWorkoutLabel,
                            fontSize = 15.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            maxLines = 1
                        )
                    }

                    AdjustTodayOutlineButton(onClick = onOpenAdjustToday)
                }

                // Sleek 1-tap Collapsible Exercise Preview Drawer (eliminates box-inside-box clutter)
                Surface(
                    onClick = { isPreviewExpanded = !isPreviewExpanded },
                    shape = RoundedCornerShape(12.dp),
                    color = DashSubtleBox,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_hero_toggle_exercise_preview")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isPreviewExpanded) {
                                "Hide ${visibleExercises.size} exercises"
                            } else {
                                "Preview ${visibleExercises.size} exercises"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DashInk
                        )
                        Icon(
                            imageVector = if (isPreviewExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isPreviewExpanded) "Hide exercises" else "Show exercises",
                            tint = DashBodySlate,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = isPreviewExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DashSubtleBox)
                            .border(1.dp, InnerFrameBorder, RoundedCornerShape(14.dp))
                            .testTag("hero_exercise_preview_list")
                    ) {
                        visibleExercises.forEachIndexed { idx, ex ->
                            if (idx > 0) {
                                HorizontalDivider(color = DashDivider)
                            }
                            val manualOffsetKg = progressionOffsets[ex.id] ?: 0f
                            val (displayVar, prescriptionChip) = remember(
                                ex.id,
                                idx,
                                workoutDaySpec.dayIndex,
                                profile.experienceLevel,
                                profile.bodyweightKg,
                                profile.biologicalSex,
                                profile.completedWorkoutsCount,
                                profile.weeklyFrequency,
                                fourWeekTrack.activeViewedWeek,
                                intensityMode,
                                profile.trainingEnvironment,
                                profile.dailyReadiness,
                                profile.useMetricUnits,
                                manualOffsetKg,
                                profile.exerciseLastLogs
                            ) {
                                val variants = buildFallbackVariantsFor(
                                    spec = ex,
                                    index = idx,
                                    dayIndex = workoutDaySpec.dayIndex,
                                    experienceLevel = profile.experienceLevel,
                                    bodyweightKg = profile.bodyweightKg,
                                    sex = profile.biologicalSex,
                                    completedWorkoutsCount = profile.completedWorkoutsCount,
                                    daysPerWeek = profile.weeklyFrequency.daysCount,
                                    trackWeekOverride = fourWeekTrack.activeViewedWeek,
                                    intensityMode = intensityMode,
                                    environment = profile.trainingEnvironment
                                )
                                val firstVar = ApexCoachIntelligence.applyReadinessToVariant(
                                    variant = variants.first(),
                                    readiness = profile.dailyReadiness,
                                    isMainWorkout = true
                                )
                                val target = ProgressiveLoadEngine.computeTarget(
                                    defaultLoadKg = ex.defaultLoadKg,
                                    specTotalSets = firstVar.totalSets,
                                    baseRepsOrSeconds = firstVar.targetRepsCount,
                                    isTimedSeconds = firstVar.isTimedSeconds,
                                    isBodyweight = firstVar.isBodyweight,
                                    bodyweightKg = profile.bodyweightKg,
                                    sex = profile.biologicalSex,
                                    experience = profile.experienceLevel,
                                    completedWorkoutsCount = profile.completedWorkoutsCount,
                                    manualOffsetKg = manualOffsetKg,
                                    daysPerWeek = profile.weeklyFrequency.daysCount,
                                    trackWeekOverride = fourWeekTrack.activeViewedWeek,
                                    intensityMode = intensityMode,
                                    exerciseName = firstVar.name,
                                    lastLogs = profile.exerciseLastLogs
                                )
                                val weightStr = WorkoutPerformanceEngine.formatWeightValue(
                                    weightKg = target.loadKg,
                                    useMetricUnits = profile.useMetricUnits
                                )
                                val chip = if (firstVar.isBodyweight || target.loadKg <= 0f) {
                                    "${target.sets} × ${if (target.isTimedSeconds) "${target.repsOrSeconds}s" else "${target.repsOrSeconds}"}"
                                } else {
                                    "${target.sets} × ${target.repsOrSeconds} • $weightStr"
                                }
                                firstVar to chip
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { selectedDashVariant = displayVar }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("dash_pose_card_$idx"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. ${displayVar.name}",
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DashInk,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp)
                                )

                                Text(
                                    text = prescriptionChip,
                                    fontSize = 12.sp,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DashBodySlate,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdjustTodayOutlineButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, DashHairline),
        modifier = modifier
            .height(48.dp)
            .defaultMinSize(minWidth = 116.dp, minHeight = 48.dp)
            .testTag("btn_hero_adjust_today")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = DashInk,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Adjust Today",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = DashInk,
                maxLines = 1
            )
        }
    }
}

/**
 * Material 3 ModalBottomSheet opened by tapping "Adjust Today" on the Hero Card:
 * 1. Today's Readiness (Fresh / Normal / Tired & Sore)
 * 2. Session Length (Express 8-Min / Simple 3 Moves / Standard 5 Moves / Extensive 6 Moves)
 * 3. Temporary Environment Override (Train at Home Today Only / Train at Gym Today Only)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdjustTodayBottomSheet(
    profile: CalibrationProfileState,
    workoutDaySpec: CombatDaySpec,
    onDismiss: () -> Unit,
    onSelectDailyReadiness: (DailyReadinessState) -> Unit,
    onSelectWorkoutIntensity: (WorkoutIntensityMode) -> Unit,
    onToggleTemporaryTodayEnvironment: () -> Unit,
    onStartExpressWorkout: (QuickStrikeWorkout) -> Unit,
    onLaunchMobilityRoutine: (com.example.domain.GuidedMobilityRoutineType) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val headline = WeeklySchedulePlanner.benefitHeadlineForDay(workoutDaySpec)
    val dayGroup = remember(workoutDaySpec.title, headline) {
        ExerciseResearchMatrix.inferMuscleGroup(workoutDaySpec.title, headline)
    }
    val effectiveDayLevel = remember(profile.experienceLevel, profile.muscleDifficultyOverrides, dayGroup) {
        ExerciseResearchMatrix.resolveEffectiveLevel(
            globalLevel = profile.experienceLevel,
            muscleGroup = dayGroup,
            perMuscleOverrides = profile.muscleDifficultyOverrides
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhiteCard,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("sheet_adjust_today")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Adjust Today's Session",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = DashInk
                )
                Text(
                    text = "Adapt readiness, session length, or today's location without changing your permanent plan.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = DashBodySlate
                )
            }

            // 1. Today's Readiness (Fresh / Normal / Tired & Sore)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TODAY'S READINESS",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DashBodySlate,
                    letterSpacing = 0.5.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DailyReadinessState.entries.forEach { readiness ->
                        val selected = profile.dailyReadiness == readiness
                        Surface(
                            onClick = { onSelectDailyReadiness(readiness) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) DashInk else DashSubtleBox,
                            border = BorderStroke(1.dp, if (selected) DashInk else DashHairline),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dash_readiness_${readiness.id.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = readiness.shortLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) OnInvertedInk else DashInk,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Text(
                    text = profile.dailyReadiness.statusSummary,
                    fontSize = 12.sp,
                    color = DashBodySlate
                )
            }

            HorizontalDivider(color = DashDivider)

            // 2. Session Length (Express 8-Min / Simple 3 Moves / Standard 5 Moves / Extensive 6 Moves)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SESSION LENGTH",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DashBodySlate,
                    letterSpacing = 0.5.sp
                )

                val lengthOptions = listOf(
                    Triple(WorkoutIntensityMode.SIMPLE, "Simple 3 Moves", "~18 min"),
                    Triple(WorkoutIntensityMode.MODERATE, "Standard 5 Moves", "~28 min"),
                    Triple(WorkoutIntensityMode.EXTENSIVE, "Extensive 6 Moves", "~42 min")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                val express = ApexCoachIntelligence.buildExpressSessionFromScheduledDay(
                                    daySpec = workoutDaySpec,
                                    environment = profile.trainingEnvironment,
                                    level = effectiveDayLevel
                                )
                                onStartExpressWorkout(express)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = DashSubtleBox,
                            border = BorderStroke(1.dp, DashHairline),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_hero_express_8min")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = DashInk,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Express 8-Min",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DashInk,
                                    maxLines = 1
                                )
                            }
                        }

                        val simpleSelected = profile.workoutIntensity == WorkoutIntensityMode.SIMPLE
                        Surface(
                            onClick = { onSelectWorkoutIntensity(WorkoutIntensityMode.SIMPLE) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (simpleSelected) DashInk else DashSubtleBox,
                            border = BorderStroke(1.dp, if (simpleSelected) DashInk else DashHairline),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dash_intensity_simple")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = lengthOptions[0].second,
                                    fontSize = 12.sp,
                                    fontWeight = if (simpleSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (simpleSelected) OnInvertedInk else DashInk,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            lengthOptions[1] to "dash_intensity_moderate",
                            lengthOptions[2] to "dash_intensity_extensive"
                        ).forEach { (item, tag) ->
                            val (mode, label, _) = item
                            val selected = profile.workoutIntensity == mode
                            Surface(
                                onClick = { onSelectWorkoutIntensity(mode) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) DashInk else DashSubtleBox,
                                border = BorderStroke(1.dp, if (selected) DashInk else DashHairline),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(tag)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) OnInvertedInk else DashInk,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = DashDivider)

            // 3. Temporary Environment Override (Train at Home Today Only / Train at Gym Today Only)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TEMPORARY ENVIRONMENT OVERRIDE",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DashBodySlate,
                    letterSpacing = 0.5.sp
                )
                val permanentEnvName = if (profile.permanentTrainingEnvironment == TrainingEnvironment.GYM) "Gym" else "Home"
                val oppositeEnvName = if (profile.permanentTrainingEnvironment == TrainingEnvironment.GYM) "Home" else "Gym"
                val todayOverrideLabel = if (profile.isTodayEnvironmentOverridden) {
                    "Today-only override active • Return to $permanentEnvName Plan"
                } else {
                    "Train at $oppositeEnvName Today Only"
                }

                Surface(
                    onClick = onToggleTemporaryTodayEnvironment,
                    shape = RoundedCornerShape(12.dp),
                    color = if (profile.isTodayEnvironmentOverridden) NeutralToggleTrack else DashSubtleBox,
                    border = BorderStroke(1.dp, DashHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_switch_env_today_only")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (profile.isTodayEnvironmentOverridden) {
                                    if (profile.permanentTrainingEnvironment == TrainingEnvironment.GYM) Icons.Default.FitnessCenter else Icons.Default.Home
                                } else {
                                    if (profile.permanentTrainingEnvironment == TrainingEnvironment.GYM) Icons.Default.Home else Icons.Default.FitnessCenter
                                },
                                contentDescription = null,
                                tint = DashInk,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = todayOverrideLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DashInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (profile.isTodayEnvironmentOverridden) "Reset" else "Today Only",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryActionBlue
                        )
                    }
                }
            }

            HorizontalDivider(color = DashDivider)

            // 4. Guided 4-Min Dynamic Warm-Up & Cool-Down Stretch
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "GUIDED MOBILITY & RECOVERY",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DashBodySlate,
                    letterSpacing = 0.5.sp
                )
                com.example.ui.components.GuidedMobilityQuickBar(
                    appLanguageCode = profile.appLanguageCode,
                    onLaunchRoutine = onLaunchMobilityRoutine
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * TODAY'S FUEL & DISCIPLINE — ARCHITECTURAL 2×2 BENTO GRID
 * Compact, symmetrical 4-tile grid (Protein, Calories, Water, Steps) so Home stays crisp & scannable.
 */
@Composable
private fun CleanDailyTargetsSheet(
    sectionTitle: String = "Today's Fuel & Discipline",
    consumedProteinGrams: Int,
    targetProteinGrams: Int,
    consumedCaloriesKcal: Int = 0,
    targetCaloriesKcal: Int = 2000,
    waterMilliliters: Int = 0,
    targetWaterMl: Int = CalibrationCalculator.dailyWaterTargetMl(80f),
    steps10kChecked: Boolean,
    onAddProteinGrams: (Int) -> Unit,
    onResetProteinGrams: () -> Unit,
    onAddWaterMl: (Int) -> Unit = {},
    onResetWater: () -> Unit = {},
    onToggleSteps10k: () -> Unit,
    onOpenFoodGuideClick: () -> Unit
) {
    val safeTargetProtein = targetProteinGrams.coerceAtLeast(1)
    val proteinProgress = (consumedProteinGrams.toFloat() / safeTargetProtein.toFloat()).coerceIn(0f, 1f)
    val remainingGrams = (targetProteinGrams - consumedProteinGrams).coerceAtLeast(0)

    val safeTargetCalories = targetCaloriesKcal.coerceAtLeast(1200)
    val calorieProgress = (consumedCaloriesKcal.toFloat() / safeTargetCalories.toFloat()).coerceIn(0f, 1f)
    val isCaloriesExceeded = consumedCaloriesKcal > safeTargetCalories
    val remainingKcal = (safeTargetCalories - consumedCaloriesKcal).coerceAtLeast(0)

    val safeWaterTargetMl = targetWaterMl.coerceAtLeast(1)
    val waterProgress = (waterMilliliters.toFloat() / safeWaterTargetMl.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_daily_fuel_discipline_summary"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sectionTitle,
                fontSize = 17.sp,
                color = DashInk,
                fontWeight = FontWeight.Bold
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenFoodGuideClick() }
                    .padding(horizontal = 8.dp)
                    .testTag("btn_open_food_guide_from_dash")
            ) {
                Text(
                    text = "Food Guide →",
                    fontSize = 13.sp,
                    color = DashBodySlate,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // BENTO ROW 1: Protein | Calories
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tile 1: Protein
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, DashHairline),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("mini_card_protein_floor")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PROTEIN",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = DashBodySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (consumedProteinGrams > 0) {
                                Box(
                                    contentAlignment = Alignment.CenterEnd,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onResetProteinGrams() }
                                        .padding(horizontal = 4.dp)
                                        .testTag("btn_reset_protein")
                                ) {
                                    Text(
                                        text = "Reset",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DashBodySlate,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "${consumedProteinGrams}g",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (remainingGrams == 0) DashEmerald else DashInk
                            )
                            Text(
                                text = "/ ${targetProteinGrams}g",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 11.5.sp,
                                color = DashBodySlate,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        LinearProgressIndicator(
                            progress = { proteinProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (remainingGrams == 0) DashEmerald else PrimaryActionBlue,
                            trackColor = NeutralToggleTrack,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        onClick = { onAddProteinGrams(30) },
                        shape = RoundedCornerShape(10.dp),
                        color = NeutralToggleTrack,
                        border = BorderStroke(1.dp, InnerFrameBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_add_protein_30g")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "+30g Protein",
                                fontSize = 12.sp,
                                color = DashInk,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Tile 2: Calories
            Surface(
                onClick = onOpenFoodGuideClick,
                shape = RoundedCornerShape(16.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, if (isCaloriesExceeded) DashCrimson.copy(alpha = 0.55f) else DashHairline),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("mini_card_calorie_limit")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "CALORIES",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = if (isCaloriesExceeded) DashCrimson else DashBodySlate
                        )

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "$consumedCaloriesKcal",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCaloriesExceeded) DashCrimson else DashInk
                            )
                            Text(
                                text = "/ $safeTargetCalories",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 11.5.sp,
                                color = DashBodySlate,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        LinearProgressIndicator(
                            progress = { calorieProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (isCaloriesExceeded) DashCrimson else PrimaryActionBlue,
                            trackColor = NeutralToggleTrack,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .background(DashSubtleBox, RoundedCornerShape(10.dp))
                            .border(1.dp, InnerFrameBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCaloriesExceeded) {
                                "+${consumedCaloriesKcal - safeTargetCalories} over"
                            } else {
                                "$remainingKcal left • Log"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isCaloriesExceeded) DashCrimson else DashBodySlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // BENTO ROW 2: Water | Daily Steps
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tile 3: Water Hydration
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, DashHairline),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("mini_card_water_hydration")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WaterDrop,
                                    contentDescription = null,
                                    tint = DashBodySlate,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "WATER",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = DashBodySlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (waterMilliliters > 0) {
                                Box(
                                    contentAlignment = Alignment.CenterEnd,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onResetWater() }
                                        .padding(horizontal = 4.dp)
                                        .testTag("btn_reset_water")
                                ) {
                                    Text(
                                        text = "Reset",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DashBodySlate,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "${"%.1f".format(java.util.Locale.US, waterMilliliters / 1000f)}L",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (waterMilliliters >= targetWaterMl) DashEmerald else DashInk
                            )
                            Text(
                                text = "/ ${"%.1f".format(java.util.Locale.US, targetWaterMl / 1000f)}L",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 11.5.sp,
                                color = DashBodySlate,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        LinearProgressIndicator(
                            progress = { waterProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (waterMilliliters >= targetWaterMl) DashEmerald else DashInk,
                            trackColor = NeutralToggleTrack,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { onAddWaterMl(250) },
                            shape = RoundedCornerShape(10.dp),
                            color = NeutralToggleTrack,
                            border = BorderStroke(1.dp, InnerFrameBorder),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_add_water_250ml")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+250",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DashInk,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            onClick = { onAddWaterMl(500) },
                            shape = RoundedCornerShape(10.dp),
                            color = DashInk,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_add_water_500ml")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+500",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnInvertedInk,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Tile 4: Daily Steps
            Surface(
                onClick = onToggleSteps10k,
                shape = RoundedCornerShape(16.dp),
                color = PureWhiteCard,
                border = BorderStroke(
                    1.dp,
                    if (steps10kChecked) DashEmerald.copy(alpha = 0.55f) else DashHairline
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("mini_card_daily_steps")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                    contentDescription = "Daily Steps",
                                    tint = if (steps10kChecked) DashEmerald else DashBodySlate,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "STEPS",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = if (steps10kChecked) DashEmerald else DashBodySlate
                                )
                            }
                            if (steps10kChecked) {
                                Surface(
                                    shape = CircleShape,
                                    color = DashEmerald,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Done",
                                            tint = Color.Black,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, DashHairline, CircleShape)
                                )
                            }
                        }

                        Text(
                            text = "8k–10k",
                            fontFamily = JetBrainsMonoFamily,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (steps10kChecked) DashEmerald else DashInk
                        )

                        Text(
                            text = if (steps10kChecked) "Daily walk logged" else "Active recovery walk",
                            fontSize = 11.5.sp,
                            color = DashBodySlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .background(
                                if (steps10kChecked) DashEmerald.copy(alpha = 0.14f) else DashSubtleBox,
                                RoundedCornerShape(10.dp)
                            )
                            .border(
                                1.dp,
                                if (steps10kChecked) DashEmerald.copy(alpha = 0.45f) else InnerFrameBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (steps10kChecked) "Completed ✓" else "Mark Done",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (steps10kChecked) DashEmerald else DashInk,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

