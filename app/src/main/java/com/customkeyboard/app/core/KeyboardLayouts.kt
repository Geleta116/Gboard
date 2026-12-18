package com.customkeyboard.app.core

import androidx.annotation.StringRes
import com.customkeyboard.app.R

sealed interface KeyAction {
    data class Text(val value: String) : KeyAction
    data object Shift : KeyAction
    data object Delete : KeyAction
    data object Enter : KeyAction
    data object Space : KeyAction
    data object ToLetters : KeyAction
    data object ToSymbols : KeyAction
    data object ToMoreSymbols : KeyAction
    data object SwitchKeyboard : KeyAction
    data object OpenEmoji : KeyAction
    data object SwitchLanguage : KeyAction

    /** A key of the phonetic Amharic layout; [code] is its Latin letter (see [AmharicComposer]). */
    data class Phonetic(val code: Char) : KeyAction
}

enum class KeyboardLanguage(val id: String) {
    ENGLISH("en"),
    AMHARIC("am");

    companion object {
        fun fromId(id: String?): KeyboardLanguage = entries.firstOrNull { it.id == id } ?: ENGLISH
    }
}

enum class KeyKind { NORMAL, SPECIAL, ACCENT }

data class Key(
    val label: String,
    val action: KeyAction,
    val widthWeight: Float = 1f,
    val kind: KeyKind = KeyKind.NORMAL,
    @StringRes val labelRes: Int? = null,
    @StringRes val descriptionRes: Int? = null,
) {
    val isLetter: Boolean
        get() = action is KeyAction.Text && action.value.length == 1 && action.value[0].isLetter()
}

/** [sideInsetWeight] is empty space added at both ends of the row. */
data class KeyRow(val keys: List<Key>, val sideInsetWeight: Float = 0f)

/**
 * [shiftable] layouts show upper-case letters while shift is on. [language] is set on letter
 * layouts only.
 */
data class KeyboardLayout(
    val id: String,
    val rows: List<KeyRow>,
    val shiftable: Boolean = false,
    val language: KeyboardLanguage? = null,
)

object KeyboardLayouts {
    const val ROW_WEIGHT = 10f

    private fun chars(value: String): List<Key> =
        value.split(" ").map { Key(label = it, action = KeyAction.Text(it)) }

    private val shift = Key("", KeyAction.Shift, 1.5f, KeyKind.SPECIAL)
    private val delete = Key("⌫", KeyAction.Delete, 1.5f, KeyKind.SPECIAL, descriptionRes = R.string.desc_delete)

    private fun bottomRow(modeKey: Key) = KeyRow(
        listOf(
            modeKey,
            Key("😊", KeyAction.OpenEmoji, 1f, KeyKind.SPECIAL, descriptionRes = R.string.desc_emoji),
            Key(",", KeyAction.Text(",")),
            Key("", KeyAction.Space, 4f, labelRes = R.string.key_space, descriptionRes = R.string.desc_space),
            Key(".", KeyAction.Text(".")),
            Key("", KeyAction.Enter, 1.5f, KeyKind.ACCENT),
        ),
    )

    /**
     * Bottom row when more than one language is on: as on Gboard, a language key takes the
     * emoji key's place (emoji stay in the toolbar) and the space bar names the language.
     */
    private fun languageBottomRow(language: KeyboardLanguage): KeyRow {
        val (comma, period, spaceLabel) = when (language) {
            KeyboardLanguage.ENGLISH -> Triple(",", ".", R.string.key_space_english)
            KeyboardLanguage.AMHARIC -> Triple("፣", "።", R.string.key_space_amharic)
        }
        return KeyRow(
            listOf(
                toSymbols,
                Key("🌐", KeyAction.SwitchLanguage, 1f, KeyKind.SPECIAL, descriptionRes = R.string.desc_switch_language),
                Key(comma, KeyAction.Text(comma)),
                Key("", KeyAction.Space, 4f, labelRes = spaceLabel, descriptionRes = R.string.desc_space),
                Key(period, KeyAction.Text(period)),
                Key("", KeyAction.Enter, 1.5f, KeyKind.ACCENT),
            ),
        )
    }

    private val numberRow = KeyRow(chars("1 2 3 4 5 6 7 8 9 0"))

    /** Amharic keys: "label code" pairs; the label is what the key types first (ሰ for s → ስ). */
    private fun amharic(value: String): List<Key> = value.split(" ").chunked(2).map { (label, code) ->
        Key(label, KeyAction.Phonetic(code.single()))
    }

    private fun amharicRows(shifted: Boolean): List<KeyRow> = if (!shifted) {
        listOf(
            KeyRow(amharic("ቀ q ወ w እ e ረ r ተ t የ y ኡ u ኢ i ኦ o ፐ p")),
            KeyRow(amharic("አ a ሰ s ደ d ፈ f ገ g ሀ h ጀ j ከ k ለ l"), sideInsetWeight = 0.5f),
            KeyRow(listOf(shift) + amharic("ዘ z ሸ x ቸ c ቨ v በ b ነ n መ m") + delete),
        )
    } else {
        listOf(
            KeyRow(amharic("ፀ Q ወ w ኤ E ረ r ጠ T የ y ኡ u ኢ i ኦ o ጰ P")),
            KeyRow(amharic("ዐ A ሠ S ደ d ፈ f ገ g ሐ H ጀ j ኸ K ለ l"), sideInsetWeight = 0.5f),
            KeyRow(listOf(shift) + amharic("ዠ Z ጸ X ጨ C ቨ v በ b ኘ N መ m") + delete),
        )
    }

