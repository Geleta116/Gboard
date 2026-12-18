package com.customkeyboard.app.ui

import android.content.Context
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.customkeyboard.app.R
import com.customkeyboard.app.core.KeyAction
import com.customkeyboard.app.core.KeyKind

/** A full-height panel shown in place of the keys. */
abstract class PanelView(
    protected val context: Context,
    protected val style: KeyboardStyle,
    protected val host: KeyboardHost,
    protected val deps: PanelDeps,
) {
    abstract val view: View

    open fun onShown() = Unit
    open fun onHidden() = Unit
    open fun update(state: KeyboardUiState) = Unit

    /** Bottom row shared by panels: ABC (back to keys), optional [middle], delete. */
    protected fun bottomBar(middle: View?): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        val m = style.gapHalfPx
        fun params(weight: Float) = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight)
            .apply { setMargins(m, m, m, m) }
        addView(
            style.textButton(context.getString(R.string.key_letters), KeyKind.SPECIAL).apply {
                contentDescription = context.getString(R.string.desc_letters)
                setOnClickListener { host.closePanel() }
            },
            params(1.5f),
        )
        if (middle != null) addView(middle, params(7f)) else addView(View(context), params(7f))
        addView(
            style.textButton("⌫", KeyKind.SPECIAL, style.settings.textSizeSp.toFloat()).apply {
                contentDescription = context.getString(R.string.desc_delete)
                setOnClickListener { host.onKeyPressed(KeyAction.Delete, SystemClock.uptimeMillis()) }
            },
            params(1.5f),
        )
    }

    protected fun statusText(): TextView = TextView(context).apply {
        gravity = Gravity.CENTER
        setTextColor(style.palette.keyText)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        val pad = style.dp(16)
        setPadding(pad, pad, pad, pad)
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
}
