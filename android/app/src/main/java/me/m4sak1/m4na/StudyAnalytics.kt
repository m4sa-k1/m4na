package me.m4sak1.m4na

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class DaySubjectSegment(
    val subjectId: String,
    val subjectName: String,
    val colorArgb: Long,
    val seconds: Long
)

data class DayBarData(
    val date: LocalDate,
    val totalSec: Long,
    val segments: List<DaySubjectSegment>
)

data class SubjectShare(
    val subject: Subject,
    val totalSec: Long,
    val ratio: Float
)

data class TimeSlotBucket(
    val label: String,
    val subLabel: String,
    val totalSec: Long,
    val ratio: Float
)

data class StudySummary(
    val totalSec: Long,
    val monthSec: Long,
    val todaySec: Long,
    val subjectTodaySec: Map<String, Long>,
    val subjectTotalSec: Map<String, Long>
)

data class StudyAnalyticsReport(
    val streakDays: Int,
    val thisWeekSec: Long,
    val lastWeekSec: Long,
    val dailyAverageSec: Long,
    val activeDaysCount: Int,
    val totalPomodoroSets: Int,
    val avgSessionSec: Long,
    val totalSec: Long,
    val bestDaySec: Long,
    val subjectShares: List<SubjectShare>,
    val timeSlots: List<TimeSlotBucket>,
    val weekdayTotals: List<Pair<String, Long>>,
    val heatmapGrid: List<List<Long>>, // 7 weekdays (Mon..Sun) x 24 hours (0..23)
    val maxHeatmapSec: Long,
    val advices: List<String>
)

object StudyAnalytics {

    fun computeSummary(
        subjects: List<Subject>,
        sessions: List<StudySession>,
        zone: ZoneId = ZoneId.systemDefault()
    ): StudySummary {
        val today = LocalDate.now(zone)
        val currentMonth = YearMonth.from(today)

        var total = 0L
        var month = 0L
        var todayTotal = 0L
        val subjToday = mutableMapOf<String, Long>()
        val subjTotal = mutableMapOf<String, Long>()

        for (s in sessions) {
            total += s.durationSec
            subjTotal[s.subjectId] = (subjTotal[s.subjectId] ?: 0L) + s.durationSec
            val date = Instant.ofEpochMilli(s.startedAt).atZone(zone).toLocalDate()
            if (YearMonth.from(date) == currentMonth) {
                month += s.durationSec
            }
            if (date == today) {
                todayTotal += s.durationSec
                subjToday[s.subjectId] = (subjToday[s.subjectId] ?: 0L) + s.durationSec
            }
        }
        return StudySummary(
            totalSec = total,
            monthSec = month,
            todaySec = todayTotal,
            subjectTodaySec = subjToday,
            subjectTotalSec = subjTotal
        )
    }

    fun computeDailyTotals(
        sessions: List<StudySession>,
        zone: ZoneId = ZoneId.systemDefault()
    ): Map<LocalDate, Long> {
        val map = mutableMapOf<LocalDate, Long>()
        for (s in sessions) {
            val d = Instant.ofEpochMilli(s.startedAt).atZone(zone).toLocalDate()
            map[d] = (map[d] ?: 0L) + s.durationSec
        }
        return map
    }

