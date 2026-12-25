package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BiologicalSex
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.CoralRed
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessLight
import com.example.ui.theme.HazardCrimsonDim
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.IsApexDarkTheme
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.RoyalBlueLight
import com.example.ui.theme.TabularNumbersStyle
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber
import com.example.ui.theme.TimerAmberLight
import kotlin.math.roundToInt

/**
 * Computes human-readable BMI & honest body-frame classification so users immediately see
 * how their exact Height (cm) and Weight (kg) translate into a real body build — e.g.,
 * 200 cm & 59 kg -> BMI 14.8 ("Ultra-Slim Frame"), while 164 cm & 67 kg -> BMI 24.9 ("Healthy Normal Build").
 */
data class BiometricFrameSnapshot(
    val bmi: Float,
    val frameBadge: String,
    val frameHint: String,
    val badgeBgColor: Color,
    val badgeTextColor: Color,
    val matchedStartingShapeId: String,
    val figureHeightRatio: Float,
    val waistWidthFactor: Float
)

object BiometricSilhouetteMath {

    private const val STADIOMETER_MAX_CM = 215f

    /**
     * Rohrer's Ponderal Index (kg / m³) measures true 3D body fullness across heights.
     * At 175 cm, (PI * 1.75) equals BMI exactly; on shorter compact frames (e.g., 164 cm / 67 kg -> BMI 24.9, PI 15.2),
     * it captures the naturally fuller, more solid torso & limb proportions instead of mis-classifying them as thin.
     */
    fun computePonderalIndex(weightKg: Float, heightCm: Float): Float {
        val safeH = (heightCm / 100f).coerceIn(1.35f, 2.25f)
        return (weightKg / (safeH * safeH * safeH)).coerceIn(6.5f, 34f)
    }

    fun analyze(
        weightKg: Float,
        heightCm: Float,
        sex: BiologicalSex = BiologicalSex.MALE
    ): BiometricFrameSnapshot {
        val safeH = (heightCm / 100f).coerceIn(1.35f, 2.25f)
        val bmi = (weightKg / (safeH * safeH)).coerceIn(11f, 55f)
        val bmiRounded = (bmi * 10f).roundToInt() / 10f
        val ponderalIndex = computePonderalIndex(weightKg, heightCm)
        val isCompactSolid = bmi in 23.0f..25.6f && ponderalIndex >= 13.8f

        val matchedShapeId = when {
            bmi < 18.8f -> "shape_5_underweight"
            bmi < 21.8f -> "shape_3_skinny_fat"
            bmi < 25.7f -> "shape_4_average_untrained"
            bmi < 30.5f -> if (heightCm < 168f) "shape_7_short_stocky" else "shape_2_soft_midsection"
            else -> "shape_1_high_bf"
        }

        // True linear standing ratio relative to a 215 cm stadiometer ceiling (0 cm at floor -> 215 cm at top)
        val figureHeightRatio = (heightCm.coerceIn(140f, STADIOMETER_MAX_CM) / STADIOMETER_MAX_CM)

        val massT = ((bmi - 14f) / 25f).coerceIn(0f, 1.08f)
        val obeseT = ((bmi - 25.5f) / 13.5f).coerceIn(0f, 1.1f)
        val waistWidthFactor = if (sex == BiologicalSex.FEMALE) {
            0.056f + massT * 0.058f + obeseT * 0.048f
        } else {
            0.064f + massT * 0.066f + obeseT * 0.058f
        }

        return when {
            bmi < 16.5f -> BiometricFrameSnapshot(
                bmi = bmiRounded,
                frameBadge = "Ultra-Slim Frame • BMI $bmiRounded",
                frameHint = "Anthropometric estimate from your height & weight — fine-tune on Step 2.",
                badgeBgColor = RoyalBlueLight,
                badgeTextColor = RoyalBlueDark,
                matchedStartingShapeId = matchedShapeId,
                figureHeightRatio = figureHeightRatio,
                waistWidthFactor = waistWidthFactor
            )
            bmi < 18.8f -> BiometricFrameSnapshot(
                bmi = bmiRounded,
                frameBadge = "Slim / Underweight • BMI $bmiRounded",
                frameHint = "Lighter frame for your height — refine your exact build on Step 2.",
                badgeBgColor = RoyalBlueLight,
                badgeTextColor = RoyalBlueDark,
                matchedStartingShapeId = matchedShapeId,
                figureHeightRatio = figureHeightRatio,
                waistWidthFactor = waistWidthFactor
            )
            bmi < 21.8f -> BiometricFrameSnapshot(
                bmi = bmiRounded,
                frameBadge = "Lean / Light-Normal Build • BMI $bmiRounded",
                frameHint = "Naturally leaner frame for your height — refine your exact build on Step 2.",
                badgeBgColor = EmeraldSuccessLight,
                badgeTextColor = EmeraldSuccess,
                matchedStartingShapeId = matchedShapeId,
                figureHeightRatio = figureHeightRatio,
                waistWidthFactor = waistWidthFactor
            )
            bmi < 25.7f -> BiometricFrameSnapshot(
                bmi = bmiRounded,
                frameBadge = if (isCompactSolid) {
                    "Solid Everyday Build • BMI $bmiRounded"
                } else {
                    "Healthy Normal Build • BMI $bmiRounded"
                },
                frameHint = if (isCompactSolid) {
                    "Proportional, solid frame for your height (not thin, not overweight) — refine on Step 2."
                } else {
                    "Balanced healthy everyday weight — refine exact shape on Step 2."
                },
                badgeBgColor = EmeraldSuccessLight,
                badgeTextColor = EmeraldSuccess,
                matchedStartingShapeId = matchedShapeId,
                figureHeightRatio = figureHeightRatio,
                waistWidthFactor = waistWidthFactor
            )
            bmi < 30.5f -> BiometricFrameSnapshot(
                bmi = bmiRounded,
                frameBadge = "Overweight / Belly Range • BMI $bmiRounded",
                frameHint = "Phase 1 prioritizes fat burn & waist reduction — refine shape on Step 2.",
                badgeBgColor = TimerAmberLight,
                badgeTextColor = TimerAmber,
                matchedStartingShapeId = matchedShapeId,
                figureHeightRatio = figureHeightRatio,
                waistWidthFactor = waistWidthFactor
            )
            else -> BiometricFrameSnapshot(
                bmi = bmiRounded,
                frameBadge = "Heavy / Obese Range • BMI $bmiRounded",
                frameHint = "Phase 1 auto-tunes to joint-safe fat loss first — refine shape on Step 2.",
                badgeBgColor = HazardCrimsonDim,
                badgeTextColor = CoralRed,
                matchedStartingShapeId = matchedShapeId,
                figureHeightRatio = figureHeightRatio,
                waistWidthFactor = waistWidthFactor
            )
        }
    }

