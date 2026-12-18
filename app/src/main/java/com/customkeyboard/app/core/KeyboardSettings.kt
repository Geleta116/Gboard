package com.customkeyboard.app.core

import androidx.annotation.StringRes
import com.customkeyboard.app.R

enum class ThemeOption(val id: String, @StringRes val labelRes: Int) {
    AUTO("auto", R.string.theme_auto),
    LIGHT("light", R.string.theme_light),
    DARK("dark", R.string.theme_dark),
    AMOLED("amoled", R.string.theme_amoled),
    OCEAN("ocean", R.string.theme_ocean),
    FOREST("forest", R.string.theme_forest),
    SUNSET("sunset", R.string.theme_sunset),
    LAVENDER("lavender", R.string.theme_lavender),
    NEON_BLUE("neon_blue", R.string.theme_neon_blue),
    CYBERPUNK("cyberpunk", R.string.theme_cyberpunk),
    TERMINAL_GREEN("terminal_green", R.string.theme_terminal_green),
    SYNTHWAVE("synthwave", R.string.theme_synthwave),
    AMBER_TERMINAL("amber_terminal", R.string.theme_amber_terminal);

    companion object {
        fun fromId(id: String?): ThemeOption = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

/** [familyName] is a system font family understood by Typeface.create. */
enum class FontOption(val id: String, @StringRes val labelRes: Int, val familyName: String) {
    SYSTEM("system", R.string.font_system, "sans-serif"),
    MEDIUM("medium", R.string.font_medium, "sans-serif-medium"),
    LIGHT("light", R.string.font_light, "sans-serif-light"),
    CONDENSED("condensed", R.string.font_condensed, "sans-serif-condensed"),
    SERIF("serif", R.string.font_serif, "serif"),
    MONO("mono", R.string.font_mono, "monospace"),
    CASUAL("casual", R.string.font_casual, "casual"),
    CURSIVE("cursive", R.string.font_cursive, "cursive");

    companion object {
        fun fromId(id: String?): FontOption = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

data class KeyboardSettings(
    val theme: ThemeOption = ThemeOption.AUTO,
    val font: FontOption = FontOption.SYSTEM,
    val boldText: Boolean = false,
    val textSizeSp: Int = DEFAULT_TEXT_SIZE_SP,
    val keyHeightDp: Int = DEFAULT_KEY_HEIGHT_DP,
    val keyGapDp: Int = DEFAULT_KEY_GAP_DP,
    /** Minimum time between two accepted key presses; 0 disables the delay. */
    val keyPressDelayMs: Int = DEFAULT_KEY_PRESS_DELAY_MS,
    val numberRow: Boolean = true,
    val suggestions: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val vibrate: Boolean = true,
    val sound: Boolean = false,
    /** Adds Amharic next to English, with a key to switch between them. */
    val amharic: Boolean = false,
    /** User-supplied GIPHY API key; blank turns GIFs and stickers off. */
    val giphyApiKey: String = "",
) {
    /** Returns a copy with every numeric value inside its allowed range. */
    fun sanitized(): KeyboardSettings = copy(
        textSizeSp = textSizeSp.coerceIn(TEXT_SIZE_RANGE),
        keyHeightDp = keyHeightDp.coerceIn(KEY_HEIGHT_RANGE),
        keyGapDp = keyGapDp.coerceIn(KEY_GAP_RANGE),
        keyPressDelayMs = keyPressDelayMs.coerceIn(KEY_PRESS_DELAY_RANGE),
        giphyApiKey = giphyApiKey.trim().take(MAX_API_KEY_LENGTH),
    )

    companion object {
        const val DEFAULT_TEXT_SIZE_SP = 22
        const val DEFAULT_KEY_HEIGHT_DP = 52
        const val DEFAULT_KEY_GAP_DP = 4
        const val DEFAULT_KEY_PRESS_DELAY_MS = 0
        const val KEY_PRESS_DELAY_STEP_MS = 10
        const val MAX_API_KEY_LENGTH = 64

        val TEXT_SIZE_RANGE = 12..32
        val KEY_HEIGHT_RANGE = 36..80
        val KEY_GAP_RANGE = 0..12
        val KEY_PRESS_DELAY_RANGE = 0..1000
    }
}
