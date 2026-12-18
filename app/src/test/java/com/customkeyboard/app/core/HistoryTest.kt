package com.customkeyboard.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {
    @Test
    fun `recent list moves repeats to the front and caps size`() {
        var list = emptyList<String>()
        for (e in listOf("a", "b", "c", "a")) list = RecentList.push(list, e, 3)
        assertEquals(listOf("a", "c", "b"), list)
        list = RecentList.push(list, "d", 3)
        assertEquals(listOf("d", "a", "c"), list)
    }

    @Test
    fun `clipboard history ignores blanks, dedupes and clears`() {
        val history = ClipboardHistory(capacity = 2)
        history.add("one")
        history.add("  ")
        history.add("two")
        history.add("one")
        history.add("three")
        assertEquals(listOf("three", "one"), history.entries)
        history.clear()
        assertEquals(emptyList<String>(), history.entries)
    }

    @Test
    fun `very long clips are truncated`() {
        val history = ClipboardHistory()
        history.add("x".repeat(ClipboardHistory.MAX_CLIP_LENGTH + 5))
        assertEquals(ClipboardHistory.MAX_CLIP_LENGTH, history.entries.single().length)
    }
}