    /**
     * The letter layout for [language]. The Amharic one has no upper case; while shift is on it
     * shows a second set of letters ([shifted]) instead. [languageKey] adds the language switch.
     */
    fun letters(numberRow: Boolean, language: KeyboardLanguage, shifted: Boolean, languageKey: Boolean): KeyboardLayout {
        if (language == KeyboardLanguage.ENGLISH && !languageKey) return letters(numberRow)
        val top = if (numberRow) listOf(this.numberRow) else emptyList()
        val bottom = if (languageKey) languageBottomRow(language) else bottomRow(toSymbols)
        val suffix = (if (numberRow) "_number_row" else "") + (if (languageKey) "_lang" else "")
        return when (language) {
            KeyboardLanguage.ENGLISH -> KeyboardLayout(
                "letters$suffix",
                top + letterRows.dropLast(1) + bottom,
                shiftable = true,
                language = KeyboardLanguage.ENGLISH,
            )
            KeyboardLanguage.AMHARIC -> KeyboardLayout(
                "amharic" + (if (shifted) "_shifted" else "") + suffix,
                top + amharicRows(shifted) + bottom,
                language = KeyboardLanguage.AMHARIC,
            )
        }
    }

    private val toSymbols =
        Key("", KeyAction.ToSymbols, 1.5f, KeyKind.SPECIAL, R.string.key_symbols, R.string.desc_symbols)
    private val toLetters =
        Key("", KeyAction.ToLetters, 1.5f, KeyKind.SPECIAL, R.string.key_letters, R.string.desc_letters)
    private val toMoreSymbols =
        Key("", KeyAction.ToMoreSymbols, 1.5f, KeyKind.SPECIAL, R.string.key_more_symbols, R.string.desc_more_symbols)

    private val letterRows = listOf(
        KeyRow(chars("q w e r t y u i o p")),
        KeyRow(chars("a s d f g h j k l"), sideInsetWeight = 0.5f),
        KeyRow(listOf(shift) + chars("z x c v b n m") + delete),
        bottomRow(toSymbols),
    )

    val LETTERS = KeyboardLayout("letters", letterRows, shiftable = true, language = KeyboardLanguage.ENGLISH)

    val LETTERS_WITH_NUMBER_ROW = KeyboardLayout(
        "letters_number_row",
        listOf(numberRow) + letterRows,
        shiftable = true,
        language = KeyboardLanguage.ENGLISH,
    )

    fun letters(numberRow: Boolean) = if (numberRow) LETTERS_WITH_NUMBER_ROW else LETTERS

    val SYMBOLS = KeyboardLayout(
        "symbols",
        listOf(
            KeyRow(chars("1 2 3 4 5 6 7 8 9 0")),
            KeyRow(chars("@ # $ _ & - + ( ) /")),
            KeyRow(listOf(toMoreSymbols) + chars("* \" ' : ; ! ?") + delete),
            bottomRow(toLetters),
        ),
    )

    val MORE_SYMBOLS = KeyboardLayout(
        "more_symbols",
        listOf(
            KeyRow(chars("~ ` | • √ π ÷ × ¶ ∆")),
            KeyRow(chars("£ € ¥ ^ ° = { } \\ %")),
            KeyRow(listOf(toSymbols) + chars("© ® ™ [ ] < >") + delete),
            bottomRow(toLetters),
        ),
    )

    private fun pad(value: String) =
        value.split(" ").map { Key(label = it, action = KeyAction.Text(it), widthWeight = 2.5f) }

    /** Phone-style pad used for number and phone fields. */
    val NUMPAD = KeyboardLayout(
        "numpad",
        listOf(
            KeyRow(pad("1 2 3") + Key("-", KeyAction.Text("-"), 2.5f, KeyKind.SPECIAL)),
            KeyRow(pad("4 5 6") + delete.copy(widthWeight = 2.5f)),
            KeyRow(pad("7 8 9") + Key("", KeyAction.Enter, 2.5f, KeyKind.ACCENT)),
            KeyRow(
                listOf(
                    toSymbols.copy(widthWeight = 2.5f),
                    Key("0", KeyAction.Text("0"), 2.5f),
                    Key(".", KeyAction.Text("."), 2.5f, KeyKind.SPECIAL),
                    Key("", KeyAction.Space, 2.5f, KeyKind.SPECIAL, R.string.key_space, R.string.desc_space),
                ),
            ),
        ),
    )

    val ALL = listOf(LETTERS, LETTERS_WITH_NUMBER_ROW, SYMBOLS, MORE_SYMBOLS, NUMPAD)
}
