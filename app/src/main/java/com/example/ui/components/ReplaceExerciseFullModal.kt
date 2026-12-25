package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.TrainingEnvironment
import com.example.domain.BodyFocusTierCatalog
import com.example.domain.CustomLibraryMoveItem
import com.example.domain.ExerciseResearchMatrix
import com.example.domain.MuscleGroupKey
import com.example.domain.ResearchedMove
import com.example.ui.screens.ExerciseFallbackVariant
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessLight
import com.example.ui.theme.HazardCrimsonDim
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.TabularNumbersStyle
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber
import com.example.ui.theme.TimerAmberLight

private val ReplaceTitleDark: Color get() = TextPrimarySlate

/**
 * Pure, unit-testable helper that powers the A..Z directory inside "Replace it with...":
 * - Strictly respects active Gym vs. Home environment.
 * - Strictly excludes all other exercises already in today's workout/challenge (B, C, D, E)
 *   AND excludes the current exercise and items already in the Recommended section.
 * - Filters by muscle group chips + live search query, sorted alphabetically A..Z.
 */
object ReplaceExerciseDirectoryHelper {

    fun inferInitialMuscleFilter(targetMuscleLabel: String): MuscleGroupKey? {
        val lower = targetMuscleLabel.lowercase()
        return when {
            "chest" in lower || "pec" in lower || "push" in lower -> MuscleGroupKey.CHEST
            "back" in lower || "lat" in lower || "row" in lower || "pull" in lower -> MuscleGroupKey.BACK
            "shoulder" in lower || "delt" in lower -> MuscleGroupKey.SHOULDERS
            "bicep" in lower || "tricep" in lower || "arm" in lower || "forearm" in lower -> MuscleGroupKey.ARMS
            "glute" in lower || "hip" in lower || "booty" in lower -> MuscleGroupKey.GLUTES
            "quad" in lower || "hamstring" in lower || "calf" in lower || "leg" in lower || "thigh" in lower -> MuscleGroupKey.LEGS
            "ab" in lower || "core" in lower || "oblique" in lower || "waist" in lower -> MuscleGroupKey.ABS_CORE
            "stamina" in lower || "endurance" in lower || "conditioning" in lower -> MuscleGroupKey.ATHLETIC_STAMINA
            else -> null
        }
    }

    fun shortFilterLabel(group: MuscleGroupKey): String = when (group) {
        MuscleGroupKey.CHEST -> "Chest"
        MuscleGroupKey.BACK -> "Back"
        MuscleGroupKey.SHOULDERS -> "Shoulders"
        MuscleGroupKey.ARMS -> "Arms"
        MuscleGroupKey.LEGS -> "Legs"
        MuscleGroupKey.GLUTES -> "Glutes"
        MuscleGroupKey.ABS_CORE -> "Abs & Core"
        MuscleGroupKey.CALISTHENICS -> "Calisthenics"
        MuscleGroupKey.FAT_BURN -> "Cardio & Burn"
        MuscleGroupKey.FULL_BODY -> "Full Body"
        MuscleGroupKey.POSTURE_MOBILITY -> "Mobility & Posture"
        MuscleGroupKey.PELVIC_STAMINA -> "Pelvic Control"
        MuscleGroupKey.ATHLETIC_STAMINA -> "Athletic Stamina"
    }

    fun buildFilteredDirectory(
        environment: TrainingEnvironment,
        excludedExerciseNames: Set<String>,
        recommendedNames: Set<String>,
        activeMuscleFilters: Set<MuscleGroupKey>,
        searchQuery: String
    ): List<CustomLibraryMoveItem> {
        val normalizedExcluded = (excludedExerciseNames + recommendedNames)
            .map { ExerciseResearchMatrix.normalizeSwapKey(it) }
            .toSet()

        val q = searchQuery.trim().lowercase()
        val library = BodyFocusTierCatalog.buildCustomWorkoutLibrary(environment)

        return library
            .filter { item ->
                val normName = ExerciseResearchMatrix.normalizeSwapKey(item.move.name)
                if (normName in normalizedExcluded) return@filter false

                val matchesMuscle = activeMuscleFilters.isEmpty() || item.muscleGroup in activeMuscleFilters
                val matchesQuery = q.isBlank() ||
                    item.move.name.lowercase().contains(q) ||
                    item.move.targetMuscle.lowercase().contains(q) ||
                    shortFilterLabel(item.muscleGroup).lowercase().contains(q)
                matchesMuscle && matchesQuery
            }
            .sortedBy { it.move.name.lowercase() }
    }
}

