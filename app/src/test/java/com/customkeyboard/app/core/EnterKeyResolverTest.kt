package com.customkeyboard.app.core

import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class EnterKeyResolverTest {
    @Test
    fun `maps editor actions to enter key types`() {
        val cases = mapOf(
            EditorInfo.IME_ACTION_GO to EnterType.GO,
            EditorInfo.IME_ACTION_SEARCH to EnterType.SEARCH,
            EditorInfo.IME_ACTION_SEND to EnterType.SEND,
            EditorInfo.IME_ACTION_NEXT to EnterType.NEXT,
            EditorInfo.IME_ACTION_PREVIOUS to EnterType.PREVIOUS,
            EditorInfo.IME_ACTION_DONE to EnterType.DONE,
        )
        for ((action, type) in cases) {
            assertEquals(EnterKey(type, action), EnterKeyResolver.resolve(action))
        }
    }

    @Test
    fun `no action or no-enter-action flag inserts a newline`() {
        assertEquals(EnterKeyResolver.NEWLINE, EnterKeyResolver.resolve(EditorInfo.IME_ACTION_UNSPECIFIED))
        assertEquals(EnterKeyResolver.NEWLINE, EnterKeyResolver.resolve(EditorInfo.IME_ACTION_NONE))
        assertEquals(
            EnterKeyResolver.NEWLINE,
            EnterKeyResolver.resolve(EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_ENTER_ACTION),
        )
    }
}
