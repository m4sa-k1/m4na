package me.m4sak1.m4na

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class TimerSnapshot(
    val active: Boolean = false,
    val subjectId: String = "",
    val subjectName: String = "",
    val subjectColorArgb: Long = 0xFF1A73E8,
    val mode: StudyMode = StudyMode.Stopwatch,
    val phase: PomodoroPhase = PomodoroPhase.Focus,
    val isPaused: Boolean = false,
    val displaySec: Long = 0L,
    val phaseTotalSec: Long = 0L,
    val accumulatedStudySec: Long = 0L,
    val completedSets: Int = 0,
    val totalSetsTarget: Int = 4,
    val backgroundPresetId: String = BackgroundPreset.CyanCoralGrain.id
)

internal data class RestoredSession(
    val snapshot: TimerSnapshot,
    val sessionStartWallMs: Long,
    val segmentStartElapsedMs: Long,
    val phaseElapsedBeforePauseMs: Long,
    val totalStudyMsBeforeCurrentFocus: Long
)

class StudyTimerService : Service() {

    companion object {
        private const val CHANNEL_ONGOING = "m4na_timer_ongoing"
        private const val CHANNEL_MILESTONE = "m4na_pomodoro_milestone"
        private const val NOTIF_ONGOING_ID = 1001
        private const val NOTIF_MILESTONE_ID = 1002

        const val ACTION_START = "me.m4sak1.m4na.action.START"
        const val ACTION_RESTORE = "me.m4sak1.m4na.action.RESTORE"
        const val ACTION_PAUSE_RESUME = "me.m4sak1.m4na.action.PAUSE_RESUME"
        const val ACTION_FINISH = "me.m4sak1.m4na.action.FINISH"

        const val EXTRA_SUBJECT_ID = "subject_id"
        const val EXTRA_SUBJECT_NAME = "subject_name"
        const val EXTRA_SUBJECT_COLOR = "subject_color"
        const val EXTRA_MODE = "mode"
        const val EXTRA_BG_PRESET = "bg_preset"

        private val _state = MutableStateFlow(TimerSnapshot())
        val state: StateFlow<TimerSnapshot> = _state.asStateFlow()

        private val _sessionSavedEvent = MutableStateFlow(0L)
        val sessionSavedEvent: StateFlow<Long> = _sessionSavedEvent.asStateFlow()

        fun startSession(
            context: Context,
            subject: Subject,
            mode: StudyMode,
            backgroundPreset: BackgroundPreset = BackgroundPreset.CyanCoralGrain
        ) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SUBJECT_ID, subject.id)
                putExtra(EXTRA_SUBJECT_NAME, subject.name)
                putExtra(EXTRA_SUBJECT_COLOR, subject.colorArgb)
                putExtra(EXTRA_MODE, mode.id)
                putExtra(EXTRA_BG_PRESET, backgroundPreset.id)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun restoreIfActive(context: Context): BackgroundPreset? {
            val cur = _state.value
            if (cur.active) {
                return BackgroundPreset.fromId(cur.backgroundPresetId)
            }
            val prefs = StudyPreferences(context)
            val saved = prefs.activeTimerState ?: return null
            val restored = computeRestoredSession(
                saved = saved,
                config = prefs.pomodoroConfig,
                nowWallMs = System.currentTimeMillis(),
                nowElapsedMs = SystemClock.elapsedRealtime()
            )
            _state.value = restored.snapshot
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_RESTORE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            return BackgroundPreset.fromId(saved.backgroundPresetId)
        }

        private fun phaseTargetSecFor(phase: PomodoroPhase, config: PomodoroConfig): Int = when (phase) {
            PomodoroPhase.Focus -> config.focusSec.coerceAtLeast(10)
            PomodoroPhase.ShortBreak -> config.shortBreakSec.coerceAtLeast(10)
            PomodoroPhase.LongBreak -> config.longBreakSec.coerceAtLeast(10)
        }

