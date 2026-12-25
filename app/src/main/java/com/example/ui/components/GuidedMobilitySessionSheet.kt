package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.ApexRetentionEngines
import com.example.domain.GuidedMobilityRoutineType
import com.example.system.TacticalAudioHaptics
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber
import kotlinx.coroutines.delay

/**
 * Compact 2-Button Mobility Quick-Launch Bar for the Home Dashboard:
 * Launches either the 4-Minute Dynamic Warm-Up or 4-Minute Stretch Cool-Down with offline voice cues.
 */
@Composable
fun GuidedMobilityQuickBar(
    appLanguageCode: String,
    onLaunchRoutine: (GuidedMobilityRoutineType) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSw = appLanguageCode.equals("sw", ignoreCase = true)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_guided_mobility_bar")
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
                    text = if (isSw) "PASHA MWILI & NYOSHA MISULI" else "GUIDED MOBILITY & STRETCH",
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = TextSecondarySlate
                )
                Text(
                    text = "4 MIN • VOICE",
                    fontSize = 10.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = TimerAmber
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { onLaunchRoutine(GuidedMobilityRoutineType.WARMUP_4M) },
                    shape = RoundedCornerShape(12.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("btn_launch_guided_warmup")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = "4-Minute Dynamic Warm-Up",
                            tint = TimerAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSw) "Pasha Mwili" else "4m Warm-Up",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isSw) "Kabla ya mazoezi" else "Pre-workout prep",
                                fontSize = 11.sp,
                                color = TextSecondarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    onClick = { onLaunchRoutine(GuidedMobilityRoutineType.COOLDOWN_4M) },
                    shape = RoundedCornerShape(12.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("btn_launch_guided_cooldown")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SelfImprovement,
                            contentDescription = "4-Minute Stretch Cool-Down",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSw) "Nyosha Misuli" else "4m Cool-Down",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isSw) "Baada ya mazoezi" else "Recovery stretch",
                                fontSize = 11.sp,
                                color = TextSecondarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive 4-Minute Timed Guided Warm-Up / Stretch Cool-Down Player with offline TTS transitions & haptics.
 */
@Composable
fun GuidedMobilityPlayerDialog(
    routineType: GuidedMobilityRoutineType,
    voiceCoachEnabled: Boolean,
    appLanguageCode: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isSw = appLanguageCode.equals("sw", ignoreCase = true)
    val steps = remember(routineType) { ApexRetentionEngines.stepsForMobilityRoutine(routineType) }
    var currentIndex by remember(routineType) { mutableIntStateOf(0) }
    var secondsLeft by remember(routineType) { mutableIntStateOf(steps.first().durationSeconds) }
    var isRunning by remember(routineType) { mutableStateOf(true) }
    var isCompleted by remember(routineType) { mutableStateOf(false) }

    val currentStep = steps[currentIndex.coerceIn(0, steps.lastIndex)]
    val accent = if (routineType == GuidedMobilityRoutineType.WARMUP_4M) TimerAmber else EmeraldSuccess

    // Speak step transition cue via offline TTS when movement changes
    LaunchedEffect(currentIndex, isCompleted) {
        if (!isCompleted && voiceCoachEnabled) {
            TacticalAudioHaptics.speakTacticalCue(
                context = context,
                text = "${currentStep.name}. ${currentStep.coachingCue}"
            )
        } else if (isCompleted && voiceCoachEnabled) {
            val doneMsg = if (routineType == GuidedMobilityRoutineType.WARMUP_4M) {
                "Warm-up complete. Joints unlocked and ready to train."
            } else {
                "Cool-down complete. Great recovery session."
            }
            TacticalAudioHaptics.speakTacticalCue(context = context, text = doneMsg)
        }
    }

    // 1-second countdown loop
    LaunchedEffect(isRunning, currentIndex, isCompleted) {
        if (!isRunning || isCompleted) return@LaunchedEffect
        while (isRunning && !isCompleted) {
            delay(1000L)
            if (secondsLeft > 1) {
                secondsLeft -= 1
                if (secondsLeft == 3) {
                    TacticalAudioHaptics.triggerClickPulse(context)
                }
            } else {
                TacticalAudioHaptics.triggerRestCompleteAlarm(context)
                if (currentIndex < steps.lastIndex) {
                    currentIndex += 1
                    secondsLeft = steps[currentIndex].durationSeconds
                } else {
                    isCompleted = true
                    isRunning = false
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, accent),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dialog_guided_mobility_player")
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSw) routineType.titleSw else routineType.titleEn,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimarySlate
                        )
                        Text(
                            text = "STEP ${currentIndex + 1} OF ${steps.size}  •  ${currentStep.focusArea.uppercase()}",
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("btn_close_guided_mobility")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close guided mobility",
                            tint = TextSecondarySlate
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = {
                        if (isCompleted) 1f else ((currentIndex + 1f - (secondsLeft.toFloat() / currentStep.durationSeconds.toFloat())) / steps.size.toFloat()).coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = accent,
                    trackColor = NeutralToggleTrack,
                    strokeCap = StrokeCap.Round
                )

                if (isCompleted) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, EmeraldSuccess),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Mobility Complete",
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = if (isSw) "UMEMALIZA DAKIKA 4!" else "4-MINUTE ROUTINE COMPLETE",
                                fontSize = 15.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimarySlate
                            )
                            Text(
                                text = if (routineType == GuidedMobilityRoutineType.WARMUP_4M) {
                                    "Your joints are lubricated and primed for peak lifting output."
                                } else {
                                    "Heart rate lowered and tight fibers released for faster recovery."
                                },
                                fontSize = 12.sp,
                                color = TextSecondarySlate
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryActionBlue, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_done_guided_mobility")
                    ) {
                        Text(
                            text = if (isSw) "MALIZA" else "DONE",
                            fontSize = 13.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, InnerFrameBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = String.format("00:%02d", secondsLeft),
                                fontSize = 44.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.ExtraBold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                color = accent,
                                modifier = Modifier.testTag("txt_mobility_countdown")
                            )
                            Text(
                                text = currentStep.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimarySlate,
                                modifier = Modifier.testTag("txt_mobility_step_name")
                            )
                            Text(
                                text = currentStep.coachingCue,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = TextSecondarySlate
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (currentIndex > 0) {
                                    currentIndex -= 1
                                    secondsLeft = steps[currentIndex].durationSeconds
                                } else {
                                    secondsLeft = currentStep.durationSeconds
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                                .testTag("btn_mobility_prev")
                        ) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous movement", tint = TextPrimarySlate)
                        }

                        Button(
                            onClick = { isRunning = !isRunning },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryActionBlue, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_mobility_toggle_play")
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isRunning) "Pause" else "Resume",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isRunning) "PAUSE" else "RESUME",
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (currentIndex < steps.lastIndex) {
                                    currentIndex += 1
                                    secondsLeft = steps[currentIndex].durationSeconds
                                } else {
                                    isCompleted = true
                                    isRunning = false
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                                .testTag("btn_mobility_next")
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next movement", tint = TextPrimarySlate)
                        }
                    }
                }
            }
        }
    }
}