/**
 * Full-Screen "Replace it with..." Exercise Swapper:
 * - Current exercise preview header + PAUSED badge + X close
 * - Filtered (N) pill + removable muscle chips + Clear
 * - Live Search bar
 * - Curated "Recommended" disjoint alternatives tagged Similar / Easier / Harder / Joint-Safe
 * - Full A..Z searchable directory of fresh same-environment exercises (never repeating B, C, D, E!)
 * - Today Only / Always Use This Swap persistence toggle
 */
@Composable
fun ReplaceExerciseFullModal(
    targetMuscleLabel: String,
    environment: TrainingEnvironment,
    variants: List<ExerciseFallbackVariant>,
    selectedIndex: Int,
    activeCustomReplacementName: String? = null,
    excludedExerciseNames: Set<String> = emptySet(),
    isPausedMidWorkout: Boolean = false,
    onSelectIndex: (Int, Boolean) -> Unit,
    onSelectDirectoryReplacement: (ResearchedMove, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var saveAlways by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showFilterDrawer by rememberSaveable { mutableStateOf(false) }

    val initialMuscle = remember(targetMuscleLabel) {
        ReplaceExerciseDirectoryHelper.inferInitialMuscleFilter(targetMuscleLabel)
    }
    var selectedMuscles by remember(targetMuscleLabel) {
        mutableStateOf(if (initialMuscle != null) setOf(initialMuscle) else emptySet())
    }

    val originalOption = variants.firstOrNull()
    val currentDisplayName = activeCustomReplacementName
        ?: variants.getOrNull(selectedIndex)?.name
        ?: originalOption?.name
        ?: "Current Exercise"
    val currentDisplayAnim = variants.getOrNull(selectedIndex)?.animationType
        ?: originalOption?.animationType
        ?: com.example.domain.ExerciseAnimationType.STANDARD_PUSH_UPS

    val recommendedOptions = remember(variants) {
        variants.mapIndexedNotNull { idx, v -> if (idx == 0) null else idx to v }
    }

    val filteredRecommended = remember(recommendedOptions, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) recommendedOptions
        else recommendedOptions.filter { (_, v) ->
            v.name.lowercase().contains(q) ||
                v.primaryMuscle.lowercase().contains(q) ||
                v.swapCategoryBadge.lowercase().contains(q)
        }
    }

    val recommendedNameSet = remember(variants, currentDisplayName) {
        variants.map { it.name }.toSet() + currentDisplayName
    }

    val directoryMoves = remember(environment, excludedExerciseNames, recommendedNameSet, selectedMuscles, searchQuery) {
        ReplaceExerciseDirectoryHelper.buildFilteredDirectory(
            environment = environment,
            excludedExerciseNames = excludedExerciseNames,
            recommendedNames = recommendedNameSet,
            activeMuscleFilters = selectedMuscles,
            searchQuery = searchQuery
        )
    }

    val groupedDirectory = remember(directoryMoves) {
        directoryMoves.groupBy { item ->
            item.move.name.firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() } ?: '#'
        }
    }

    val allFilterMuscles = remember(environment) {
        buildList {
            add(MuscleGroupKey.CHEST)
            add(MuscleGroupKey.BACK)
            add(MuscleGroupKey.SHOULDERS)
            add(MuscleGroupKey.ARMS)
            add(MuscleGroupKey.LEGS)
            add(MuscleGroupKey.GLUTES)
            add(MuscleGroupKey.ABS_CORE)
            if (environment != TrainingEnvironment.GYM) {
                add(MuscleGroupKey.CALISTHENICS)
            }
            add(MuscleGroupKey.FAT_BURN)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = PureWhiteCard,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .testTag("dialog_swap_exercise")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // =====================================================================
                // 1. TOP HEADER: Current Exercise Preview + "Replace it with..." + Close
                // =====================================================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExerciseGifStage(
                        exerciseName = currentDisplayName,
                        animationType = currentDisplayAnim,
                        primaryMuscle = targetMuscleLabel,
                        cornerRadius = 16.dp,
                        innerPadding = 4.dp,
                        modifier = Modifier.size(52.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Current: $currentDisplayName",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .testTag("swap_option_0")
                            )
                            if (isPausedMidWorkout) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = TimerAmberLight
                                ) {
                                    Text(
                                        text = "PAUSED",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TimerAmber,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Replace it with...",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = ReplaceTitleDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_close_swap_sheet")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close replace exercise modal",
                            tint = ReplaceTitleDark
                        )
                    }
                }

                // =====================================================================
                // 2. FILTER BAR: Neutral "Filtered (N)" + Removable Muscle Chips + Clear
                // =====================================================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeFilterCount = selectedMuscles.size
                    val totalMatchingCount = filteredRecommended.size + directoryMoves.size
                    Surface(
                        onClick = { showFilterDrawer = !showFilterDrawer },
                        shape = RoundedCornerShape(999.dp),
                        color = if (activeFilterCount > 0 || showFilterDrawer) ReplaceTitleDark else NeutralToggleTrack,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_replace_filter_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filter muscles",
                                tint = if (activeFilterCount > 0 || showFilterDrawer) OnInvertedInk else ReplaceTitleDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (activeFilterCount > 0) "Filtered ($totalMatchingCount)" else "Filter ($totalMatchingCount)",
                                fontSize = 12.sp,
                                fontWeight = if (activeFilterCount > 0 || showFilterDrawer) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (activeFilterCount > 0 || showFilterDrawer) OnInvertedInk else ReplaceTitleDark
                            )
                        }
                    }

                    // Active Environment pill (strict Gym vs Home indicator)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SoftSurfaceTint,
                        border = BorderStroke(1.dp, CardBorderLight),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (environment == TrainingEnvironment.GYM) "Gym Only" else "Home No-Equip",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondarySlate,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // Removable Muscle Filter Chips
                    selectedMuscles.forEach { muscle ->
                        Surface(
                            onClick = { selectedMuscles = selectedMuscles - muscle },
                            shape = RoundedCornerShape(999.dp),
                            color = NeutralToggleTrack,
                            border = BorderStroke(1.dp, CardBorderLight),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = ReplaceExerciseDirectoryHelper.shortFilterLabel(muscle),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ReplaceTitleDark
                                )
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove filter",
                                    tint = ReplaceTitleDark,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    if (selectedMuscles.isNotEmpty() || searchQuery.isNotBlank()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    selectedMuscles = emptySet()
                                    searchQuery = ""
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("btn_clear_replace_filters")
                        ) {
                            Text(
                                text = "Clear",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ReplaceTitleDark
                            )
                        }
                    }
                }

                // Expandable Muscle Chip Picker when "Filtered (N)" is tapped
                if (showFilterDrawer) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allFilterMuscles.forEach { group ->
                            val isOn = group in selectedMuscles
                            Surface(
                                onClick = {
                                    selectedMuscles = if (isOn) selectedMuscles - group else selectedMuscles + group
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isOn) ReplaceTitleDark else NeutralToggleTrack,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = ReplaceExerciseDirectoryHelper.shortFilterLabel(group),
                                        fontSize = 12.sp,
                                        fontWeight = if (isOn) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isOn) OnInvertedInk else ReplaceTitleDark
                                    )
                                }
                            }
                        }
                    }
                }

                // =====================================================================
                // 3. SEARCH EXERCISES INPUT
                // =====================================================================
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search exercises...",
                            fontSize = 14.sp,
                            color = TextSecondarySlate
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = TextSecondarySlate,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = TextSecondarySlate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ReplaceTitleDark,
                        unfocusedBorderColor = CardBorderLight,
                        focusedContainerColor = InnerFrameSurface,
                        unfocusedContainerColor = InnerFrameSurface,
                        focusedTextColor = ReplaceTitleDark,
                        unfocusedTextColor = ReplaceTitleDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("input_replace_search")
                )

                // Restore original button when currently swapped away
                if ((selectedIndex != 0 || activeCustomReplacementName != null) && originalOption != null) {
                    Surface(
                        onClick = { onSelectIndex(0, saveAlways) },
                        shape = RoundedCornerShape(12.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, CardBorderLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = ReplaceTitleDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Restore original: ${originalOption.name}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ReplaceTitleDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Restore",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ReplaceTitleDark
                            )
                        }
                    }
                }

                // =====================================================================
                // 4. SCROLLABLE LIST: RECOMMENDED + A..Z ALPHABETICAL DIRECTORY
                // =====================================================================
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // --- RECOMMENDED SECTION ---
                    if (filteredRecommended.isNotEmpty()) {
                        item(key = "recommended_section") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Recommended",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ReplaceTitleDark
                                    )
                                    Text(
                                        text = "Same target • $targetMuscleLabel",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = TextSecondarySlate
                                    )
                                }

                                filteredRecommended.forEach { (idx, opt) ->
                                    val isSelected = activeCustomReplacementName == null && idx == selectedIndex
                                    val badgeLower = opt.swapCategoryBadge.lowercase()
                                    val (pillBg, pillText, pillLabel) = when {
                                        "hard" in badgeLower -> Triple(SoftSurfaceTint, ReplaceTitleDark, "Easier")
                                        "easy" in badgeLower || "challenge" in badgeLower -> Triple(HazardCrimsonDim, Color(0xFFEF4444), "Harder")
                                        "joint" in badgeLower -> Triple(EmeraldSuccessLight, EmeraldSuccess, "Joint-Safe")
                                        else -> Triple(NeutralToggleTrack, TextSecondarySlate, "Similar")
                                    }

                                    ReplaceExerciseRowItem(
                                        exerciseName = opt.name,
                                        subtitle = opt.swapReasonNote.ifBlank { opt.modality.ifBlank { opt.singleFormTip } },
                                        animationType = opt.animationType,
                                        badgeLabel = pillLabel,
                                        badgeBg = pillBg,
                                        badgeTextColor = pillText,
                                        isSelected = isSelected,
                                        onClick = { onSelectIndex(idx, saveAlways) },
                                        modifier = Modifier.testTag("swap_option_$idx")
                                    )
                                }
                            }
                        }
                    }

                    // --- A..Z ALPHABETICAL DIRECTORY ---
                    if (groupedDirectory.isNotEmpty()) {
                        item(key = "divider_az") {
                            Column(modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)) {
                                HorizontalDivider(color = CardBorderLight)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "All Exercises (A–Z)",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ReplaceTitleDark
                                    )
                                    Text(
                                        text = "${directoryMoves.size} fresh options",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = TextSecondarySlate
                                    )
                                }
                            }
                        }

                        groupedDirectory.forEach { (letter, movesForLetter) ->
                            item(key = "letter_$letter") {
                                Text(
                                    text = letter.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondarySlate,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                                )
                            }

                            items(
                                items = movesForLetter,
                                key = { "dir_${it.id}_${it.move.name}" }
                            ) { libItem ->
                                val move = libItem.move
                                val isSelected = activeCustomReplacementName?.equals(move.name, ignoreCase = true) == true
                                ReplaceExerciseRowItem(
                                    exerciseName = move.name,
                                    subtitle = "${ReplaceExerciseDirectoryHelper.shortFilterLabel(libItem.muscleGroup)} • ${move.targetMuscle}",
                                    animationType = move.animationType,
                                    badgeLabel = if (move.isTimedSeconds) move.repsOrTime else "${move.repsOrTime} reps",
                                    badgeBg = NeutralToggleTrack,
                                    badgeTextColor = TextSecondarySlate,
                                    isSelected = isSelected,
                                    isNumericBadge = true,
                                    onClick = { onSelectDirectoryReplacement(move, saveAlways) },
                                    modifier = Modifier.testTag("swap_dir_${libItem.id}")
                                )
                            }
                        }
                    } else if (filteredRecommended.isEmpty()) {
                        item(key = "empty_search") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No matching exercises found",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ReplaceTitleDark
                                )
                                Text(
                                    text = "Try clearing your muscle filter or search term.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = TextSecondarySlate
                                )
                            }
                        }
                    }
                }

                // =====================================================================
                // 5. PERSISTENCE FOOTER: Today Only vs. Always Use This Swap
                // =====================================================================
                HorizontalDivider(color = CardBorderLight)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .background(InnerFrameSurface)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("swap_scope_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Always use this replacement",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ReplaceTitleDark
                        )
                        Text(
                            text = if (saveAlways) "Saved for all future sessions" else "Applies to today's workout only",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextSecondarySlate
                        )
                    }
                    Switch(
                        checked = saveAlways,
                        onCheckedChange = { saveAlways = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = com.example.ui.theme.OnInvertedInk,
                            checkedTrackColor = ReplaceTitleDark,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = NeutralToggleTrack
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplaceExerciseRowItem(
    exerciseName: String,
    subtitle: String,
    animationType: com.example.domain.ExerciseAnimationType,
    badgeLabel: String,
    badgeBg: Color,
    badgeTextColor: Color,
    isSelected: Boolean,
    isNumericBadge: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) InnerFrameSurface else PureWhiteCard,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) ReplaceTitleDark else CardBorderLight
        ),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExerciseGifStage(
                exerciseName = exerciseName,
                animationType = animationType,
                cornerRadius = 16.dp,
                innerPadding = 4.dp,
                modifier = Modifier.size(56.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = exerciseName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = ReplaceTitleDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg
                    ) {
                        if (isNumericBadge) {
                            Text(
                                text = badgeLabel,
                                style = TabularNumbersStyle,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = badgeTextColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        } else {
                            Text(
                                text = badgeLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = badgeTextColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextSecondarySlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Clean radio selection circle
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) ReplaceTitleDark else Color.Transparent)
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.8.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.size(22.dp)
                    ) {}
                }
            }
        }
    }
}
