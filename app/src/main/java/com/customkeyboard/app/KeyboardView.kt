package com.customkeyboard.app

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.customkeyboard.app.core.AlternateChars
import com.customkeyboard.app.core.EnterKey
import com.customkeyboard.app.core.Key
import com.customkeyboard.app.core.KeyAction
import com.customkeyboard.app.core.KeyboardLayout
import com.customkeyboard.app.core.ShiftMode
import com.customkeyboard.app.ui.KeyboardStyle
import kotlin.math.abs

/**
 * Renders a [KeyboardLayout] as real views so every key is reachable by TalkBack.
 * With a null [listener] it is a non-interactive preview.
 */
@SuppressLint("ViewConstructor")
class KeyboardView(context: Context, private val listener: Listener?) : LinearLayout(context) {

    interface Listener {
        /**
         * [pressedAt] is when the finger touched the key ([SystemClock.uptimeMillis] time).
         * Returns true if the press was accepted (not blocked by the key delay).
         */
        fun onKeyPressed(action: KeyAction, pressedAt: Long): Boolean

        /** Called repeatedly while delete is held; not subject to the key delay. */
        fun onDeleteRepeat()

        /** Long press on a key with alternate characters. */
        fun onKeyLongPressed(key: Key, view: View)

        fun onSpaceLongPressed()

        /** Space-bar swipe: negative moves the cursor left. */
        fun onCursorMove(steps: Int)
    }

    private val letterViews = mutableListOf<Pair<TextView, Key>>()
    private var shiftView: TextView? = null
    private var style: KeyboardStyle? = null

    private val repeatHandler = Handler(Looper.getMainLooper())
    private val deleteRepeat = object : Runnable {
        override fun run() {
            listener?.onDeleteRepeat()
            repeatHandler.postDelayed(this, DELETE_REPEAT_INTERVAL_MS)
        }
    }

    init {
        orientation = VERTICAL
        if (listener == null) importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    fun render(layout: KeyboardLayout, style: KeyboardStyle, shiftMode: ShiftMode, enterKey: EnterKey) {
        this.style = style
        stopDeleteRepeat()
        removeAllViews()
        letterViews.clear()
        shiftView = null
        setPadding(style.gapHalfPx, style.gapHalfPx, style.gapHalfPx, style.gapHalfPx)

        for (row in layout.rows) {
            val rowView = LinearLayout(context).apply { orientation = HORIZONTAL }
            if (row.sideInsetWeight > 0f) rowView.addView(spacer(row.sideInsetWeight))
            for (key in row.keys) rowView.addView(createKeyView(key, style, enterKey))
            if (row.sideInsetWeight > 0f) rowView.addView(spacer(row.sideInsetWeight))
            addView(rowView, LayoutParams(LayoutParams.MATCH_PARENT, style.rowHeightPx))
        }
        updateShift(shiftMode)
    }

    fun updateShift(mode: ShiftMode) {
        val upper = mode != ShiftMode.OFF
        for ((view, key) in letterViews) {
            view.text = if (upper) key.label.uppercase() else key.label
        }
        shiftView?.apply {
            // Distinct glyphs per state so meaning is not conveyed by colour alone.
            text = when (mode) {
                ShiftMode.OFF -> "⇧"
                ShiftMode.ONCE -> "⬆"
                ShiftMode.LOCKED -> "⇪"
            }
            contentDescription = context.getString(
                when (mode) {
                    ShiftMode.OFF -> R.string.desc_shift_off
                    ShiftMode.ONCE -> R.string.desc_shift_once
                    ShiftMode.LOCKED -> R.string.desc_shift_locked
                },
            )
        }
    }

    fun stopDeleteRepeat() {
        repeatHandler.removeCallbacks(deleteRepeat)
    }

    override fun onDetachedFromWindow() {
        stopDeleteRepeat()
        super.onDetachedFromWindow()
    }

    private fun spacer(weight: Float) = View(context).apply {
        layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, weight)
    }

