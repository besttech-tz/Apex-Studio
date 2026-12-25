package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CoachPersona
import com.example.domain.MuscleRecoveryZone
import com.example.domain.MuscleZoneRecoveryStatus
import com.example.domain.ProgressPhotoEntry
import com.example.domain.RecoveryReadinessTier
import com.example.domain.WeeklyCoachReportCard
import com.example.domain.WorkoutPerformanceEngine
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.CoralRed
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessLight
import com.example.ui.theme.HazardCrimsonDim
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.IsApexDarkTheme
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber
import com.example.ui.theme.TimerAmberLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * Interactive Anatomical Muscle Recovery Heatmap.
 * Displays Front & Rear recovery zones colored by real physiological recovery windows
 * (Emerald = Fresh, Amber = Recovering, Crimson = Fatigued) with 1-tap inspection.
 */
@Composable
fun MuscleRecoveryHeatmapCard(
    statuses: List<MuscleZoneRecoveryStatus>,
    isProUnlocked: Boolean = true,
    onUnlockPro: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val byZone = remember(statuses) { statuses.associateBy { it.zone } }
    var selectedZone by remember { mutableStateOf(MuscleRecoveryZone.CHEST) }
    val activeStatus = byZone[selectedZone] ?: statuses.firstOrNull()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_muscle_recovery_heatmap")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MUSCLE RECOVERY HEATMAP",
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = TextSecondarySlate
                        )
                        if (!isProUnlocked) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = SoftSurfaceTint,
                                border = BorderStroke(1.dp, CardBorderLight)
                            ) {
                                Text(
                                    text = "PRO",
                                    fontSize = 9.sp,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimarySlate,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isProUnlocked) {
                            "Tap any muscle zone to inspect readiness"
                        } else {
                            "Inspect live muscle readiness & recovery timing"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimarySlate
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = EmeraldSuccess, label = "Fresh")
                    LegendDot(color = TimerAmber, label = "Recov")
                    LegendDot(color = CoralRed, label = "Sore")
                }
            }

            // Dual Front / Rear Sculpted Anatomical Recovery Figures
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InnerFrameSurface,
                border = BorderStroke(1.dp, InnerFrameBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BodySilhouetteCanvas(
                        isRearView = false,
                        byZone = byZone,
                        selectedZone = selectedZone,
                        modifier = Modifier
                            .width(122.dp)
                            .height(186.dp)
                    )
                    BodySilhouetteCanvas(
                        isRearView = true,
                        byZone = byZone,
                        selectedZone = selectedZone,
                        modifier = Modifier
                            .width(122.dp)
                            .height(186.dp)
                    )
                }
            }

            // Interactive 6-Zone Selector Grid (2 rows × 3 columns, 48dp touch targets)
            val rows = MuscleRecoveryZone.entries.chunked(3)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { rowZones ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowZones.forEach { zone ->
                            val st = byZone[zone]
                            val pct = st?.recoveryPercent ?: 100
                            val zoneColor = recoveryColorFor(st?.tier ?: RecoveryReadinessTier.FRESH)
                            val isSelected = selectedZone == zone

                            Surface(
                                onClick = {
                                    if (isProUnlocked) {
                                        selectedZone = zone
                                    } else {
                                        onUnlockPro()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) TextPrimarySlate else SoftSurfaceTint,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) zoneColor else CardBorderLight
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("chip_heatmap_${zone.id.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(zoneColor)
                                        )
                                        Text(
                                            text = zone.label.substringBefore(" "),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) OnInvertedInk else TextPrimarySlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "$pct%",
                                        fontSize = 11.sp,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        color = if (isSelected) zoneColor else TextSecondarySlate
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected Zone Coach Readiness Readout (Pro) or Upgrade CTA (Free)
            if (!isProUnlocked) {
                Button(
                    onClick = onUnlockPro,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TextPrimarySlate,
                        contentColor = OnInvertedInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_unlock_muscle_heatmap_pro")
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = "Preview Muscle Readiness",
                        tint = OnInvertedInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Preview Muscle Readiness  •  7 Days Free",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnInvertedInk
                    )
                }
            } else if (activeStatus != null) {
                val badgeBg = when (activeStatus.tier) {
                    RecoveryReadinessTier.FRESH -> EmeraldSuccessLight
                    RecoveryReadinessTier.RECOVERING -> TimerAmberLight
                    RecoveryReadinessTier.FATIGUED -> HazardCrimsonDim
                }
                val accent = recoveryColorFor(activeStatus.tier)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_heatmap_selected_readout")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${activeStatus.zone.label.uppercase()} • ${activeStatus.recoveryPercent}%",
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                color = TextPrimarySlate
                            )
                            Text(
                                text = activeStatus.tier.label,
                                fontSize = 11.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                        Text(
                            text = activeStatus.coachAdvice,
                            fontSize = 12.sp,
                            color = TextPrimarySlate,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontFamily = JetBrainsMonoFamily,
            color = TextSecondarySlate
        )
    }
}

private fun recoveryColorFor(tier: RecoveryReadinessTier): Color = when (tier) {
    RecoveryReadinessTier.FRESH -> EmeraldSuccess
    RecoveryReadinessTier.RECOVERING -> TimerAmber
    RecoveryReadinessTier.FATIGUED -> CoralRed
}

private data class RecoveryAnatomySpot(
    val zone: MuscleRecoveryZone,
    val nx: Float,
    val ny: Float,
    val radiusFraction: Float
)

@Composable
private fun BodySilhouetteCanvas(
    isRearView: Boolean,
    byZone: Map<MuscleRecoveryZone, MuscleZoneRecoveryStatus>,
    selectedZone: MuscleRecoveryZone,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val maps = remember(context) { MuscleMapBitmapCache.getFrontAndBack(context) }
    val figureBitmap = if (isRearView) maps?.second else maps?.first
    val isDark = IsApexDarkTheme
    val studioPlateBg = if (isDark) Color(0xFFE4E8F0) else Color.White
    val darkSoftenFilter = remember(isDark) {
        if (!isDark) null else ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.90f, 0f, 0f, 0f, 0f,
                    0f, 0.91f, 0f, 0f, 0f,
                    0f, 0f, 0.94f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val spots = remember(isRearView) {
        if (isRearView) {
            listOf(
                RecoveryAnatomySpot(MuscleRecoveryZone.SHOULDERS, 0.25f, 0.22f, 0.13f),
                RecoveryAnatomySpot(MuscleRecoveryZone.SHOULDERS, 0.75f, 0.22f, 0.13f),
                RecoveryAnatomySpot(MuscleRecoveryZone.BACK, 0.50f, 0.25f, 0.18f),
                RecoveryAnatomySpot(MuscleRecoveryZone.BACK, 0.37f, 0.33f, 0.16f),
                RecoveryAnatomySpot(MuscleRecoveryZone.BACK, 0.63f, 0.33f, 0.16f),
                RecoveryAnatomySpot(MuscleRecoveryZone.ARMS, 0.20f, 0.33f, 0.12f),
                RecoveryAnatomySpot(MuscleRecoveryZone.ARMS, 0.80f, 0.33f, 0.12f),
                RecoveryAnatomySpot(MuscleRecoveryZone.CORE, 0.50f, 0.42f, 0.14f),
                RecoveryAnatomySpot(MuscleRecoveryZone.LEGS, 0.38f, 0.60f, 0.17f),
                RecoveryAnatomySpot(MuscleRecoveryZone.LEGS, 0.62f, 0.60f, 0.17f)
            )
        } else {
            listOf(
                RecoveryAnatomySpot(MuscleRecoveryZone.SHOULDERS, 0.24f, 0.22f, 0.13f),
                RecoveryAnatomySpot(MuscleRecoveryZone.SHOULDERS, 0.76f, 0.22f, 0.13f),
                RecoveryAnatomySpot(MuscleRecoveryZone.CHEST, 0.39f, 0.25f, 0.16f),
                RecoveryAnatomySpot(MuscleRecoveryZone.CHEST, 0.61f, 0.25f, 0.16f),
                RecoveryAnatomySpot(MuscleRecoveryZone.ARMS, 0.19f, 0.33f, 0.12f),
                RecoveryAnatomySpot(MuscleRecoveryZone.ARMS, 0.81f, 0.33f, 0.12f),
                RecoveryAnatomySpot(MuscleRecoveryZone.CORE, 0.50f, 0.37f, 0.16f),
                RecoveryAnatomySpot(MuscleRecoveryZone.LEGS, 0.37f, 0.61f, 0.17f),
                RecoveryAnatomySpot(MuscleRecoveryZone.LEGS, 0.63f, 0.61f, 0.17f)
            )
        }
    }

    val viewLabel = if (isRearView) "REAR" else "FRONT"
    val labelInk = TextSecondarySlate

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(studioPlateBg)
                .border(1.dp, CardBorderLight, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (figureBitmap != null) {
                Image(
                    bitmap = figureBitmap,
                    contentDescription = "$viewLabel muscle recovery anatomy",
                    contentScale = ContentScale.Fit,
                    colorFilter = darkSoftenFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 4.dp, horizontal = 3.dp)
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                spots.forEach { spot ->
                    val status = byZone[spot.zone]
                    val tier = status?.tier ?: RecoveryReadinessTier.FRESH
                    val color = recoveryColorFor(tier)
                    val isFocused = spot.zone == selectedZone
                    val center = Offset(size.width * spot.nx, size.height * spot.ny)
                    val r = size.width * spot.radiusFraction * if (isFocused) 1.55f else 1.32f
                    val peakAlpha = when {
                        isFocused -> 0.64f
                        tier == RecoveryReadinessTier.FATIGUED -> 0.50f
                        tier == RecoveryReadinessTier.RECOVERING -> 0.42f
                        else -> 0.24f
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = peakAlpha),
                                color.copy(alpha = peakAlpha * 0.38f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = r
                        ),
                        radius = r,
                        center = center,
                        blendMode = BlendMode.Multiply
                    )
                    if (isFocused) {
                        drawCircle(
                            color = color.copy(alpha = 0.85f),
                            radius = r * 0.56f,
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }
        }
        Text(
            text = viewLabel,
            fontSize = 10.sp,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
            color = labelInk
        )
    }
}

/**
 * Weekly Coach Report Card with honest letter grade, 7-day execution metrics,
 * and persona-voiced weekly verdict.
 */
@Composable
fun WeeklyCoachReportCardView(
    report: WeeklyCoachReportCard,
    persona: CoachPersona,
    isProUnlocked: Boolean = true,
    onUnlockPro: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val gradeAccent = when {
        report.grade.startsWith("A") -> EmeraldSuccess
        report.grade.startsWith("B") -> PrimaryActionBlue
        else -> TimerAmber
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_weekly_coach_report")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "WEEKLY COACH REPORT CARD",
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = TextSecondarySlate
                        )
                        if (!isProUnlocked) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = SoftSurfaceTint,
                                border = BorderStroke(1.dp, CardBorderLight)
                            ) {
                                Text(
                                    text = "PRO",
                                    fontSize = 9.sp,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimarySlate,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isProUnlocked) report.headline else "Your 7-day execution grade is ready",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimarySlate
                    )
                }

                if (isProUnlocked) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = gradeAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, gradeAccent),
                        modifier = Modifier.testTag("badge_weekly_report_grade")
                    ) {
                        Text(
                            text = report.grade,
                            fontSize = 22.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            color = gradeAccent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Surface(
                        onClick = onUnlockPro,
                        shape = RoundedCornerShape(12.dp),
                        color = SoftSurfaceTint,
                        border = BorderStroke(1.dp, CardBorderLight),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 54.dp, minHeight = 48.dp)
                            .testTag("badge_weekly_report_pro_lock")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "READY",
                                fontSize = 11.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimarySlate,
                                letterSpacing = 0.4.sp
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FramedStatCapsule(
                    label = "7D SESSIONS",
                    value = "${report.sessionsCompleted7d}/${report.weeklyTargetSessions}",
                    modifier = Modifier.weight(1f)
                )
                FramedStatCapsule(
                    label = "7D SETS",
                    value = "${report.totalSets7d}",
                    modifier = Modifier.weight(1f)
                )
                FramedStatCapsule(
                    label = "PROTEIN",
                    value = "${report.proteinAdherencePercent}%",
                    modifier = Modifier.weight(1f)
                )
                FramedStatCapsule(
                    label = "PRs",
                    value = "${report.prCountTotal}",
                    modifier = Modifier.weight(1f)
                )
            }

            if (isProUnlocked) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${persona.badgeTag} • ${persona.shortLabel.uppercase()} VERDICT",
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = PrimaryActionBlue
                        )
                        Text(
                            text = report.coachVerdict,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = TextPrimarySlate
                        )
                    }
                }
            } else {
                Button(
                    onClick = onUnlockPro,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TextPrimarySlate,
                        contentColor = OnInvertedInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_unlock_weekly_report_pro")
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = "Read Full Coach Verdict",
                        tint = OnInvertedInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Read ${persona.shortLabel} Verdict  •  7 Days Free",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnInvertedInk
                    )
                }
            }
        }
    }
}