    fun computeWeekBars(
        weekOffset: Int,
        subjects: List<Subject>,
        sessions: List<StudySession>,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<DayBarData> {
        val today = LocalDate.now(zone)
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusWeeks(weekOffset.toLong())
        val subjectMap = subjects.associateBy { it.id }

        val grouped = mutableMapOf<LocalDate, MutableMap<String, Long>>()
        for (s in sessions) {
            val d = Instant.ofEpochMilli(s.startedAt).atZone(zone).toLocalDate()
            if (!d.isBefore(monday) && !d.isAfter(monday.plusDays(6))) {
                val bySubj = grouped.getOrPut(d) { mutableMapOf() }
                bySubj[s.subjectId] = (bySubj[s.subjectId] ?: 0L) + s.durationSec
            }
        }

        return (0..6).map { offset ->
            val d = monday.plusDays(offset.toLong())
            val bySubj = grouped[d].orEmpty()
            val segments = subjects.mapNotNull { subj ->
                val sec = bySubj[subj.id] ?: 0L
                if (sec > 0L) DaySubjectSegment(subj.id, subj.name, subj.colorArgb, sec) else null
            } + bySubj.filterKeys { !subjectMap.containsKey(it) }.map { (id, sec) ->
                DaySubjectSegment(id, "削除済み教科", 0xFF8E8E96, sec)
            }
            DayBarData(
                date = d,
                totalSec = segments.sumOf { it.seconds },
                segments = segments
            )
        }
    }

    fun buildReport(
        subjects: List<Subject>,
        sessions: List<StudySession>,
        zone: ZoneId = ZoneId.systemDefault()
    ): StudyAnalyticsReport {
        val today = LocalDate.now(zone)
        val thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val lastMonday = thisMonday.minusWeeks(1)

        val dayTotals = mutableMapOf<LocalDate, Long>()
        val subjTotals = mutableMapOf<String, Long>()
        var thisWeekSec = 0L
        var lastWeekSec = 0L
        var totalPomodoroSets = 0

        // 4 time buckets: 朝(5-11), 昼(11-17), 夕(17-22), 夜(22-5)
        val slotTotals = LongArray(4)
        val weekdayTotals = LongArray(7) // Mon=0 .. Sun=6
        val heatmap = Array(7) { LongArray(24) }

        for (s in sessions) {
            val zdt = Instant.ofEpochMilli(s.startedAt).atZone(zone)
            val d = zdt.toLocalDate()
            dayTotals[d] = (dayTotals[d] ?: 0L) + s.durationSec
            subjTotals[s.subjectId] = (subjTotals[s.subjectId] ?: 0L) + s.durationSec
            totalPomodoroSets += s.pomodoroSets

            if (!d.isBefore(thisMonday) && !d.isAfter(thisMonday.plusDays(6))) {
                thisWeekSec += s.durationSec
            } else if (!d.isBefore(lastMonday) && !d.isAfter(lastMonday.plusDays(6))) {
                lastWeekSec += s.durationSec
            }

            val hour = zdt.hour.coerceIn(0, 23)
            val slotIdx = when (hour) {
                in 5..10 -> 0
                in 11..16 -> 1
                in 17..21 -> 2
                else -> 3
            }
            slotTotals[slotIdx] += s.durationSec
            val wdIdx = (d.dayOfWeek.value - 1).coerceIn(0, 6)
            weekdayTotals[wdIdx] += s.durationSec
            heatmap[wdIdx][hour] += s.durationSec
        }

        // Streak calculation (counting today or yesterday if today hasn't started yet)
        var streak = 0
        var cursor = if ((dayTotals[today] ?: 0L) > 0L) today else today.minusDays(1)
        while ((dayTotals[cursor] ?: 0L) > 0L) {
            streak++
            cursor = cursor.minusDays(1)
        }

        val totalSec = sessions.sumOf { it.durationSec }
        val activeDays = dayTotals.count { it.value > 0L }
        val dailyAvg = if (activeDays > 0) totalSec / activeDays else 0L
        val avgSession = if (sessions.isNotEmpty()) totalSec / sessions.size else 0L

        val subjectShares = subjects.mapNotNull { subj ->
            val sec = subjTotals[subj.id] ?: 0L
            if (sec > 0L && totalSec > 0L) {
                SubjectShare(subj, sec, sec.toFloat() / totalSec.toFloat())
            } else null
        }.sortedByDescending { it.totalSec }

        val slotMeta = listOf(
            "朝" to "5:00–11:00",
            "昼" to "11:00–17:00",
            "夕方" to "17:00–22:00",
            "深夜" to "22:00–5:00"
        )
        val maxSlot = slotTotals.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        val timeSlots = slotMeta.mapIndexed { i, (label, sub) ->
            TimeSlotBucket(
                label = label,
                subLabel = sub,
                totalSec = slotTotals[i],
                ratio = slotTotals[i].toFloat() / maxSlot.toFloat()
            )
        }

        val weekdayNames = listOf("月", "火", "水", "木", "金", "土", "日")
        val weekdayList = weekdayNames.mapIndexed { idx, name -> name to weekdayTotals[idx] }

        val advices = buildAdvices(
            sessions = sessions,
            streak = streak,
            thisWeekSec = thisWeekSec,
            lastWeekSec = lastWeekSec,
            subjectShares = subjectShares,
            timeSlots = timeSlots,
            avgSessionSec = avgSession
        )

        val heatmapGrid = heatmap.map { it.toList() }
        val maxHeatmapSec = heatmap.maxOfOrNull { row -> row.maxOrNull() ?: 0L } ?: 0L
        val bestDaySec = dayTotals.values.maxOrNull() ?: 0L

        return StudyAnalyticsReport(
            streakDays = streak,
            thisWeekSec = thisWeekSec,
            lastWeekSec = lastWeekSec,
            dailyAverageSec = dailyAvg,
            activeDaysCount = activeDays,
            totalPomodoroSets = totalPomodoroSets,
            avgSessionSec = avgSession,
            totalSec = totalSec,
            bestDaySec = bestDaySec,
            subjectShares = subjectShares,
            timeSlots = timeSlots,
            weekdayTotals = weekdayList,
            heatmapGrid = heatmapGrid,
            maxHeatmapSec = maxHeatmapSec,
            advices = advices
        )
    }

    private fun buildAdvices(
        sessions: List<StudySession>,
        streak: Int,
        thisWeekSec: Long,
        lastWeekSec: Long,
        subjectShares: List<SubjectShare>,
        timeSlots: List<TimeSlotBucket>,
        avgSessionSec: Long
    ): List<String> {
        if (sessions.isEmpty()) {
            return listOf(
                "まだ学習データがありません。ホーム画面から教科を選んで最初のセッションを記録しましょう！",
                "ポモドーロ（25分集中＋5分休憩）から始めると集中リズムを作りやすくなります。"
            )
        }
        val list = mutableListOf<String>()

        if (streak >= 3) {
            list += "${streak}日連続で学習を継続中です。この習慣を崩さず、まずは短時間でも毎日机に向かうのが効果的です。"
        } else if (streak == 0) {
            list += "今日はまだ記録がありません。まずは5分だけでもストップウォッチを動かして記録を繋ぎましょう。"
        }

        if (lastWeekSec > 0L) {
            val diffPct = ((thisWeekSec - lastWeekSec) * 100 / lastWeekSec).toInt()
            if (diffPct >= 15) {
                list += "今週は先週比 +$diffPct% のペースで学習時間が増えています！オーバーワークにならないよう休憩も挟みましょう。"
            } else if (diffPct <= -20) {
                list += "今週は先週よりややペースが落ちています（${diffPct}%）。ハードルを下げて得意科目から着手するのがおすすめです。"
            }
        }

        if (subjectShares.size >= 2) {
            val top = subjectShares.first()
            val bottom = subjectShares.last()
            if (top.ratio > 0.65f) {
                list += "「${top.subject.name}」が全体の ${(top.ratio * 100).toInt()}% を占めています。バランスを意識するなら「${bottom.subject.name}」にも少し時間を配分してみましょう。"
            }
        }

        val bestSlot = timeSlots.maxByOrNull { it.totalSec }
        if (bestSlot != null && bestSlot.totalSec > 0L) {
            list += "最も集中して記録できている時間帯は「${bestSlot.label}（${bestSlot.subLabel}）」です。重い課題はこの時間帯に置くと効率的です。"
        }

        if (avgSessionSec in 1L..900L) {
            list += "1回あたりの平均学習時間は ${formatDurationJa(avgSessionSec)} です。ポモドーロモードで25分のまとまった集中ブロックを作るのもおすすめです。"
        }

        if (list.isEmpty()) {
            list += "安定したペースで学習できています。引き続き記録を積み重ねていきましょう。"
        }
        return list
    }
}
