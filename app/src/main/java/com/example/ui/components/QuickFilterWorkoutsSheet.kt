package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.TrainingEnvironment
import com.example.domain.BiologicalSex
import com.example.domain.BodyFocusTierCatalog
import com.example.domain.QuickFilterTag
import com.example.domain.QuickStrikeWorkout
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.TabularNumbersStyle
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate

@Composable
fun QuickFilterWorkoutsSheet(
    tag: QuickFilterTag,
    environment: TrainingEnvironment,
    sex: BiologicalSex,
    isOverweightOrObese: Boolean = false,
    onDismiss: () -> Unit,
    onSelectWorkout: (QuickStrikeWorkout) -> Unit
) {
    val workouts = remember(tag, environment, sex, isOverweightOrObese) {
        BodyFocusTierCatalog.filterWorkoutsByTag(tag, environment, sex, isOverweightOrObese)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .padding(horizontal = 14.dp)
                .testTag("dialog_quick_filter_workouts"),
            shape = RoundedCornerShape(24.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, CardBorderLight)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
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
                        Text(
                            text = if (environment == TrainingEnvironment.GYM) "GYM FILTER" else "HOME FILTER (NO EQUIPMENT)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate,
                            letterSpacing = 0.4.sp
                        )
                        Text(
                            text = tag.label,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimarySlate
                        )
                        Text(
                            text = tag.subtitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextSecondarySlate
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .background(SoftSurfaceTint, CircleShape)
                            .testTag("btn_close_quick_filter")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close filter results",
                            tint = TextPrimarySlate
                        )
                    }
                }

                HorizontalDivider(color = CardBorderLight)

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(6.dp)) }
                    items(workouts, key = { it.id }) { workout ->
                        val coverRes = WorkoutCoverResolver.coverForQuickWorkout(workout, sex, environment)
                        Surface(
                            onClick = {
                                onDismiss()
                                onSelectWorkout(workout)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = PureWhiteCard,
                            border = BorderStroke(1.dp, CardBorderLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_filter_card_${workout.id}")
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
                                    contentDescription = workout.title,
                                    alignment = Alignment.TopCenter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = workout.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimarySlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${workout.durationMinutes} mins • ${workout.exercises.size} Exercises • ~${workout.caloriesKcal} kcal",
                                        style = TabularNumbersStyle,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextSecondarySlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = workout.subtitle,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = TextSecondarySlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(SoftSurfaceTint, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Open workout",
                                        tint = TextPrimarySlate,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }
}
