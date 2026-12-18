package com.customkeyboard.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmojiAndAlternatesTest {
    @Test
    fun `parses groups, skips comments, malformed lines and unrenderable emoji`() {
        val lines = sequenceOf(
            "# header",
            "Smileys & Emotion\t😀 😃 🫠",
            "no tab here",
            "Custom\t⭐",
            "Empty\t🫠",
            "",
        )
        val categories = EmojiCatalog.parse(lines) { it != "🫠" }
        assertEquals(listOf("Smileys & Emotion", "Custom"), categories.map { it.name })
        assertEquals(listOf("😀", "😃"), categories[0].emojis)
        assertEquals("😀", categories[0].icon)
        assertEquals("⭐", categories[1].icon)
    }

    @Test
    fun `bundled emoji asset parses into all categories`() {
        val asset = File("src/main/assets/emoji.txt")
        val categories = asset.bufferedReader().useLines { EmojiCatalog.parse(it) }
        assertEquals(9, categories.size)
        assertTrue(categories.sumOf { it.emojis.size } > 1_500)
        assertTrue("👍" in categories.flatMap { it.emojis })
    }

    @Test
    fun `alternates follow shift and keep characters without single-char upper case`() {
        assertEquals(listOf("è", "é", "ê", "ë", "ē", "ė", "ę"), AlternateChars.forKey("e", uppercase = false))
        assertEquals("É", AlternateChars.forKey("e", uppercase = true)[1])
        assertEquals("ß", AlternateChars.forKey("s", uppercase = true).first())
        assertTrue(AlternateChars.has("1"))
        assertFalse(AlternateChars.has("q"))
        assertEquals(emptyList<String>(), AlternateChars.forKey("q", uppercase = false))
    }
}