        internal fun computeRestoredSession(
            saved: ActiveTimerState,
            config: PomodoroConfig,
            nowWallMs: Long,
            nowElapsedMs: Long
        ): RestoredSession {
            val deltaMs = when {
                saved.isPaused -> 0L
                saved.savedElapsedMs > 0L && nowElapsedMs >= saved.savedElapsedMs ->
                    (nowElapsedMs - saved.savedElapsedMs).coerceAtLeast(0L)
                else -> (nowWallMs - saved.savedWallMs).coerceAtLeast(0L)
            }

            if (saved.mode == StudyMode.Stopwatch) {
                val phaseElapsedMs = saved.phaseElapsedBeforePauseMs + deltaMs
                val sec = phaseElapsedMs / 1000L
                return RestoredSession(
                    snapshot = TimerSnapshot(
                        active = true,
                        subjectId = saved.subjectId,
                        subjectName = saved.subjectName,
                        subjectColorArgb = saved.subjectColorArgb,
                        mode = saved.mode,
                        phase = PomodoroPhase.Focus,
                        isPaused = saved.isPaused,
                        displaySec = sec,
                        phaseTotalSec = 0L,
                        accumulatedStudySec = sec,
                        completedSets = 0,
                        totalSetsTarget = config.setsBeforeLongBreak,
                        backgroundPresetId = saved.backgroundPresetId
                    ),
                    sessionStartWallMs = saved.sessionStartWallMs,
                    segmentStartElapsedMs = nowElapsedMs,
                    phaseElapsedBeforePauseMs = phaseElapsedMs,
                    totalStudyMsBeforeCurrentFocus = 0L
                )
            }

            var phase = saved.phase
            var completedSets = saved.completedSets
            var totalStudyMs = saved.totalStudyMsBeforeCurrentFocus
            var phaseElapsedMs = saved.phaseElapsedBeforePauseMs + deltaMs

            while (!saved.isPaused) {
                val targetMs = phaseTargetSecFor(phase, config) * 1000L
                if (phaseElapsedMs < targetMs) break
                phaseElapsedMs -= targetMs
                if (phase == PomodoroPhase.Focus) {
                    totalStudyMs += targetMs
                    completedSets += 1
                    val isLong = completedSets % config.setsBeforeLongBreak.coerceAtLeast(1) == 0
                    phase = if (isLong) PomodoroPhase.LongBreak else PomodoroPhase.ShortBreak
                } else {
                    phase = PomodoroPhase.Focus
                }
            }

            val targetSec = phaseTargetSecFor(phase, config).toLong()
            val remainingSec = (targetSec - (phaseElapsedMs / 1000L)).coerceAtLeast(0L)
            val focusAccumulatedSec = if (phase == PomodoroPhase.Focus) {
                (totalStudyMs + phaseElapsedMs) / 1000L
            } else {
                totalStudyMs / 1000L
            }

            return RestoredSession(
                snapshot = TimerSnapshot(
                    active = true,
                    subjectId = saved.subjectId,
                    subjectName = saved.subjectName,
                    subjectColorArgb = saved.subjectColorArgb,
                    mode = StudyMode.Pomodoro,
                    phase = phase,
                    isPaused = saved.isPaused,
                    displaySec = remainingSec,
                    phaseTotalSec = targetSec,
                    accumulatedStudySec = focusAccumulatedSec,
                    completedSets = completedSets,
                    totalSetsTarget = config.setsBeforeLongBreak,
                    backgroundPresetId = saved.backgroundPresetId
                ),
                sessionStartWallMs = saved.sessionStartWallMs,
                segmentStartElapsedMs = nowElapsedMs,
                phaseElapsedBeforePauseMs = phaseElapsedMs,
                totalStudyMsBeforeCurrentFocus = totalStudyMs
            )
        }

