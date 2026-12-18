package com.customkeyboard.app

import android.content.Context
import com.customkeyboard.app.core.KeyboardLanguage

/**
 * Keyboard state that is not a setting (recent emoji, the language last typed in). Kept in a separate file from settings so
 * writing it does not trigger the settings listener and a full keyboard rebuild.
 */
class KeyboardStateStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recentEmojis(): List<String> =
        prefs.getString(KEY_RECENT_EMOJIS, null)?.split(' ')?.filter { it.isNotEmpty() }.orEmpty()

    fun saveRecentEmojis(emojis: List<String>) {
        prefs.edit().putString(KEY_RECENT_EMOJIS, emojis.joinToString(" ")).apply()
    }

    fun language(): KeyboardLanguage = KeyboardLanguage.fromId(prefs.getString(KEY_LANGUAGE, null))

    fun saveLanguage(language: KeyboardLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.id).apply()
    }

    private companion object {
        const val PREFS_NAME = "keyboard_state"
        const val KEY_RECENT_EMOJIS = "recent_emojis"
        const val KEY_LANGUAGE = "language"
    }
}
