package com.customkeyboard.app.core

/** Frequency-ranked word list with fast prefix lookup. Words are stored lowercase. */
class WordDictionary(wordsByFrequency: List<String>) {
    private val words: Array<String>
    private val ranks: IntArray

    init {
        val rankOf = LinkedHashMap<String, Int>()
        wordsByFrequency.forEachIndexed { rank, raw ->
            val word = raw.trim().lowercase()
            if (word.isNotEmpty() && word !in rankOf) rankOf[word] = rank
        }
        val sorted = rankOf.entries.sortedBy { it.key }
        words = Array(sorted.size) { sorted[it].key }
        ranks = IntArray(sorted.size) { sorted[it].value }
    }

    val size: Int get() = words.size

    fun contains(word: String): Boolean = words.binarySearch(word.lowercase()) >= 0

    /** The [limit] most frequent words starting with [prefix], most frequent first. */
    fun completions(prefix: String, limit: Int): List<String> {
        val p = prefix.lowercase()
        if (p.isEmpty() || limit <= 0) return emptyList()
        var lo = 0
        var hi = words.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (words[mid] < p) lo = mid + 1 else hi = mid
        }
        val matches = ArrayList<Int>()
        var i = lo
        while (i < words.size && words[i].startsWith(p)) matches += i++
        return matches.sortedBy { ranks[it] }.take(limit).map { words[it] }
    }
}

object Suggestions {
    /**
     * Strip contents for the word being typed: the typed word first, then the most frequent
     * completions, matched to the typed word's capitalisation.
     */
    fun build(typed: String, dictionary: WordDictionary, limit: Int = 3): List<String> {
        if (typed.isEmpty()) return emptyList()
        val completions = dictionary.completions(typed, limit + 1)
            .filter { it != typed.lowercase() }
            .map { matchCase(it, typed) }
        return (listOf(typed) + completions).distinct().take(limit)
    }

    fun matchCase(word: String, typed: String): String = when {
        typed.length > 1 && typed.all { !it.isLetter() || it.isUpperCase() } -> word.uppercase()
        typed.first().isUpperCase() -> word.replaceFirstChar { it.uppercaseChar() }
        word == "i" || word.startsWith("i'") -> word.replaceFirstChar { it.uppercaseChar() }
        else -> word
    }
}
