package com.customkeyboard.app.core

import android.text.InputType

object TextRules {
    const val MAX_WORD_LOOKBACK = 48
    const val DOUBLE_SPACE_WINDOW_MS = 1_000L

    private fun isWordChar(c: Char) = c.isLetter() || c == '\'' || c == '’'

    /** The word the cursor is at the end of, e.g. "hel" for "say hel|". Leading apostrophes are dropped. */
    fun currentWord(textBeforeCursor: CharSequence): String {
        var start = textBeforeCursor.length
        while (start > 0 && isWordChar(textBeforeCursor[start - 1])) start--
        return textBeforeCursor.substring(start).trimStart('\'', '’')
    }

    /**
     * True when a space press should turn the previous space into ". ": the text ends with
     * a word character followed by one space, typed within [windowMs].
     */
    fun shouldInsertPeriod(textBeforeCursor: CharSequence, msSinceLastSpace: Long?, windowMs: Long): Boolean {
        if (msSinceLastSpace == null || msSinceLastSpace > windowMs) return false
        val n = textBeforeCursor.length
        return n >= 2 && textBeforeCursor[n - 1] == ' ' && textBeforeCursor[n - 2].isLetterOrDigit()
    }

    /** Removes the last code point, keeping surrogate pairs intact. */
    fun dropLastCodePoint(text: String): String =
        if (text.isEmpty()) text else text.substring(0, text.offsetByCodePoints(text.length, -1))
}

object EditorRules {
    private val NO_SUGGESTION_VARIATIONS = setOf(
        InputType.TYPE_TEXT_VARIATION_PASSWORD,
        InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
        InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
        InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
        InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
        InputType.TYPE_TEXT_VARIATION_URI,
    )

    fun isText(inputType: Int) = inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT

    fun allowsSuggestions(inputType: Int): Boolean =
        isText(inputType) &&
            inputType and InputType.TYPE_MASK_VARIATION !in NO_SUGGESTION_VARIATIONS &&
            inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS == 0

    fun isPassword(inputType: Int): Boolean {
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return isText(inputType) && variation in setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
        ) || inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
    }

    /** Fields that take Latin text only (passwords, email addresses, web addresses). */
    fun isLatinOnly(inputType: Int): Boolean =
        isPassword(inputType) || isText(inputType) && inputType and InputType.TYPE_MASK_VARIATION in setOf(
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_URI,
        )

    /** Layout to open for an editor: a number pad for numbers and phone numbers, else [letters]. */
    fun layoutFor(inputType: Int, letters: KeyboardLayout): KeyboardLayout = when (inputType and InputType.TYPE_MASK_CLASS) {
        InputType.TYPE_CLASS_NUMBER, InputType.TYPE_CLASS_PHONE -> KeyboardLayouts.NUMPAD
        InputType.TYPE_CLASS_DATETIME -> KeyboardLayouts.SYMBOLS
        else -> letters
    }
}
