package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AlarmDismissMission
import com.example.domain.CoachPersona
import com.example.domain.CoachPersonaCatalog
import com.example.domain.Sprint3IntelligenceEngine
import com.example.system.ApexNotificationScheduler
import com.example.system.TacticalAudioHaptics
import androidx.compose.runtime.CompositionLocalProvider
import com.example.system.WorkoutAlarmService
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.theme.ApexProtocolTheme
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

private val AlarmObsidianBg = Color(0xFF050608)
private val AlarmSurfaceDark = Color(0xFF0D1117)
private val AlarmBorderHairline = Color(0xFF1E232B)
private val AlarmRadarAmber = Color(0xFFFF9F0A)
private val AlarmSignalRed = Color(0xFFFF453A)
private val AlarmTelemetryWhite = Color(0xFFE6EDF3)
private val AlarmMutedSlate = Color(0xFF8B949E)

/**
 * Dedicated full-screen wake-up alarm Activity shown over the lockscreen when a Workout Alarm fires.
 * Displays live tabular clock (12h or 24h), escalating urgency banner, rotating hype lines,
 * and unmissable Start / Snooze / 2-Tap Accountability Dismiss controls.
 */
class WorkoutAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenWakeUp()

        val checkpointId = intent.getIntExtra(
            ApexNotificationScheduler.EXTRA_CHECKPOINT_ID,
            ApexNotificationScheduler.ID_WORKOUT_TIME
        )
        val timeLabel = intent.getStringExtra(WorkoutAlarmService.EXTRA_TIME_LABEL).orEmpty().ifBlank { "NOW" }
        val title = intent.getStringExtra(WorkoutAlarmService.EXTRA_TITLE).orEmpty().ifBlank { "Workout Alarm" }
        val body = intent.getStringExtra(WorkoutAlarmService.EXTRA_BODY).orEmpty().ifBlank {
            "Time for today's scheduled workout — get your first set started."
        }
        val snoozeMinutes = intent.getIntExtra(WorkoutAlarmService.EXTRA_SNOOZE_MINUTES, 10).coerceIn(5, 30)
        val attemptNumber = intent.getIntExtra(WorkoutAlarmService.EXTRA_ATTEMPT_NUMBER, 1)
            .coerceIn(1, ApexNotificationScheduler.MAX_PERSISTENT_NAG_ATTEMPTS)
        val use24HourClock = intent.getBooleanExtra(
            WorkoutAlarmService.EXTRA_USE_24_HOUR_CLOCK,
            ApexNotificationScheduler.isUse24HourClockInPrefs(this)
        )
        val requireConfirmDismiss = intent.getBooleanExtra(
            WorkoutAlarmService.EXTRA_REQUIRE_CONFIRM_DISMISS,
            ApexNotificationScheduler.isPersistentNagEnabledInPrefs(this)
        )
        val personaId = intent.getStringExtra(WorkoutAlarmService.EXTRA_PERSONA_ID)
            ?.takeIf { it.isNotBlank() }
            ?: ApexNotificationScheduler.getCoachPersonaInPrefs(this).id

        val dismissMission = ApexNotificationScheduler.getAlarmDismissMissionInPrefs(this)
        val alarmAppLanguage = AppLanguage.fromCode(
            ApexNotificationScheduler.getAppLanguageCodeInPrefs(this)
        )

        setContent {
            CompositionLocalProvider(LocalAppStrings provides stringsForLanguage(alarmAppLanguage)) {
                ApexProtocolTheme {
                val activeAlarm by WorkoutAlarmService.activeAlarm.collectAsState()
                var hadActiveSession by remember { mutableStateOf(activeAlarm != null) }
                LaunchedEffect(activeAlarm) {
                    if (activeAlarm != null) {
                        hadActiveSession = true
                    } else if (hadActiveSession) {
                        finish()
                    }
                }

                WorkoutAlarmScreen(
                    timeLabel = activeAlarm?.timeLabel ?: timeLabel,
                    title = activeAlarm?.title ?: title,
                    body = activeAlarm?.body ?: body,
                    snoozeMinutes = activeAlarm?.snoozeMinutes ?: snoozeMinutes,
                    attemptNumber = activeAlarm?.attemptNumber ?: attemptNumber,
                    use24HourClock = activeAlarm?.use24HourClock ?: use24HourClock,
                    requireConfirmDismiss = activeAlarm?.requireConfirmDismiss ?: requireConfirmDismiss,
                    personaId = activeAlarm?.personaId ?: personaId,
                    dismissMission = dismissMission,
                    onStartWorkout = {
                        ApexNotificationScheduler.cancelPendingFollowUpNags(this, checkpointId)
                        WorkoutAlarmService.stopRinging(this)
                        val launchIntent = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(EXTRA_OPEN_WORKOUT_FROM_ALARM, true)
                        }
                        startActivity(launchIntent)
                        finish()
                    },
                    onSnooze = {
                        WorkoutAlarmService.stopRinging(this)
                        ApexNotificationScheduler.scheduleSnoozeAlarm(
                            context = this,
                            checkpointId = checkpointId,
                            snoozeMinutes = activeAlarm?.snoozeMinutes ?: snoozeMinutes
                        )
                        finish()
                    },
                    onOpenReminders = {
                        ApexNotificationScheduler.cancelPendingFollowUpNags(this, checkpointId)
                        WorkoutAlarmService.stopRinging(this)
                        val launchIntent = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(EXTRA_OPEN_REMINDERS_FROM_ALARM, true)
                        }
                        startActivity(launchIntent)
                        finish()
                    },
                    onDismiss = {
                        ApexNotificationScheduler.cancelPendingFollowUpNags(this, checkpointId)
                        WorkoutAlarmService.stopRinging(this)
                        finish()
                    }
                )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun configureLockScreenWakeUp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    companion object {
        const val EXTRA_OPEN_WORKOUT_FROM_ALARM = "extra_open_workout_from_alarm"
        const val EXTRA_OPEN_REMINDERS_FROM_ALARM = "extra_open_reminders_from_alarm"
    }
}

