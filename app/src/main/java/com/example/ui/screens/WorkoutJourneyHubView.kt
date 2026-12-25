package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CalibrationProfileState
import com.example.data.local.TrainingEnvironment
import com.example.data.media.ExerciseMediaRepository
import com.example.domain.BodyFocusTierTab
import com.example.domain.DayScheduleSlot
import com.example.domain.ExerciseAnimationType
import com.example.domain.ExperienceLevel
import com.example.domain.FourWeekTrackStatus
import com.example.domain.HomeWorkoutCatalog
import com.example.domain.PopularGoalTab
import com.example.domain.ProgressiveLoadEngine
import com.example.domain.QuickFilterTag
import com.example.domain.QuickStrikeWorkout
import com.example.domain.SpecialtyTrackCategory
import com.example.domain.WorkoutAudioCoachMode
import com.example.domain.WorkoutIntensityMode
import com.example.ui.MidwayWorkoutSnapshot
import com.example.ui.components.BodyFocusTierSection
import com.example.ui.components.CreateCustomWorkoutBannerCard
import com.example.ui.components.CustomWorkoutBuilderSheet
import com.example.ui.components.ExerciseMasteryCoachDialog
import com.example.ui.components.FastDrawableImage
import com.example.ui.components.FitnessAtmosphericContainer
import com.example.ui.components.MidwayWorkoutResumeCard
import com.example.ui.components.PopularGoalsSection
import com.example.ui.components.QuickFilterChipsSection
import com.example.ui.components.QuickFilterWorkoutsSheet
import com.example.ui.components.TargetExercisesTopDirectoryCard
import com.example.ui.components.TrainingChallengeCarousel
import com.example.ui.components.TrainingHomeSearchBar
import com.example.ui.components.WorkoutCoverResolver
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.HomeBackground
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.OutfitDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.domain.ApexMonetizationEngine
import com.example.domain.ApexProFeatureGate
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val HubInk: Color get() = TextPrimarySlate
private val HubSlate: Color get() = TextSecondarySlate
private val HubHairline: Color get() = CardBorderLight
private val HubDivider: Color get() = SubtleDivider

private data class HubCoachInspectTarget(
    val name: String,
    val primaryMuscle: String,
    val animationType: ExerciseAnimationType,
    val cues: List<String> = emptyList(),
    val breathing: String = "",
    val mistake: String = ""
)

/**
 * WORKOUT LIBRARY HUB (TAB 2):
 * Dedicated workout discovery & browsing library (Tab 1 owns the daily mission & 7-day schedule):
 * - Global Search Bar, Target Muscle & Skill Directory, Multi-Day Challenges, Body Focus Tiers,
 *   Quick Filter Chips, Custom Workout Builder, Popular Goals, and Targeted Workout Packs.
 */
