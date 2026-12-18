package com.stevenhorner.crossword.data

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate

data class Settings(
    val largeText: Boolean = false,
    /** Off by default: a ticking clock can feel like pressure. */
    val showTimer: Boolean = false,
    /** Whether "How to play" has been shown once already. */
    val seenHelp: Boolean = false,
)

/** Player preferences, plus which puzzle was picked as today's puzzle. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load() = Settings(
        largeText = prefs.getBoolean("largeText", false),
        showTimer = prefs.getBoolean("showTimer", false),
        seenHelp = prefs.getBoolean("seenHelp", false),
    )

    fun save(s: Settings) = prefs.edit {
        putBoolean("largeText", s.largeText)
        putBoolean("showTimer", s.showTimer)
        putBoolean("seenHelp", s.seenHelp)
    }

    var daily: Pair<LocalDate, String>?
        get() {
            val date = prefs.getString("dailyDate", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val id = prefs.getString("dailyId", null)
            return if (date != null && id != null) date to id else null
        }
        set(value) = prefs.edit {
            putString("dailyDate", value?.first?.toString())
            putString("dailyId", value?.second)
        }
}
