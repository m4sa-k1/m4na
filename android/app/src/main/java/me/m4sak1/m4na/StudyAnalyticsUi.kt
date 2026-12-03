package me.m4sak1.m4na

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StudyAnalyticsScreen(
    vm: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val report = remember(vm.subjects, vm.sessions) {
        StudyAnalytics.buildReport(vm.subjects, vm.sessions)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "分析",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }

        // Streak & Weekly Comparison
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(cs.primaryContainer)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "連続学習",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        text = "${report.streakDays}日",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onPrimaryContainer
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(cs.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "今週の合計",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = formatDurationJa(report.thisWeekSec),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface
                    )
                    val deltaText = if (report.lastWeekSec > 0L) {
                        val diff = ((report.thisWeekSec - report.lastWeekSec) * 100 / report.lastWeekSec).toInt()
                        if (diff >= 0) "先週比 +$diff%" else "先週比 $diff%"
                    } else {
                        "日平均 ${formatDurationJa(report.dailyAverageSec)}"
                    }
                    Text(deltaText, fontSize = 11.sp, color = cs.primary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Personalized Advice Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("学習アドバイス", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                }
                report.advices.forEach { advice ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(cs.surfaceContainer)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = advice,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = cs.onSurface
                        )
                    }
                }
            }
        }

        // Subject Breakdown
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("教科別の時間配分", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                if (report.subjectShares.isEmpty()) {
                    Text("まだ記録がありません", fontSize = 13.sp, color = cs.onSurfaceVariant)
                } else {
                    // Stacked Horizontal Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(CircleShape)
                    ) {
                        report.subjectShares.forEach { share ->
                            Box(
                                modifier = Modifier
                                    .weight(share.ratio.coerceAtLeast(0.02f))
                                    .fillMaxHeight()
                                    .background(share.subject.color)
                            )
                        }
                    }

                    report.subjectShares.forEach { share ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(share.subject.color)
                                )
                                Text(share.subject.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                            }
                            Text(
                                text = "${formatDurationJa(share.totalSec)} (${(share.ratio * 100).toInt()}%)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Time-of-day Concentration
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("時間帯別の学習傾向", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                report.timeSlots.forEach { slot ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${slot.label} (${slot.subLabel})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                            Text(
                                text = formatDurationJa(slot.totalSec),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainer)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(slot.ratio.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(cs.primary)
                            )
                        }
                    }
                }
            }
        }

        // Session & Pomodoro Stats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(cs.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("平均セッション", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                    Text(formatDurationJa(report.avgSessionSec), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(cs.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("ポモドーロ完了", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                    Text("${report.totalPomodoroSets} セット", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                }
            }
        }
    }
}
