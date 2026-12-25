package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.data.local.TrainingEnvironment
import com.example.domain.ProgressiveLoadEngine
import com.example.domain.UnitFormatter
import com.example.ui.ApexUiState
import com.example.ui.components.FitnessAtmosphericContainer
import com.example.ui.components.FramedStatCapsule
import com.example.ui.components.MonthlyWorkoutHistorySheet
import com.example.ui.components.WorkoutCoverResolver
import com.example.ui.i18n.LocalAppStrings
import java.time.LocalDate
import androidx.compose.ui.text.TextStyle
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.HomeBackground
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.OutfitDisplayFamily
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber
import com.example.ui.theme.TimerAmberLight
import kotlin.math.roundToInt

private val ProgInk: Color get() = TextPrimarySlate
private val ProgSlate: Color get() = TextSecondarySlate
private val ProgHairline: Color get() = CardBorderLight
private val ProgDivider: Color get() = SubtleDivider

private val WEEKLY_FEEL_OPTIONS = listOf(
    "Clothes Fit Better",
    "Felt Stronger",
    "More Energy",
    "Stayed Consistent"
)

/**
 * REORGANIZED, FRICTIONLESS PROGRESS & CONSISTENCY SCREEN:
 * - Zero clipped header, zero fake 84.8 kg / 89.8 cm waist numbers, zero mandatory tape measurements.
 * - Syncs directly with the user's real weight (or hides scale kg cleanly if the user skipped weight/height).
 * - Replaces tedious waist measurements with a 1-tap Mirror / Feel Check-In + optional scale weight.
 * - Shows honest un-sugarcoated goal timeline alongside 4-week workout consistency.
 */
