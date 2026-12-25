package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.ApexRetentionEngines
import com.example.domain.BodyMeasurementEntry
import com.example.domain.StrengthCurvePoint
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber
import java.util.Locale
import kotlin.math.abs

/**
 * Interactive Per-Exercise Strength Curve Card (Epley Estimated 1RM over time).
 */
@Composable
fun StrengthCurveTrackerCard(
    strengthSeriesByExercise: Map<String, List<StrengthCurvePoint>>,
    useMetricUnits: Boolean,
    onLogManualStrengthPoint: (exerciseName: String, weightKg: Float, reps: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val exerciseKeys = remember(strengthSeriesByExercise) {
        strengthSeriesByExercise.keys.toList()
    }
    var selectedKey by rememberSaveable(exerciseKeys) {
        mutableStateOf(exerciseKeys.firstOrNull().orEmpty())
    }
    if (selectedKey !in exerciseKeys && exerciseKeys.isNotEmpty()) {
        selectedKey = exerciseKeys.first()
    }
    var showLogLiftDialog by remember { mutableStateOf(false) }

    if (showLogLiftDialog) {
        LogStrengthBenchmarkDialog(
            useMetricUnits = useMetricUnits,
            defaultExercise = if (selectedKey.isNotBlank()) ApexRetentionEngines.formatExerciseDisplayName(selectedKey) else "Bench Press",
            onSave = { name, weightKg, reps ->
                onLogManualStrengthPoint(name, weightKg, reps)
                showLogLiftDialog = false
            },
            onDismiss = { showLogLiftDialog = false }
        )
    }

    val weightUnit = if (useMetricUnits) "kg" else "lb"
    val factor = if (useMetricUnits) 1f else 2.20462f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_strength_curve_tracker")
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ShowChart,
                        contentDescription = "Strength Curve",
                        tint = TimerAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "STRENGTH CURVE (EST. 1RM)",
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = TextSecondarySlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { showLogLiftDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_log_strength_point")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Log strength lift",
                        tint = PrimaryActionBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Log Lift",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimarySlate
                    )
                }
            }

            if (exerciseKeys.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Log sets during any workout (or tap + Log Lift above) to watch your Bench, Squat, or Push-Up strength curve climb every week.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = TextSecondarySlate,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                // Exercise chip selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    exerciseKeys.forEach { key ->
                        val picked = key == selectedKey
                        Surface(
                            onClick = { selectedKey = key },
                            shape = RoundedCornerShape(8.dp),
                            color = if (picked) TextPrimarySlate else NeutralToggleTrack,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("chip_strength_ex_$key")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = ApexRetentionEngines.formatExerciseDisplayName(key),
                                    fontSize = 12.sp,
                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (picked) OnInvertedInk else TextPrimarySlate,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                val points = strengthSeriesByExercise[selectedKey].orEmpty()
                val latest = points.lastOrNull()
                val first = points.firstOrNull()
                val peak = points.maxByOrNull { it.estimated1RmKg }

                if (latest != null && first != null && peak != null) {
                    val deltaVal = (latest.estimated1RmKg - first.estimated1RmKg) * factor
                    val deltaSign = if (deltaVal >= 0f) "+" else ""
                    val isBodyweightReps = latest.weightKg <= 0f
                    val displayUnit = if (isBodyweightReps) "reps" else weightUnit
                    val latestDisplay = if (isBodyweightReps) "${latest.reps}" else String.format(Locale.US, "%.1f", latest.estimated1RmKg * factor)
                    val peakDisplay = if (isBodyweightReps) "${peak.reps}" else String.format(Locale.US, "%.1f", peak.estimated1RmKg * factor)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FramedStatCapsule(
                            label = "LATEST",
                            value = "$latestDisplay $displayUnit",
                            subTag = latest.dateIso,
                            modifier = Modifier.weight(1f)
                        )
                        FramedStatCapsule(
                            label = "ALL-TIME PEAK",
                            value = "$peakDisplay $displayUnit",
                            subTag = "${points.size} logged",
                            modifier = Modifier.weight(1f)
                        )
                        FramedStatCapsule(
                            label = "TREND",
                            value = if (isBodyweightReps) {
                                "${if (latest.reps - first.reps >= 0) "+" else ""}${latest.reps - first.reps}"
                            } else {
                                "$deltaSign${String.format(Locale.US, "%.1f", deltaVal)}"
                            },
                            subTag = displayUnit,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Native Canvas Tactical Trajectory Chart
                    val gridColor = CardBorderLight
                    val lineColor = TimerAmber
                    val dotFill = PrimaryActionBlue
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, InnerFrameBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .testTag("canvas_strength_curve_chart")
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 18.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            // 3 hairline horizontal reference grid lines
                            for (i in 0..2) {
                                val y = h * (i / 2f)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            val values = points.map { if (isBodyweightReps) it.reps.toFloat() else it.estimated1RmKg }
                            val minV = (values.minOrNull() ?: 0f)
                            val maxV = (values.maxOrNull() ?: 1f)
                            val range = (maxV - minV).let { if (it < 1f) 10f else it }

                            val coords = values.mapIndexed { idx, v ->
                                val x = if (values.size <= 1) w / 2f else (idx.toFloat() / (values.size - 1).toFloat()) * w
                                val norm = ((v - minV) / range).coerceIn(0f, 1f)
                                val y = h - (norm * h * 0.82f + h * 0.09f)
                                Offset(x, y)
                            }

                            if (coords.size >= 2) {
                                val path = Path().apply {
                                    moveTo(coords.first().x, coords.first().y)
                                    for (i in 1 until coords.size) {
                                        lineTo(coords[i].x, coords[i].y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = lineColor,
                                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }

                            coords.forEachIndexed { idx, pt ->
                                drawCircle(
                                    color = if (idx == coords.lastIndex) lineColor else dotFill,
                                    radius = if (idx == coords.lastIndex) 5.dp.toPx() else 3.5.dp.toPx(),
                                    center = pt
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Body Tape Measurements Tracker (Waist / Chest / Arms / Thighs + Waist-to-Height Ratio).
 */
@Composable
fun BodyTapeMeasurementsCard(
    entries: List<BodyMeasurementEntry>,
    heightCm: Float,
    useMetricUnits: Boolean,
    onAddMeasurement: (waistCm: Float, chestCm: Float, armsCm: Float, thighsCm: Float) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        val last = entries.firstOrNull()
        LogBodyTapeDialog(
            useMetricUnits = useMetricUnits,
            initialWaistCm = last?.waistCm ?: 84f,
            initialChestCm = last?.chestCm ?: 98f,
            initialArmsCm = last?.armsCm ?: 34f,
            initialThighsCm = last?.thighsCm ?: 56f,
            onSave = { w, c, a, t ->
                onAddMeasurement(w, c, a, t)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }

    val unit = if (useMetricUnits) "cm" else "in"
    val conv = if (useMetricUnits) 1f else 0.393701f
    fun fmt(cm: Float): String = if (cm <= 0f) "—" else String.format(Locale.US, "%.1f %s", cm * conv, unit)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_body_tape_measurements")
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Straighten,
                        contentDescription = "Body Tape Measurements",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "BODY TAPE MEASUREMENTS",
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = TextSecondarySlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { showDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_open_log_tape_dialog")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Log tape measurement",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Log Tape",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimarySlate
                    )
                }
            }

            if (entries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Body weight fluctuates with water. Log waist, chest, arms & thighs once every 2 weeks to prove fat loss & muscle growth even when the scale pauses.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = TextSecondarySlate,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                val latest = entries.first()
                val oldest = entries.last()
                val waistDelta = (latest.waistCm - oldest.waistCm) * conv
                val whtr = ApexRetentionEngines.computeWaistToHeightRatio(latest.waistCm, heightCm)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FramedStatCapsule(
                        label = "WAIST",
                        value = fmt(latest.waistCm),
                        subTag = if (entries.size > 1) {
                            "${if (waistDelta <= 0f) "" else "+"}${String.format(Locale.US, "%.1f", waistDelta)} $unit"
                        } else latest.dateIso,
                        modifier = Modifier.weight(1f)
                    )
                    FramedStatCapsule(
                        label = "CHEST",
                        value = fmt(latest.chestCm),
                        subTag = "upper",
                        modifier = Modifier.weight(1f)
                    )
                    FramedStatCapsule(
                        label = "ARMS",
                        value = fmt(latest.armsCm),
                        subTag = "flexed",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (whtr != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, InnerFrameBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Waist-to-Height Ratio (WHtR)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimarySlate
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.2f", whtr)} • ${ApexRetentionEngines.waistToHeightCategory(whtr)}",
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                color = if (whtr < 0.50f) EmeraldSuccess else TimerAmber
                            )
                        }
                    }
                }

                entries.take(3).forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider(color = SubtleDivider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.dateIso,
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimarySlate
                            )
                            Text(
                                text = "W ${fmt(row.waistCm)}  •  C ${fmt(row.chestCm)}  •  A ${fmt(row.armsCm)}  •  T ${fmt(row.thighsCm)}",
                                fontSize = 11.sp,
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                color = TextSecondarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onDeleteMeasurement(row.id) },
                            modifier = Modifier.testTag("btn_delete_tape_${row.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete measurement from ${row.dateIso}",
                                tint = TextSecondarySlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogStrengthBenchmarkDialog(
    useMetricUnits: Boolean,
    defaultExercise: String,
    onSave: (exerciseName: String, weightKg: Float, reps: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var exerciseName by remember { mutableStateOf(defaultExercise) }
    var weightText by remember { mutableStateOf(if (useMetricUnits) "60" else "135") }
    var repsText by remember { mutableStateOf("8") }
    val unitLabel = if (useMetricUnits) "kg" else "lb"

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .testTag("dialog_log_strength_point")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Log Strength Benchmark",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimarySlate
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondarySlate)
                    }
                }
                OutlinedTextField(
                    value = exerciseName,
                    onValueChange = { exerciseName = it.take(36) },
                    label = { Text("Exercise (e.g. Bench Press, Squat)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_strength_exercise")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                        label = { Text("Weight ($unitLabel)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_strength_weight")
                    )
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Reps") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_strength_reps")
                    )
                }
                Button(
                    onClick = {
                        val rawW = weightText.toFloatOrNull() ?: 0f
                        val kg = if (useMetricUnits) rawW else rawW / 2.20462f
                        val reps = (repsText.toIntOrNull() ?: 1).coerceAtLeast(1)
                        onSave(exerciseName.trim().ifBlank { "Bench Press" }, kg, reps)
                    },
                    enabled = exerciseName.trim().isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryActionBlue, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_confirm_strength_point")
                ) {
                    Text(
                        text = "SAVE TO STRENGTH CURVE",
                        fontSize = 12.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LogBodyTapeDialog(
    useMetricUnits: Boolean,
    initialWaistCm: Float,
    initialChestCm: Float,
    initialArmsCm: Float,
    initialThighsCm: Float,
    onSave: (waistCm: Float, chestCm: Float, armsCm: Float, thighsCm: Float) -> Unit,
    onDismiss: () -> Unit
) {
    val conv = if (useMetricUnits) 1f else 0.393701f
    val unit = if (useMetricUnits) "cm" else "in"
    fun initStr(v: Float): String = if (v <= 0f) "" else String.format(Locale.US, "%.1f", v * conv)

    var waistText by remember { mutableStateOf(initStr(initialWaistCm)) }
    var chestText by remember { mutableStateOf(initStr(initialChestCm)) }
    var armsText by remember { mutableStateOf(initStr(initialArmsCm)) }
    var thighsText by remember { mutableStateOf(initStr(initialThighsCm)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .testTag("dialog_log_body_tape")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Log Body Tape ($unit)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimarySlate
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondarySlate)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = waistText,
                        onValueChange = { waistText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Waist ($unit)*") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_tape_waist")
                    )
                    OutlinedTextField(
                        value = chestText,
                        onValueChange = { chestText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Chest ($unit)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_tape_chest")
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = armsText,
                        onValueChange = { armsText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Arms ($unit)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_tape_arms")
                    )
                    OutlinedTextField(
                        value = thighsText,
                        onValueChange = { thighsText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Thighs ($unit)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_tape_thighs")
                    )
                }

                val waistParsed = waistText.toFloatOrNull() ?: 0f
                Button(
                    onClick = {
                        fun toCm(raw: String): Float {
                            val v = raw.toFloatOrNull() ?: 0f
                            return if (useMetricUnits) v else v / 0.393701f
                        }
                        onSave(
                            toCm(waistText),
                            toCm(chestText),
                            toCm(armsText),
                            toCm(thighsText)
                        )
                    },
                    enabled = abs(waistParsed) > 10f,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_confirm_body_tape")
                ) {
                    Text(
                        text = "SAVE MEASUREMENTS",
                        fontSize = 12.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
