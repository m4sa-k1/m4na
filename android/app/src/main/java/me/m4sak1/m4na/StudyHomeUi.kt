package me.m4sak1.m4na

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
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
    val weekShares = remember(weekBars, vm.subjects) {
        val bySubject = mutableMapOf<String, Long>()
        weekBars.forEach { bar ->
            bar.segments.forEach { seg ->
                bySubject[seg.subjectId] = (bySubject[seg.subjectId] ?: 0L) + seg.seconds
            }
        }
        val total = bySubject.values.sum().coerceAtLeast(1L)
        vm.subjects.mapNotNull { s ->
            val sec = bySubject[s.id] ?: 0L
            if (sec > 0L) SubjectShare(s, sec, sec.toFloat() / total.toFloat()) else null
        }.sortedByDescending { it.totalSec }
    }
    val dailyTotals = remember(vm.sessions) {
        StudyAnalytics.computeDailyTotals(vm.sessions)
    }
    var selectedDate by remember(vm.weekOffset) { mutableStateOf<LocalDate?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Text(
                text = "m4na",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Centered Time Summary: Big number on top, label below
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CenteredStatItem(
                    value = formatDurationCompact(summary.totalSec),
                    label = "総勉強時間",
                    accent = false,
                    modifier = Modifier.weight(1f)
                )
                CenteredStatItem(
                    value = formatDurationCompact(summary.monthSec),
                    label = "今月",
                    accent = false,
                    modifier = Modifier.weight(1f)
                )
                CenteredStatItem(
                    value = formatDurationCompact(summary.todaySec),
                    label = "今日",
                    accent = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Symmetrical Weekly Stacked Bar Chart + Donut inside clean surface container
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(cs.surface)
                    .animateContentSize(M4naMotion.expressiveSpatial())
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                SymmetricalWeeklyChart(
                    weekBars = weekBars,
                    weekOffset = vm.weekOffset,
                    selectedDate = selectedDate,
                    onSelectDate = { d -> selectedDate = if (selectedDate == d) null else d },
                    onPrevWeek = { vm.shiftWeek(-1) },
                    onNextWeek = { vm.shiftWeek(1) }
                )

                if (weekShares.isNotEmpty()) {
                    WeeklyDonutBreakdown(shares = weekShares)
                }
            }
        }

        // Yearly GitHub-style Contribution Heatmap Card
        item {
            YearlyContributionCard(dailyTotals = dailyTotals)
        }

        // Subject List (m4mo micro-strips)
        item {
            if (vm.subjects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(cs.surface)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "設定の「教科設定」から教科を追加してください",
                        fontSize = 13.sp,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    vm.subjects.forEachIndexed { idx, subject ->
                        SubjectStripRow(
                            subject = subject,
                            index = idx,
                            total = vm.subjects.size,
                            todaySec = summary.subjectTodaySec[subject.id] ?: 0L,
                            totalSec = summary.subjectTotalSec[subject.id] ?: 0L,
                            onClick = { vm.openModeSelector(subject) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredStatItem(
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
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (accent) cs.primary else cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SymmetricalWeeklyChart(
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
    val rawHours = ceil(maxSec / 3600.0).toInt().coerceAtLeast(2)
    val maxHours = if (rawHours % 2 == 1) rawHours + 1 else rawHours
    val yTicks = if (maxHours <= 2) {
        listOf(2, 1, 0)
    } else {
        val step = (maxHours / 4).coerceAtLeast(1)
        (0..4).map { maxHours - step * it }.filter { it >= 0 }.distinct()
    }

    val selectedBar = weekBars.firstOrNull { it.date == selectedDate }
    val barReveal = remember(weekOffset, weekBars) { Animatable(0f) }
    LaunchedEffect(weekOffset, weekBars) {
        barReveal.snapTo(0f)
        barReveal.animateTo(1f, tween(480, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(M4naMotion.expressiveSpatial()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = rangeLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevWeek, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "前週", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onNextWeek,
                    enabled = weekOffset < 0,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "次週",
                        tint = if (weekOffset < 0) cs.onSurfaceVariant else cs.onSurfaceVariant.copy(alpha = 0.25f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        val chartHeight = 148.dp
        val gridLineColor = cs.onSurface.copy(alpha = 0.08f)

        // Full-width symmetrical chart: Y-axis ticks overlaid subtly on left edge so bars center symmetrically
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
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

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(start = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                yTicks.forEach { h ->
                    Text(
                        text = if (h == 0) "" else "${h}h",
                        fontSize = 9.sp,
                        color = cs.onSurfaceVariant.copy(alpha = 0.55f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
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
                            .clickable { onSelectDate(bar.date) }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (bar.totalSec > 0L) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val barWidth = size.width
                                var currentBottom = size.height
                                val totalSegments = bar.segments.size
                                bar.segments.forEachIndexed { idx, seg ->
                                    val segH = (seg.seconds / maxChartSec) * size.height * barReveal.value
                                    val top = (currentBottom - segH).coerceAtLeast(0f)
                                    val corner = if (idx == totalSegments - 1) CornerRadius(4.dp.toPx(), 4.dp.toPx()) else CornerRadius.Zero
                                    drawRoundRect(
                                        color = Color(seg.colorArgb).copy(alpha = if (selectedDate == null || isSelected) 1f else 0.4f),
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

        val dayLabels = listOf("月", "火", "水", "木", "金", "土", "日")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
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
                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isToday) cs.primary else cs.onSurfaceVariant
                    )
                    Text(
                        text = dayLabels.getOrElse(idx) { "" },
                        fontSize = 10.sp,
                        color = if (isToday) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }

        AnimatedVisibility(visible = selectedBar != null) {
            selectedBar?.let { bar ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(cs.surface)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${bar.date.monthValue}/${bar.date.dayOfMonth} · ${formatDurationJa(bar.totalSec)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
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
                                        .size(8.dp)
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

@Composable
private fun WeeklyDonutBreakdown(shares: List<SubjectShare>) {
    val cs = MaterialTheme.colorScheme
    val donutReveal = remember(shares) { Animatable(0f) }
    LaunchedEffect(shares) {
        donutReveal.snapTo(0f)
        donutReveal.animateTo(1f, tween(540, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
    ) {
        Canvas(modifier = Modifier.size(96.dp)) {
            val stroke = Stroke(width = 15.dp.toPx(), cap = StrokeCap.Butt)
            var startAngle = -90f
            val reveal = donutReveal.value
            shares.forEach { share ->
                val sweep = (share.ratio * 360f * reveal).coerceAtLeast(if (reveal > 0.01f) 1.5f else 0f)
                if (sweep > 0f) {
                    drawArc(
                        color = share.subject.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke
                    )
                    startAngle += sweep
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            shares.forEach { share ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(share.subject.color)
                    )
                    Text(
                        text = "${share.subject.name} : ${formatDurationJa(share.totalSec)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun YearlyContributionCard(dailyTotals: Map<LocalDate, Long>) {
    val cs = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    val endMonday = remember(today) { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    val weeksCount = 53
    val startMonday = remember(endMonday) { endMonday.minusWeeks((weeksCount - 1).toLong()) }
    val maxDaySec = remember(dailyTotals, startMonday) {
        var m = 0L
        for ((d, sec) in dailyTotals) {
            if (!d.isBefore(startMonday) && !d.isAfter(today) && sec > m) m = sec
        }
        m
    }
    var tappedDate by remember { mutableStateOf<LocalDate?>(today) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy/M/d (E)", Locale.JAPANESE) }
    val levelAlphas = listOf(0f, 0.28f, 0.50f, 0.74f, 1.0f)

    val reveal = remember(dailyTotals) { Animatable(0f) }
    LaunchedEffect(dailyTotals) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(480, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(Unit) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(cs.surface)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top live summary for tapped day
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val activeDate = tappedDate ?: today
            val activeSec = dailyTotals[activeDate] ?: 0L
            Text(
                text = if (activeDate == today) "今日 (${activeDate.monthValue}/${activeDate.dayOfMonth})" else activeDate.format(dateFormatter),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurfaceVariant
            )
            Text(
                text = formatDurationJa(activeSec),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (activeSec > 0L) cs.primary else cs.onSurfaceVariant
            )
        }

        // Fixed weekday labels + horizontally scrollable 53-week grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier.padding(end = 6.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("月", "", "水", "", "金", "", "日").forEach { lbl ->
                    Box(
                        modifier = Modifier.height(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lbl, fontSize = 9.sp, color = cs.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (w in 0 until weeksCount) {
                    val weekMonday = startMonday.plusWeeks(w.toLong())
                    val prevWeekMonday = weekMonday.minusWeeks(1)
                    val showMonth = w == 0 || weekMonday.monthValue != prevWeekMonday.monthValue

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(modifier = Modifier.height(13.dp)) {
                            if (showMonth) {
                                Text(
                                    text = "${weekMonday.monthValue}月",
                                    fontSize = 9.sp,
                                    color = cs.onSurfaceVariant.copy(alpha = 0.7f),
                                    maxLines = 1
                                )
                            }
                        }

                        for (d in 0..6) {
                            val cellDate = weekMonday.plusDays(d.toLong())
                            val isFuture = cellDate.isAfter(today)
                            val sec = if (isFuture) 0L else (dailyTotals[cellDate] ?: 0L)
                            val level = when {
                                isFuture || sec <= 0L || maxDaySec <= 0L -> 0
                                else -> {
                                    val r = sec.toFloat() / maxDaySec.toFloat()
                                    when {
                                        r < 0.25f -> 1
                                        r < 0.50f -> 2
                                        r < 0.75f -> 3
                                        else -> 4
                                    }
                                }
                            }
                            val bg = when {
                                isFuture -> Color.Transparent
                                level == 0 -> cs.surfaceContainer
                                else -> cs.primary.copy(alpha = levelAlphas[level] * reveal.value)
                            }
                            val isSelected = cellDate == tappedDate && !isFuture

                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(bg)
                                    .then(
                                        if (isSelected) Modifier.border(1.5.dp, cs.onSurface, RoundedCornerShape(3.dp))
                                        else Modifier
                                    )
                                    .then(
                                        if (!isFuture) Modifier.clickable { tappedDate = cellDate }
                                        else Modifier
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("少ない", fontSize = 9.sp, color = cs.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                levelAlphas.forEachIndexed { idx, a ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (idx == 0) cs.surfaceContainer else cs.primary.copy(alpha = a))
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Text("多い", fontSize = 9.sp, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun SubjectStripRow(
    subject: Subject,
    index: Int,
    total: Int,
    todaySec: Long,
    totalSec: Long,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val shape = microStripShape(index, total)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(cs.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(subject.color)
            )
            Text(
                text = subject.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (todaySec > 0L) {
                Text(
                    text = formatDurationJa(todaySec),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary
                )
            }
            if (totalSec > todaySec || todaySec == 0L) {
                Text(
                    text = formatDurationJa(totalSec),
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}
