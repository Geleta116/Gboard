package com.customkeyboard.app.core

import android.text.InputType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextRulesTest {
    @Test
    fun `current word is the letters right before the cursor`() {
        assertEquals("hel", TextRules.currentWord("say hel"))
        assertEquals("don't", TextRules.currentWord("I don't"))
        assertEquals("", TextRules.currentWord("hello "))
        assertEquals("", TextRules.currentWord(""))
        assertEquals("quote", TextRules.currentWord("he said 'quote"))
        assertEquals("", TextRules.currentWord("number 42"))
    }

    @Test
    fun `double space after a word becomes a period within the window`() {
        assertTrue(TextRules.shouldInsertPeriod("hello ", 300, 1_000))
        assertTrue(TextRules.shouldInsertPeriod("4 ", 300, 1_000))
        assertFalse(TextRules.shouldInsertPeriod("hello ", 1_500, 1_000))
        assertFalse(TextRules.shouldInsertPeriod("hello ", null, 1_000))
        assertFalse(TextRules.shouldInsertPeriod("hello. ", 300, 1_000))
        assertFalse(TextRules.shouldInsertPeriod("hello  ", 300, 1_000))
        assertFalse(TextRules.shouldInsertPeriod(" ", 300, 1_000))
    }

    @Test
    fun `drop last code point keeps emoji surrogate pairs whole`() {
        assertEquals("cat", TextRules.dropLastCodePoint("cat😀"))
        assertEquals("ca", TextRules.dropLastCodePoint("cat"))
        assertEquals("", TextRules.dropLastCodePoint(""))
    }

    @Test
    fun `suggestions are off for passwords, emails, urls and no-suggestion fields`() {
        val text = InputType.TYPE_CLASS_TEXT
        assertTrue(EditorRules.allowsSuggestions(text or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES))
        assertFalse(EditorRules.allowsSuggestions(text or InputType.TYPE_TEXT_VARIATION_PASSWORD))
        assertFalse(EditorRules.allowsSuggestions(text or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS))
        assertFalse(EditorRules.allowsSuggestions(text or InputType.TYPE_TEXT_VARIATION_URI))
        assertFalse(EditorRules.allowsSuggestions(text or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS))
        assertFalse(EditorRules.allowsSuggestions(InputType.TYPE_CLASS_NUMBER))
    }

    @Test
    fun `password detection covers text and number passwords`() {
        assertTrue(EditorRules.isPassword(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD))
        assertTrue(EditorRules.isPassword(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
        assertFalse(EditorRules.isPassword(InputType.TYPE_CLASS_TEXT))
    }

    @Test
    fun `number and phone fields open the number pad`() {
        val letters = KeyboardLayouts.LETTERS
        assertEquals(KeyboardLayouts.NUMPAD, EditorRules.layoutFor(InputType.TYPE_CLASS_NUMBER, letters))
        assertEquals(KeyboardLayouts.NUMPAD, EditorRules.layoutFor(InputType.TYPE_CLASS_PHONE, letters))
        assertEquals(KeyboardLayouts.SYMBOLS, EditorRules.layoutFor(InputType.TYPE_CLASS_DATETIME, letters))
        assertEquals(letters, EditorRules.layoutFor(InputType.TYPE_CLASS_TEXT, letters))
    }

    @Test
    fun `passwords, email and web addresses are Latin only`() {
        val text = InputType.TYPE_CLASS_TEXT
        assertTrue(EditorRules.isLatinOnly(text or InputType.TYPE_TEXT_VARIATION_PASSWORD))
        assertTrue(EditorRules.isLatinOnly(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
        assertTrue(EditorRules.isLatinOnly(text or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS))
        assertTrue(EditorRules.isLatinOnly(text or InputType.TYPE_TEXT_VARIATION_URI))
        assertFalse(EditorRules.isLatinOnly(text))
        assertFalse(EditorRules.isLatinOnly(text or InputType.TYPE_TEXT_VARIATION_SHORT_MESSAGE))
        assertFalse(EditorRules.isLatinOnly(text or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS))
    }
}
