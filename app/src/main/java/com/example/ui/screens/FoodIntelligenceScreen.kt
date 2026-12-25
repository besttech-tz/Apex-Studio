package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.EggAlt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RiceBowl
import androidx.compose.material.icons.filled.SetMeal
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.R
import com.example.domain.DailyMealPlateSpec
import com.example.domain.FoodCombinationBlueprint
import com.example.domain.FoodEncyclopediaEntry
import com.example.domain.FoodGuideGroup
import com.example.domain.FoodIntelligenceCatalog
import com.example.domain.IntakeManagementRule
import com.example.domain.MealBlueprintStyle
import com.example.domain.PersonalizedDailyMealPlan
import com.example.system.TacticalAudioHaptics
import com.example.ui.ApexUiState
import com.example.ui.components.FastDrawableImage
import com.example.ui.components.FitnessAtmosphericContainer
import com.example.ui.components.FoodPhotoResolver
import com.example.ui.components.FramedStatCapsule
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.IsApexDarkTheme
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
import kotlin.math.max
import kotlin.math.roundToInt

private val FoodInk: Color get() = TextPrimarySlate
private val FoodHairline: Color get() = CardBorderLight
private val FoodDivider: Color get() = SubtleDivider
private val FoodEmerald = Color(0xFF10B981)
private val FoodEmeraldSoftBg: Color get() = if (IsApexDarkTheme) Color(0xFF0F2B22) else Color(0xFFECFDF5)
private val FoodEmeraldBorder: Color get() = if (IsApexDarkTheme) Color(0xFF1E5A46) else Color(0xFF6EE7B7)
private val FoodCrimsonAlert = Color(0xFFEF4444)
private val FoodCrimsonSoftBg: Color get() = if (IsApexDarkTheme) Color(0xFF2E1418) else Color(0xFFFEF2F2)
private val FoodCrimsonBorder: Color get() = if (IsApexDarkTheme) Color(0xFF6E2931) else Color(0xFFFCA5A5)
private val FoodCalorieBlue: Color get() = if (IsApexDarkTheme) Color(0xFF3B82F6) else Color(0xFF2563EB)

private enum class FoodHubSection(val label: String) {
    ALL_FOODS("Foods"),
    FAT_MASTERY("Fat Balance"),
    COMBINATIONS("Meal Plates")
}

private data class LoggedFoodAction(
    val foodId: String,
    val foodName: String,
    val proteinGrams: Int,
    val caloriesKcal: Int
)

private data class FoodBadgePalette(
    val icon: ImageVector,
    val tint: Color,
    val containerColor: Color,
    val borderColor: Color
)

private fun paletteForFoodGroup(group: FoodGuideGroup, isDark: Boolean): FoodBadgePalette = when (group) {
    FoodGuideGroup.FISH_SEAFOOD -> FoodBadgePalette(
        icon = Icons.Default.SetMeal,
        tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
        containerColor = if (isDark) Color(0xFF0E293B) else Color(0xFFE0F2FE),
        borderColor = if (isDark) Color(0xFF1E4E6E) else Color(0xFFBAE6FD)
    )
    FoodGuideGroup.MEAT_POULTRY -> FoodBadgePalette(
        icon = Icons.Default.Restaurant,
        tint = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
        containerColor = if (isDark) Color(0xFF2E1418) else Color(0xFFFEF2F2),
        borderColor = if (isDark) Color(0xFF6E2931) else Color(0xFFFECACA)
    )
    FoodGuideGroup.EGGS_DAIRY -> FoodBadgePalette(
        icon = Icons.Default.EggAlt,
        tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
        containerColor = if (isDark) Color(0xFF2E2311) else Color(0xFFFFFBEB),
        borderColor = if (isDark) Color(0xFF6B4F1D) else Color(0xFFFDE68A)
    )
    FoodGuideGroup.LEGUMES_PLANT -> FoodBadgePalette(
        icon = Icons.Default.Eco,
        tint = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
        containerColor = if (isDark) Color(0xFF0F2B22) else Color(0xFFECFDF5),
        borderColor = if (isDark) Color(0xFF1E5A46) else Color(0xFFA7F3D0)
    )
    FoodGuideGroup.SMART_CARBS -> FoodBadgePalette(
        icon = Icons.Default.RiceBowl,
        tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
        containerColor = if (isDark) Color(0xFF1C232E) else Color(0xFFF1F5F9),
        borderColor = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    )
    FoodGuideGroup.FIBER_VEGGIES -> FoodBadgePalette(
        icon = Icons.Default.Grass,
        tint = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
        containerColor = if (isDark) Color(0xFF0F291A) else Color(0xFFF0FDF4),
        borderColor = if (isDark) Color(0xFF1E5434) else Color(0xFFBBF7D0)
    )
    FoodGuideGroup.HEALTHY_FATS -> FoodBadgePalette(
        icon = Icons.Default.WaterDrop,
        tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488),
        containerColor = if (isDark) Color(0xFF0E2A2A) else Color(0xFFF0FDFA),
        borderColor = if (isDark) Color(0xFF1B5757) else Color(0xFF99F6E4)
    )
    FoodGuideGroup.SUPPLEMENTS -> FoodBadgePalette(
        icon = Icons.Default.Bolt,
        tint = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
        containerColor = if (isDark) Color(0xFF172540) else Color(0xFFEFF6FF),
        borderColor = if (isDark) Color(0xFF29467A) else Color(0xFFBFDBFE)
    )
    FoodGuideGroup.CAUTION_TRAPS -> FoodBadgePalette(
        icon = Icons.Default.Block,
        tint = if (isDark) Color(0xFFFB7185) else Color(0xFFBE123C),
        containerColor = if (isDark) Color(0xFF2E141B) else Color(0xFFFFF1F2),
        borderColor = if (isDark) Color(0xFF6E2438) else Color(0xFFFECDD3)
    )
    FoodGuideGroup.ALL -> FoodBadgePalette(
        icon = Icons.Default.Restaurant,
        tint = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
        containerColor = if (isDark) Color(0xFF172540) else Color(0xFFEFF6FF),
        borderColor = if (isDark) Color(0xFF29467A) else Color(0xFFBFDBFE)
    )
}

