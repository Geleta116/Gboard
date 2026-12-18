package com.customkeyboard.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ShiftStateTest {
    private var now = 0L
    private val shift = ShiftState({ now }, doubleTapWindowMs = 400)

    @Test
    fun `single tap capitalises one character`() {
        shift.onShiftTapped()
        assertEquals(ShiftMode.ONCE, shift.mode)
        shift.onCharacterTyped()
        assertEquals(ShiftMode.OFF, shift.mode)
    }

    @Test
    fun `double tap locks caps until tapped again`() {
        shift.onShiftTapped()
        now += 300
        shift.onShiftTapped()
        assertEquals(ShiftMode.LOCKED, shift.mode)
        shift.onCharacterTyped()
        assertEquals(ShiftMode.LOCKED, shift.mode)
        now += 1_000
        shift.onShiftTapped()
        assertEquals(ShiftMode.OFF, shift.mode)
    }

    @Test
    fun `slow second tap turns shift off instead of locking`() {
        shift.onShiftTapped()
        now += 401
        shift.onShiftTapped()
        assertEquals(ShiftMode.OFF, shift.mode)
    }

    @Test
    fun `auto caps sets and clears shift but never overrides caps lock`() {
        shift.applyAutoCaps(true)
        assertEquals(ShiftMode.ONCE, shift.mode)
        shift.applyAutoCaps(false)
        assertEquals(ShiftMode.OFF, shift.mode)

        shift.onShiftTapped()
        now += 100
        shift.onShiftTapped()
        shift.applyAutoCaps(false)
        assertEquals(ShiftMode.LOCKED, shift.mode)
    }
}
