package com.customkeyboard.app.core

import android.view.inputmethod.EditorInfo
import androidx.annotation.StringRes
import com.customkeyboard.app.R

enum class EnterType(@StringRes val labelRes: Int) {
    NEWLINE(R.string.enter_newline),
    GO(R.string.enter_go),
    SEARCH(R.string.enter_search),
    SEND(R.string.enter_send),
    NEXT(R.string.enter_next),
    PREVIOUS(R.string.enter_previous),
    DONE(R.string.enter_done),
}

/** [editorAction] is the IME action to perform, or null to insert a newline. */
data class EnterKey(val type: EnterType, val editorAction: Int?)

object EnterKeyResolver {
    val NEWLINE = EnterKey(EnterType.NEWLINE, null)

    fun resolve(imeOptions: Int): EnterKey {
        if (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) return NEWLINE
        val action = imeOptions and EditorInfo.IME_MASK_ACTION
        val type = when (action) {
            EditorInfo.IME_ACTION_GO -> EnterType.GO
            EditorInfo.IME_ACTION_SEARCH -> EnterType.SEARCH
            EditorInfo.IME_ACTION_SEND -> EnterType.SEND
            EditorInfo.IME_ACTION_NEXT -> EnterType.NEXT
            EditorInfo.IME_ACTION_PREVIOUS -> EnterType.PREVIOUS
            EditorInfo.IME_ACTION_DONE -> EnterType.DONE
            else -> return NEWLINE
        }
        return EnterKey(type, action)
    }
}