        fun togglePause(context: Context) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_PAUSE_RESUME
            }
            context.startService(intent)
        }

        fun finishSession(context: Context) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_FINISH
            }
            context.startService(intent)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private lateinit var db: StudyDatabase
    private lateinit var prefs: StudyPreferences
    private lateinit var nm: NotificationManager

    private var sessionInitialized: Boolean = false
    private var sessionStartWallMs: Long = 0L
    private var segmentStartElapsedMs: Long = 0L
    private var phaseElapsedBeforePauseMs: Long = 0L
    private var totalStudyMsBeforeCurrentFocus: Long = 0L
    private var pomodoroConfig: PomodoroConfig = PomodoroConfig()

    override fun onCreate() {
        super.onCreate()
        db = StudyDatabase(this)
        prefs = StudyPreferences(this)
        nm = getSystemService(NotificationManager::class.java)
        ensureChannels()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val subjectId = intent.getStringExtra(EXTRA_SUBJECT_ID) ?: return START_NOT_STICKY
                val subjectName = intent.getStringExtra(EXTRA_SUBJECT_NAME) ?: "勉強"
                val subjectColor = intent.getLongExtra(EXTRA_SUBJECT_COLOR, 0xFF1A73E8)
                val mode = StudyMode.fromId(intent.getStringExtra(EXTRA_MODE) ?: StudyMode.Stopwatch.id)
                val bgPresetId = intent.getStringExtra(EXTRA_BG_PRESET) ?: BackgroundPreset.CyanCoralGrain.id
                beginNewSession(subjectId, subjectName, subjectColor, mode, bgPresetId)
            }
            ACTION_RESTORE, null -> {
                if (!sessionInitialized) {
                    if (!restoreSessionFromPrefs()) {
                        stopSelf()
                        return START_NOT_STICKY
                    }
                }
            }
            ACTION_PAUSE_RESUME -> {
                if (!sessionInitialized) restoreSessionFromPrefs()
                handlePauseResume()
            }
            ACTION_FINISH -> {
                if (!sessionInitialized) restoreSessionFromPrefs()
                handleFinish()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (sessionInitialized && _state.value.active) {
            persistActiveState()
        }
        super.onTaskRemoved(rootIntent)
    }

    private fun beginNewSession(
        subjectId: String,
        subjectName: String,
        subjectColor: Long,
        mode: StudyMode,
        bgPresetId: String
    ) {
        pomodoroConfig = prefs.pomodoroConfig
        sessionInitialized = true
        sessionStartWallMs = System.currentTimeMillis()
        segmentStartElapsedMs = SystemClock.elapsedRealtime()
        phaseElapsedBeforePauseMs = 0L
        totalStudyMsBeforeCurrentFocus = 0L

        val initialTotal = if (mode == StudyMode.Pomodoro) pomodoroConfig.focusSec.toLong() else 0L
        _state.value = TimerSnapshot(
            active = true,
            subjectId = subjectId,
            subjectName = subjectName,
            subjectColorArgb = subjectColor,
            mode = mode,
            phase = PomodoroPhase.Focus,
            isPaused = false,
            displaySec = initialTotal,
            phaseTotalSec = initialTotal,
            accumulatedStudySec = 0L,
            completedSets = 0,
            totalSetsTarget = pomodoroConfig.setsBeforeLongBreak,
            backgroundPresetId = bgPresetId
        )

        persistActiveState()
        acquireWakeLock()
        promoteForeground()
        startTicker()
    }

    private fun restoreSessionFromPrefs(): Boolean {
        val saved = prefs.activeTimerState ?: return false
        pomodoroConfig = prefs.pomodoroConfig
        val restored = computeRestoredSession(
            saved = saved,
            config = pomodoroConfig,
            nowWallMs = System.currentTimeMillis(),
            nowElapsedMs = SystemClock.elapsedRealtime()
        )
        sessionInitialized = true
        sessionStartWallMs = restored.sessionStartWallMs
        segmentStartElapsedMs = restored.segmentStartElapsedMs
        phaseElapsedBeforePauseMs = restored.phaseElapsedBeforePauseMs
        totalStudyMsBeforeCurrentFocus = restored.totalStudyMsBeforeCurrentFocus
        _state.value = restored.snapshot

        persistActiveState()
        acquireWakeLock()
        promoteForeground()
        if (!restored.snapshot.isPaused) {
            startTicker()
        }
        return true
    }

    private fun persistActiveState() {
        val cur = _state.value
        if (!cur.active) {
            prefs.activeTimerState = null
            return
        }
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val currentPhaseElapsedMs = if (cur.isPaused) {
            phaseElapsedBeforePauseMs
        } else {
            phaseElapsedBeforePauseMs + (nowElapsed - segmentStartElapsedMs).coerceAtLeast(0L)
        }
        prefs.activeTimerState = ActiveTimerState(
            subjectId = cur.subjectId,
            subjectName = cur.subjectName,
            subjectColorArgb = cur.subjectColorArgb,
            mode = cur.mode,
            phase = cur.phase,
            isPaused = cur.isPaused,
            completedSets = cur.completedSets,
            sessionStartWallMs = sessionStartWallMs,
            savedWallMs = nowWall,
            savedElapsedMs = nowElapsed,
            phaseElapsedBeforePauseMs = currentPhaseElapsedMs,
            totalStudyMsBeforeCurrentFocus = totalStudyMsBeforeCurrentFocus,
            backgroundPresetId = cur.backgroundPresetId
        )
    }

    private fun handlePauseResume() {
        val cur = _state.value
        if (!cur.active) return
        val now = SystemClock.elapsedRealtime()
        if (!cur.isPaused) {
            phaseElapsedBeforePauseMs += (now - segmentStartElapsedMs).coerceAtLeast(0L)
            _state.value = cur.copy(isPaused = true)
            tickJob?.cancel()
            persistActiveState()
            nm.notify(NOTIF_ONGOING_ID, buildOngoingNotification())
        } else {
            segmentStartElapsedMs = now
            _state.value = cur.copy(isPaused = false)
            persistActiveState()
            startTicker()
            nm.notify(NOTIF_ONGOING_ID, buildOngoingNotification())
        }
    }

    private fun handleFinish() {
        tickJob?.cancel()
        val cur = _state.value
        if (cur.active) {
            val nowElapsed = SystemClock.elapsedRealtime()
            val runningSegmentMs = if (cur.isPaused) 0L else (nowElapsed - segmentStartElapsedMs).coerceAtLeast(0L)
            val currentPhaseMs = phaseElapsedBeforePauseMs + runningSegmentMs
            val focusMs = if (cur.mode == StudyMode.Stopwatch || cur.phase == PomodoroPhase.Focus) {
                totalStudyMsBeforeCurrentFocus + currentPhaseMs
            } else {
                totalStudyMsBeforeCurrentFocus
            }
            val totalSec = (focusMs / 1000L).coerceAtLeast(0L)
            if (totalSec >= 1L) {
                db.insertSession(
                    StudySession(
                        id = UUID.randomUUID().toString(),
                        subjectId = cur.subjectId,
                        mode = cur.mode,
                        startedAt = sessionStartWallMs,
                        endedAt = System.currentTimeMillis(),
                        durationSec = totalSec,
                        pomodoroSets = cur.completedSets
                    )
                )
                _sessionSavedEvent.value = System.currentTimeMillis()
            }
        }
        sessionInitialized = false
        prefs.activeTimerState = null
        _state.value = TimerSnapshot()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                updateTick()
                delay(250L)
            }
        }
    }

    private fun updateTick() {
        val cur = _state.value
        if (!cur.active || cur.isPaused) return

        val now = SystemClock.elapsedRealtime()
        val phaseElapsedMs = phaseElapsedBeforePauseMs + (now - segmentStartElapsedMs).coerceAtLeast(0L)
        val phaseElapsedSec = phaseElapsedMs / 1000L

        if (cur.mode == StudyMode.Stopwatch) {
            val updated = cur.copy(
                displaySec = phaseElapsedSec,
                accumulatedStudySec = phaseElapsedSec
            )
            if (updated.displaySec != cur.displaySec) {
                _state.value = updated
                nm.notify(NOTIF_ONGOING_ID, buildOngoingNotification())
            }
        } else {
            val targetSec = phaseTargetSec(cur.phase).toLong()
            val remainingSec = (targetSec - phaseElapsedSec).coerceAtLeast(0L)
            val focusAccumulatedSec = if (cur.phase == PomodoroPhase.Focus) {
                (totalStudyMsBeforeCurrentFocus + phaseElapsedMs) / 1000L
            } else {
                totalStudyMsBeforeCurrentFocus / 1000L
            }

            if (phaseElapsedSec >= targetSec) {
                advancePomodoroPhase(cur, phaseElapsedMs)
            } else if (remainingSec != cur.displaySec) {
                _state.value = cur.copy(
                    displaySec = remainingSec,
                    phaseTotalSec = targetSec,
                    accumulatedStudySec = focusAccumulatedSec
                )
                nm.notify(NOTIF_ONGOING_ID, buildOngoingNotification())
            }
        }
    }

    private fun advancePomodoroPhase(cur: TimerSnapshot, finishedPhaseMs: Long) {
        val now = SystemClock.elapsedRealtime()
        var completedSets = cur.completedSets
        val nextPhase: PomodoroPhase
        val milestoneTitle: String
        val milestoneBody: String

        if (cur.phase == PomodoroPhase.Focus) {
            totalStudyMsBeforeCurrentFocus += finishedPhaseMs
            completedSets += 1
            val isLong = completedSets % pomodoroConfig.setsBeforeLongBreak.coerceAtLeast(1) == 0
            nextPhase = if (isLong) PomodoroPhase.LongBreak else PomodoroPhase.ShortBreak
            milestoneTitle = if (isLong) "長休憩の時間です" else "小休憩の時間です"
            milestoneBody = "${cur.subjectName} の集中（セット $completedSets）が完了しました"
        } else {
            nextPhase = PomodoroPhase.Focus
            milestoneTitle = "集中を再開しましょう"
            milestoneBody = "休憩が終了しました（${cur.subjectName}）"
        }

        segmentStartElapsedMs = now
        phaseElapsedBeforePauseMs = 0L
        val nextTargetSec = phaseTargetSec(nextPhase).toLong()

        _state.value = cur.copy(
            phase = nextPhase,
            displaySec = nextTargetSec,
            phaseTotalSec = nextTargetSec,
            accumulatedStudySec = totalStudyMsBeforeCurrentFocus / 1000L,
            completedSets = completedSets
        )
        persistActiveState()
        sendMilestoneNotification(milestoneTitle, milestoneBody)
        nm.notify(NOTIF_ONGOING_ID, buildOngoingNotification())
    }

    private fun phaseTargetSec(phase: PomodoroPhase): Int = phaseTargetSecFor(phase, pomodoroConfig)

    private fun promoteForeground() {
        val notification = buildOngoingNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ONGOING_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ONGOING_ID, notification)
        }
    }

    private fun buildOngoingNotification(): Notification {
        val cur = _state.value
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, StudyTimerService::class.java).apply { action = ACTION_PAUSE_RESUME },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val finishIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, StudyTimerService::class.java).apply { action = ACTION_FINISH },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val modeTitle = if (cur.mode == StudyMode.Pomodoro) {
            "${cur.subjectName} · ${cur.phase.label}"
        } else {
            "${cur.subjectName} · ストップウォッチ"
        }
        val statusSuffix = if (cur.isPaused) "（一時停止中）" else ""
        val timeText = "${formatDurationHms(cur.displaySec)}$statusSuffix"

        val pauseLabel = if (cur.isPaused) "再開" else "一時停止"

        return Notification.Builder(this, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_psychology_alt)
            .setContentTitle(modeTitle)
            .setContentText(timeText)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(null, pauseLabel, pauseIntent).build())
            .addAction(Notification.Action.Builder(null, "終了", finishIntent).build())
            .build()
    }

    private fun sendMilestoneNotification(title: String, body: String) {
        val openIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = Notification.Builder(this, CHANNEL_MILESTONE)
            .setSmallIcon(R.drawable.ic_psychology_alt)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIF_MILESTONE_ID, notif)
    }

    private fun ensureChannels() {
        val ongoing = NotificationChannel(
            CHANNEL_ONGOING,
            "勉強タイマー実行中",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "バックグラウンドで計測中のタイマー表示"
            setShowBadge(false)
        }
        val milestone = NotificationChannel(
            CHANNEL_MILESTONE,
            "ポモドーロ通知",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "集中と休憩の切り替わりをお知らせします"
            enableVibration(true)
        }
        nm.createNotificationChannel(ongoing)
        nm.createNotificationChannel(milestone)
    }

    private fun acquireWakeLock() {
        if (wakeLock == null) {
            val pm = getSystemService(PowerManager::class.java)
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "m4na:StudyTimerWakeLock").apply {
                setReferenceCounted(false)
                acquire(12 * 60 * 60 * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    override fun onDestroy() {
        tickJob?.cancel()
        releaseWakeLock()
        scope.cancel()
        super.onDestroy()
    }
}
