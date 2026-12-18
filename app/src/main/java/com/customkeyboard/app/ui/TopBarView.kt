package com.customkeyboard.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ReplacementSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.customkeyboard.app.R
import com.customkeyboard.app.core.KeyKind
import com.customkeyboard.app.core.MediaKind

/** The row above the keys: toolbar icons, word suggestions, or the GIF/sticker search field. */
@SuppressLint("ViewConstructor")
class TopBarView(context: Context, private val host: KeyboardHost) : LinearLayout(context) {
    private lateinit var style: KeyboardStyle
    private val handler = Handler(Looper.getMainLooper())
    private var restore: (() -> Unit)? = null

    /** What the bar shows now; a repeat request for the same content keeps the existing views. */
    private var shown: Any? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    fun applyStyle(style: KeyboardStyle) {
        this.style = style
        shown = null
        val pad = style.dp(4)
        setPadding(pad, 0, pad, 0)
    }

    fun showIcons(active: Panel?): Unit = show("icons" to active, { showIcons(active) }) {
        val items = listOf(
            Triple(ToolbarAction.EMOJI, R.drawable.ic_tb_emoji, R.string.tb_emoji),
            Triple(ToolbarAction.GIF, 0, R.string.tb_gif),
            Triple(ToolbarAction.STICKER, R.drawable.ic_tb_sticker, R.string.tb_sticker),
            Triple(ToolbarAction.CLIPBOARD, R.drawable.ic_tb_clipboard, R.string.tb_clipboard),
            Triple(ToolbarAction.EDIT, R.drawable.ic_tb_edit, R.string.tb_edit),
            Triple(ToolbarAction.VOICE, R.drawable.ic_tb_mic, R.string.tb_voice),
            Triple(ToolbarAction.SWITCH_KEYBOARD, R.drawable.ic_tb_globe, R.string.tb_switch),
            Triple(ToolbarAction.SETTINGS, R.drawable.ic_tb_settings, R.string.tb_settings),
        )
        for ((action, iconRes, labelRes) in items) {
            val label = context.getString(labelRes)
            val view: View = if (iconRes == 0) {
                style.textButton(label, KeyKind.NORMAL, GIF_LABEL_SP).apply {
                    setTypeface(typeface, Typeface.BOLD)
                    background = style.pressable(KeyboardStyle.TRANSPARENT, style.palette.specialKeyPressed, 22)
                }
            } else {
                style.icon(iconRes, label)
            }
            view.isSelected = action.panel != null && action.panel == active
            view.setOnClickListener { host.onToolbarAction(action) }
            addView(view, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
    }

    fun showSuggestions(words: List<String>): Unit = show("words" to words, { showSuggestions(words) }) {
        words.forEachIndexed { index, word ->
            if (index > 0) addView(divider())
            val view = style.textButton(word, KeyKind.NORMAL, style.settings.textSizeSp * 0.8f).apply {
                background = style.pressable(KeyboardStyle.TRANSPARENT, style.palette.specialKeyPressed)
                if (index == 1) setTypeface(typeface, Typeface.BOLD)
                setOnClickListener { host.onSuggestionChosen(word) }
            }
            addView(view, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
    }

    fun showLetterForms(state: LetterForms): Unit = show(state, { showLetterForms(state) }) {
        for (form in state.forms) {
            val current = form == state.current
            val view = style.textButton(form, KeyKind.NORMAL, style.settings.textSizeSp.toFloat()).apply {
                val normal = if (current) style.palette.specialKey else KeyboardStyle.TRANSPARENT
                background = style.pressable(normal, style.palette.specialKeyPressed, FORM_CORNER_DP)
                // The current form is also bold and marked selected, not only shaded.
                if (current) setTypeface(typeface, Typeface.BOLD)
                isSelected = current
                setOnClickListener { host.onLetterFormChosen(form) }
            }
            addView(view, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
    }

    fun showSearch(state: SearchState): Unit = show(state, { showSearch(state) }) {
        val hint = context.getString(if (state.kind == MediaKind.GIF) R.string.search_gifs else R.string.search_stickers)
        addView(style.icon(R.drawable.ic_search, hint).apply { isClickable = false; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO })
        val field = TextView(context).apply {
            text = if (state.query.isEmpty()) hint else withCursor(state.query)
            alpha = if (state.query.isEmpty()) HINT_ALPHA else 1f
            setTextColor(style.palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, style.settings.textSizeSp * 0.8f)
            maxLines = 1
            gravity = Gravity.CENTER_VERTICAL
            contentDescription = if (state.query.isEmpty()) hint else "$hint: ${state.query}"
            background = style.rounded(style.palette.key, 18)
            val pad = style.dp(12)
            setPadding(pad, 0, pad, 0)
        }
        addView(field, LayoutParams(0, style.dp(36), 1f))
        addView(
            style.icon(R.drawable.ic_close, context.getString(R.string.search_cancel)).apply {
                setOnClickListener { host.onSearchCancel() }
            },
            LayoutParams(style.topBarHeightPx, LayoutParams.MATCH_PARENT),
        )
    }

    /** Shows [text] briefly in place of the current contents. */
    fun showMessage(text: String) {
        handler.removeCallbacksAndMessages(null)
        shown = null
        removeAllViews()
        addView(
            TextView(context).apply {
                this.text = text
                gravity = Gravity.CENTER
                setTextColor(style.palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, style.settings.textSizeSp * 0.62f)
                accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
            },
            LayoutParams(0, LayoutParams.MATCH_PARENT, 1f),
        )
        handler.postDelayed({ restore?.invoke() }, MESSAGE_DURATION_MS)
    }

    /**
     * Replaces the bar's contents unless [content] is already shown. Rebuilding on every cursor
     * update would swap the views out from under a tap in progress, which then lands nowhere.
     */
    private inline fun show(content: Any, noinline again: () -> Unit, build: () -> Unit) {
        restore = again
        if (content == shown) return
        handler.removeCallbacksAndMessages(null)
        shown = content
        removeAllViews()
        build()
    }

    /**
     * [query] followed by a cursor bar drawn right against the last character. A "│" character
     * would bring the font's side spacing with it and leave a visible gap.
     */
    private fun withCursor(query: String): CharSequence = SpannableString("$query|").apply {
        setSpan(
            CursorSpan(style.dp(CURSOR_WIDTH_DP), style.dp(CURSOR_GAP_DP), style.palette.keyText),
            query.length, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
    }

    private class CursorSpan(private val widthPx: Int, private val gapPx: Int, private val color: Int) : ReplacementSpan() {
        override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
            fm?.let { paint.getFontMetricsInt(it) }
            return gapPx + widthPx
        }

        override fun draw(
            canvas: Canvas, text: CharSequence?, start: Int, end: Int,
            x: Float, top: Int, y: Int, bottom: Int, paint: Paint,
        ) {
            val metrics = paint.fontMetrics
            val oldColor = paint.color
            paint.color = color
            canvas.drawRect(x + gapPx, y + metrics.ascent, x + gapPx + widthPx, y + metrics.descent, paint)
            paint.color = oldColor
        }
    }

    private fun divider() = View(context).apply {
        setBackgroundColor(style.palette.specialKey)
        layoutParams = LayoutParams(style.dp(1), style.dp(20))
    }

    private val ToolbarAction.panel: Panel?
        get() = when (this) {
            ToolbarAction.EMOJI -> Panel.EMOJI
            ToolbarAction.GIF -> Panel.GIF
            ToolbarAction.STICKER -> Panel.STICKER
            ToolbarAction.CLIPBOARD -> Panel.CLIPBOARD
            ToolbarAction.EDIT -> Panel.EDIT
            else -> null
        }

    private companion object {
        const val GIF_LABEL_SP = 14f
        const val CURSOR_WIDTH_DP = 2
        const val CURSOR_GAP_DP = 1
        const val FORM_CORNER_DP = 18
        const val HINT_ALPHA = 0.6f
        const val MESSAGE_DURATION_MS = 2_500L
    }
}