@Composable
fun ReportProgressScreen(
    uiState: ApexUiState,
    onAddProteinGrams: (Int) -> Unit = {},
    onResetProteinGrams: () -> Unit = {},
    onToggleSteps10k: () -> Unit = {},
    onToggleZeroLiquidSugar: () -> Unit = {},
    onToggleZeroCandy: () -> Unit = {},
    onToggleZeroFriedJunk: () -> Unit = {},
    onToggleKitchenClosed8pm: () -> Unit = {},
    onDefeatCraving: (Int) -> Unit = {},
    onSubmitWeeklyAudit: (Float, Float) -> Unit = { _, _ -> },
    onSubmitWeeklyCheckIn: (Float, Float, String, Boolean) -> Unit = { w, wst, _, _ ->
        onSubmitWeeklyAudit(w, wst)
    },
    onSimulateStagnation: () -> Unit = {},
    onLogProgressiveDrop: () -> Unit = {},
    onOpenPlanSettings: () -> Unit = {},
    onImportProgressPhotoUri: (android.net.Uri) -> Unit = {},
    onDeleteProgressPhoto: (String) -> Unit = {},
    onActivateWeeklyStreakFreeze: () -> Unit = {},
    onOpenProPaywallForFeature: (com.example.domain.ApexProFeatureGate) -> Unit = {},
    onLogStrengthCurvePoint: (exerciseName: String, weightKg: Float, reps: Int) -> Unit = { _, _, _ -> },
    onAddBodyMeasurement: (waistCm: Float, chestCm: Float, armsCm: Float, thighsCm: Float) -> Unit = { _, _, _, _ -> },
    onDeleteBodyMeasurement: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val profile = uiState.profile
    val report = uiState.gapReport
    val compliance = uiState.todayCompliance
    val fourWeekTrack = uiState.fourWeekTrack
    val scrollState = rememberScrollState()

    val legacyFakeTags = remember { setOf("WEEK 01 BASELINE", "WEEK 02 AUDIT", "WEEK 03 AUDIT") }
    val cleanAudits = remember(uiState.weeklyAudits) {
        uiState.weeklyAudits.filterNot { it.auditTag in legacyFakeTags }
    }

    // Keyed to profile.bodyweightKg so it ALWAYS matches the user's actual weight (never stale 84.8 kg!)
    var draftWeightKg by rememberSaveable(profile.bodyweightKg) {
        mutableFloatStateOf(profile.bodyweightKg)
    }
    var logScaleWeight by rememberSaveable(profile.measurementsKnown) {
        mutableStateOf(profile.measurementsKnown)
    }
    var selectedFeelTag by rememberSaveable {
        mutableStateOf(WEEKLY_FEEL_OPTIONS.first())
    }
    var showOptionalWaist by rememberSaveable { mutableStateOf(false) }
    var draftWaistCm by rememberSaveable {
        mutableFloatStateOf(cleanAudits.firstOrNull()?.navelCircumferenceCm ?: 84.0f)
    }

    val completedSetsCount = uiState.completedSetKeys.size
    val totalWorkoutsDone = profile.completedWorkoutsCount
    val totalEstimatedKcalBurned = remember(profile.workoutHistory) {
        profile.workoutHistory.sumOf { it.estimatedKcal }
    }
    val totalEstimatedMinutes = remember(profile.workoutHistory) {
        profile.workoutHistory.sumOf { it.durationMinutes }
    }
    var showMonthlyHistorySheet by remember { mutableStateOf(false) }
    var activeDetailDrawer by rememberSaveable { mutableStateOf<String?>(null) }

    val activeHistoryDates = remember(profile.workoutHistory) {
        profile.workoutHistory.map { it.dateIso }.toSet()
    }

    if (showMonthlyHistorySheet) {
        MonthlyWorkoutHistorySheet(
            completedDateIsos = activeHistoryDates,
            totalWorkoutsDone = totalWorkoutsDone,
            totalKcalBurned = totalEstimatedKcalBurned,
            totalMinutesTrained = totalEstimatedMinutes,
            onDismiss = { showMonthlyHistorySheet = false }
        )
    }

    FitnessAtmosphericContainer(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .testTag("screen_progress_ledger"),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // 1. Clean Editorial Progress Header + My Plan Action Pill (Zero Heavy Banner Waste)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "CONSISTENCY & RESULTS",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProgSlate,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = strings.progressTitle,
                        fontFamily = OutfitDisplayFamily,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        color = ProgInk,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    onClick = onOpenPlanSettings,
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, ProgHairline),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_progress_open_my_plan")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "${strings.tabMyPlan} →",
                            fontSize = 12.5.sp,
                            color = ProgInk,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 2. Sleek Hairline-Divided 3-Column Summary Bar (Zero Box-in-Box Clutter)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, ProgHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_progress_top_metrics")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "$totalWorkoutsDone",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProgInk
                            )
                            Text(
                                text = "WORKOUTS",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp,
                                color = ProgSlate
                            )
                            Text(
                                text = "$completedSetsCount sets",
                                fontSize = 11.sp,
                                color = ProgSlate.copy(alpha = 0.8f)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(38.dp)
                                .background(ProgHairline)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "$totalEstimatedKcalBurned",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProgInk
                            )
                            Text(
                                text = "KCAL",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp,
                                color = ProgSlate
                            )
                            Text(
                                text = if (profile.workoutHistory.isNotEmpty()) {
                                    "~${totalEstimatedKcalBurned / profile.workoutHistory.size}/session"
                                } else {
                                    "burned"
                                },
                                fontSize = 11.sp,
                                color = ProgSlate.copy(alpha = 0.8f)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(38.dp)
                                .background(ProgHairline)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "$totalEstimatedMinutes",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProgInk
                            )
                            Text(
                                text = "MINUTES",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp,
                                color = ProgSlate
                            )
                            Text(
                                text = "trained",
                                fontSize = 11.sp,
                                color = ProgSlate.copy(alpha = 0.8f)
                            )
                        }
                    }

                    if (profile.measurementsKnown) {
                        HorizontalDivider(color = ProgHairline)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Current ${UnitFormatter.formatWeightRounded(profile.bodyweightKg, profile.useMetricUnits)} → Goal ${UnitFormatter.formatWeightRounded(report.targetBodyweightKg, profile.useMetricUnits)}",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ProgInk
                            )
                            Text(
                                text = report.honestTimeline.monthsRangeLabel,
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ProgSlate
                            )
                        }
                    }
                }
            }

            // 2A-Sprint3. Weekly Coach Report Card, Muscle Recovery Heatmap, Progress Photos & Streak Freeze
            val todayIso = remember { LocalDate.now().toString() }
            val weeklyCoachReport = remember(
                profile.workoutHistory,
                profile.weeklyFrequency,
                profile.consumedProteinGrams,
                profile.exercisePrRecords,
                profile.coachPersona,
                profile.userFirstName,
                uiState.currentStreakDays,
                report.dailyProteinFloorGrams
            ) {
                com.example.domain.Sprint3IntelligenceEngine.buildWeeklyCoachReportCard(
                    profile = profile,
                    currentStreakDays = uiState.currentStreakDays,
                    dailyProteinFloorG = report.dailyProteinFloorGrams
                )
            }
            val muscleHeatmapStatuses = remember(profile.workoutHistory) {
                com.example.domain.Sprint3IntelligenceEngine.computeMuscleRecoveryHeatmap(
                    workoutHistory = profile.workoutHistory
                )
            }
            val freezeAvailable = com.example.domain.Sprint3IntelligenceEngine.isWeeklyStreakFreezeAvailable(
                lastFreezeIso = profile.lastStreakFreezeIso,
                todayIso = todayIso
            )
            val freezeProtectedToday = com.example.domain.Sprint3IntelligenceEngine.isStreakProtectedToday(
                lastFreezeIso = profile.lastStreakFreezeIso,
                todayIso = todayIso
            )
            val daysUntilFreezeRefill = com.example.domain.Sprint3IntelligenceEngine.daysUntilNextStreakFreeze(
                lastFreezeIso = profile.lastStreakFreezeIso,
                todayIso = todayIso
            )

            val isHeatmapReportUnlocked = com.example.domain.ApexMonetizationEngine.isFeatureUnlocked(
                com.example.domain.ApexProFeatureGate.MUSCLE_HEATMAP_AND_REPORT,
                profile.apexPlanTier
            )
            val isProgressPhotoUnlocked = com.example.domain.ApexMonetizationEngine.isFeatureUnlocked(
                com.example.domain.ApexProFeatureGate.PROGRESS_PHOTO_SLIDER,
                profile.apexPlanTier
            )
            val isStreakFreezeUnlocked = com.example.domain.ApexMonetizationEngine.isFeatureUnlocked(
                com.example.domain.ApexProFeatureGate.STREAK_FREEZE_AND_MEALS,
                profile.apexPlanTier
            )

            val disciplineSummary = remember(
                profile.completedWorkoutsCount,
                profile.workoutHistory.size,
                uiState.currentStreakDays,
                profile.exercisePrRecords.size,
                profile.alarmDismissMission,
                profile.consumedProteinGrams,
                report.dailyProteinFloorGrams,
                profile.bodyMeasurementLogs.size,
                profile.progressPhotos.size
            ) {
                com.example.domain.ApexRetentionEngines.computeDisciplineProfile(
                    profile = profile,
                    currentStreakDays = uiState.currentStreakDays,
                    dailyProteinFloorG = report.dailyProteinFloorGrams
                )
            }

            val strengthSeries = remember(
                profile.strengthCurvePoints,
                profile.exercisePrRecords,
                profile.exerciseLastLogs
            ) {
                com.example.domain.ApexRetentionEngines.buildMergedStrengthSeries(profile)
            }

            // Executive Progressive-Disclosure Modal Drawer for any selected analytics module
            activeDetailDrawer?.let { drawerId ->
                ProgressExecutiveDetailSheet(
                    drawerId = drawerId,
                    onDismiss = { activeDetailDrawer = null }
                ) {
                    when (drawerId) {
                        "weekly_report" -> com.example.ui.components.WeeklyCoachReportCardView(
                            report = weeklyCoachReport,
                            persona = profile.coachPersona,
                            isProUnlocked = isHeatmapReportUnlocked,
                            onUnlockPro = {
                                activeDetailDrawer = null
                                onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.MUSCLE_HEATMAP_AND_REPORT)
                            }
                        )
                        "muscle_heatmap" -> com.example.ui.components.MuscleRecoveryHeatmapCard(
                            statuses = muscleHeatmapStatuses,
                            isProUnlocked = isHeatmapReportUnlocked,
                            onUnlockPro = {
                                activeDetailDrawer = null
                                onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.MUSCLE_HEATMAP_AND_REPORT)
                            }
                        )
                        "progress_photos" -> com.example.ui.components.ProgressPhotoCompareCard(
                            photos = profile.progressPhotos,
                            useMetricUnits = profile.useMetricUnits,
                            onImportPhotoUri = onImportProgressPhotoUri,
                            onDeletePhoto = onDeleteProgressPhoto,
                            isProUnlocked = isProgressPhotoUnlocked,
                            onUnlockPro = {
                                activeDetailDrawer = null
                                onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.PROGRESS_PHOTO_SLIDER)
                            }
                        )
                        "streak_shield" -> com.example.ui.components.WeeklyStreakFreezeCard(
                            streakDays = uiState.currentStreakDays,
                            freezeAvailable = freezeAvailable,
                            protectedToday = freezeProtectedToday,
                            daysUntilRefill = daysUntilFreezeRefill,
                            onActivateFreeze = onActivateWeeklyStreakFreeze,
                            isProUnlocked = isStreakFreezeUnlocked,
                            onUnlockPro = {
                                activeDetailDrawer = null
                                onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.STREAK_FREEZE_AND_MEALS)
                            }
                        )
                        "strength_curves" -> com.example.ui.components.StrengthCurveTrackerCard(
                            strengthSeriesByExercise = strengthSeries,
                            useMetricUnits = profile.useMetricUnits,
                            onLogManualStrengthPoint = onLogStrengthCurvePoint
                        )
                        "body_tape" -> com.example.ui.components.BodyTapeMeasurementsCard(
                            entries = profile.bodyMeasurementLogs,
                            heightCm = profile.heightCm,
                            useMetricUnits = profile.useMetricUnits,
                            onAddMeasurement = onAddBodyMeasurement,
                            onDeleteMeasurement = onDeleteBodyMeasurement
                        )
                        "discipline_rank" -> com.example.ui.components.DisciplineRankAndBadgesCard(
                            summary = disciplineSummary
                        )
                    }
                }
            }

            // ZONE 2: Executive 2x2 Coach Intelligence Hub (Zero scroll wall, zero noisy yellow promo banner)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("section_progress_coach_intelligence"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Coach Intelligence",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProgInk
                    )
                    Text(
                        text = if (profile.apexPlanTier.isPro) "PRO ACTIVE" else "TAP TO EXPLORE",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = ProgSlate
                    )
                }

                val freshMusclesCount = muscleHeatmapStatuses.count {
                    it.tier == com.example.domain.RecoveryReadinessTier.FRESH
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExecutiveIntelligenceTile(
                        icon = Icons.Default.Assessment,
                        title = "Weekly Grade",
                        metric = if (isHeatmapReportUnlocked) weeklyCoachReport.grade else "Grade ${weeklyCoachReport.grade}",
                        subtitle = if (isHeatmapReportUnlocked) "Coach report ready" else "7-day trial unlocks breakdown",
                        isLocked = !isHeatmapReportUnlocked,
                        testTag = "btn_unlock_weekly_report_pro",
                        onClick = {
                            if (isHeatmapReportUnlocked) {
                                activeDetailDrawer = "weekly_report"
                            } else {
                                onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.MUSCLE_HEATMAP_AND_REPORT)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExecutiveIntelligenceTile(
                        icon = Icons.Default.FitnessCenter,
                        title = "Muscle Recovery",
                        metric = "$freshMusclesCount/${muscleHeatmapStatuses.size} Fresh",
                        subtitle = if (isHeatmapReportUnlocked) "6-zone recovery radar" else "See recovery by muscle",
                        isLocked = !isHeatmapReportUnlocked,
                        testTag = "btn_unlock_muscle_heatmap_pro",
                        onClick = {
                            if (isHeatmapReportUnlocked) {
                                activeDetailDrawer = "muscle_heatmap"
                            } else {
                                onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.MUSCLE_HEATMAP_AND_REPORT)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExecutiveIntelligenceTile(
                        icon = Icons.Default.CameraAlt,
                        title = "Progress Photos",
                        metric = "${profile.progressPhotos.size} Saved",
                        subtitle = if (isProgressPhotoUnlocked) "Before / After slider" else "Private on-device slider",
                        isLocked = !isProgressPhotoUnlocked,
                        testTag = "btn_add_progress_photo",
                        onClick = {
                            if (isProgressPhotoUnlocked) {
                                activeDetailDrawer = "progress_photos"
                            } else {
                                onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.PROGRESS_PHOTO_SLIDER)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExecutiveIntelligenceTile(
                        icon = Icons.Default.Shield,
                        title = "Streak Shield",
                        metric = when {
                            freezeProtectedToday -> "Active"
                            freezeAvailable -> "1 Ready"
                            else -> "${daysUntilFreezeRefill}d Wait"
                        },
                        subtitle = if (isStreakFreezeUnlocked) "Protects missed days" else "Guard your streak 1×/wk",
                        isLocked = !isStreakFreezeUnlocked,
                        testTag = "btn_activate_streak_freeze",
                        onClick = {
                            if (isStreakFreezeUnlocked) {
                                activeDetailDrawer = "streak_shield"
                            } else {
                                onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.STREAK_FREEZE_AND_MEALS)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ZONE 3: Unified Deep Tracking & Analytics Menu (Progressive Disclosure — 1 clean card instead of 3 tall walls)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, ProgHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
                    .testTag("card_progress_deep_tracking_hub")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "DEEP TRACKING & BENCHMARKS",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = ProgSlate,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                    )
                    ExecutiveProgressMenuRow(
                        icon = Icons.Default.ShowChart,
                        title = "Strength Curves & PRs",
                        subtitle = if (strengthSeries.isNotEmpty()) "${strengthSeries.size} lifts logged with e1RM trends" else "Track bench, squat, pull & overhead PRs",
                        testTag = "row_open_strength_curves",
                        onClick = { activeDetailDrawer = "strength_curves" }
                    )
                    HorizontalDivider(color = ProgDivider, modifier = Modifier.padding(horizontal = 16.dp))
                    ExecutiveProgressMenuRow(
                        icon = Icons.Default.Straighten,
                        title = "Body Tape Measurements",
                        subtitle = if (profile.bodyMeasurementLogs.isNotEmpty()) "${profile.bodyMeasurementLogs.size} tape entries • Waist-to-height ratio" else "Log waist, chest, arms & hips",
                        testTag = "row_open_body_tape",
                        onClick = { activeDetailDrawer = "body_tape" }
                    )
                    HorizontalDivider(color = ProgDivider, modifier = Modifier.padding(horizontal = 16.dp))
                    ExecutiveProgressMenuRow(
                        icon = Icons.Default.EmojiEvents,
                        title = "Discipline Rank & Badges",
                        subtitle = "${disciplineSummary.currentRank.title} • ${disciplineSummary.unlockedCount}/${disciplineSummary.badges.size} badges earned",
                        testTag = "row_open_discipline_rank",
                        onClick = { activeDetailDrawer = "discipline_rank" }
                    )
                }
            }

            // 2B. History Strip + "All records" Monthly Calendar Trigger
            val last14Dates = remember {
                val today = LocalDate.now()
                (13 downTo 0).map { offset -> today.minusDays(offset.toLong()) }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, ProgHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
                    .testTag("card_streak_activity_strip")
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
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "History",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProgInk
                            )
                        }
                        Surface(
                            onClick = { showMonthlyHistorySheet = true },
                            shape = RoundedCornerShape(999.dp),
                            color = NeutralToggleTrack,
                            border = BorderStroke(1.dp, ProgHairline),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_progress_all_records")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "All records >",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ProgInk
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Active Streak & 14-Day Log",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ProgInk
                            )
                            Text(
                                text = if (uiState.currentStreakDays > 0) {
                                    "You're on a ${uiState.currentStreakDays}-day streak — keep the chain alive"
                                } else {
                                    "Finish a workout today to ignite your Day 1 streak"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = ProgSlate
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (uiState.currentStreakDays > 0) TimerAmberLight else SoftSurfaceTint,
                            border = BorderStroke(
                                1.dp,
                                if (uiState.currentStreakDays > 0) TimerAmber.copy(alpha = 0.45f) else ProgHairline
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (uiState.currentStreakDays > 0) TimerAmber else ProgSlate,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${uiState.currentStreakDays}d",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.currentStreakDays > 0) TimerAmber else ProgInk
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        last14Dates.forEachIndexed { idx, date ->
                            val iso = date.toString()
                            val trained = iso in activeHistoryDates
                            val isToday = idx == 13
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                trained -> Color(0xFF16A34A)
                                                isToday -> ProgInk.copy(alpha = 0.12f)
                                                else -> SoftSurfaceTint
                                            }
                                        )
                                        .border(
                                            width = if (isToday && !trained) 1.5.dp else 0.dp,
                                            color = if (isToday && !trained) ProgInk else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (trained) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Trained on $iso",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = date.dayOfWeek.name.first().toString(),
                                    fontSize = 12.sp,
                                    fontWeight = if (isToday || trained) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday || trained) ProgInk else ProgSlate
                                )
                            }
                        }
                    }

                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            com.example.system.TacticalAudioHaptics.triggerClickPulse(context)
                            com.example.system.VictoryShareCardRenderer.shareStreakProgressCard(
                                context = context,
                                summary = com.example.system.StreakShareSummary(
                                    athleteName = profile.userFirstName,
                                    streakDays = uiState.currentStreakDays,
                                    totalWorkoutsCompleted = profile.completedWorkoutsCount.coerceAtLeast(profile.workoutHistory.size),
                                    weeklyGrade = weeklyCoachReport.grade,
                                    persona = profile.coachPersona,
                                    last14DaysTrainedFlags = last14Dates.map { it.toString() in activeHistoryDates }
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ProgHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_share_streak_card")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = strings.shareStreakCardCta,
                            tint = ProgInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.shareStreakCardCta,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ProgInk
                        )
                    }
                }
            }

        // 3. 4-Week Consistency & Honest Goal Horizon Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, ProgHairline),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
                .testTag("card_progress_honest_horizon")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "4-Week Consistency Block",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProgInk
                        )
                        Text(
                            text = "Week ${fourWeekTrack.activeViewedWeek} of 4  •  ${fourWeekTrack.completedDaysInCycle}/${fourWeekTrack.totalDaysInCycle} workouts completed",
                            fontSize = 12.sp,
                            color = ProgSlate
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NeutralToggleTrack
                    ) {
                        Text(
                            text = report.honestTimeline.monthsRangeLabel,
                            fontFamily = JetBrainsMonoFamily,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ProgInk,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                val cycleFraction = if (fourWeekTrack.totalDaysInCycle > 0) {
                    (fourWeekTrack.completedDaysInCycle.toFloat() / fourWeekTrack.totalDaysInCycle.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }

                LinearProgressIndicator(
                    progress = { cycleFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = ProgInk,
                    trackColor = NeutralToggleTrack,
                    strokeCap = StrokeCap.Round
                )

                Text(
                    text = "${report.honestTimeline.honestTruthHeadline} — First visible milestone: ${report.honestTimeline.firstVisibleMilestone}.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Normal,
                    color = ProgSlate
                )
            }
        }

        // 3B. Completed Workouts History Log
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, ProgHairline),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
                .testTag("card_workout_history_log")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Completed Workouts Log",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProgInk
                    )
                    Text(
                        text = "${profile.workoutHistory.size} saved",
                        fontFamily = JetBrainsMonoFamily,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = ProgSlate
                    )
                }

                if (profile.workoutHistory.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, InnerFrameBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No completed sessions yet — finish Day 1 or any pack to record your workout receipt here.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Normal,
                            color = ProgSlate,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    profile.workoutHistory.take(8).forEachIndexed { idx, rec ->
                        if (idx > 0) {
                            HorizontalDivider(color = ProgDivider)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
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
                                    text = rec.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ProgInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rec.dateIso}  •  ${rec.durationMinutes} min  •  ${rec.setsCompleted} sets",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = ProgSlate
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NeutralToggleTrack
                            ) {
                                Text(
                                    text = "~${rec.estimatedKcal} kcal",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ProgInk,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Frictionless Weekly Check-In (1-Tap Mirror/Feel + Optional Scale Weight — NO mandatory waist tape!)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, ProgHairline),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.weeklyCheckInTitle,
                        fontSize = 16.sp,
                        color = ProgInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "No tape measure needed — tap how your body feels this week",
                        fontSize = 12.sp,
                        color = ProgSlate
                    )
                }

                // 2x2 Grid of 1-Tap Feel / Mirror Wins
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WEEKLY_FEEL_OPTIONS.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { option ->
                                val selected = selectedFeelTag == option
                                Surface(
                                    onClick = { selectedFeelTag = option },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) ProgInk else NeutralToggleTrack,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("feel_chip_${option.lowercase().replace(" ", "_")}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = option,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) OnInvertedInk else ProgInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = ProgDivider)

                // Optional Scale Weight Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Include Scale Weight",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ProgInk
                        )
                        Text(
                            text = if (logScaleWeight) {
                                "Updates your current weight across the app"
                            } else {
                                "Off — tracking mirror & strength wins only"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = ProgSlate
                        )
                    }
                    Switch(
                        checked = logScaleWeight,
                        onCheckedChange = { logScaleWeight = it },
                        modifier = Modifier.testTag("switch_log_scale_weight"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhiteCard,
                            checkedTrackColor = ProgInk,
                            uncheckedThumbColor = ProgSlate,
                            uncheckedTrackColor = NeutralToggleTrack
                        )
                    )
                }

                if (logScaleWeight) {
                    SingleRowWeightStepper(
                        label = "CURRENT WEIGHT",
                        valueText = UnitFormatter.formatWeightOneDecimal(draftWeightKg, profile.useMetricUnits),
                        onMinus = { draftWeightKg = (draftWeightKg - 0.5f).coerceAtLeast(40f) },
                        onPlus = { draftWeightKg = (draftWeightKg + 0.5f).coerceAtMost(180f) }
                    )
                }

                // Tucked Optional Waist Link (Hidden by default so users aren't asked for waist tape!)
                if (showOptionalWaist) {
                    val waistDisplay = if (profile.useMetricUnits) {
                        "${"%.1f".format(java.util.Locale.US, draftWaistCm)} cm"
                    } else {
                        "${"%.1f".format(java.util.Locale.US, draftWaistCm / 2.54f)} in"
                    }
                    val waistStepCm = if (profile.useMetricUnits) 0.5f else 1.27f
                    SingleRowWeightStepper(
                        label = "WAIST TAPE (OPTIONAL)",
                        valueText = waistDisplay,
                        onMinus = { draftWaistCm = (draftWaistCm - waistStepCm).coerceAtLeast(50f) },
                        onPlus = { draftWaistCm = (draftWaistCm + waistStepCm).coerceAtMost(160f) }
                    )
                } else {
                    Surface(
                        onClick = { showOptionalWaist = true },
                        shape = RoundedCornerShape(10.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, InnerFrameBorder),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_add_optional_waist")
                    ) {
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (profile.useMetricUnits) "+ Add optional waist (cm)" else "+ Add optional waist (in)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ProgSlate
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val savedTag = if (logScaleWeight) {
                            selectedFeelTag
                        } else {
                            "NO-SCALE • $selectedFeelTag"
                        }
                        onSubmitWeeklyCheckIn(
                            draftWeightKg,
                            draftWaistCm,
                            savedTag,
                            logScaleWeight
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_submit_weekly_audit"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryActionBlue,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = strings.saveCheckInCta,
                        fontSize = 15.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (cleanAudits.isNotEmpty()) {
                    HorizontalDivider(color = ProgDivider)
                    Text(
                        text = "YOUR SAVED CHECK-INS",
                        fontSize = 12.sp,
                        color = ProgSlate,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp
                    )
                    cleanAudits.take(4).forEach { log ->
                        val isNoScale = log.auditTag.startsWith("NO-SCALE • ")
                        val cleanFeelLabel = log.auditTag.removePrefix("NO-SCALE • ")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = log.recordedDateIso,
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 12.sp,
                                color = ProgSlate
                            )
                            Text(
                                text = if (isNoScale) {
                                    cleanFeelLabel
                                } else {
                                    "${UnitFormatter.formatWeightOneDecimal(log.morningDryWeightKg, profile.useMetricUnits)}  •  $cleanFeelLabel"
                                },
                                fontSize = 12.sp,
                                color = ProgInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 5. Monochrome Today's Consistency Checklist
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, ProgHairline),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Core Habits",
                            fontSize = 16.sp,
                            color = ProgInk,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${compliance.compliancePercentage}%",
                            fontSize = 14.sp,
                            color = ProgInk,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    LinearProgressIndicator(
                        progress = { compliance.compliancePercentage / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = ProgInk,
                        trackColor = SoftSurfaceTint,
                        strokeCap = StrokeCap.Round
                    )
                }

                HorizontalDivider(color = ProgDivider)
                HabitCheckRow(
                    title = "Daily Protein Target (${report.dailyProteinFloorGrams}g)",
                    subtitle = "${profile.consumedProteinGrams}g logged today",
                    checked = compliance.proteinFloorLocked || profile.consumedProteinGrams >= report.dailyProteinFloorGrams,
                    onClick = { onAddProteinGrams(30) }
                )

                HorizontalDivider(color = ProgDivider)
                HabitCheckRow(
                    title = "8,000 – 10,000 Daily Steps",
                    subtitle = "Steady fat-burning movement",
                    checked = compliance.steps10kReached,
                    onClick = onToggleSteps10k
                )

                HorizontalDivider(color = ProgDivider)
                HabitCheckRow(
                    title = "Zero Liquid Sugar & Soda",
                    subtitle = "Water, black coffee, or unsweetened tea",
                    checked = compliance.zeroSugarZeroFried,
                    onClick = onToggleZeroLiquidSugar
                )

                HorizontalDivider(color = ProgDivider)
                HabitCheckRow(
                    title = "Kitchen Closed 2h Before Sleep",
                    subtitle = "Protects deep recovery & digestion",
                    checked = compliance.kitchenClosedBy8pm,
                    onClick = onToggleKitchenClosed8pm
                )
            }
        }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun VerticalHairlineDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(ProgDivider)
    )
}

