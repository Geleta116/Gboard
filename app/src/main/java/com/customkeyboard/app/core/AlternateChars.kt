package com.customkeyboard.app.core

/** Characters offered when a key is long-pressed. */
object AlternateChars {
    private val MAP: Map<String, List<String>> = mapOf(
        "a" to "à á â ä æ ã å ā",
        "c" to "ç ć č",
        "e" to "è é ê ë ē ė ę",
        "i" to "î ï í ī į ì",
        "l" to "ł",
        "n" to "ñ ń",
        "o" to "ô ö ò ó œ ø ō õ",
        "s" to "ß ś š",
        "u" to "û ü ù ú ū",
        "y" to "ÿ",
        "z" to "ž ź ż",
        "1" to "¹ ½ ⅓ ¼ ⅛",
        "2" to "² ⅔",
        "3" to "³ ¾ ⅜",
        "4" to "⁴",
        "5" to "⅝",
        "7" to "⅞",
        "0" to "ⁿ ∅",
        "." to ", ? ! ' \" - : ; …",
        "።" to "፡ ፤ ፥ ፦ ፧ ? ! . ፨",
        "፣" to "፤ ፥ ,",
        "-" to "– — · _",
        "$" to "¢ £ € ¥ ₹ ₩",
        "!" to "¡",
        "?" to "¿",
        "\"" to "“ ” „ « »",
        "'" to "‘ ’ ‚ ‹ ›",
        "%" to "‰",
        "(" to "< { [",
        ")" to "> } ]",
    ).mapValues { (_, v) -> v.split(" ") }

    fun forKey(label: String, uppercase: Boolean): List<String> {
        val options = MAP[label.lowercase()] ?: return emptyList()
        if (!uppercase) return options
        // Keep characters whose upper case is not a single character (e.g. ß -> SS).
        return options.map { val up = it.uppercase(); if (up.length == it.length) up else it }
    }

    fun has(label: String): Boolean = label.lowercase() in MAP
}
