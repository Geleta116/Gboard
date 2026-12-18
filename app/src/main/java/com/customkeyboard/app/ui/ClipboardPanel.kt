package com.customkeyboard.app.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import com.customkeyboard.app.R
import com.customkeyboard.app.core.KeyKind

class ClipboardPanel(context: Context, style: KeyboardStyle, host: KeyboardHost, deps: PanelDeps) :
    PanelView(context, style, host, deps) {

    private val handler = Handler(Looper.getMainLooper())
    private val adapter = ClipAdapter()
    private val list = ListView(context).apply {
        divider = null
        dividerHeight = style.gapHalfPx * 2
        selector = style.pressable(KeyboardStyle.TRANSPARENT, style.palette.keyPressed)
        adapter = this@ClipboardPanel.adapter
        val pad = style.gapHalfPx * 2
        setPadding(pad, pad, pad, pad)
        clipToPadding = false
        setOnItemClickListener { _, _, position, _ -> host.onClipChosen(this@ClipboardPanel.adapter.getItem(position)) }
    }
    private val empty = statusText().apply { setText(R.string.clipboard_empty) }
    private var confirmingClear = false
    private val clearButton = style.textButton(context.getString(R.string.clipboard_clear), KeyKind.SPECIAL, 14f).apply {
        val pad = style.dp(14)
        setPadding(pad, 0, pad, 0)
        setOnClickListener { onClearTapped() }
    }

    override val view: View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val pad = style.dp(12)
                setPadding(pad, 0, style.dp(6), 0)
                addView(
                    TextView(context).apply {
                        setText(R.string.tb_clipboard)
                        setTextColor(style.palette.keyText)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) isAccessibilityHeading = true
                    },
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
                )
                addView(clearButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, style.dp(32)))
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, style.dp(42)),
        )
        addView(
            FrameLayout(context).apply {
                addView(list)
                addView(empty)
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        addView(bottomBar(null), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, style.rowHeightPx))
    }

    override fun onShown() = refresh()

    override fun onHidden() = resetClear()

    fun refresh() {
        val entries = deps.clipboardEntries()
        adapter.items = entries
        empty.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        list.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
        clearButton.visibility = if (entries.isEmpty()) View.INVISIBLE else View.VISIBLE
    }

    /** Clearing needs a second tap within a few seconds, to avoid accidental loss. */
    private fun onClearTapped() {
        if (!confirmingClear) {
            confirmingClear = true
            clearButton.setText(R.string.clipboard_clear_confirm)
            handler.postDelayed({ resetClear() }, CONFIRM_WINDOW_MS)
            return
        }
        resetClear()
        deps.clearClipboard()
        refresh()
    }

    private fun resetClear() {
        handler.removeCallbacksAndMessages(null)
        confirmingClear = false
        clearButton.setText(R.string.clipboard_clear)
    }

    private inner class ClipAdapter : BaseAdapter() {
        var items: List<String> = emptyList()
            set(value) {
                field = value
                notifyDataSetChanged()
            }

        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val cell = convertView as? TextView ?: TextView(context).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(style.palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = style.typeface
                background = style.rounded(style.palette.key)
                val pad = style.dp(12)
                setPadding(pad, pad, pad, pad)
                layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            cell.text = items[position]
            return cell
        }
    }

    private companion object {
        const val CONFIRM_WINDOW_MS = 3_000L
    }
}
