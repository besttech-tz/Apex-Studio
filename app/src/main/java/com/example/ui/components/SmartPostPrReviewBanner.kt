package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.TimerAmber
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate

/**
 * High-trust, celebratory Google Play In-App Review prompt shown only after genuine athlete
 * milestones (a new Personal Record, 3+ completed workouts, or 3+ day streak).
 */
@Composable
fun SmartPostPrReviewBanner(
    prCountThisSession: Int,
    onRateNowClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, if (prCountThisSession > 0) TimerAmber else CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_post_pr_review_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Rate Apex Coach",
                    tint = TimerAmber,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (prCountThisSession > 0) {
                        "NEW PR MOMENTUM • ENJOYING APEX COACH?"
                    } else {
                        "MOMENTUM LOCKED • ENJOYING APEX COACH?"
                    },
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = TimerAmber
                )
            }

            Text(
                text = if (prCountThisSession > 0) {
                    "You just broke a Personal Record! A quick 5-second Google Play rating helps keep Apex Coach independent and ad-free."
                } else {
                    "Your consistency is paying off. If Apex Coach has helped you show up, a quick rating on Google Play makes a huge difference."
                },
                fontSize = 12.5.sp,
                color = TextSecondarySlate,
                lineHeight = 18.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRateNowClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TimerAmber,
                        contentColor = Color(0xFF0A0D12)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_rate_apex_coach_now")
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFF0A0D12),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Rate on Play Store",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A0D12)
                    )
                }

                TextButton(
                    onClick = onDismissClick,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("btn_rate_apex_coach_later")
                ) {
                    Text(
                        text = "Not Now",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimarySlate
                    )
                }
            }
        }
    }
}
