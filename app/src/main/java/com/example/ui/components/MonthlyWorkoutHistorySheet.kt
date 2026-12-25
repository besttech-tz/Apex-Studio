package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.TabularNumbersStyle
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MonthlyWorkoutHistorySheet(
    completedDateIsos: Set<String>,
    totalWorkoutsDone: Int,
    totalKcalBurned: Int,
    totalMinutesTrained: Int,
    onDismiss: () -> Unit
) {
    val today = remember { LocalDate.now() }
    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }

    val parsedDates = remember(completedDateIsos) {
        completedDateIsos.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
    }

    val firstOfMonth = displayedMonth.atDay(1)
    val daysInMonth = displayedMonth.lengthOfMonth()
    // Monday = 1 .. Sunday = 7 -> leading empty cells 0..6
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1).coerceIn(0, 6)
    val monthCompletedCount = remember(displayedMonth, parsedDates) {
        parsedDates.count { YearMonth.from(it) == displayedMonth }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("dialog_monthly_workout_history"),
            shape = RoundedCornerShape(24.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, CardBorderLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "TRAINING LOG",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Workout History",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimarySlate
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .background(SoftSurfaceTint, CircleShape)
                            .testTag("btn_close_history_calendar")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close history calendar",
                            tint = TextPrimarySlate
                        )
                    }
                }

                // 3 Clean Summary Metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistorySummaryPill(label = "Workouts", value = "$totalWorkoutsDone", modifier = Modifier.weight(1f))
                    HistorySummaryPill(label = "Kcal", value = "$totalKcalBurned", modifier = Modifier.weight(1f))
                    HistorySummaryPill(label = "Minutes", value = "$totalMinutesTrained", modifier = Modifier.weight(1f))
                }

                HorizontalDivider(color = CardBorderLight)

                // Month Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { displayedMonth = displayedMonth.minusMonths(1) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = TextPrimarySlate
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${displayedMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${displayedMonth.year}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimarySlate
                        )
                        Text(
                            text = "$monthCompletedCount workout day${if (monthCompletedCount == 1) "" else "s"} logged",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextSecondarySlate
                        )
                    }
                    IconButton(
                        onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Next month",
                            tint = TextPrimarySlate
                        )
                    }
                }

                // Weekday Labels
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { dayLabel ->
                        Text(
                            text = dayLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Calendar Grid
                val totalCells = leadingBlanks + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - leadingBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val cellDate = displayedMonth.atDay(dayNum)
                                    val isCompleted = cellDate in parsedDates
                                    val isToday = cellDate == today
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .background(
                                                color = when {
                                                    isCompleted -> com.example.ui.theme.TextPrimarySlate
                                                    isToday -> com.example.ui.theme.SoftPillSurface
                                                    else -> Color.Transparent
                                                },
                                                shape = CircleShape
                                            )
                                            .then(
                                                if (isToday && !isCompleted) {
                                                    Modifier.border(1.dp, com.example.ui.theme.TextSecondarySlate, CircleShape)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            style = TabularNumbersStyle,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            fontWeight = if (isCompleted || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isCompleted -> com.example.ui.theme.OnInvertedInk
                                                isToday -> com.example.ui.theme.TextPrimarySlate
                                                else -> com.example.ui.theme.TextSecondarySlate
                                            }
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(com.example.ui.theme.TextPrimarySlate, CircleShape)
                    )
                    Text(
                        text = " Workout Completed   ",
                        fontSize = 12.sp,
                        color = com.example.ui.theme.TextSecondarySlate,
                        fontWeight = FontWeight.Normal
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(com.example.ui.theme.SoftPillSurface, CircleShape)
                            .border(1.dp, com.example.ui.theme.TextSecondarySlate, CircleShape)
                    )
                    Text(
                        text = " Today",
                        fontSize = 12.sp,
                        color = com.example.ui.theme.TextSecondarySlate,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun HistorySummaryPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SoftSurfaceTint,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = TabularNumbersStyle,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimarySlate
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = TextSecondarySlate
            )
        }
    }
}
