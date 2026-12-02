package com.loopwise.app.ui.rewards

import android.content.Context
import com.loopwise.app.ui.theme.ThemeSkin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * Small local-only reward state, in SharedPreferences for the same reason as
 * NightlyRitualState: single scalars, no relations, no sync needed.
 * - which theme is selected;
 * - which celebrations were already shown, so each fires once;
 * - a snapshot of the streak, read by the 10 PM notification so it can say exactly what's at stake.
 */
class RewardPrefs(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _selectedSkin = MutableStateFlow(ThemeSkin.fromId(prefs.getString(KEY_SKIN, null)))
    val selectedSkin: StateFlow<ThemeSkin> = _selectedSkin.asStateFlow()

    fun selectSkin(skin: ThemeSkin) {
        prefs.edit().putString(KEY_SKIN, skin.name).apply()
        _selectedSkin.value = skin
    }

    /** -1 until the first time a level is seen, so existing history doesn't fire a level-up on install. */
    var lastSeenLevel: Int
        get() = prefs.getInt(KEY_LAST_LEVEL, -1)
        set(value) = prefs.edit().putInt(KEY_LAST_LEVEL, value).apply()

    var lastMilestoneKey: String?
        get() = prefs.getString(KEY_LAST_MILESTONE, null)
        set(value) = prefs.edit().putString(KEY_LAST_MILESTONE, value).apply()

    var lastPerfectDay: String?
        get() = prefs.getString(KEY_LAST_PERFECT_DAY, null)
        set(value) = prefs.edit().putString(KEY_LAST_PERFECT_DAY, value).apply()

    fun saveStreakSnapshot(streak: Int, activeToday: Boolean, date: LocalDate = LocalDate.now()) {
        prefs.edit()
            .putInt(KEY_STREAK, streak)
            .putString(KEY_STREAK_DATE, date.toString())
            .putBoolean(KEY_ACTIVE_TODAY, activeToday)
            .apply()
    }

    data class StreakSnapshot(val streak: Int, val activeToday: Boolean)

    /** Last known snapshot on any date; a streak seen yesterday is still alive (and at risk) today. */
    fun lastStreakSnapshot(today: LocalDate = LocalDate.now()): StreakSnapshot? {
        val date = prefs.getString(KEY_STREAK_DATE, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
        val streak = prefs.getInt(KEY_STREAK, 0)
        return when {
            date == today -> StreakSnapshot(streak, prefs.getBoolean(KEY_ACTIVE_TODAY, false))
            date == today.minusDays(1) && prefs.getBoolean(KEY_ACTIVE_TODAY, false) -> StreakSnapshot(streak, false)
            else -> null
        }
    }

    private companion object {
        const val PREFS_NAME = "rewards"
        const val KEY_SKIN = "selected_skin"
        const val KEY_LAST_LEVEL = "last_seen_level"
        const val KEY_LAST_MILESTONE = "last_milestone_key"
        const val KEY_LAST_PERFECT_DAY = "last_perfect_day"
        const val KEY_STREAK = "streak_snapshot"
        const val KEY_STREAK_DATE = "streak_snapshot_date"
        const val KEY_ACTIVE_TODAY = "streak_snapshot_active"
    }
}
