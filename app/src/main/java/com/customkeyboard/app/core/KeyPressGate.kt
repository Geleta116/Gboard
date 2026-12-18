package com.customkeyboard.app.core

/**
 * Enforces a minimum interval between accepted key presses. A press that arrives
 * sooner than [minIntervalMs] after the last accepted press is rejected; rejected
 * presses do not restart the interval.
 */
class KeyPressGate(private val clock: () -> Long) {
    var minIntervalMs: Long = 0
        set(value) {
            require(value >= 0) { "minIntervalMs must not be negative" }
            field = value
        }

    private var lastAcceptedAt: Long? = null

    fun tryAccept(): Boolean {
        val now = clock()
        val last = lastAcceptedAt
        if (minIntervalMs > 0 && last != null && now - last < minIntervalMs) return false
        lastAcceptedAt = now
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