@Composable
internal fun WorkoutJourneyHubView(
    weekSchedule: List<DayScheduleSlot>,
    restDaysIso: Set<Int>,
    environment: TrainingEnvironment,
    profile: CalibrationProfileState = CalibrationProfileState(),
    activeRotationWeek: Int = 0,
    fourWeekTrack: FourWeekTrackStatus = ProgressiveLoadEngine.computeFourWeekTrack(0, 5),
    progressionOffsets: Map<String, Float> = emptyMap(),
    onSelectEnvironment: (TrainingEnvironment) -> Unit,
    onSelectIntensity: (WorkoutIntensityMode) -> Unit = {},
    onSelectAudioCoachMode: (WorkoutAudioCoachMode) -> Unit = {},
    onToggleRestDay: (Int) -> Unit,
    onSelectRotationWeek: (Int) -> Unit = {},
    onSelectExperienceLevel: (ExperienceLevel) -> Unit = {},
    onOpenScheduledDayBriefing: (Int) -> Unit,
    onOpenSpecialtyWorkout: (QuickStrikeWorkout) -> Unit,
    midwayWorkout: MidwayWorkoutSnapshot? = null,
    onResumeMidwayWorkout: () -> Unit = {},
    onRestartMidwayWorkout: () -> Unit = {},
    onCompleteMidwayWorkout: () -> Unit = {},
    onOpenProPaywallForFeature: (ApexProFeatureGate) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isProUnlocked = profile.apexPlanTier.isPro
    var hubActiveSegment by rememberSaveable { mutableStateOf("programs") }
    var selectedCategory by rememberSaveable { mutableStateOf(SpecialtyTrackCategory.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedBodyFocusTab by rememberSaveable { mutableStateOf(BodyFocusTierTab.ABS) }
    var selectedPopularGoalTab by rememberSaveable { mutableStateOf(PopularGoalTab.BUILD_MUSCLE) }
    var activeQuickFilterTag by remember { mutableStateOf<QuickFilterTag?>(null) }
    var activeExploreSheet by rememberSaveable { mutableStateOf<String?>(null) }
    var showCustomWorkoutBuilder by remember { mutableStateOf(false) }
    var hubCoachTarget by remember { mutableStateOf<HubCoachInspectTarget?>(null) }
    var packsSectionTopPx by remember { mutableIntStateOf(0) }

    val coroutineScope = rememberCoroutineScope()

    val isOverweightOrObese = remember(profile.selectedStartingShapeCardId, profile.currentBfBracket) {
        profile.selectedStartingShapeCardId in setOf(
            "shape_1_high_bf",
            "shape_2_soft_midsection",
            "shape_7_short_stocky"
        ) || profile.currentBfBracket.stageNumber == 1
    }

    activeQuickFilterTag?.let { tag ->
        QuickFilterWorkoutsSheet(
            tag = tag,
            environment = environment,
            sex = profile.biologicalSex,
            isOverweightOrObese = isOverweightOrObese,
            onDismiss = { activeQuickFilterTag = null },
            onSelectWorkout = { chosen ->
                activeQuickFilterTag = null
                onOpenSpecialtyWorkout(chosen)
            }
        )
    }

    if (showCustomWorkoutBuilder) {
        CustomWorkoutBuilderSheet(
            environment = environment,
            isOverweightOrObese = isOverweightOrObese,
            onDismiss = { showCustomWorkoutBuilder = false },
            onStartCustomWorkout = { customWorkout ->
                showCustomWorkoutBuilder = false
                onOpenSpecialtyWorkout(customWorkout)
            }
        )
    }

    hubCoachTarget?.let { target ->
        ExerciseMasteryCoachDialog(
            exerciseName = target.name,
            primaryMuscle = target.primaryMuscle,
            animationType = target.animationType,
            sex = profile.biologicalSex,
            existingCues = target.cues,
            existingBreathing = target.breathing,
            existingMistake = target.mistake,
            initialTabZeroToHero = false,
            onDismiss = { hubCoachTarget = null }
        )
    }

    val scrollState = rememberScrollState()
    val categoryScrollState = rememberScrollState()

    // Progressive-Disclosure Studio Drawers (keeps Workout tab calm & uncluttered)
    activeExploreSheet?.let { sheetMode ->
        WorkoutExploreStudioSheet(
            sheetMode = sheetMode,
            onDismiss = { activeExploreSheet = null }
        ) {
            when (sheetMode) {
                "muscles" -> TargetExercisesTopDirectoryCard(
                    sex = profile.biologicalSex,
                    environment = environment,
                    onStartTargetWorkout = { targetPack ->
                        activeExploreSheet = null
                        onOpenSpecialtyWorkout(targetPack)
                    }
                )
                "focus_goals" -> {
                    BodyFocusTierSection(
                        selectedTab = selectedBodyFocusTab,
                        onSelectTab = { selectedBodyFocusTab = it },
                        environment = environment,
                        sex = profile.biologicalSex,
                        isOverweightOrObese = isOverweightOrObese,
                        permanentSwaps = profile.permanentExerciseSwaps,
                        onStartWorkout = { chosen ->
                            activeExploreSheet = null
                            onOpenSpecialtyWorkout(chosen)
                        }
                    )
                    QuickFilterChipsSection(
                        onSelectTag = { tag ->
                            activeExploreSheet = null
                            activeQuickFilterTag = tag
                        }
                    )
                    PopularGoalsSection(
                        selectedGoalTab = selectedPopularGoalTab,
                        onSelectGoalTab = { selectedPopularGoalTab = it },
                        environment = environment,
                        sex = profile.biologicalSex,
                        onStartWorkout = { chosen ->
                            activeExploreSheet = null
                            onOpenSpecialtyWorkout(chosen)
                        },
                        onSeeAllWorkouts = {
                            activeExploreSheet = null
                            selectedCategory = SpecialtyTrackCategory.ALL
                            coroutineScope.launch {
                                scrollState.animateScrollTo(packsSectionTopPx)
                            }
                        }
                    )
                }
            }
        }
    }

    val sexCategories = remember(profile.biologicalSex, environment) {
        HomeWorkoutCatalog.categoriesForEnvironment(profile.biologicalSex, environment)
    }
    val effectiveCategory = if (selectedCategory in sexCategories) {
        selectedCategory
    } else {
        SpecialtyTrackCategory.ALL
    }
    val isRobolectric = remember { ExerciseMediaRepository.isRobolectricRuntime() }
    var hydrationStage by remember { mutableIntStateOf(if (isRobolectric) 2 else 0) }
    LaunchedEffect(Unit) {
        if (!isRobolectric && hydrationStage < 2) {
            withFrameNanos { }
            hydrationStage = 1
            withFrameNanos { }
            hydrationStage = 2
        }
    }

    val featuredChallenges = remember(profile.biologicalSex, environment, hydrationStage >= 1) {
        if (hydrationStage < 1) {
            emptyList()
        } else {
            HomeWorkoutCatalog.challengesForEnvironment(profile.biologicalSex, environment).take(6)
        }
    }

    val filteredWorkouts = remember(
        effectiveCategory,
        environment,
        profile.biologicalSex,
        profile.selectedGoalCardId,
        profile.selectedStartingShapeCardId,
        hydrationStage >= 1
    ) {
        if (hydrationStage < 1) {
            emptyList()
        } else {
            HomeWorkoutCatalog.workoutsForProfile(
                sex = profile.biologicalSex,
                goalCardId = profile.selectedGoalCardId,
                startingShapeId = profile.selectedStartingShapeCardId,
                category = effectiveCategory,
                activeEnvironment = environment
            )
        }
    }
    val distinctHubCovers = remember(filteredWorkouts, profile.biologicalSex, environment) {
        if (filteredWorkouts.isEmpty()) {
            emptyList()
        } else {
            WorkoutCoverResolver.distinctCoversForWorkouts(filteredWorkouts, profile.biologicalSex, environment)
        }
    }

    val strings = LocalAppStrings.current
    val isHomeMode = environment == TrainingEnvironment.HOME
    val intensityMode = profile.workoutIntensity
    val estimatedDayKcal = remember(intensityMode, isHomeMode, profile.bodyweightKg) {
        ProgressiveLoadEngine.estimateSessionCalories(
            intensityMode = intensityMode,
            isHomeMode = isHomeMode,
            bodyweightKg = profile.bodyweightKg
        )
    }

    FitnessAtmosphericContainer(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .testTag("screen_workout_journey_hub"),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // 1. Clean Editorial Studio Header (Zero Heavy Cover Box or Promo Banners)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${fourWeekTrack.weekHeadline.uppercase()}  •  ${if (isHomeMode) "HOME" else "FULL GYM"}",
                        fontFamily = JetBrainsMonoFamily,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = HubSlate,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = strings.navWorkout,
                        fontFamily = OutfitDisplayFamily,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        color = HubInk,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "${intensityMode.label} • ~$estimatedDayKcal kcal",
                    fontFamily = JetBrainsMonoFamily,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.sp,
                    color = HubSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // 1A. Global Workout Library Search Bar
            TrainingHomeSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                environment = environment,
                sex = profile.biologicalSex,
                onSelectWorkout = onOpenSpecialtyWorkout
            )

            // 1B. Midway / Left-Off Workout Card (Continue, Start New, or Mark Complete)
            midwayWorkout?.let { midwaySnapshot ->
                MidwayWorkoutResumeCard(
                    snapshot = midwaySnapshot,
                    onContinueWorkout = onResumeMidwayWorkout,
                    onStartNewWorkout = onRestartMidwayWorkout,
                    onMarkWorkoutComplete = onCompleteMidwayWorkout
                )
            }

            // 1C. Calm 3-Button Studio Discovery Strip (Progressive Disclosure — zero stacked carousel fatigue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workout_hub_explore_tools_strip"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkoutHubToolPill(
                    icon = Icons.Default.FitnessCenter,
                    label = "By Muscle",
                    testTag = "btn_hub_open_muscles_sheet",
                    onClick = { activeExploreSheet = "muscles" },
                    modifier = Modifier.weight(1f)
                )
                WorkoutHubToolPill(
                    icon = Icons.Default.FilterList,
                    label = "Focus & Goals",
                    testTag = "btn_hub_open_focus_sheet",
                    onClick = { activeExploreSheet = "focus_goals" },
                    modifier = Modifier.weight(1f)
                )
                WorkoutHubToolPill(
                    icon = if (isProUnlocked) Icons.Default.Add else Icons.Default.Lock,
                    label = if (isProUnlocked) "Custom Plan" else "Custom • PRO",
                    testTag = "btn_hub_open_custom_builder",
                    isProLocked = !isProUnlocked,
                    onClick = {
                        if (isProUnlocked) {
                            showCustomWorkoutBuilder = true
                        } else {
                            onOpenProPaywallForFeature(ApexProFeatureGate.FULL_WORKOUT_LIBRARY)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // 1D. Clean 2-Segment Library Switcher (Programs | Challenges) — Zero stacked carousel dump
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, HubHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workout_hub_segment_switcher")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "programs" to "Programs (${filteredWorkouts.size})",
                        "challenges" to "Challenges (${featuredChallenges.size})"
                    ).forEach { (segId, segLabel) ->
                        val active = hubActiveSegment == segId
                        Surface(
                            onClick = { hubActiveSegment = segId },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) HubInk else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_hub_segment_$segId")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = segLabel,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) OnInvertedInk else HubSlate,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (hydrationStage >= 1) {
                if (hubActiveSegment == "challenges") {
                    // Dedicated Multi-Day Challenges Tab (Calm, Uncluttered Focus)
                    if (featuredChallenges.isNotEmpty()) {
                        TrainingChallengeCarousel(
                            challenges = featuredChallenges,
                            challengeCompletedDays = profile.challengeCompletedDays,
                            sex = profile.biologicalSex,
                            environment = environment,
                            isProUnlocked = isProUnlocked,
                            verticalList = true,
                            onLockedChallengeClick = {
                                onOpenProPaywallForFeature(ApexProFeatureGate.FULL_WORKOUT_LIBRARY)
                            },
                            onStartChallenge = onOpenSpecialtyWorkout,
                            onSeeAllChallenges = {
                                hubActiveSegment = "programs"
                                selectedCategory = if (SpecialtyTrackCategory.CHALLENGES in sexCategories) {
                                    SpecialtyTrackCategory.CHALLENGES
                                } else {
                                    SpecialtyTrackCategory.ALL
                                }
                            }
                        )
                    }
                } else {
                    // Programs Tab: 5-Min Quick Finisher + Underlined Category Filter + Airy Program Cards
                    val quickFinisher = remember(environment) {
                        HomeWorkoutCatalog.quickHabitFinisherForEnvironment(environment)
                    }
                    Surface(
                        onClick = { onOpenSpecialtyWorkout(quickFinisher) },
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhiteCard,
                        border = BorderStroke(1.dp, HubHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .testTag("hub_card_low_energy_rescue")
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = NeutralToggleTrack,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Bolt,
                                            contentDescription = null,
                                            tint = HubInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(end = 8.dp)) {
                                    Text(
                                        text = if (isHomeMode) strings.lowEnergyTitle else quickFinisher.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HubInk
                                    )
                                    Text(
                                        text = if (isHomeMode) strings.lowEnergySubtitle else quickFinisher.subtitle,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = HubSlate,
                                        maxLines = 2
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = HubInk
                            ) {
                                Text(
                                    text = if (isHomeMode) strings.lowEnergyAction else "5-Min Finisher",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OnInvertedInk,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }

                    // Targeted Programs with Minimal Underlined Category Tabs
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                packsSectionTopPx = coords.positionInParent().y.roundToInt()
                            }
                            .testTag("section_targeted_workout_packs"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(categoryScrollState),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            sexCategories.forEach { cat ->
                                val selected = effectiveCategory == cat
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { selectedCategory = cat }
                                        .padding(vertical = 8.dp)
                                        .testTag("category_chip_${cat.id.lowercase()}")
                                ) {
                                    Text(
                                        text = cat.labelFor(profile.biologicalSex),
                                        fontSize = 13.sp,
                                        color = if (selected) HubInk else HubSlate,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(width = 24.dp, height = 2.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (selected) PrimaryActionBlue else Color.Transparent)
                                    )
                                }
                            }
                        }

                    val visibleWorkouts = if (hydrationStage == 1) {
                        filteredWorkouts.take(6)
                    } else {
                        filteredWorkouts
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        visibleWorkouts.forEachIndexed { idx, track ->
                            androidx.compose.runtime.key(track.id) {
                                val isRecommended = remember(
                                    track.id,
                                    profile.biologicalSex,
                                    profile.selectedGoalCardId,
                                    profile.selectedStartingShapeCardId
                                ) {
                                    HomeWorkoutCatalog.isRecommendedForProfile(
                                        workout = track,
                                        sex = profile.biologicalSex,
                                        goalCardId = profile.selectedGoalCardId,
                                        startingShapeId = profile.selectedStartingShapeCardId
                                    )
                                }
                                val isPackFree = ApexMonetizationEngine.isWorkoutPackUnlocked(
                                    indexInList = idx,
                                    activeTier = profile.apexPlanTier
                                )
                                val completedChallengeCount = profile.challengeCompletedDays[track.id]?.size ?: 0
                                val resolvedCoverRes = distinctHubCovers.getOrNull(idx)
                                    ?: WorkoutCoverResolver.coverForQuickWorkout(track, profile.biologicalSex, environment)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = PureWhiteCard,
                                    border = BorderStroke(1.dp, HubHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    StructuredWorkoutPackRow(
                                        workout = track,
                                        coverRes = resolvedCoverRes,
                                        isRecommended = isRecommended,
                                        completedChallengeDays = completedChallengeCount,
                                        isProLocked = !isPackFree,
                                        onClick = {
                                            if (isPackFree) {
                                                onOpenSpecialtyWorkout(track)
                                            } else {
                                                onOpenProPaywallForFeature(ApexProFeatureGate.FULL_WORKOUT_LIBRARY)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StructuredWorkoutPackRow(
    workout: QuickStrikeWorkout,
    coverRes: Int,
    isRecommended: Boolean,
    completedChallengeDays: Int = 0,
    isProLocked: Boolean = false,
    onClick: () -> Unit
) {
    val cDays = workout.resolvedChallengeDays
    val isMultiDay = cDays > 0
    val badgeText = when {
        isProLocked -> "PRO PROGRAM"
        cDays == 7 -> if (completedChallengeDays > 0) "7-DAY • $completedChallengeDays/7 DONE" else "7-DAY CHALLENGE"
        cDays == 14 -> if (completedChallengeDays > 0) "14-DAY • $completedChallengeDays/14 DONE" else "14-DAY CHALLENGE"
        cDays == 21 -> if (completedChallengeDays > 0) "21-DAY • $completedChallengeDays/21 DONE" else "21-DAY CHALLENGE"
        cDays >= 28 -> if (completedChallengeDays > 0) "$cDays-DAY • $completedChallengeDays/$cDays DONE" else "$cDays-DAY PLAN"
        isRecommended -> "FOR YOUR GOAL"
        else -> workout.goalFocus.badge.uppercase()
    }
    val badgeBg = if (isProLocked) TimerAmber.copy(alpha = 0.14f) else if (isMultiDay || isRecommended) NeutralToggleTrack else InnerFrameSurface
    val badgeBorder = if (isProLocked) TimerAmber.copy(alpha = 0.45f) else HubHairline
    val badgeFg = if (isProLocked) TimerAmber else HubInk

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag("hub_track_card_${workout.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .clip(RoundedCornerShape(14.dp))
        ) {
            FastDrawableImage(
                resId = coverRes,
                contentDescription = workout.title,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )
            if (isProLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x8807090D)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Pro Program",
                        tint = TimerAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeBg,
                border = BorderStroke(1.dp, badgeBorder)
            ) {
                Text(
                    text = badgeText,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = badgeFg,
                    letterSpacing = 0.3.sp,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            Text(
                text = workout.title,
                fontFamily = OutfitDisplayFamily,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                color = HubInk,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder)
                ) {
                    Text(
                        text = "${workout.durationMinutes} MIN",
                        fontFamily = JetBrainsMonoFamily,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 12.sp,
                        color = HubInk,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder)
                ) {
                    Text(
                        text = "${workout.exercises.size} MOVES",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = HubSlate,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "~${workout.caloriesKcal} kcal",
                    fontFamily = JetBrainsMonoFamily,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 12.sp,
                    color = HubSlate,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    if (isProLocked) InnerFrameSurface else HubInk,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isProLocked) Icons.Default.Lock else Icons.Default.PlayArrow,
                contentDescription = if (isProLocked) "Unlock ${workout.title} with Pro" else "Start ${workout.title}",
                tint = if (isProLocked) TimerAmber else OnInvertedInk,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun WorkoutHubToolPill(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isProLocked: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, if (isProLocked) TimerAmber.copy(alpha = 0.45f) else HubHairline),
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .shadow(2.dp, RoundedCornerShape(14.dp), spotColor = Color(0x0A0F172A))
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = HubInk,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = HubInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutExploreStudioSheet(
    sheetMode: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetTitle = when (sheetMode) {
        "muscles" -> "Explore By Muscle"
        "focus_goals" -> "Body Focus & Goals"
        else -> "Workout Explorer"
    }
    val sheetSubtitle = when (sheetMode) {
        "muscles" -> "Tap any muscle group to launch a targeted routine"
        "focus_goals" -> "Filter routines by body tier, quick tags, or training goal"
        else -> "Curated for your equipment"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HomeBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("sheet_workout_explore_$sheetMode"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = sheetTitle,
                        fontFamily = OutfitDisplayFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = HubInk
                    )
                    Text(
                        text = sheetSubtitle,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = HubSlate
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("btn_close_workout_explore_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close $sheetTitle",
                        tint = HubInk
                    )
                }
            }
            content()
        }
    }
}

