package com.customkeyboard.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class KeyboardPalettesTest {
    private fun luminance(argb: Int): Double {
        fun channel(shift: Int): Double {
            val c = ((argb shr shift) and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrast(a: Int, b: Int): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun `key labels meet WCAG AA contrast in every theme and state`() {
        for (theme in ThemeOption.entries) {
            for (dark in listOf(false, true)) {
                val p = KeyboardPalettes.forTheme(theme, dark)
                val pairs = mapOf(
                    "key" to (p.keyText to p.key),
                    "keyPressed" to (p.keyText to p.keyPressed),
                    "special" to (p.keyText to p.specialKey),
                    "specialPressed" to (p.keyText to p.specialKeyPressed),
                    "accent" to (p.accentText to p.accentKey),
                    "accentPressed" to (p.accentText to p.accentKeyPressed),
                )
                for ((name, colors) in pairs) {
                    val ratio = contrast(colors.first, colors.second)
                    assertTrue("$theme/$name contrast $ratio", ratio >= 4.5)
                }
            }
        }
    }

    @Test
    fun `sci-fi themes have a glow and an outline, the others have neither`() {
        val sciFi = setOf(
            ThemeOption.NEON_BLUE, ThemeOption.CYBERPUNK, ThemeOption.TERMINAL_GREEN,
            ThemeOption.SYNTHWAVE, ThemeOption.AMBER_TERMINAL,
        )
        for (theme in ThemeOption.entries) {
            val p = KeyboardPalettes.forTheme(theme, systemIsDark = true)
            assertEquals("$theme glow", theme in sciFi, p.glow != 0)
            assertEquals("$theme border", theme in sciFi, p.keyBorder != 0)
        }
    }

    @Test
    fun `auto follows the system setting`() {
        assertEquals(KeyboardPalettes.LIGHT, KeyboardPalettes.forTheme(ThemeOption.AUTO, systemIsDark = false))
        assertEquals(KeyboardPalettes.DARK, KeyboardPalettes.forTheme(ThemeOption.AUTO, systemIsDark = true))
    }
}