private fun inferFoodGroupFromTitle(text: String): FoodGuideGroup {
    val low = text.lowercase()
    return when {
        "samaki" in low || "fish" in low || "dagaa" in low || "tuna" in low || "tilapia" in low -> FoodGuideGroup.FISH_SEAFOOD
        "yai" in low || "mayai" in low || "egg" in low || "mtindi" in low || "milk" in low || "yogurt" in low -> FoodGuideGroup.EGGS_DAIRY
        "maharage" in low || "dengu" in low || "mbaazi" in low || "bean" in low || "lentil" in low || "soy" in low -> FoodGuideGroup.LEGUMES_PLANT
        "kuku" in low || "chicken" in low || "beef" in low || "nyama" in low || "liver" in low || "maini" in low -> FoodGuideGroup.MEAT_POULTRY
        "avocado" in low || "parachichi" in low || "oil" in low || "fat" in low || "nut" in low || "karanga" in low -> FoodGuideGroup.HEALTHY_FATS
        "trap" in low || "fried" in low || "chipsi" in low || "burger" in low -> FoodGuideGroup.CAUTION_TRAPS
        else -> FoodGuideGroup.MEAT_POULTRY
    }
}

@Composable
private fun FoodCategoryBadge(
    group: FoodGuideGroup,
    contentDescription: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val isDark = IsApexDarkTheme
    val palette = remember(group, isDark) { paletteForFoodGroup(group, isDark) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.containerColor,
        border = BorderStroke(1.dp, palette.borderColor),
        modifier = modifier
            .size(size)
            .testTag("food_category_badge_${group.id}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = palette.icon,
                contentDescription = contentDescription,
                tint = palette.tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * CLEAN EDITORIAL NUTRITION & FOOD GUIDE
 * Real-world & East African staples, dual Protein + Calorie logging, instant haptic + Undo feedback,
 * animated intake progress bars, and direct over-intake coach warnings.
 */
@Composable
fun FoodIntelligenceScreen(
    uiState: ApexUiState,
    onAddFoodItemProtein: (String, Int) -> Unit = { _, _ -> },
    onLogFoodEntry: ((foodId: String, foodName: String, proteinGrams: Int, caloriesKcal: Int) -> Unit)? = null,
    onUndoFoodEntry: ((foodId: String, proteinGrams: Int, caloriesKcal: Int) -> Unit)? = null,
    onAddWaterMl: (Int) -> Unit = {},
    onResetWater: () -> Unit = {},
    onResetDailyNutrition: () -> Unit = {},
    onSaveCustomGoToMeal: (String, Int, Int, String) -> Unit = { _, _, _, _ -> },
    onDeleteGoToMeal: (String) -> Unit = {},
    onLogSavedGoToMeal: (com.example.domain.SavedGoToMeal) -> Unit = {},
    onLogProteinGapSuggestion: (com.example.domain.ProteinGapSuggestion) -> Unit = {},
    onOpenProPaywallForFeature: (com.example.domain.ApexProFeatureGate) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    val report = uiState.gapReport
    val profile = uiState.profile

    var activeSection by rememberSaveable { mutableStateOf(FoodHubSection.ALL_FOODS) }
    var selectedGroup by rememberSaveable { mutableStateOf(FoodGuideGroup.ALL) }
    val defaultMealStyle = if (profile.appLanguageCode.equals("sw", ignoreCase = true)) {
        MealBlueprintStyle.EAST_AFRICA_LOCAL
    } else {
        MealBlueprintStyle.STANDARD_GYM
    }
    var selectedBlueprintStyle by rememberSaveable(profile.appLanguageCode) {
        mutableStateOf(defaultMealStyle)
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFatScenarioIndex by rememberSaveable { mutableIntStateOf(0) }

    // Fallback local state used only when mounted standalone in tests without ViewModel callbacks
    var standaloneProteinDelta by remember { mutableIntStateOf(0) }
    var standaloneCaloriesDelta by remember { mutableIntStateOf(0) }
    val standaloneCounts = remember { mutableStateMapOf<String, Int>() }
    val undoStack = remember { mutableStateListOf<LoggedFoodAction>() }

    val dailyKcal = report.caloricDeficitCeilingKcal.coerceAtLeast(1200)
    val proteinGrams = report.dailyProteinFloorGrams.coerceAtLeast(80)
    val healthyFatFloorGrams = (report.currentWeightKg * 0.85f).roundToInt().coerceIn(48, 95)
    val proteinKcal = proteinGrams * 4
    val fatKcal = healthyFatFloorGrams * 9
    val smartCarbGrams = (max(240, dailyKcal - proteinKcal - fatKcal) / 4f).roundToInt()
    val waterGoalMl = com.example.domain.CalibrationCalculator.dailyWaterTargetMl(uiState.profile.bodyweightKg)

    val effectiveProteinGrams = if (onLogFoodEntry != null) {
        profile.consumedProteinGrams
    } else {
        (profile.consumedProteinGrams + standaloneProteinDelta).coerceAtLeast(0)
    }
    val effectiveCaloriesKcal = if (onLogFoodEntry != null) {
        profile.consumedCaloriesKcal
    } else {
        (profile.consumedCaloriesKcal + standaloneCaloriesDelta).coerceAtLeast(0)
    }
    val effectiveItemCounts: Map<String, Int> = if (onLogFoodEntry != null) {
        profile.loggedFoodItemCountsToday
    } else {
        buildMap {
            putAll(profile.loggedFoodItemCountsToday)
            standaloneCounts.forEach { (id, delta) ->
                val merged = ((this[id] ?: 0) + delta).coerceAtLeast(0)
                if (merged > 0) put(id, merged) else remove(id)
            }
        }
    }

    val isProteinFloorHit = effectiveProteinGrams >= proteinGrams
    val isProteinWellAbove = effectiveProteinGrams > (proteinGrams * 1.35f).roundToInt()
    val caloriesOverLimitBy = (effectiveCaloriesKcal - dailyKcal).coerceAtLeast(0)
    val isCaloriesExceeded = caloriesOverLimitBy > 0

    val targetProteinProgress = (effectiveProteinGrams.toFloat() / proteinGrams.toFloat()).coerceIn(0f, 1f)
    val targetCalorieProgress = (effectiveCaloriesKcal.toFloat() / dailyKcal.toFloat()).coerceIn(0f, 1f)

    val animatedProteinProgress by animateFloatAsState(
        targetValue = targetProteinProgress,
        animationSpec = tween(durationMillis = 150, easing = LinearOutSlowInEasing),
        label = "proteinProgress"
    )
    val animatedCalorieProgress by animateFloatAsState(
        targetValue = targetCalorieProgress,
        animationSpec = tween(durationMillis = 150, easing = LinearOutSlowInEasing),
        label = "calorieProgress"
    )

    fun handleLogFoodAction(foodId: String, foodName: String, itemProtein: Int, itemCalories: Int) {
        if (itemProtein <= 0 && itemCalories <= 0) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        TacticalAudioHaptics.triggerClickPulse(context)
        if (onLogFoodEntry != null) {
            onLogFoodEntry(foodId, foodName, itemProtein, itemCalories)
        } else {
            standaloneProteinDelta += itemProtein
            standaloneCaloriesDelta += itemCalories
            standaloneCounts[foodId] = (standaloneCounts[foodId] ?: 0) + 1
            if (itemProtein > 0) {
                onAddFoodItemProtein(foodName, itemProtein)
            }
        }
        undoStack.add(
            LoggedFoodAction(
                foodId = foodId,
                foodName = foodName,
                proteinGrams = itemProtein,
                caloriesKcal = itemCalories
            )
        )
        if (undoStack.size > 15) {
            undoStack.removeAt(0)
        }
    }

    fun handleUndoLastAction() {
        val lastAction = undoStack.removeLastOrNull() ?: return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        TacticalAudioHaptics.triggerClickPulse(context)
        if (onUndoFoodEntry != null) {
            onUndoFoodEntry(lastAction.foodId, lastAction.proteinGrams, lastAction.caloriesKcal)
        } else {
            standaloneProteinDelta = (standaloneProteinDelta - lastAction.proteinGrams)
                .coerceAtLeast(-profile.consumedProteinGrams)
            standaloneCaloriesDelta = (standaloneCaloriesDelta - lastAction.caloriesKcal)
                .coerceAtLeast(-profile.consumedCaloriesKcal)
            val prevDelta = standaloneCounts[lastAction.foodId] ?: 0
            standaloneCounts[lastAction.foodId] = prevDelta - 1
        }
    }

    val activeUndoAction = undoStack.lastOrNull()

    FitnessAtmosphericContainer(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(scrollState)
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = 16.dp,
                        bottom = if (activeUndoAction != null) 96.dp else 20.dp
                    )
                    .testTag("screen_food_intelligence"),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Clean Borderless Editorial Food Header & Macro Gauge Strip (Zero Box-in-Box Clutter)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_personal_macro_balance"),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "DAILY NUTRITION",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = TextSecondarySlate
                            )
                            Text(
                                text = "Food",
                                fontFamily = OutfitDisplayFamily,
                                fontSize = 28.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = FoodInk
                            )
                        }
                        Text(
                            text = "Target $dailyKcal kcal",
                            fontFamily = JetBrainsMonoFamily,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondarySlate,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    // Clean Side-by-Side Protein & Calorie Fuel Gauges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Protein Gauge
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "PROTEIN",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = TextSecondarySlate
                                )
                                Text(
                                    text = "${effectiveProteinGrams}g / ${proteinGrams}g",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isProteinFloorHit) FoodEmerald else FoodInk,
                                    modifier = Modifier.testTag("txt_food_protein_progress")
                                )
                            }
                            LinearProgressIndicator(
                                progress = { animatedProteinProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .testTag("bar_food_protein_progress"),
                                color = if (isProteinFloorHit) FoodEmerald else PrimaryActionBlue,
                                trackColor = NeutralToggleTrack,
                                strokeCap = StrokeCap.Round
                            )
                        }

                        // Calorie Gauge
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CALORIES",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = if (isCaloriesExceeded) FoodCrimsonAlert else TextSecondarySlate
                                )
                                Text(
                                    text = "$effectiveCaloriesKcal / $dailyKcal",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCaloriesExceeded) FoodCrimsonAlert else FoodInk,
                                    modifier = Modifier.testTag("txt_food_calorie_progress")
                                )
                            }
                            LinearProgressIndicator(
                                progress = { animatedCalorieProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .testTag("bar_food_calorie_progress"),
                                color = if (isCaloriesExceeded) FoodCrimsonAlert else FoodCalorieBlue,
                                trackColor = NeutralToggleTrack,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }

                        if (isProteinFloorHit) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = FoodEmeraldSoftBg,
                                    border = BorderStroke(1.dp, FoodEmeraldBorder),
                                    modifier = Modifier.testTag("badge_protein_floor_hit")
                                ) {
                                    Text(
                                        text = "Protein Goal Hit",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FoodEmerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (isProteinWellAbove) {
                                    Text(
                                        text = "Well above target — stay hydrated.",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = FoodEmerald,
                                        modifier = Modifier.testTag("note_protein_well_above_target")
                                    )
                                }
                            }
                        }

                        if (isCaloriesExceeded) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = FoodCrimsonSoftBg,
                                border = BorderStroke(1.dp, FoodCrimsonBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("card_calorie_over_limit_warning")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Calorie limit warning",
                                        tint = FoodCrimsonAlert,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Over daily limit by +$caloriesOverLimitBy kcal — keep dinner light to protect your timeline.",
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FoodCrimsonAlert
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = FoodHairline)
                    }

                // 3. Clean Framed 3-Tab Segmented Bar (Placed immediately after Targets for instant calm scannability)
                val isProNutritionUnlocked = com.example.domain.ApexMonetizationEngine.isFeatureUnlocked(
                    com.example.domain.ApexProFeatureGate.STREAK_FREEZE_AND_MEALS,
                    profile.apexPlanTier
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeutralToggleTrack,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FoodHubSection.entries.forEach { section ->
                            val isSelected = activeSection == section
                            Surface(
                                onClick = {
                                    if (activeSection != section) {
                                        activeSection = section
                                        undoStack.clear()
                                    }
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) PureWhiteCard else Color.Transparent,
                                shadowElevation = if (isSelected) 1.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("tab_food_${section.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = section.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) FoodInk else TextSecondarySlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                when (activeSection) {
                    FoodHubSection.ALL_FOODS -> {
                        AllFoodsEncyclopediaSection(
                            selectedGroup = selectedGroup,
                            onSelectGroup = { selectedGroup = it },
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            loggedItemCounts = effectiveItemCounts,
                            onLogFoodItem = { entry, scaledProtein, scaledKcal, multLabel ->
                                handleLogFoodAction(
                                    foodId = entry.id,
                                    foodName = if (multLabel == "1×") entry.name else "${entry.name} ($multLabel)",
                                    itemProtein = scaledProtein,
                                    itemCalories = scaledKcal
                                )
                            }
                        )
                    }

                    FoodHubSection.FAT_MASTERY -> {
                        DietaryFatMasteryAndSimulatorSection(
                            healthyFatFloorGrams = healthyFatFloorGrams,
                            proteinFloorGrams = proteinGrams,
                            smartCarbBudgetGrams = smartCarbGrams,
                            selectedScenarioIndex = selectedFatScenarioIndex,
                            onSelectScenario = { selectedFatScenarioIndex = it }
                        )
                    }

                    FoodHubSection.COMBINATIONS -> {
                        val personalizedPlan = remember(proteinGrams, dailyKcal, selectedBlueprintStyle) {
                            FoodIntelligenceCatalog.buildPersonalizedDailyPlan(
                                targetProteinGrams = proteinGrams,
                                targetCaloriesKcal = dailyKcal,
                                style = selectedBlueprintStyle
                            )
                        }
                        FoodCombinationsSection(
                            selectedStyle = selectedBlueprintStyle,
                            onSelectStyle = { selectedBlueprintStyle = it },
                            personalizedPlan = personalizedPlan,
                            isProUnlocked = isProNutritionUnlocked,
                            onUnlockPro = {
                                onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.STREAK_FREEZE_AND_MEALS)
                            },
                            loggedItemCounts = effectiveItemCounts,
                            onLogMealPlate = { plate, scaledProtein, scaledKcal, multLabel ->
                                handleLogFoodAction(
                                    foodId = plate.id,
                                    foodName = if (multLabel == "1×") plate.title else "${plate.title} ($multLabel)",
                                    itemProtein = scaledProtein,
                                    itemCalories = scaledKcal
                                )
                            }
                        )
                    }
                }

                // 4. Saved Go-To Meals (cleanly placed below the visual Food & Meal Studio)
                com.example.ui.components.SavedGoToMealsCard(
                    savedMeals = profile.savedGoToMeals,
                    onLogSavedMeal = { meal ->
                        onLogSavedGoToMeal(meal)
                    },
                    onSaveCustomMeal = onSaveCustomGoToMeal,
                    onDeleteMeal = onDeleteGoToMeal,
                    isProUnlocked = isProNutritionUnlocked,
                    onUnlockPro = {
                        onOpenProPaywallForFeature(com.example.domain.ApexProFeatureGate.STREAK_FREEZE_AND_MEALS)
                    }
                )

                // 5. Clean Collapsible Quick Tools (Protein Rescue & Local Budget Staples)
                var quickToolsExpanded by rememberSaveable { mutableStateOf(false) }
                val remainingProteinG = (proteinGrams - effectiveProteinGrams).coerceAtLeast(0)
                val remainingKcal = (dailyKcal - effectiveCaloriesKcal).coerceAtLeast(0)
                var preferLocalGapMode by rememberSaveable(profile.appLanguageCode) {
                    mutableStateOf(true)
                }
                val proteinGapSuggestions = remember(remainingProteinG, remainingKcal, preferLocalGapMode) {
                    com.example.domain.Sprint3IntelligenceEngine.buildProteinGapSuggestions(
                        remainingProteinG = remainingProteinG,
                        remainingKcal = remainingKcal,
                        preferLocalBudget = preferLocalGapMode
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, FoodHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_food_quick_tools_toggle")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .clickable { quickToolsExpanded = !quickToolsExpanded }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Quick Protein Rescue & Local Staples",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FoodInk
                                )
                                Text(
                                    text = if (remainingProteinG > 0) {
                                        "${remainingProteinG}g protein left today • Tap for 1-tap rescue picks"
                                    } else {
                                        "Protein target hit • Tap for budget whole-food staples"
                                    },
                                    fontSize = 12.sp,
                                    color = TextSecondarySlate
                                )
                            }
                            Icon(
                                imageVector = if (quickToolsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (quickToolsExpanded) "Collapse tools" else "Expand tools",
                                tint = TextSecondarySlate,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        AnimatedVisibility(visible = quickToolsExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HorizontalDivider(color = FoodDivider)
                                com.example.ui.components.ProteinGapHelperCard(
                                    remainingProteinG = remainingProteinG,
                                    suggestions = proteinGapSuggestions,
                                    preferLocalBudget = preferLocalGapMode,
                                    onToggleLocalBudget = { preferLocalGapMode = it },
                                    onLogSuggestion = { suggestion ->
                                        onLogProteinGapSuggestion(suggestion)
                                        handleLogFoodAction(
                                            foodId = suggestion.id,
                                            foodName = suggestion.title,
                                            itemProtein = 0,
                                            itemCalories = 0
                                        )
                                    }
                                )
                                com.example.ui.components.EastAfricanBudgetQuickPackCard(
                                    foods = FoodIntelligenceCatalog.EAST_AFRICAN_BUDGET_QUICK_PACK,
                                    onQuickLogFood = { food ->
                                        handleLogFoodAction(
                                            foodId = food.id,
                                            foodName = food.name,
                                            itemProtein = food.proteinGrams,
                                            itemCalories = food.caloriesKcal
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Pinned Floating Confirmation Snackbar + 1-Tap UNDO Action
            if (activeUndoAction != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FoodInk,
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("banner_food_logged_undo")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Added ${activeUndoAction.foodName} (+${activeUndoAction.proteinGrams}g P • +${activeUndoAction.caloriesKcal} kcal)",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            onClick = { handleUndoLastAction() },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                                .testTag("btn_undo_food_log")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "UNDO",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFBBF24),
                                    letterSpacing = 0.5.sp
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
private fun CleanMacroColumn(
    label: String,
    gramsText: String,
    subText: String,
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
            text = gramsText,
            fontFamily = JetBrainsMonoFamily,
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = FoodInk
        )
        Text(
            text = subText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = TextSecondarySlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AllFoodsEncyclopediaSection(
    selectedGroup: FoodGuideGroup,
    onSelectGroup: (FoodGuideGroup) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    loggedItemCounts: Map<String, Int>,
    onLogFoodItem: (FoodEncyclopediaEntry, Int, Int, String) -> Unit
) {
    val chipScroll = rememberScrollState()
    var expandedCardId by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredEntries = remember(selectedGroup, searchQuery) {
        FoodIntelligenceCatalog.FOOD_ENCYCLOPEDIA.filter { entry ->
            val groupMatch = selectedGroup == FoodGuideGroup.ALL || entry.group == selectedGroup
            val queryMatch = searchQuery.isBlank() ||
                entry.name.contains(searchQuery, ignoreCase = true) ||
                entry.servingLabel.contains(searchQuery, ignoreCase = true) ||
                entry.biologicalBenefit.contains(searchQuery, ignoreCase = true) ||
                entry.bestFoodCombination.contains(searchQuery, ignoreCase = true)
            groupMatch && queryMatch
        }
    }

    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = {
            Text(
                text = "Search samaki, dagaa, kuku, mayai, maharage, ugali...",
                fontSize = 13.sp,
                color = TextSecondarySlate
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FoodInk,
            unfocusedBorderColor = CardBorderLight,
            focusedContainerColor = PureWhiteCard,
            unfocusedContainerColor = PureWhiteCard
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("input_food_search")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(chipScroll),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FoodGuideGroup.entries.forEach { group ->
            val active = selectedGroup == group
            Surface(
                onClick = { onSelectGroup(group) },
                shape = RoundedCornerShape(999.dp),
                color = if (active) FoodInk else PureWhiteCard,
                border = if (active) null else BorderStroke(1.dp, FoodHairline),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("chip_food_group_${group.id}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = group.label,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) OnInvertedInk else TextSecondarySlate
                    )
                }
            }
        }
    }

    // Airy Individual Visual Food Magazine Cards (no giant monolithic box)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        filteredEntries.forEach { item ->
            val isExpanded = expandedCardId == item.id
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, FoodHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x12000000))
            ) {
                FoodEncyclopediaRow(
                    entry = item,
                    loggedTodayCount = loggedItemCounts[item.id] ?: 0,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedCardId = if (isExpanded) null else item.id
                    },
                    onLogFoodItem = { scaledP, scaledKcal, multLabel ->
                        onLogFoodItem(item, scaledP, scaledKcal, multLabel)
                    }
                )
            }
        }
    }
}

@Composable
private fun FoodEncyclopediaRow(
    entry: FoodEncyclopediaEntry,
    loggedTodayCount: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onLogFoodItem: (scaledProtein: Int, scaledCalories: Int, multiplierLabel: String) -> Unit
) {
    val isTrap = entry.group == FoodGuideGroup.CAUTION_TRAPS
    val canLogIntake = !isTrap && (entry.proteinGrams > 0 || entry.caloriesKcal > 0)
    var portionMultiplier by rememberSaveable(entry.id) { mutableStateOf(1.0f) }
    var showPrepSheet by rememberSaveable(entry.id) { mutableStateOf(false) }
    val scaled = remember(entry, portionMultiplier) { entry.scalePortion(portionMultiplier) }
    val photoRes = remember(entry.id) { FoodPhotoResolver.photoForFood(entry) }

    if (showPrepSheet) {
        NativeFoodPrepDetailSheet(
            title = entry.name,
            subtitleBadge = entry.group.label.uppercase(),
            photoRes = photoRes,
            isTrap = isTrap,
            baseQuantityLabel = entry.servingLabel,
            portionMultiplier = portionMultiplier,
            onChangeMultiplier = { portionMultiplier = it },
            scaledQuantityLabel = scaled.quantityLabel,
            scaledProteinGrams = scaled.proteinGrams,
            scaledCarbsGrams = scaled.carbsGrams,
            scaledFatGrams = scaled.fatGrams,
            scaledCaloriesKcal = scaled.caloriesKcal,
            scaledIngredientLines = listOf("${scaled.quantityLabel} — ${entry.name}"),
            whyItWorks = entry.biologicalBenefit,
            prepGuide = entry.howToEatAndPrepare,
            pairingNote = entry.bestFoodCombination,
            canLog = canLogIntake,
            onLogScaled = {
                onLogFoodItem(scaled.proteinGrams, scaled.caloriesKcal, scaled.multiplierLabel)
                showPrepSheet = false
            },
            onDismiss = { showPrepSheet = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleExpand() }
            .padding(14.dp)
            .testTag("card_food_${entry.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Lush Studio Food Photography Thumbnail with floating protein badge
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(88.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(InnerFrameSurface)
            ) {
                FastDrawableImage(
                    resId = photoRes,
                    contentDescription = entry.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isTrap) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x997F1D1D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "TRAP",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    }
                } else if (scaled.proteinGrams > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "${scaled.proteinGrams}g P",
                            fontFamily = JetBrainsMonoFamily,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = FoodInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (loggedTodayCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = FoodEmeraldSoftBg,
                            border = BorderStroke(1.dp, FoodEmeraldBorder),
                            modifier = Modifier.testTag("chip_food_count_${entry.id}")
                        ) {
                            Text(
                                text = "×$loggedTodayCount today",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = FoodEmerald,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = scaled.quantityLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (portionMultiplier != 1.0f) PrimaryActionBlue else TextSecondarySlate
                )

                Text(
                    text = "${scaled.proteinGrams}g P  •  ${scaled.carbsGrams}g C  •  ${scaled.fatGrams}g F  •  ${scaled.caloriesKcal} kcal",
                    fontFamily = JetBrainsMonoFamily,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FoodInk.copy(alpha = 0.88f)
                )
            }

            if (canLogIntake) {
                Surface(
                    onClick = {
                        onLogFoodItem(scaled.proteinGrams, scaled.caloriesKcal, scaled.multiplierLabel)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (loggedTodayCount > 0) FoodInk else NeutralToggleTrack,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 62.dp, minHeight = 48.dp)
                        .testTag("btn_log_food_${entry.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Log ${entry.name}",
                                tint = if (loggedTodayCount > 0) OnInvertedInk else FoodInk,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (scaled.proteinGrams > 0) "${scaled.proteinGrams}g" else "Log",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (loggedTodayCount > 0) OnInvertedInk else FoodInk
                            )
                        }
                        Text(
                            text = "${scaled.caloriesKcal} kcal",
                            fontFamily = JetBrainsMonoFamily,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (loggedTodayCount > 0) OnInvertedInk.copy(alpha = 0.80f) else TextSecondarySlate
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = TextSecondarySlate,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SoftSurfaceTint, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Interactive Proportional Quantity Scaler
                if (!isTrap) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PROPORTIONAL QUANTITY (${scaled.quantityLabel})",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = TextSecondarySlate
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FoodIntelligenceCatalog.PORTION_MULTIPLIERS.forEach { mult ->
                                val isActive = kotlin.math.abs(portionMultiplier - mult) < 0.01f
                                val multLabel = if (mult % 1f == 0f) "${mult.toInt()}×" else "${mult}×"
                                Surface(
                                    onClick = { portionMultiplier = mult },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isActive) FoodInk else PureWhiteCard,
                                    border = BorderStroke(1.dp, if (isActive) FoodInk else FoodHairline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_scale_food_${entry.id}_${multLabel.replace(".", "_")}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = multLabel,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) OnInvertedInk else FoodInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = entry.biologicalBenefit,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = FoodInk,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${if (isTrap) "Better choice" else "Preparation"}: ${entry.howToEatAndPrepare}",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = TextSecondarySlate
                )
                Text(
                    text = "Pair with: ${entry.bestFoodCombination}",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FoodInk
                )

                // Self-Contained Native In-App Prep & Portion Guide Trigger (Never kicks user out of app)
                Surface(
                    onClick = { showPrepSheet = true },
                    shape = RoundedCornerShape(10.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, FoodHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_food_prep_sheet_${entry.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Open prep and nutrition guide",
                            tint = PrimaryActionBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Prep & Portion Guide",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryActionBlue,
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
private fun DietaryFatMasteryAndSimulatorSection(
    healthyFatFloorGrams: Int,
    proteinFloorGrams: Int,
    smartCarbBudgetGrams: Int,
    selectedScenarioIndex: Int,
    onSelectScenario: (Int) -> Unit
) {
    val scenarios = FoodIntelligenceCatalog.HIGH_FAT_MANAGEMENT_SCENARIOS
    val activeScenario = scenarios[selectedScenarioIndex.coerceIn(0, scenarios.lastIndex)]
    val adjustedCarbTarget = (smartCarbBudgetGrams - activeScenario.carbGramsToTrim).coerceAtLeast(50)

    // 1. Clean Whole-Food Fat Overview Sheet
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, FoodHairline),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FoodCategoryBadge(
                    group = FoodGuideGroup.HEALTHY_FATS,
                    contentDescription = "Avocado, Olive Oil and Nuts",
                    size = 44.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Healthy Fat Floor (${healthyFatFloorGrams}g / day)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = FoodInk
                    )
                    Text(
                        text = "Dietary fat does not cause fat gain on its own—excess total calories do.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = TextSecondarySlate
                    )
                }
            }

            HorizontalDivider(color = FoodDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PRIORITIZE DAILY",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FoodInk,
                        letterSpacing = 0.3.sp
                    )
                    Text(
                        text = "Whole eggs, parachichi, samaki, olive oil & measured karanga.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Normal,
                        color = TextSecondarySlate
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(52.dp)
                        .background(FoodDivider)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "KEEP MINIMAL",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FoodInk,
                        letterSpacing = 0.3.sp
                    )
                    Text(
                        text = "Deep-fried chipsi, mandazi, chapati oil & heavy sauces.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Normal,
                        color = TextSecondarySlate
                    )
                }
            }
        }
    }

    // 2. Clean Same-Day Balance Adjuster
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, FoodHairline),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
            .testTag("card_fat_intake_simulator")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Ate a Richer Meal Today?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = FoodInk
                )
                Text(
                    text = "Select the closest meal to adjust the rest of your day cleanly:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondarySlate
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                scenarios.forEachIndexed { idx, sc ->
                    val selected = idx == selectedScenarioIndex
                    Surface(
                        onClick = { onSelectScenario(idx) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) FoodInk else InnerFrameSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FastDrawableImage(
                                resId = FoodPhotoResolver.photoForFatScenario(sc),
                                contentDescription = sc.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sc.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) OnInvertedInk else FoodInk
                                )
                                Text(
                                    text = sc.exampleFoods,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = if (selected) OnInvertedInk.copy(alpha = 0.80f) else TextSecondarySlate
                                )
                            }
                            Text(
                                text = "+${sc.extraFatGrams}g fat",
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) OnInvertedInk else FoodInk
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftSurfaceTint,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CleanMacroColumn(
                            label = "EXTRA KCAL",
                            gramsText = "+${activeScenario.extraCaloriesKcal}",
                            subText = "${activeScenario.extraFatGrams}g fat",
                            modifier = Modifier.weight(1f)
                        )
                        CleanMacroColumn(
                            label = "TRIM CARBS",
                            gramsText = "-${activeScenario.carbGramsToTrim}g",
                            subText = "${adjustedCarbTarget}g left",
                            modifier = Modifier.weight(1f)
                        )
                        CleanMacroColumn(
                            label = "PROTEIN",
                            gramsText = "${proteinFloorGrams}g",
                            subText = "unchanged",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = FoodDivider)

                    Text(
                        text = activeScenario.immediateActionStep,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Normal,
                        color = FoodInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeScenario.nextMealPrescription,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = FoodInk,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // 3. Clean Unified Intake Principles Sheet
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, FoodHairline),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            FoodIntelligenceCatalog.INTAKE_MANAGEMENT_RULES.forEachIndexed { idx, rule ->
                if (idx > 0) {
                    HorizontalDivider(color = FoodDivider)
                }
                IntakeRuleRow(index = idx + 1, rule = rule)
            }
        }
    }
}

@Composable
private fun IntakeRuleRow(index: Int, rule: IntakeManagementRule) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "$index. ${rule.title}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = FoodInk
        )
        Text(
            text = rule.coreRule,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = FoodInk.copy(alpha = 0.85f)
        )
        Text(
            text = rule.practicalHowTo,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = TextSecondarySlate,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FoodCombinationsSection(
    selectedStyle: MealBlueprintStyle,
    onSelectStyle: (MealBlueprintStyle) -> Unit,
    personalizedPlan: PersonalizedDailyMealPlan,
    isProUnlocked: Boolean,
    onUnlockPro: () -> Unit,
    loggedItemCounts: Map<String, Int>,
    onLogMealPlate: (DailyMealPlateSpec, Int, Int, String) -> Unit
) {
    val activeBlueprints = remember(selectedStyle) {
        FoodIntelligenceCatalog.blueprintsForStyle(selectedStyle)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. High-Value Auto-Scaled Daily Meal Plan & Grocery List Card (Data-Backed Pro Value)
        AutoScaledDailyMealPlanCard(
            plan = personalizedPlan,
            isProUnlocked = isProUnlocked,
            onUnlockPro = onUnlockPro
        )

        // 2. Style Switcher: Everyday Local Plates (East Africa / Budget) vs Standard Gym Plates
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, FoodHairline),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = Color(0x0A0F172A))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Visual Meal Plates",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = FoodInk
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeutralToggleTrack,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MealBlueprintStyle.entries.forEach { style ->
                            val selected = selectedStyle == style
                            Surface(
                                onClick = { onSelectStyle(style) },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) FoodInk else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btn_blueprint_${style.id}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = style.shortLabel,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) OnInvertedInk else TextSecondarySlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = if (selectedStyle == MealBlueprintStyle.EAST_AFRICA_LOCAL) {
                        "Practical East African budget whole-food plates — scale any plate proportionally and open step-by-step recipe links."
                    } else {
                        "Structured high-protein gym meal-prep plates — adjust portion size from 0.5× to 2× to match your daily target."
                    },
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = TextSecondarySlate
                )
            }
        }

        activeBlueprints.forEach { plate ->
            val loggedCount = loggedItemCounts[plate.id] ?: 0
            DailyMealBlueprintCard(
                plate = plate,
                loggedTodayCount = loggedCount,
                onLogPlate = { scaledP, scaledKcal, multLabel ->
                    onLogMealPlate(plate, scaledP, scaledKcal, multLabel)
                }
            )
        }

        Text(
            text = "PROVEN PLATE COMBINATIONS",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondarySlate,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(top = 6.dp, start = 4.dp)
        )

        FoodIntelligenceCatalog.FOOD_COMBINATIONS.forEach { combo ->
            FoodCombinationCard(combo)
        }
    }
}

