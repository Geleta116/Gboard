package com.customkeyboard.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionsTest {
    private val dictionary = WordDictionary(listOf("the", "they", "there", "then", "hello", "help", "i", "i'm", "The"))

    @Test
    fun `completions are ordered by frequency, not alphabet`() {
        assertEquals(listOf("the", "they", "there"), dictionary.completions("th", 3))
        assertEquals(listOf("hello", "help"), dictionary.completions("HEL", 5))
        assertEquals(emptyList<String>(), dictionary.completions("xyz", 3))
        assertEquals(emptyList<String>(), dictionary.completions("", 3))
    }

    @Test
    fun `duplicates and case are folded`() {
        assertEquals(8, dictionary.size)
        assertTrue(dictionary.contains("THE"))
        assertFalse(dictionary.contains("thee"))
    }

    @Test
    fun `strip shows the typed word first then completions`() {
        assertEquals(listOf("th", "the", "they"), Suggestions.build("th", dictionary))
        assertEquals(listOf("the", "they", "there"), Suggestions.build("the", dictionary))
        assertEquals(emptyList<String>(), Suggestions.build("", dictionary))
    }

    @Test
    fun `suggestions follow the typed capitalisation`() {
        assertEquals(listOf("Th", "The", "They"), Suggestions.build("Th", dictionary))
        assertEquals(listOf("TH", "THE", "THEY"), Suggestions.build("TH", dictionary))
        assertEquals("I'm", Suggestions.matchCase("i'm", "i"))
    }
}
