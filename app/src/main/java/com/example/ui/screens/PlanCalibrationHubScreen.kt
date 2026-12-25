package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.example.data.local.TrainingEnvironment
import com.example.domain.AlarmDismissMission
import com.example.domain.AlarmSoundSource
import com.example.domain.BiologicalSex
import com.example.domain.CoachPersona
import com.example.domain.CoachTruthAndSplitAdvisor
import com.example.domain.CoachVoiceGender
import com.example.domain.CurrentBfBracket
import com.example.domain.DailyExerciseDose
import com.example.domain.ExperienceLevel
import com.example.domain.GoalBfBracket
import com.example.domain.PlanStartOption
import com.example.domain.UnitFormatter
import com.example.domain.WeeklyFrequency
import com.example.domain.WeeklySchedulePlanner
import androidx.compose.material.icons.filled.Headphones
import com.example.R
import com.example.domain.WorkoutAudioCoachMode
import com.example.domain.WorkoutIntensityMode
import com.example.data.ApexBackupManager
import com.example.system.ApexNotificationScheduler
import com.example.system.GifImageLoader
import com.example.system.OperationalCheckpoint
import com.example.ui.ApexUiState
import com.example.ui.components.ExactReminderTimePickerDialog
import com.example.ui.components.FitnessAtmosphericContainer
import com.example.ui.components.FramedStatCapsule
import com.example.ui.components.PhysiqueSilhouettePreset
import com.example.ui.components.PlanStartDatePickerDialog
import com.example.ui.components.StudioPageBannerHeader
import com.example.ui.components.TransformationSilhouetteComparisonBanner
import com.example.ui.components.WorkoutAudioCoachModeSelector
import com.example.ui.components.WorkoutCoverResolver
import java.time.LocalDate
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import androidx.compose.ui.text.TextStyle
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.HomeBackground
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmberLight

private val PlanInk: Color get() = TextPrimarySlate
private val PlanHairline: Color get() = CardBorderLight
private val PlanDivider: Color get() = SubtleDivider
private val DestructiveRed = Color(0xFFEF4444)

private data class FreeTimePreset(
    val id: String,
    val label: String,
    val timeLabel: String,
    val hour: Int,
    val minute: Int
)

private val FREE_TIME_ALARM_PRESETS = listOf(
    FreeTimePreset("morning", "Morning", "8:00 AM", 8, 0),
    FreeTimePreset("lunch", "Midday", "12:30 PM", 12, 30),
    FreeTimePreset("after_work", "Evening", "5:30 PM", 17, 30),
    FreeTimePreset("evening", "Night", "9:00 PM", 21, 0)
)

/**
 * APPLICATION SETTINGS SCREEN (Root) + DEDICATED "MY PLAN" SUB-SCREEN
 * - Root View (activeTab == 0): 100% Application Configuration ONLY:
 *   1. My Plan navigation row (drills into the My Plan sub-screen)
 *   2. General: App Language, Measurement Units (kg/cm vs lb/ft), Keep Screen On
 *   3. Notifications & Reminders: Master toggle, Free-Time Reminder time, Morning/Evening alerts
 *   4. Sound & Haptics: App Sound & Voice, Vibration Feedback
 *   5. Data & Storage: Clear Today's Logs, Restart Initial Setup, Reset All Progress Data, App Version
 *
 * - Sub-Screen (activeTab == 1): Dedicated "My Plan" screen with `<- Settings` back navigation
 *   for Body, Goal, Honest Timeline, Weekly Schedule, Rest Days, and Workout Session Volume.
 */
