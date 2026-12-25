package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.R
import com.example.data.local.TrainingEnvironment
import com.example.domain.AgeTier
import com.example.domain.BiologicalSex
import com.example.domain.CalibrationCalculator
import com.example.domain.CoachPersona
import com.example.domain.CoachVoiceGender
import com.example.domain.CoachTruthAndSplitAdvisor
import com.example.domain.CurrentBfBracket
import com.example.domain.ExperienceLevel
import com.example.domain.GoalBfBracket
import com.example.domain.MetabolicDirection
import com.example.domain.PlanStartOption
import com.example.domain.WeeklyFrequency
import com.example.domain.WeeklySchedulePlanner
import com.example.system.ApexNotificationScheduler
import com.example.ui.ApexUiState
import com.example.ui.components.AnatomicalSilhouetteBadge
import com.example.ui.components.BiometricSilhouetteMath
import com.example.ui.components.ExactReminderTimePickerDialog
import com.example.ui.components.FitnessAtmosphericContainer
import com.example.ui.components.LiveBiometricSilhouetteStudio
import com.example.ui.components.OnboardingCoachAhaStep
import com.example.ui.components.PhysiqueSilhouettePreset
import com.example.ui.components.PlanStartDatePickerDialog
import com.example.ui.components.StudioPageBannerHeader
import com.example.ui.components.TransformationSilhouetteComparisonBanner
import com.example.ui.components.WorkoutCoverResolver
import java.time.LocalDate
import androidx.compose.ui.text.TextStyle
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HomeBackground
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.IsApexDarkTheme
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

private val OnboardingInk: Color get() = TextPrimarySlate
private val OnboardingDivider: Color get() = SubtleDivider

data class StartingBodyOption(
    val id: String,
    val simpleTitle: String,
    val plainCheck: String,
    val badgeColor: Color,
    val currentBracketMale: CurrentBfBracket,
    val currentBracketFemale: CurrentBfBracket
)

data class TargetBodyOption(
    val id: String,
    val badgeText: String,
    val badgeColor: Color,
    val titleMale: String,
    val titleFemale: String,
    val summaryMale: String,
    val summaryFemale: String,
    val musclesMale: String,
    val musclesFemale: String,
    val goalBracketMale: GoalBfBracket,
    val goalBracketFemale: GoalBfBracket
) {
    fun titleFor(sex: BiologicalSex): String =
        if (sex == BiologicalSex.FEMALE) titleFemale else titleMale

    fun summaryFor(sex: BiologicalSex): String =
        if (sex == BiologicalSex.FEMALE) summaryFemale else summaryMale

    fun musclesFor(sex: BiologicalSex): String =
        if (sex == BiologicalSex.FEMALE) musclesFemale else musclesMale
}

object SmartBodyMatcher {

    /**
     * All 6 realistic, relatable starting body types.
     * Displayed openly with ZERO "Recommended" or "Closest Match" bias so every user can honestly identify their current body.
     */
    val ALL_STARTING_BODIES: List<StartingBodyOption> = listOf(
        StartingBodyOption(
            id = "shape_5_underweight",
            simpleTitle = "Very Thin / Skinny",
            plainCheck = "Narrow frame, slim arms and chest, visible collarbones, hard to keep weight on.",
            badgeColor = OnboardingInk,
            currentBracketMale = CurrentBfBracket.BF_15,
            currentBracketFemale = CurrentBfBracket.FEMALE_BF_LEAN_BASE
        ),
        StartingBodyOption(
            id = "shape_3_skinny_fat",
            simpleTitle = "Slim with Belly",
            plainCheck = "Looks slim in clothes, with narrow arms/shoulders and a soft lower stomach.",
            badgeColor = OnboardingInk,
            currentBracketMale = CurrentBfBracket.BF_18_22,
            currentBracketFemale = CurrentBfBracket.FEMALE_BF_20_24
        ),
        StartingBodyOption(
            id = "shape_4_average_untrained",
            simpleTitle = "Normal / Everyday Build",
            plainCheck = "Healthy normal weight (e.g. 165 cm / 67 kg) without heavy belly fat or sharp muscle yet.",
            badgeColor = OnboardingInk,
            currentBracketMale = CurrentBfBracket.BF_18_22,
            currentBracketFemale = CurrentBfBracket.FEMALE_BF_20_24
        ),
        StartingBodyOption(
            id = "shape_7_short_stocky",
            simpleTitle = "Short / Stocky Belly",
            plainCheck = "Compact, thicker build with broad waist and noticeable fat around the stomach.",
            badgeColor = OnboardingInk,
            currentBracketMale = CurrentBfBracket.BF_24_28,
            currentBracketFemale = CurrentBfBracket.FEMALE_BF_25_29
        ),
        StartingBodyOption(
            id = "shape_2_soft_midsection",
            simpleTitle = "Overweight / Round Belly",
            plainCheck = "Noticeable round stomach, fuller chest, and extra midsection weight ready to burn off.",
            badgeColor = OnboardingInk,
            currentBracketMale = CurrentBfBracket.BF_24_28,
            currentBracketFemale = CurrentBfBracket.FEMALE_BF_25_29
        ),
        StartingBodyOption(
            id = "shape_1_high_bf",
            simpleTitle = "Very Obese / Heavy Frame",
            plainCheck = "Heavy weight carried across stomach, chest, waist, and face. Ready for steady, joint-safe change.",
            badgeColor = OnboardingInk,
            currentBracketMale = CurrentBfBracket.BF_30_PLUS,
            currentBracketFemale = CurrentBfBracket.FEMALE_BF_32_PLUS
        )
    )

    /**
     * 4 genuinely distinct target goals — mapped 1-to-1 to the 4 unique target figures (0, 1, 2, 3)
     * with ZERO duplicate images, ZERO "Recommended" bias, and completely distinct purpose & wording.
     */
    val ALL_TARGET_GOALS: List<TargetBodyOption> = listOf(
        TargetBodyOption(
            id = "goal_1_fat_loss",
            badgeText = "",
            badgeColor = OnboardingInk,
            titleMale = "Slim Down & Flat Stomach",
            titleFemale = "Slim Down & Flat Tummy",
            summaryMale = "Burn belly and waist fat steadily so clothes fit looser and everyday movement feels lighter.",
            summaryFemale = "Burn waist, belly, and thigh fat steadily for a lighter, slimmer feminine silhouette.",
            musclesMale = "Weight Loss  •  Smaller Waist  •  Lighter Body",
            musclesFemale = "Smaller Waist  •  Slim Thighs  •  Lighter Body",
            goalBracketMale = GoalBfBracket.GOAL_LEAN_FLAT,
            goalBracketFemale = GoalBfBracket.FEMALE_GOAL_SIMPLE_FAT_LOSS
        ),
        TargetBodyOption(
            id = "goal_3_athletic",
            badgeText = "",
            badgeColor = OnboardingInk,
            titleMale = "Lean Six-Pack & Stamina",
            titleFemale = "Toned Waist & Sleek Shape",
            summaryMale = "Stay light and agile with sharp visible abs, quick recovery, and high cardio endurance.",
            summaryFemale = "Tighten your waistline and tone your legs, glutes, and posture smoothly without muscle bulk.",
            musclesMale = "Six-Pack Abs  •  Agility  •  Stamina",
            musclesFemale = "Flat Tummy  •  Sleek Tone  •  Zero Bulk",
            goalBracketMale = GoalBfBracket.GOAL_10_12,
            goalBracketFemale = GoalBfBracket.FEMALE_GOAL_TONED_LEAN
        ),
        TargetBodyOption(
            id = "goal_2_vtaper",
            badgeText = "",
            badgeColor = OnboardingInk,
            titleMale = "Broad Shoulders & V-Shape",
            titleFemale = "Lifted Booty & Slim Waist",
            summaryMale = "Widen your upper back and shoulders so your upper frame tapers down to a tight waist.",
            summaryFemale = "Lift and round your buttocks while keeping your waist narrow and upper body slender.",
            musclesMale = "Wide Shoulders  •  Upper Back  •  V-Shape",
            musclesFemale = "Lifted Buttocks  •  Cinched Waist  •  Toned Legs",
            goalBracketMale = GoalBfBracket.GOAL_10_12,
            goalBracketFemale = GoalBfBracket.FEMALE_GOAL_HOURGLASS
        ),
        TargetBodyOption(
            id = "goal_4_power_mass",
            badgeText = "",
            badgeColor = OnboardingInk,
            titleMale = "Thick Size & Heavy Strength",
            titleFemale = "Curvy Hourglass & Full Booty",
            summaryMale = "Pack on dense, heavy muscle mass to fill out sleeves and push serious gym weights.",
            summaryFemale = "Sculpt fuller, rounder buttocks and curvy feminine hips & thighs with a cinched hourglass waist.",
            musclesMale = "Maximum Mass  •  Thick Limbs  •  Raw Strength",
            musclesFemale = "Rounder Booty  •  Curvy Hips  •  Hourglass Shape",
            goalBracketMale = GoalBfBracket.GOAL_MASS_SIZE,
            goalBracketFemale = GoalBfBracket.FEMALE_GOAL_HOURGLASS
        )
    )

    fun computeBmi(weightKg: Float, heightCm: Float): Float {
        val hM = (heightCm / 100f).coerceAtLeast(1.2f)
        return weightKg / (hM * hM)
    }

    fun recommendStartingShapeId(weightKg: Float, heightCm: Float): String {
        val bmi = computeBmi(weightKg, heightCm)
        return when {
            bmi < 18.8f -> "shape_5_underweight"
            bmi < 22.0f -> "shape_3_skinny_fat"
            bmi < 25.4f -> "shape_4_average_untrained"
            bmi < 30.5f -> if (heightCm < 168f) "shape_7_short_stocky" else "shape_2_soft_midsection"
            else -> "shape_1_high_bf"
        }
    }

    fun recommendDefaultGoalIdForShape(startingShapeId: String): String = when (startingShapeId) {
        "shape_1_high_bf", "shape_2_soft_midsection", "shape_7_short_stocky" -> "goal_1_fat_loss"
        "shape_5_underweight" -> "goal_4_power_mass"
        "shape_3_skinny_fat" -> "goal_3_athletic"
        else -> "goal_2_vtaper"
    }

