package me.m4sak1.m4na

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class HistoryDayGroup(
    val date: LocalDate,
    val label: String,
    val items: List<StudySession>
)

private fun applySwipeRubberBand(raw: Float, threshold: Float, maxExtra: Float): Float {
    val a = abs(raw)
    if (a <= threshold) return raw
    val over = a - threshold
    val damped = threshold + maxExtra * (1f - 1f / (1f + over / (maxExtra * 1.4f)))
    return if (raw >= 0f) damped else -damped
}

@Composable
fun StudyHistoryScreen(
    vm: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("M月d日 (E)", Locale.JAPANESE) }

    val subjectMap = remember(vm.subjects) { vm.subjects.associateBy { it.id } }

    val groups = remember(vm.sessions) {
        vm.sessions
            .groupBy { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }
            .entries
            .sortedByDescending { it.key }
            .map { (date, list) ->
                val label = when (date) {
                    today -> "今日"
                    today.minusDays(1) -> "昨日"
                    else -> date.format(dateFormatter)
                }
                HistoryDayGroup(date, label, list.sortedByDescending { it.startedAt })
            }
    }

    var editingSession by remember { mutableStateOf<StudySession?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "履歴",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface
                )

                if (vm.subjects.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primary)
                            .clickable { showAddDialog = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(18.dp))
                        Text("追加", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onPrimary)
                    }
                }
            }
        }

        if (groups.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(cs.surface)
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "まだ学習履歴がありません",
                        fontSize = 14.sp,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            groups.forEach { group ->
                item(key = "hist_${group.date}") {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = group.label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
                        )
                        group.items.forEachIndexed { idx, session ->
                            key(session.id) {
                                val subj = subjectMap[session.subjectId]
                                val startTimeText = Instant.ofEpochMilli(session.startedAt)
                                    .atZone(zone)
                                    .toLocalTime()
                                    .format(timeFormatter)

                                SwipeableHistoryStrip(
                                    session = session,
                                    subjectName = subj?.name ?: "削除済み教科",
                                    subjectColor = subj?.color ?: Color(0xFF8E8E96),
                                    startTimeText = startTimeText,
                                    index = idx,
                                    total = group.items.size,
                                    onEdit = { editingSession = session },
                                    onDelete = { vm.deleteSession(session.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && vm.subjects.isNotEmpty()) {
        SessionEditDialog(
            subjects = vm.subjects,
            initialSession = null,
            onSave = { subjectId, mode, startedAt, durationSec ->
                vm.upsertSession(null, subjectId, mode, startedAt, durationSec)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingSession?.let { target ->
        SessionEditDialog(
            subjects = vm.subjects,
            initialSession = target,
            onSave = { subjectId, mode, startedAt, durationSec ->
                vm.upsertSession(target.id, subjectId, mode, startedAt, durationSec, target.pomodoroSets)
                editingSession = null
            },
            onDismiss = { editingSession = null }
        )
    }
}

@Composable
private fun SwipeableHistoryStrip(
    session: StudySession,
    subjectName: String,
    subjectColor: Color,
    startTimeText: String,
    index: Int,
    total: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val isDark = cs.background.luminance() < 0.5f

    val offsetX = remember(session.id) { Animatable(0f) }
    val iconPopScale = remember(session.id) { Animatable(1f) }
    var dismissed by remember(session.id) { mutableStateOf(false) }
    var containerWidthPx by remember(session.id) { mutableFloatStateOf(0f) }
    var armedDir by remember(session.id) { mutableIntStateOf(0) }

    val thresholdPx = with(density) { 80.dp.toPx() }
    val maxRightExtraPx = with(density) { 48.dp.toPx() }
    val maxLeftExtraPx = with(density) { 88.dp.toPx() }

    AnimatedVisibility(
        visible = !dismissed,
        exit = shrinkVertically(
            animationSpec = M4naMotion.expressiveSpring(),
            shrinkTowards = Alignment.Top
        ) + fadeOut(M4naMotion.effectsTween(150))
    ) {
        Box(
            modifier = Modifier
                .onSizeChanged { containerWidthPx = it.width.toFloat() }
                .clip(microStripShape(index, total))
                .pointerInput(session.id) {
                    var rawDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = {
                            rawDrag = offsetX.value
                            armedDir = when {
                                rawDrag <= -thresholdPx -> -1
                                rawDrag >= thresholdPx -> 1
                                else -> 0
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            rawDrag += dragAmount
                            val extra = if (rawDrag >= 0f) maxRightExtraPx else maxLeftExtraPx
                            val damped = applySwipeRubberBand(rawDrag, thresholdPx, extra)
                            scope.launch { offsetX.snapTo(damped) }

                            val nextArmed = when {
                                damped <= -thresholdPx -> -1
                                damped >= thresholdPx -> 1
                                else -> 0
                            }
                            if (nextArmed != armedDir) {
                                if (nextArmed != 0) {
                                    val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
                                    } else {
                                        HapticFeedbackConstants.CLOCK_TICK
                                    }
                                    view.performHapticFeedback(feedback)
                                    scope.launch {
                                        iconPopScale.snapTo(0.84f)
                                        iconPopScale.animateTo(
                                            1.24f,
                                            spring(dampingRatio = 0.52f, stiffness = 900f)
                                        )
                                        iconPopScale.animateTo(1.06f, M4naMotion.snappySpring())
                                    }
                                } else {
                                    scope.launch { iconPopScale.animateTo(1f, M4naMotion.snappySpring()) }
                                }
                                armedDir = nextArmed
                            }
                        },
                        onDragCancel = {
                            armedDir = 0
                            scope.launch { offsetX.animateTo(0f, M4naMotion.expressiveSpatial()) }
                            scope.launch { iconPopScale.animateTo(1f, M4naMotion.snappySpring()) }
                        },
                        onDragEnd = {
                            val finalArmed = when {
                                offsetX.value <= -thresholdPx -> -1
                                offsetX.value >= thresholdPx -> 1
                                else -> 0
                            }
                            armedDir = 0
                            when (finalArmed) {
                                -1 -> {
                                    scope.launch {
                                        val targetX = -(containerWidthPx.coerceAtLeast(thresholdPx * 4f))
                                        offsetX.animateTo(targetX, tween(200, easing = FastOutSlowInEasing))
                                        dismissed = true
                                        delay(160L)
                                        onDelete()
                                    }
                                }
                                1 -> {
                                    onEdit()
                                    scope.launch { offsetX.animateTo(0f, M4naMotion.expressiveSpatial()) }
                                    scope.launch { iconPopScale.animateTo(1f, M4naMotion.snappySpring()) }
                                }
                                else -> {
                                    scope.launch { offsetX.animateTo(0f, M4naMotion.expressiveSpatial()) }
                                    scope.launch { iconPopScale.animateTo(1f, M4naMotion.snappySpring()) }
                                }
                            }
                        }
                    )
                }
        ) {
            val curOffset = offsetX.value
            if (abs(curOffset) > 0.5f) {
                val isRight = curOffset > 0f
                val revealedPx = abs(curOffset)
                val progress = (revealedPx / thresholdPx).coerceIn(0f, 1f)
                val isArmed = revealedPx >= thresholdPx

                val (targetBg, targetTint, revealIcon) = if (!isRight) {
                    Triple(
                        if (isArmed) (if (isDark) Color(0xFFE53935) else cs.error)
                        else (if (isDark) Color(0xFF32181A) else Color(0xFFFEE2E2)),
                        if (isArmed) Color.White else if (isDark) Color(0xFFFF8A80) else cs.error,
                        Icons.Rounded.Delete
                    )
                } else {
                    Triple(
                        if (isArmed) cs.primary else cs.primaryContainer,
                        if (isArmed) cs.onPrimary else cs.onPrimaryContainer,
                        Icons.Rounded.Edit
                    )
                }

                val revealBg by animateColorAsState(targetBg, M4naMotion.effectsTween(130), label = "histSwipeBg")
                val revealTint by animateColorAsState(targetTint, M4naMotion.effectsTween(130), label = "histSwipeTint")
                val revealedDp = with(density) { revealedPx.toDp() }.coerceAtMost(136.dp)

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(revealBg)
                ) {
                    Box(
                        modifier = Modifier
                            .align(if (isRight) Alignment.CenterStart else Alignment.CenterEnd)
                            .width(revealedDp)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = revealIcon,
                            contentDescription = null,
                            tint = revealTint,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    val base = 0.65f + 0.35f * progress
                                    val s = base * iconPopScale.value
                                    scaleX = s
                                    scaleY = s
                                    alpha = ((progress - 0.10f) / 0.42f).coerceIn(0f, 1f)
                                }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .offset { IntOffset(curOffset.roundToInt(), 0) }
                    .fillMaxWidth()
                    .background(cs.surface)
                    .clickable {
                        if (abs(offsetX.value) < 2f) onEdit()
                    }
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
                            .background(subjectColor)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = subjectName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$startTimeText · ${session.mode.label}",
                            fontSize = 11.sp,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = formatDurationJa(session.durationSec),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary
                )
            }
        }
    }
}

@Composable
private fun SessionEditDialog(
    subjects: List<Subject>,
    initialSession: StudySession?,
    onSave: (subjectId: String, mode: StudyMode, startedAt: Long, durationSec: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val zone = remember { ZoneId.systemDefault() }
    val initialZdt = remember(initialSession) {
        initialSession?.let { Instant.ofEpochMilli(it.startedAt).atZone(zone) }
    }

    var selectedSubjectId by remember(initialSession) {
        mutableStateOf(
            initialSession?.subjectId?.takeIf { id -> subjects.any { it.id == id } }
                ?: subjects.firstOrNull()?.id.orEmpty()
        )
    }
    var selectedMode by remember(initialSession) {
        mutableStateOf(initialSession?.mode ?: StudyMode.Stopwatch)
    }
    var selectedDate by remember(initialSession) {
        mutableStateOf(initialZdt?.toLocalDate() ?: LocalDate.now(zone))
    }
    var startHour by remember(initialSession) {
        mutableIntStateOf(initialZdt?.hour ?: LocalTime.now(zone).hour)
    }
    var startMinute by remember(initialSession) {
        mutableIntStateOf(initialZdt?.minute ?: LocalTime.now(zone).minute)
    }
    var durationSec by remember(initialSession) {
        mutableIntStateOf((initialSession?.durationSec ?: (25 * 60L)).toInt().coerceAtLeast(10))
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy/M/d (E)", Locale.JAPANESE) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val view = LocalView.current
        SideEffect { configureSolidDialogWindow(view) }
        SolidModalSurface(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 396.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initialSession == null) "履歴を追加" else "履歴を編集",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface
                )

                // Subject Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjects.forEach { subj ->
                        val active = subj.id == selectedSubjectId
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) cs.primary else cs.surfaceContainer)
                                .clickable { selectedSubjectId = subj.id }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (active) cs.onPrimary else subj.color)
                            )
                            Text(
                                text = subj.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) cs.onPrimary else cs.onSurface
                            )
                        }
                    }
                }

                // Mode Selector
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyMode.entries.forEach { mode ->
                        val active = selectedMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) cs.primary else cs.surfaceContainer)
                                .clickable { selectedMode = mode }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) cs.onPrimary else cs.onSurface
                            )
                        }
                    }
                }

                // Date Stepper
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surfaceContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "前日", tint = cs.onSurface)
                    }
                    Text(
                        text = selectedDate.format(dateFormatter),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    IconButton(
                        onClick = { selectedDate = selectedDate.plusDays(1) },
                        enabled = selectedDate.isBefore(LocalDate.now(zone)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "翌日",
                            tint = if (selectedDate.isBefore(LocalDate.now(zone))) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.25f)
                        )
                    }
                }

                // Compact Start Time Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactNumberStepper(
                        value = startHour,
                        minValue = 0,
                        maxValue = 23,
                        unit = "時",
                        onValueChange = { startHour = it },
                        modifier = Modifier.weight(1f)
                    )
                    Text(":", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                    CompactNumberStepper(
                        value = startMinute,
                        minValue = 0,
                        maxValue = 59,
                        unit = "分",
                        onValueChange = { startMinute = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Simple Duration Stepper
                StudyDurationStepper(
                    totalSeconds = durationSec,
                    maxMinutes = 300,
                    onSecondsChanged = { durationSec = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("キャンセル", fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val startedAt = selectedDate.atTime(startHour, startMinute).atZone(zone).toInstant().toEpochMilli()
                            onSave(selectedSubjectId, selectedMode, startedAt, durationSec.toLong())
                        },
                        enabled = selectedSubjectId.isNotEmpty(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary)
                    ) {
                        Text("保存", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