@Composable
private fun AutoScaledDailyMealPlanCard(
    plan: PersonalizedDailyMealPlan,
    isProUnlocked: Boolean,
    onUnlockPro: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, if (isProUnlocked) FoodEmeraldBorder else FoodHairline),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(18.dp), spotColor = Color(0x100F172A))
            .testTag("card_auto_scaled_meal_plan")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "YOUR AUTO-SCALED DAY",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = if (isProUnlocked) FoodEmerald else TextSecondarySlate
                        )
                        if (!isProUnlocked) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = SoftSurfaceTint,
                                border = BorderStroke(1.dp, FoodHairline)
                            ) {
                                Text(
                                    text = "PRO PLAN",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FoodInk,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${plan.totalProteinGrams}g Protein • ${plan.totalCaloriesKcal} kcal/day",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = FoodInk
                    )
                }
            }

            // Meal 1 is ALWAYS shown scaled for free so users immediately feel the precision!
            val firstMeal = plan.meals.firstOrNull()
            if (firstMeal != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BREAKFAST • SCALED ${firstMeal.scaledMacros.multiplierLabel}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = FoodEmerald
                            )
                            Text(
                                text = "${firstMeal.scaledMacros.proteinGrams}g P • ${firstMeal.scaledMacros.caloriesKcal} kcal",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = FoodInk
                            )
                        }
                        Text(
                            text = firstMeal.scaledIngredients.joinToString(" + "),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = FoodInk,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (isProUnlocked) {
                plan.meals.drop(1).forEach { slot ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "${slot.plate.mealSlotBadge} (${slot.scaledMacros.multiplierLabel})",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondarySlate
                            )
                            Text(
                                text = slot.scaledIngredients.joinToString(" + "),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = FoodInk
                            )
                        }
                        Text(
                            text = "${slot.scaledMacros.proteinGrams}g P",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = FoodEmerald
                        )
                    }
                }

                HorizontalDivider(color = FoodDivider)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = null,
                        tint = FoodInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "WEEKLY GROCERY LIST (EXACT QUANTITIES)",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = FoodInk
                    )
                }
                plan.groceryHighlights.forEach { item ->
                    Text(
                        text = "• $item",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = TextSecondarySlate
                    )
                }
            } else {
                // Calm preview of remaining 3 calibrated meals + grocery list (zero harsh yellow lock wall)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        plan.meals.drop(1).take(3).forEach { slot ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SoftSurfaceTint,
                                border = BorderStroke(1.dp, FoodHairline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = slot.plate.mealSlotBadge.uppercase(),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextSecondarySlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${slot.scaledMacros.proteinGrams}g P",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FoodInk
                                    )
                                    Text(
                                        text = "${slot.scaledMacros.caloriesKcal} kcal",
                                        fontSize = 10.5.sp,
                                        color = TextSecondarySlate,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Includes exact scaled recipes for Lunch, Snack, Dinner + your 7-day shopping list matched to ${plan.targetProteinGrams}g protein.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = TextSecondarySlate
                    )

                    Surface(
                        onClick = onUnlockPro,
                        shape = RoundedCornerShape(12.dp),
                        color = FoodInk,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_food_unlock_auto_meal_plan")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = OnInvertedInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Preview Full 4-Meal Plan  •  7 Days Free",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnInvertedInk
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMealBlueprintCard(
    plate: DailyMealPlateSpec,
    loggedTodayCount: Int,
    onLogPlate: (scaledProtein: Int, scaledCalories: Int, multiplierLabel: String) -> Unit
) {
    val context = LocalContext.current
    var portionMultiplier by rememberSaveable(plate.id) { mutableStateOf(1.0f) }
    val scaled = remember(plate, portionMultiplier) { plate.scalePortion(portionMultiplier) }
    val scaledIngredients = remember(plate, portionMultiplier) { plate.scaledIngredientLines(portionMultiplier) }
    val photoRes = remember(plate.id) { FoodPhotoResolver.photoForMealPlate(plate) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, FoodHairline),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
            .testTag("card_blueprint_${plate.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Editorial Meal Plate Photograph Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                FastDrawableImage(
                    resId = photoRes,
                    contentDescription = plate.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x22000000),
                                    Color(0xAA0B0E14)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xCC0B0E14)
                    ) {
                        Text(
                            text = plate.mealSlotBadge,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.4.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (loggedTodayCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = FoodEmerald
                        ) {
                            Text(
                                text = "×$loggedTodayCount LOGGED",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = plate.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "${scaled.proteinGrams}g Protein  •  ${scaled.caloriesKcal} kcal  •  ${scaled.quantityLabel}",
                        fontFamily = JetBrainsMonoFamily,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF6EE7B7)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Proportional Quantity Scaler + 1-Tap Log
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FoodIntelligenceCatalog.PORTION_MULTIPLIERS.forEach { mult ->
                        val isActive = kotlin.math.abs(portionMultiplier - mult) < 0.01f
                        val multLabel = if (mult % 1f == 0f) "${mult.toInt()}×" else "${mult}×"
                        Surface(
                            onClick = { portionMultiplier = mult },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActive) FoodInk else InnerFrameSurface,
                            border = BorderStroke(1.dp, if (isActive) FoodInk else InnerFrameBorder),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_scale_plate_${plate.id}_${multLabel.replace(".", "_")}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = multLabel,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) OnInvertedInk else FoodInk
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            onLogPlate(scaled.proteinGrams, scaled.caloriesKcal, scaled.multiplierLabel)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = PrimaryActionBlue,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 84.dp, minHeight = 48.dp)
                            .testTag("btn_log_plate_${plate.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Log ${plate.title}",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Log",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Exact Proportional Ingredient Breakdown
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
                            text = "PORTION BREAKDOWN (${scaled.multiplierLabel})",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = TextSecondarySlate
                        )
                        scaledIngredients.forEach { ingredient ->
                            Text(
                                text = "• $ingredient",
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = FoodInk
                            )
                        }
                    }
                }

                Text(
                    text = plate.coachNote,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = TextSecondarySlate
                )

                // Self-Contained Native In-App Meal Prep & Macro Breakdown Sheet
                var showPlatePrepSheet by rememberSaveable(plate.id) { mutableStateOf(false) }
                if (showPlatePrepSheet) {
                    NativeFoodPrepDetailSheet(
                        title = plate.title,
                        subtitleBadge = plate.mealSlotBadge,
                        photoRes = photoRes,
                        isTrap = false,
                        baseQuantityLabel = scaled.quantityLabel,
                        portionMultiplier = portionMultiplier,
                        onChangeMultiplier = { portionMultiplier = it },
                        scaledQuantityLabel = scaled.quantityLabel,
                        scaledProteinGrams = scaled.proteinGrams,
                        scaledCarbsGrams = scaled.carbsGrams,
                        scaledFatGrams = scaled.fatGrams,
                        scaledCaloriesKcal = scaled.caloriesKcal,
                        scaledIngredientLines = scaledIngredients,
                        whyItWorks = plate.coachNote,
                        prepGuide = "Prepare protein source grilled, boiled, or lightly pan-seared with minimal oil. Measure carb & vegetable sides proportionally (${scaled.multiplierLabel}) to lock in exact daily calories.",
                        pairingNote = "Pair with 500ml water and leafy greens for steady energy and satiety.",
                        canLog = true,
                        onLogScaled = {
                            onLogPlate(scaled.proteinGrams, scaled.caloriesKcal, scaled.multiplierLabel)
                            showPlatePrepSheet = false
                        },
                        onDismiss = { showPlatePrepSheet = false }
                    )
                }

                Surface(
                    onClick = { showPlatePrepSheet = true },
                    shape = RoundedCornerShape(10.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_plate_prep_sheet_${plate.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Open meal prep guide",
                            tint = PrimaryActionBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Step-by-Step Prep & Macros",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryActionBlue,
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
private fun FoodCombinationCard(combo: FoodCombinationBlueprint) {
    val photoRes = remember(combo.id) { FoodPhotoResolver.photoForCombination(combo) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, if (combo.isWarningCombo) FoodCrimsonBorder else FoodHairline),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = Color(0x0A0F172A))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
            ) {
                FastDrawableImage(
                    resId = photoRes,
                    contentDescription = combo.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    if (combo.isWarningCombo) Color(0x667F1D1D) else Color(0x22000000),
                                    Color(0xBB0B0E14)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = combo.timingBadge,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (combo.isWarningCombo) Color(0xFFFCA5A5) else Color(0xFF93C5FD),
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = combo.title,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = combo.examplePlate,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FoodInk
                )
                Text(
                    text = combo.whyItWorksBiologically,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = TextSecondarySlate
                )
            }
        }
    }
}

