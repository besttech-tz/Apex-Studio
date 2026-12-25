package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.PlateCalculationResult
import com.example.domain.WorkoutPerformanceEngine
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessLight
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TabularNumbersStyle
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import kotlin.math.abs
import kotlin.math.roundToInt

private const val KG_TO_LB_FACTOR = 2.2046226f

@Composable
fun PlateCalculatorAndWarmupDialog(
    exerciseName: String,
    initialWeightKg: Float,
    useMetricUnits: Boolean,
    onApplyWeightKg: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val barOptions = remember(useMetricUnits) {
        if (useMetricUnits) {
            listOf(20f to "20 kg Olympic", 15f to "15 kg Women", 10f to "10 kg EZ")
        } else {
            listOf(45f to "45 lb Olympic", 35f to "35 lb Women", 25f to "25 lb EZ")
        }
    }
    val stepIncrement = if (useMetricUnits) 2.5f else 5f
    val unitLabel = if (useMetricUnits) "kg" else "lb"

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Plates, 1 = Warm-Up Ramp
    var selectedBarWeight by remember(useMetricUnits) { mutableFloatStateOf(barOptions.first().first) }
    var targetDisplayWeight by remember(initialWeightKg, useMetricUnits) {
        val converted = if (useMetricUnits) initialWeightKg else initialWeightKg * KG_TO_LB_FACTOR
        val snapped = ((converted / stepIncrement).roundToInt() * stepIncrement)
            .coerceAtLeast(barOptions.first().first)
        mutableFloatStateOf(snapped)
    }
    var checkedWarmupSteps by remember { mutableStateOf(setOf<Int>()) }

    val plateResult = remember(targetDisplayWeight, selectedBarWeight, useMetricUnits) {
        WorkoutPerformanceEngine.calculateBarbellPlates(
            targetTotalWeight = targetDisplayWeight,
            barWeight = selectedBarWeight,
            useMetricUnits = useMetricUnits
        )
    }
    val warmupSteps = remember(targetDisplayWeight, selectedBarWeight, useMetricUnits) {
        WorkoutPerformanceEngine.buildWarmupRamp(
            workingTotalWeight = targetDisplayWeight,
            barWeight = selectedBarWeight,
            useMetricUnits = useMetricUnits
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("dialog_plate_calculator_warmup")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BARBELL TOOLS",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondarySlate,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = exerciseName,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimarySlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_close_plate_calculator")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close barbell tools",
                            tint = TextSecondarySlate
                        )
                    }
                }

                // Segmented 2-Tab Switcher
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NeutralToggleTrack,
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            0 to "Plate Loader",
                            1 to "Warm-Up Ramp"
                        ).forEach { (idx, label) ->
                            val active = selectedTab == idx
                            Surface(
                                onClick = { selectedTab = idx },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) TextPrimarySlate else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(if (idx == 0) "tab_plate_loader" else "tab_warmup_ramp")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) OnInvertedInk else TextPrimarySlate
                                    )
                                }
                            }
                        }
                    }
                }

                // Target Working Weight Stepper (Shared across both tabs)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                targetDisplayWeight = (targetDisplayWeight - stepIncrement)
                                    .coerceAtLeast(selectedBarWeight)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = PureWhiteCard,
                            border = BorderStroke(1.dp, CardBorderLight),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_plate_weight_minus")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease weight",
                                    tint = TextPrimarySlate
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "WORKING TOTAL",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondarySlate,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = "${formatCleanNumber(targetDisplayWeight)} $unitLabel",
                                fontFamily = JetBrainsMonoFamily,
                                style = TabularNumbersStyle,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimarySlate,
                                modifier = Modifier.testTag("text_plate_target_total")
                            )
                        }

                        Surface(
                            onClick = {
                                targetDisplayWeight = (targetDisplayWeight + stepIncrement)
                                    .coerceAtMost(if (useMetricUnits) 300f else 660f)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = PureWhiteCard,
                            border = BorderStroke(1.dp, CardBorderLight),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_plate_weight_plus")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase weight",
                                    tint = TextPrimarySlate
                                )
                            }
                        }
                    }
                }

                if (selectedTab == 0) {
                    // Bar Weight Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        barOptions.forEach { (barW, label) ->
                            val selected = abs(selectedBarWeight - barW) < 0.1f
                            Surface(
                                onClick = {
                                    selectedBarWeight = barW
                                    if (targetDisplayWeight < barW) targetDisplayWeight = barW
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) TextPrimarySlate else InnerFrameSurface,
                                border = BorderStroke(1.dp, if (selected) TextPrimarySlate else InnerFrameBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("chip_bar_weight_${barW.roundToInt()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) OnInvertedInk else TextPrimarySlate,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Visual Barbell Sleeve Graphic
                    BarbellVisualGraphic(
                        plateResult = plateResult,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                    )

                    // Exact Per-Side Breakdown
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, InnerFrameBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LOAD PER SIDE",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondarySlate
                                )
                                Text(
                                    text = "${formatCleanNumber(plateResult.perSideLoad)} $unitLabel / side",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = TabularNumbersStyle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimarySlate
                                )
                            }

                            if (plateResult.platesPerSide.isEmpty()) {
                                Text(
                                    text = "Empty bar only (${formatCleanNumber(plateResult.barWeight)} $unitLabel) — add weight above to see plates.",
                                    fontSize = 13.sp,
                                    color = TextSecondarySlate
                                )
                            } else {
                                plateResult.platesPerSide.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(item.spec.colorHex))
                                            )
                                            Text(
                                                text = "${item.spec.label} $unitLabel plate",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextPrimarySlate
                                            )
                                        }
                                        Text(
                                            text = "×${item.countPerSide} each side",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = TabularNumbersStyle,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimarySlate
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Warm-Up Ramp Checklist
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        warmupSteps.forEach { step ->
                            val isChecked = step.stepIndex in checkedWarmupSteps
                            val stepPlates = remember(step.loadValue, selectedBarWeight, useMetricUnits) {
                                WorkoutPerformanceEngine.calculateBarbellPlates(
                                    targetTotalWeight = step.loadValue,
                                    barWeight = selectedBarWeight,
                                    useMetricUnits = useMetricUnits
                                )
                            }
                            Surface(
                                onClick = {
                                    checkedWarmupSteps = if (isChecked) {
                                        checkedWarmupSteps - step.stepIndex
                                    } else {
                                        checkedWarmupSteps + step.stepIndex
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isChecked) EmeraldSuccessLight else InnerFrameSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isChecked) EmeraldSuccess else InnerFrameBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 60.dp)
                                    .testTag("warmup_step_${step.stepIndex}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isChecked) EmeraldSuccess else NeutralToggleTrack
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isChecked) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Warm-up done",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = "${step.stepIndex}",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimarySlate
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "${step.label} • ${step.percentLabel}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimarySlate
                                            )
                                            Text(
                                                text = stepPlates.formatPerSideSummary(),
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                color = TextSecondarySlate,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${formatCleanNumber(step.loadValue)} ${step.unitLabel} × ${step.repsTarget}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = TabularNumbersStyle,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TextPrimarySlate
                                    )
                                }
                            }
                        }

                        // Working Set Anchor Row
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TextPrimarySlate,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Whatshot,
                                        contentDescription = null,
                                        tint = OnInvertedInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "WORKING SET (100%)",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OnInvertedInk
                                    )
                                }
                                Text(
                                    text = "${formatCleanNumber(plateResult.achievableTotal)} $unitLabel",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = TabularNumbersStyle,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = OnInvertedInk
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = SubtleDivider)

                // Apply Weight Action CTA
                Surface(
                    onClick = {
                        val weightInKg = if (useMetricUnits) {
                            plateResult.achievableTotal
                        } else {
                            plateResult.achievableTotal / KG_TO_LB_FACTOR
                        }
                        onApplyWeightKg(weightInKg)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = PrimaryActionBlue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_apply_plate_weight")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Use ${formatCleanNumber(plateResult.achievableTotal)} $unitLabel for Active Set",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarbellVisualGraphic(
    plateResult: PlateCalculationResult,
    modifier: Modifier = Modifier
) {
    val frameBg = InnerFrameSurface
    val frameBorder = InnerFrameBorder
    val steelBarColor = Color(0xFF64748B)
    val collarColor = Color(0xFF94A3B8)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = frameBg,
        border = BorderStroke(1.dp, frameBorder),
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            val cy = size.height / 2f
            val barThickness = 10.dp.toPx()
            // Main steel barbell shaft
            drawRoundRect(
                color = steelBarColor,
                topLeft = Offset(0f, cy - barThickness / 2f),
                size = Size(size.width, barThickness),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Center knurling subtle highlight
            val knurlWidth = size.width * 0.24f
            drawRect(
                color = collarColor.copy(alpha = 0.45f),
                topLeft = Offset((size.width - knurlWidth) / 2f, cy - barThickness / 2f),
                size = Size(knurlWidth, barThickness)
            )

            // Inner sleeve collars (left and right)
            val collarWidth = 7.dp.toPx()
            val collarHeight = 24.dp.toPx()
            val leftCollarX = size.width * 0.28f
            val rightCollarX = size.width * 0.72f - collarWidth
            drawRoundRect(
                color = collarColor,
                topLeft = Offset(leftCollarX, cy - collarHeight / 2f),
                size = Size(collarWidth, collarHeight),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRoundRect(
                color = collarColor,
                topLeft = Offset(rightCollarX, cy - collarHeight / 2f),
                size = Size(collarWidth, collarHeight),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )

            // Expand plates list into individual plates per side (max 8 drawn per side)
            val expandedPlates = plateResult.platesPerSide
                .flatMap { pc -> List(pc.countPerSide) { pc.spec } }
                .take(8)

            val plateWidth = 10.dp.toPx()
            val plateGap = 2.dp.toPx()
            val maxPlateHeight = size.height * 0.92f

            expandedPlates.forEachIndexed { idx, spec ->
                val h = maxPlateHeight * spec.heightRatio
                val top = cy - h / 2f
                val plateColor = Color(spec.colorHex)
                val offset = idx * (plateWidth + plateGap)

                // Left sleeve (growing outward to the left)
                val leftX = leftCollarX - plateGap - plateWidth - offset
                if (leftX >= 0f) {
                    drawRoundRect(
                        color = plateColor,
                        topLeft = Offset(leftX, top),
                        size = Size(plateWidth, h),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }

                // Right sleeve (growing outward to the right)
                val rightX = rightCollarX + collarWidth + plateGap + offset
                if (rightX + plateWidth <= size.width) {
                    drawRoundRect(
                        color = plateColor,
                        topLeft = Offset(rightX, top),
                        size = Size(plateWidth, h),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            }
        }
    }
}

private fun formatCleanNumber(value: Float): String {
    return if (abs(value - value.roundToInt()) < 0.05f) {
        value.roundToInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", value)
    }
}
