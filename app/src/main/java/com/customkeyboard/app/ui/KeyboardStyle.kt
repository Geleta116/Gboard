package com.customkeyboard.app.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.ImageView
import android.widget.TextView
import com.customkeyboard.app.core.KeyKind
import com.customkeyboard.app.core.KeyboardLayout
import com.customkeyboard.app.core.KeyboardPalette
import com.customkeyboard.app.core.KeyboardSettings

/** Resolved visual values for the current settings and theme, shared by every keyboard view. */
class KeyboardStyle(val context: Context, val settings: KeyboardSettings, val palette: KeyboardPalette) {
    private val metrics = context.resources.displayMetrics

    val typeface: Typeface =
        Typeface.create(settings.font.familyName, if (settings.boldText) Typeface.BOLD else Typeface.NORMAL)
    val gapHalfPx = dp(settings.keyGapDp) / 2
    val keyHeightPx = dp(settings.keyHeightDp)
    val rowHeightPx = keyHeightPx + gapHalfPx * 2
    val topBarHeightPx = dp(TOP_BAR_HEIGHT_DP)
    val iconTint: ColorStateList = ColorStateList.valueOf(palette.keyText)

    fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), metrics).toInt()

    fun keysHeight(layout: KeyboardLayout) = layout.rows.size * rowHeightPx + gapHalfPx * 2

    fun colors(kind: KeyKind): Triple<Int, Int, Int> = when (kind) {
        KeyKind.NORMAL -> Triple(palette.key, palette.keyPressed, palette.keyText)
        KeyKind.SPECIAL -> Triple(palette.specialKey, palette.specialKeyPressed, palette.keyText)
        KeyKind.ACCENT -> Triple(palette.accentKey, palette.accentKeyPressed, palette.accentText)
    }

    fun rounded(color: Int, radiusDp: Int = KEY_CORNER_RADIUS_DP) = GradientDrawable().apply {
        cornerRadius = dp(radiusDp).toFloat()
        setColor(color)
    }

    /** Key fill for [kind], outlined in themes that have a [KeyboardPalette.keyBorder]. */
    fun keyBackground(kind: KeyKind): StateListDrawable {
        val (normal, pressed) = colors(kind)
        if (palette.keyBorder == 0 || kind == KeyKind.ACCENT) return pressable(normal, pressed)
        // A pressed key's outline lights up in the glow colour.
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), outlined(pressed, palette.glow))
            addState(intArrayOf(android.R.attr.state_selected), outlined(pressed, palette.glow))
            addState(intArrayOf(), outlined(normal, palette.keyBorder))
        }
    }

    private fun outlined(fill: Int, border: Int) = rounded(fill).apply { setStroke(dp(1), border) }

    /** Gives a key label the theme's neon glow, if it has one. Accent keys are solid and unlit. */
    fun applyGlow(view: TextView, kind: KeyKind) {
        if (palette.glow != 0 && kind != KeyKind.ACCENT) {
            view.setShadowLayer(dp(GLOW_RADIUS_DP).toFloat(), 0f, 0f, palette.glow)
        }
    }

    fun pressable(normal: Int, pressed: Int, radiusDp: Int = KEY_CORNER_RADIUS_DP) = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), rounded(pressed, radiusDp))
        addState(intArrayOf(android.R.attr.state_selected), rounded(pressed, radiusDp))
        addState(intArrayOf(), rounded(normal, radiusDp))
    }

    /** A key-like text button used by panels and the top bar. */
    fun textButton(text: CharSequence, kind: KeyKind, sizeSp: Float = settings.textSizeSp * SMALL_TEXT_SCALE) =
        TextView(context).apply {
            this.text = text
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
            typeface = this@KeyboardStyle.typeface
            setTextColor(colors(kind).third)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            background = keyBackground(kind)
            isClickable = true
        }

    fun icon(resId: Int, description: String) = ImageView(context).apply {
        setImageResource(resId)
        imageTintList = iconTint
        contentDescription = description
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        val pad = dp(ICON_PADDING_DP)
        setPadding(pad, pad, pad, pad)
        background = pressable(TRANSPARENT, palette.specialKeyPressed, radiusDp = TOP_BAR_HEIGHT_DP / 2)
        isClickable = true
    }

    companion object {
        const val TOP_BAR_HEIGHT_DP = 44
        const val KEY_CORNER_RADIUS_DP = 6
        const val ICON_PADDING_DP = 10
        const val SMALL_TEXT_SCALE = 0.68f
        const val TRANSPARENT = 0x00000000
        const val GLOW_RADIUS_DP = 6
    }
}
