package com.customkeyboard.app.core

import kotlin.math.abs
import kotlin.math.max

/**
 * Enforces a minimum interval between accepted key presses. A press that comes
 * sooner than [minIntervalMs] after the last accepted press is rejected; rejected
 * presses do not restart the interval.
 *
 * Presses are timed by when the finger touched the key, so the result follows the
 * typing rhythm and not how long each key was held or how busy the keyboard was.
 */
class KeyPressGate(private val clock: () -> Long) {
    var minIntervalMs: Long = 0
        set(value) {
            require(value >= 0) { "minIntervalMs must not be negative" }
            field = value
        }

    private var lastAcceptedAt: Long? = null

    /**
     * [pressedAt] is when the press began, on the same clock. With overlapping touches a key
     * touched earlier can be released (and checked) later, so the gap is measured either way.
     */
    fun tryAccept(pressedAt: Long = clock()): Boolean {
        val last = lastAcceptedAt
        if (minIntervalMs > 0 && last != null && abs(pressedAt - last) < minIntervalMs) return false
        lastAcceptedAt = if (last == null) pressedAt else max(last, pressedAt)
        return true
    }

    fun reset() {
        lastAcceptedAt = null
    }

    companion object {
        /** Space and delete are never delayed and do not start the delay. */
        fun appliesTo(action: KeyAction): Boolean = action != KeyAction.Space && action != KeyAction.Delete
    }
}
