package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.domain.MuscleGroupKey
import com.example.domain.QuickStrikeWorkout
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.TabularNumbersStyle
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate

private val BuilderInk: Color get() = TextPrimarySlate
private val BuilderSlate: Color get() = TextSecondarySlate

@Composable
fun CustomWorkoutBuilderSheet(
    environment: TrainingEnvironment,
    isOverweightOrObese: Boolean = false,
    onDismiss: () -> Unit,
    onStartCustomWorkout: (QuickStrikeWorkout) -> Unit
) {
    val library = remember(environment, isOverweightOrObese) {
        BodyFocusTierCatalog.buildCustomWorkoutLibrary(environment, isOverweightOrObese)
    }
    val selectedMoves = remember(environment) { mutableStateListOf<CustomLibraryMoveItem>() }
    var workoutTitle by remember(environment) {
        mutableStateOf(
            if (environment == TrainingEnvironment.GYM) "My Gym Routine" else "My Home Routine"
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMuscleFilter by remember(environment) { mutableStateOf<MuscleGroupKey?>(null) }
    var showSelectedOrderTab by remember { mutableStateOf(false) }

    val muscleFilters = remember(environment) {
        buildList {
            add(null to "All")
            add(MuscleGroupKey.CHEST to "Chest")
            add(MuscleGroupKey.BACK to "Back")
            add(MuscleGroupKey.ABS_CORE to "Abs")
            add(MuscleGroupKey.ARMS to "Arms")
            add(MuscleGroupKey.SHOULDERS to "Shoulders")
            add(MuscleGroupKey.LEGS to "Legs")
            add(MuscleGroupKey.GLUTES to "Glutes")
            if (environment != TrainingEnvironment.GYM) {
                add(MuscleGroupKey.CALISTHENICS to "Calisthenics")
            }
        }
    }

    val filteredLibrary = remember(library, searchQuery, selectedMuscleFilter) {
        val q = searchQuery.trim().lowercase()
        library.filter { item ->
            val groupMatch = selectedMuscleFilter == null || item.muscleGroup == selectedMuscleFilter
            val queryMatch = q.isBlank() ||
                q in item.move.name.lowercase() ||
                q in item.move.targetMuscle.lowercase() ||
                q in item.muscleGroup.displayLabel.lowercase()
            groupMatch && queryMatch
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
                .padding(horizontal = 12.dp)
                .testTag("dialog_custom_workout_builder"),
            shape = RoundedCornerShape(24.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, CardBorderLight)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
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
                            Icon(
                                imageVector = if (environment == TrainingEnvironment.GYM) {
                                    Icons.Default.FitnessCenter
                                } else {
                                    Icons.Default.Home
                                },
                                contentDescription = null,
                                tint = BuilderSlate,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (environment == TrainingEnvironment.GYM) {
                                    "GYM CUSTOM BUILDER"
                                } else {
                                    "HOME CUSTOM BUILDER (NO EQUIPMENT)"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = BuilderSlate,
                                letterSpacing = 0.4.sp
                            )
                        }
                        Text(
                            text = "Create Your Workout",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = BuilderInk
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .background(SoftSurfaceTint, CircleShape)
                            .testTag("btn_close_custom_builder")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Custom Workout Builder",
                            tint = BuilderInk
                        )
                    }
                }

                // Workout Name + Toggle Tabs (Pick Exercises | My Order)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = workoutTitle,
                        onValueChange = { workoutTitle = it },
                        singleLine = true,
                        label = { Text("Workout Name", fontSize = 12.sp) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BuilderInk,
                            unfocusedBorderColor = CardBorderLight,
                            focusedTextColor = BuilderInk,
                            unfocusedTextColor = BuilderInk
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_custom_workout_name")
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
                            Surface(
                                onClick = { showSelectedOrderTab = false },
                                shape = RoundedCornerShape(9.dp),
                                color = if (!showSelectedOrderTab) BuilderInk else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("tab_custom_pick")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Add Exercises (${filteredLibrary.size})",
                                        fontSize = 13.sp,
                                        fontWeight = if (!showSelectedOrderTab) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (!showSelectedOrderTab) Color.White else BuilderSlate
                                    )
                                }
                            }
                            Surface(
                                onClick = { showSelectedOrderTab = true },
                                shape = RoundedCornerShape(9.dp),
                                color = if (showSelectedOrderTab) BuilderInk else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("tab_custom_order")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "My Routine (${selectedMoves.size})",
                                        fontSize = 13.sp,
                                        fontWeight = if (showSelectedOrderTab) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (showSelectedOrderTab) Color.White else BuilderSlate
                                    )
                                }
                            }
                        }
                    }

                    if (!showSelectedOrderTab) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            placeholder = { Text("Search exercises or muscles...", fontSize = 13.sp, color = BuilderSlate) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search exercises",
                                    tint = BuilderSlate,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BuilderInk,
                                unfocusedBorderColor = CardBorderLight,
                                focusedTextColor = BuilderInk,
                                unfocusedTextColor = BuilderInk
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_custom_search")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            muscleFilters.forEach { (groupKey, label) ->
                                val isSel = selectedMuscleFilter == groupKey
                                Surface(
                                    onClick = { selectedMuscleFilter = groupKey },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSel) BuilderInk else NeutralToggleTrack,
                                    border = BorderStroke(1.dp, if (isSel) BuilderInk else CardBorderLight),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSel) Color.White else BuilderInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = CardBorderLight)

                // Body List
                if (!showSelectedOrderTab) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(6.dp)) }
                        items(filteredLibrary, key = { it.id }) { item ->
                            val isAdded = selectedMoves.any { it.id == item.id }
                            Surface(
                                onClick = {
                                    if (isAdded) {
                                        selectedMoves.removeAll { it.id == item.id }
                                    } else {
                                        selectedMoves.add(item)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isAdded) com.example.ui.theme.InnerFrameSurface else PureWhiteCard,
                                border = BorderStroke(
                                    width = if (isAdded) 1.5.dp else 1.dp,
                                    color = if (isAdded) BuilderInk else CardBorderLight
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_lib_item_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ExerciseGifStage(
                                        exerciseName = item.move.name,
                                        animationType = item.move.animationType,
                                        primaryMuscle = item.move.targetMuscle,
                                        cornerRadius = 16.dp,
                                        innerPadding = 4.dp,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = item.move.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BuilderInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.muscleGroup.displayLabel} • ${item.move.sets}×${item.move.repsOrTime}",
                                            style = TabularNumbersStyle,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = BuilderSlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(
                                                if (isAdded) BuilderInk else NeutralToggleTrack,
                                                CircleShape
                                            )
                                    ) {
                                        Icon(
                                            imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                                            contentDescription = if (isAdded) "Added" else "Add exercise",
                                            tint = if (isAdded) Color.White else BuilderInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(10.dp)) }
                    }
                } else {
                    if (selectedMoves.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tap + on exercises in 'Add Exercises' to build your custom workout order.",
                                fontSize = 13.sp,
                                color = BuilderSlate,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item { Spacer(modifier = Modifier.height(6.dp)) }
                            items(selectedMoves.size) { index ->
                                val item = selectedMoves[index]
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = PureWhiteCard,
                                    border = BorderStroke(1.dp, CardBorderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = TabularNumbersStyle,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BuilderInk,
                                            modifier = Modifier.width(20.dp)
                                        )
                                        ExerciseGifStage(
                                            exerciseName = item.move.name,
                                            animationType = item.move.animationType,
                                            primaryMuscle = item.move.targetMuscle,
                                            cornerRadius = 16.dp,
                                            innerPadding = 3.dp,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.move.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BuilderInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.move.sets} Sets × ${item.move.repsOrTime}",
                                                style = TabularNumbersStyle,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = BuilderSlate
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (index > 0) {
                                                    val moved = selectedMoves.removeAt(index)
                                                    selectedMoves.add(index - 1, moved)
                                                }
                                            },
                                            enabled = index > 0,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowUpward,
                                                contentDescription = "Move Up",
                                                tint = if (index > 0) BuilderInk else Color(0xFFCBD5E1),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (index < selectedMoves.lastIndex) {
                                                    val moved = selectedMoves.removeAt(index)
                                                    selectedMoves.add(index + 1, moved)
                                                }
                                            },
                                            enabled = index < selectedMoves.lastIndex,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowDownward,
                                                contentDescription = "Move Down",
                                                tint = if (index < selectedMoves.lastIndex) BuilderInk else Color(0xFFCBD5E1),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { selectedMoves.removeAt(index) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove exercise",
                                                tint = Color(0xFFDC2626),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(10.dp)) }
                        }
                    }
                }

                // Sticky Launch Footer
                HorizontalDivider(color = CardBorderLight)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedMoves.isEmpty()) "Select exercises above" else "${selectedMoves.size} Exercises Ready",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BuilderInk
                        )
                        val estMin = (selectedMoves.sumOf { it.move.sets } * 1.4f).toInt().coerceAtLeast(if (selectedMoves.isEmpty()) 0 else 8)
                        Text(
                            text = if (selectedMoves.isEmpty()) "Pick 3–10 moves to launch" else "~$estMin mins • Guided player",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = BuilderSlate
                        )
                    }
                    Button(
                        onClick = {
                            val customPack = BodyFocusTierCatalog.createCustomQuickStrikeWorkout(
                                title = workoutTitle,
                                selectedItems = selectedMoves.toList(),
                                environment = environment
                            )
                            onDismiss()
                            onStartCustomWorkout(customPack)
                        },
                        enabled = selectedMoves.isNotEmpty(),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryActionBlue,
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFCBD5E1),
                            disabledContentColor = Color.White
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_launch_custom_workout")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Start Workout",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
