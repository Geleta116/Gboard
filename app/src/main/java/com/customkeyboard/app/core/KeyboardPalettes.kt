package com.customkeyboard.app.core

/**
 * Colours are ARGB ints. [glow] (a glow behind normal and special key labels) and [keyBorder]
 * (a thin outline around keys) are 0 for themes without them.
 */
data class KeyboardPalette(
    val background: Int,
    val key: Int,
    val keyPressed: Int,
    val specialKey: Int,
    val specialKeyPressed: Int,
    val accentKey: Int,
    val accentKeyPressed: Int,
    val keyText: Int,
    val accentText: Int,
    val glow: Int = 0,
    val keyBorder: Int = 0,
)

object KeyboardPalettes {
    private fun palette(vararg c: Long) = KeyboardPalette(
        background = c[0].toInt(), key = c[1].toInt(), keyPressed = c[2].toInt(),
        specialKey = c[3].toInt(), specialKeyPressed = c[4].toInt(),
        accentKey = c[5].toInt(), accentKeyPressed = c[6].toInt(),
        keyText = c[7].toInt(), accentText = c[8].toInt(),
    )

    val LIGHT = palette(
        0xFFE8EAED, 0xFFFFFFFF, 0xFFD2D5DA, 0xFFC9CDD3, 0xFFB4B9C0, 0xFF1A73E8, 0xFF1557B0, 0xFF1F1F1F, 0xFFFFFFFF,
    )
    val DARK = palette(
        0xFF202124, 0xFF3C4043, 0xFF5F6368, 0xFF2D2F33, 0xFF4A4D52, 0xFF8AB4F8, 0xFF669DF6, 0xFFE8EAED, 0xFF202124,
    )
    val AMOLED = palette(
        0xFF000000, 0xFF1A1A1A, 0xFF333333, 0xFF0D0D0D, 0xFF262626, 0xFFFFFFFF, 0xFFCCCCCC, 0xFFFFFFFF, 0xFF000000,
    )
    val OCEAN = palette(
        0xFF0B2545, 0xFF13315C, 0xFF1E4A80, 0xFF0E2A4F, 0xFF1A3F6E, 0xFF4CC9F0, 0xFF3AA8CC, 0xFFEEF4ED, 0xFF0B2545,
    )
    val FOREST = palette(
        0xFF1B2E1F, 0xFF2D4A32, 0xFF3E6345, 0xFF233A27, 0xFF35543B, 0xFF95D5B2, 0xFF74C69D, 0xFFF1F8F2, 0xFF1B2E1F,
    )
    val SUNSET = palette(
        0xFFFFE8D6, 0xFFFFFFFF, 0xFFFFD3B0, 0xFFFFCBA4, 0xFFFFB380, 0xFFC2410C, 0xFF9A3412, 0xFF431407, 0xFFFFFFFF,
    )
    val LAVENDER = palette(
        0xFFEDE7F6, 0xFFFFFFFF, 0xFFDCD0F0, 0xFFD1C4E9, 0xFFB39DDB, 0xFF5E35B1, 0xFF4527A0, 0xFF1F1035, 0xFFFFFFFF,
    )

    /** Sci-fi themes: neon labels with a glow and a faint neon outline on dark keys. */
    private fun neon(vararg c: Long) = palette(*c.copyOfRange(0, 9)).copy(glow = c[9].toInt(), keyBorder = c[10].toInt())

    val NEON_BLUE = neon(
        0xFF101219, 0xFF1F2330, 0xFF2E3446, 0xFF171A24, 0xFF262B3A, 0xFF3D9BFF, 0xFF2F7FD6, 0xFF5CB8FF, 0xFF02060E,
        0xCC2F8CFF, 0x553D9BFF,
    )
    val CYBERPUNK = neon(
        0xFF0D0716, 0xFF1E1230, 0xFF2E1D47, 0xFF160D24, 0xFF261839, 0xFFFCEE0A, 0xFFD9CC00, 0xFFFF4FD8, 0xFF0D0716,
        0xCCFF2BD1, 0x66FF4FD8,
    )
    val TERMINAL_GREEN = neon(
        0xFF000000, 0xFF07150A, 0xFF0F2A15, 0xFF030B05, 0xFF0B1F10, 0xFF00C83C, 0xFF00A031, 0xFF3DFF6E, 0xFF000000,
        0xCC00FF41, 0x5500FF41,
    )
    val SYNTHWAVE = neon(
        0xFF1A0B2E, 0xFF2B1650, 0xFF3D2170, 0xFF220F3F, 0xFF341C60, 0xFFFF2E97, 0xFFFF5AAE, 0xFF3DF5FF, 0xFF14061F,
        0xCC00E5FF, 0x66FF2E97,
    )
    val AMBER_TERMINAL = neon(
        0xFF0E0B06, 0xFF1E170C, 0xFF302512, 0xFF16110A, 0xFF271E0F, 0xFFFFB000, 0xFFD99600, 0xFFFFB627, 0xFF0E0B06,
        0xCCFF9500, 0x55FFB000,
    )

    fun forTheme(theme: ThemeOption, systemIsDark: Boolean): KeyboardPalette = when (theme) {
        ThemeOption.AUTO -> if (systemIsDark) DARK else LIGHT
        ThemeOption.LIGHT -> LIGHT
        ThemeOption.DARK -> DARK
        ThemeOption.AMOLED -> AMOLED
        ThemeOption.OCEAN -> OCEAN
        ThemeOption.FOREST -> FOREST
        ThemeOption.SUNSET -> SUNSET
        ThemeOption.LAVENDER -> LAVENDER
        ThemeOption.NEON_BLUE -> NEON_BLUE
        ThemeOption.CYBERPUNK -> CYBERPUNK
        ThemeOption.TERMINAL_GREEN -> TERMINAL_GREEN
        ThemeOption.SYNTHWAVE -> SYNTHWAVE
        ThemeOption.AMBER_TERMINAL -> AMBER_TERMINAL
    }
}
