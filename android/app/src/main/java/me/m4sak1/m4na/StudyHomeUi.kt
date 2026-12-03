package me.m4sak1.m4na

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.ceil

@Composable
fun StudyHomeScreen(
    vm: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val summary = remember(vm.subjects, vm.sessions) {
        StudyAnalytics.computeSummary(vm.subjects, vm.sessions)
    }
    val weekBars = remember(vm.weekOffset, vm.subjects, vm.sessions) {
        StudyAnalytics.computeWeekBars(vm.weekOffset, vm.subjects, vm.sessions)
    }
    var selectedDate by remember(vm.weekOffset) { mutableStateOf<LocalDate?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "m4na",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface
                )
                Text(
                    text = "学習記録",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant
                )
            }
        }

        // Top Summary Strip: 総勉強時間・今月・今日
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatCard(
                    label = "総勉強時間",
                    value = formatDurationJa(summary.totalSec),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatCard(
                    label = "今月",
                    value = formatDurationJa(summary.monthSec),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatCard(
                    label = "今日",
                    value = formatDurationJa(summary.todaySec),
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Weekly Stacked Bar Chart
        item {
            WeeklyStudyChartCard(
                weekBars = weekBars,
                weekOffset = vm.weekOffset,
                selectedDate = selectedDate,
                onSelectDate = { d -> selectedDate = if (selectedDate == d) null else d },
                onPrevWeek = { vm.shiftWeek(-1) },
                onNextWeek = { vm.shiftWeek(1) }
            )
        }

        item {
            Text(
                text = "教科をタップして開始",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        if (vm.subjects.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(cs.surface)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "教科がありません。設定タブの「教科設定」から追加してください。",
                        fontSize = 14.sp,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(vm.subjects, key = { it.id }) { subject ->
                SubjectActionCard(
                    subject = subject,
                    todaySec = summary.subjectTodaySec[subject.id] ?: 0L,
                    totalSec = summary.subjectTotalSec[subject.id] ?: 0L,
                    onClick = { vm.openModeSelector(subject) }
                )
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (highlight) cs.primaryContainer else cs.surface)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) cs.onPrimaryContainer.copy(alpha = 0.78f) else cs.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (highlight) cs.onPrimaryContainer else cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WeeklyStudyChartCard(
    weekBars: List<DayBarData>,
    weekOffset: Int,
    selectedDate: LocalDate?,
    onSelectDate: (LocalDate) -> Unit,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val firstDay = weekBars.firstOrNull()?.date
    val lastDay = weekBars.lastOrNull()?.date
    val rangeLabel = if (firstDay != null && lastDay != null) {
        "${firstDay.monthValue}/${firstDay.dayOfMonth} – ${lastDay.monthValue}/${lastDay.dayOfMonth}"
    } else ""

    val maxSec = weekBars.maxOfOrNull { it.totalSec } ?: 0L
    val maxHours = ceil(maxSec / 3600.0).toInt().coerceAtLeast(2).let { h ->
        if (h % 2 == 1) h + 1 else h
    }
    val stepHours = (maxHours / 4).coerceAtLeast(1)
    val yTicks = listOf(maxHours, maxHours - stepHours, maxHours - stepHours * 2, maxHours - stepHours * 3, 0)
        .distinct()
        .sortedDescending()

    val selectedBar = weekBars.firstOrNull { it.date == selectedDate }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(cs.surface)
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .animateContentSize(M4naMotion.expressiveSpatial()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "週ごとの勉強時間推移",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Text(
                    text = if (weekOffset == 0) "今週 · $rangeLabel" else rangeLabel,
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevWeek, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "前週", tint = cs.onSurface)
                }
                IconButton(
                    onClick = onNextWeek,
                    enabled = weekOffset < 0,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "次週",
                        tint = if (weekOffset < 0) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                }
            }
        }

        // Stacked Bar Chart Area
        val chartHeight = 164.dp
        val gridLineColor = cs.onSurface.copy(alpha = 0.08f)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            verticalAlignment = Alignment.Bottom
        ) {
            // Y-axis labels
            Column(
                modifier = Modifier
                    .width(44.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                yTicks.forEach { h ->
                    Text(
                        text = if (h == 0) "0" else "${h}時間",
                        fontSize = 10.sp,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }

            // Bars + horizontal grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = (yTicks.size - 1).coerceAtLeast(1)
                    for (i in 0..count) {
                        val y = size.height * (i.toFloat() / count.toFloat())
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val maxChartSec = (maxHours * 3600f).coerceAtLeast(1f)
                    weekBars.forEach { bar ->
                        val isSelected = bar.date == selectedDate
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectDate(bar.date) }
                                .padding(horizontal = 5.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (bar.totalSec > 0L) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val barWidth = size.width
                                    var currentBottom = size.height
                                    val totalSegments = bar.segments.size
                                    bar.segments.forEachIndexed { idx, seg ->
                                        val segH = (seg.seconds / maxChartSec) * size.height
                                        val top = (currentBottom - segH).coerceAtLeast(0f)
                                        val corner = if (idx == totalSegments - 1) CornerRadius(6.dp.toPx(), 6.dp.toPx()) else CornerRadius.Zero
                                        drawRoundRect(
                                            color = Color(seg.colorArgb).copy(alpha = if (selectedDate == null || isSelected) 1f else 0.45f),
                                            topLeft = Offset(0f, top),
                                            size = Size(barWidth, (currentBottom - top).coerceAtLeast(2f)),
                                            cornerRadius = corner
                                        )
                                        currentBottom = top
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // X-axis date & weekday labels
        val dayLabels = listOf("月", "火", "水", "木", "金", "土", "日")
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(44.dp))
            Row(modifier = Modifier.weight(1f)) {
                weekBars.forEachIndexed { idx, bar ->
                    val isToday = bar.date == LocalDate.now()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectDate(bar.date) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${bar.date.monthValue}/${bar.date.dayOfMonth}",
                            fontSize = 10.sp,
                            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isToday) cs.primary else cs.onSurface
                        )
                        Text(
                            text = dayLabels.getOrElse(idx) { "" },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isToday) cs.primary else cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = selectedBar != null) {
            selectedBar?.let { bar ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(cs.surfaceContainer)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${bar.date.monthValue}月${bar.date.dayOfMonth}日 · 合計 ${formatDurationJa(bar.totalSec)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    if (bar.segments.isEmpty()) {
                        Text("この日の記録はありません", fontSize = 12.sp, color = cs.onSurfaceVariant)
                    } else {
                        bar.segments.forEach { seg ->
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
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(seg.colorArgb))
                                    )
                                    Text(seg.subjectName, fontSize = 12.sp, color = cs.onSurface)
                                }
                                Text(
                                    text = formatDurationJa(seg.seconds),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectActionCard(
    subject: Subject,
    todaySec: Long,
    totalSec: Long,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cs.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(subject.color)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = subject.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "今日 ${formatDurationJa(todaySec)} · 累計 ${formatDurationJa(totalSec)}",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant
                )
            }
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(cs.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "開始",
                tint = cs.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