    fun relevantStartingBodiesFor(
        weightKg: Float,
        heightCm: Float,
        currentSelectedId: String
    ): List<StartingBodyOption> = ALL_STARTING_BODIES

    fun targetBodiesForStartingShape(startingShapeId: String): List<TargetBodyOption> = ALL_TARGET_GOALS
}

/**
 * UNBIASED, HONEST 5-STEP ONBOARDING FLOW:
 * - Step 0: Full-bleed photographic Hero Splash
 * - Step 1: About You (Optional Weight & Height — users who don't know their measurements can skip!)
 * - Step 2: Current Body (All 6 realistic body categories openly shown, ZERO "Recommended" or "Closest Match" bias)
 * - Step 3: Your Goal (All 5 direct goals openly shown, ZERO "Recommended" badges + live Honest Timeline)
 * - Step 4: Weekly Schedule & Training Place (3–6 Days + Rest Day toggles)
 * - Step 5: Honest Plan Summary -> Start My Plan
 */
@Composable
fun CalibrationGapScreen(
    uiState: ApexUiState,
    onSelectBiologicalSex: (BiologicalSex) -> Unit = {},
    onSelectAgeTier: (AgeTier) -> Unit = {},
    onUpdateAge: (Int) -> Unit = {},
    onSelectExperienceLevel: (ExperienceLevel) -> Unit = {},
    onSetMeasurementsKnown: (Boolean) -> Unit = {},
    onSelectVisualStartingBody: (String, CurrentBfBracket, String?) -> Unit = { _, _, _ -> },
    onSelectWeeklyFrequency: (WeeklyFrequency) -> Unit = {},
    onSelectTrainingEnvironment: (TrainingEnvironment) -> Unit = {},
    onPickSpecimenPhoto: (Uri?) -> Unit = {},
    onPickBenchmarkPhoto: (Uri?) -> Unit = {},
    onClearPhotoSlot: (Int) -> Unit = {},
    onSelectCurrentBracket: (CurrentBfBracket) -> Unit,
    onSelectGoalBracket: (GoalBfBracket) -> Unit,
    onUpdateSelectedShapeCardIds: (String?, String?) -> Unit = { _, _ -> },
    onUpdateBiometrics: (Float, Float, Int) -> Unit,
    onSetUseMetricUnits: (Boolean) -> Unit = {},
    onToggleWeakpoint: (String) -> Unit = {},
    onToggleRestDay: (Int) -> Unit = {},
    onUpdateUserFirstName: (String) -> Unit = {},
    onSelectPlanStartOption: (PlanStartOption) -> Unit = {},
    onSelectCustomStartDate: (LocalDate) -> Unit = {},
    onSelectFreeTimeReminder: (Int, Int, Boolean) -> Unit = { _, _, _ -> },
    onSetUse24HourClock: (Boolean) -> Unit = {},
    onSelectCoachPersona: (CoachPersona) -> Unit = {},
    onSelectCoachVoiceGender: (CoachVoiceGender) -> Unit = {},
    onPreviewCoachPersona: (CoachPersona, CoachVoiceGender) -> Unit = { _, _ -> },
    onLockInProtocolAndViewWorkout: () -> Unit = {},
    onStartProTrialFromOnboarding: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val totalSteps = 6
    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()

    val profile = uiState.profile
    val report = uiState.gapReport
    val isFemale = profile.biologicalSex == BiologicalSex.FEMALE

    var selectedStartingShapeId by rememberSaveable {
        mutableStateOf(
            profile.selectedStartingShapeCardId.takeIf { id ->
                SmartBodyMatcher.ALL_STARTING_BODIES.any { it.id == id }
            } ?: "shape_4_average_untrained"
        )
    }
    var selectedPrimaryGoalId by rememberSaveable {
        mutableStateOf(
            profile.selectedGoalCardId.takeIf { id ->
                SmartBodyMatcher.ALL_TARGET_GOALS.any { it.id == id }
            } ?: SmartBodyMatcher.recommendDefaultGoalIdForShape(selectedStartingShapeId)
        )
    }
    var userManuallyPickedGoalOnStep3 by rememberSaveable { mutableStateOf(false) }
    var isSynthesizingBlueprint by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentStep) {
        scrollState.scrollTo(0)
    }

    BackHandler(enabled = currentStep > 0 && !isSynthesizingBlueprint) {
        currentStep -= 1
    }

    if (isSynthesizingBlueprint) {
        CalibratingProtocolRevealScreen(
            userFirstName = profile.userFirstName,
            proteinGrams = report.dailyProteinFloorGrams,
            caloriesKcal = report.caloricDeficitCeilingKcal,
            daysPerWeek = profile.weeklyFrequency.daysCount,
            placeLabel = if (profile.trainingEnvironment == TrainingEnvironment.HOME) "Home" else "Full Gym",
            coachName = profile.coachPersona.shortLabel,
            onFinished = {
                isSynthesizingBlueprint = false
                currentStep = totalSteps
            },
            modifier = modifier
        )
        return
    }

    if (currentStep == 0) {
        IconicWelcomeHeroSplash(
            selectedSex = profile.biologicalSex,
            onSelectSex = onSelectBiologicalSex,
            onStartClick = {
                currentStep = 1
            },
            modifier = modifier
        )
        return
    }

    val targetOptions = SmartBodyMatcher.ALL_TARGET_GOALS

    FitnessAtmosphericContainer(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("calibration_screen")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .imePadding()
                .padding(bottom = 86.dp)
        ) {
            // Airy, Borderless Floating Progress Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    onClick = { currentStep -= 1 },
                    shape = CircleShape,
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, CardBorderLight),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("onboarding_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = OnboardingInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { currentStep.toFloat() / totalSteps.toFloat() },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .testTag("onboarding_progress_bar"),
                    color = OnboardingInk,
                    trackColor = NeutralToggleTrack,
                    strokeCap = StrokeCap.Round
                )

                Text(
                    text = "$currentStep / $totalSteps",
                    fontFamily = JetBrainsMonoFamily,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnboardingInk
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                when (currentStep) {
                    1 -> Step1BasicProfileContent(
                        firstName = profile.userFirstName,
                        profileSex = profile.biologicalSex,
                        profileAgeTier = profile.ageTier,
                        experienceLevel = profile.experienceLevel,
                        measurementsKnown = profile.measurementsKnown,
                        bodyweightKg = profile.bodyweightKg,
                        heightCm = profile.heightCm,
                        age = profile.age,
                        onUpdateFirstName = onUpdateUserFirstName,
                        onSelectSex = { newSex ->
                            onSelectBiologicalSex(newSex)
                            val newIsFemale = newSex == BiologicalSex.FEMALE
                            SmartBodyMatcher.ALL_STARTING_BODIES
                                .firstOrNull { it.id == selectedStartingShapeId }
                                ?.let { startOpt ->
                                    val bracket = if (newIsFemale) startOpt.currentBracketFemale else startOpt.currentBracketMale
                                    onSelectCurrentBracket(bracket)
                                    onSelectVisualStartingBody(startOpt.id, bracket, selectedPrimaryGoalId)
                                }
                            targetOptions
                                .firstOrNull { it.id == selectedPrimaryGoalId }
                                ?.let { goalOpt ->
                                    onSelectGoalBracket(if (newIsFemale) goalOpt.goalBracketFemale else goalOpt.goalBracketMale)
                                }
                            onUpdateSelectedShapeCardIds(selectedStartingShapeId, selectedPrimaryGoalId)
                        },
                        onSelectAgeTier = onSelectAgeTier,
                        useMetricUnits = profile.useMetricUnits,
                        onSetUseMetricUnits = onSetUseMetricUnits,
                        onUpdateAge = onUpdateAge,
                        onSelectExperienceLevel = onSelectExperienceLevel,
                        onSetMeasurementsKnown = { known ->
                            onSetMeasurementsKnown(known)
                            if (known) {
                                val matchedId = SmartBodyMatcher.recommendStartingShapeId(profile.bodyweightKg, profile.heightCm)
                                selectedStartingShapeId = matchedId
                                val tunedGoalId = if (userManuallyPickedGoalOnStep3) {
                                    selectedPrimaryGoalId
                                } else {
                                    SmartBodyMatcher.recommendDefaultGoalIdForShape(matchedId).also { selectedPrimaryGoalId = it }
                                }
                                SmartBodyMatcher.ALL_STARTING_BODIES.firstOrNull { it.id == matchedId }?.let { startOpt ->
                                    val bracket = if (isFemale) startOpt.currentBracketFemale else startOpt.currentBracketMale
                                    onSelectCurrentBracket(bracket)
                                    onSelectVisualStartingBody(startOpt.id, bracket, tunedGoalId)
                                }
                                targetOptions.firstOrNull { it.id == tunedGoalId }?.let { goalOpt ->
                                    onSelectGoalBracket(if (isFemale) goalOpt.goalBracketFemale else goalOpt.goalBracketMale)
                                }
                                onUpdateSelectedShapeCardIds(matchedId, tunedGoalId)
                            }
                        },
                        onUpdateBiometrics = { newW, newH, newAge ->
                            onSetMeasurementsKnown(true)
                            onUpdateBiometrics(newW, newH, newAge)
                            val matchedId = SmartBodyMatcher.recommendStartingShapeId(newW, newH)
                            selectedStartingShapeId = matchedId
                            val tunedGoalId = if (userManuallyPickedGoalOnStep3) {
                                selectedPrimaryGoalId
                            } else {
                                SmartBodyMatcher.recommendDefaultGoalIdForShape(matchedId).also { selectedPrimaryGoalId = it }
                            }
                            SmartBodyMatcher.ALL_STARTING_BODIES.firstOrNull { it.id == matchedId }?.let { startOpt ->
                                val bracket = if (isFemale) startOpt.currentBracketFemale else startOpt.currentBracketMale
                                onSelectCurrentBracket(bracket)
                                onSelectVisualStartingBody(startOpt.id, bracket, tunedGoalId)
                            }
                            targetOptions.firstOrNull { it.id == tunedGoalId }?.let { goalOpt ->
                                onSelectGoalBracket(if (isFemale) goalOpt.goalBracketFemale else goalOpt.goalBracketMale)
                            }
                            onUpdateSelectedShapeCardIds(matchedId, tunedGoalId)
                        }
                    )

                    2 -> Step2UnbiasedCurrentBodyContent(
                        measurementsKnown = profile.measurementsKnown,
                        useMetricUnits = profile.useMetricUnits,
                        weightKg = profile.bodyweightKg,
                        heightCm = profile.heightCm,
                        profileSex = profile.biologicalSex,
                        selectedShapeId = selectedStartingShapeId,
                        onSelectShape = { option ->
                            selectedStartingShapeId = option.id
                            val tunedGoalId = if (userManuallyPickedGoalOnStep3) {
                                selectedPrimaryGoalId
                            } else {
                                SmartBodyMatcher.recommendDefaultGoalIdForShape(option.id).also { selectedPrimaryGoalId = it }
                            }
                            val bracket = if (isFemale) option.currentBracketFemale else option.currentBracketMale
                            onSelectCurrentBracket(bracket)
                            targetOptions.firstOrNull { it.id == tunedGoalId }?.let { goalOpt ->
                                onSelectGoalBracket(if (isFemale) goalOpt.goalBracketFemale else goalOpt.goalBracketMale)
                            }
                            onUpdateSelectedShapeCardIds(option.id, tunedGoalId)
                            onSelectVisualStartingBody(option.id, bracket, tunedGoalId)
                        }
                    )

                    3 -> Step3DirectGoalAndHonestTimelineContent(
                        startingShapeId = selectedStartingShapeId,
                        targetOptions = targetOptions,
                        selectedGoalId = selectedPrimaryGoalId,
                        measurementsKnown = profile.measurementsKnown,
                        weightKg = profile.bodyweightKg,
                        heightCm = profile.heightCm,
                        daysPerWeek = profile.weeklyFrequency.daysCount,
                        experienceLevel = profile.experienceLevel,
                        currentBracket = report.currentBracket,
                        goalBracket = report.goalBracket,
                        profileSex = profile.biologicalSex,
                        onSelectTarget = { target ->
                            userManuallyPickedGoalOnStep3 = true
                            selectedPrimaryGoalId = target.id
                            onUpdateSelectedShapeCardIds(selectedStartingShapeId, target.id)
                            onSelectGoalBracket(
                                if (isFemale) target.goalBracketFemale else target.goalBracketMale
                            )
                        }
                    )

                    4 -> Step4WeeklyRoutineContent(
                        report = report,
                        profileSex = profile.biologicalSex,
                        ageTier = profile.ageTier,
                        experienceLevel = profile.experienceLevel,
                        selectedFrequency = profile.weeklyFrequency,
                        restDaysIso = profile.restDaysIso,
                        trainingEnvironment = profile.trainingEnvironment,
                        planStartDateIso = profile.planStartDateIso,
                        workoutReminderEnabled = profile.backgroundAlarmsArmed && profile.workoutReminderEnabled,
                        workoutReminderHour = profile.workoutReminderHour,
                        workoutReminderMinute = profile.workoutReminderMinute,
                        use24HourClock = profile.use24HourClock,
                        onSelectFrequency = onSelectWeeklyFrequency,
                        onToggleRestDay = onToggleRestDay,
                        onSelectEnvironment = onSelectTrainingEnvironment,
                        onSelectPlanStartOption = onSelectPlanStartOption,
                        onSelectCustomStartDate = onSelectCustomStartDate,
                        onSelectFreeTimeReminder = onSelectFreeTimeReminder,
                        onSetUse24HourClock = onSetUse24HourClock
                    )

                    5 -> OnboardingCoachAhaStep(
                        userFirstName = profile.userFirstName,
                        selectedPersona = profile.coachPersona,
                        selectedVoiceGender = profile.coachVoiceGender,
                        onSelectPersona = onSelectCoachPersona,
                        onSelectVoiceGender = onSelectCoachVoiceGender,
                        onPreviewPersonaVoice = onPreviewCoachPersona,
                        isProUnlocked = profile.apexPlanTier.isPro
                    )

                    else -> Step5BlueprintSummaryContent(
                        userFirstName = profile.userFirstName,
                        report = report,
                        measurementsKnown = profile.measurementsKnown,
                        useMetricUnits = profile.useMetricUnits,
                        profileSex = profile.biologicalSex,
                        ageTier = profile.ageTier,
                        experienceLevel = profile.experienceLevel,
                        startingShapeId = selectedStartingShapeId,
                        targetOption = targetOptions.firstOrNull { it.id == selectedPrimaryGoalId } ?: targetOptions.first(),
                        selectedFrequency = profile.weeklyFrequency,
                        restDaysIso = profile.restDaysIso,
                        trainingEnvironment = profile.trainingEnvironment,
                        planStartDateIso = profile.planStartDateIso,
                        selectedCoachPersona = profile.coachPersona,
                        isProUnlocked = profile.apexPlanTier.isPro,
                        onStartProTrialFromOnboarding = {
                            SmartBodyMatcher.ALL_STARTING_BODIES
                                .firstOrNull { it.id == selectedStartingShapeId }
                                ?.let { startOpt ->
                                    val bracket = if (isFemale) startOpt.currentBracketFemale else startOpt.currentBracketMale
                                    if (profile.currentBfBracket != bracket || profile.selectedStartingShapeCardId != startOpt.id) {
                                        onSelectVisualStartingBody(startOpt.id, bracket, selectedPrimaryGoalId)
                                    }
                                }
                            targetOptions
                                .firstOrNull { it.id == selectedPrimaryGoalId }
                                ?.let { goalOpt ->
                                    val goalBracket = if (isFemale) goalOpt.goalBracketFemale else goalOpt.goalBracketMale
                                    if (profile.goalBfBracket != goalBracket) {
                                        onSelectGoalBracket(goalBracket)
                                    }
                                }
                            if (profile.selectedStartingShapeCardId != selectedStartingShapeId ||
                                profile.selectedGoalCardId != selectedPrimaryGoalId
                            ) {
                                onUpdateSelectedShapeCardIds(selectedStartingShapeId, selectedPrimaryGoalId)
                            }
                            onStartProTrialFromOnboarding()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Clean Bottom Action Bar
        Surface(
            color = PureWhiteCard,
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = OnboardingDivider)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val strings = com.example.ui.i18n.LocalAppStrings.current
                    val isFinalStep = currentStep >= totalSteps
                    Button(
                        onClick = {
                            // Persist step selections only when changed so "Start My Plan" never triggers a redundant DataStore write storm
                            SmartBodyMatcher.ALL_STARTING_BODIES
                                .firstOrNull { it.id == selectedStartingShapeId }
                                ?.let { startOpt ->
                                    val bracket = if (isFemale) startOpt.currentBracketFemale else startOpt.currentBracketMale
                                    if (profile.currentBfBracket != bracket || profile.selectedStartingShapeCardId != startOpt.id) {
                                        onSelectVisualStartingBody(startOpt.id, bracket, selectedPrimaryGoalId)
                                    }
                                }
                            targetOptions
                                .firstOrNull { it.id == selectedPrimaryGoalId }
                                ?.let { goalOpt ->
                                    val goalBracket = if (isFemale) goalOpt.goalBracketFemale else goalOpt.goalBracketMale
                                    if (profile.goalBfBracket != goalBracket) {
                                        onSelectGoalBracket(goalBracket)
                                    }
                                }
                            if (profile.selectedStartingShapeCardId != selectedStartingShapeId ||
                                profile.selectedGoalCardId != selectedPrimaryGoalId
                            ) {
                                onUpdateSelectedShapeCardIds(selectedStartingShapeId, selectedPrimaryGoalId)
                            }

                            if (!isFinalStep) {
                                if (currentStep == totalSteps - 1 && !com.example.data.media.ExerciseMediaRepository.isRobolectricRuntime()) {
                                    isSynthesizingBlueprint = true
                                } else {
                                    currentStep += 1
                                }
                            } else {
                                onLockInProtocolAndViewWorkout()
                            }
                        },
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag(if (!isFinalStep) "btn_onboarding_continue" else "btn_lock_transformation_plan"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryActionBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (!isFinalStep) strings.onboardingContinueCta else strings.onboardingStartPlanCta,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.3.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IconicWelcomeHeroSplash(
    selectedSex: BiologicalSex = BiologicalSex.MALE,
    onSelectSex: (BiologicalSex) -> Unit = {},
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = com.example.ui.i18n.LocalAppStrings.current
    val splashRes = WorkoutCoverResolver.bannerForSplash(selectedSex)
    val isFemale = selectedSex == BiologicalSex.FEMALE

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070B14))
            .testTag("screen_onboarding_intro")
    ) {
        com.example.ui.components.FastDrawableImage(
            resId = splashRes,
            contentDescription = "Sculpted Athletic Physique",
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x88070B14),
                        0.45f to Color.Transparent,
                        0.72f to Color(0xD9070B14),
                        1.0f to Color(0xFF070B14)
                    )
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xA6070B14),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.ui.components.FastDrawableImage(
                        resId = R.drawable.img_apex_emblem_unisex_1797800768497,
                        contentDescription = "Apex Coach Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        text = "APEX COACH",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Gender-Matched Splash Preview Switcher (Men | Women)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xBD0B1120)
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(
                        BiologicalSex.MALE to strings.splashMenToggle,
                        BiologicalSex.FEMALE to strings.splashWomenToggle
                    ).forEach { (sex, label) ->
                        val active = selectedSex == sex
                        Surface(
                            onClick = { onSelectSex(sex) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) Color.White else Color.Transparent,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("splash_sex_toggle_${sex.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) Color(0xFF0F172A) else Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isFemale) strings.splashBadgeFemale else strings.splashBadgeMale,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFE2E8F0),
                letterSpacing = 1.0.sp
            )

            Text(
                text = if (isFemale) strings.splashHeroFemale else strings.splashHeroMale,
                fontFamily = OutfitDisplayFamily,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = (-0.5).sp
            )

            Text(
                text = strings.splashSubtitle,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = Color(0xFFCBD5E1),
                fontWeight = FontWeight.Normal
            )

            // Calm Executive Value Pillars — immediate authority from Screen 1
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("splash_authority_pillars"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Body-Calibrated", "Real Local Food", "Human Coach").forEach { pillar ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xB80F172A),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = pillar,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE2E8F0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onStartClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("btn_start_calibration_setup"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryActionBlue,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = strings.splashGetStartedCta,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun OnboardingCleanStepHeader(
    title: String,
    subtitle: String,
    trailingPill: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = OutfitDisplayFamily,
                fontSize = 24.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                color = OnboardingInk,
                letterSpacing = (-0.3).sp,
                modifier = Modifier.weight(1f)
            )
            if (!trailingPill.isNullOrBlank()) {
                Text(
                    text = trailingPill,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondarySlate,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
        Text(
            text = subtitle,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = TextSecondarySlate,
            fontWeight = FontWeight.Normal
        )
    }
}

/**
 * STEP 1: BASIC PROFILE — CLEAN, MONOCHROME, DIVIDED INTO 3 SMART CARDS
 */
@Composable
private fun Step1BasicProfileContent(
    firstName: String = "",
    profileSex: BiologicalSex,
    profileAgeTier: AgeTier,
    experienceLevel: ExperienceLevel,
    measurementsKnown: Boolean,
    bodyweightKg: Float,
    heightCm: Float,
    age: Int,
    onUpdateFirstName: (String) -> Unit = {},
    useMetricUnits: Boolean = true,
    onSetUseMetricUnits: (Boolean) -> Unit = {},
    onSelectSex: (BiologicalSex) -> Unit,
    onSelectAgeTier: (AgeTier) -> Unit,
    onUpdateAge: (Int) -> Unit = {},
    onSelectExperienceLevel: (ExperienceLevel) -> Unit,
    onSetMeasurementsKnown: (Boolean) -> Unit,
    onUpdateBiometrics: (Float, Float, Int) -> Unit
) {
    var localName by rememberSaveable(firstName) { mutableStateOf(firstName) }

    OnboardingCleanStepHeader(
        title = "About You",
        subtitle = "Set your baseline so workouts and starting loads fit you."
    )

    // CARD 1: Gender + Optional First Name
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        BiologicalSex.MALE to "Male",
                        BiologicalSex.FEMALE to "Female"
                    ).forEach { (sex, label) ->
                        val selected = profileSex == sex
                        Surface(
                            onClick = { onSelectSex(sex) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) OnboardingInk else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("sex_toggle_${sex.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) PureWhiteCard else TextSecondarySlate
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "First Name (Optional)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondarySlate
                )
                OutlinedTextField(
                    value = localName,
                    onValueChange = { next ->
                        val trimmed = next.take(28)
                        localName = trimmed
                        onUpdateFirstName(trimmed)
                    },
                    placeholder = {
                        Text(
                            text = "e.g. Alex",
                            fontSize = 13.sp,
                            color = TextSecondarySlate
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OnboardingInk,
                        unfocusedBorderColor = CardBorderLight,
                        focusedContainerColor = PureWhiteCard,
                        unfocusedContainerColor = PureWhiteCard,
                        focusedTextColor = OnboardingInk,
                        unfocusedTextColor = OnboardingInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_onboarding_first_name")
                )
            }
        }
    }

    // CARD 2: Optional Height & Weight
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Height & Weight",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnboardingInk
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = NeutralToggleTrack
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf(
                            true to "Enter",
                            false to "Skip"
                        ).forEach { (knownOption, label) ->
                            val selected = measurementsKnown == knownOption
                            Surface(
                                onClick = { onSetMeasurementsKnown(knownOption) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) OnboardingInk else Color.Transparent,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
                                    .testTag(if (knownOption) "btn_measurements_known" else "btn_measurements_skip")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) PureWhiteCard else TextSecondarySlate
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = OnboardingDivider)

            if (measurementsKnown) {
                // Quick Metric (kg/cm) vs Imperial (lb/ft) switcher right inside Step 1
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Units",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondarySlate
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = NeutralToggleTrack
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            listOf(
                                true to "kg / cm",
                                false to "lb / ft"
                            ).forEach { (metricOpt, unitLabel) ->
                                val selected = useMetricUnits == metricOpt
                                Surface(
                                    onClick = { onSetUseMetricUnits(metricOpt) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) OnboardingInk else Color.Transparent,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                                        .testTag(if (metricOpt) "btn_onboarding_unit_metric" else "btn_onboarding_unit_imperial")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = unitLabel,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) PureWhiteCard else TextSecondarySlate
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = OnboardingDivider)

                val heightDisplayText = if (useMetricUnits) {
                    "${heightCm.roundToInt()} cm"
                } else {
                    val totalInches = (heightCm / 2.54f).roundToInt()
                    val feet = totalInches / 12
                    val inches = totalInches % 12
                    "${feet}' ${inches}\""
                }
                val weightDisplayText = if (useMetricUnits) {
                    "${bodyweightKg.roundToInt()} kg"
                } else {
                    "${(bodyweightKg * 2.20462f).roundToInt()} lb"
                }
                val heightStepCm = if (useMetricUnits) 1f else 2.54f
                val weightStepKg = if (useMetricUnits) 1f else 0.453592f

                LiveBiometricSilhouetteStudio(
                    sex = profileSex,
                    heightCm = heightCm,
                    weightKg = bodyweightKg,
                    useMetricUnits = useMetricUnits
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CleanCompactMetricStepper(
                            label = "Height",
                            valueText = heightDisplayText,
                            onMinus = { onUpdateBiometrics(bodyweightKg, (heightCm - heightStepCm).coerceAtLeast(140f), age) },
                            onPlus = { onUpdateBiometrics(bodyweightKg, (heightCm + heightStepCm).coerceAtMost(215f), age) }
                        )
                        Slider(
                            value = heightCm.coerceIn(140f, 215f),
                            onValueChange = { newH ->
                                onUpdateBiometrics(bodyweightKg, newH.roundToInt().toFloat().coerceIn(140f, 215f), age)
                            },
                            valueRange = 140f..215f,
                            colors = SliderDefaults.colors(
                                thumbColor = PrimaryActionBlue,
                                activeTrackColor = PrimaryActionBlue,
                                inactiveTrackColor = NeutralToggleTrack
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_onboarding_height")
                        )
                        HorizontalDivider(color = OnboardingDivider)
                        CleanCompactMetricStepper(
                            label = "Weight",
                            valueText = weightDisplayText,
                            onMinus = { onUpdateBiometrics((bodyweightKg - weightStepKg).coerceAtLeast(40f), heightCm, age) },
                            onPlus = { onUpdateBiometrics((bodyweightKg + weightStepKg).coerceAtMost(180f), heightCm, age) }
                        )
                        Slider(
                            value = bodyweightKg.coerceIn(40f, 180f),
                            onValueChange = { newW ->
                                onUpdateBiometrics(newW.roundToInt().toFloat().coerceIn(40f, 180f), heightCm, age)
                            },
                            valueRange = 40f..180f,
                            colors = SliderDefaults.colors(
                                thumbColor = PrimaryActionBlue,
                                activeTrackColor = PrimaryActionBlue,
                                inactiveTrackColor = NeutralToggleTrack
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_onboarding_weight")
                        )
                    }
                }
            } else {
                Text(
                    text = "Skipped — pick the body build that looks closest to yours on the next step.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondarySlate,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }

    // CARD 3: Age & Fitness Level
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            text = "Age",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnboardingInk
                        )
                        Text(
                            text = "Calibrates joint recovery & metabolic pace (16–90 yrs)",
                            fontSize = 11.sp,
                            color = TextSecondarySlate
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { onUpdateAge((age - 1).coerceIn(16, 90)) },
                            shape = RoundedCornerShape(10.dp),
                            color = NeutralToggleTrack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_age_minus")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease age",
                                    tint = OnboardingInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Text(
                            text = "$age yrs",
                            fontFamily = JetBrainsMonoFamily,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnboardingInk,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .testTag("txt_onboarding_age_value")
                        )

                        Surface(
                            onClick = { onUpdateAge((age + 1).coerceIn(16, 90)) },
                            shape = RoundedCornerShape(10.dp),
                            color = NeutralToggleTrack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_age_plus")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase age",
                                    tint = OnboardingInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Slider(
                    value = age.coerceIn(16, 90).toFloat(),
                    onValueChange = { newAge ->
                        onUpdateAge(newAge.roundToInt().coerceIn(16, 90))
                    },
                    valueRange = 16f..90f,
                    colors = SliderDefaults.colors(
                        thumbColor = PrimaryActionBlue,
                        activeTrackColor = PrimaryActionBlue,
                        inactiveTrackColor = NeutralToggleTrack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slider_onboarding_age")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AgeTier.UNDER_30 to "Under 30",
                        AgeTier.AGE_30_45 to "30 – 45",
                        AgeTier.AGE_45_PLUS to "45+"
                    ).forEach { (tier, label) ->
                        val selected = AgeTier.fromAge(age) == tier
                        Surface(
                            onClick = {
                                onSelectAgeTier(tier)
                                onUpdateAge(tier.representativeAge)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) OnboardingInk else NeutralToggleTrack,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) PureWhiteCard else OnboardingInk
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = OnboardingDivider)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Fitness Level",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnboardingInk
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExperienceLevel.entries.forEach { lvl ->
                        val selected = experienceLevel == lvl
                        Surface(
                            onClick = { onSelectExperienceLevel(lvl) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) OnboardingInk else NeutralToggleTrack,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("onboarding_exp_${lvl.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = lvl.challengeLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) PureWhiteCard else OnboardingInk,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                val levelShortCaption = when (experienceLevel) {
                    ExperienceLevel.NEW_BEGINNER ->
                        "Joint-safe machines or beginner bodyweight progressions."
                    ExperienceLevel.BEGINNER_JOINT_SAFE ->
                        "Balanced compound weights, cables, and full bodyweight sets."
                    ExperienceLevel.INTERMEDIATE ->
                        "Heavier compound lifts, strict pull-ups/dips, and skill work."
                }
                Text(
                    text = levelShortCaption,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondarySlate
                )
            }
        }
    }
}

@Composable
private fun CleanCompactMetricStepper(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = TextSecondarySlate,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFamily,
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontSize = 18.sp,
                color = OnboardingInk,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = onMinus,
                    shape = CircleShape,
                    color = NeutralToggleTrack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease $label",
                            tint = OnboardingInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    onClick = onPlus,
                    shape = CircleShape,
                    color = NeutralToggleTrack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase $label",
                            tint = OnboardingInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * STEP 2: CURRENT BODY — CLEAN MONOCHROME CARDS, MATCHED BUILD AT TOP
 */
@Composable
private fun Step2UnbiasedCurrentBodyContent(
    measurementsKnown: Boolean,
    useMetricUnits: Boolean = true,
    weightKg: Float,
    heightCm: Float,
    profileSex: BiologicalSex,
    selectedShapeId: String,
    onSelectShape: (StartingBodyOption) -> Unit
) {
    val heightFormatted = if (useMetricUnits) {
        "${heightCm.roundToInt()} cm"
    } else {
        val totalInches = (heightCm / 2.54f).roundToInt()
        "${totalInches / 12}' ${totalInches % 12}\""
    }
    val weightFormatted = if (useMetricUnits) {
        "${weightKg.roundToInt()} kg"
    } else {
        "${(weightKg * 2.20462f).roundToInt()} lb"
    }
    val matchedId = remember(measurementsKnown, weightKg, heightCm) {
        if (measurementsKnown) SmartBodyMatcher.recommendStartingShapeId(weightKg, heightCm) else null
    }
    val biometricSnapshot = remember(measurementsKnown, weightKg, heightCm) {
        if (measurementsKnown) BiometricSilhouetteMath.analyze(weightKg = weightKg, heightCm = heightCm) else null
    }
    val orderedStartingBodies = remember(matchedId) {
        val top = if (matchedId != null) {
            SmartBodyMatcher.ALL_STARTING_BODIES.firstOrNull { it.id == matchedId }
        } else {
            null
        }
        if (top != null) {
            listOf(top) + SmartBodyMatcher.ALL_STARTING_BODIES.filterNot { it.id == top.id }
        } else {
            SmartBodyMatcher.ALL_STARTING_BODIES
        }
    }

    OnboardingCleanStepHeader(
        title = "Current Body",
        subtitle = "Pick the build closest to how you look today.",
        trailingPill = if (biometricSnapshot != null) "BMI ${biometricSnapshot.bmi}" else null
    )

    if (measurementsKnown && matchedId != null && selectedShapeId != matchedId) {
        val matchedTitle = SmartBodyMatcher.ALL_STARTING_BODIES.firstOrNull { it.id == matchedId }?.simpleTitle ?: "Normal Build"
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SoftSurfaceTint,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_biometric_mismatch_notice")
        ) {
            Text(
                text = "Your timeline will calibrate to your selected build ($heightFormatted • $weightFormatted aligns with $matchedTitle).",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Normal,
                color = TextSecondarySlate,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        orderedStartingBodies.forEach { option ->
            val isSelected = selectedShapeId == option.id
            val isBiometricMatch = matchedId == option.id

            BodySelectionCard(
                testTagId = option.id,
                topBadge = if (isBiometricMatch) {
                    "$heightFormatted • $weightFormatted Match"
                } else {
                    null
                },
                topBadgeColor = OnboardingInk,
                title = option.simpleTitle,
                description = option.plainCheck,
                footerLine = null,
                preset = PhysiqueSilhouettePreset.fromCardId(option.id),
                sex = profileSex,
                accentColor = OnboardingInk,
                isTargetCard = false,
                isSelected = isSelected,
                onClick = { onSelectShape(option) }
            )
        }
    }
}

/**
 * STEP 3: YOUR GOAL — SELECTABLE GOALS FIRST (TOP OPTION SELECTED BY DEFAULT) + CALM MONOCHROME TIMELINE BELOW
 */
@Composable
private fun Step3DirectGoalAndHonestTimelineContent(
    startingShapeId: String,
    targetOptions: List<TargetBodyOption>,
    selectedGoalId: String,
    measurementsKnown: Boolean,
    weightKg: Float,
    heightCm: Float,
    daysPerWeek: Int,
    experienceLevel: ExperienceLevel,
    currentBracket: CurrentBfBracket,
    goalBracket: GoalBfBracket,
    profileSex: BiologicalSex,
    onSelectTarget: (TargetBodyOption) -> Unit
) {
    val startOption = SmartBodyMatcher.ALL_STARTING_BODIES.firstOrNull { it.id == startingShapeId }
        ?: SmartBodyMatcher.ALL_STARTING_BODIES[2]
    val activeTarget = targetOptions.firstOrNull { it.id == selectedGoalId } ?: targetOptions.first()

    // Ensure the default recommended goal for this starting body sits right at Index 0 (the very top card)!
    val defaultTopGoalId = remember(startingShapeId) {
        SmartBodyMatcher.recommendDefaultGoalIdForShape(startingShapeId)
    }
    val orderedTargets = remember(targetOptions, defaultTopGoalId) {
        val top = targetOptions.firstOrNull { it.id == defaultTopGoalId }
        if (top != null) {
            listOf(top) + targetOptions.filterNot { it.id == top.id }
        } else {
            targetOptions
        }
    }

    val liveTimeline = remember(
        startingShapeId,
        activeTarget.id,
        measurementsKnown,
        weightKg,
        heightCm,
        daysPerWeek,
        experienceLevel,
        profileSex
    ) {
        CalibrationCalculator.computeHonestTimeline(
            startingShapeId = startingShapeId,
            goalCardId = activeTarget.id,
            daysPerWeek = daysPerWeek,
            weightKg = weightKg,
            heightCm = heightCm,
            measurementsKnown = measurementsKnown,
            biologicalSex = profileSex
        )
    }

    val bmi = remember(measurementsKnown, weightKg, heightCm) {
        if (measurementsKnown && heightCm > 0f) {
            weightKg / ((heightCm / 100f) * (heightCm / 100f))
        } else {
            null
        }
    }
    val isUnderweightFatLossConflict = (startingShapeId == "shape_5_underweight" || (bmi != null && bmi < 19.0f)) &&
        activeTarget.id == "goal_1_fat_loss"
    val isHighBfSurplusConflict = (
        startingShapeId in setOf("shape_1_high_bf", "shape_2_soft_midsection", "shape_7_short_stocky") ||
            (bmi != null && bmi >= 27.5f)
        ) && activeTarget.id == "goal_4_power_mass"
    val recommendedTarget = orderedTargets.firstOrNull() ?: targetOptions.first()

    OnboardingCleanStepHeader(
        title = "Your Goal",
        subtitle = "Choose your target physique from ${startOption.simpleTitle}.",
        trailingPill = liveTimeline.monthsRangeLabel
    )

    if (isUnderweightFatLossConflict || isHighBfSurplusConflict) {
        val conflictSpecificTag = if (isUnderweightFatLossConflict) {
            "banner_pushback_underweight_fat_loss"
        } else {
            "banner_pushback_high_bf_surplus"
        }
        val pushbackHeadline = when {
            isUnderweightFatLossConflict ->
                "Coach Reality Check: Do Not Cut Weight on a Lean/Underweight Frame"
            profileSex == BiologicalSex.FEMALE ->
                "Coach Reality Check: Trim Waist First Before Curves & Glute Surplus"
            else ->
                "Coach Reality Check: Avoid Calorie Surplus Bulk at High Body Fat"
        }
        val pushbackExplanation = when {
            isUnderweightFatLossConflict ->
                "Cutting calories on an underweight or low-BMI frame strips lean muscle, hormones, and strength instead of building definition. Build lean muscle in a controlled surplus first."
            profileSex == BiologicalSex.FEMALE ->
                "Eating in a calorie surplus from a higher body-fat starting frame adds waist fat faster than glute shape. Prioritize high-protein fat loss and glute-focused lifting first so curves show cleanly."
            else ->
                "Bulking in a calorie surplus from a higher body-fat starting frame accelerates fat storage and insulin resistance before muscle shows. Prioritize fat-loss or recomposition first."
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = TimerAmberLight,
            border = BorderStroke(1.5.dp, TimerAmber),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("banner_pushback_goal_conflict")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .testTag(conflictSpecificTag),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = "Coach Reality Check",
                        tint = if (IsApexDarkTheme) TimerAmber else Color(0xFFB45309),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = pushbackHeadline,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (IsApexDarkTheme) Color(0xFFFDE68A) else Color(0xFF92400E)
                    )
                }
                Text(
                    text = pushbackExplanation,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = if (IsApexDarkTheme) TextPrimarySlate else Color(0xFF78350F)
                )
                Button(
                    onClick = { onSelectTarget(recommendedTarget) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OnboardingInk,
                        contentColor = OnInvertedInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_use_recommended_goal")
                ) {
                    Text(
                        text = "Switch to Recommended: ${recommendedTarget.titleFor(profileSex)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // 1. Goal Selection Cards FIRST (Top card is the default selected option; zero rainbow clutter)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        orderedTargets.forEach { target ->
            val isSelected = activeTarget.id == target.id
            BodySelectionCard(
                testTagId = target.id,
                topBadge = null,
                topBadgeColor = OnboardingInk,
                title = target.titleFor(profileSex),
                description = target.summaryFor(profileSex),
                footerLine = target.musclesFor(profileSex),
                preset = PhysiqueSilhouettePreset.fromCardId(target.id),
                sex = profileSex,
                accentColor = OnboardingInk,
                isTargetCard = true,
                isSelected = isSelected,
                onClick = { onSelectTarget(target) }
            )
        }
    }

    // 2. Calm, Compact Monochrome Timeline Summary Card BELOW choices
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_honest_timeline_truth")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ESTIMATED TIMELINE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondarySlate,
                    letterSpacing = 0.4.sp
                )
                Text(
                    text = "${startOption.simpleTitle} → ${activeTarget.titleFor(profileSex)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnboardingInk,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("timeline_three_stage_bar"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "First Shift" to liveTimeline.firstVisibleRangeLabel,
                    "Midpoint" to liveTimeline.midpointRangeLabel,
                    "Full Goal" to liveTimeline.monthsRangeLabel
                ).forEachIndexed { idx, (stageLabel, rangeValue) ->
                    val isFinal = idx == 2
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFinal) OnboardingInk else SoftSurfaceTint,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stageLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isFinal) PureWhiteCard.copy(alpha = 0.85f) else TextSecondarySlate,
                                maxLines = 1
                            )
                            Text(
                                text = rangeValue,
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isFinal) PureWhiteCard else OnboardingInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Text(
                text = "First visible change: ${liveTimeline.firstVisibleMilestone}",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Normal,
                color = TextSecondarySlate
            )
        }
    }

    val isFatReductionPriorityBuild = startingShapeId in setOf(
        "shape_1_high_bf",
        "shape_2_soft_midsection",
        "shape_7_short_stocky"
    )
    if (isFatReductionPriorityBuild) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_obese_phase1_priority")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Phase 1 Focus: Joint-Safe Fat Loss First",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnboardingInk
                )
                Text(
                    text = "Workouts prioritize low-impact compound fat burn first before heavy muscle isolation.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondarySlate
                )
            }
        }
    }

    // 3. Consultative Obstacle Mirror + Visual Trajectory Contrast (Guessing Alone vs Apex Protocol)
    OnboardingObstacleTrajectoryMirrorCard(
        targetTitle = activeTarget.titleFor(profileSex),
        timelineRangeLabel = liveTimeline.monthsRangeLabel
    )
}

@Composable
private fun OnboardingObstacleTrajectoryMirrorCard(
    targetTitle: String,
    timelineRangeLabel: String
) {
    val obstacles = remember {
        listOf(
            "busy" to "Busy schedule",
            "meals" to "Confusing meals",
            "momentum" to "Losing momentum",
            "guessing" to "Guessing workouts"
        )
    }
    var selectedObstacleId by rememberSaveable { mutableStateOf("momentum") }

    val antidoteCopy = when (selectedObstacleId) {
        "busy" -> "Apex auto-adapts busy days into 15-min Express or Home workouts so you never fall off."
        "meals" -> "Your daily protein & local whole-food portions scale automatically to your exact body."
        "guessing" -> "Every set, weight, rest timer, and progression jump is mapped out before you step in."
        else -> "Live voice coaching, persistent reminders, and weekly adaptation keep results climbing past Week 3."
    }

    val curveAccent = PrimaryActionBlue
    val mutedLineColor = TextSecondarySlate.copy(alpha = 0.45f)
    val gridLineColor = OnboardingDivider

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_onboarding_trajectory_mirror")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "WHAT USUALLY STALLS YOU?",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = TextSecondarySlate
                )
                Text(
                    text = "Tap your biggest barrier so your plan solves it from Day 1.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = OnboardingInk,
                    fontWeight = FontWeight.Medium
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                obstacles.chunked(2).forEach { rowPair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPair.forEach { (id, label) ->
                            val active = selectedObstacleId == id
                            Surface(
                                onClick = { selectedObstacleId = id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) OnboardingInk else SoftSurfaceTint,
                                border = BorderStroke(1.dp, if (active) OnboardingInk else CardBorderLight),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("chip_onboarding_stall_$id")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) OnInvertedInk else OnboardingInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Visual Trajectory Contrast Chart (Guessing Alone vs Calibrated Apex Protocol)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftSurfaceTint,
                border = BorderStroke(1.dp, CardBorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "YOUR TRAJECTORY",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = TextSecondarySlate
                        )
                        Text(
                            text = timelineRangeLabel,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = curveAccent
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val padX = 12f
                        val padTop = 14f
                        val padBottom = 14f
                        val usableW = w - padX * 2f
                        val usableH = h - padTop - padBottom

                        // Subtle horizontal baseline grid
                        listOf(0.25f, 0.55f, 0.85f).forEach { frac ->
                            val y = padTop + usableH * frac
                            drawLine(
                                color = gridLineColor,
                                start = Offset(padX, y),
                                end = Offset(w - padX, y),
                                strokeWidth = 1.5f
                            )
                        }

                        // Dashed "Guessing Alone" curve (starts hopeful, stalls & drops at Week 3)
                        val guessPath = Path().apply {
                            moveTo(padX, padTop + usableH * 0.82f)
                            cubicTo(
                                padX + usableW * 0.25f, padTop + usableH * 0.55f,
                                padX + usableW * 0.45f, padTop + usableH * 0.88f,
                                padX + usableW * 0.72f, padTop + usableH * 0.76f
                            )
                            lineTo(w - padX, padTop + usableH * 0.84f)
                        }
                        drawPath(
                            path = guessPath,
                            color = mutedLineColor,
                            style = Stroke(
                                width = 3.5f,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )

                        // Solid "Apex Protocol" steady ascending curve
                        val apexPath = Path().apply {
                            moveTo(padX, padTop + usableH * 0.82f)
                            cubicTo(
                                padX + usableW * 0.30f, padTop + usableH * 0.64f,
                                padX + usableW * 0.62f, padTop + usableH * 0.24f,
                                w - padX, padTop + usableH * 0.12f
                            )
                        }
                        drawPath(
                            path = apexPath,
                            color = curveAccent,
                            style = Stroke(width = 5f, cap = StrokeCap.Round)
                        )

                        // Start & Target endpoint markers
                        drawCircle(
                            color = curveAccent,
                            radius = 6f,
                            center = Offset(padX, padTop + usableH * 0.82f)
                        )
                        drawCircle(
                            color = curveAccent.copy(alpha = 0.22f),
                            radius = 13f,
                            center = Offset(w - padX, padTop + usableH * 0.12f)
                        )
                        drawCircle(
                            color = curveAccent,
                            radius = 6.5f,
                            center = Offset(w - padX, padTop + usableH * 0.12f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "— Calibrated Apex Plan",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = curveAccent
                        )
                        Text(
                            text = "--- Guessing alone",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate
                        )
                    }

                    HorizontalDivider(color = OnboardingDivider)

                    Text(
                        text = antidoteCopy,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = OnboardingInk,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * STEP 4: WEEKLY SCHEDULE & ENVIRONMENT — CLEAN MONOCHROME CARDS
 */
@Composable
private fun Step4WeeklyRoutineContent(
    report: com.example.domain.CalibrationGapReport,
    profileSex: BiologicalSex,
    ageTier: AgeTier,
    experienceLevel: ExperienceLevel,
    selectedFrequency: WeeklyFrequency,
    restDaysIso: Set<Int>,
    trainingEnvironment: TrainingEnvironment,
    planStartDateIso: String = "",
    workoutReminderEnabled: Boolean = false,
    workoutReminderHour: Int = 17,
    workoutReminderMinute: Int = 30,
    use24HourClock: Boolean = false,
    onSelectFrequency: (WeeklyFrequency) -> Unit,
    onToggleRestDay: (Int) -> Unit,
    onSelectEnvironment: (TrainingEnvironment) -> Unit,
    onSelectPlanStartOption: (PlanStartOption) -> Unit = {},
    onSelectCustomStartDate: (LocalDate) -> Unit = {},
    onSelectFreeTimeReminder: (Int, Int, Boolean) -> Unit = { _, _, _ -> },
    onSetUse24HourClock: (Boolean) -> Unit = {}
) {
    val advice = remember(report.metabolicDirection, experienceLevel, selectedFrequency) {
        CoachTruthAndSplitAdvisor.adviseBestFrequency(
            direction = report.metabolicDirection,
            experience = experienceLevel,
            selectedFrequency = selectedFrequency
        )
    }

    var showStartDatePicker by rememberSaveable { mutableStateOf(false) }
    var showExactTimePicker by rememberSaveable { mutableStateOf(false) }

    val today = remember { LocalDate.now() }
    val matchedStartOption = remember(planStartDateIso, today) {
        PlanStartOption.matchOptionOrNull(planStartDateIso, today)
    }
    val isCustomCalendarDate = matchedStartOption == null || matchedStartOption == PlanStartOption.START_MONDAY
    val startSummaryBadge = remember(planStartDateIso, today) {
        PlanStartOption.formatPlanStartSummary(planStartDateIso, today)
    }

    if (showStartDatePicker) {
        PlanStartDatePickerDialog(
            initialDateIso = planStartDateIso,
            onDateSelected = { pickedDate ->
                showStartDatePicker = false
                onSelectCustomStartDate(pickedDate)
            },
            onDismiss = { showStartDatePicker = false }
        )
    }

    if (showExactTimePicker) {
        ExactReminderTimePickerDialog(
            title = "Workout Reminder",
            initialHour = workoutReminderHour,
            initialMinute = workoutReminderMinute,
            use24HourFormat = use24HourClock,
            onToggle24HourFormat = onSetUse24HourClock,
            onTimeConfirmed = { h, m ->
                showExactTimePicker = false
                onSelectFreeTimeReminder(h, m, true)
            },
            onDismiss = { showExactTimePicker = false }
        )
    }

    OnboardingCleanStepHeader(
        title = "Weekly Schedule",
        subtitle = "Choose where you train, your start date, and workout days.",
        trailingPill = "${selectedFrequency.daysCount}d / wk"
    )

    // 1. Gym vs Home Switcher
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                TrainingEnvironment.GYM to Pair("Full Gym", Icons.Default.FitnessCenter),
                TrainingEnvironment.HOME to Pair("At Home", Icons.Default.Home)
            ).forEach { (env, pair) ->
                val selected = trainingEnvironment == env
                Surface(
                    onClick = { onSelectEnvironment(env) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) OnboardingInk else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = pair.second,
                            contentDescription = null,
                            tint = if (selected) PureWhiteCard else TextSecondarySlate,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = pair.first,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) PureWhiteCard else TextSecondarySlate
                        )
                    }
                }
            }
        }
    }

    // 2. Day 1 Start Date
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_onboarding_start_option")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Start Date",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnboardingInk
                )
                Text(
                    text = startSummaryBadge,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondarySlate
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isTodayActive = matchedStartOption == PlanStartOption.START_TODAY
                Surface(
                    onClick = { onSelectPlanStartOption(PlanStartOption.START_TODAY) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isTodayActive) OnboardingInk else NeutralToggleTrack,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("chip_start_option_start_today")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                        Text(
                            text = "Today",
                            fontSize = 12.sp,
                            fontWeight = if (isTodayActive) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isTodayActive) PureWhiteCard else OnboardingInk,
                            maxLines = 1
                        )
                    }
                }

                val isTomorrowActive = matchedStartOption == PlanStartOption.START_TOMORROW
                Surface(
                    onClick = { onSelectPlanStartOption(PlanStartOption.START_TOMORROW) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isTomorrowActive) OnboardingInk else NeutralToggleTrack,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("chip_start_option_start_tomorrow")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                        Text(
                            text = "Tomorrow",
                            fontSize = 12.sp,
                            fontWeight = if (isTomorrowActive) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isTomorrowActive) PureWhiteCard else OnboardingInk,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = { showStartDatePicker = true },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCustomCalendarDate) OnboardingInk else NeutralToggleTrack,
                    modifier = Modifier
                        .weight(1.2f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_onboarding_pick_start_date")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Choose calendar date",
                            tint = if (isCustomCalendarDate) PureWhiteCard else OnboardingInk,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isCustomCalendarDate) {
                                PlanStartOption.formatShortCustomDateLabel(planStartDateIso, today)
                            } else {
                                "Calendar"
                            },
                            fontSize = 12.sp,
                            fontWeight = if (isCustomCalendarDate) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isCustomCalendarDate) PureWhiteCard else OnboardingInk,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    // 3. Weekly Training Days
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_rest_day_picker_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Training Days",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnboardingInk
                )
                Text(
                    text = "Suggested: ${advice.recommendedFrequency.daysCount}d / wk",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondarySlate
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WeeklyFrequency.entries.forEach { freq ->
                    val selected = selectedFrequency == freq
                    Surface(
                        onClick = { onSelectFrequency(freq) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) OnboardingInk else NeutralToggleTrack,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("frequency_card_${freq.daysCount}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = "${freq.daysCount} Days",
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) PureWhiteCard else OnboardingInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Live Coach Strategy Note reacting immediately to environment + weekly frequency
            val envPhrase = if (trainingEnvironment == TrainingEnvironment.GYM) "in the gym" else "at home"
            val coachSplitInsight = when (selectedFrequency.daysCount) {
                3 -> "Coach Note: 3 focused sessions $envPhrase give you full-body stimulus with maximum recovery — built to survive your busiest weeks."
                4 -> "Coach Note: 4 days $envPhrase is the gold-standard balance — every muscle group gets trained twice weekly with 72h recovery."
                5 -> "Coach Note: 5 days $envPhrase lets us split push, pull, legs, and weak-points cleanly so no single session drags past 45 minutes."
                else -> "Coach Note: 6 days $envPhrase maximizes weekly volume — we pair high-output sessions with built-in deload pacing."
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InnerFrameSurface,
                border = BorderStroke(1.dp, InnerFrameBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_onboarding_step4_coach_note")
            ) {
                Text(
                    text = coachSplitInsight,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = OnboardingInk,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            if (experienceLevel == ExperienceLevel.NEW_BEGINNER && selectedFrequency == WeeklyFrequency.SIX_DAYS) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TimerAmberLight,
                    border = BorderStroke(1.5.dp, TimerAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_pushback_beginner_6days")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "Beginner Burnout Warning",
                                tint = if (IsApexDarkTheme) TimerAmber else Color(0xFFB45309),
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Recovery Advice",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (IsApexDarkTheme) Color(0xFFFDE68A) else Color(0xFF92400E)
                            )
                        }
                        Text(
                            text = "6 days/week as a Beginner causes burnout and joint fatigue by Week 3. Recommended: 4 Days/Week.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (IsApexDarkTheme) TextPrimarySlate else Color(0xFF78350F)
                        )
                        Button(
                            onClick = { onSelectFrequency(WeeklyFrequency.FOUR_DAYS) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OnboardingInk,
                                contentColor = OnInvertedInk
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_use_recommended_4_days")
                        ) {
                            Text(
                                text = "Use Recommended 4 Days",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                WeeklySchedulePlanner.ISO_DAYS.forEach { (iso, shortName) ->
                    val isRest = iso in restDaysIso
                    val isTrain = !isRest
                    Surface(
                        onClick = { onToggleRestDay(iso) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isTrain) OnboardingInk else NeutralToggleTrack,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("onboarding_rest_chip_$iso")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = shortName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isTrain) PureWhiteCard else OnboardingInk
                            )
                            Text(
                                text = if (isTrain) "On" else "Off",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (isTrain) PureWhiteCard.copy(alpha = 0.85f) else TextSecondarySlate
                            )
                        }
                    }
                }
            }
        }
    }

    // 4. Workout Reminder Time
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_onboarding_free_time")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Reminder",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnboardingInk
                )
                Surface(
                    onClick = {
                        onSelectFreeTimeReminder(
                            workoutReminderHour,
                            workoutReminderMinute,
                            !workoutReminderEnabled
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (workoutReminderEnabled) OnboardingInk else NeutralToggleTrack,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 60.dp, minHeight = 48.dp)
                        .testTag("chip_free_time_off")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!workoutReminderEnabled) {
                            Icon(
                                imageVector = Icons.Default.NotificationsOff,
                                contentDescription = null,
                                tint = TextSecondarySlate,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (workoutReminderEnabled) "On" else "Off",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (workoutReminderEnabled) PureWhiteCard else TextSecondarySlate
                        )
                    }
                }
            }

            Surface(
                onClick = { showExactTimePicker = true },
                shape = RoundedCornerShape(10.dp),
                color = InnerFrameSurface,
                border = BorderStroke(1.dp, CardBorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_onboarding_pick_exact_time")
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "Choose reminder time",
                            tint = OnboardingInk,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = if (workoutReminderEnabled) {
                                ApexNotificationScheduler.formatTime(workoutReminderHour, workoutReminderMinute, use24HourClock)
                            } else {
                                "Off (${ApexNotificationScheduler.formatTime(workoutReminderHour, workoutReminderMinute, use24HourClock)})"
                            },
                            fontFamily = JetBrainsMonoFamily,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnboardingInk
                        )
                    }
                    Text(
                        text = "Change",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnboardingInk
                    )
                }
            }

            data class FreeTimePreset(val tag: String, val h: Int, val m: Int)
            val timePresets = listOf(
                FreeTimePreset("morning", 8, 0),
                FreeTimePreset("midday", 12, 30),
                FreeTimePreset("evening", 17, 30),
                FreeTimePreset("night", 21, 0)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                timePresets.forEach { preset ->
                    val isSelected = workoutReminderEnabled &&
                        workoutReminderHour == preset.h &&
                        workoutReminderMinute == preset.m
                    val presetLabel = ApexNotificationScheduler.formatTime(preset.h, preset.m, use24HourClock)
                    Surface(
                        onClick = { onSelectFreeTimeReminder(preset.h, preset.m, true) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) OnboardingInk else NeutralToggleTrack,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("chip_free_time_${preset.tag}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                        ) {
                            Text(
                                text = presetLabel,
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) PureWhiteCard else OnboardingInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * STEP 5: YOUR PLAN SUMMARY — DIVIDED INTO 3 CLEAN, NON-REPETITIVE MONOCHROME CARDS
 */
@Composable
private fun Step5BlueprintSummaryContent(
    userFirstName: String = "",
    report: com.example.domain.CalibrationGapReport,
    measurementsKnown: Boolean,
    useMetricUnits: Boolean = true,
    profileSex: BiologicalSex,
    ageTier: AgeTier,
    experienceLevel: ExperienceLevel,
    startingShapeId: String,
    targetOption: TargetBodyOption,
    selectedFrequency: WeeklyFrequency,
    restDaysIso: Set<Int>,
    trainingEnvironment: TrainingEnvironment = TrainingEnvironment.GYM,
    planStartDateIso: String = "",
    selectedCoachPersona: com.example.domain.CoachPersona = com.example.domain.CoachPersona.MILITARY_DRILL,
    isProUnlocked: Boolean = false,
    onStartProTrialFromOnboarding: () -> Unit = {}
) {
    val startOption = SmartBodyMatcher.ALL_STARTING_BODIES.firstOrNull { it.id == startingShapeId }
        ?: SmartBodyMatcher.ALL_STARTING_BODIES[2]

    val goalDirectionLabel = when (report.metabolicDirection) {
        MetabolicDirection.GAIN_LEAN_MASS -> "Muscle Gain"
        MetabolicDirection.BODY_RECOMP -> "Body Recomp"
        MetabolicDirection.CUT_FAT -> "Fat Loss & Tone"
    }

    val startWeightText = if (useMetricUnits) {
        "${report.currentWeightKg.roundToInt()} kg"
    } else {
        "${(report.currentWeightKg * 2.20462f).roundToInt()} lb"
    }
    val goalWeightText = if (useMetricUnits) {
        "${report.targetBodyweightKg.roundToInt()} kg"
    } else {
        "${(report.targetBodyweightKg * 2.20462f).roundToInt()} lb"
    }

    val startBannerLabel = if (measurementsKnown) {
        "$startWeightText • ${startOption.simpleTitle}"
    } else {
        startOption.simpleTitle
    }
    val goalBannerLabel = if (measurementsKnown) {
        "$goalWeightText • ${targetOption.titleFor(profileSex)}"
    } else {
        targetOption.titleFor(profileSex)
    }
    val startWhen = PlanStartOption.formatPlanStartSummary(planStartDateIso)
    val placeLabel = if (trainingEnvironment == TrainingEnvironment.HOME) "At Home" else "Full Gym"

    val personalizedTitle = userFirstName.trim().takeIf { it.isNotBlank() }?.let { "$it's Blueprint" } ?: "Your Blueprint"
    OnboardingCleanStepHeader(
        title = personalizedTitle,
        subtitle = "Built around your body, schedule, and voice coach.",
        trailingPill = goalDirectionLabel
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compact_truth_box"),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // CARD 1: Visual Transformation (Now -> Goal)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TRANSFORMATION",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondarySlate,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        text = "$placeLabel • ${selectedFrequency.daysCount}d / wk",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnboardingInk
                    )
                }

                TransformationSilhouetteComparisonBanner(
                    currentBracket = report.currentBracket,
                    goalBracket = report.goalBracket,
                    sex = profileSex,
                    startPresetOverride = PhysiqueSilhouettePreset.fromCardId(startingShapeId),
                    goalPresetOverride = PhysiqueSilhouettePreset.fromCardId(targetOption.id),
                    startTitleOverride = startBannerLabel,
                    goalTitleOverride = goalBannerLabel,
                    compactMode = true
                )

                HorizontalDivider(color = OnboardingDivider)

                // Custom Canvas Personal Transformation Curve (Today -> First Shift -> Target Goal)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("blueprint_trajectory_curve"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val accent = PrimaryActionBlue
                    val grid = OnboardingDivider
                    val isGaining = report.metabolicDirection == MetabolicDirection.GAIN_LEAN_MASS

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val padX = 14f
                        val padTop = 12f
                        val padBottom = 12f
                        val usableW = w - padX * 2f
                        val usableH = h - padTop - padBottom

                        // Subtle horizontal telemetry guide
                        drawLine(
                            color = grid,
                            start = Offset(padX, padTop + usableH * 0.5f),
                            end = Offset(w - padX, padTop + usableH * 0.5f),
                            strokeWidth = 1.5f
                        )

                        val startY = if (isGaining) padTop + usableH * 0.85f else padTop + usableH * 0.16f
                        val midY = if (isGaining) padTop + usableH * 0.52f else padTop + usableH * 0.48f
                        val endY = if (isGaining) padTop + usableH * 0.14f else padTop + usableH * 0.86f

                        val curvePath = Path().apply {
                            moveTo(padX, startY)
                            cubicTo(
                                padX + usableW * 0.32f, startY,
                                padX + usableW * 0.58f, endY,
                                w - padX, endY
                            )
                        }
                        val fillPath = Path().apply {
                            addPath(curvePath)
                            lineTo(w - padX, h - padBottom)
                            lineTo(padX, h - padBottom)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(accent.copy(alpha = 0.20f), Color.Transparent)
                            )
                        )
                        drawPath(
                            path = curvePath,
                            color = accent,
                            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                        )

                        // Start, First Shift, and Goal milestone nodes
                        drawCircle(color = accent, radius = 5.5f, center = Offset(padX, startY))
                        drawCircle(color = accent.copy(alpha = 0.7f), radius = 4.5f, center = Offset(padX + usableW * 0.42f, midY))
                        drawCircle(color = accent.copy(alpha = 0.22f), radius = 12f, center = Offset(w - padX, endY))
                        drawCircle(color = accent, radius = 6f, center = Offset(w - padX, endY))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (measurementsKnown) "Today • $startWeightText" else "Today",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondarySlate
                        )
                        Text(
                            text = report.honestTimeline.firstVisibleRangeLabel,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate
                        )
                        Text(
                            text = if (measurementsKnown) "Goal • $goalWeightText" else report.honestTimeline.monthsRangeLabel,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryActionBlue
                        )
                    }
                }

                HorizontalDivider(color = OnboardingDivider)

                // Unified 3-Column Daily Targets Strip (zero redundant stacked card wall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BlueprintStatColumn(
                        label = "CALORIES",
                        value = "${report.caloricDeficitCeilingKcal}",
                        unit = "kcal / day",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(OnboardingDivider)
                    )
                    BlueprintStatColumn(
                        label = "PROTEIN",
                        value = "${report.dailyProteinFloorGrams}g",
                        unit = "daily min",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(OnboardingDivider)
                    )
                    BlueprintStatColumn(
                        label = "TIMELINE",
                        value = report.honestTimeline.monthsRangeLabel,
                        unit = "realistic",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!measurementsKnown) {
                    Text(
                        text = "Estimated from your body type — add weight & height in Settings anytime for exact macros.",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = TimerAmber,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("txt_step6_estimated_macros_note")
                    )
                }

                HorizontalDivider(color = OnboardingDivider)

                // 4-Week Progression Roadmap Preview (Shows how Week 1 Free evolves into Weeks 2–4 Overload)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("blueprint_four_week_roadmap"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "YOUR 4-WEEK PROGRESSION ROADMAP",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = TextSecondarySlate
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("W1", "Foundation", true),
                            Triple("W2", "Volume", isProUnlocked),
                            Triple("W3", "Overload", isProUnlocked),
                            Triple("W4", "Peak Cut", isProUnlocked)
                        ).forEach { (wk, phase, unlocked) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        if (wk == "W1") PrimaryActionBlue.copy(alpha = 0.14f) else SoftSurfaceTint,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (wk == "W1") PrimaryActionBlue.copy(alpha = 0.45f) else OnboardingDivider,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = wk,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (wk == "W1") PrimaryActionBlue else OnboardingInk
                                )
                                Text(
                                    text = phase,
                                    fontSize = 10.sp,
                                    color = TextSecondarySlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (unlocked) "OPEN" else "PRO",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (unlocked) EmeraldSuccess else TimerAmber
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = OnboardingDivider)

                // Compact 1-Line Schedule & Selected Voice Coach Summary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("blueprint_selected_coach_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "$startWhen • ${WeeklySchedulePlanner.formatTrainDaysSummary(restDaysIso)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnboardingInk,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Voice Coach: ${selectedCoachPersona.title}",
                            fontSize = 11.5.sp,
                            color = TextSecondarySlate,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "READY",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccess
                    )
                }
            }
        }

        // CARD 2: Research-Backed Free vs Pro Outcome Clarity + Risk-Free 7-Day Trial
        if (!isProUnlocked) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, CardBorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_onboarding_blueprint_pro_offer")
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
                            text = "APEX PRO • 7-DAY FREE TRIAL",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = TimerAmber
                        )
                        Text(
                            text = "$0 DUE TODAY",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondarySlate
                        )
                    }

                    Text(
                        text = "Go beyond Week 1 with full adaptive coaching",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnboardingInk,
                        lineHeight = 21.sp
                    )

                    // Crisp 3-Row Free vs Pro Comparison (Zero box-inside-box clutter)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple("Training Progression", "Week 1 only", "Weeks 1–4 Auto-Overload"),
                            Triple("Programs & Builder", "2 starter packs", "All 25+ & Custom Plans"),
                            Triple("Nutrition & Recovery", "Manual logging", "Auto Meals & Recovery Map")
                        ).forEach { (feature, freeVal, proVal) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = feature,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OnboardingInk
                                    )
                                    Text(
                                        text = "Free: $freeVal",
                                        fontSize = 11.sp,
                                        color = TextSecondarySlate
                                    )
                                }
                                Text(
                                    text = proVal,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TimerAmber
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = OnboardingDivider)

                    // Borderless 3-Point Transparent Trial Timeline
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(
                            "Today" to "$0 • Full access",
                            "Day 5" to "Reminder sent",
                            "Day 7" to "Cancel anytime"
                        ).forEach { (dayLabel, desc) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = dayLabel,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnboardingInk
                                )
                                Text(
                                    text = desc,
                                    fontSize = 10.5.sp,
                                    color = TextSecondarySlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onStartProTrialFromOnboarding,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TimerAmber,
                            contentColor = Color(0xFF0A0D12)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_onboarding_blueprint_try_pro")
                    ) {
                        Text(
                            text = "Start 7-Day Free Trial",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BlueprintStatColumn(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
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
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = OnboardingInk,
            maxLines = 1
        )
        Text(
            text = unit,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = TextSecondarySlate
        )
    }
}