    /**
     * Resolves an anthropometrically honest photorealistic build using BOTH BMI and Rohrer's Ponderal Index
     * (3D volume-to-height compactness), with sex-accurate sprite sheet mapping:
     * - Male sprite sheet:   0=Heavy/Obese, 1=Overweight/Belly, 2=Lean/Narrow, 3=Solid Medium-Full, 4=Very Thin
     * - Female sprite sheet: 0=Heavy/Obese, 1=Overweight/Full,  2=Medium-Full, 3=Lean Normal,       4=Very Thin
     * Horizontal scaling stays subtle (0.92f..1.10f) around each real human model so builds never look
     * artificially squished or stretched.
     */
    internal fun resolvePhotorealisticStudioVisual(
        bmi: Float,
        heightCm: Float = 175f,
        weightKg: Float? = null,
        sex: BiologicalSex = BiologicalSex.MALE
    ): Pair<PhysiqueSilhouettePreset, Float> {
        val safeH = (heightCm / 100f).coerceIn(1.35f, 2.25f)
        val effectiveWeightKg = weightKg ?: (bmi * safeH * safeH)
        val ponderalIndex = computePonderalIndex(effectiveWeightKg, heightCm)
        // Height-normalized fullness index: matches BMI at 175 cm, accounts for 3D stockiness on shorter frames
        // and slenderness on very tall frames (NHANES / Rohrer anthropometry).
        val effectiveBuildIndex = (0.68f * bmi) + (0.32f * ponderalIndex * 1.75f)

        return when {
            bmi < 18.5f || effectiveBuildIndex < 18.2f -> {
                val t = ((effectiveBuildIndex - 13.0f) / (18.5f - 13.0f)).coerceIn(0f, 1f)
                PhysiqueSilhouettePreset.START_UNDERWEIGHT to (0.91f + t * 0.08f)
            }
            bmi < 21.8f && effectiveBuildIndex < 22.0f -> {
                val t = ((effectiveBuildIndex - 18.5f) / (22.0f - 18.5f)).coerceIn(0f, 1f)
                // Male index 2 = lean/narrow; Female index 3 = lean normal
                val preset = if (sex == BiologicalSex.FEMALE) {
                    PhysiqueSilhouettePreset.START_AVERAGE
                } else {
                    PhysiqueSilhouettePreset.START_SKINNY_FAT
                }
                preset to (0.94f + t * 0.08f)
            }
            bmi < 25.8f && effectiveBuildIndex < 26.4f -> {
                val t = ((effectiveBuildIndex - 22.0f) / (26.4f - 22.0f)).coerceIn(0f, 1f)
                // Male index 3 = solid proportional everyday build (fixes 164 cm / 67 kg looking too thin!);
                // Female index 2 = fuller medium everyday build.
                val preset = if (sex == BiologicalSex.FEMALE) {
                    PhysiqueSilhouettePreset.START_SKINNY_FAT
                } else {
                    PhysiqueSilhouettePreset.START_AVERAGE
                }
                preset to (0.96f + t * 0.09f)
            }
            bmi < 30.6f && effectiveBuildIndex < 31.2f -> {
                val t = ((effectiveBuildIndex - 26.0f) / (31.2f - 26.0f)).coerceIn(0f, 1f)
                PhysiqueSilhouettePreset.START_SOFT_MIDSECTION to (0.96f + t * 0.09f)
            }
            else -> {
                val t = ((effectiveBuildIndex - 31.0f) / 13.0f).coerceIn(0f, 1f)
                PhysiqueSilhouettePreset.START_HIGH_BF to (0.99f + t * 0.13f)
            }
        }
    }
}

