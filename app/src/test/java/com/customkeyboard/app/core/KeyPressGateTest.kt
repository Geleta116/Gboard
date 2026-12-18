package com.customkeyboard.app.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyPressGateTest {
    private var now = 1_000L
    private val gate = KeyPressGate { now }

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
