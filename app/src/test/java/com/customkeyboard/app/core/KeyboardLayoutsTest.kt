package com.customkeyboard.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutsTest {
    private fun actions(layout: KeyboardLayout) = layout.rows.flatMap { row -> row.keys.map { it.action } }

    @Test
    fun `every row fills the full keyboard width`() {
        for (layout in KeyboardLayouts.ALL) {
            for ((index, row) in layout.rows.withIndex()) {
                val width = row.keys.sumOf { it.widthWeight.toDouble() } + row.sideInsetWeight * 2
                assertEquals("${layout.id} row $index", KeyboardLayouts.ROW_WEIGHT.toDouble(), width, 0.001)
            }
        }
    }

    @Test
    fun `every layout has delete, enter, space and a way to other layouts`() {
        for (layout in KeyboardLayouts.ALL) {
            val actions = actions(layout)
            assertTrue(layout.id, KeyAction.Delete in actions)
            assertTrue(layout.id, KeyAction.Enter in actions)
            assertTrue(layout.id, KeyAction.Space in actions)
            assertTrue(layout.id, KeyAction.ToLetters in actions || KeyAction.ToSymbols in actions)
        }
    }

    @Test
    fun `letter and symbol layouts have an emoji key`() {
        for (layout in KeyboardLayouts.ALL - KeyboardLayouts.NUMPAD) {
            assertTrue(layout.id, KeyAction.OpenEmoji in actions(layout))
        }
    }

    @Test
    fun `letters layouts have all 26 letters exactly once`() {
        for (layout in listOf(KeyboardLayouts.LETTERS, KeyboardLayouts.LETTERS_WITH_NUMBER_ROW)) {
            val letters = layout.rows.flatMap { it.keys }.filter { it.isLetter }.map { it.label }
            assertEquals(('a'..'z').map { it.toString() }, letters.sorted())
        }
    }

    @Test
    fun `number row adds digits on top of the letters`() {
        val withRow = KeyboardLayouts.letters(numberRow = true)
        assertEquals(KeyboardLayouts.LETTERS.rows.size + 1, withRow.rows.size)
        assertEquals((1..9).map { it.toString() } + "0", withRow.rows.first().keys.map { it.label })
        assertEquals(KeyboardLayouts.LETTERS, KeyboardLayouts.letters(numberRow = false))
    }

    @Test
    fun `only letter layouts are shiftable`() {
        assertTrue(KeyboardLayouts.LETTERS.shiftable)
        assertTrue(KeyboardLayouts.LETTERS_WITH_NUMBER_ROW.shiftable)
        assertFalse(KeyboardLayouts.SYMBOLS.shiftable)
        assertFalse(KeyboardLayouts.NUMPAD.shiftable)
    }

    @Test
    fun `numpad has every digit`() {
        val digits = KeyboardLayouts.NUMPAD.rows.flatMap { it.keys }.map { it.label }.filter { it.length == 1 && it[0].isDigit() }
        assertEquals((0..9).map { it.toString() }, digits.sorted())
    }

    private val languageLayouts = listOf(true, false).flatMap { numberRow ->
        listOf(
            KeyboardLayouts.letters(numberRow, KeyboardLanguage.ENGLISH, shifted = false, languageKey = true),
            KeyboardLayouts.letters(numberRow, KeyboardLanguage.AMHARIC, shifted = false, languageKey = true),
            KeyboardLayouts.letters(numberRow, KeyboardLanguage.AMHARIC, shifted = true, languageKey = true),
            KeyboardLayouts.letters(numberRow, KeyboardLanguage.AMHARIC, shifted = false, languageKey = false),
        )
    }

    @Test
    fun `language layouts fill the width and keep the essential keys`() {
        for (layout in languageLayouts) {
            for ((index, row) in layout.rows.withIndex()) {
                val width = row.keys.sumOf { it.widthWeight.toDouble() } + row.sideInsetWeight * 2
                assertEquals("${layout.id} row $index", KeyboardLayouts.ROW_WEIGHT.toDouble(), width, 0.001)
            }
            val actions = actions(layout)
            for (required in listOf(KeyAction.Delete, KeyAction.Enter, KeyAction.Space, KeyAction.Shift, KeyAction.ToSymbols)) {
                assertTrue("${layout.id} $required", required in actions)
            }
        }
    }

    @Test
    fun `layout ids are unique`() {
        val ids = (KeyboardLayouts.ALL + languageLayouts).map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `language key replaces the emoji key only when asked for`() {
        val withKey = KeyboardLayouts.letters(true, KeyboardLanguage.ENGLISH, shifted = false, languageKey = true)
        assertTrue(KeyAction.SwitchLanguage in actions(withKey))
        assertFalse(KeyAction.OpenEmoji in actions(withKey))
        assertEquals(
            KeyboardLayouts.LETTERS_WITH_NUMBER_ROW,
            KeyboardLayouts.letters(true, KeyboardLanguage.ENGLISH, shifted = false, languageKey = false),
        )
    }

    @Test
    fun `amharic layouts type every Amharic key and are labelled with what they type`() {
        val plain = KeyboardLayouts.letters(false, KeyboardLanguage.AMHARIC, shifted = false, languageKey = true)
        val shifted = KeyboardLayouts.letters(false, KeyboardLanguage.AMHARIC, shifted = true, languageKey = true)
        val keys = (plain.rows + shifted.rows).flatMap { it.keys }.filter { it.action is KeyAction.Phonetic }
        assertEquals(AmharicComposer.KEYS, keys.map { (it.action as KeyAction.Phonetic).code }.toSet())
        for (key in keys) {
            val typed = AmharicComposer.type((key.action as KeyAction.Phonetic).code, null).char
            // The label is a form of the letter the key types (ሰ on the key that types ስ).
            assertTrue(key.label, key.label in Ethiopic.family(typed))
        }
        assertFalse(plain.shiftable)
        assertEquals(KeyboardLanguage.AMHARIC, plain.language)
        assertTrue(actions(plain).contains(KeyAction.Text("።")))
    }

    @Test
    fun `text keys are not empty`() {
        for (layout in KeyboardLayouts.ALL) {
            actions(layout).filterIsInstance<KeyAction.Text>().forEach { assertTrue(layout.id, it.value.isNotEmpty()) }
        }
    }
}
