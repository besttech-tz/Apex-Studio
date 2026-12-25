package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TrainingEnvironment
import com.example.domain.BiologicalSex
import com.example.domain.BodyFocusTierCatalog
import com.example.domain.BodyFocusTierTab
import com.example.domain.PopularGoalTab
import com.example.domain.QuickFilterTag
import com.example.domain.QuickStrikeWorkout
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.TextMutedSlate
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber

private val HomeInk: Color get() = TextPrimarySlate
private val HomeSlate: Color get() = TextSecondarySlate
private val HomeMuted: Color get() = TextMutedSlate
private val HomeAccentNeutral: Color get() = TextSecondarySlate

/**
 * Clean Search Bar with instant inline search dropdown results.
 */
@Composable
fun TrainingHomeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    environment: TrainingEnvironment,
    sex: BiologicalSex,
    onSelectWorkout: (QuickStrikeWorkout) -> Unit,
    modifier: Modifier = Modifier
) {
    val searchResults = remember(query, environment, sex) {
        if (query.isBlank()) emptyList()
        else BodyFocusTierCatalog.searchWorkouts(query, environment, sex)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = "Search workouts, muscles, plans...",
                    fontSize = 13.sp,
                    color = HomeMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search workouts",
                    tint = HomeMuted,
                    modifier = Modifier.size(19.dp)
                )
            },
            trailingIcon = if (query.isNotBlank()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = HomeSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else null,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PureWhiteCard,
                unfocusedContainerColor = PureWhiteCard,
                focusedBorderColor = HomeInk,
                unfocusedBorderColor = CardBorderLight,
                focusedTextColor = HomeInk,
                unfocusedTextColor = HomeInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_home_workout_search")
        )

        if (query.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, CardBorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_home_search_results")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (searchResults.isEmpty()) {
                        Text(
                            text = "No matching workouts for \"$query\". Try Abs, Chest, Glutes, or Fat Burn.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = HomeMuted
                        )
                    } else {
                        Text(
                            text = "${searchResults.size} matching workout${if (searchResults.size == 1) "" else "s"}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = HomeSlate
                        )
                        searchResults.take(5).forEach { workout ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onQueryChange("")
                                        onSelectWorkout(workout)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FastDrawableImage(
                                    resId = WorkoutCoverResolver.coverForQuickWorkout(workout, sex, environment),
                                    contentDescription = workout.title,
                                    alignment = Alignment.TopCenter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = workout.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HomeInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${workout.durationMinutes} mins • ${workout.exercises.size} Exercises",
                                        fontSize = 12.sp,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Normal,
                                        color = HomeSlate,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = HomeMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Horizontal Challenge Carousel (Day-by-Day Multi-Week Challenges).
 */
@Composable
fun TrainingChallengeCarousel(
    challenges: List<QuickStrikeWorkout>,
    challengeCompletedDays: Map<String, Set<Int>>,
    sex: BiologicalSex,
    onStartChallenge: (QuickStrikeWorkout) -> Unit,
    onSeeAllChallenges: () -> Unit,
    modifier: Modifier = Modifier,
    environment: TrainingEnvironment? = null,
    isProUnlocked: Boolean = true,
    onLockedChallengeClick: () -> Unit = {},
    verticalList: Boolean = false
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (verticalList) "Multi-Day Challenges" else "Challenge",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = HomeInk
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSeeAllChallenges() }
                    .padding(horizontal = 10.dp)
                    .testTag("btn_home_challenges_more")
            ) {
                Text(
                    text = "More >",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeSlate
                )
            }
        }

        val renderCards: @Composable () -> Unit = {
            challenges.forEachIndexed { idx, challenge ->
                val isChallengeFree = isProUnlocked ||
                    idx < com.example.domain.ApexMonetizationEngine.FREE_STARTER_CHALLENGES_COUNT
                val totalDays = challenge.resolvedChallengeDays.coerceAtLeast(7)
                val doneCount = challengeCompletedDays[challenge.id]?.size ?: 0
                val nextDay = (doneCount + 1).coerceAtMost(totalDays)
                val coverRes = WorkoutCoverResolver.coverForQuickWorkout(challenge, sex, environment)

                Surface(
                    onClick = {
                        if (isChallengeFree) {
                            onStartChallenge(challenge)
                        } else {
                            onLockedChallengeClick()
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0A0D12),
                    modifier = Modifier
                        .then(if (verticalList) Modifier.fillMaxWidth() else Modifier.width(272.dp))
                        .height(176.dp)
                        .shadow(4.dp, RoundedCornerShape(18.dp), spotColor = Color(0x180F172A))
                        .testTag("home_challenge_card_${challenge.id}")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        FastDrawableImage(
                            resId = coverRes,
                            contentDescription = challenge.title,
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
                                            Color(if (isChallengeFree) 0x33090D16 else 0x77090D16),
                                            Color(if (isChallengeFree) 0x77090D16 else 0xAA090D16),
                                            Color(0xF0090D16)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.56f)
                                ) {
                                    Text(
                                        text = if (doneCount > 0) "$doneCount/$totalDays DAYS" else "${totalDays}-DAY CHALLENGE",
                                        fontSize = 11.5.sp,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        letterSpacing = 0.3.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                if (!isChallengeFree) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color(0xE6111620),
                                        border = BorderStroke(1.dp, TimerAmber.copy(alpha = 0.70f)),
                                        modifier = Modifier.testTag("badge_challenge_pro_lock_${challenge.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Apex Pro Challenge",
                                                tint = TimerAmber,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "PRO",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = TimerAmber
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = challenge.title,
                                    fontSize = 16.sp,
                                    lineHeight = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isChallengeFree) Color.White else TimerAmber
                                ) {
                                    Text(
                                        text = when {
                                            !isChallengeFree -> "UNLOCK WITH PRO →"
                                            doneCount > 0 -> "CONTINUE DAY $nextDay →"
                                            else -> "START DAY 1 →"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A0D12),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (verticalList) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                renderCards()
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                renderCards()
            }
        }
    }
}

/**
 * Clean Body Focus Section:
 * Horizontal muscle tabs (Abs | Arm | Chest | Leg | Glutes | Shoulder & Back | Calisthenics)
 * with 3 stacked progressive cards (Beginner ⚡, Intermediate ⚡⚡, Advanced ⚡⚡⚡)
 * strictly obeying active Gym vs Home environment and delivering 8-10 distinct exercises per card!
 */
@Composable
fun BodyFocusTierSection(
    selectedTab: BodyFocusTierTab,
    onSelectTab: (BodyFocusTierTab) -> Unit,
    environment: TrainingEnvironment,
    sex: BiologicalSex,
    isOverweightOrObese: Boolean,
    permanentSwaps: Map<String, String>,
    onStartWorkout: (QuickStrikeWorkout) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabScroll = rememberScrollState()
    val visibleTabs = remember(environment) {
        BodyFocusTierTab.tabsForEnvironment(environment)
    }
    val effectiveTab = if (selectedTab in visibleTabs) selectedTab else visibleTabs.first()
    val tierCards = remember(effectiveTab, environment, isOverweightOrObese, permanentSwaps) {
        BodyFocusTierCatalog.buildTieredPacksForTab(
            tab = effectiveTab,
            environment = environment,
            isOverweightOrObese = isOverweightOrObese,
            permanentSwaps = permanentSwaps
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("section_body_focus_tiers"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Body Focus",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = HomeInk
            )
            Text(
                text = if (environment == TrainingEnvironment.GYM) "Gym Mode" else "Home • No Gear",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = HomeSlate
            )
        }

        // Horizontal Muscle Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(tabScroll),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visibleTabs.forEach { tab ->
                val isSelected = tab == effectiveTab
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) HomeInk else PureWhiteCard,
                    border = BorderStroke(1.dp, if (isSelected) HomeInk else CardBorderLight),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("body_focus_tab_${tab.id}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) Color.White else HomeSlate
                        )
                    }
                }
            }
        }

        // 3 Stacked Tier Cards (Beginner ⚡ / Intermediate ⚡⚡ / Advanced ⚡⚡⚡)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tierCards.forEach { card ->
                val coverRes = WorkoutCoverResolver.coverForQuickWorkout(card.workout, sex, environment)
                Surface(
                    onClick = { onStartWorkout(card.workout) },
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = Color(0x0A0F172A))
                        .testTag("body_focus_tier_card_${card.tab.id}_${card.tierName.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FastDrawableImage(
                            resId = coverRes,
                            contentDescription = card.workout.title,
                            alignment = Alignment.TopCenter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = card.workout.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = HomeInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${card.workout.durationMinutes} mins • ${card.workout.exercises.size} Exercises",
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Normal,
                                color = HomeSlate,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                repeat(3) { idx ->
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = if (idx < card.boltCount) HomeInk else Color(0xFFCBD5E1),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = card.tierName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = HomeSlate
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(0xFFE2E8F0), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Open ${card.workout.title}",
                                tint = HomeInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2-Row Quick Filter Chips (Warm-Up, < 10 mins, Beginner, Burn Fat / No Jumping, Advanced, Stretch, Posture & Relief).
 */
@Composable
fun QuickFilterChipsSection(
    onSelectTag: (QuickFilterTag) -> Unit,
    modifier: Modifier = Modifier
) {
    val row1 = remember { QuickFilterTag.entries.filter { it.rowGroup == 1 } }
    val row2 = remember { QuickFilterTag.entries.filter { it.rowGroup == 2 } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("section_quick_filter_chips"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Quick Filters",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = HomeInk
        )
        listOf(row1, row2).forEach { rowTags ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowTags.forEach { tag ->
                    Surface(
                        onClick = { onSelectTag(tag) },
                        shape = RoundedCornerShape(12.dp),
                        color = PureWhiteCard,
                        border = BorderStroke(1.dp, CardBorderLight),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quick_filter_chip_${tag.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = tag.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = HomeInk
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean "Create Your Own" Custom Workout Builder Entry Card.
 */
@Composable
fun CreateCustomWorkoutBannerCard(
    environment: TrainingEnvironment,
    onOpenBuilder: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onOpenBuilder,
        shape = RoundedCornerShape(18.dp),
        color = HomeInk,
        modifier = modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(18.dp), spotColor = Color(0x160F172A))
            .testTag("card_create_custom_workout")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "CUSTOM ROUTINE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFCBD5E1),
                    letterSpacing = 0.4.sp
                )
                Text(
                    text = "Create Your Own Workout",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if (environment == TrainingEnvironment.GYM) {
                        "Pick your favorite gym exercises, set order & train"
                    } else {
                        "Pick zero-equipment home exercises, set order & train"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.White.copy(alpha = 0.16f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create custom workout",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Clean Popular Goals Section (Build Muscle | Burn Fat | Keep Fit).
 */
@Composable
fun PopularGoalsSection(
    selectedGoalTab: PopularGoalTab,
    onSelectGoalTab: (PopularGoalTab) -> Unit,
    environment: TrainingEnvironment,
    sex: BiologicalSex,
    onStartWorkout: (QuickStrikeWorkout) -> Unit,
    onSeeAllWorkouts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val workouts = remember(selectedGoalTab, environment, sex) {
        BodyFocusTierCatalog.workoutsForPopularGoal(selectedGoalTab, environment, sex)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("section_popular_goals"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Popular Goals",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = HomeInk
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSeeAllWorkouts() }
                    .padding(horizontal = 10.dp)
            ) {
                Text(
                    text = "All Workouts >",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeSlate
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PopularGoalTab.entries.forEach { tab ->
                val selected = tab == selectedGoalTab
                Surface(
                    onClick = { onSelectGoalTab(tab) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) HomeInk else PureWhiteCard,
                    border = BorderStroke(1.dp, if (selected) HomeInk else CardBorderLight),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("popular_goal_tab_${tab.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) Color.White else HomeSlate,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            workouts.forEach { workout ->
                val coverRes = WorkoutCoverResolver.coverForQuickWorkout(workout, sex, environment)
                Surface(
                    onClick = { onStartWorkout(workout) },
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .width(220.dp)
                        .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = Color(0x0A0F172A))
                ) {
                    Column {
                        FastDrawableImage(
                            resId = coverRes,
                            contentDescription = workout.title,
                            alignment = Alignment.TopCenter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                        )
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = workout.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = HomeInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${workout.durationMinutes} mins • ${workout.exercises.size} moves",
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Normal,
                                color = HomeSlate,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
        }
    }
}