@Composable
private fun SelectionRadioIndicator(isSelected: Boolean) {
    if (isSelected) {
        Surface(
            shape = CircleShape,
            color = OnboardingInk,
            modifier = Modifier.size(22.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = PureWhiteCard,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(1.5.dp, Color(0xFFCBD5E1), CircleShape)
        )
    }
}

@Composable
internal fun BodySelectionCard(
    testTagId: String,
    topBadge: String?,
    topBadgeColor: Color,
    title: String,
    description: String,
    footerLine: String?,
    preset: PhysiqueSilhouettePreset,
    sex: BiologicalSex,
    accentColor: Color,
    isTargetCard: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(
            width = if (isSelected) 1.75.dp else 1.dp,
            color = if (isSelected) OnboardingInk else CardBorderLight
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTagId)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnatomicalSilhouetteBadge(
                preset = preset,
                sex = sex,
                accentColor = OnboardingInk,
                isSelected = isSelected,
                largeShowcase = isTargetCard
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (topBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NeutralToggleTrack
                        ) {
                            Text(
                                text = topBadge,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = OnboardingInk,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            lineHeight = 19.sp,
                            color = OnboardingInk,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                    }

                    SelectionRadioIndicator(isSelected = isSelected)
                }

                if (topBadge != null) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        color = OnboardingInk,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = description,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondarySlate,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )

                if (footerLine != null) {
                    Text(
                        text = footerLine,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = OnboardingInk.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun StatStepperCard(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondarySlate,
                letterSpacing = 0.4.sp
            )
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFamily,
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = OnboardingInk
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Surface(
                    onClick = onMinus,
                    shape = CircleShape,
                    color = NeutralToggleTrack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease $label",
                            tint = OnboardingInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    onClick = onPlus,
                    shape = CircleShape,
                    color = NeutralToggleTrack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase $label",
                            tint = OnboardingInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibratingProtocolRevealScreen(
    userFirstName: String,
    proteinGrams: Int,
    caloriesKcal: Int,
    daysPerWeek: Int,
    placeLabel: String,
    coachName: String,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var progressPercent by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val steps = 40
        for (i in 1..steps) {
            delay(38L)
            progressPercent = (i * 100) / steps
        }
        delay(220L)
        onFinished()
    }

    val milestones = remember(proteinGrams, caloriesKcal, daysPerWeek, placeLabel, coachName) {
        listOf(
            20 to "Calibrating body composition & timeline",
            48 to "Locking ${proteinGrams}g daily protein & $caloriesKcal kcal target",
            76 to "Building $daysPerWeek-day $placeLabel workout progression",
            96 to "Syncing $coachName voice coaching engine"
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HomeBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .testTag("screen_protocol_synthesis_reveal"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            // Animated Precision Ring with Tabular Percentage
            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 7.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = Color(0xFF1F2838),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    val sweep = (progressPercent / 100f) * 360f
                    drawArc(
                        color = PrimaryActionBlue,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$progressPercent%",
                        fontFamily = JetBrainsMonoFamily,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnboardingInk
                    )
                    Text(
                        text = "CALIBRATING",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = PrimaryActionBlue
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val headlineName = userFirstName.trim().ifBlank { "Your" }.let {
                    if (it.equals("Your", ignoreCase = true)) "Your" else "${it}'s"
                }
                Text(
                    text = "Building $headlineName Protocol",
                    fontFamily = OutfitDisplayFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnboardingInk,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Personalizing load progressions, protein targets, and daily recovery pacing.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = TextSecondarySlate,
                    textAlign = TextAlign.Center
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, CardBorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    milestones.forEach { (threshold, label) ->
                        val isDone = progressPercent >= threshold
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isDone) Color(0xFF10B981) else CardBorderLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = if (isDone) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isDone) OnboardingInk else TextSecondarySlate
                            )
                        }
                    }
                }
            }
        }
    }
}


