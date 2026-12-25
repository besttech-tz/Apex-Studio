package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DisciplineProfileSummary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber
import com.example.ui.theme.TimerAmberLight

/**
 * Offline Tactical Discipline Ranks & Unlockable Habit Badges Card.
 * Rewards real training consistency, PR breakthroughs, armed wake-up alarms, and protein discipline.
 */
@Composable
fun DisciplineRankAndBadgesCard(
    summary: DisciplineProfileSummary,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_discipline_ranks_badges")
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MilitaryTech,
                        contentDescription = "Discipline Rank",
                        tint = TimerAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "DISCIPLINE RANK & BADGES",
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = TextSecondarySlate
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = TimerAmberLight,
                    border = BorderStroke(1.dp, TimerAmber)
                ) {
                    Text(
                        text = "${summary.unlockedCount}/${summary.badges.size} UNLOCKED",
                        fontSize = 10.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = TimerAmber,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Rank Progression Banner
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
                        Column {
                            Text(
                                text = "TIER 0${summary.currentRank.tierNumber} // ${summary.currentRank.title}",
                                fontSize = 15.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimarySlate,
                                modifier = Modifier.testTag("txt_current_discipline_rank")
                            )
                            Text(
                                text = if (summary.nextRank != null) {
                                    "${summary.workoutsRemainingForNextRank} more workouts to reach ${summary.nextRank.title}"
                                } else {
                                    "Maximum Apex Titan rank achieved"
                                },
                                fontSize = 12.sp,
                                color = TextSecondarySlate
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = summary.currentRank.title,
                            tint = TimerAmber,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    LinearProgressIndicator(
                        progress = { summary.progressToNextRank },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = TimerAmber,
                        trackColor = NeutralToggleTrack,
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            // 2-Column Badge Grid
            val rows = summary.badges.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { badge ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (badge.unlocked) InnerFrameSurface else PureWhiteCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (badge.unlocked) EmeraldSuccess else InnerFrameBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("badge_item_${badge.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (badge.unlocked) Icons.Default.Verified else Icons.Default.Lock,
                                            contentDescription = if (badge.unlocked) "${badge.title} unlocked" else "${badge.title} locked",
                                            tint = if (badge.unlocked) EmeraldSuccess else TextSecondarySlate,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = badge.progressLabel,
                                            fontSize = 10.sp,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            color = if (badge.unlocked) EmeraldSuccess else TextSecondarySlate
                                        )
                                    }
                                    Text(
                                        text = badge.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (badge.unlocked) TextPrimarySlate else TextSecondarySlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = badge.requirement,
                                        fontSize = 11.sp,
                                        color = TextSecondarySlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