@Composable
private fun ProgressMetricCol(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = ProgSlate,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.3.sp
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 16.sp,
            color = ProgInk,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun SingleRowWeightStepper(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = InnerFrameSurface,
        border = BorderStroke(1.dp, InnerFrameBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = ProgSlate,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.3.sp
                )
                Text(
                    text = valueText,
                    fontFamily = JetBrainsMonoFamily,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 18.sp,
                    color = ProgInk,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onMinus,
                    shape = CircleShape,
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease $label",
                            tint = ProgInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    onClick = onPlus,
                    shape = CircleShape,
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase $label",
                            tint = ProgInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitCheckRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                text = title,
                fontSize = 14.sp,
                color = ProgInk,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = ProgSlate
            )
        }

        if (checked) {
            Surface(
                shape = CircleShape,
                color = ProgInk,
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Checked",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, Color(0xFFCBD5E1), CircleShape)
            )
        }
    }
}

@Composable
private fun ExecutiveIntelligenceTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    metric: String,
    subtitle: String,
    isLocked: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, ProgHairline),
        modifier = modifier
            .defaultMinSize(minHeight = 112.dp)
            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = Color(0x0A0F172A))
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SoftSurfaceTint,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = ProgInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (isLocked) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Pro feature",
                        tint = TimerAmber,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = metric,
                    fontFamily = JetBrainsMonoFamily,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProgInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ProgInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = ProgSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ExecutiveProgressMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SoftSurfaceTint,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = ProgInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProgInk
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = ProgSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = ProgSlate,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgressExecutiveDetailSheet(
    drawerId: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HomeBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("sheet_progress_detail_$drawerId")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            content()
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
