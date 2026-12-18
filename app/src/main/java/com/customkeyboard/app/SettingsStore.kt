package com.customkeyboard.app

import android.content.Context
import android.content.SharedPreferences
import com.customkeyboard.app.core.FontOption
import com.customkeyboard.app.core.KeyboardSettings
import com.customkeyboard.app.core.ThemeOption

/** Persists [KeyboardSettings]; shared by the keyboard service and the settings screen. */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): KeyboardSettings {
        val defaults = KeyboardSettings()
        return KeyboardSettings(
            theme = ThemeOption.fromId(prefs.getString(KEY_THEME, null)),
            font = FontOption.fromId(prefs.getString(KEY_FONT, null)),
            boldText = prefs.getBoolean(KEY_BOLD, defaults.boldText),
            textSizeSp = prefs.getInt(KEY_TEXT_SIZE, defaults.textSizeSp),
            keyHeightDp = prefs.getInt(KEY_KEY_HEIGHT, defaults.keyHeightDp),
            keyGapDp = prefs.getInt(KEY_KEY_GAP, defaults.keyGapDp),
            keyPressDelayMs = prefs.getInt(KEY_PRESS_DELAY, defaults.keyPressDelayMs),
            numberRow = prefs.getBoolean(KEY_NUMBER_ROW, defaults.numberRow),
            suggestions = prefs.getBoolean(KEY_SUGGESTIONS, defaults.suggestions),
            doubleSpacePeriod = prefs.getBoolean(KEY_DOUBLE_SPACE, defaults.doubleSpacePeriod),
            vibrate = prefs.getBoolean(KEY_VIBRATE, defaults.vibrate),
            sound = prefs.getBoolean(KEY_SOUND, defaults.sound),
            amharic = prefs.getBoolean(KEY_AMHARIC, defaults.amharic),
            giphyApiKey = prefs.getString(KEY_GIPHY, null) ?: defaults.giphyApiKey,
        ).sanitized()
    }

    fun save(settings: KeyboardSettings) {
        val clean = settings.sanitized()
        prefs.edit()
            .putString(KEY_THEME, clean.theme.id)
            .putString(KEY_FONT, clean.font.id)
            .putBoolean(KEY_BOLD, clean.boldText)
            .putInt(KEY_TEXT_SIZE, clean.textSizeSp)
            .putInt(KEY_KEY_HEIGHT, clean.keyHeightDp)
            .putInt(KEY_KEY_GAP, clean.keyGapDp)
            .putInt(KEY_PRESS_DELAY, clean.keyPressDelayMs)
            .putBoolean(KEY_NUMBER_ROW, clean.numberRow)
            .putBoolean(KEY_SUGGESTIONS, clean.suggestions)
            .putBoolean(KEY_DOUBLE_SPACE, clean.doubleSpacePeriod)
            .putBoolean(KEY_VIBRATE, clean.vibrate)
            .putBoolean(KEY_SOUND, clean.sound)
            .putBoolean(KEY_AMHARIC, clean.amharic)
            .putString(KEY_GIPHY, clean.giphyApiKey)
            .apply()
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.registerOnSharedPreferenceChangeListener(listener)

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(listener)

    private companion object {
        const val PREFS_NAME = "keyboard_settings"
        const val KEY_THEME = "theme"
        const val KEY_FONT = "font"
        const val KEY_BOLD = "bold"
        const val KEY_TEXT_SIZE = "text_size_sp"
        const val KEY_KEY_HEIGHT = "key_height_dp"
        const val KEY_KEY_GAP = "key_gap_dp"
        const val KEY_PRESS_DELAY = "key_press_delay_ms"
        const val KEY_NUMBER_ROW = "number_row"
        const val KEY_SUGGESTIONS = "suggestions"
        const val KEY_DOUBLE_SPACE = "double_space_period"
        const val KEY_VIBRATE = "vibrate"
        const val KEY_SOUND = "sound"
        const val KEY_AMHARIC = "language_amharic"
        const val KEY_GIPHY = "giphy_api_key"
    }
}