@Composable
fun PlanCalibrationHubScreen(
    uiState: ApexUiState,
    initialTab: Int = 0,
    onTabChanged: (Int) -> Unit = {},
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    onSelectAppThemeMode: (AppThemeMode) -> Unit = {},
    onSetUseMetricUnits: (Boolean) -> Unit = {},
    onSetKeepScreenAwake: (Boolean) -> Unit = {},
    onSetVibrationEnabled: (Boolean) -> Unit = {},
    onExportBackupToUri: (Uri) -> Unit = {},
    onRestoreBackupFromUri: (Uri) -> Unit = {},
    onClearExerciseCache: ((Long) -> Unit) -> Unit = {},
    onClearTodayDailyLogs: () -> Unit = {},
    onClearPermanentExerciseSwaps: () -> Unit = {},
    onResetAllAppProgress: () -> Unit = {},
    onSetMeasurementsKnown: (Boolean) -> Unit = {},
    onSelectVisualStartingBody: (String, CurrentBfBracket, String?) -> Unit = { _, _, _ -> },
    onSelectExercisesPerDay: (Int) -> Unit = {},
    onSelectWorkoutIntensity: (WorkoutIntensityMode) -> Unit = {},
    onSelectRestDurationSeconds: (Int) -> Unit = {},
    onSetIncludeWarmupAndStretch: (Boolean) -> Unit = {},
    onSetVoiceCoachEnabled: (Boolean) -> Unit = {},
    onSetAutoPlayWorkoutMusic: (Boolean) -> Unit = {},
    onSelectAudioCoachMode: (WorkoutAudioCoachMode) -> Unit = {},
    onUpdateBiometrics: (Float, Float, Int) -> Unit,
    onSelectBiologicalSex: (BiologicalSex) -> Unit,
    onSelectCurrentBracket: (CurrentBfBracket) -> Unit,
    onSelectGoalBracket: (GoalBfBracket) -> Unit,
    onUpdateSelectedShapeCardIds: (String?, String?) -> Unit,
    onSelectWeeklyFrequency: (WeeklyFrequency) -> Unit,
    onToggleRestDay: (Int) -> Unit = {},
    onSelectPlanStartOption: (PlanStartOption) -> Unit = {},
    onSelectCustomStartDate: (LocalDate) -> Unit = {},
    onSelectTrainingEnvironment: (TrainingEnvironment) -> Unit,
    onSelectExperienceLevel: (ExperienceLevel) -> Unit,
    onSelectRotationWeek: (Int) -> Unit = {},
    onToggleBackgroundAlarms: (Boolean) -> Unit,
    onUpdateCustomReminder: (Int, Int, Int, Boolean) -> Unit = { _, _, _, _ -> },
    onSetLoudAlarmMode: (Boolean) -> Unit = {},
    onSetPersistentAlarmNag: (Boolean) -> Unit = {},
    onSetUse24HourClock: (Boolean) -> Unit = {},
    onSetAlarmSnoozeMinutes: (Int) -> Unit = {},
    onSetCustomAlarmTone: (String, String) -> Unit = { _, _ -> },
    onSetCustomAlarmAudioFile: (String, String) -> Unit = { _, _ -> },
    onSetAlarmSoundSource: (AlarmSoundSource) -> Unit = {},
    onSetAlarmDismissMission: (AlarmDismissMission) -> Unit = {},
    onSetCoachPersona: (CoachPersona) -> Unit = {},
    onSetCoachVoiceGender: (CoachVoiceGender) -> Unit = {},
    onPreviewCoachPersona: (CoachPersona, CoachVoiceGender) -> Unit = { _, _ -> },
    onTestCheckpointAlarm: (OperationalCheckpoint) -> Unit,
    onScheduleQuickBackgroundTestAlarm: () -> Unit = {},
    onOpenProPaywall: () -> Unit = {},
    onOpenProPaywallForFeature: (com.example.domain.ApexProFeatureGate) -> Unit = { onOpenProPaywall() },
    onRestorePurchases: () -> Unit = {},
    onRerunFullOnboardingWizard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val alarmTonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri != null) {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context)
                }.getOrNull().orEmpty().ifBlank { "Custom Alarm Sound" }
                onSetCustomAlarmTone(pickedUri.toString(), title)
            } else {
                onSetCustomAlarmTone("", "Default Alarm Sound")
            }
        }
    }
    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { destUri: Uri? ->
        if (destUri != null) {
            onExportBackupToUri(destUri)
        }
    }
    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { srcUri: Uri? ->
        if (srcUri != null) {
            onRestoreBackupFromUri(srcUri)
        }
    }
    var exerciseCacheSizeBytes by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        exerciseCacheSizeBytes = withContext(Dispatchers.IO) {
            GifImageLoader.getDiskCacheSizeBytes(context)
        }
    }

    val customAudioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { pickedUri: Uri? ->
        if (pickedUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    pickedUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var displayName = "Custom Audio Track"
            runCatching {
                context.contentResolver.query(
                    pickedUri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { raw ->
                                displayName = raw.substringBeforeLast('.')
                            }
                        }
                    }
                }
            }
            onSetCustomAlarmAudioFile(pickedUri.toString(), displayName)
        }
    }
    var activeTimePickerCheckpointId by rememberSaveable { mutableIntStateOf(0) }
    var showMyPlanStartDatePicker by rememberSaveable { mutableStateOf(false) }

    if (activeTimePickerCheckpointId != 0) {
        val (pickerTitle, curH, curM) = when (activeTimePickerCheckpointId) {
            ApexNotificationScheduler.ID_MORNING_PROTEIN ->
                Triple("Morning Check-In", uiState.profile.morningReminderHour, uiState.profile.morningReminderMinute)
            ApexNotificationScheduler.ID_EVENING_RESET ->
                Triple("Evening Reminder", uiState.profile.eveningReminderHour, uiState.profile.eveningReminderMinute)
            else ->
                Triple("Main Workout Reminder", uiState.profile.workoutReminderHour, uiState.profile.workoutReminderMinute)
        }
        ExactReminderTimePickerDialog(
            title = pickerTitle,
            initialHour = curH,
            initialMinute = curM,
            use24HourFormat = uiState.profile.use24HourClock,
            onToggle24HourFormat = onSetUse24HourClock,
            onTimeConfirmed = { newHour, newMinute ->
                val targetId = activeTimePickerCheckpointId
                activeTimePickerCheckpointId = 0
                onUpdateCustomReminder(targetId, newHour, newMinute, true)
            },
            onDismiss = { activeTimePickerCheckpointId = 0 }
        )
    }

    if (showMyPlanStartDatePicker) {
        PlanStartDatePickerDialog(
            initialDateIso = uiState.profile.planStartDateIso,
            onDateSelected = { pickedDate ->
                showMyPlanStartDatePicker = false
                onSelectCustomStartDate(pickedDate)
            },
            onDismiss = { showMyPlanStartDatePicker = false }
        )
    }
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()
    val profile = uiState.profile
    val report = uiState.gapReport
    val isFemale = profile.biologicalSex == BiologicalSex.FEMALE

    var activeTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    LaunchedEffect(initialTab) {
        activeTab = initialTab.coerceIn(0, 1)
    }

    // System Back button inside My Plan returns cleanly to Application Settings
    BackHandler(enabled = activeTab == 1) {
        activeTab = 0
        onTabChanged(0)
    }

    var showBodyPicker by rememberSaveable { mutableStateOf(false) }
    var confirmFullResetArmed by rememberSaveable { mutableStateOf(false) }
    var showHealthDisclaimerDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacyPolicyDialog by rememberSaveable { mutableStateOf(false) }

    if (showHealthDisclaimerDialog) {
        AlertDialog(
            onDismissRequest = { showHealthDisclaimerDialog = false },
            containerColor = PureWhiteCard,
            title = {
                Text(
                    text = "Health & Exercise Disclaimer",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PlanInk
                )
            },
            text = {
                Text(
                    text = "Apex Coach provides general fitness, movement, and whole-food educational guidance only and is not a substitute for professional medical advice, diagnosis, or treatment.\n\nConsult a qualified physician before beginning any exercise or nutrition routine—especially if you are pregnant, postpartum, managing joint/cardiac conditions, or recovering from injury. Stop exercising immediately if you feel sharp pain, dizziness, or shortness of breath.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = TextSecondarySlate
                )
            },
            confirmButton = {
                TextButton(onClick = { showHealthDisclaimerDialog = false }) {
                    Text("Understood", fontWeight = FontWeight.ExtraBold, color = PlanInk)
                }
            }
        )
    }

    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            containerColor = PureWhiteCard,
            title = {
                Text(
                    text = "Privacy & On-Device Data Policy",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PlanInk
                )
            },
            text = {
                Text(
                    text = "Apex Coach is built offline-first to protect your privacy:\n\n" +
                        "• Local-Only Storage: Your name, goals, workout logs, custom meals, check-ins, and Before/After progress photos remain strictly inside private app storage on your phone. Zero account signup is required.\n" +
                        "• Zero Broad Media Permissions: Progress photos use the zero-permission Android Photo Picker and are never uploaded or shared with third parties.\n" +
                        "• Optional Google Play Purchases: Subscriptions (Monthly / Annual) and Founder Lifetime purchases are processed securely by Google Play Billing. Apex Coach never sees or stores your payment card details.\n" +
                        "• Offline Workouts & Cached Demos: Workouts, timers, alarms, and logging work 100% offline. Optional exercise demo animations download once over the internet and cache locally up to 50 MB (clearable anytime).\n" +
                        "• Automatic & Portable Backup: Android Auto Backup can preserve your plan & logs when switching phones, and you can export a portable JSON backup or permanently erase all local records anytime in Settings → Data & Storage.",
                    fontSize = 12.5.sp,
                    lineHeight = 18.5.sp,
                    color = TextSecondarySlate
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyPolicyDialog = false }) {
                    Text("Close", fontWeight = FontWeight.ExtraBold, color = PlanInk)
                }
            }
        )
    }

    val startOptions = SmartBodyMatcher.ALL_STARTING_BODIES
    val currentStartObj = startOptions.firstOrNull { it.id == profile.selectedStartingShapeCardId }
        ?: startOptions[2]
    val targetOptions = SmartBodyMatcher.ALL_TARGET_GOALS
    val currentTargetObj = targetOptions.firstOrNull { it.id == profile.selectedGoalCardId }
        ?: targetOptions.first()

    FitnessAtmosphericContainer(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .testTag("screen_plan_calibration_hub"),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (activeTab == 0) {
                // =========================================================================
                // ROOT SCREEN: NATIVE MATERIAL 3 SETTINGS HEADER
                // =========================================================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp)
                        .testTag("header_native_settings"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.settingsTitle,
                        fontFamily = com.example.ui.theme.OutfitDisplayFamily,
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = PlanInk
                    )
                    Text(
                        text = strings.settingsSubtitle,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Normal,
                        color = TextSecondarySlate
                    )
                }

            // Optional status toast strip when an action completes (e.g. test notification / cleared logs)
            uiState.lastDispatchStatusMessage?.let { statusMsg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftSurfaceTint,
                    border = BorderStroke(1.dp, PlanHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMsg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PlanInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // 1. MY PLAN NAVIGATION ROW (Opens dedicated My Plan sub-screen)
            Surface(
                onClick = {
                    activeTab = 1
                    onTabChanged(1)
                },
                shape = RoundedCornerShape(18.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, PlanHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
                    .testTag("card_settings_open_my_plan")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        SettingsLeadingIcon(Icons.Default.Tune)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.tabMyPlan,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PlanInk
                            )
                            Text(
                                text = "${currentTargetObj.titleFor(profile.biologicalSex)}  •  ${profile.weeklyFrequency.daysCount}d/wk",
                                fontSize = 12.sp,
                                color = TextSecondarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.testTag("btn_open_my_plan_subview")
                    ) {
                        Text(
                            text = strings.configureMyPlanCta,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondarySlate
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = TextSecondarySlate,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 1B. APEX COACH PRO MEMBERSHIP & PLAY BILLING RESTORE
            com.example.ui.components.SettingsProMembershipCard(
                activeTier = profile.apexPlanTier,
                onOpenPaywall = onOpenProPaywall,
                onRestorePurchases = onRestorePurchases
            )

            // 2. GENERAL APPLICATION SETTINGS (Units, Keep Screen On, Vibration)
            SettingsSectionGroup(
                sectionLabel = strings.generalSectionTitle,
                testTag = "card_settings_general"
            ) {
                // Measurement Units (Metric kg/cm vs Imperial lb/ft)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        SettingsLeadingIcon(Icons.Default.Straighten)
                        Column {
                            Text(
                                text = strings.unitsLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlanInk
                            )
                            Text(
                                text = if (profile.useMetricUnits) "Kilograms & centimeters" else "Pounds & feet/inches",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = TextSecondarySlate
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NeutralToggleTrack,
                        border = BorderStroke(1.dp, PlanHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(
                                true to "kg / cm",
                                false to "lb / ft"
                            ).forEach { (isMetric, unitTag) ->
                                val selected = profile.useMetricUnits == isMetric
                                Surface(
                                    onClick = { onSetUseMetricUnits(isMetric) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) PlanInk else Color.Transparent,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag(if (isMetric) "unit_chip_metric" else "unit_chip_imperial")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = unitTag,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) OnInvertedInk else PlanInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = PlanDivider)

                // 2B-2. Appearance (System | Light | Obsidian Dark)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsLeadingIcon(Icons.Default.DarkMode)
                        Column {
                            Text(
                                text = "Appearance",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlanInk
                            )
                            Text(
                                text = when (profile.appThemeMode) {
                                    AppThemeMode.SYSTEM -> "Matches your phone's light or dark setting"
                                    AppThemeMode.LIGHT -> "Clean Light Studio canvas"
                                    AppThemeMode.DARK -> "Obsidian Dark matte carbon theme"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = TextSecondarySlate
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NeutralToggleTrack,
                        border = BorderStroke(1.dp, PlanHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = profile.appThemeMode == mode
                                Surface(
                                    onClick = { onSelectAppThemeMode(mode) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) PlanInk else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("chip_theme_mode_${mode.id.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = mode.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) OnInvertedInk else PlanInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = PlanDivider)

                // 2C. Keep Screen On
                SettingsToggleRow(
                    icon = Icons.Default.ScreenLockPortrait,
                    title = strings.keepScreenOnLabel,
                    subtitle = if (profile.keepScreenAwake) {
                        "Display stays awake while app is open"
                    } else {
                        "Follows standard phone screen timeout"
                    },
                    checked = profile.keepScreenAwake,
                    onCheckedChange = onSetKeepScreenAwake,
                    switchTag = "switch_keep_screen_on"
                )
            }

            // 3. NOTIFICATIONS & REMINDERS
            val lifecycleOwner = LocalLifecycleOwner.current
            var alarmPermRefreshKey by remember { mutableIntStateOf(0) }
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        alarmPermRefreshKey += 1
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            val exactAlarmsReady = remember(alarmPermRefreshKey) {
                ApexNotificationScheduler.canScheduleExactAlarms(context)
            }
            val notificationsReady = remember(alarmPermRefreshKey) {
                ApexNotificationScheduler.areNotificationsEnabled(context)
            }
            val fullScreenAlarmReady = remember(alarmPermRefreshKey) {
                ApexNotificationScheduler.canUseFullScreenIntent(context)
            }
            val workoutFormatted = ApexNotificationScheduler.formatTime(
                profile.workoutReminderHour,
                profile.workoutReminderMinute,
                profile.use24HourClock
            )
            val workoutCountdown = ApexNotificationScheduler.formatCountdownUntil(
                ApexNotificationScheduler.computeNextTriggerMillis(
                    profile.workoutReminderHour,
                    profile.workoutReminderMinute
                )
            )

            SettingsSectionGroup(
                sectionLabel = strings.freeTimeAlarmTitle,
                testTag = "card_daily_reminders_custom",
                collapsible = true,
                initiallyExpanded = false,
                summaryLine = if (profile.backgroundAlarmsArmed) {
                    "Active • Main workout alarm at $workoutFormatted ($workoutCountdown)"
                } else {
                    "Off • Tap to configure alarms, sounds & wake missions"
                }
            ) {
                SettingsToggleRow(
                    icon = Icons.Default.NotificationsActive,
                    title = "Allow Daily Reminders",
                    subtitle = if (profile.backgroundAlarmsArmed) {
                        "Active • Main alarm at $workoutFormatted ($workoutCountdown)"
                    } else {
                        strings.freeTimeAlarmSubtitle
                    },
                    checked = profile.backgroundAlarmsArmed,
                    onCheckedChange = onToggleBackgroundAlarms,
                    switchTag = "switch_daily_reminders_master"
                )

                HorizontalDivider(color = PlanDivider)

                // Clock Format selector (12-Hour vs 24-Hour)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        SettingsLeadingIcon(Icons.Default.Schedule)
                        Column {
                            Text(
                                text = "Clock Format",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlanInk
                            )
                            Text(
                                text = if (profile.use24HourClock) "24-hour clock (e.g. 21:00)" else "12-hour clock (e.g. 09:00 PM)",
                                fontSize = 12.sp,
                                color = TextSecondarySlate
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NeutralToggleTrack,
                        border = BorderStroke(1.dp, PlanHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(
                                false to "12h",
                                true to "24h"
                            ).forEach { (is24, label) ->
                                val selected = profile.use24HourClock == is24
                                Surface(
                                    onClick = { onSetUse24HourClock(is24) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) PlanInk else Color.Transparent,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                                        .testTag(if (is24) "chip_clock_format_24h" else "chip_clock_format_12h")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) OnInvertedInk else PlanInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = PlanDivider)

                // Live Android Alarm Permission & Background Reliability Status
                val allAlarmPermsOk = exactAlarmsReady && notificationsReady && fullScreenAlarmReady
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (allAlarmPermsOk) SoftSurfaceTint else TimerAmberLight,
                    border = BorderStroke(
                        1.dp,
                        if (allAlarmPermsOk) PlanHairline else Color(0xFFF59E0B)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_alarm_health_status")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (allAlarmPermsOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (allAlarmPermsOk) Color(0xFF059669) else Color(0xFFD97706),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (allAlarmPermsOk) {
                                    "Background exact alarms ready — rings even when app is closed"
                                } else {
                                    "Android is restricting background alarms on this phone"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlanInk
                            )
                        }

                        if (!allAlarmPermsOk) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (!exactAlarmsReady && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Surface(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                        data = Uri.parse("package:${context.packageName}")
                                                    }
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = PlanInk,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 42.dp)
                                            .testTag("btn_fix_exact_alarm_perm")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = "Allow Exact Alarms (Required for On-Time Ringing)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                if (!notificationsReady) {
                                    Surface(
                                        onClick = {
                                            runCatching {
                                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                    }
                                                } else {
                                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                        data = Uri.parse("package:${context.packageName}")
                                                    }
                                                }
                                                context.startActivity(intent)
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = PlanInk,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 42.dp)
                                            .testTag("btn_fix_notif_perm")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = "Enable Notifications in Android Settings",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                if (!fullScreenAlarmReady && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                    Surface(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                                        data = Uri.parse("package:${context.packageName}")
                                                    }
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = NeutralToggleTrack,
                                        border = BorderStroke(1.dp, PlanHairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 42.dp)
                                            .testTag("btn_fix_fullscreen_alarm_perm")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = "Allow Full-Screen Lockscreen Wake-Up",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = PlanInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = PlanDivider)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "FREE-TIME REMINDER PRESETS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondarySlate,
                        letterSpacing = 0.4.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FREE_TIME_ALARM_PRESETS.forEach { preset ->
                            val isPresetActive = profile.backgroundAlarmsArmed &&
                                profile.workoutReminderEnabled &&
                                profile.workoutReminderHour == preset.hour &&
                                profile.workoutReminderMinute == preset.minute
                            val presetTimeFormatted = ApexNotificationScheduler.formatTime(
                                preset.hour,
                                preset.minute,
                                profile.use24HourClock
                            )
                            Surface(
                                onClick = {
                                    onUpdateCustomReminder(
                                        ApexNotificationScheduler.ID_WORKOUT_TIME,
                                        preset.hour,
                                        preset.minute,
                                        true
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isPresetActive) PlanInk else NeutralToggleTrack,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp)
                                    .testTag("preset_alarm_${preset.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = preset.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isPresetActive) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isPresetActive) OnInvertedInk else PlanInk,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = presetTimeFormatted,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = if (isPresetActive) OnInvertedInk.copy(alpha = 0.82f) else TextSecondarySlate,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = PlanDivider)

                CustomReminderTimeRow(
                    title = "Main Workout Alarm",
                    subtitle = if (profile.backgroundAlarmsArmed && profile.workoutReminderEnabled) {
                        "Rings $workoutCountdown"
                    } else {
                        "Tap time to pick exact minute"
                    },
                    hourOfDay = profile.workoutReminderHour,
                    minute = profile.workoutReminderMinute,
                    use24HourClock = profile.use24HourClock,
                    enabled = profile.backgroundAlarmsArmed && profile.workoutReminderEnabled,
                    timeButtonTag = "btn_pick_time_workout",
                    onOpenExactTimePicker = {
                        activeTimePickerCheckpointId = ApexNotificationScheduler.ID_WORKOUT_TIME
                    },
                    onToggleEnabled = { next ->
                        onUpdateCustomReminder(
                            ApexNotificationScheduler.ID_WORKOUT_TIME,
                            profile.workoutReminderHour,
                            profile.workoutReminderMinute,
                            next
                        )
                    }
                )

                HorizontalDivider(color = PlanDivider)

                SettingsToggleRow(
                    icon = Icons.Default.Alarm,
                    title = "Loud Ringing Alarm",
                    subtitle = if (profile.loudAlarmModeEnabled) {
                        "Loops loud alarm audio + strong vibration with wake-up screen"
                    } else {
                        "Quiet notification banner only (no looping alarm sound)"
                    },
                    checked = profile.loudAlarmModeEnabled,
                    onCheckedChange = onSetLoudAlarmMode,
                    switchTag = "switch_loud_alarm_mode"
                )

                if (profile.loudAlarmModeEnabled) {
                    HorizontalDivider(color = PlanDivider)

                    SettingsToggleRow(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        title = "Relentless Coach Alarm",
                        subtitle = if (profile.persistentAlarmNagEnabled) {
                            "Spoken hype callouts while ringing, 2-tap dismiss guard & auto re-ring every 3m (up to 3×) if ignored"
                        } else {
                            "Single alarm ring with 1-tap dismiss (no follow-up nags)"
                        },
                        checked = profile.persistentAlarmNagEnabled,
                        onCheckedChange = onSetPersistentAlarmNag,
                        switchTag = "switch_persistent_alarm_nag"
                    )

                    HorizontalDivider(color = PlanDivider)

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("section_alarm_dismiss_mission")
                    ) {
                        Text(
                            text = "WAKE-UP DISMISS MISSION",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate,
                            letterSpacing = 0.4.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AlarmDismissMission.entries.forEach { mission ->
                                val selected = profile.alarmDismissMission == mission
                                val isUnlocked = com.example.domain.ApexMonetizationEngine.isAlarmMissionUnlocked(
                                    mission,
                                    profile.apexPlanTier
                                )
                                Surface(
                                    onClick = {
                                        if (isUnlocked) {
                                            onSetAlarmDismissMission(mission)
                                        } else {
                                            onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.ALARM_MISSIONS)
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) PlanInk else NeutralToggleTrack,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("chip_alarm_mission_${mission.id.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (isUnlocked) mission.shortBadge else "${mission.shortBadge} • PRO",
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) OnInvertedInk else PlanInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = profile.alarmDismissMission.subtitle,
                            fontSize = 12.sp,
                            color = TextSecondarySlate
                        )
                    }

                    HorizontalDivider(color = PlanDivider)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ALARM SOUND SOURCE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate,
                            letterSpacing = 0.4.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AlarmSoundSource.entries.forEach { source ->
                                val selected = profile.alarmSoundSource == source
                                Surface(
                                    onClick = { onSetAlarmSoundSource(source) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) PlanInk else NeutralToggleTrack,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("chip_alarm_source_${source.id.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = source.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) OnInvertedInk else PlanInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        when (profile.alarmSoundSource) {
                            AlarmSoundSource.PERSONA_SOUNDSCAPE -> {
                                Surface(
                                    onClick = {
                                        onPreviewCoachPersona(profile.coachPersona, profile.coachVoiceGender)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = NeutralToggleTrack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("btn_preview_alarm_soundscape")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = "Persona alarm soundscape",
                                                tint = PlanInk,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Clean Built-in Alarm Pulse",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = PlanInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Minimal clock tone + ${profile.coachPersona.title} voice • Tap to hear voice",
                                                    fontSize = 11.sp,
                                                    color = TextSecondarySlate,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Preview persona soundscape",
                                            tint = PlanInk,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            AlarmSoundSource.PHONE_RINGTONE -> {
                                Surface(
                                    onClick = {
                                        val currentUri = profile.customAlarmToneUri
                                            .takeIf { it.isNotBlank() }
                                            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                        val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose Phone Alarm Ringtone")
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
                                        }
                                        runCatching { alarmTonePickerLauncher.launch(pickerIntent) }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = NeutralToggleTrack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("btn_pick_alarm_sound")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = "Phone ringtone",
                                                tint = PlanInk,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Phone Alarm Ringtone",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = PlanInk
                                                )
                                                Text(
                                                    text = profile.customAlarmToneTitle.ifBlank { "Default Alarm Sound" },
                                                    fontSize = 12.sp,
                                                    color = TextSecondarySlate,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Pick phone ringtone",
                                            tint = TextSecondarySlate,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            AlarmSoundSource.DEVICE_AUDIO_FILE -> {
                                Surface(
                                    onClick = {
                                        runCatching {
                                            customAudioFilePickerLauncher.launch(arrayOf("audio/*"))
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = NeutralToggleTrack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("btn_pick_device_audio_file")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AudioFile,
                                                contentDescription = "Choose MP3 or audio file",
                                                tint = PlanInk,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Choose Any Song / MP3 File",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = PlanInk
                                                )
                                                Text(
                                                    text = if (profile.customAlarmToneUri.isNotBlank()) {
                                                        profile.customAlarmToneTitle
                                                    } else {
                                                        "Tap to pick any MP3, M4A, WAV, or voice clip"
                                                    },
                                                    fontSize = 12.sp,
                                                    color = TextSecondarySlate,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Browse audio files",
                                            tint = TextSecondarySlate,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SNOOZE LENGTH",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate,
                            letterSpacing = 0.4.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 10, 15).forEach { mins ->
                                val selected = profile.alarmSnoozeMinutes == mins
                                Surface(
                                    onClick = { onSetAlarmSnoozeMinutes(mins) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) PlanInk else NeutralToggleTrack,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 52.dp, minHeight = 36.dp)
                                        .testTag("chip_alarm_snooze_$mins")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${mins}m",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) OnInvertedInk else PlanInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = PlanDivider)

                Text(
                    text = "OPTIONAL EXTRA CHECK-INS (OFF BY DEFAULT)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondarySlate,
                    letterSpacing = 0.4.sp
                )

                CustomReminderTimeRow(
                    title = "Morning Check-In",
                    subtitle = "Optional hydration & breakfast protein alert",
                    hourOfDay = profile.morningReminderHour,
                    minute = profile.morningReminderMinute,
                    use24HourClock = profile.use24HourClock,
                    enabled = profile.backgroundAlarmsArmed && profile.morningReminderEnabled,
                    timeButtonTag = "btn_pick_time_morning",
                    onOpenExactTimePicker = {
                        activeTimePickerCheckpointId = ApexNotificationScheduler.ID_MORNING_PROTEIN
                    },
                    onToggleEnabled = { next ->
                        onUpdateCustomReminder(
                            ApexNotificationScheduler.ID_MORNING_PROTEIN,
                            profile.morningReminderHour,
                            profile.morningReminderMinute,
                            next
                        )
                    }
                )

                HorizontalDivider(color = PlanDivider)

                CustomReminderTimeRow(
                    title = "Evening Check-In",
                    subtitle = "Optional end-of-day protein check",
                    hourOfDay = profile.eveningReminderHour,
                    minute = profile.eveningReminderMinute,
                    use24HourClock = profile.use24HourClock,
                    enabled = profile.backgroundAlarmsArmed && profile.eveningReminderEnabled,
                    timeButtonTag = "btn_pick_time_evening",
                    onOpenExactTimePicker = {
                        activeTimePickerCheckpointId = ApexNotificationScheduler.ID_EVENING_RESET
                    },
                    onToggleEnabled = { next ->
                        onUpdateCustomReminder(
                            ApexNotificationScheduler.ID_EVENING_RESET,
                            profile.eveningReminderHour,
                            profile.eveningReminderMinute,
                            next
                        )
                    }
                )

                // Instant preview + 15-second real background OS test
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            val previewCheckpoint = ApexNotificationScheduler.DAILY_CHECKPOINTS[1].copy(
                                hourOfDay = profile.workoutReminderHour,
                                minute = profile.workoutReminderMinute,
                                timeLabel = workoutFormatted
                            )
                            onTestCheckpointAlarm(previewCheckpoint)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (profile.loudAlarmModeEnabled) PlanInk else NeutralToggleTrack,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_send_test_notification")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (profile.loudAlarmModeEnabled) "Ring Now" else "Test Banner",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (profile.loudAlarmModeEnabled) OnInvertedInk else PlanInk,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = onScheduleQuickBackgroundTestAlarm,
                        shape = RoundedCornerShape(10.dp),
                        color = NeutralToggleTrack,
                        border = BorderStroke(1.dp, PlanHairline),
                        modifier = Modifier
                            .weight(1.25f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_test_background_alarm_15s")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Test in 15s (Lock)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlanInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 3B. COACH PERSONALITY, ROLEPLAY & VOICE GENDER (Alarm + Live Workout Coaching)
            SettingsSectionGroup(
                sectionLabel = "COACH PERSONALITY & VOICE",
                testTag = "card_settings_coach_persona"
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = "Coach personality",
                        tint = PlanInk,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Alarm & Workout Roleplay Coach",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PlanInk
                        )
                        Text(
                            text = "Shapes your wake-up alarm sound, spoken wake-up callouts, and mid-workout set encouragement — 100% offline.",
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = TextSecondarySlate
                        )
                    }
                }

                HorizontalDivider(color = PlanDivider)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "COACH VOICE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondarySlate,
                        letterSpacing = 0.4.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CoachVoiceGender.entries.forEach { gender ->
                            val selected = profile.coachVoiceGender == gender
                            Surface(
                                onClick = { onSetCoachVoiceGender(gender) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) PlanInk else NeutralToggleTrack,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("chip_voice_gender_${gender.id.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (gender == CoachVoiceGender.SYSTEM_DEFAULT) "Default" else gender.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) OnInvertedInk else PlanInk,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = PlanDivider)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoachPersona.entries.forEach { persona ->
                        val selected = profile.coachPersona == persona
                        val isUnlocked = com.example.domain.ApexMonetizationEngine.isPersonaUnlocked(
                            persona,
                            profile.apexPlanTier
                        )
                        Surface(
                            onClick = {
                                if (isUnlocked) {
                                    onSetCoachPersona(persona)
                                } else {
                                    onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.PREMIUM_COACH_PERSONAS)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) SoftSurfaceTint else PureWhiteCard,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) PlanInk else PlanHairline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("persona_card_${persona.id.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Selected persona",
                                                tint = PlanInk,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = persona.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PlanInk
                                        )
                                        if (!isUnlocked) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = com.example.ui.theme.TimerAmberLight,
                                                border = BorderStroke(1.dp, com.example.ui.theme.TimerAmber)
                                            ) {
                                                Text(
                                                    text = "PRO",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = com.example.ui.theme.TimerAmber,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = persona.subtitle,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = TextSecondarySlate
                                    )
                                }

                                if (isUnlocked) {
                                    Surface(
                                        onClick = {
                                            onPreviewCoachPersona(persona, profile.coachVoiceGender)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) PlanInk else NeutralToggleTrack,
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                                            .testTag("btn_preview_persona_${persona.id.lowercase()}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Preview ${persona.title}",
                                                tint = if (selected) OnInvertedInk else PlanInk,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                text = "Listen",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) OnInvertedInk else PlanInk
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        onClick = {
                                            onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.PREMIUM_COACH_PERSONAS)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = com.example.ui.theme.TimerAmberLight,
                                        border = BorderStroke(1.dp, com.example.ui.theme.TimerAmber.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                                            .testTag("btn_locked_persona_${persona.id.lowercase()}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "${persona.title} locked to Pro",
                                                tint = com.example.ui.theme.TimerAmber,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Locked",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = com.example.ui.theme.TimerAmber
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. SOUND & HAPTICS (App Audio, Voice Coach Mode & Vibration)
            SettingsSectionGroup(
                sectionLabel = strings.soundAndHapticsTitle,
                testTag = "card_settings_sound_haptics",
                collapsible = true,
                initiallyExpanded = false,
                summaryLine = "Voice guidance, haptic pulses & workout music"
            ) {
                WorkoutAudioCoachModeSelector(
                    selectedMode = profile.audioCoachMode,
                    onSelectMode = onSelectAudioCoachMode,
                    testTagPrefix = "settings_audio_mode"
                )

                HorizontalDivider(color = PlanDivider)

                SettingsToggleRow(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = strings.soundEffectsLabel,
                    subtitle = if (profile.voiceCoachEnabled) {
                        "Motivating rep counts, 30s encouragement & rest alerts on"
                    } else {
                        "Voice coach muted — music or silent mode"
                    },
                    checked = profile.voiceCoachEnabled,
                    onCheckedChange = onSetVoiceCoachEnabled,
                    switchTag = "switch_voice_coach"
                )

                HorizontalDivider(color = PlanDivider)

                SettingsToggleRow(
                    icon = Icons.Default.Vibration,
                    title = strings.vibrationLabel,
                    subtitle = if (profile.vibrationEnabled) {
                        "Tactile haptic pulses enabled"
                    } else {
                        "Off — no device vibration"
                    },
                    checked = profile.vibrationEnabled,
                    onCheckedChange = onSetVibrationEnabled,
                    switchTag = "switch_vibration_feedback"
                )

                HorizontalDivider(color = PlanDivider)

                SettingsToggleRow(
                    icon = Icons.Default.Headphones,
                    title = "Auto-Start Workout Music",
                    subtitle = if (profile.autoPlayWorkoutMusic) {
                        "Starts motivating workout music automatically during sets"
                    } else {
                        "Manual — tap Play on the Music card anytime"
                    },
                    checked = profile.autoPlayWorkoutMusic,
                    onCheckedChange = onSetAutoPlayWorkoutMusic,
                    switchTag = "switch_auto_play_workout_music"
                )
            }

            // 5. LEGAL, MEDICAL SAFETY & PRIVACY (Play Store Consumer Transparency)
            SettingsSectionGroup(
                sectionLabel = "Legal & Safety",
                testTag = "card_settings_legal_safety",
                collapsible = true,
                initiallyExpanded = false,
                summaryLine = "Health notice & 100% on-device privacy policy"
            ) {
                SettingsActionRow(
                    icon = Icons.Default.Info,
                    title = "Health & Medical Disclaimer",
                    subtitle = "Safe training guidelines & physician consultation notice",
                    onClick = { showHealthDisclaimerDialog = true },
                    testTag = "btn_health_disclaimer"
                )

                HorizontalDivider(color = PlanDivider)

                SettingsActionRow(
                    icon = Icons.Default.Lock,
                    title = "Privacy & On-Device Data Policy",
                    subtitle = "100% local storage • Zero cloud selling of personal stats",
                    onClick = { showPrivacyPolicyDialog = true },
                    testTag = "btn_privacy_policy"
                )
            }

            // 6. DATA & STORAGE (Backup/Restore, Exercise Cache, Logs, Full Reset)
            SettingsSectionGroup(
                sectionLabel = strings.dataAndResetTitle,
                testTag = "card_settings_data_storage",
                collapsible = true,
                initiallyExpanded = false,
                summaryLine = "JSON backup, offline cache & full plan reset"
            ) {
                SettingsActionRow(
                    icon = Icons.Default.Download,
                    title = "Export Backup (JSON)",
                    subtitle = "Save ${profile.workoutHistory.size} workouts, lift logs & plan settings offline",
                    onClick = {
                        backupExportLauncher.launch(ApexBackupManager.suggestedBackupFilename())
                    },
                    testTag = "btn_export_backup"
                )

                HorizontalDivider(color = PlanDivider)

                SettingsActionRow(
                    icon = Icons.Default.UploadFile,
                    title = "Restore Backup",
                    subtitle = "Import a saved Apex Coach .json backup file",
                    onClick = {
                        backupRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    testTag = "btn_restore_backup"
                )

                HorizontalDivider(color = PlanDivider)

                SettingsActionRow(
                    icon = Icons.Default.CleaningServices,
                    title = "Clear Exercise Preview Cache",
                    subtitle = "${GifImageLoader.formatCacheSize(exerciseCacheSizeBytes)} used (capped at 50 MB max) • Tap to free space",
                    onClick = {
                        onClearExerciseCache { remaining ->
                            exerciseCacheSizeBytes = remaining
                        }
                    },
                    testTag = "btn_clear_exercise_cache"
                )

                HorizontalDivider(color = PlanDivider)

                SettingsActionRow(
                    icon = Icons.Default.Refresh,
                    title = strings.clearTodayLogsLabel,
                    subtitle = "Reset today's logged protein & daily checkmarks",
                    onClick = onClearTodayDailyLogs,
                    testTag = "btn_clear_today_logs"
                )

                HorizontalDivider(color = PlanDivider)

                SettingsActionRow(
                    icon = Icons.Default.FitnessCenter,
                    title = "Reset Saved Exercise Swaps (${profile.permanentExerciseSwaps.size})",
                    subtitle = if (profile.permanentExerciseSwaps.isEmpty()) {
                        "Using default researched commercial gym & home moves"
                    } else {
                        "Restore all permanently swapped exercises back to default"
                    },
                    onClick = onClearPermanentExerciseSwaps,
                    testTag = "btn_clear_permanent_swaps"
                )

                if (profile.muscleDifficultyOverrides.isNotEmpty() || !profile.lastWorkoutFeedbackNote.isNullOrBlank()) {
                    HorizontalDivider(color = PlanDivider)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("card_active_muscle_calibrations"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "ACTIVE AUTO-CALIBRATION (${profile.muscleDifficultyOverrides.size} MUSCLE GROUPS)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PlanInk
                        )
                        profile.lastWorkoutFeedbackNote?.let { note ->
                            Text(
                                text = note,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Normal,
                                color = TextSecondarySlate
                            )
                        }
                    }
                }

                HorizontalDivider(color = PlanDivider)

                SettingsActionRow(
                    icon = Icons.Default.Tune,
                    title = strings.restartSetupWizard,
                    subtitle = "Re-open the initial onboarding setup flow",
                    onClick = onRerunFullOnboardingWizard,
                    testTag = "btn_rerun_setup_wizard"
                )

                HorizontalDivider(color = PlanDivider)

                SettingsActionRow(
                    icon = Icons.Default.DeleteOutline,
                    title = if (confirmFullResetArmed) {
                        "Tap Again to Confirm Full Reset"
                    } else {
                        strings.resetAllProgressLabel
                    },
                    subtitle = if (confirmFullResetArmed) {
                        "Clears all saved check-ins and completed history"
                    } else {
                        "Erase local history and start fresh from Day 1"
                    },
                    tintColor = if (confirmFullResetArmed) DestructiveRed else PlanInk,
                    onClick = {
                        if (confirmFullResetArmed) {
                            confirmFullResetArmed = false
                            onResetAllAppProgress()
                        } else {
                            confirmFullResetArmed = true
                        }
                    },
                    testTag = "btn_reset_all_progress"
                )
            }

            // =========================================================================
            // SECTION 5B: COMMUNITY, INVITE & 1-TAP BETA FEEDBACK ($0 GROWTH ENGINE)
            // =========================================================================
            SettingsSectionGroup(
                sectionLabel = strings.betaCommunitySectionTitle,
                testTag = "settings_section_beta_community"
            ) {
                SettingsActionRow(
                    icon = Icons.Default.Feedback,
                    title = strings.betaFeedbackTitle,
                    subtitle = strings.betaFeedbackSubtitle,
                    onClick = {
                        com.example.system.TacticalAudioHaptics.triggerClickPulse(context)
                        com.example.system.ApexBetaShareHelper.launchBetaFeedback(
                            context = context,
                            languageCode = profile.appLanguageCode
                        )
                    },
                    testTag = "btn_send_beta_feedback"
                )

                HorizontalDivider(color = PlanDivider)

                SettingsActionRow(
                    icon = Icons.Default.Share,
                    title = strings.inviteFriendTitle,
                    subtitle = strings.inviteFriendSubtitle,
                    onClick = {
                        com.example.system.TacticalAudioHaptics.triggerClickPulse(context)
                        com.example.system.ApexBetaShareHelper.launchInviteFriend(
                            context = context,
                            streakDays = uiState.currentStreakDays,
                            completedWorkouts = profile.completedWorkoutsCount.coerceAtLeast(profile.workoutHistory.size),
                            languageCode = profile.appLanguageCode
                        )
                    },
                    testTag = "btn_invite_training_friend"
                )
            }

            // Clean App Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Apex Coach v1.0",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondarySlate
                )
                Text(
                    text = "Offline-First Local Storage • No Account Required",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondarySlate
                )
            }
        } else {
            // =========================================================================
            // SUB-SCREEN: DEDICATED "MY PLAN" CONFIGURATION
            // =========================================================================

            // Clean Back Bar: [ <- Settings ]   My Plan
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = {
                        activeTab = 0
                        onTabChanged(0)
                    },
                    shape = CircleShape,
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, PlanHairline),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_back_to_settings")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.settingsTitle,
                            tint = PlanInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Back to ${strings.settingsTitle}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PlanInk
                    )
                    Text(
                        text = "Body goal, honest timeline & session setup",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = TextSecondarySlate
                    )
                }
            }

            StudioPageBannerHeader(
                imageResId = WorkoutCoverResolver.bannerForOnboardingStep(5, profile.biologicalSex),
                eyebrowBadge = "My Plan",
                title = strings.tabMyPlan,
                subtitle = "${currentTargetObj.titleFor(profile.biologicalSex)}  •  ${profile.workoutIntensity.label} Mode",
                bannerHeightDp = 144,
                trailingBadgeText = "${profile.weeklyFrequency.daysCount}d / wk"
            )

            // 1. Active Body Target & Honest Un-Sugarcoated Timeline
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, PlanHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Current Body & Target Goal",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlanInk
                        )
                        Surface(
                            onClick = { showBodyPicker = !showBodyPicker },
                            shape = RoundedCornerShape(10.dp),
                            color = NeutralToggleTrack,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_toggle_body_goal_picker")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (showBodyPicker) "Done" else "Edit Body / Goal",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PlanInk
                                )
                            }
                        }
                    }

                    // Quick Biological Sex Switcher (syncs brackets + split immediately)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            BiologicalSex.MALE to "Male",
                            BiologicalSex.FEMALE to "Female"
                        ).forEach { (sexOpt, label) ->
                            val isSelectedSex = profile.biologicalSex == sexOpt
                            Surface(
                                onClick = {
                                    onSelectBiologicalSex(sexOpt)
                                    val targetFemale = sexOpt == BiologicalSex.FEMALE
                                    val syncedStartBracket = if (targetFemale) {
                                        currentStartObj.currentBracketFemale
                                    } else {
                                        currentStartObj.currentBracketMale
                                    }
                                    val syncedGoalBracket = if (targetFemale) {
                                        currentTargetObj.goalBracketFemale
                                    } else {
                                        currentTargetObj.goalBracketMale
                                    }
                                    onSelectCurrentBracket(syncedStartBracket)
                                    onSelectGoalBracket(syncedGoalBracket)
                                    onUpdateSelectedShapeCardIds(currentStartObj.id, currentTargetObj.id)
                                    onSelectVisualStartingBody(currentStartObj.id, syncedStartBracket, currentTargetObj.id)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelectedSex) PlanInk else NeutralToggleTrack,
                                border = BorderStroke(1.dp, if (isSelectedSex) PlanInk else InnerFrameBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(
                                        if (sexOpt == BiologicalSex.MALE) "chip_my_plan_sex_male"
                                        else "chip_my_plan_sex_female"
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelectedSex) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelectedSex) OnInvertedInk else PlanInk
                                    )
                                }
                            }
                        }
                    }

                    val activeBlueprint = com.example.domain.CombatSplitCatalog.describeActiveBlueprint(
                        sex = profile.biologicalSex,
                        startingShapeId = currentStartObj.id,
                        goalCardId = currentTargetObj.id,
                        currentBracket = report.currentBracket,
                        goalBracket = report.goalBracket,
                        environment = profile.trainingEnvironment
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, InnerFrameBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = activeBlueprint.repSchemeBadge,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlanInk
                            )
                            Text(
                                text = activeBlueprint.coachingSummary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Normal,
                                color = TextSecondarySlate
                            )
                        }
                    }

                    val startLabel = if (profile.measurementsKnown) {
                        "${UnitFormatter.formatWeightRounded(report.currentWeightKg, profile.useMetricUnits)} • ${currentStartObj.simpleTitle}"
                    } else {
                        currentStartObj.simpleTitle
                    }
                    val goalLabel = if (profile.measurementsKnown) {
                        "${UnitFormatter.formatWeightRounded(report.targetBodyweightKg, profile.useMetricUnits)} • ${currentTargetObj.titleFor(profile.biologicalSex)}"
                    } else {
                        currentTargetObj.titleFor(profile.biologicalSex)
                    }

                    TransformationSilhouetteComparisonBanner(
                        currentBracket = report.currentBracket,
                        goalBracket = report.goalBracket,
                        sex = profile.biologicalSex,
                        startPresetOverride = PhysiqueSilhouettePreset.fromCardId(currentStartObj.id),
                        goalPresetOverride = PhysiqueSilhouettePreset.fromCardId(currentTargetObj.id),
                        startTitleOverride = startLabel,
                        goalTitleOverride = goalLabel,
                        compactMode = true
                    )

                    HorizontalDivider(color = PlanDivider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FramedStatCapsule(
                            label = "CALORIES",
                            value = "${report.caloricDeficitCeilingKcal}",
                            subTag = "kcal / day",
                            modifier = Modifier.weight(1f)
                        )
                        FramedStatCapsule(
                            label = "PROTEIN",
                            value = "${report.dailyProteinFloorGrams}g",
                            subTag = "daily floor",
                            modifier = Modifier.weight(1f)
                        )
                        FramedStatCapsule(
                            label = "HONEST TIME",
                            value = report.honestTimeline.monthsRangeLabel,
                            subTag = "real pace",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftSurfaceTint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = report.honestTimeline.honestTruthHeadline,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlanInk
                            )
                            Text(
                                text = report.honestTimeline.honestTruthBody,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Normal,
                                color = TextSecondarySlate
                            )
                        }
                    }

                    if (showBodyPicker) {
                        HorizontalDivider(color = PlanDivider)
                        Text(
                            text = "Current Body (All 6 Realistic Types)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlanInk
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            startOptions.forEach { startOpt ->
                                val selected = currentStartObj.id == startOpt.id
                                Surface(
                                    onClick = {
                                        val bracket = if (isFemale) startOpt.currentBracketFemale else startOpt.currentBracketMale
                                        onSelectCurrentBracket(bracket)
                                        onUpdateSelectedShapeCardIds(startOpt.id, currentTargetObj.id)
                                        onSelectVisualStartingBody(startOpt.id, bracket, currentTargetObj.id)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) PlanInk else InnerFrameSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text(
                                            text = startOpt.simpleTitle,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) OnInvertedInk else PlanInk
                                        )
                                        Text(
                                            text = startOpt.plainCheck,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = if (selected) OnInvertedInk.copy(alpha = 0.80f) else TextSecondarySlate
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Target Goal (Choose Any Goal Directly)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlanInk
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            targetOptions.forEach { goalOpt ->
                                val selected = currentTargetObj.id == goalOpt.id
                                Surface(
                                    onClick = {
                                        onSelectGoalBracket(if (isFemale) goalOpt.goalBracketFemale else goalOpt.goalBracketMale)
                                        onUpdateSelectedShapeCardIds(currentStartObj.id, goalOpt.id)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) PlanInk else InnerFrameSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text(
                                            text = goalOpt.titleFor(profile.biologicalSex),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) OnInvertedInk else PlanInk
                                        )
                                        Text(
                                            text = goalOpt.musclesFor(profile.biologicalSex),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = if (selected) OnInvertedInk.copy(alpha = 0.80f) else TextSecondarySlate
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Optional Body Stats (Collapsible 1-Tap Accordion)
            val bodyStatsSummary = if (profile.measurementsKnown) {
                "${UnitFormatter.formatWeightRounded(profile.bodyweightKg, profile.useMetricUnits)} • ${UnitFormatter.formatHeight(profile.heightCm, profile.useMetricUnits)} • Age ${profile.age}"
            } else {
                "Calibrated safely from your body type"
            }
            SettingsSectionGroup(
                sectionLabel = "Scale Weight & Height",
                testTag = "card_my_plan_body_stats",
                collapsible = true,
                initiallyExpanded = false,
                summaryLine = bodyStatsSummary
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use Scale Measurements",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlanInk
                            )
                            Text(
                                text = if (profile.measurementsKnown) {
                                    "Using your entered body stats"
                                } else {
                                    "Skipped — calibrated safely from your body type"
                                },
                                fontSize = 12.sp,
                                color = TextSecondarySlate
                            )
                        }
                        Switch(
                            checked = profile.measurementsKnown,
                            onCheckedChange = onSetMeasurementsKnown,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhiteCard,
                                checkedTrackColor = PlanInk,
                                uncheckedThumbColor = TextSecondarySlate,
                                uncheckedTrackColor = SoftSurfaceTint
                            )
                        )
                    }

                    if (profile.measurementsKnown) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatStepperCard(
                                label = "WEIGHT",
                                valueText = UnitFormatter.formatWeightRounded(profile.bodyweightKg, profile.useMetricUnits),
                                onMinus = { onUpdateBiometrics((profile.bodyweightKg - 1f).coerceAtLeast(40f), profile.heightCm, profile.age) },
                                onPlus = { onUpdateBiometrics((profile.bodyweightKg + 1f).coerceAtMost(180f), profile.heightCm, profile.age) },
                                modifier = Modifier.weight(1f)
                            )
                            StatStepperCard(
                                label = "HEIGHT",
                                valueText = UnitFormatter.formatHeight(profile.heightCm, profile.useMetricUnits),
                                onMinus = { onUpdateBiometrics(profile.bodyweightKg, (profile.heightCm - 1f).coerceAtLeast(140f), profile.age) },
                                onPlus = { onUpdateBiometrics(profile.bodyweightKg, (profile.heightCm + 1f).coerceAtMost(215f), profile.age) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Weekly Schedule & Rest Days
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, PlanHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Weekly Schedule & Rest Days",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = PlanInk
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NeutralToggleTrack,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                TrainingEnvironment.GYM to Pair("Full Gym", Icons.Default.FitnessCenter),
                                TrainingEnvironment.HOME to Pair("At Home", Icons.Default.Home)
                            ).forEach { (env, pair) ->
                                val selected = profile.permanentTrainingEnvironment == env
                                Surface(
                                    onClick = { onSelectTrainingEnvironment(env) },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (selected) PureWhiteCard else Color.Transparent,
                                    shadowElevation = if (selected) 1.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("settings_env_${env.id.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = pair.second,
                                            contentDescription = null,
                                            tint = if (selected) PlanInk else TextSecondarySlate,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = pair.first,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) PlanInk else TextSecondarySlate
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val frequencyAdvice = CoachTruthAndSplitAdvisor.adviseBestFrequency(
                        direction = report.metabolicDirection,
                        experience = profile.experienceLevel,
                        selectedFrequency = profile.weeklyFrequency
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WeeklyFrequency.entries.forEach { freq ->
                            val selected = profile.weeklyFrequency == freq
                            val isBest = freq == frequencyAdvice.recommendedFrequency
                            Surface(
                                onClick = { onSelectWeeklyFrequency(freq) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) PlanInk else NeutralToggleTrack,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (isBest) "${freq.daysCount}d • Ideal" else "${freq.daysCount} Days",
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) OnInvertedInk else PlanInk,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = PlanDivider)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val todayDate = LocalDate.now()
                        val matchedOpt = PlanStartOption.matchOptionOrNull(profile.planStartDateIso, todayDate)
                        val isCustomPickedDate = matchedOpt == null || matchedOpt == PlanStartOption.START_MONDAY
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PLAN START POINT (DAY 1)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondarySlate,
                                letterSpacing = 0.4.sp
                            )
                            Text(
                                text = PlanStartOption.formatPlanStartSummary(profile.planStartDateIso, todayDate),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlanInk
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val isTodaySel = matchedOpt == PlanStartOption.START_TODAY
                            Surface(
                                onClick = { onSelectPlanStartOption(PlanStartOption.START_TODAY) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isTodaySel) PlanInk else NeutralToggleTrack,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("my_plan_start_start_today")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Today",
                                        fontSize = 12.sp,
                                        fontWeight = if (isTodaySel) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isTodaySel) OnInvertedInk else PlanInk,
                                        maxLines = 1
                                    )
                                }
                            }

                            val isTomSel = matchedOpt == PlanStartOption.START_TOMORROW
                            Surface(
                                onClick = { onSelectPlanStartOption(PlanStartOption.START_TOMORROW) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isTomSel) PlanInk else NeutralToggleTrack,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("my_plan_start_start_tomorrow")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Tomorrow",
                                        fontSize = 12.sp,
                                        fontWeight = if (isTomSel) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isTomSel) OnInvertedInk else PlanInk,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                onClick = { showMyPlanStartDatePicker = true },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCustomPickedDate) PlanInk else NeutralToggleTrack,
                                border = if (isCustomPickedDate) null else BorderStroke(1.dp, PlanHairline),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btn_my_plan_pick_start_date")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = "Pick start date",
                                        tint = if (isCustomPickedDate) OnInvertedInk else PlanInk,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isCustomPickedDate) {
                                            PlanStartOption.formatShortCustomDateLabel(profile.planStartDateIso, todayDate)
                                        } else {
                                            "Pick Date"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = if (isCustomPickedDate) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isCustomPickedDate) OnInvertedInk else PlanInk,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = PlanDivider)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "FREE TRAINING DAYS (TAP TO TOGGLE)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondarySlate,
                                letterSpacing = 0.3.sp
                            )
                            Text(
                                text = WeeklySchedulePlanner.formatTrainDaysSummary(profile.restDaysIso),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlanInk
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            uiState.weekSchedule.forEach { slot ->
                                val isTrainDay = !slot.isRestDay && !slot.isBeforePlanStart
                                Surface(
                                    onClick = { onToggleRestDay(slot.dayOfWeekIso) },
                                    shape = RoundedCornerShape(9.dp),
                                    color = when {
                                        slot.isBeforePlanStart -> SoftSurfaceTint.copy(alpha = 0.6f)
                                        isTrainDay -> PlanInk
                                        else -> NeutralToggleTrack
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 50.dp)
                                        .testTag("my_plan_rest_chip_${slot.dayOfWeekIso}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = slot.shortLabel.lowercase().replaceFirstChar { it.uppercase() },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isTrainDay) OnInvertedInk else PlanInk
                                        )
                                        Text(
                                            text = slot.shortPillTag,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = if (isTrainDay) OnInvertedInk.copy(alpha = 0.80f) else TextSecondarySlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = PlanDivider)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "COACH TRAINING TIER",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate,
                            letterSpacing = 0.3.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ExperienceLevel.entries.forEach { lvl ->
                                val selected = profile.experienceLevel == lvl
                                Surface(
                                    onClick = { onSelectExperienceLevel(lvl) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) PlanInk else NeutralToggleTrack,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = lvl.challengeLabel,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) OnInvertedInk else PlanInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = profile.experienceLevel.shortTag,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextSecondarySlate
                        )
                    }

                    HorizontalDivider(color = PlanDivider)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "4-WEEK PROGRESSIVE TRACK",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondarySlate,
                                letterSpacing = 0.3.sp
                            )
                            Surface(
                                onClick = {
                                    onSelectBiologicalSex(if (isFemale) BiologicalSex.MALE else BiologicalSex.FEMALE)
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = NeutralToggleTrack,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (isFemale) "Profile: Female ↻" else "Profile: Male ↻",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PlanInk
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (1..4).forEach { wk ->
                                val wkSelected = uiState.fourWeekTrack.activeViewedWeek == wk
                                Surface(
                                    onClick = { onSelectRotationWeek(wk) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (wkSelected) PlanInk else NeutralToggleTrack,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Week $wk",
                                            fontSize = 12.sp,
                                            fontWeight = if (wkSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (wkSelected) OnInvertedInk else PlanInk
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = uiState.fourWeekTrack.weekRuleSubtitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextSecondarySlate
                        )
                    }
                }
            }

            // 4. Workout Session Volume & Timing (Collapsible 1-Tap Accordion)
            val sessionVolumeSummary = "${profile.workoutIntensity.label} • ${profile.restDurationSeconds}s rest • Warm-Up ${if (profile.includeWarmupAndStretch) "ON" else "OFF"}"
            SettingsSectionGroup(
                sectionLabel = strings.dailyExerciseDoseTitle,
                testTag = "card_my_plan_session_volume",
                collapsible = true,
                initiallyExpanded = false,
                summaryLine = sessionVolumeSummary
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Customize session length, rest between sets & warm-up",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = TextSecondarySlate
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorkoutIntensityMode.entries.forEach { mode ->
                            val selected = profile.workoutIntensity == mode
                            Surface(
                                onClick = {
                                    onSelectWorkoutIntensity(mode)
                                    onSelectExercisesPerDay(mode.exercisesCount)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) PlanInk else InnerFrameSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .testTag("dose_option_${mode.exercisesCount}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = "${mode.label}  •  ~${mode.estMinutes} min  •  ~${mode.baseKcalBurn} kcal",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) OnInvertedInk else PlanInk
                                        )
                                        Text(
                                            text = mode.summaryLine,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = if (selected) OnInvertedInk.copy(alpha = 0.80f) else TextSecondarySlate
                                        )
                                    }
                                    Text(
                                        text = "${mode.exercisesCount}/day",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) OnInvertedInk else PlanInk
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = PlanDivider)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.restBetweenSets.uppercase(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate,
                            letterSpacing = 0.3.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(45, 60, 90, 120).forEach { sec ->
                                val selected = profile.restDurationSeconds == sec
                                Surface(
                                    onClick = { onSelectRestDurationSeconds(sec) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) PlanInk else NeutralToggleTrack,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("rest_sec_$sec")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${sec}s",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) OnInvertedInk else PlanInk
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = PlanDivider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.warmupAndStretch,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlanInk
                            )
                            Text(
                                text = if (profile.includeWarmupAndStretch) {
                                    "Includes warm-up & post-workout stretch"
                                } else {
                                    "Skipped — starts directly with main exercises"
                                },
                                fontSize = 12.sp,
                                color = TextSecondarySlate
                            )
                        }
                        Switch(
                            checked = profile.includeWarmupAndStretch,
                            onCheckedChange = onSetIncludeWarmupAndStretch,
                            modifier = Modifier.testTag("switch_include_warmup_stretch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhiteCard,
                                checkedTrackColor = PlanInk,
                                uncheckedThumbColor = TextSecondarySlate,
                                uncheckedTrackColor = SoftSurfaceTint
                            )
                        )
                    }
                }
            }

            // 5. Honest Training & Recovery Principles (Collapsible 1-Tap Accordion)
            SettingsSectionGroup(
                sectionLabel = "Honest Training & Recovery Principles",
                testTag = "card_my_plan_reality_truths",
                collapsible = true,
                initiallyExpanded = false,
                summaryLine = "${CoachTruthAndSplitAdvisor.REALITY_TRUTHS.size} evidence-based coaching principles"
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CoachTruthAndSplitAdvisor.REALITY_TRUTHS.forEachIndexed { idx, truth ->
                        if (idx > 0) HorizontalDivider(color = PlanDivider)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${idx + 1}. ${truth.headline}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlanInk
                            )
                            Text(
                                text = truth.realityBody,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = TextSecondarySlate
                            )
                        }
                    }
                }
            }
        }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SettingsSectionGroup(
    sectionLabel: String,
    testTag: String,
    collapsible: Boolean = false,
    initiallyExpanded: Boolean = true,
    summaryLine: String? = null,
    content: @Composable () -> Unit
) {
    var expanded by rememberSaveable(testTag) { mutableStateOf(if (collapsible) initiallyExpanded else true) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!collapsible) {
            Text(
                text = sectionLabel.uppercase(),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondarySlate,
                letterSpacing = 0.6.sp,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, PlanHairline),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
                .testTag(testTag)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (collapsible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 62.dp)
                            .clickable { expanded = !expanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("toggle_$testTag"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = sectionLabel,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlanInk
                            )
                            if (!summaryLine.isNullOrBlank()) {
                                Text(
                                    text = summaryLine,
                                    fontSize = 12.sp,
                                    color = TextSecondarySlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (expanded) "Collapse $sectionLabel" else "Expand $sectionLabel",
                            tint = TextSecondarySlate,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = if (collapsible) 4.dp else 16.dp,
                                bottom = 16.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (collapsible) {
                            HorizontalDivider(color = PlanDivider)
                        }
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsLeadingIcon(
    icon: ImageVector,
    tint: Color = PlanInk
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SoftSurfaceTint,
        modifier = Modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            SettingsLeadingIcon(icon)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlanInk
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondarySlate
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(switchTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnInvertedInk,
                checkedTrackColor = PlanInk,
                uncheckedThumbColor = TextSecondarySlate,
                uncheckedTrackColor = NeutralToggleTrack
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    tintColor: Color = PlanInk
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            SettingsLeadingIcon(icon = icon, tint = tintColor)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tintColor
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondarySlate
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextSecondarySlate,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun QuickPlanStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondarySlate,
            letterSpacing = 0.3.sp
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = PlanInk,
            maxLines = 1
        )
    }
}

@Composable
private fun CustomReminderTimeRow(
    title: String,
    subtitle: String,
    hourOfDay: Int,
    minute: Int,
    use24HourClock: Boolean = false,
    enabled: Boolean,
    timeButtonTag: String,
    onOpenExactTimePicker: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
                .clickable { onOpenExactTimePicker() },
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) PlanInk else TextSecondarySlate
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = TextSecondarySlate
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onOpenExactTimePicker,
                shape = RoundedCornerShape(10.dp),
                color = if (enabled) PlanInk else NeutralToggleTrack,
                border = if (enabled) null else BorderStroke(1.dp, PlanHairline),
                modifier = Modifier
                    .defaultMinSize(minWidth = 90.dp, minHeight = 48.dp)
                    .testTag(timeButtonTag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = "Pick exact time",
                        tint = if (enabled) OnInvertedInk else PlanInk,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = ApexNotificationScheduler.formatTime(hourOfDay, minute, use24HourClock),
                        fontFamily = JetBrainsMonoFamily,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) OnInvertedInk else PlanInk
                    )
                }
            }

            Switch(
                checked = enabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PureWhiteCard,
                    checkedTrackColor = PlanInk,
                    uncheckedThumbColor = TextSecondarySlate,
                    uncheckedTrackColor = NeutralToggleTrack
                )
            )
        }
    }
}
