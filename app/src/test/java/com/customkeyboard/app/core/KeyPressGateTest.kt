package com.customkeyboard.app.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyPressGateTest {
    private var now = 1_000L
    private val gate = KeyPressGate { now }

    @Test
    fun `presses are timed by when they were touched, not when they are checked`() {
        gate.minIntervalMs = 450
        // Touches 600 ms apart; the second is checked only 300 ms after the first was
        // (the first key was held longer). It must still be accepted.
        assertTrue(gate.tryAccept(pressedAt = 1_000))
        now = 1_900
        assertTrue(gate.tryAccept(pressedAt = 1_600))
        // A touch 400 ms after the last accepted touch is rejected, however late it is checked.
        now = 3_000
        assertFalse(gate.tryAccept(pressedAt = 2_000))
    }

    @Test
    fun `overlapping touches checked out of order are measured by their touch times`() {
        gate.minIntervalMs = 200
        // Key B (touched at 1_150) is released and checked before key A (touched at 1_000).
        assertTrue(gate.tryAccept(pressedAt = 1_150))
        assertFalse(gate.tryAccept(pressedAt = 1_000))
        // The next touch is measured from the latest accepted touch, B.
        assertFalse(gate.tryAccept(pressedAt = 1_300))
        assertTrue(gate.tryAccept(pressedAt = 1_350))
    }

    @Test
    fun `space and delete are exempt from the delay`() {
        assertFalse(KeyPressGate.appliesTo(KeyAction.Space))
        assertFalse(KeyPressGate.appliesTo(KeyAction.Delete))
        assertTrue(KeyPressGate.appliesTo(KeyAction.Text("a")))
        assertTrue(KeyPressGate.appliesTo(KeyAction.Phonetic('s')))
        assertTrue(KeyPressGate.appliesTo(KeyAction.Enter))
    }

    @Test
    fun `accepts every press when delay is zero`() {
        repeat(5) { assertTrue(gate.tryAccept()) }
    }

    @Test
    fun `rejects presses inside the delay and accepts at the boundary`() {
        gate.minIntervalMs = 200
        assertTrue(gate.tryAccept())
        now += 199
        assertFalse(gate.tryAccept())
        now += 1
        assertTrue(gate.tryAccept())
    }

    @Test
    fun `rejected presses do not extend the delay`() {
        gate.minIntervalMs = 200
        assertTrue(gate.tryAccept())
        now += 150
        assertFalse(gate.tryAccept())
        now += 50 // 200ms after the accepted press, 50ms after the rejected one
        assertTrue(gate.tryAccept())
    }

    @Test
    fun `first press is always accepted and reset clears history`() {
        gate.minIntervalMs = 1_000
        assertTrue(gate.tryAccept())
        assertFalse(gate.tryAccept())
        gate.reset()
        assertTrue(gate.tryAccept())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `negative delay is rejected`() {
        gate.minIntervalMs = -1
    }
}
