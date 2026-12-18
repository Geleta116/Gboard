package com.customkeyboard.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardSettingsTest {
    @Test
    fun `sanitized clamps out of range values`() {
        val s = KeyboardSettings(textSizeSp = 1, keyHeightDp = 500, keyGapDp = -3, keyPressDelayMs = 99_999).sanitized()
        assertEquals(KeyboardSettings.TEXT_SIZE_RANGE.first, s.textSizeSp)
        assertEquals(KeyboardSettings.KEY_HEIGHT_RANGE.last, s.keyHeightDp)
        assertEquals(KeyboardSettings.KEY_GAP_RANGE.first, s.keyGapDp)
        assertEquals(KeyboardSettings.KEY_PRESS_DELAY_RANGE.last, s.keyPressDelayMs)
    }

    @Test
    fun `api key is trimmed and capped`() {
        val s = KeyboardSettings(giphyApiKey = "  abc  ").sanitized()
        assertEquals("abc", s.giphyApiKey)
        assertEquals(KeyboardSettings.MAX_API_KEY_LENGTH, KeyboardSettings(giphyApiKey = "k".repeat(200)).sanitized().giphyApiKey.length)
    }

    @Test
    fun `defaults are already valid`() {
        assertEquals(KeyboardSettings(), KeyboardSettings().sanitized())
    }

    @Test
    fun `unknown or missing ids fall back to defaults`() {
        assertEquals(ThemeOption.AUTO, ThemeOption.fromId(null))
        assertEquals(ThemeOption.AUTO, ThemeOption.fromId("nope"))
        assertEquals(FontOption.SYSTEM, FontOption.fromId(null))
        assertEquals(FontOption.SYSTEM, FontOption.fromId("nope"))
    }

    @Test
    fun `ids round trip`() {
        ThemeOption.entries.forEach { assertEquals(it, ThemeOption.fromId(it.id)) }
        FontOption.entries.forEach { assertEquals(it, FontOption.fromId(it.id)) }
    }

    @Test
    fun `delay range is a whole number of slider steps`() {
        val range = KeyboardSettings.KEY_PRESS_DELAY_RANGE
        assertEquals(0, (range.last - range.first) % KeyboardSettings.KEY_PRESS_DELAY_STEP_MS)
    }
}
