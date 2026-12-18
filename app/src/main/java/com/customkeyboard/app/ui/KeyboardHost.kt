package com.customkeyboard.app.ui

import com.customkeyboard.app.core.EmojiCategory
import com.customkeyboard.app.core.EnterKey
import com.customkeyboard.app.core.KeyAction
import com.customkeyboard.app.core.KeyboardLayout
import com.customkeyboard.app.core.MediaItem
import com.customkeyboard.app.core.MediaKind
import com.customkeyboard.app.core.ShiftMode
import com.customkeyboard.app.media.GiphyClient
import com.customkeyboard.app.media.MediaLoader

enum class Panel { EMOJI, GIF, STICKER, CLIPBOARD, EDIT }

enum class ToolbarAction { EMOJI, GIF, STICKER, CLIPBOARD, EDIT, VOICE, SWITCH_KEYBOARD, SETTINGS }

enum class EditAction { LEFT, RIGHT, UP, DOWN, HOME, END, SELECT, SELECT_ALL, COPY, CUT, PASTE, UNDO }

data class SearchState(val kind: MediaKind, val query: String)

/** Every form of the Ethiopic letter before the cursor ([current]), shown above the keys. */
data class LetterForms(val current: String, val forms: List<String>)

/** Everything the keyboard UI shows; produced by the service on every change. */
data class KeyboardUiState(
    val layout: KeyboardLayout,
    val shiftMode: ShiftMode,
    val enterKey: EnterKey,
    val panel: Panel?,
    val search: SearchState?,
    val suggestions: List<String>,
    val selecting: Boolean,
    val letterForms: LetterForms? = null,
)

/** User actions from the keyboard UI, handled by the input method service. */
interface KeyboardHost {
    /** [pressedAt]: when the key was touched, in [android.os.SystemClock.uptimeMillis] time. */
    fun onKeyPressed(action: KeyAction, pressedAt: Long): Boolean
    fun onDeleteRepeat()
    fun onTextChosen(text: String)
    fun onEmojiChosen(emoji: String)
    fun onSuggestionChosen(word: String)

    /** Replaces the letter before the cursor with another of its forms. */
    fun onLetterFormChosen(form: String)
    fun onClipChosen(text: String)
    fun onCursorMove(steps: Int)
    fun onEditAction(action: EditAction)
    fun onToolbarAction(action: ToolbarAction)
    fun onMediaChosen(kind: MediaKind, item: MediaItem)
    fun onSearchStart(kind: MediaKind)
    fun onSearchCancel()
    fun closePanel()
    fun showKeyboardPicker()
}

/** Data and services the panels read from. */
interface PanelDeps {
    val giphy: GiphyClient
    val mediaLoader: MediaLoader
    fun giphyApiKey(): String
    fun emojiCatalog(): List<EmojiCategory>?
    fun recentEmojis(): List<String>
    fun clipboardEntries(): List<String>
    fun clearClipboard()
    fun openSettings()
}
