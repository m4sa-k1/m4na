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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Text(
                text = "分析",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Frameless Key Metrics Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnalyticsMetric("連続", "${report.streakDays}日", accent = true, modifier = Modifier.weight(1f))
                AnalyticsMetric("今週", formatDurationJa(report.thisWeekSec), accent = false, modifier = Modifier.weight(1f))
                AnalyticsMetric("日平均", formatDurationJa(report.dailyAverageSec), accent = false, modifier = Modifier.weight(1f))
                AnalyticsMetric("ポモドーロ", "${report.totalPomodoroSets}回", accent = false, modifier = Modifier.weight(1f))
            }
        }

        // Advice micro-strips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "アドバイス",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
                )
                report.advices.forEachIndexed { idx, advice ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(microStripShape(idx, report.advices.size))
                            .background(cs.surface)
                            .padding(horizontal = 18.dp, vertical = 14.dp)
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

        // Subject Share (frameless)
        if (report.subjectShares.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("教科バランス", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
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
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(share.subject.color)
                                )
                                Text(share.subject.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                            }
                            Text(
                                text = "${formatDurationJa(share.totalSec)} · ${(share.ratio * 100).toInt()}%",
                                fontSize = 13.sp,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Time-of-day Concentration (frameless)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("時間帯別の傾向", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                report.timeSlots.forEach { slot ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${slot.label}（${slot.subLabel}）",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurface
                            )
                            Text(
                                text = formatDurationJa(slot.totalSec),
                                fontSize = 12.sp,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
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
    }
}

@Composable
private fun AnalyticsMetric(
    label: String,
    value: String,
    accent: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 11.sp, color = cs.onSurfaceVariant)
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (accent) cs.primary else cs.onSurface
        )
    }
}
