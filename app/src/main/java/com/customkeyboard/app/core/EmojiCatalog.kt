package com.customkeyboard.app.core

data class EmojiCategory(val name: String, val icon: String, val emojis: List<String>)

object EmojiCatalog {
    private val ICONS = mapOf(
        "Smileys & Emotion" to "😀",
        "People & Body" to "👋",
        "Animals & Nature" to "🐻",
        "Food & Drink" to "🍔",
        "Travel & Places" to "🚗",
        "Activities" to "⚽",
        "Objects" to "💡",
        "Symbols" to "🔣",
        "Flags" to "🏁",
    )

    /**
     * Parses lines of "<group>\t<space-separated emoji>". [isRenderable] filters out emoji the
     * device font cannot draw. Malformed lines and empty groups are skipped.
     */
    fun parse(lines: Sequence<String>, isRenderable: (String) -> Boolean = { true }): List<EmojiCategory> =
        lines.filter { it.isNotBlank() && !it.startsWith("#") }
            .mapNotNull { line ->
                val tab = line.indexOf('\t')
                if (tab <= 0) return@mapNotNull null
                val name = line.substring(0, tab)
                val emojis = line.substring(tab + 1).split(' ').filter { it.isNotEmpty() && isRenderable(it) }
                if (emojis.isEmpty()) null else EmojiCategory(name, ICONS[name] ?: emojis.first(), emojis)
            }
            .toList()
}
