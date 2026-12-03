package me.m4sak1.m4na

import androidx.compose.ui.graphics.Color

data class Subject(
    val id: String,
    val name: String,
    val colorArgb: Long,
    val sortOrder: Int,
    val createdAt: Long
) {
    val color: Color get() = Color(colorArgb)
}

enum class StudyMode(val id: String, val label: String) {
    Pomodoro("pomodoro", "ポモドーロ"),
    Stopwatch("stopwatch", "ストップウォッチ");

    companion object {
        fun fromId(id: String): StudyMode = entries.firstOrNull { it.id == id } ?: Stopwatch
    }
}

enum class PomodoroPhase(val label: String) {
    Focus("集中"),
    ShortBreak("小休憩"),
    LongBreak("長休憩")
}

data class StudySession(
    val id: String,
    val subjectId: String,
    val mode: StudyMode,
    val startedAt: Long,
    val endedAt: Long,
    val durationSec: Long,
    val pomodoroSets: Int
)

enum class ThemeMode(val id: String, val label: String) {
    System("system", "システム"),
    Light("light", "ライト"),
    Dark("dark", "ダーク"),
    Charcoal("charcoal", "濃い灰色");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: System
    }
}

enum class StudyAccent(val id: String, val label: String, val previewHex: Long) {
    Mono("mono", "モノクロ", 0xFF111113),
    Lavender("lavender", "ラベンダー", 0xFF6750A4),
    Rose("rose", "ローズ", 0xFFD81B60),
    Ocean("ocean", "オーシャン", 0xFF1A73E8),
    Amber("amber", "アンバー", 0xFFD97706),
    NeonLime("neon_lime", "ネオンライム", 0xFFAAFF00),
    NeonCyan("neon_cyan", "ネオンシアン", 0xFF00E5FF),
    NeonPink("neon_pink", "ネオンピンク", 0xFFFF1F8F),
    NeonYellow("neon_yellow", "ネオンイエロー", 0xFFFFEA00),
    NeonOrange("neon_orange", "ネオンオレンジ", 0xFFFF5E00);

    companion object {
        fun fromId(id: String?): StudyAccent = entries.firstOrNull { it.id == id } ?: Ocean
    }
}

enum class BackgroundTexture(val id: String, val label: String) {
    Grain("grain", "ザラザラ質感"),
    Ambient("ambient", "なめらか")
}

enum class BackgroundPreset(
    val id: String,
    val label: String,
    val texture: BackgroundTexture,
    val colors: List<Long>
) {
    CyanCoralGrain(
        id = "cyan_coral_grain",
        label = "スカイ＆コーラル",
        texture = BackgroundTexture.Grain,
        colors = listOf(0xFF12B8FF, 0xFF0077FF, 0xFFFF4D5A, 0xFF28D7FF)
    ),
    MintVioletGrain(
        id = "mint_violet_grain",
        label = "ミント＆バイオレット",
        texture = BackgroundTexture.Grain,
        colors = listOf(0xFF00D4A4, 0xFF1E90FF, 0xFF8E54E9, 0xFF43E97B)
    ),
    SunsetAmberGrain(
        id = "sunset_amber_grain",
        label = "サンセットグレイン",
        texture = BackgroundTexture.Grain,
        colors = listOf(0xFFFF6B6B, 0xFFFFB347, 0xFFD81B60, 0xFFFF8E53)
    ),
    DuskAmberAmbient(
        id = "dusk_amber_ambient",
        label = "ダスクアンバー",
        texture = BackgroundTexture.Ambient,
        colors = listOf(0xFF7B3F8C, 0xFFB86E1A, 0xFF2B1B3D, 0xFF6B4E23)
    ),
    DeepOceanAmbient(
        id = "deep_ocean_ambient",
        label = "ディープオーシャン",
        texture = BackgroundTexture.Ambient,
        colors = listOf(0xFF0B2545, 0xFF134074, 0xFF1E6091, 0xFF0A192F)
    ),
    AuroraForestAmbient(
        id = "aurora_forest_ambient",
        label = "オーロラフォレスト",
        texture = BackgroundTexture.Ambient,
        colors = listOf(0xFF0F3D3E, 0xFF1A6B5A, 0xFF2C3E50, 0xFF134E4A)
    ),
    RoseQuartzAmbient(
        id = "rose_quartz_ambient",
        label = "ローズクォーツ",
        texture = BackgroundTexture.Ambient,
        colors = listOf(0xFF4A154B, 0xFF9D174D, 0xFF31102F, 0xFFBE185D)
    );

    companion object {
        fun fromId(id: String?): BackgroundPreset = entries.firstOrNull { it.id == id } ?: CyanCoralGrain
    }
}

