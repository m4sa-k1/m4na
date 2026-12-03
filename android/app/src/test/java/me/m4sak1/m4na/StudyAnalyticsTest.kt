package me.m4sak1.m4na

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StudyAnalyticsTest {

    private val zone = ZoneId.of("Asia/Tokyo")

    private fun epochAt(date: LocalDate, hour: Int): Long {
        return date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    }

    @Test
    fun summaryAndWeekBars_computeAccurateTotals() {
        val today = LocalDate.now(zone)
        val math = Subject("s1", "数学", 0xFFFF1744, 0, 0L)
        val eng = Subject("s2", "英語", 0xFF1A73E8, 1, 0L)

        val sessions = listOf(
            StudySession("1", "s1", StudyMode.Pomodoro, epochAt(today, 9), epochAt(today, 10), 1500L, 1),
            StudySession("2", "s2", StudyMode.Stopwatch, epochAt(today, 14), epochAt(today, 15), 2400L, 0)
        )

        val summary = StudyAnalytics.computeSummary(listOf(math, eng), sessions, zone)
        assertEquals(3900L, summary.totalSec)
        assertEquals(3900L, summary.todaySec)
        assertEquals(1500L, summary.subjectTodaySec["s1"])
        assertEquals(2400L, summary.subjectTodaySec["s2"])

        val weekBars = StudyAnalytics.computeWeekBars(0, listOf(math, eng), sessions, zone)
        assertEquals(7, weekBars.size)
        val todayBar = weekBars.first { it.date == today }
        assertEquals(3900L, todayBar.totalSec)
        assertEquals(2, todayBar.segments.size)
    }

    @Test
    fun report_computesStreakAndAdvices() {
        val today = LocalDate.now(zone)
        val math = Subject("s1", "数学", 0xFFFF1744, 0, 0L)
        val sessions = listOf(
            StudySession("1", "s1", StudyMode.Pomodoro, epochAt(today, 8), epochAt(today, 8), 1800L, 1),
            StudySession("2", "s1", StudyMode.Pomodoro, epochAt(today.minusDays(1), 8), epochAt(today.minusDays(1), 8), 1800L, 1),
            StudySession("3", "s1", StudyMode.Pomodoro, epochAt(today.minusDays(2), 8), epochAt(today.minusDays(2), 8), 1800L, 1)
        )

        val report = StudyAnalytics.buildReport(listOf(math), sessions, zone)
        assertEquals(3, report.streakDays)
        assertEquals(3, report.totalPomodoroSets)
        assertTrue(report.advices.isNotEmpty())
    }
}
