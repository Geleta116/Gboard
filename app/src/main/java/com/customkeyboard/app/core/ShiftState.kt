package com.customkeyboard.app.core

enum class ShiftMode { OFF, ONCE, LOCKED }

/**
 * Shift key state: one tap capitalises the next letter, a second tap within
 * [doubleTapWindowMs] locks caps, and a tap while locked turns shift off.
 */
class ShiftState(
    private val clock: () -> Long,
    private val doubleTapWindowMs: Long = DEFAULT_DOUBLE_TAP_WINDOW_MS,
) {
    var mode: ShiftMode = ShiftMode.OFF
        private set

    private var lastTapAt: Long? = null

    fun onShiftTapped() {
        val now = clock()
        val last = lastTapAt
        mode = when (mode) {
            ShiftMode.OFF -> ShiftMode.ONCE
            ShiftMode.ONCE ->
                if (last != null && now - last <= doubleTapWindowMs) ShiftMode.LOCKED else ShiftMode.OFF
            ShiftMode.LOCKED -> ShiftMode.OFF
        }
        lastTapAt = now
    }

    fun onCharacterTyped() {
        if (mode == ShiftMode.ONCE) mode = ShiftMode.OFF
    }

    /** Applies editor-driven auto-capitalisation; never overrides caps lock. */
    fun applyAutoCaps(capitalize: Boolean) {
        if (mode == ShiftMode.LOCKED) return
        mode = if (capitalize) ShiftMode.ONCE else ShiftMode.OFF
    }

    fun reset() {
        mode = ShiftMode.OFF
        lastTapAt = null
    }

    companion object {
        const val DEFAULT_DOUBLE_TAP_WINDOW_MS = 400L
    }
}
