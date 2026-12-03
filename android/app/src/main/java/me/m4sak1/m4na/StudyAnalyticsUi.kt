package me.m4sak1.m4na

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    val chartReveal = remember(report) { Animatable(0f) }
    LaunchedEffect(report) {
        chartReveal.snapTo(0f)
        chartReveal.animateTo(1f, tween(520, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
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

        // Centered Key Metrics (Big number on top, label below)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CenteredAnalyticsMetric("${report.streakDays}日", "連続", accent = true, modifier = Modifier.weight(1f))
                    CenteredAnalyticsMetric(formatDurationCompact(report.thisWeekSec), "今週", accent = false, modifier = Modifier.weight(1f))
                    CenteredAnalyticsMetric(formatDurationCompact(report.dailyAverageSec), "日平均", accent = false, modifier = Modifier.weight(1f))
                    CenteredAnalyticsMetric("${report.totalPomodoroSets}回", "ポモドーロ", accent = false, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CenteredAnalyticsMetric(formatDurationCompact(report.totalSec), "累計", accent = false, modifier = Modifier.weight(1f))
                    CenteredAnalyticsMetric(formatDurationCompact(report.bestDaySec), "1日最高", accent = false, modifier = Modifier.weight(1f))
                    CenteredAnalyticsMetric(formatDurationCompact(report.avgSessionSec), "平均1回", accent = false, modifier = Modifier.weight(1f))
                    CenteredAnalyticsMetric("${report.activeDaysCount}日", "学習日数", accent = false, modifier = Modifier.weight(1f))
                }
            }
        }

        // Concentration Heatmap (Weekday x 24h, inspired by Attachment 2)
        item {
            ConcentrationHeatmap(
                grid = report.heatmapGrid,
                maxSec = report.maxHeatmapSec,
                reveal = chartReveal.value
            )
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

        // Subject Share
        if (report.subjectShares.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(cs.surface)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("教科バランス", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth(chartReveal.value.coerceAtLeast(0.01f))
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

        // Weekday Trend
        item {
            val maxWeekdaySec = report.weekdayTotals.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surface)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("曜日別の傾向", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    report.weekdayTotals.forEach { (dayLabel, sec) ->
                        val ratio = (sec.toFloat() / maxWeekdaySec.toFloat()).coerceIn(0f, 1f) * chartReveal.value
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height((48f * ratio).dp.coerceAtLeast(if (sec > 0L) 4.dp else 2.dp))
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(if (sec > 0L) cs.primary else cs.surfaceContainer)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(dayLabel, fontSize = 11.sp, color = cs.onSurfaceVariant)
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
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surface)
                    .padding(18.dp),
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
                                    .fillMaxWidth((slot.ratio * chartReveal.value).coerceIn(0f, 1f))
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
private fun ConcentrationHeatmap(
    grid: List<List<Long>>,
    maxSec: Long,
    reveal: Float
) {
    val cs = MaterialTheme.colorScheme
    val weekdays = listOf("月", "火", "水", "木", "金", "土", "日")
    val levelAlphas = listOf(0f, 0.25f, 0.48f, 0.72f, 1.0f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cs.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("集中した時間帯の傾向", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)

        // Hour ticks row
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(20.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("0", "6", "12", "18", "23").forEach { h ->
                    Text(h, fontSize = 9.sp, color = cs.onSurfaceVariant.copy(alpha = 0.7f))
                }
            }
        }

        // 7 x 24 Heatmap
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            weekdays.forEachIndexed { wdIdx, dayLabel ->
                val row = grid.getOrNull(wdIdx).orEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dayLabel,
                        fontSize = 10.sp,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.width(20.dp)
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (hr in 0..23) {
                            val sec = row.getOrElse(hr) { 0L }
                            val level = when {
                                sec <= 0L || maxSec <= 0L -> 0
                                else -> {
                                    val r = sec.toFloat() / maxSec.toFloat()
                                    when {
                                        r < 0.25f -> 1
                                        r < 0.50f -> 2
                                        r < 0.75f -> 3
                                        else -> 4
                                    }
                                }
                            }
                            val cellColor = if (level == 0) {
                                cs.surfaceContainer
                            } else {
                                cs.primary.copy(alpha = levelAlphas[level] * reveal)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.65f)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(cellColor)
                            )
                        }
                    }
                }
            }
        }

        // Legend: 少ない □□□□□ 多い
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("少ない", fontSize = 10.sp, color = cs.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                levelAlphas.forEachIndexed { idx, a ->
                    Box(
                        modifier = Modifier
                            .size(width = 18.dp, height = 10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (idx == 0) cs.surfaceContainer else cs.primary.copy(alpha = a))
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text("多い", fontSize = 10.sp, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun CenteredAnalyticsMetric(
    value: String,
    label: String,
    accent: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (accent) cs.primary else cs.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
