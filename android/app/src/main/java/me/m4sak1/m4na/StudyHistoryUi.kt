package me.m4sak1.m4na

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class HistoryDayGroup(
    val date: LocalDate,
    val label: String,
    val items: List<StudySession>
)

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
    var deletingSession by remember { mutableStateOf<StudySession?>(null) }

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
                            val subj = subjectMap[session.subjectId]
                            val startTimeText = Instant.ofEpochMilli(session.startedAt)
                                .atZone(zone)
                                .toLocalTime()
                                .format(timeFormatter)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(microStripShape(idx, group.items.size))
                                    .background(cs.surface)
                                    .clickable { editingSession = session }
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
                                            .background(subj?.color ?: Color(0xFF8E8E96))
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = subj?.name ?: "削除済み教科",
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
            onDelete = null,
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
            onDelete = {
                editingSession = null
                deletingSession = target
            },
            onDismiss = { editingSession = null }
        )
    }

    StudyConfirmDialog(
        visible = deletingSession != null,
        title = "履歴を削除",
        message = "この学習記録を削除しますか？",
        confirmLabel = "削除",
        isDanger = true,
        onConfirm = {
            deletingSession?.let { vm.deleteSession(it.id) }
            deletingSession = null
        },
        onDismiss = { deletingSession = null }
    )
}

@Composable
private fun SessionEditDialog(
    subjects: List<Subject>,
    initialSession: StudySession?,
    onSave: (subjectId: String, mode: StudyMode, startedAt: Long, durationSec: Long) -> Unit,
    onDelete: (() -> Unit)?,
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialSession == null) "履歴を追加" else "履歴を編集",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface
                    )
                    if (onDelete != null) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "削除", tint = cs.error)
                        }
                    }
                }

                // Subject Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("教科", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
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
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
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
                                .padding(vertical = 9.dp),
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
                        .clip(RoundedCornerShape(16.dp))
                        .background(cs.surfaceContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "前日", tint = cs.onSurface)
                    }
                    Text(
                        text = selectedDate.format(dateFormatter),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    IconButton(
                        onClick = { selectedDate = selectedDate.plusDays(1) },
                        enabled = selectedDate.isBefore(LocalDate.now(zone))
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "翌日",
                            tint = if (selectedDate.isBefore(LocalDate.now(zone))) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.25f)
                        )
                    }
                }

                // Start Time (compact 32.dp wheel)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("開始時刻", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.surfaceContainer)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InfiniteWheelPicker(
                                value = startHour,
                                maxValue = 23,
                                unitLabel = "時",
                                onValueChange = { startHour = it },
                                itemHeightDp = 32.dp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(":", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                            InfiniteWheelPicker(
                                value = startMinute,
                                maxValue = 59,
                                unitLabel = "分",
                                onValueChange = { startMinute = it },
                                itemHeightDp = 32.dp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Duration Wheel Picker (compact 32.dp wheel)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("勉強時間", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                    MinuteSecondWheelPicker(
                        totalSeconds = durationSec,
                        maxMinutes = 300,
                        itemHeightDp = 32.dp,
                        onSecondsChanged = { durationSec = it }
                    )
                }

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
