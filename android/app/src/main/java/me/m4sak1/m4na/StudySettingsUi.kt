package me.m4sak1.m4na

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StudySettingsScreen(
    vm: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    AnimatedContent(
        targetState = vm.settingsPage,
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        transitionSpec = {
            val forward = targetState != SettingsPage.Root
            if (forward) {
                (slideInHorizontally(M4naMotion.expressiveSpatial()) { it / 4 } + fadeIn(M4naMotion.effectsTween()))
                    .togetherWith(slideOutHorizontally(M4naMotion.expressiveSpatial()) { -it / 5 } + fadeOut(M4naMotion.effectsTween(120)))
            } else {
                (slideInHorizontally(M4naMotion.expressiveSpatial()) { -it / 5 } + fadeIn(M4naMotion.effectsTween()))
                    .togetherWith(slideOutHorizontally(M4naMotion.expressiveSpatial()) { it / 4 } + fadeOut(M4naMotion.effectsTween(120)))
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "設定",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = cs.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )

        SettingsMenuCard(
            icon = Icons.Rounded.Book,
            title = "教科設定",
            subtitle = "追加・編集・削除・色分け・ホーム並び替え（${vm.subjects.size}件）",
            onClick = { vm.openSettingsPage(SettingsPage.Subjects) }
        )
        SettingsMenuCard(
            icon = Icons.Rounded.Timer,
            title = "ポモドーロ設定",
            subtitle = "集中 ${formatDurationJa(vm.pomodoroConfig.focusSec.toLong())} · 休憩 ${formatDurationJa(vm.pomodoroConfig.shortBreakSec.toLong())} · 状態別背景",
            onClick = { vm.openSettingsPage(SettingsPage.Pomodoro) }
        )
        SettingsMenuCard(
            icon = Icons.Rounded.Gradient,
            title = "背景設定",
            subtitle = if (vm.backgroundConfig.randomEachTime) "毎回ランダム選択" else vm.backgroundConfig.selectedPreset.label,
            onClick = { vm.openSettingsPage(SettingsPage.Background) }
        )
        SettingsMenuCard(
            icon = Icons.Rounded.Palette,
            title = "テーマ・アプリアイコン",
            subtitle = "${vm.themeMode.label} · ${vm.accent.label} · アイコン: ${vm.appIconPreset.label}",
            onClick = { vm.openSettingsPage(SettingsPage.Appearance) }
        )
        SettingsMenuCard(
            icon = Icons.Rounded.Backup,
            title = "データのバックアップと復元",
            subtitle = "ローカル JSON エクスポート・インポート（記録 ${vm.sessions.size}件）",
            onClick = { vm.openSettingsPage(SettingsPage.Backup) }
        )
    }
}

@Composable
private fun SettingsMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(cs.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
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
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Text(subtitle, fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSubjectsPage(vm: StudyViewModel) {
    val cs = MaterialTheme.colorScheme
    var editingSubject by remember { mutableStateOf<Subject?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingSubject by remember { mutableStateOf<Subject?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(vm.subjects, key = { _, s -> s.id }) { idx, subject ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(cs.surface)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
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
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(subject.color)
                        )
                        Text(subject.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { vm.moveSubject(idx, -1) },
                            enabled = idx > 0,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = "上へ",
                                tint = if (idx > 0) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.25f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { vm.moveSubject(idx, 1) },
                            enabled = idx < vm.subjects.lastIndex,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ArrowDownward,
                                contentDescription = "下へ",
                                tint = if (idx < vm.subjects.lastIndex) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.25f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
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

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsSubPageHeader(title = "ポモドーロ設定", onBack = { vm.backFromSettingsPage() })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Custom Infinite Scroll Time Picker Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("時間設定（無限スクロール）", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PomodoroPhase.entries.forEach { phase ->
                        val selected = selectedPhaseTab == phase
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) cs.primary else cs.surfaceContainer)
                                .clickable { selectedPhaseTab = phase }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = phase.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) cs.onPrimary else cs.onSurface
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

            // Sets before long break
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("長休憩までのセット数", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (2..6).forEach { count ->
                        val selected = cfg.setsBeforeLongBreak == count
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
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

            // Status-based Background Toggle & Per-phase Selection
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ステータス別に背景を変える", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                        Text("集中・小休憩・長休憩ごとに異なる背景を表示", fontSize = 12.sp, color = cs.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    StudySwitch(
                        checked = cfg.changeBgByPhase,
                        onCheckedChange = { vm.updatePomodoroConfig(cfg.copy(changeBgByPhase = it)) }
                    )
                }

                AnimatedVisibility(visible = cfg.changeBgByPhase) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PhaseBgRow(
                            label = "集中中の背景",
                            selected = cfg.focusBg,
                            onSelect = { vm.updatePomodoroConfig(cfg.copy(focusBg = it)) }
                        )
                        PhaseBgRow(
                            label = "小休憩の背景",
                            selected = cfg.shortBreakBg,
                            onSelect = { vm.updatePomodoroConfig(cfg.copy(shortBreakBg = it)) }
                        )
                        PhaseBgRow(
                            label = "長休憩の背景",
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackgroundPreset.entries.forEach { preset ->
                val active = preset == selected
                Box(
                    modifier = Modifier
                        .size(34.dp)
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
                            modifier = Modifier.size(16.dp)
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

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsSubPageHeader(title = "背景設定", onBack = { vm.backFromSettingsPage() })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Preview Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(28.dp))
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

            // Random Each Time Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surface)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("毎回ランダムに選択", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    Text("勉強開始ごとに背景をランダムに切り替えます", fontSize = 12.sp, color = cs.onSurfaceVariant)
                }
                Spacer(Modifier.width(12.dp))
                StudySwitch(
                    checked = cfg.randomEachTime,
                    onCheckedChange = { vm.updateBackgroundConfig(cfg.copy(randomEachTime = it)) }
                )
            }

            // Presets
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("背景プリセット", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                BackgroundPreset.entries.forEach { preset ->
                    val selected = cfg.selectedPreset == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) cs.primaryContainer else cs.surfaceContainer)
                            .clickable { vm.updateBackgroundConfig(cfg.copy(selectedPreset = preset)) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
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
    Column(modifier = Modifier.fillMaxSize()) {
        SettingsSubPageHeader(title = "テーマ・アイコン", onBack = { vm.backFromSettingsPage() })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Theme Mode
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("外観モード", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = vm.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) cs.primary else cs.surfaceContainer)
                                .clickable { vm.updateThemeMode(mode) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) cs.onPrimary else cs.onSurface
                            )
                        }
                    }
                }
            }

            // Accent Color (5 standard + 5 neon in 2x5 grid)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("テーマカラー", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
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

            // App Icon Presets (Psychology Alt with auto-paired foreground color)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("アプリアイコン", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Text("背景色に合わせてアイコン線色が自動ペアリングされます", fontSize = 12.sp, color = cs.onSurfaceVariant)

                AppIconPreset.entries.chunked(3).forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowIcons.forEach { preset ->
                            val selected = vm.appIconPreset == preset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (selected) cs.primaryContainer else cs.surfaceContainer)
                                    .clickable { vm.updateAppIcon(preset) }
                                    .padding(vertical = 12.dp)
                            ) {
                                AppIconBadge(preset = preset, size = 48.dp)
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

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsSubPageHeader(title = "バックアップ・復元", onBack = { vm.backFromSettingsPage() })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("ローカルデータ統計", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Text("登録教科数: ${vm.subjects.size}件", fontSize = 13.sp, color = cs.onSurfaceVariant)
                Text("学習セッション記録数: ${vm.sessions.size}件", fontSize = 13.sp, color = cs.onSurfaceVariant)
            }

            Button(
                onClick = { exportLauncher.launch("m4na-backup.json") },
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("JSON でバックアップを保存", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cs.surfaceContainerHigh, contentColor = cs.onSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("バックアップから復元", fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
