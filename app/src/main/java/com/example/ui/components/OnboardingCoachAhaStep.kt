package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.ApexMonetizationEngine
import com.example.domain.CoachPersona
import com.example.domain.CoachPersonaCatalog
import com.example.domain.CoachVoiceGender
import com.example.system.ExpressiveCoachVoiceEngine
import com.example.system.TacticalAudioHaptics
import com.example.system.VoicePlaybackState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.OutfitDisplayFamily
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate

/**
 * Onboarding Step 5:
 * Welcoming, 100% lock-free coach voice picker during onboarding.
 * Shows only the user's available coaches with zero Pro padlocks, zero paywall friction,
 * and pre-warmed neural voice previews that match the displayed quote word-for-word.
 */
@Composable
fun OnboardingCoachAhaStep(
    userFirstName: String,
    selectedPersona: CoachPersona,
    selectedVoiceGender: CoachVoiceGender,
    onSelectPersona: (CoachPersona) -> Unit,
    onSelectVoiceGender: (CoachVoiceGender) -> Unit,
    onPreviewPersonaVoice: (CoachPersona, CoachVoiceGender) -> Unit,
    isProUnlocked: Boolean = false,
    @Suppress("UNUSED_PARAMETER")
    onLockedPersonaTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val playbackState by TacticalAudioHaptics.voicePlaybackState.collectAsStateWithLifecycle()
    val isPreparing = playbackState == VoicePlaybackState.PREPARING
    val isSpeaking = playbackState == VoicePlaybackState.SPEAKING
    val isVoiceActive = isPreparing || isSpeaking

    // Only present available coaches during onboarding — never confront new users with Pro locks
    // before they have even finished setting up their plan.
    val availablePersonas = remember(isProUnlocked) {
        if (isProUnlocked) {
            CoachPersona.entries.toList()
        } else {
            CoachPersona.entries.filter { it in ApexMonetizationEngine.FREE_COACH_PERSONAS }
        }
    }

    val activePersona = remember(selectedPersona, availablePersonas) {
        if (selectedPersona in availablePersonas) selectedPersona else availablePersonas.first()
    }

    // Quietly pre-warm onboarding preview audio into the local WAV cache so tapping Play is instant
    LaunchedEffect(availablePersonas, selectedVoiceGender, userFirstName) {
        ExpressiveCoachVoiceEngine.prefetchPreviewVoices(
            context = context,
            personas = availablePersonas,
            gender = selectedVoiceGender,
            userName = userFirstName
        )
    }

    val previewQuote = remember(activePersona, userFirstName) {
        CoachPersonaCatalog.onboardingPreviewLine(activePersona, userFirstName)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("onboarding_hear_coach_step"),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Editorial Step Header
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = strings.onboardingCoachVoiceEyebrow,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = PrimaryActionBlue
            )
            Text(
                text = strings.onboardingCoachVoiceTitle,
                fontFamily = OutfitDisplayFamily,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimarySlate,
                lineHeight = 31.sp
            )
            Text(
                text = strings.onboardingCoachVoiceSubtitle,
                fontSize = 13.5.sp,
                color = TextSecondarySlate,
                lineHeight = 19.sp
            )
        }

        // Theme-Unified Live Audio Preview Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PureWhiteCard,
            border = BorderStroke(
                width = if (isVoiceActive) 1.5.dp else 1.dp,
                color = if (isVoiceActive) PrimaryActionBlue else CardBorderLight
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = "Active Coach Persona",
                            tint = PrimaryActionBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = activePersona.badgeTag,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = PrimaryActionBlue
                        )
                    }

                    CoachVoiceEqualizerBars(isActive = isSpeaking)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, SubtleDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"$previewQuote\"",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimarySlate,
                        lineHeight = 21.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Text(
                    text = "EXPRESSIVE HUMAN VOICE • CACHED OFFLINE",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                    color = TextSecondarySlate
                )

                Button(
                    onClick = {
                        onPreviewPersonaVoice(activePersona, selectedVoiceGender)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryActionBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_onboarding_hear_coach_live")
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Default.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Play Live Coach Voice",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isPreparing -> "PREPARING VOICE..."
                            isSpeaking -> "PLAYING LIVE VOICE..."
                            else -> "HEAR ${activePersona.shortLabel.uppercase()} COACH LIVE"
                        },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = Color.White
                    )
                }
            }
        }

        // Voice Gender Switcher (Auto | Male | Female)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "VOICE TIMBRE",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = TextSecondarySlate
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NeutralToggleTrack,
                border = BorderStroke(1.dp, CardBorderLight)
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(
                        CoachVoiceGender.AUTO,
                        CoachVoiceGender.MALE,
                        CoachVoiceGender.FEMALE
                    ).forEach { gender ->
                        val isSelected = selectedVoiceGender == gender
                        Surface(
                            onClick = {
                                onSelectVoiceGender(gender)
                                onPreviewPersonaVoice(activePersona, gender)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) TextPrimarySlate else Color.Transparent,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("onboarding_voice_gender_${gender.id.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = gender.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) OnInvertedInk else TextPrimarySlate
                                )
                            }
                        }
                    }
                }
            }
        }

        // Clean, Lock-Free Coaching Style Picker
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            availablePersonas.forEach { persona ->
                val isSelected = persona == activePersona

                Surface(
                    onClick = {
                        onSelectPersona(persona)
                        onPreviewPersonaVoice(persona, selectedVoiceGender)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) PrimaryActionBlue else CardBorderLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 64.dp)
                        .testTag("onboarding_persona_${persona.id.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) PrimaryActionBlue else NeutralToggleTrack,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.Check else Icons.Default.PlayArrow,
                                    contentDescription = if (isSelected) "Selected" else "Hear ${persona.title}",
                                    tint = if (isSelected) Color.White else TextPrimarySlate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = persona.title,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimarySlate
                            )
                            Text(
                                text = persona.subtitle,
                                fontSize = 12.sp,
                                color = TextSecondarySlate,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = NeutralToggleTrack,
            border = BorderStroke(1.dp, SubtleDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "You can adjust your coaching style, voice tone, or audio settings anytime later in Settings.",
                fontSize = 11.5.sp,
                color = TextSecondarySlate,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun CoachVoiceEqualizerBars(isActive: Boolean) {
    val transition = rememberInfiniteTransition(label = "voice_eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_phase"
    )
    val baseHeights = listOf(0.35f, 0.75f, 0.5f, 1.0f, 0.65f, 0.85f, 0.4f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.height(18.dp)
    ) {
        baseHeights.forEachIndexed { idx, base ->
            val factor = if (isActive) {
                val wave = if (idx % 2 == 0) phase else (1f - phase)
                (0.28f + (base * 0.72f * wave)).coerceIn(0.22f, 1f)
            } else {
                0.24f
            }
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((18f * factor).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isActive) PrimaryActionBlue else TextSecondarySlate.copy(alpha = 0.45f))
            )
        }
    }
}
