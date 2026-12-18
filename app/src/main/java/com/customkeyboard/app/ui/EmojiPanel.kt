package com.customkeyboard.app.ui

import android.content.Context
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.customkeyboard.app.R
import com.customkeyboard.app.core.KeyAction
import com.customkeyboard.app.core.KeyKind

class EmojiPanel(context: Context, style: KeyboardStyle, host: KeyboardHost, deps: PanelDeps) :
    PanelView(context, style, host, deps) {

    private val tabs = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val adapter = EmojiAdapter()
    private val grid = GridView(context).apply {
        numColumns = GridView.AUTO_FIT
        columnWidth = style.dp(CELL_DP)
        stretchMode = GridView.STRETCH_COLUMN_WIDTH
        selector = style.pressable(KeyboardStyle.TRANSPARENT, style.palette.keyPressed)
        adapter = this@EmojiPanel.adapter
        setOnItemClickListener { _, _, position, _ -> host.onEmojiChosen(this@EmojiPanel.adapter.getItem(position)) }
    }
    private val status = statusText()
    private var selectedTab = TAB_RECENT

    override val view: View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(
            HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(tabs)
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, style.dp(TAB_HEIGHT_DP)),
        )
        addView(
            FrameLayout(context).apply {
                addView(grid)
                addView(status)
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        val space = style.textButton(context.getString(R.string.key_space), KeyKind.NORMAL).apply {
            contentDescription = context.getString(R.string.desc_space)
            setOnClickListener { host.onKeyPressed(KeyAction.Space, SystemClock.uptimeMillis()) }
        }
        addView(bottomBar(space), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, style.rowHeightPx))
    }

    override fun onShown() {
        if (selectedTab == TAB_RECENT && deps.recentEmojis().isEmpty()) selectedTab = 0
        refresh()
    }

    /** Re-reads the catalog and recents; called when shown and when the catalog finishes loading. */
    fun refresh() {
        val categories = deps.emojiCatalog()
        tabs.removeAllViews()
        if (categories == null) {
            showStatus(context.getString(R.string.emoji_loading))
            return
        }
        addTab(TAB_RECENT, "🕘", context.getString(R.string.emoji_recent))
        categories.forEachIndexed { i, category -> addTab(i, category.icon, category.name) }
        val emojis = if (selectedTab == TAB_RECENT) deps.recentEmojis() else categories.getOrNull(selectedTab)?.emojis.orEmpty()
        if (emojis.isEmpty()) {
            showStatus(context.getString(R.string.emoji_recent_empty))
        } else {
            status.visibility = View.GONE
            grid.visibility = View.VISIBLE
            adapter.items = emojis
            grid.setSelection(0)
        }
    }

    private fun addTab(index: Int, icon: String, name: String) {
        val tab = TextView(context).apply {
            text = icon
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            contentDescription = name
            isSelected = index == selectedTab
            background = style.pressable(KeyboardStyle.TRANSPARENT, style.palette.specialKeyPressed, 20)
            setOnClickListener {
                selectedTab = index
                refresh()
            }
        }
        tabs.addView(tab, LinearLayout.LayoutParams(style.dp(TAB_WIDTH_DP), LinearLayout.LayoutParams.MATCH_PARENT))
    }

    private fun showStatus(text: String) {
        grid.visibility = View.GONE
        status.visibility = View.VISIBLE
        status.text = text
    }

    private inner class EmojiAdapter : BaseAdapter() {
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
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, style.dp(CELL_DP))
            }
            cell.text = items[position]
            return cell
        }
    }

    private companion object {
        const val TAB_RECENT = -1
        const val TAB_HEIGHT_DP = 40
        const val TAB_WIDTH_DP = 44
        const val CELL_DP = 46
    }
}
