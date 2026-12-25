package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MidwayWorkoutSnapshot
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.EmeraldSuccessLight
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftPillSurface
import com.example.ui.theme.TabularNumbersStyle
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate

private val ResumeInk: Color get() = TextPrimarySlate
private val ResumeSlate: Color get() = TextSecondarySlate
private val ResumeSurfaceSoft: Color get() = SoftPillSurface
private val ResumeSurfaceSubtle: Color get() = InnerFrameSurface
private val ResumeEmerald = Color(0xFF10B981)
private val ResumeEmeraldSoft: Color get() = EmeraldSuccessLight

/**
 * Clean, cohesive in-progress session card displayed on Dashboard and Workout Hub
 * whenever the user pauses or leaves a workout midway.
 */
@Composable
fun MidwayWorkoutResumeCard(
    snapshot: MidwayWorkoutSnapshot,
    onContinueWorkout: () -> Unit,
    onStartNewWorkout: () -> Unit,
    onMarkWorkoutComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mainDone = snapshot.mainWorkoutFinished
    val statusDotColor = if (mainDone) ResumeEmerald else ResumeInk
    val badgeBg = if (mainDone) ResumeEmeraldSoft else ResumeSurfaceSubtle
    val badgeTextColor = if (mainDone) ResumeEmerald else ResumeInk
    val badgeLabel = if (mainDone) {
        "MAIN WORKOUT DONE • COOL-DOWN LEFT"
    } else {
        "PAUSED • ${snapshot.stageType.shortBadge}"
    }

    val stepSummary = if (mainDone) {
        "Move ${snapshot.playlistIndex + 1} of ${snapshot.totalPlaylistCount} • Stretch left"
    } else {
        "Move ${snapshot.playlistIndex + 1}/${snapshot.totalPlaylistCount} • Set ${snapshot.currentSetNumber}/${snapshot.totalSetsForCurrent}"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = Color(0x0E0F172A))
            .testTag("card_midway_workout_session")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Subtle Status Pill + Tabular Move/Set Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier.testTag("badge_midway_workout_status")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Text(
                            text = badgeLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = badgeTextColor,
                            letterSpacing = 0.3.sp
                        )
                    }
                }

                Text(
                    text = stepSummary,
                    style = TabularNumbersStyle,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = ResumeSlate,
                    maxLines = 1
                )
            }

            // 2. Compact Framed Preview + Clean Typography Hierarchy
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ResumeSurfaceSubtle,
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = ResumeInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = snapshot.workoutTitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ResumeInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Next: ${snapshot.currentExerciseName}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = ResumeSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("txt_midway_exercise_name")
                    )
                }
            }

            // 3. Slim Progress Indicator
            LinearProgressIndicator(
                progress = { snapshot.progressFraction.coerceIn(0.05f, 1f) },
                color = if (mainDone) ResumeEmerald else ResumeInk,
                trackColor = ResumeSurfaceSoft,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            // 4. Unified Single-Row Action Bar (Primary Action Blue exclusively on primary progression CTA)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mainDone) {
                    Button(
                        onClick = onMarkWorkoutComplete,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryActionBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_complete_midway_workout")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Finish",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }

                    Surface(
                        onClick = onContinueWorkout,
                        shape = RoundedCornerShape(12.dp),
                        color = ResumeSurfaceSoft,
                        modifier = Modifier
                            .weight(1.1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_resume_midway_workout")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = ResumeInk,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Stretch",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = ResumeInk,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = onStartNewWorkout,
                        shape = RoundedCornerShape(12.dp),
                        color = ResumeSurfaceSoft,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_restart_midway_workout")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Restart workout",
                                tint = ResumeSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onContinueWorkout,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryActionBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_resume_midway_workout")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Continue",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }

                    Surface(
                        onClick = onStartNewWorkout,
                        shape = RoundedCornerShape(12.dp),
                        color = ResumeSurfaceSoft,
                        modifier = Modifier
                            .weight(0.95f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_restart_midway_workout")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = ResumeInk,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Restart",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = ResumeInk,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = onMarkWorkoutComplete,
                        shape = RoundedCornerShape(12.dp),
                        color = ResumeSurfaceSoft,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_complete_midway_workout")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Mark workout complete",
                                tint = ResumeEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Done",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ResumeInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
