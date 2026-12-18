package com.customkeyboard.app.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.customkeyboard.app.R
import com.customkeyboard.app.core.KeyKind

/** Cursor movement, selection and clipboard actions. */
class EditPanel(context: Context, style: KeyboardStyle, host: KeyboardHost, deps: PanelDeps) :
    PanelView(context, style, host, deps) {

    private lateinit var selectButton: TextView

    private val rows: List<List<Triple<EditAction, String, Int?>>> = listOf(
        listOf(
            Triple(EditAction.LEFT, "◀", R.string.edit_left),
            Triple(EditAction.UP, "▲", R.string.edit_up),
            Triple(EditAction.DOWN, "▼", R.string.edit_down),
            Triple(EditAction.RIGHT, "▶", R.string.edit_right),
        ),
        listOf(
            Triple(EditAction.HOME, context.getString(R.string.edit_home), null),
            Triple(EditAction.SELECT, context.getString(R.string.edit_select), null),
            Triple(EditAction.END, context.getString(R.string.edit_end), null),
            Triple(EditAction.SELECT_ALL, context.getString(R.string.edit_select_all), null),
        ),
        listOf(
            Triple(EditAction.COPY, context.getString(R.string.edit_copy), null),
            Triple(EditAction.CUT, context.getString(R.string.edit_cut), null),
            Triple(EditAction.PASTE, context.getString(R.string.edit_paste), null),
            Triple(EditAction.UNDO, context.getString(R.string.edit_undo), null),
        ),
    )

    override val view: View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val m = style.gapHalfPx
        setPadding(m, m, m, 0)
        for (row in rows) {
            val rowView = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            for ((action, label, descriptionRes) in row) {
                val button = style.textButton(label, KeyKind.NORMAL).apply {
                    if (descriptionRes != null) contentDescription = context.getString(descriptionRes)
                    setOnClickListener { host.onEditAction(action) }
                }
                if (action == EditAction.SELECT) selectButton = button
                rowView.addView(
                    button,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(m, m, m, m) },
                )
            }
            addView(rowView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        addView(bottomBar(null), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, style.rowHeightPx))
    }

    override fun update(state: KeyboardUiState) {
        // Text and selected state both change, so the mode is not shown by colour alone.
        selectButton.isSelected = state.selecting
        selectButton.text = context.getString(if (state.selecting) R.string.edit_selecting else R.string.edit_select)
        val (_, _, text) = style.colors(KeyKind.NORMAL)
        selectButton.setTextColor(text)
    }
}
