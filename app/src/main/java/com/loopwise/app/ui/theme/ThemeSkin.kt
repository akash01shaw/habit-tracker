package com.loopwise.app.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color

/**
 * The resolved set of colors (plus header art) every screen reads through [LocalDayPeriod].
 * The default [ThemeSkin.TIME_OF_DAY] skin passes the current [DayPeriod]'s own palette
 * straight through, so nothing changes for it; the unlockable skins keep the period's
 * illustration and light/dark choice but swap the accent colors and add a [headerWash]
 * over the illustration so the whole app visibly takes on the new theme.
 */
data class ThemePalette(
    @DrawableRes val backgroundRes: Int,
    val tint: Color,
    val accent: Color,
    val accentTodo: Color,
    val accentQuit: Color,
    val accentHabit: Color,
    val isDarkPalette: Boolean,
    val headerWash: Color? = null,
)

fun DayPeriod.palette(): ThemePalette = ThemePalette(
    backgroundRes = backgroundRes,
    tint = tint,
    accent = accent,
    accentTodo = accentTodo,
    accentQuit = accentQuit,
    accentHabit = accentHabit,
    isDarkPalette = isDarkPalette,
)

/**
 * App themes unlocked by levelling up (see rewards/Rewards.kt for the XP curve). Each one
 * is a reward you can see on every screen, which is the point: a level means something
 * only if it changes something.
 */
enum class ThemeSkin(
    val displayName: String,
    val unlockLevel: Int,
    private val tint: Color?,
    private val accent: Color?,
    private val accentTodo: Color?,
    private val accentQuit: Color?,
    private val accentHabit: Color?,
) {
    TIME_OF_DAY("Time of day", 1, null, null, null, null, null),
    OCEAN("Ocean", 3, Color(0xFF4DD0E1), Color(0xFF00ACC1), Color(0xFF26A69A), Color(0xFF37474F), Color(0xFF4FC3F7)),
    FOREST("Forest", 5, Color(0xFF81C784), Color(0xFF43A047), Color(0xFF8D6E63), Color(0xFF2E5339), Color(0xFFC0CA33)),
    SAKURA("Sakura", 8, Color(0xFFF8BBD0), Color(0xFFEC407A), Color(0xFFAB47BC), Color(0xFF6D4C41), Color(0xFFFF80AB)),
    AURORA("Aurora", 12, Color(0xFFB388FF), Color(0xFF7C4DFF), Color(0xFF1DE9B6), Color(0xFF263238), Color(0xFF69F0AE)),
    EMBER("Ember", 16, Color(0xFFFF8A65), Color(0xFFF4511E), Color(0xFFFFB300), Color(0xFF4E342E), Color(0xFFFFCA28)),
    GOLDEN_HOUR("Golden hour", 20, Color(0xFFFFE082), Color(0xFFFFA000), Color(0xFFFF7043), Color(0xFF5D4037), Color(0xFFFFD54F)),
    ;

    /** A representative color for swatches in the theme picker. */
    fun previewColor(period: DayPeriod): Color = accent ?: period.accent

    fun paletteFor(period: DayPeriod): ThemePalette {
        val base = period.palette()
        if (this == TIME_OF_DAY) return base
        return base.copy(
            tint = tint ?: base.tint,
            accent = accent ?: base.accent,
            accentTodo = accentTodo ?: base.accentTodo,
            accentQuit = accentQuit ?: base.accentQuit,
            accentHabit = accentHabit ?: base.accentHabit,
            headerWash = accent?.copy(alpha = 0.35f),
        )
    }

    fun isUnlockedAt(level: Int): Boolean = level >= unlockLevel

    companion object {
        fun fromId(id: String?): ThemeSkin = entries.firstOrNull { it.name == id } ?: TIME_OF_DAY

        /** Skins that become available when going from [fromLevel] to [toLevel]. */
        fun unlockedBetween(fromLevel: Int, toLevel: Int): List<ThemeSkin> =
            entries.filter { it.unlockLevel in (fromLevel + 1)..toLevel }
    }
}