@Composable
internal fun WorkoutAlarmScreen(
    timeLabel: String,
    title: String,
    body: String,
    snoozeMinutes: Int,
    attemptNumber: Int = 1,
    use24HourClock: Boolean = false,
    requireConfirmDismiss: Boolean = true,
    personaId: String = CoachPersona.MILITARY_DRILL.id,
    dismissMission: AlarmDismissMission = AlarmDismissMission.STANDARD_TAP,
    onStartWorkout: () -> Unit,
    onSnooze: () -> Unit,
    onOpenReminders: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val persona = remember(personaId) { CoachPersona.fromId(personaId) }
    val hypeLines = remember(persona) { CoachPersonaCatalog.alarmScreenHypeLines(persona) }
    val dismissNudge = remember(persona) { CoachPersonaCatalog.dismissGuardNudge(persona) }

    // Shake-to-Silence hardware accelerometer mission state
    val shakeTarget = Sprint3IntelligenceEngine.SHAKE_MISSION_TARGET_COUNT
    var shakeCount by remember(dismissMission) { mutableIntStateOf(0) }
    var sensorAvailable by remember { mutableStateOf(true) }

    // Wake-Up Math Mission state
    var mathChallenge by remember(dismissMission) {
        mutableStateOf(Sprint3IntelligenceEngine.generateWakeupMathChallenge())
    }
    var mathInput by remember(dismissMission) { mutableStateOf("") }
    var mathSolved by remember(dismissMission) { mutableStateOf(false) }
    var mathWrongFlash by remember { mutableStateOf(false) }

    val missionCompleted = when (dismissMission) {
        AlarmDismissMission.STANDARD_TAP -> true
        AlarmDismissMission.SHAKE_15 -> shakeCount >= shakeTarget
        AlarmDismissMission.MATH_SOLVE -> mathSolved
    }

    // Real hardware Accelerometer listener for Shake-to-Silence
    DisposableEffect(context, dismissMission) {
        if (dismissMission != AlarmDismissMission.SHAKE_15) {
            onDispose {}
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (sensorManager == null || accel == null) {
                sensorAvailable = false
                onDispose {}
            } else {
                var lastShakeMs = 0L
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        val vals = event?.values ?: return
                        if (vals.size < 3) return
                        val gX = vals[0] / SensorManager.GRAVITY_EARTH
                        val gY = vals[1] / SensorManager.GRAVITY_EARTH
                        val gZ = vals[2] / SensorManager.GRAVITY_EARTH
                        val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)
                        val now = System.currentTimeMillis()
                        if (gForce > 2.15f && now - lastShakeMs > 260L) {
                            lastShakeMs = now
                            if (shakeCount < shakeTarget) {
                                shakeCount += 1
                                TacticalAudioHaptics.triggerClickPulse(context)
                                if (shakeCount >= shakeTarget) {
                                    TacticalAudioHaptics.triggerSetLoggedPulse(context)
                                    onDismiss()
                                }
                            }
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
                onDispose {
                    sensorManager.unregisterListener(listener)
                }
            }
        }
    }

    val clockPattern = if (use24HourClock) "HH:mm" else "hh:mm a"
    var liveClock by remember(clockPattern) {
        mutableStateOf(SimpleDateFormat(clockPattern, Locale.US).format(Date()))
    }
    LaunchedEffect(clockPattern) {
        while (true) {
            liveClock = SimpleDateFormat(clockPattern, Locale.US).format(Date())
            delay(1000L)
        }
    }

    var hypeIndex by remember(persona) { mutableIntStateOf(0) }
    LaunchedEffect(persona) {
        while (true) {
            delay(3_800L)
            hypeIndex = (hypeIndex + 1) % hypeLines.size
        }
    }

    var dismissArmed by remember { mutableStateOf(false) }
    LaunchedEffect(dismissArmed) {
        if (dismissArmed) {
            delay(6_000L)
            dismissArmed = false
        }
    }

    // Never let system Back bypass active Shake/Math mission or leave alarm ringing invisibly.
    BackHandler(enabled = true) {
        if (!missionCompleted) {
            TacticalAudioHaptics.triggerClickPulse(context)
        } else if (!requireConfirmDismiss || dismissArmed) {
            onDismiss()
        } else {
            dismissArmed = true
        }
    }

    val accentColor = if (attemptNumber >= 2) AlarmSignalRed else AlarmRadarAmber
    val beaconText = when (attemptNumber) {
        2 -> "2ND CALL — NO EXCUSES • $timeLabel"
        3 -> "FINAL CALL — GET UP NOW • $timeLabel"
        else -> "WORKOUT ALARM • $timeLabel"
    }

    val pulseTransition = rememberInfiniteTransition(label = "alarm_beacon")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (attemptNumber >= 2) 450 else 650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alarm_beacon_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AlarmObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("screen_workout_alarm_ringing"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            // Top tactical alarm badge
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = AlarmSurfaceDark,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.75f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(pulseAlpha)
                            .background(accentColor, CircleShape)
                    )
                    Text(
                        text = beaconText,
                        fontFamily = JetBrainsMonoFamily,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                        color = accentColor
                    )
                }
            }

            // Active Coach Persona roleplay tag
            Text(
                text = "${persona.badgeTag} • ${persona.shortLabel.uppercase(Locale.US)}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = AlarmMutedSlate,
                modifier = Modifier.testTag("badge_alarm_persona")
            )

            // Center clock + mission block
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(68.dp)
                        .border(1.5.dp, accentColor.copy(alpha = pulseAlpha), CircleShape)
                        .background(AlarmSurfaceDark, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = "Ringing workout alarm",
                        tint = accentColor,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = liveClock,
                    fontFamily = JetBrainsMonoFamily,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AlarmTelemetryWhite,
                    letterSpacing = (-1.0).sp,
                    modifier = Modifier.testTag("text_alarm_live_clock")
                )

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = AlarmSurfaceDark,
                    border = BorderStroke(1.dp, AlarmBorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = title.uppercase(Locale.US),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = AlarmTelemetryWhite,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = body,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = AlarmMutedSlate,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Rotating persona hype ticker
                Text(
                    text = hypeLines[hypeIndex % hypeLines.size],
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = accentColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("text_alarm_hype_ticker")
                )
            }

            // Active Shake-to-Silence OR Wake-Up Math Mission Card
            if (dismissMission == AlarmDismissMission.SHAKE_15 && !missionCompleted) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = AlarmSurfaceDark,
                    border = BorderStroke(1.dp, AlarmRadarAmber.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_alarm_shake_mission")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "WAKE-UP MISSION: SHAKE PHONE TO SILENCE",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = AlarmRadarAmber
                        )
                        Text(
                            text = "$shakeCount / $shakeTarget SHAKES",
                            fontFamily = JetBrainsMonoFamily,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AlarmTelemetryWhite,
                            modifier = Modifier.testTag("text_shake_mission_counter")
                        )
                        LinearProgressIndicator(
                            progress = { (shakeCount.toFloat() / shakeTarget.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = AlarmRadarAmber,
                            trackColor = AlarmBorderHairline
                        )
                        if (!sensorAvailable) {
                            OutlinedButton(
                                onClick = {
                                    shakeCount = (shakeCount + 1).coerceAtMost(shakeTarget)
                                    TacticalAudioHaptics.triggerClickPulse(context)
                                    if (shakeCount >= shakeTarget) onDismiss()
                                },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, AlarmRadarAmber),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_shake_fallback_tap")
                            ) {
                                Text(
                                    text = "TAP TO REGISTER SHAKE ($shakeCount/$shakeTarget)",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AlarmRadarAmber
                                )
                            }
                        }
                    }
                }
            } else if (dismissMission == AlarmDismissMission.MATH_SOLVE && !missionCompleted) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = AlarmSurfaceDark,
                    border = BorderStroke(1.dp, if (mathWrongFlash) AlarmSignalRed else AlarmRadarAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_alarm_math_mission")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "WAKE-UP MISSION: SOLVE TO SILENCE",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = if (mathWrongFlash) AlarmSignalRed else AlarmRadarAmber
                        )
                        Text(
                            text = mathChallenge.prompt,
                            fontFamily = JetBrainsMonoFamily,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AlarmTelemetryWhite,
                            modifier = Modifier.testTag("text_math_mission_prompt")
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = AlarmObsidianBg,
                            border = BorderStroke(1.dp, AlarmBorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = mathInput.ifBlank { "TYPE ANSWER" },
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (mathInput.isBlank()) AlarmMutedSlate else AlarmRadarAmber,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                                    .testTag("text_math_mission_input")
                            )
                        }
                        val rows = listOf(
                            listOf("1", "2", "3", "4", "5"),
                            listOf("6", "7", "8", "9", "0")
                        )
                        rows.forEach { rowDigits ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowDigits.forEach { digit ->
                                    Surface(
                                        onClick = {
                                            mathWrongFlash = false
                                            if (mathInput.length < 4) {
                                                mathInput += digit
                                                TacticalAudioHaptics.triggerClickPulse(context)
                                            }
                                        },
                                        shape = RoundedCornerShape(4.dp),
                                        color = AlarmObsidianBg,
                                        border = BorderStroke(1.dp, AlarmBorderHairline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("btn_math_digit_$digit")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = digit,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AlarmTelemetryWhite
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    mathWrongFlash = false
                                    mathInput = mathInput.dropLast(1)
                                },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, AlarmBorderHairline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_math_backspace")
                            ) {
                                Text(
                                    text = strings.alarmClearCta,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AlarmMutedSlate
                                )
                            }
                            Button(
                                onClick = {
                                    if (Sprint3IntelligenceEngine.isValidMathAnswer(mathChallenge, mathInput)) {
                                        mathSolved = true
                                        mathWrongFlash = false
                                        TacticalAudioHaptics.triggerSetLoggedPulse(context)
                                        onDismiss()
                                    } else {
                                        mathWrongFlash = true
                                        mathInput = ""
                                        TacticalAudioHaptics.triggerClickPulse(context)
                                    }
                                },
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AlarmRadarAmber,
                                    contentColor = AlarmObsidianBg
                                ),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("btn_math_submit")
                            ) {
                                Text(
                                    text = strings.alarmVerifyAndStopCta,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // Bottom unmissable action buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartWorkout,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AlarmRadarAmber,
                        contentColor = AlarmObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("btn_alarm_start_workout")
                ) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = strings.alarmStartWorkoutCta,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                }

                OutlinedButton(
                    onClick = onSnooze,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, AlarmBorderHairline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AlarmSurfaceDark,
                        contentColor = AlarmTelemetryWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_alarm_snooze")
                ) {
                    Icon(
                        imageVector = Icons.Default.Snooze,
                        contentDescription = null,
                        tint = AlarmRadarAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = "${strings.alarmSnoozePrefix} $snoozeMinutes MIN",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }

                if (onOpenReminders != null && missionCompleted) {
                    TextButton(
                        onClick = onOpenReminders,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_alarm_open_reminders")
                    ) {
                        Text(
                            text = strings.alarmOpenRemindersCta,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AlarmTelemetryWhite.copy(alpha = 0.82f),
                            letterSpacing = 0.6.sp
                        )
                    }
                }

                if (missionCompleted) {
                    TextButton(
                        onClick = {
                            if (!requireConfirmDismiss || dismissArmed) {
                                onDismiss()
                            } else {
                                dismissArmed = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_alarm_dismiss")
                    ) {
                        Icon(
                            imageVector = if (dismissArmed) Icons.Default.Warning else Icons.Default.Close,
                            contentDescription = null,
                            tint = if (dismissArmed) AlarmSignalRed else AlarmMutedSlate,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = if (dismissArmed) {
                                strings.alarmConfirmStopCta
                            } else {
                                strings.alarmStopExitCta
                            },
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 13.sp,
                            fontWeight = if (dismissArmed) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (dismissArmed) AlarmSignalRed else AlarmMutedSlate,
                            letterSpacing = 0.6.sp
                        )
                    }

                    if (dismissArmed) {
                        Text(
                            text = dismissNudge,
                            fontSize = 12.sp,
                            color = AlarmRadarAmber,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("text_alarm_dismiss_nudge")
                        )
                    }
                }
            }
        }
    }
}
