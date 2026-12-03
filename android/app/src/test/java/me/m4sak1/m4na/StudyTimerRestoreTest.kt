package me.m4sak1.m4na

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyTimerRestoreTest {

    @Test
    fun stopwatch_restoresElapsedTimeAcrossAppRestart() {
        val saved = ActiveTimerState(
            subjectId = "s1",
            subjectName = "数学",
            subjectColorArgb = 0xFF1A73E8,
            mode = StudyMode.Stopwatch,
            phase = PomodoroPhase.Focus,
            isPaused = false,
            completedSets = 0,
            sessionStartWallMs = 1_000_000L,
            savedWallMs = 1_060_000L,
            savedElapsedMs = 500_000L,
            phaseElapsedBeforePauseMs = 60_000L,
            totalStudyMsBeforeCurrentFocus = 0L,
            backgroundPresetId = BackgroundPreset.CyanCoralGrain.id
        )

        val restored = StudyTimerService.computeRestoredSession(
            saved = saved,
            config = PomodoroConfig(),
            nowWallMs = 1_180_000L,
            nowElapsedMs = 620_000L
        )

        assertTrue(restored.snapshot.active)
        assertFalse(restored.snapshot.isPaused)
        assertEquals(180L, restored.snapshot.displaySec)
        assertEquals(180L, restored.snapshot.accumulatedStudySec)
    }

    @Test
    fun pausedTimer_preservesPausedDurationWithoutAdvancing() {
        val saved = ActiveTimerState(
            subjectId = "s1",
            subjectName = "英語",
            subjectColorArgb = 0xFF1A73E8,
            mode = StudyMode.Stopwatch,
            phase = PomodoroPhase.Focus,
            isPaused = true,
            completedSets = 0,
            sessionStartWallMs = 1_000_000L,
            savedWallMs = 1_060_000L,
            savedElapsedMs = 500_000L,
            phaseElapsedBeforePauseMs = 60_000L,
            totalStudyMsBeforeCurrentFocus = 0L,
            backgroundPresetId = BackgroundPreset.MintVioletGrain.id
        )

        val restored = StudyTimerService.computeRestoredSession(
            saved = saved,
            config = PomodoroConfig(),
            nowWallMs = 2_000_000L,
            nowElapsedMs = 1_440_000L
        )

        assertTrue(restored.snapshot.active)
        assertTrue(restored.snapshot.isPaused)
        assertEquals(60L, restored.snapshot.displaySec)
    }

    @Test
    fun pomodoro_advancesPhaseWhenFocusCompletedWhileClosed() {
        val config = PomodoroConfig(
            focusSec = 1500,
            shortBreakSec = 300,
            longBreakSec = 900,
            setsBeforeLongBreak = 4
        )
        val saved = ActiveTimerState(
            subjectId = "s1",
            subjectName = "物理",
            subjectColorArgb = 0xFF1A73E8,
            mode = StudyMode.Pomodoro,
            phase = PomodoroPhase.Focus,
            isPaused = false,
            completedSets = 0,
            sessionStartWallMs = 1_000_000L,
            savedWallMs = 2_440_000L,
            savedElapsedMs = 500_000L,
            phaseElapsedBeforePauseMs = 1_440_000L,
            totalStudyMsBeforeCurrentFocus = 0L,
            backgroundPresetId = BackgroundPreset.CyanCoralGrain.id
        )

        val restored = StudyTimerService.computeRestoredSession(
            saved = saved,
            config = config,
            nowWallMs = 2_560_000L,
            nowElapsedMs = 620_000L
        )

        assertTrue(restored.snapshot.active)
        assertEquals(PomodoroPhase.ShortBreak, restored.snapshot.phase)
        assertEquals(1, restored.snapshot.completedSets)
        assertEquals(240L, restored.snapshot.displaySec)
        assertEquals(1500L, restored.snapshot.accumulatedStudySec)
    }
}
