package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.ApexBillingPlanOption
import com.example.domain.ApexPlanTier
import com.example.domain.ApexProFeatureGate
import com.example.system.ApexBillingUiState
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessLight
import com.example.ui.theme.HomeBackground
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OutfitDisplayFamily
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.TimerAmber
import com.example.ui.theme.TimerAmberLight
import com.example.ui.theme.SubtleDivider
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate

private val PaywallCanvasObsidian: Color get() = HomeBackground
private val PaywallCardSurface: Color get() = PureWhiteCard
private val PaywallCardBorder: Color get() = CardBorderLight
private val PaywallInkPrimary: Color get() = TextPrimarySlate
private val PaywallInkMuted: Color get() = TextSecondarySlate

/**
 * Full-bleed, respectful Soft Paywall for Apex Coach Pro.
 * Features transparent pricing (Monthly, Annual with 7-day trial, Founder Lifetime),
 * Restore Purchases, Google Play terms disclosure, and an always-visible "Continue Free" exit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApexProPaywallDialog(
    userFirstName: String,
    activeTier: ApexPlanTier,
    billingState: ApexBillingUiState,
    highlightedFeature: ApexProFeatureGate? = null,
    isFromOnboarding: Boolean = false,
    onSelectPlanAndPurchase: (ApexBillingPlanOption) -> Unit,
    onRestorePurchases: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedOption by rememberSaveable { mutableStateOf(ApexBillingPlanOption.YEARLY) }
    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler { onDismiss() }

        Surface(
            color = PaywallCanvasObsidian,
            modifier = Modifier
                .fillMaxSize()
                .testTag("apex_pro_paywall_dialog")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Bar with Immediate Honest Exit
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = TimerAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, TimerAmber.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "APEX COACH PRO",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = TimerAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_paywall_continue_free")
                        ) {
                            Text(
                                text = if (isFromOnboarding) strings.paywallContinueFree else strings.paywallNotNow,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PaywallInkMuted
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("btn_paywall_close")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Pro upgrade",
                                tint = PaywallInkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    val greetingPrefix = userFirstName.trim().takeIf { it.isNotBlank() }?.let { "$it, " } ?: ""
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isFromOnboarding) {
                                "$greetingPrefix${strings.paywallOnboardingHeadline}"
                            } else {
                                strings.paywallDefaultHeadline
                            },
                            fontFamily = OutfitDisplayFamily,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PaywallInkPrimary,
                            lineHeight = 31.sp
                        )
                        Text(
                            text = highlightedFeature?.benefitLine
                                ?: strings.paywallDefaultSubhead,
                            fontSize = 13.5.sp,
                            color = PaywallInkMuted,
                            lineHeight = 19.sp
                        )
                    }

                    // Active Entitlement Confirmation Banner
                    if (activeTier.isPro) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSuccessLight,
                            border = BorderStroke(1.dp, EmeraldSuccess),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Pro Active",
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "${activeTier.displayTitle.uppercase()} ACTIVE",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldSuccess
                                    )
                                    Text(
                                        text = "All Pro personas, alarm missions, and analytics are unlocked.",
                                        fontSize = 12.sp,
                                        color = PaywallInkPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Clean Borderless Trust Reassurance Strip (Zero mini-box clutter)
                    val primaryTrust = when (selectedOption) {
                        ApexBillingPlanOption.YEARLY -> "$0 Due Today"
                        ApexBillingPlanOption.LIFETIME -> "Pay Once Forever"
                        ApexBillingPlanOption.MONTHLY -> "Cancel Anytime"
                    }
                    val secondaryTrust = when (selectedOption) {
                        ApexBillingPlanOption.YEARLY -> "Cancel Anytime"
                        ApexBillingPlanOption.LIFETIME -> "No Subscription"
                        ApexBillingPlanOption.MONTHLY -> "No Account Needed"
                    }
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paywall_trust_strip"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = primaryTrust,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccess
                        )
                        Text(
                            text = "•",
                            fontSize = 11.sp,
                            color = PaywallInkMuted.copy(alpha = 0.5f)
                        )
                        Text(
                            text = secondaryTrust,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PaywallInkMuted
                        )
                        Text(
                            text = "•",
                            fontSize = 11.sp,
                            color = PaywallInkMuted.copy(alpha = 0.5f)
                        )
                        Text(
                            text = "100% Offline",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PaywallInkMuted
                        )
                    }

                    // Visual 7-Day Free Trial Timeline (Proven High-Trust Transparency Pattern)
                    if (selectedOption == ApexBillingPlanOption.YEARLY && !activeTier.isPro) {
                        VisualSevenDayTrialTimelineCard()
                    }

                    // 3 Transparent Plan Cards (Annual Trial | Founder Lifetime | Monthly)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ApexBillingPlanOption.entries.forEach { option ->
                            val isSelected = selectedOption == option
                            val resolved = billingState.offers[option]
                            val priceText = resolved?.formattedPrice ?: option.fallbackPriceLabel
                            val noteText = resolved?.billingNote ?: option.fallbackBillingNote
                            val isHighlighted = option == ApexBillingPlanOption.YEARLY

                            Surface(
                                onClick = { selectedOption = option },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) InnerFrameSurface else PaywallCardSurface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = when {
                                        isSelected -> TimerAmber
                                        isHighlighted -> TextSecondarySlate.copy(alpha = 0.45f)
                                        else -> PaywallCardBorder
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 68.dp)
                                    .testTag("paywall_plan_${option.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                            Text(
                                                text = option.title,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PaywallInkPrimary
                                            )
                                            option.badgeText?.let { badge ->
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = if (option == ApexBillingPlanOption.YEARLY) {
                                                        TimerAmber
                                                    } else {
                                                        NeutralToggleTrack
                                                    }
                                                ) {
                                                    Text(
                                                        text = badge,
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = 0.4.sp,
                                                        color = if (option == ApexBillingPlanOption.YEARLY) {
                                                            Color(0xFF0A0D12)
                                                        } else {
                                                            PaywallInkPrimary
                                                        },
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = priceText,
                                            fontFamily = JetBrainsMonoFamily,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSelected) TimerAmber else PaywallInkPrimary
                                        )
                                    }

                                    Text(
                                        text = noteText,
                                        fontSize = 12.sp,
                                        color = PaywallInkMuted
                                    )
                                }
                            }
                        }
                    }

                    // Pro Feature Checklist
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PaywallCardSurface,
                        border = BorderStroke(1.dp, PaywallCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.paywallIncludedHeader,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                color = PaywallInkMuted
                            )
                            ApexProFeatureGate.entries.forEach { gate ->
                                val isFeatureFocus = gate == highlightedFeature
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isFeatureFocus) TimerAmber else PrimaryActionBlue,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = gate.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFeatureFocus) TimerAmber else PaywallInkPrimary
                                        )
                                        Text(
                                            text = gate.benefitLine,
                                            fontSize = 11.5.sp,
                                            color = PaywallInkMuted,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Live Billing Feedback Banner
                    billingState.statusMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TimerAmberLight,
                            border = BorderStroke(1.dp, TimerAmber.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                fontSize = 12.sp,
                                color = PaywallInkPrimary,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Pinned Checkout Footer with Clear Play Terms Disclosure
                Surface(
                    color = PaywallCardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(color = PaywallCardBorder)

                        Button(
                            onClick = { onSelectPlanAndPurchase(selectedOption) },
                            enabled = !activeTier.isPro,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TimerAmber,
                                contentColor = Color(0xFF0A0D12),
                                disabledContainerColor = NeutralToggleTrack,
                                disabledContentColor = PaywallInkMuted
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("btn_paywall_primary_cta")
                        ) {
                            Text(
                                text = if (activeTier.isPro) strings.paywallProActiveCta else selectedOption.ctaLabel,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            TextButton(
                                onClick = onRestorePurchases,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btn_paywall_restore_purchases")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = strings.paywallRestorePurchases,
                                    tint = PaywallInkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.paywallRestorePurchases,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PaywallInkMuted,
                                    maxLines = 1
                                )
                            }

                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = strings.paywallStayFree,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = PaywallInkMuted,
                                    maxLines = 1
                                )
                            }
                        }

                        Text(
                            text = strings.paywallTermsDisclaimer,
                            fontSize = 10.5.sp,
                            color = PaywallInkMuted.copy(alpha = 0.8f),
                            lineHeight = 14.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun VisualSevenDayTrialTimelineCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PaywallCardSurface,
        border = BorderStroke(1.dp, PaywallCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_paywall_trial_timeline")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "HOW YOUR 7-DAY FREE TRIAL WORKS",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = PaywallInkMuted
            )

            val steps = listOf(
                Triple(
                    Icons.Default.LockOpen,
                    "Today — Full Access ($0)",
                    "Instant access to all 5 human voice coaches, auto-scaled meal plans, and recovery analytics."
                ),
                Triple(
                    Icons.Default.NotificationsActive,
                    "Day 5 — Friendly Reminder",
                    "We notify you 2 days before your trial ends. Cancel in 2 taps in Google Play anytime."
                ),
                Triple(
                    Icons.Default.Verified,
                    "Day 7 — Annual Plan ($0.08/day)",
                    "Only billed if you love your results. Stay fully offline with zero hidden fees."
                )
            )

            steps.forEachIndexed { idx, (icon, title, detail) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (idx == 0) TimerAmber.copy(alpha = 0.18f) else NeutralToggleTrack,
                            border = BorderStroke(1.dp, if (idx == 0) TimerAmber else PaywallCardBorder),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (idx == 0) TimerAmber else PaywallInkPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        if (idx < steps.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .height(22.dp)
                                    .background(PaywallCardBorder)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (idx == 0) TimerAmber else PaywallInkPrimary
                        )
                        Text(
                            text = detail,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = PaywallInkMuted
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean membership status & upgrade card displayed inside Settings (PlanCalibrationHubScreen).
 */
