package me.m4sak1.m4na

import android.content.Context
import org.json.JSONObject

class StudyPreferences(context: Context) {
    private val sp = context.getSharedPreferences("m4na_prefs", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = ThemeMode.fromId(sp.getString("theme_mode", null))
        set(v) = sp.edit().putString("theme_mode", v.id).apply()

    var accent: StudyAccent
        get() = StudyAccent.fromId(sp.getString("accent", null))
        set(v) = sp.edit().putString("accent", v.id).apply()

    var appIconPreset: AppIconPreset
        get() = AppIconPreset.fromId(sp.getString("app_icon", null))
        set(v) = sp.edit().putString("app_icon", v.id).apply()

    var backgroundConfig: BackgroundConfig
        get() = BackgroundConfig(
            selectedPreset = BackgroundPreset.fromId(sp.getString("bg_preset", null)),
            randomEachTime = sp.getBoolean("bg_random_each_time", false)
        )
        set(v) {
            sp.edit()
                .putString("bg_preset", v.selectedPreset.id)
                .putBoolean("bg_random_each_time", v.randomEachTime)
                .apply()
        }

    var pomodoroConfig: PomodoroConfig
        get() = PomodoroConfig(
            focusSec = sp.getInt("pomo_focus_sec", 25 * 60),
            shortBreakSec = sp.getInt("pomo_short_break_sec", 5 * 60),
            longBreakSec = sp.getInt("pomo_long_break_sec", 15 * 60),
            setsBeforeLongBreak = sp.getInt("pomo_sets", 4),
            changeBgByPhase = sp.getBoolean("pomo_change_bg_by_phase", true),
            focusBg = BackgroundPreset.fromId(sp.getString("pomo_focus_bg", BackgroundPreset.CyanCoralGrain.id)),
            shortBreakBg = BackgroundPreset.fromId(sp.getString("pomo_short_bg", BackgroundPreset.MintVioletGrain.id)),
            longBreakBg = BackgroundPreset.fromId(sp.getString("pomo_long_bg", BackgroundPreset.DuskAmberAmbient.id))
        )
        set(v) {
            sp.edit()
                .putInt("pomo_focus_sec", v.focusSec)
                .putInt("pomo_short_break_sec", v.shortBreakSec)
                .putInt("pomo_long_break_sec", v.longBreakSec)
                .putInt("pomo_sets", v.setsBeforeLongBreak)
                .putBoolean("pomo_change_bg_by_phase", v.changeBgByPhase)
                .putString("pomo_focus_bg", v.focusBg.id)
                .putString("pomo_short_bg", v.shortBreakBg.id)
                .putString("pomo_long_bg", v.longBreakBg.id)
                .apply()
        }

    fun exportJson(): JSONObject = JSONObject().apply {
        put("themeMode", themeMode.id)
        put("accent", accent.id)
        put("appIcon", appIconPreset.id)
        val bg = backgroundConfig
        put("bgPreset", bg.selectedPreset.id)
        put("bgRandomEachTime", bg.randomEachTime)
        val p = pomodoroConfig
        put("pomoFocusSec", p.focusSec)
        put("pomoShortBreakSec", p.shortBreakSec)
        put("pomoLongBreakSec", p.longBreakSec)
        put("pomoSets", p.setsBeforeLongBreak)
        put("pomoChangeBgByPhase", p.changeBgByPhase)
        put("pomoFocusBg", p.focusBg.id)
        put("pomoShortBg", p.shortBreakBg.id)
        put("pomoLongBg", p.longBreakBg.id)
    }

    fun importJson(o: JSONObject) {
        if (o.has("themeMode")) themeMode = ThemeMode.fromId(o.optString("themeMode"))
        if (o.has("accent")) accent = StudyAccent.fromId(o.optString("accent"))
        if (o.has("bgPreset")) {
            backgroundConfig = BackgroundConfig(
                selectedPreset = BackgroundPreset.fromId(o.optString("bgPreset")),
                randomEachTime = o.optBoolean("bgRandomEachTime", false)
            )
        }
        if (o.has("pomoFocusSec")) {
            pomodoroConfig = PomodoroConfig(
                focusSec = o.optInt("pomoFocusSec", 25 * 60),
                shortBreakSec = o.optInt("pomoShortBreakSec", 5 * 60),
                longBreakSec = o.optInt("pomoLongBreakSec", 15 * 60),
                setsBeforeLongBreak = o.optInt("pomoSets", 4),
                changeBgByPhase = o.optBoolean("pomoChangeBgByPhase", true),
                focusBg = BackgroundPreset.fromId(o.optString("pomoFocusBg")),
                shortBreakBg = BackgroundPreset.fromId(o.optString("pomoShortBg")),
                longBreakBg = BackgroundPreset.fromId(o.optString("pomoLongBg"))
            )
        }
    }
}