data class PomodoroConfig(
    val focusSec: Int = 25 * 60,
    val shortBreakSec: Int = 5 * 60,
    val longBreakSec: Int = 15 * 60,
    val setsBeforeLongBreak: Int = 4,
    val changeBgByPhase: Boolean = true,
    val focusBg: BackgroundPreset = BackgroundPreset.CyanCoralGrain,
    val shortBreakBg: BackgroundPreset = BackgroundPreset.MintVioletGrain,
    val longBreakBg: BackgroundPreset = BackgroundPreset.DuskAmberAmbient
)

data class BackgroundConfig(
    val selectedPreset: BackgroundPreset = BackgroundPreset.CyanCoralGrain,
    val randomEachTime: Boolean = false
)

enum class AppIconPreset(
    val id: String,
    val label: String,
    val bgHex: Long,
    val fgHex: Long,
    val aliasClassName: String
) {
    Obsidian("obsidian", "オブシディアン", 0xFF111113, 0xFFFFFFFF, "me.m4sak1.m4na.LauncherObsidian"),
    Snow("snow", "スノー", 0xFFF5F5F7, 0xFF111113, "me.m4sak1.m4na.LauncherSnow"),
    Ocean("ocean", "オーシャン", 0xFF1A73E8, 0xFFFFFFFF, "me.m4sak1.m4na.LauncherOcean"),
    Lavender("lavender", "ラベンダー", 0xFF6750A4, 0xFFFFFFFF, "me.m4sak1.m4na.LauncherLavender"),
    Rose("rose", "ローズ", 0xFFD81B60, 0xFFFFFFFF, "me.m4sak1.m4na.LauncherRose"),
    NeonLime("neon_lime", "ネオンライム", 0xFFB8FF14, 0xFF111113, "me.m4sak1.m4na.LauncherNeonLime");

    companion object {
        fun fromId(id: String?): AppIconPreset = entries.firstOrNull { it.id == id } ?: Obsidian
    }
}

val SubjectColorPalette: List<Long> = listOf(
    0xFFFF1744, // Vivid Red
    0xFFFF4081, // Hot Pink
    0xFFE91E63, // Rose
    0xFF9C27B0, // Purple
    0xFF673AB7, // Deep Purple
    0xFF3F51B5, // Indigo
    0xFF1A73E8, // Ocean Blue
    0xFF03A9F4, // Sky Blue
    0xFF00BCD4, // Cyan
    0xFF009688, // Teal
    0xFF00C853, // Emerald
    0xFF4CAF50, // Green
    0xFF8BC34A, // Light Green
    0xFFAEEA00, // Lime
    0xFFFFD600, // Amber Yellow
    0xFFFFC107, // Gold
    0xFFFF9800, // Orange
    0xFFFF5722, // Deep Orange
    0xFF795548, // Brown
    0xFF607D8B, // Blue Grey
    0xFFFF6D00, // Neon Orange
    0xFF00E5FF, // Neon Cyan
    0xFFD500F9, // Neon Magenta
    0xFF2D2D34  // Charcoal
)

fun formatDurationHms(totalSec: Long): String {
    val s = totalSec.coerceAtLeast(0L)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) {
        String.format("%d:%02d:%02d", h, m, sec)
    } else {
        String.format("%02d:%02d", m, sec)
    }
}

fun formatDurationJa(totalSec: Long): String {
    val s = totalSec.coerceAtLeast(0L)
    val h = s / 3600
    val m = (s % 3600) / 60
    return when {
        h > 0 && m > 0 -> "${h}時間${m}分"
        h > 0 -> "${h}時間"
        m > 0 -> "${m}分"
        s > 0 -> "${s}秒"
        else -> "0分"
    }
}

fun formatDurationCompact(totalSec: Long): String {
    val s = totalSec.coerceAtLeast(0L)
    val h = s / 3600
    val m = (s % 3600) / 60
    return when {
        h >= 100 -> "${h}h"
        h > 0 && m > 0 -> String.format("%dh%02dm", h, m)
        h > 0 -> "${h}h"
        m > 0 -> "${m}m"
        s > 0 -> "${s}s"
        else -> "0m"
    }
}