/**
 * Private On-Device Progress Photo Log + Interactive Before/After Split-Reveal Slider.
 * Uses zero-permission Android Photo Picker (ActivityResultContracts.PickVisualMedia).
 */
@Composable
fun ProgressPhotoCompareCard(
    photos: List<ProgressPhotoEntry>,
    useMetricUnits: Boolean,
    onImportPhotoUri: (Uri) -> Unit,
    onDeletePhoto: (String) -> Unit,
    isProUnlocked: Boolean = true,
    onUnlockPro: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            onImportPhotoUri(pickedUri)
        }
    }

    var sliderFraction by remember { mutableFloatStateOf(0.5f) }
    val beforeEntry = photos.firstOrNull()
    val afterEntry = if (photos.size >= 2) photos.last() else null

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_progress_photo_slider")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BEFORE & AFTER CHECK-IN",
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = TextSecondarySlate
                        )
                        if (!isProUnlocked) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = SoftSurfaceTint,
                                border = BorderStroke(1.dp, CardBorderLight)
                            ) {
                                Text(
                                    text = "PRO",
                                    fontSize = 9.sp,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimarySlate,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Private on-device physique timeline",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimarySlate
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (isProUnlocked) {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } else {
                            onUnlockPro()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_add_progress_photo")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = if (isProUnlocked) "Add progress photo" else "Try Pro Progress Photos",
                        tint = if (isProUnlocked) PrimaryActionBlue else TextPrimarySlate,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isProUnlocked) "Add" else "Try Pro",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimarySlate
                    )
                }
            }

            if (beforeEntry == null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = "Before and After comparison",
                            tint = PrimaryActionBlue,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Lock Your Day-1 Baseline Photo",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimarySlate
                        )
                        Text(
                            text = "Photos stay 100% private in app storage — zero permissions & never uploaded. Add 2 photos to unlock the interactive comparison slider.",
                            fontSize = 12.sp,
                            color = TextSecondarySlate,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                    }
                }
            } else if (afterEntry == null) {
                val singleBmp by rememberLocalImageBitmap(beforeEntry.filePath)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(InnerFrameSurface)
                        .border(1.dp, CardBorderLight, RoundedCornerShape(12.dp))
                ) {
                    if (singleBmp != null) {
                        Image(
                            bitmap = singleBmp!!,
                            contentDescription = "Baseline progress photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xCC0B0E13),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "BASELINE • ${beforeEntry.dateIso} • ${WorkoutPerformanceEngine.formatWeightValue(beforeEntry.weightKg, useMetricUnits)}",
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDeletePhoto(beforeEntry.id) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .testTag("btn_delete_single_progress_photo")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete baseline photo",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = "Add a second check-in photo anytime to compare side-by-side with the interactive drag slider.",
                    fontSize = 12.sp,
                    color = TextSecondarySlate
                )
            } else {
                val beforeBmp by rememberLocalImageBitmap(beforeEntry.filePath)
                val afterBmp by rememberLocalImageBitmap(afterEntry.filePath)

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(InnerFrameSurface)
                        .border(1.dp, CardBorderLight, RoundedCornerShape(12.dp))
                        .pointerInput(beforeEntry.id, afterEntry.id) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                sliderFraction = (change.position.x / widthPx).coerceIn(0.08f, 0.92f)
                            }
                        }
                        .testTag("box_before_after_slider")
                ) {
                    val totalW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val dividerPx = (totalW * sliderFraction).roundToInt()

                    // Full background = AFTER (latest)
                    if (afterBmp != null) {
                        Image(
                            bitmap = afterBmp!!,
                            contentDescription = "Latest progress photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Left clipped foreground = BEFORE (earliest)
                    if (beforeBmp != null) {
                        Image(
                            bitmap = beforeBmp!!,
                            contentDescription = "Baseline progress photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithContent {
                                    clipRect(right = size.width * sliderFraction) {
                                        this@drawWithContent.drawContent()
                                    }
                                }
                        )
                    }

                    // Crisp Vertical Split Line + Drag Handle
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(dividerPx - 1, 0) }
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(Color.White)
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0xEE0B0E13),
                        border = BorderStroke(1.5.dp, Color.White),
                        modifier = Modifier
                            .offset { IntOffset(dividerPx - 20, (constraints.maxHeight / 2) - 20) }
                            .size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = "Drag to compare before and after",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // BEFORE & AFTER corner tags
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xCC0B0E13),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "BEFORE • ${beforeEntry.dateIso}",
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xCC0B0E13),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "LATEST • ${afterEntry.dateIso}",
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccess,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${photos.size} private photos saved • Drag slider to compare",
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMonoFamily,
                        color = TextSecondarySlate
                    )
                    IconButton(
                        onClick = { onDeletePhoto(afterEntry.id) },
                        modifier = Modifier.testTag("btn_delete_latest_progress_photo")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove latest photo",
                            tint = TextSecondarySlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Weekly Streak Freeze Shield Card (1 free protection every 7 days).
 */
@Composable
fun WeeklyStreakFreezeCard(
    streakDays: Int,
    freezeAvailable: Boolean,
    protectedToday: Boolean,
    daysUntilRefill: Int,
    onActivateFreeze: () -> Unit,
    isProUnlocked: Boolean = true,
    onUnlockPro: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhiteCard,
        border = BorderStroke(
            1.dp,
            if (protectedToday) PrimaryActionBlue else CardBorderLight
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_weekly_streak_freeze")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (protectedToday) PrimaryActionBlue.copy(alpha = 0.14f) else SoftSurfaceTint,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Streak Freeze Shield",
                            tint = if (protectedToday || (isProUnlocked && freezeAvailable)) PrimaryActionBlue else TextSecondarySlate,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                !isProUnlocked -> "WEEKLY STREAK FREEZE"
                                protectedToday -> "STREAK SHIELD ACTIVE TODAY"
                                freezeAvailable -> "WEEKLY STREAK FREEZE READY"
                                else -> "STREAK FREEZE COOLING DOWN"
                            },
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (protectedToday) PrimaryActionBlue else TextPrimarySlate
                        )
                        if (!isProUnlocked) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = SoftSurfaceTint,
                                border = BorderStroke(1.dp, CardBorderLight)
                            ) {
                                Text(
                                    text = "PRO",
                                    fontSize = 9.sp,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimarySlate,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = when {
                            !isProUnlocked -> "Protect your streak on 1 travel or rest day each week with Apex Pro."
                            protectedToday -> "Your $streakDays-day streak is safely protected today."
                            freezeAvailable -> "1 rest/travel day shield per week without breaking your streak."
                            else -> "Refills in $daysUntilRefill day${if (daysUntilRefill == 1) "" else "s"}."
                        },
                        fontSize = 12.sp,
                        color = TextSecondarySlate,
                        lineHeight = 16.sp
                    )
                }
            }
            if (!isProUnlocked) {
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onUnlockPro,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_activate_streak_freeze")
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = "Try Pro Streak Freeze",
                        tint = TextPrimarySlate,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Try Pro",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimarySlate
                    )
                }
            } else if (freezeAvailable && !protectedToday) {
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onActivateFreeze,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryActionBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_activate_streak_freeze")
                ) {
                    Text(
                        text = "Arm",
                        fontSize = 12.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberLocalImageBitmap(filePath: String) = produceState<ImageBitmap?>(initialValue = null, key1 = filePath) {
    value = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            if (!file.exists()) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1080 || bounds.outHeight / sample > 1080) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        }.getOrNull()
    }
}