@Composable
fun SettingsProMembershipCard(
    activeTier: ApexPlanTier,
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, if (activeTier.isPro) TimerAmber else CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_pro_membership_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (activeTier.isPro) TimerAmber.copy(alpha = 0.16f) else NeutralToggleTrack,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (activeTier.isPro) Icons.Default.Verified else Icons.Default.WorkspacePremium,
                                contentDescription = "Membership Tier",
                                tint = if (activeTier.isPro) TimerAmber else TextPrimarySlate,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = activeTier.displayTitle,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimarySlate
                        )
                        Text(
                            text = if (activeTier.isPro) {
                                "All 5 coach voices, alarm missions & analytics unlocked"
                            } else {
                                "Unlock all 5 coach voices, Shake/Math alarms & recovery heatmap"
                            },
                            fontSize = 12.sp,
                            color = TextSecondarySlate,
                            lineHeight = 16.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (activeTier.isPro) TimerAmber else NeutralToggleTrack
                ) {
                    Text(
                        text = activeTier.shortBadge,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (activeTier.isPro) Color(0xFF0A0D12) else TextSecondarySlate,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = SubtleDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!activeTier.isPro) {
                    Button(
                        onClick = onOpenPaywall,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryActionBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_settings_upgrade_pro")
                    ) {
                        Text(
                            text = "View Pro Plans",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = onRestorePurchases,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .then(if (activeTier.isPro) Modifier.fillMaxWidth() else Modifier)
                        .height(48.dp)
                        .testTag("btn_settings_restore_purchases")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restore Purchases",
                        tint = TextPrimarySlate,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Restore",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimarySlate
                    )
                }
            }
        }
    }
}
