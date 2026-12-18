package com.customkeyboard.app.core

/** Most-recent-first list without duplicates, capped at [capacity]. */
object RecentList {
    fun push(list: List<String>, item: String, capacity: Int): List<String> =
        (listOf(item) + list.filter { it != item }).take(capacity)
}

/** In-memory clipboard history; most recent first. */
class ClipboardHistory(private val capacity: Int = DEFAULT_CAPACITY) {
    private var items: List<String> = emptyList()

    val entries: List<String> get() = items

    fun add(text: String) {
        if (text.isBlank()) return
        items = RecentList.push(items, text.take(MAX_CLIP_LENGTH), capacity)
    }

    fun clear() {
        items = emptyList()
    }

    companion object {
        const val DEFAULT_CAPACITY = 25
        const val MAX_CLIP_LENGTH = 10_000
    }
}
