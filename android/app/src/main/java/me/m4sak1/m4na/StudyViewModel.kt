package me.m4sak1.m4na

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class MainTab(val label: String) {
    Home("ホーム"),
    History("履歴"),
    Analytics("分析"),
    Settings("設定")
}

enum class SettingsPage(val title: String) {
    Root("設定"),
    Subjects("教科設定"),
    Pomodoro("ポモドーロ設定"),
    Background("背景設定"),
    Appearance("テーマ"),
    Backup("バックアップ・復元")
}

class StudyViewModel(app: Application) : AndroidViewModel(app) {

    private val db = StudyDatabase(app)
    val prefs = StudyPreferences(app)

    val timerState: StateFlow<TimerSnapshot> = StudyTimerService.state

    var currentTab by mutableStateOf(MainTab.Home)
        private set

    var settingsPage by mutableStateOf(SettingsPage.Root)
        private set

    var subjects by mutableStateOf<List<Subject>>(emptyList())
        private set

    var sessions by mutableStateOf<List<StudySession>>(emptyList())
        private set

    var weekOffset by mutableIntStateOf(0)
        private set

    var themeMode by mutableStateOf(prefs.themeMode)
        private set

    var accent by mutableStateOf(prefs.accent)
        private set

    var appIconPreset by mutableStateOf(prefs.appIconPreset)
        private set

    var backgroundConfig by mutableStateOf(prefs.backgroundConfig)
        private set

    var pomodoroConfig by mutableStateOf(prefs.pomodoroConfig)
        private set

    /** Non-null when user tapped a subject and is choosing Pomodoro vs Stopwatch. */
    var pendingSubjectForModeSelect by mutableStateOf<Subject?>(null)
        private set

    /** Active background preset resolved for the current overlay/session. */
    var sessionBackgroundPreset by mutableStateOf(prefs.backgroundConfig.selectedPreset)
        private set

    var statusBanner by mutableStateOf<String?>(null)
        private set

    init {
        StudyTimerService.restoreIfActive(app)?.let { restoredBg ->
            sessionBackgroundPreset = restoredBg
        }
        reloadAll()
        viewModelScope.launch {
            StudyTimerService.sessionSavedEvent.collect { ts ->
                if (ts > 0L) reloadSessions()
            }
        }
    }

    fun reloadAll() {
        viewModelScope.launch {
            val (subj, sess) = withContext(Dispatchers.IO) {
                db.getSubjects() to db.getAllSessions()
            }
            subjects = subj
            sessions = sess
        }
    }

    fun reloadSessions() {
        viewModelScope.launch {
            sessions = withContext(Dispatchers.IO) { db.getAllSessions() }
        }
    }

    fun selectTab(tab: MainTab) {
        currentTab = tab
        if (tab != MainTab.Settings) {
            settingsPage = SettingsPage.Root
        }
    }

    fun openSettingsPage(page: SettingsPage) {
        settingsPage = page
    }

    fun backFromSettingsPage(): Boolean {
        if (settingsPage != SettingsPage.Root) {
            settingsPage = SettingsPage.Root
            return true
        }
        return false
    }

    fun shiftWeek(delta: Int) {
        val next = (weekOffset + delta).coerceAtMost(0)
        weekOffset = next
    }

    fun openModeSelector(subject: Subject) {
        sessionBackgroundPreset = resolveBackgroundForStart()
        pendingSubjectForModeSelect = subject
    }

    fun dismissModeSelector() {
        pendingSubjectForModeSelect = null
    }

    fun startStudy(subject: Subject, mode: StudyMode) {
        pendingSubjectForModeSelect = null
        StudyTimerService.startSession(getApplication(), subject, mode, sessionBackgroundPreset)
    }

    fun togglePauseStudy() {
        StudyTimerService.togglePause(getApplication())
    }

    fun finishStudy() {
        StudyTimerService.finishSession(getApplication())
    }

    private fun resolveBackgroundForStart(): BackgroundPreset {
        return if (backgroundConfig.randomEachTime) {
            BackgroundPreset.entries.random()
        } else {
            backgroundConfig.selectedPreset
        }
    }

