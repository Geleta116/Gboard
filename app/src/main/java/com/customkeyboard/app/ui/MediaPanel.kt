package com.customkeyboard.app.ui

import android.content.Context
import android.graphics.drawable.Animatable
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.customkeyboard.app.R
import com.customkeyboard.app.core.KeyKind
import com.customkeyboard.app.core.MediaError
import com.customkeyboard.app.core.MediaItem
import com.customkeyboard.app.core.MediaKind
import com.customkeyboard.app.core.MediaResult

/** GIF or sticker browser backed by GIPHY. */
class MediaPanel(
    context: Context,
    style: KeyboardStyle,
    host: KeyboardHost,
    deps: PanelDeps,
    private val kind: MediaKind,
) : PanelView(context, style, host, deps) {

    private val chips = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val adapter = MediaAdapter()
    private val cellPx = style.dp(if (kind == MediaKind.GIF) GIF_CELL_DP else STICKER_CELL_DP)
    private val grid = GridView(context).apply {
        numColumns = if (kind == MediaKind.GIF) 3 else 4
        stretchMode = GridView.STRETCH_COLUMN_WIDTH
        horizontalSpacing = style.gapHalfPx * 2
        verticalSpacing = style.gapHalfPx * 2
        val pad = style.gapHalfPx * 2
        setPadding(pad, 0, pad, 0)
        clipToPadding = false
        adapter = this@MediaPanel.adapter
        setOnItemClickListener { _, _, position, _ -> host.onMediaChosen(kind, this@MediaPanel.adapter.getItem(position)) }
    }
    private val progress = ProgressBar(context)
    private val statusBox = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = android.view.Gravity.CENTER
    }
    private val status = statusText()
    private val statusAction = Button(context)
    private val footer = TextView(context).apply {
        gravity = android.view.Gravity.CENTER
        setTextColor(style.palette.keyText)
        textSize = 12f
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }

    private var query: String? = null
    private var requestId = 0
    private var loaded = false
    private val categories = context.resources.getStringArray(
        if (kind == MediaKind.GIF) R.array.gif_categories else R.array.sticker_categories,
    ).toList()

    override val view: View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(
            HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(chips)
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, style.dp(CHIP_ROW_DP)),
        )
        statusBox.addView(status)
        statusBox.addView(statusAction, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        addView(
            FrameLayout(context).apply {
                addView(grid)
                addView(progress, FrameLayout.LayoutParams(style.dp(40), style.dp(40), android.view.Gravity.CENTER))
                addView(statusBox)
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        addView(bottomBar(footer), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, style.rowHeightPx))
        resetFooter()
        buildChips()
    }

    override fun onShown() {
        if (!loaded) load()
    }

    override fun onHidden() {
        for (i in 0 until grid.childCount) ((grid.getChildAt(i) as? ImageView)?.drawable as? Animatable)?.stop()
    }

    fun search(newQuery: String?) {
        query = newQuery?.trim()?.ifEmpty { null }
        buildChips()
        load()
    }

    /** Short status line in the footer (e.g. "Sending…"); null restores the attribution. */
    fun showFooterMessage(text: String?) {
        if (text == null) resetFooter() else footer.text = text
    }

    private fun resetFooter() {
        footer.setText(R.string.powered_by_giphy)
    }

    private fun load() {
        val apiKey = deps.giphyApiKey()
        val id = ++requestId
        showLoading()
        deps.giphy.fetch(kind, query, apiKey) { result ->
            if (id != requestId) return@fetch // a newer request replaced this one
            when (result) {
                is MediaResult.Success -> {
                    loaded = true
                    if (result.items.isEmpty()) {
                        showStatus(context.getString(R.string.media_empty), null, null)
                    } else {
                        showGrid(result.items)
                    }
                }
                is MediaResult.Failure -> showError(result.error)
            }
        }
    }

    private fun showError(error: MediaError) {
        when (error) {
            MediaError.NO_KEY -> showStatus(
                context.getString(R.string.media_no_key), context.getString(R.string.media_open_settings),
            ) { deps.openSettings() }
            MediaError.INVALID_KEY -> showStatus(
                context.getString(R.string.media_invalid_key), context.getString(R.string.media_open_settings),
            ) { deps.openSettings() }
            MediaError.RATE_LIMITED -> showStatus(
                context.getString(R.string.media_rate_limited), context.getString(R.string.media_retry),
            ) { load() }
            MediaError.NETWORK, MediaError.BAD_RESPONSE -> showStatus(
                context.getString(R.string.media_network_error), context.getString(R.string.media_retry),
            ) { load() }
        }
    }

    private fun showLoading() {
        grid.visibility = View.GONE
        statusBox.visibility = View.GONE
        progress.visibility = View.VISIBLE
    }

    private fun showGrid(items: List<MediaItem>) {
        progress.visibility = View.GONE
        statusBox.visibility = View.GONE
        grid.visibility = View.VISIBLE
        adapter.items = items
        grid.setSelection(0)
    }

    private fun showStatus(text: String, actionLabel: String?, action: (() -> Unit)?) {
        progress.visibility = View.GONE
        grid.visibility = View.GONE
        statusBox.visibility = View.VISIBLE
        status.text = text
        statusAction.visibility = if (actionLabel == null) View.GONE else View.VISIBLE
        statusAction.text = actionLabel
        statusAction.setOnClickListener { action?.invoke() }
    }

    private fun buildChips() {
        chips.removeAllViews()
        val searchLabel = query?.let { "✕  $it" } ?: context.getString(
            if (kind == MediaKind.GIF) R.string.search_gifs else R.string.search_stickers,
        )
        addChip("🔍  $searchLabel", selected = query != null) {
            if (query != null) search(null) else host.onSearchStart(kind)
        }.contentDescription = if (query != null) context.getString(R.string.search_clear, query) else searchLabel
        categories.forEachIndexed { index, label ->
            val term = if (index == 0) null else label
            addChip(label, selected = term == query && (index == 0 || query != null)) { search(term) }
        }
    }

    private fun addChip(label: String, selected: Boolean, onClick: () -> Unit): TextView {
        val chip = style.textButton(label, KeyKind.SPECIAL, CHIP_TEXT_SP).apply {
            background = style.pressable(style.palette.specialKey, style.palette.accentKey, 16)
            isSelected = selected
            if (selected) setTextColor(style.palette.accentText)
            val pad = style.dp(14)
            setPadding(pad, 0, pad, 0)
            setOnClickListener { onClick() }
        }
        chips.addView(
            chip,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, style.dp(32)).apply {
                val m = style.dp(4)
                setMargins(m, m, m, m)
            },
        )
        return chip
    }

    private inner class MediaAdapter : BaseAdapter() {
        var items: List<MediaItem> = emptyList()
            set(value) {
                field = value
                notifyDataSetChanged()
            }

        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val cell = convertView as? ImageView ?: ImageView(context).apply {
                scaleType = if (kind == MediaKind.GIF) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
                background = style.rounded(if (kind == MediaKind.GIF) style.palette.key else KeyboardStyle.TRANSPARENT)
                clipToOutline = true
                layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, cellPx)
            }
            val item = items[position]
            cell.contentDescription = item.title.ifBlank { context.getString(if (kind == MediaKind.GIF) R.string.tb_gif else R.string.tb_sticker) }
            deps.mediaLoader.load(item.previewUrl, cell, cellPx * 2)
            return cell
        }
    }

    private companion object {
        const val GIF_CELL_DP = 96
        const val STICKER_CELL_DP = 80
        const val CHIP_ROW_DP = 42
        const val CHIP_TEXT_SP = 14f
    }
}
