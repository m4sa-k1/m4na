package me.m4sak1.m4na

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

@Composable
fun StudySettingsScreen(
    vm: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val navEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val slideTween = tween<IntOffset>(durationMillis = 240, easing = navEase)

    AnimatedContent(
        targetState = vm.settingsPage,
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        transitionSpec = {
            val forward = targetState != SettingsPage.Root
            val enter = if (forward) {
                slideInHorizontally(slideTween) { (it * 0.14f).toInt() } + fadeIn(tween(220, easing = navEase))
            } else {
                slideInHorizontally(slideTween) { -(it * 0.14f).toInt() } + fadeIn(tween(220, easing = navEase))
            }
            val exit = if (forward) {
                slideOutHorizontally(slideTween) { -(it * 0.08f).toInt() } + fadeOut(tween(220, easing = navEase))
            } else {
                slideOutHorizontally(slideTween) { (it * 0.08f).toInt() } + fadeOut(tween(220, easing = navEase))
            }
            (enter togetherWith exit).apply {
                targetContentZIndex = 1f
            }
        },
        label = "settingsPageTransition"
    ) { page ->
        when (page) {
            SettingsPage.Root -> SettingsRootPage(vm = vm)
            SettingsPage.Subjects -> SettingsSubjectsPage(vm = vm)
            SettingsPage.Pomodoro -> SettingsPomodoroPage(vm = vm)
            SettingsPage.Background -> SettingsBackgroundPage(vm = vm)
            SettingsPage.Appearance -> SettingsAppearancePage(vm = vm)
            SettingsPage.Backup -> SettingsBackupPage(vm = vm)
        }
    }
}

@Composable
private fun SettingsSubPageHeader(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "戻る", tint = cs.onSurface)
            }
            Text(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface
            )
        }
        trailing?.invoke()
    }
}

