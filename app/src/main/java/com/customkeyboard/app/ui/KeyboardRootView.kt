package com.customkeyboard.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.customkeyboard.app.KeyboardView
import com.customkeyboard.app.R
import com.customkeyboard.app.core.AlternateChars
import com.customkeyboard.app.core.EnterKey
import com.customkeyboard.app.core.Ethiopic
import com.customkeyboard.app.core.Key
import com.customkeyboard.app.core.KeyAction
import com.customkeyboard.app.core.KeyKind
import com.customkeyboard.app.core.KeyboardLayout
import com.customkeyboard.app.core.KeyboardLayouts
import com.customkeyboard.app.core.MediaKind
import com.customkeyboard.app.core.ShiftMode

/** The input view: top bar, then either the keys or a panel, plus the long-press accent popup. */
@SuppressLint("ViewConstructor")
class KeyboardRootView(
    context: Context,
    private val host: KeyboardHost,
    private val deps: PanelDeps,
) : FrameLayout(context), KeyboardView.Listener {

    private val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val topBar = TopBarView(context, host)
    private val content = FrameLayout(context)
    private val keys = KeyboardView(context, this)
    private val panels = HashMap<Panel, PanelView>()
    private lateinit var style: KeyboardStyle

    private var shownPanel: Panel? = null
    private var keysShown = false
    private var renderedLayout: KeyboardLayout? = null
    private var renderedEnter: EnterKey? = null
    private var shiftMode = ShiftMode.OFF
    private var popupViews: List<View> = emptyList()

    var bottomInsetPx: Int = 0
        set(value) {
            field = value
            column.setPadding(0, 0, 0, value)
        }

    init {
        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        column.addView(topBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0))
        column.addView(content, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    /**
     * The keyboard is as tall as its column. The accent popup and its full-size scrim are drawn
     * inside that height; measured freely, the scrim would stretch the keyboard to the screen.
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        measureChild(column, widthMeasureSpec, heightMeasureSpec)
        val height = column.measuredHeight + paddingTop + paddingBottom
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
    }

    /** Applies new settings/theme; panels are rebuilt on next use. */
    fun applyStyle(newStyle: KeyboardStyle) {
        style = newStyle
        dismissPopup()
        column.setBackgroundColor(style.palette.background)
        topBar.applyStyle(style)
        topBar.layoutParams.height = style.topBarHeightPx
        shownPanel?.let { panels[it]?.onHidden() }
        panels.clear()
        content.removeAllViews()
        shownPanel = null
        keysShown = false
        renderedLayout = null
    }

    fun render(state: KeyboardUiState) {
        dismissPopup()
        shiftMode = state.shiftMode
        when {
            state.search != null -> topBar.showSearch(state.search)
            state.panel != null -> topBar.showIcons(state.panel)
            state.letterForms != null -> topBar.showLetterForms(state.letterForms)
            state.suggestions.size >= 2 -> topBar.showSuggestions(state.suggestions)
            else -> topBar.showIcons(null)
        }
        if (state.panel == null) showKeys(state) else showPanel(state.panel, state)
    }

    fun showMessage(text: String) = topBar.showMessage(text)

    fun onEmojiCatalogReady() {
        (panels[Panel.EMOJI] as? EmojiPanel)?.takeIf { shownPanel == Panel.EMOJI }?.refresh()
    }

    fun onClipboardChanged() {
        (panels[Panel.CLIPBOARD] as? ClipboardPanel)?.takeIf { shownPanel == Panel.CLIPBOARD }?.refresh()
    }

    fun runMediaSearch(kind: MediaKind, query: String) {
        (panelFor(if (kind == MediaKind.GIF) Panel.GIF else Panel.STICKER) as MediaPanel).search(query)
    }

    fun showMediaMessage(kind: MediaKind, text: String?) {
        (panels[if (kind == MediaKind.GIF) Panel.GIF else Panel.STICKER] as? MediaPanel)?.showFooterMessage(text)
    }

    fun stopRepeats() = keys.stopDeleteRepeat()

    private fun showKeys(state: KeyboardUiState) {
        if (!keysShown) {
            shownPanel?.let { panels[it]?.onHidden() }
            shownPanel = null
            content.removeAllViews()
            content.addView(keys)
            content.layoutParams.height = LinearLayout.LayoutParams.WRAP_CONTENT
            content.requestLayout()
            keysShown = true
        }
        if (state.layout != renderedLayout || state.enterKey != renderedEnter) {
            keys.render(state.layout, style, state.shiftMode, state.enterKey)
            renderedLayout = state.layout
            renderedEnter = state.enterKey
        } else {
            keys.updateShift(state.shiftMode)
        }
    }

    private fun showPanel(panel: Panel, state: KeyboardUiState) {
        val view = panelFor(panel)
        if (shownPanel != panel) {
            shownPanel?.let { panels[it]?.onHidden() }
            keys.stopDeleteRepeat()
            content.removeAllViews()
            content.addView(view.view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            // Panels take the height of the letter keys so the keyboard does not jump.
            content.layoutParams.height = style.keysHeight(KeyboardLayouts.letters(style.settings.numberRow))
            content.requestLayout()
            shownPanel = panel
            keysShown = false
            view.onShown()
        }
        view.update(state)
    }

    private fun panelFor(panel: Panel): PanelView = panels.getOrPut(panel) {
        when (panel) {
            Panel.EMOJI -> EmojiPanel(context, style, host, deps)
            Panel.GIF -> MediaPanel(context, style, host, deps, MediaKind.GIF)
            Panel.STICKER -> MediaPanel(context, style, host, deps, MediaKind.STICKER)
            Panel.CLIPBOARD -> ClipboardPanel(context, style, host, deps)
            Panel.EDIT -> EditPanel(context, style, host, deps)
        }
    }

    // KeyboardView.Listener

    override fun onKeyPressed(action: KeyAction, pressedAt: Long) = host.onKeyPressed(action, pressedAt)

    override fun onDeleteRepeat() = host.onDeleteRepeat()

    override fun onSpaceLongPressed() = host.showKeyboardPicker()

    override fun onCursorMove(steps: Int) = host.onCursorMove(steps)

    override fun onKeyLongPressed(key: Key, view: View) {
        val upper = renderedLayout?.shiftable == true && shiftMode != ShiftMode.OFF
        val options = if (key.action is KeyAction.Phonetic) {
            Ethiopic.family(key.label.single())
        } else {
            AlternateChars.forKey(key.label, upper)
        }
        if (options.isNotEmpty()) showPopup(view, options)
    }

    /** Shows [options] in a row just above [anchor]; tapping elsewhere dismisses it. */
    private fun showPopup(anchor: View, options: List<String>) {
        dismissPopup()
        val pad = style.dp(4)
        val cellW = anchor.width
        val cellH = anchor.height
        val barW = cellW * options.size + pad * 2
        val barH = cellH + pad * 2

        val scrim = View(context).apply {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            setOnClickListener { dismissPopup() }
        }
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(pad, pad, pad, pad)
            background = style.rounded(style.palette.specialKey, 10)
            elevation = style.dp(8).toFloat()
            contentDescription = context.getString(R.string.desc_alternates)
        }
        for (option in options) {
            bar.addView(
                style.textButton(option, KeyKind.NORMAL, style.settings.textSizeSp.toFloat()).apply {
                    setOnClickListener {
                        dismissPopup()
                        host.onTextChosen(option)
                    }
                },
                LinearLayout.LayoutParams(cellW, cellH),
            )
        }

        val anchorLoc = IntArray(2).also { anchor.getLocationInWindow(it) }
        val rootLoc = IntArray(2).also { getLocationInWindow(it) }
        val anchorX = anchorLoc[0] - rootLoc[0]
        val anchorY = anchorLoc[1] - rootLoc[1]
        val left = (anchorX + cellW / 2 - barW / 2).coerceIn(0, maxOf(0, width - barW))
        val top = (anchorY - barH).coerceAtLeast(0)

        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(bar, LayoutParams(barW, barH).apply {
            leftMargin = left
            topMargin = top
        })
        popupViews = listOf(scrim, bar)
        bar.getChildAt(0)?.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED)
    }

    private fun dismissPopup() {
        popupViews.forEach { removeView(it) }
        popupViews = emptyList()
    }
}