    private fun createKeyView(key: Key, style: KeyboardStyle, enterKey: EnterKey): TextView {
        val label = when {
            key.action == KeyAction.Enter -> context.getString(enterKey.type.labelRes)
            key.labelRes != null -> context.getString(key.labelRes)
            else -> key.label
        }
        // Word labels ("space", "?123", "Search") are drawn smaller than single glyphs.
        val isWordLabel = label.codePointCount(0, label.length) > 1
        val textSize = style.settings.textSizeSp * if (isWordLabel) WORD_LABEL_SCALE else 1f

        val view = TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            maxLines = 1
            includeFontPadding = false
            typeface = style.typeface
            setTextColor(style.colors(key.kind).third)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize)
            background = style.keyBackground(key.kind)
            style.applyGlow(this, key.kind)
            contentDescription = when {
                key.action == KeyAction.Enter -> context.getString(R.string.desc_enter) + ", " + label
                key.descriptionRes != null -> context.getString(key.descriptionRes)
                else -> null
            }
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, key.widthWeight).apply {
                setMargins(style.gapHalfPx, style.gapHalfPx, style.gapHalfPx, style.gapHalfPx)
            }
        }
        if (key.isLetter) letterViews += view to key
        if (key.action == KeyAction.Shift) shiftView = view
        if (listener != null) bind(view, key, listener, style)
        return view
    }

    // Touch listeners below only observe gestures and return false until they take over a gesture,
    // so normal click handling (and accessibility clicks) still go through performClick.
    @SuppressLint("ClickableViewAccessibility")
    private fun bind(view: TextView, key: Key, listener: Listener, style: KeyboardStyle) {
        when {
            key.action == KeyAction.Delete -> {
                view.setOnClickListener { listener.onKeyPressed(key.action, SystemClock.uptimeMillis()) }
                view.setOnLongClickListener {
                    if (listener.onKeyPressed(key.action, SystemClock.uptimeMillis())) {
                        repeatHandler.postDelayed(deleteRepeat, DELETE_REPEAT_INTERVAL_MS)
                    }
                    true
                }
                view.setOnTouchListener { _, event ->
                    if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                        stopDeleteRepeat()
                    }
                    false
                }
            }
            key.action == KeyAction.Space -> {
                view.setOnClickListener { listener.onKeyPressed(key.action, SystemClock.uptimeMillis()) }
                view.setOnLongClickListener {
                    listener.onSpaceLongPressed()
                    true
                }
                view.setOnTouchListener(CursorSwipe(style.dp(CURSOR_STEP_DP).toFloat(), listener))
            }
            else -> bindTimedClick(view, key, listener)
        }
        val hasAlternates = key.action is KeyAction.Text && AlternateChars.has(key.label) ||
            key.action is KeyAction.Phonetic
        if (hasAlternates) {
            view.setOnLongClickListener {
                listener.onKeyLongPressed(key, it)
                true
            }
        }
    }

    /**
     * Reports a click with the time the finger touched the key. The click itself fires on
     * release, after however long the key was held and any work the keyboard was busy with,
     * so timing the delay from the click would vary from key to key at the same rhythm.
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun bindTimedClick(view: TextView, key: Key, listener: Listener) {
        var touchedAt = NO_TOUCH
        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> touchedAt = event.downTime
                MotionEvent.ACTION_CANCEL -> touchedAt = NO_TOUCH
            }
            false
        }
        view.setOnClickListener {
            // Clicks without a touch (e.g. from TalkBack) are timed now.
            val pressedAt = if (touchedAt != NO_TOUCH) touchedAt else SystemClock.uptimeMillis()
            touchedAt = NO_TOUCH
            listener.onKeyPressed(key.action, pressedAt)
        }
    }

    /** Swiping along the space bar moves the cursor one character per [stepPx]. */
    private class CursorSwipe(private val stepPx: Float, private val listener: Listener) : View.OnTouchListener {
        private var anchorX = 0f
        private var swiping = false

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    anchorX = event.x
                    swiping = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - anchorX
                    if (!swiping && abs(dx) > stepPx) {
                        swiping = true
                        v.cancelLongPress()
                        val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
                        v.onTouchEvent(cancel)
                        cancel.recycle()
                    }
                    if (swiping) {
                        val steps = (dx / stepPx).toInt()
                        if (steps != 0) {
                            listener.onCursorMove(steps)
                            anchorX += steps * stepPx
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val consumed = swiping
                    swiping = false
                    return consumed
                }
            }
            return swiping
        }
    }

    private companion object {
        const val DELETE_REPEAT_INTERVAL_MS = 60L
        const val NO_TOUCH = -1L
        const val CURSOR_STEP_DP = 14
        const val WORD_LABEL_SCALE = 0.62f
    }
}