@Composable
private fun SettingsRootPage(vm: StudyViewModel) {
    val cs = MaterialTheme.colorScheme
    val entries = listOf(
        Triple(Icons.Rounded.Book, "教科設定", "${vm.subjects.size}件") to SettingsPage.Subjects,
        Triple(Icons.Rounded.Timer, "ポモドーロ設定", "集中 ${formatDurationJa(vm.pomodoroConfig.focusSec.toLong())}") to SettingsPage.Pomodoro,
        Triple(Icons.Rounded.Gradient, "背景設定", if (vm.backgroundConfig.randomEachTime) "ランダム" else vm.backgroundConfig.selectedPreset.label) to SettingsPage.Background,
        Triple(Icons.Rounded.Palette, "テーマ・アプリアイコン", "${vm.themeMode.label} · ${vm.accent.label}") to SettingsPage.Appearance,
        Triple(Icons.Rounded.Backup, "バックアップ・復元", "記録 ${vm.sessions.size}件") to SettingsPage.Backup
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "設定",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = cs.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            entries.forEachIndexed { idx, (meta, page) ->
                val (icon, title, subtitle) = meta
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(microStripShape(idx, entries.size))
                        .background(cs.surface)
                        .clickable { vm.openSettingsPage(page) }
                        .padding(horizontal = 18.dp, vertical = 17.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(subtitle, fontSize = 12.sp, color = cs.onSurfaceVariant)
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSubjectsPage(vm: StudyViewModel) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var editingSubject by remember { mutableStateOf<Subject?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingSubject by remember { mutableStateOf<Subject?>(null) }

    // Local drag-and-drop state
    var localList by remember { mutableStateOf(vm.subjects) }
    LaunchedEffect(vm.subjects) { localList = vm.subjects }

    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowStepPx = with(density) { 64.dp.toPx() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        SettingsSubPageHeader(
            title = "教科設定",
            onBack = { vm.backFromSettingsPage() },
            trailing = {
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
        )

        Text(
            text = "長押ししてドラッグで並び替え",
            fontSize = 12.sp,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(start = 22.dp, bottom = 8.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            itemsIndexed(localList, key = { _, s -> s.id }) { idx, subject ->
                val isDragging = idx == draggingIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = if (isDragging) 1.02f else 1f
                            scaleY = if (isDragging) 1.02f else 1f
                        }
                        .clip(microStripShape(idx, localList.size))
                        .background(if (isDragging) cs.surfaceContainerHigh else cs.surface)
                        .pointerInput(subject.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    val startIdx = localList.indexOfFirst { it.id == subject.id }
                                    if (startIdx >= 0) {
                                        draggingIndex = startIdx
                                        dragOffsetY = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (draggingIndex !in localList.indices) return@detectDragGesturesAfterLongPress
                                    dragOffsetY += dragAmount.y
                                    while (dragOffsetY > rowStepPx * 0.65f && draggingIndex < localList.lastIndex) {
                                        val mutable = localList.toMutableList()
                                        val item = mutable.removeAt(draggingIndex)
                                        mutable.add(draggingIndex + 1, item)
                                        localList = mutable
                                        draggingIndex += 1
                                        dragOffsetY -= rowStepPx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    while (dragOffsetY < -rowStepPx * 0.65f && draggingIndex > 0) {
                                        val mutable = localList.toMutableList()
                                        val item = mutable.removeAt(draggingIndex)
                                        mutable.add(draggingIndex - 1, item)
                                        localList = mutable
                                        draggingIndex -= 1
                                        dragOffsetY += rowStepPx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    draggingIndex = -1
                                    dragOffsetY = 0f
                                    vm.reorderSubjects(localList)
                                },
                                onDragCancel = {
                                    draggingIndex = -1
                                    dragOffsetY = 0f
                                    localList = vm.subjects
                                }
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Rounded.DragHandle,
                            contentDescription = "並び替え",
                            tint = cs.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(subject.color)
                        )
                        Text(subject.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { editingSubject = subject }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = "編集", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { deletingSubject = subject }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "削除", tint = cs.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    SubjectEditDialog(
        visible = showAddDialog,
        initialSubject = null,
        onSave = { name, color ->
            vm.addSubject(name, color)
            showAddDialog = false
        },
        onDismiss = { showAddDialog = false }
    )

    SubjectEditDialog(
        visible = editingSubject != null,
        initialSubject = editingSubject,
        onSave = { name, color ->
            editingSubject?.let { vm.updateSubject(it, name, color) }
            editingSubject = null
        },
        onDismiss = { editingSubject = null }
    )

    StudyConfirmDialog(
        visible = deletingSubject != null,
        title = "教科を削除",
        message = "「${deletingSubject?.name.orEmpty()}」を一覧から削除しますか？（過去のグラフ履歴は保持されます）",
        confirmLabel = "削除",
        isDanger = true,
        onConfirm = {
            deletingSubject?.let { vm.deleteSubject(it.id) }
            deletingSubject = null
        },
        onDismiss = { deletingSubject = null }
    )
}

@Composable
private fun SettingsPomodoroPage(vm: StudyViewModel) {
    val cs = MaterialTheme.colorScheme
    val cfg = vm.pomodoroConfig
    var selectedPhaseTab by remember { mutableStateOf(PomodoroPhase.Focus) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        SettingsSubPageHeader(title = "ポモドーロ設定", onBack = { vm.backFromSettingsPage() })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Time Picker Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(cs.surfaceContainer)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PomodoroPhase.entries.forEach { phase ->
                        val selected = selectedPhaseTab == phase
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) cs.primary else Color.Transparent)
                                .clickable { selectedPhaseTab = phase }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = phase.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) cs.onPrimary else cs.onSurfaceVariant
                            )
                        }
                    }
                }

                val currentSec = when (selectedPhaseTab) {
                    PomodoroPhase.Focus -> cfg.focusSec
                    PomodoroPhase.ShortBreak -> cfg.shortBreakSec
                    PomodoroPhase.LongBreak -> cfg.longBreakSec
                }

                MinuteSecondWheelPicker(
                    totalSeconds = currentSec,
                    onSecondsChanged = { nextSec ->
                        val updated = when (selectedPhaseTab) {
                            PomodoroPhase.Focus -> cfg.copy(focusSec = nextSec)
                            PomodoroPhase.ShortBreak -> cfg.copy(shortBreakSec = nextSec)
                            PomodoroPhase.LongBreak -> cfg.copy(longBreakSec = nextSec)
                        }
                        vm.updatePomodoroConfig(updated)
                    }
                )
            }

            // Sets Before Long Break
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("長休憩までのセット数", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (2..6).forEach { count ->
                        val selected = cfg.setsBeforeLongBreak == count
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) cs.primary else cs.surfaceContainer)
                                .clickable { vm.updatePomodoroConfig(cfg.copy(setsBeforeLongBreak = count)) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${count}回",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) cs.onPrimary else cs.onSurface
                            )
                        }
                    }
                }
            }

            // Phase Background Toggle & Selectors
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ステータス別に背景を変える", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                        Text("集中・小休憩・長休憩で背景を切り替え", fontSize = 12.sp, color = cs.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    StudySwitch(
                        checked = cfg.changeBgByPhase,
                        onCheckedChange = { vm.updatePomodoroConfig(cfg.copy(changeBgByPhase = it)) }
                    )
                }

                AnimatedVisibility(visible = cfg.changeBgByPhase) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        PhaseBgRow(
                            label = "集中",
                            selected = cfg.focusBg,
                            onSelect = { vm.updatePomodoroConfig(cfg.copy(focusBg = it)) }
                        )
                        PhaseBgRow(
                            label = "小休憩",
                            selected = cfg.shortBreakBg,
                            onSelect = { vm.updatePomodoroConfig(cfg.copy(shortBreakBg = it)) }
                        )
                        PhaseBgRow(
                            label = "長休憩",
                            selected = cfg.longBreakBg,
                            onSelect = { vm.updatePomodoroConfig(cfg.copy(longBreakBg = it)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseBgRow(
    label: String,
    selected: BackgroundPreset,
    onSelect: (BackgroundPreset) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackgroundPreset.entries.forEach { preset ->
                val active = preset == selected
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(preset.colors[0]))
                        .border(
                            width = if (active) 2.5.dp else 0.dp,
                            color = if (active) cs.onSurface else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onSelect(preset) },
                    contentAlignment = Alignment.Center
                ) {
                    if (active) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = preset.label,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsBackgroundPage(vm: StudyViewModel) {
    val cs = MaterialTheme.colorScheme
    val cfg = vm.backgroundConfig

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        SettingsSubPageHeader(title = "背景設定", onBack = { vm.backFromSettingsPage() })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Live Preview Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                AnimatedAbstractBackground(preset = cfg.selectedPreset)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${cfg.selectedPreset.label}（${cfg.selectedPreset.texture.label}）",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("毎回ランダムに選択", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    Text("開始ごとに背景をランダムに切り替え", fontSize = 12.sp, color = cs.onSurfaceVariant)
                }
                Spacer(Modifier.width(12.dp))
                StudySwitch(
                    checked = cfg.randomEachTime,
                    onCheckedChange = { vm.updateBackgroundConfig(cfg.copy(randomEachTime = it)) }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                BackgroundPreset.entries.forEachIndexed { idx, preset ->
                    val selected = cfg.selectedPreset == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(microStripShape(idx, BackgroundPreset.entries.size))
                            .background(if (selected) cs.primaryContainer else cs.surface)
                            .clickable { vm.updateBackgroundConfig(cfg.copy(selectedPreset = preset)) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                preset.colors.take(3).forEach { hex ->
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = preset.label,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) cs.onPrimaryContainer else cs.onSurface
                                )
                                Text(
                                    text = preset.texture.label,
                                    fontSize = 11.sp,
                                    color = if (selected) cs.onPrimaryContainer.copy(alpha = 0.75f) else cs.onSurfaceVariant
                                )
                            }
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsAppearancePage(vm: StudyViewModel) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        SettingsSubPageHeader(title = "テーマ・アイコン", onBack = { vm.backFromSettingsPage() })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Theme Mode
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("外観モード", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = vm.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) cs.primary else cs.surface)
                                .clickable { vm.updateThemeMode(mode) }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) cs.onPrimary else cs.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = cs.onSurface.copy(alpha = 0.07f))

            // Accent Color (2x5 grid)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("テーマカラー", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                StudyAccent.entries.chunked(5).forEach { rowAccents ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        rowAccents.forEach { accent ->
                            val selected = vm.accent == accent
                            val swatch = Color(accent.previewHex)
                            val checkTint = if (swatch.luminance() > 0.55f) Color.Black else Color.White
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .width(56.dp)
                                    .clickable { vm.updateAccent(accent) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 2.5.dp else 0.dp,
                                            color = if (selected) cs.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = checkTint, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = accent.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) cs.primary else cs.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = cs.onSurface.copy(alpha = 0.07f))

            // App Icon Presets (';' icon with auto-paired foreground color)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("アプリアイコン", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                AppIconPreset.entries.chunked(3).forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowIcons.forEach { preset ->
                            val selected = vm.appIconPreset == preset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (selected) cs.primaryContainer else cs.surface)
                                    .clickable { vm.updateAppIcon(preset) }
                                    .padding(vertical = 12.dp)
                            ) {
                                AppIconBadge(preset = preset, size = 46.dp)
                                Text(
                                    text = preset.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) cs.onPrimaryContainer else cs.onSurface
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
private fun SettingsBackupPage(vm: StudyViewModel) {
    val cs = MaterialTheme.colorScheme
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.exportBackupToUri(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImportUri = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        SettingsSubPageHeader(title = "バックアップ・復元", onBack = { vm.backFromSettingsPage() })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${vm.subjects.size}", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                    Text("登録教科", fontSize = 11.sp, color = cs.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${vm.sessions.size}", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                    Text("学習記録", fontSize = 11.sp, color = cs.onSurfaceVariant)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { exportLauncher.launch("m4na-backup.json") },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("JSON でバックアップを保存", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.surface, contentColor = cs.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("バックアップから復元", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    StudyConfirmDialog(
        visible = pendingImportUri != null,
        title = "バックアップを復元",
        message = "現在のデータをすべて置き換えて復元しますか？",
        confirmLabel = "置き換えて復元",
        isDanger = false,
        onConfirm = {
            pendingImportUri?.let { vm.importBackupFromUri(it, replaceAll = true) }
            pendingImportUri = null
        },
        onDismiss = { pendingImportUri = null }
    )
}