    fun currentStudyBackground(timer: TimerSnapshot): BackgroundPreset {
        if (timer.active && timer.mode == StudyMode.Pomodoro && pomodoroConfig.changeBgByPhase) {
            return when (timer.phase) {
                PomodoroPhase.Focus -> pomodoroConfig.focusBg
                PomodoroPhase.ShortBreak -> pomodoroConfig.shortBreakBg
                PomodoroPhase.LongBreak -> pomodoroConfig.longBreakBg
            }
        }
        if (timer.active) {
            return BackgroundPreset.fromId(timer.backgroundPresetId)
        }
        return sessionBackgroundPreset
    }

    // --- Subject CRUD & Reorder ---

    fun addSubject(name: String, colorArgb: Long) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val nextOrder = (subjects.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val subject = Subject(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            colorArgb = colorArgb,
            sortOrder = nextOrder,
            createdAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.upsertSubject(subject) }
            subjects = subjects + subject
        }
    }

    fun updateSubject(subject: Subject, newName: String, newColorArgb: Long) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val updated = subject.copy(name = trimmed, colorArgb = newColorArgb)
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.upsertSubject(updated) }
            subjects = subjects.map { if (it.id == updated.id) updated else it }
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.deleteSubject(subjectId) }
            subjects = subjects.filterNot { it.id == subjectId }
        }
    }

    // --- Session Manual Add / Edit / Delete ---

    fun upsertSession(
        existingId: String?,
        subjectId: String,
        mode: StudyMode,
        startedAt: Long,
        durationSec: Long,
        pomodoroSets: Int = 0
    ) {
        val safeSec = durationSec.coerceAtLeast(1L)
        val session = StudySession(
            id = existingId ?: UUID.randomUUID().toString(),
            subjectId = subjectId,
            mode = mode,
            startedAt = startedAt,
            endedAt = startedAt + safeSec * 1000L,
            durationSec = safeSec,
            pomodoroSets = pomodoroSets
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.insertSession(session) }
            reloadSessions()
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.deleteSession(sessionId) }
            sessions = sessions.filterNot { it.id == sessionId }
        }
    }

    fun reorderSubjects(newOrder: List<Subject>) {
        val reordered = newOrder.mapIndexed { idx, s -> s.copy(sortOrder = idx) }
        subjects = reordered
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.updateSubjectOrders(reordered.map { it.id }) }
        }
    }

    // --- Settings Updates ---

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        prefs.themeMode = mode
    }

    fun updateAccent(newAccent: StudyAccent) {
        accent = newAccent
        prefs.accent = newAccent
    }

    fun updateBackgroundConfig(config: BackgroundConfig) {
        backgroundConfig = config
        prefs.backgroundConfig = config
        if (!config.randomEachTime) {
            sessionBackgroundPreset = config.selectedPreset
        }
    }

    fun updatePomodoroConfig(config: PomodoroConfig) {
        pomodoroConfig = config
        prefs.pomodoroConfig = config
    }

    fun updateAppIcon(preset: AppIconPreset) {
        appIconPreset = preset
        prefs.appIconPreset = preset
        val app = getApplication<Application>()
        val pm = app.packageManager
        for (entry in AppIconPreset.entries) {
            val state = if (entry == preset) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            pm.setComponentEnabledSetting(
                ComponentName(app, entry.aliasClassName),
                state,
                PackageManager.DONT_KILL_APP
            )
        }
        statusBanner = "アプリアイコンを「${preset.label}」に変更しました"
    }

    // --- Backup / Restore ---

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = db.exportBackupJson(prefs)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("出力ストリームを開けませんでした")
                }
            }
            statusBanner = result.fold(
                onSuccess = { "バックアップを保存しました" },
                onFailure = { "保存に失敗しました: ${it.message}" }
            )
        }
    }

    fun importBackupFromUri(uri: Uri, replaceAll: Boolean) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("ファイルを読み込めませんでした")
                    db.importBackupJson(text, replaceAll, prefs)
                }
            }
            result.fold(
                onSuccess = { (subjCount, sessCount) ->
                    themeMode = prefs.themeMode
                    accent = prefs.accent
                    backgroundConfig = prefs.backgroundConfig
                    pomodoroConfig = prefs.pomodoroConfig
                    reloadAll()
                    statusBanner = "復元完了（教科 ${subjCount}件 / 記録 ${sessCount}件）"
                },
                onFailure = {
                    statusBanner = "復元に失敗しました: ${it.message}"
                }
            )
        }
    }

    fun consumeStatusBanner() {
        statusBanner = null
    }
}