/**
 * Self-contained native In-App Meal Prep, Proportional Scaler & Macro Breakdown Modal Sheet.
 * Replaces cheap external browser links so users get instant, offline-ready prep clarity inside Apex.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NativeFoodPrepDetailSheet(
    title: String,
    subtitleBadge: String,
    photoRes: Int,
    isTrap: Boolean,
    baseQuantityLabel: String,
    portionMultiplier: Float,
    onChangeMultiplier: (Float) -> Unit,
    scaledQuantityLabel: String,
    scaledProteinGrams: Int,
    scaledCarbsGrams: Int,
    scaledFatGrams: Int,
    scaledCaloriesKcal: Int,
    scaledIngredientLines: List<String>,
    whyItWorks: String,
    prepGuide: String,
    pairingNote: String,
    canLog: Boolean,
    onLogScaled: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhiteCard,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("sheet_food_prep_detail")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Studio Food Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                FastDrawableImage(
                    resId = photoRes,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x33000000), Color(0xCC0B0E14))
                            )
                        )
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .testTag("btn_close_food_prep_sheet")
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xAA0B0E14),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close prep guide",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = subtitleBadge,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF93C5FD),
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = title,
                        fontFamily = OutfitDisplayFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // Proportional Quantity Controls
            if (!isTrap) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PORTION SCALE",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = TextSecondarySlate
                        )
                        Text(
                            text = scaledQuantityLabel,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryActionBlue
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FoodIntelligenceCatalog.PORTION_MULTIPLIERS.forEach { mult ->
                            val active = kotlin.math.abs(portionMultiplier - mult) < 0.01f
                            val label = if (mult % 1f == 0f) "${mult.toInt()}×" else "${mult}×"
                            Surface(
                                onClick = { onChangeMultiplier(mult) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) FoodInk else SoftSurfaceTint,
                                border = BorderStroke(1.dp, if (active) FoodInk else FoodHairline),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) OnInvertedInk else FoodInk
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4-Metric Macro Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftSurfaceTint,
                border = BorderStroke(1.dp, FoodHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CleanMacroColumn("PROTEIN", "${scaledProteinGrams}g", "muscle", Modifier.weight(1f))
                    CleanMacroColumn("CARBS", "${scaledCarbsGrams}g", "energy", Modifier.weight(1f))
                    CleanMacroColumn("FAT", "${scaledFatGrams}g", "hormones", Modifier.weight(1f))
                    CleanMacroColumn("KCAL", "$scaledCaloriesKcal", "total", Modifier.weight(1f))
                }
            }

            // Ingredients & Quantities
            if (scaledIngredientLines.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "PROPORTIONAL QUANTITIES",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = TextSecondarySlate
                    )
                    scaledIngredientLines.forEach { line ->
                        Text(
                            text = "• $line",
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Medium,
                            color = FoodInk
                        )
                    }
                }
            }

            HorizontalDivider(color = FoodDivider)

            // Prep & Biological Value
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isTrap) "WHY IT STALLS PROGRESS" else "WHY IT WORKS",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = TextSecondarySlate
                    )
                    Text(
                        text = whyItWorks,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = FoodInk
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isTrap) "SMARTER SWAP" else "PREPARATION",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = TextSecondarySlate
                    )
                    Text(
                        text = prepGuide,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = TextSecondarySlate
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "IDEAL PAIRING",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = TextSecondarySlate
                    )
                    Text(
                        text = pairingNote,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FoodInk
                    )
                }
            }

            if (canLog) {
                Button(
                    onClick = onLogScaled,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryActionBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_prep_sheet_log_portion")
                ) {
                    Text(
                        text = "Log $scaledQuantityLabel (+${scaledProteinGrams}g P • $scaledCaloriesKcal kcal)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