/**
 * Interactive Step-1 Side-by-Side Photorealistic Body Studio:
 * - Left: Height & Weight +/- controls passed via [controlsContent]
 * - Right: Unified Photorealistic Studio Human Figure standing on a true 0–215 cm linear stadiometer.
 *   Every tick mark, numeric label (210, 180, 150, 120, 90), the blue crown line, and the top of the
 *   standing figure's head share the EXACT same cm-to-pixel formula so 164 cm visibly lands between 150 and 180!
 */
@Composable
fun LiveBiometricSilhouetteStudio(
    sex: BiologicalSex,
    heightCm: Float,
    weightKg: Float,
    useMetricUnits: Boolean = true,
    modifier: Modifier = Modifier,
    controlsContent: @Composable () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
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
    val snapshot = BiometricSilhouetteMath.analyze(weightKg = weightKg, heightCm = heightCm, sex = sex)
    val (studioPreset, targetWidthScale) = BiometricSilhouetteMath.resolvePhotorealisticStudioVisual(
        bmi = snapshot.bmi,
        heightCm = heightCm,
        weightKg = weightKg,
        sex = sex
    )

    val clampedHeight = heightCm.coerceIn(140f, 215f)
    val animatedHeightCm by animateFloatAsState(
        targetValue = clampedHeight,
        animationSpec = tween(durationMillis = 150),
        label = "studio_height_cm"
    )
    val animatedWidthScale by animateFloatAsState(
        targetValue = targetWidthScale,
        animationSpec = tween(durationMillis = 150),
        label = "studio_width_scale"
    )

    val labelPaint = remember(density) {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#64748B")
            textSize = with(density) { 12.sp.toPx() }
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.RIGHT
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("live_biometric_silhouette_studio"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val silhouetteStage: @Composable (Modifier) -> Unit = { stageModifier ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = studioPlateBg,
                border = BorderStroke(1.dp, CardBorderLight),
                modifier = stageModifier.testTag("live_silhouette_preview_box")
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(studioPlateBg)
                ) {
                    val topMarginDp = 28.dp
                    val floorMarginDp = 12.dp
                    val usableHeightDp = (maxHeight - topMarginDp - floorMarginDp).coerceAtLeast(110.dp)
                    val targetFigureHeightDp = usableHeightDp * (animatedHeightCm / 215f)
                    val animatedFigureHeightDp by animateDpAsState(
                        targetValue = targetFigureHeightDp,
                        animationSpec = tween(durationMillis = 150),
                        label = "studio_standing_height_dp"
                    )

                    // 1. Photorealistic Full-Standing Human Figure anchored directly to floorMarginDp
                    Crossfade(
                        targetState = sex to studioPreset,
                        animationSpec = tween(durationMillis = 180),
                        label = "studio_human_crossfade",
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 34.dp, end = 4.dp, bottom = floorMarginDp)
                            .fillMaxWidth()
                            .height(animatedFigureHeightDp)
                    ) { (activeSex, activePreset) ->
                        val standingBitmap = remember(activeSex, activePreset) {
                            PhysiqueSheetSlicer.getFullStandingBitmap(context, activeSex, activePreset)
                        }
                        if (standingBitmap != null) {
                            Image(
                                bitmap = standingBitmap,
                                contentDescription = "${activePreset.badgeFor(activeSex)} ${clampedHeight.roundToInt()} cm",
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.BottomCenter,
                                colorFilter = darkSoftenFilter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = animatedWidthScale,
                                        transformOrigin = TransformOrigin(0.5f, 1.0f)
                                    )
                            )
                        }
                    }

                    // 2. Single-Coordinate True Linear Stadiometer (Ticks + Labels + Floor + Live Crown Crossbar)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val topY = topMarginDp.toPx()
                        val floorY = h - floorMarginDp.toPx()
                        val spanPx = (floorY - topY).coerceAtLeast(1f)
                        val rulerX = 34.dp.toPx()

                        fun cmToY(cm: Float): Float = floorY - (cm / 215f) * spanPx

                        // Vertical stadiometer rod from 0 cm (floor) to 215 cm
                        drawLine(
                            color = Color(0xFFCBD5E1),
                            start = Offset(rulerX, cmToY(215f)),
                            end = Offset(rulerX, floorY),
                            strokeWidth = 1.4.dp.toPx()
                        )

                        // Minor ticks every 15 cm from 30 cm to 210 cm
                        for (cm in 30..210 step 15) {
                            val y = cmToY(cm.toFloat())
                            val isMajor = cm % 30 == 0
                            drawLine(
                                color = if (isMajor) Color(0xFF94A3B8) else Color(0xFFCBD5E1),
                                start = Offset(rulerX - if (isMajor) 4.dp.toPx() else 2.5.dp.toPx(), y),
                                end = Offset(rulerX + if (isMajor) 4.dp.toPx() else 2.5.dp.toPx(), y),
                                strokeWidth = if (isMajor) 1.2.dp.toPx() else 0.9.dp.toPx()
                            )
                            if (isMajor && cm in listOf(60, 90, 120, 150, 180, 210)) {
                                drawContext.canvas.nativeCanvas.drawText(
                                    cm.toString(),
                                    rulerX - 6.dp.toPx(),
                                    y + 3.dp.toPx(),
                                    labelPaint
                                )
                            }
                        }

                        // Floor platform line (0 cm)
                        drawLine(
                            color = Color(0xFF64748B),
                            start = Offset(rulerX, floorY),
                            end = Offset(w - 8.dp.toPx(), floorY),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Live Crown-of-Head Height Crossbar aligned 1:1 with the standing figure's head
                        val crownY = cmToY(animatedHeightCm)
                        drawLine(
                            color = Color(0xFF0F172A),
                            start = Offset(rulerX - 3.dp.toPx(), crownY),
                            end = Offset(w - 8.dp.toPx(), crownY),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    val heightReadout = if (useMetricUnits) {
                        "${clampedHeight.roundToInt()}cm"
                    } else {
                        val totalIn = (clampedHeight / 2.54f).roundToInt()
                        "${totalIn / 12}'${totalIn % 12}\""
                    }
                    val weightReadout = if (useMetricUnits) {
                        "${weightKg.roundToInt()}kg"
                    } else {
                        "${(weightKg * 2.20462f).roundToInt()}lb"
                    }

                    // 3. Live floating height + weight readout pill at top-right (above 215 cm line)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF0F172A),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "$heightReadout • $weightReadout",
                            style = TabularNumbersStyle,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompactWidth = maxWidth < 360.dp
            if (isCompactWidth) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    silhouetteStage(
                        Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        controlsContent()
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left column: Height & Weight controls
                    Box(modifier = Modifier.weight(1.06f)) {
                        controlsContent()
                    }

                    // Right column: Photorealistic Human Figure + Mathematically Exact 0–215 cm Stadiometer
                    silhouetteStage(
                        Modifier
                            .weight(0.94f)
                            .height(232.dp)
                    )
                }
            }
        }

        val summaryHeightText = if (useMetricUnits) {
            "${clampedHeight.roundToInt()} cm"
        } else {
            val totalIn = (clampedHeight / 2.54f).roundToInt()
            "${totalIn / 12}' ${totalIn % 12}\""
        }
        val summaryWeightText = if (useMetricUnits) {
            "${weightKg.roundToInt()} kg"
        } else {
            "${(weightKg * 2.20462f).roundToInt()} lb"
        }

        // Clean, Calm Neutral Summary Strip (Zero jarring peach/orange/green alert boxes)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = InnerFrameSurface,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("live_biometric_frame_badge")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BMI ${snapshot.bmi}",
                    style = TabularNumbersStyle,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimarySlate,
                    maxLines = 1
                )
                Text(
                    text = "Calibrated to $summaryHeightText & $summaryWeightText",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondarySlate,
                    maxLines = 2,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
