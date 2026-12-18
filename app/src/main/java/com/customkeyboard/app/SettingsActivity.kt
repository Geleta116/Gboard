package com.customkeyboard.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.net.Uri
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.customkeyboard.app.core.EnterKeyResolver
import com.customkeyboard.app.core.FontOption
import com.customkeyboard.app.core.GiphyApi
import com.customkeyboard.app.core.KeyboardLanguage
import com.customkeyboard.app.core.KeyboardLayouts
import com.customkeyboard.app.core.KeyboardPalettes
import com.customkeyboard.app.core.KeyboardSettings
import com.customkeyboard.app.core.ShiftMode
import com.customkeyboard.app.core.ThemeOption
import com.customkeyboard.app.ui.KeyboardStyle

class SettingsActivity : Activity() {

    private lateinit var store: SettingsStore
    private lateinit var settings: KeyboardSettings
    private lateinit var preview: KeyboardView
    private lateinit var statusView: TextView
    private lateinit var themeSpinner: Spinner
    private lateinit var fontSpinner: Spinner
    private lateinit var boldSwitch: Switch
    private lateinit var giphyKeyField: EditText
    private lateinit var giphyStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        applySystemInsets(findViewById(android.R.id.content))
        store = SettingsStore(this)
        settings = store.load()

        statusView = findViewById(R.id.status)
        findViewById<Button>(R.id.enable_button).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        findViewById<Button>(R.id.switch_button).setOnClickListener {
            getSystemService(InputMethodManager::class.java).showInputMethodPicker()
        }
        findViewById<Button>(R.id.reset_button).setOnClickListener { confirmReset() }

        preview = KeyboardView(this, null)
        findViewById<FrameLayout>(R.id.preview_container).addView(
            preview,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )

        themeSpinner = findViewById(R.id.theme_spinner)
        themeSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            ThemeOption.entries.map { getString(it.labelRes) },
        ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        themeSpinner.onItemSelectedListener = onSelected { update(settings.copy(theme = ThemeOption.entries[it])) }

        fontSpinner = findViewById(R.id.font_spinner)
        fontSpinner.adapter = FontAdapter()
        fontSpinner.onItemSelectedListener = onSelected { update(settings.copy(font = FontOption.entries[it])) }

        boldSwitch = findViewById(R.id.bold_switch)
        boldSwitch.setOnCheckedChangeListener { _, checked -> update(settings.copy(boldText = checked)) }

        giphyKeyField = findViewById(R.id.giphy_key)
        giphyStatus = findViewById(R.id.giphy_status)
        findViewById<Button>(R.id.giphy_save).setOnClickListener { saveGiphyKey() }
        findViewById<Button>(R.id.giphy_get).setOnClickListener { openGiphyDeveloperSite() }

        bindControls()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // The keyboard picker is a dialog over this window, so onResume is not called after it.
        if (hasFocus) refreshStatus()
    }

    /** Pushes [settings] into every control and the preview. */
    private fun bindControls() {
        themeSpinner.setSelection(settings.theme.ordinal)
        fontSpinner.setSelection(settings.font.ordinal)
        boldSwitch.isChecked = settings.boldText
        bindSwitch(R.id.amharic_switch, settings.amharic) { settings.copy(amharic = it) }
        bindSwitch(R.id.number_row_switch, settings.numberRow) { settings.copy(numberRow = it) }
        bindSwitch(R.id.suggestions_switch, settings.suggestions) { settings.copy(suggestions = it) }
        bindSwitch(R.id.double_space_switch, settings.doubleSpacePeriod) { settings.copy(doubleSpacePeriod = it) }
        bindSwitch(R.id.vibrate_switch, settings.vibrate) { settings.copy(vibrate = it) }
        bindSwitch(R.id.sound_switch, settings.sound) { settings.copy(sound = it) }
        giphyKeyField.setText(settings.giphyApiKey)
        giphyKeyField.error = null
        giphyStatus.setText(if (settings.giphyApiKey.isEmpty()) R.string.giphy_key_missing else R.string.giphy_key_present)

        bindSlider(
            R.id.text_size, R.string.label_text_size, KeyboardSettings.TEXT_SIZE_RANGE, 1,
            settings.textSizeSp, { getString(R.string.value_sp, it) },
        ) { update(settings.copy(textSizeSp = it)) }
        bindSlider(
            R.id.key_height, R.string.label_key_height, KeyboardSettings.KEY_HEIGHT_RANGE, 1,
            settings.keyHeightDp, { getString(R.string.value_dp, it) },
        ) { update(settings.copy(keyHeightDp = it)) }
        bindSlider(
            R.id.key_gap, R.string.label_key_gap, KeyboardSettings.KEY_GAP_RANGE, 1,
            settings.keyGapDp, { getString(R.string.value_dp, it) },
        ) { update(settings.copy(keyGapDp = it)) }
        bindSlider(
            R.id.key_delay, R.string.label_key_delay, KeyboardSettings.KEY_PRESS_DELAY_RANGE,
            KeyboardSettings.KEY_PRESS_DELAY_STEP_MS, settings.keyPressDelayMs,
            { if (it == 0) getString(R.string.value_off) else getString(R.string.value_ms, it) },
        ) { update(settings.copy(keyPressDelayMs = it)) }

        renderPreview()
    }

    private fun bindSwitch(id: Int, checked: Boolean, change: (Boolean) -> KeyboardSettings) {
        val switch = findViewById<Switch>(id)
        switch.setOnCheckedChangeListener(null)
        switch.isChecked = checked
        switch.setOnCheckedChangeListener { _, isChecked -> update(change(isChecked)) }
    }

    private fun saveGiphyKey() {
        val key = giphyKeyField.text.toString().trim()
        if (key.isNotEmpty() && !GiphyApi.isValidKey(key)) {
            // Keep the typed text so it can be corrected.
            giphyKeyField.error = getString(R.string.giphy_key_invalid)
            giphyKeyField.requestFocus()
            return
        }
        giphyKeyField.error = null
        giphyKeyField.setText(key)
        update(settings.copy(giphyApiKey = key))
        giphyStatus.setText(if (key.isEmpty()) R.string.giphy_key_removed else R.string.giphy_key_saved)
    }

    private fun openGiphyDeveloperSite() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GIPHY_DEVELOPERS_URL)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    private fun bindSlider(
        rowId: Int,
        labelRes: Int,
        range: IntRange,
        step: Int,
        current: Int,
        format: (Int) -> String,
        onChange: (Int) -> Unit,
    ) {
        val row = findViewById<View>(rowId)
        val seekBar = row.findViewById<SeekBar>(R.id.slider)
        val valueView = row.findViewById<TextView>(R.id.slider_value)
        row.findViewById<TextView>(R.id.slider_label).setText(labelRes)

        fun show(value: Int) {
            val text = format(value)
            valueView.text = text
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) seekBar.stateDescription = text
        }

        seekBar.setOnSeekBarChangeListener(null)
        seekBar.max = (range.last - range.first) / step
        seekBar.progress = (current - range.first) / step
        show(current)
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                val value = range.first + progress * step
                show(value)
                if (fromUser) onChange(value)
            }

            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        })
    }

    private fun update(newSettings: KeyboardSettings) {
        if (newSettings == settings) return
        settings = newSettings
        store.save(newSettings)
        renderPreview()
    }

    private fun renderPreview() {
        val dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val style = KeyboardStyle(this, settings, KeyboardPalettes.forTheme(settings.theme, dark))
        preview.setBackgroundColor(style.palette.background)
        val layout = KeyboardLayouts.letters(
            settings.numberRow, KeyboardLanguage.ENGLISH, shifted = false, languageKey = settings.amharic,
        )
        preview.render(layout, style, ShiftMode.OFF, EnterKeyResolver.NEWLINE)
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle(R.string.reset_confirm_title)
            .setMessage(R.string.reset_confirm_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.reset_confirm_ok) { _, _ ->
                settings = KeyboardSettings(amharic = settings.amharic, giphyApiKey = settings.giphyApiKey)
                store.save(settings)
                bindControls()
                Toast.makeText(this, R.string.reset_done, Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun refreshStatus() {
        val imm = getSystemService(InputMethodManager::class.java)
        val enabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        val currentId = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        val selected = currentId?.startsWith("$packageName/") == true
        statusView.setText(
            when {
                !enabled -> R.string.status_not_enabled
                !selected -> R.string.status_enabled_not_selected
                else -> R.string.status_ready
            },
        )
    }

    /**
     * Pads the content area for the status/navigation bars and the on-screen keyboard. Needed because
     * edge-to-edge (Android 15+) ignores adjustResize, which would leave "Try it here" under the keyboard.
     * Padding the parent resizes the ScrollView, which then scrolls the focused field into view.
     */
    private fun applySystemInsets(root: View) {
        val base = intArrayOf(root.paddingLeft, root.paddingTop, root.paddingRight, root.paddingBottom)
        root.setOnApplyWindowInsetsListener { v, insets ->
            val left: Int
            val top: Int
            val right: Int
            val bottom: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                val ime = insets.getInsets(WindowInsets.Type.ime())
                left = bars.left
                top = bars.top
                right = bars.right
                bottom = maxOf(bars.bottom, ime.bottom)
            } else {
                @Suppress("DEPRECATION")
                insets.run {
                    left = systemWindowInsetLeft
                    top = systemWindowInsetTop
                    right = systemWindowInsetRight
                    bottom = systemWindowInsetBottom
                }
            }
            v.setPadding(base[0] + left, base[1] + top, base[2] + right, base[3] + bottom)
            insets
        }
    }

    private fun onSelected(onChange: (Int) -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) =
            onChange(position)

        override fun onNothingSelected(parent: AdapterView<*>) = Unit
    }

    private companion object {
        const val GIPHY_DEVELOPERS_URL = "https://developers.giphy.com/dashboard/"
    }

    /** Shows each font option in its own typeface. */
    private inner class FontAdapter : ArrayAdapter<String>(
        this@SettingsActivity,
        android.R.layout.simple_spinner_item,
        FontOption.entries.map { getString(it.labelRes) },
    ) {
        init {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
            styled(super.getView(position, convertView, parent), position)

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
            styled(super.getDropDownView(position, convertView, parent), position)

        private fun styled(view: View, position: Int): View {
            (view as TextView).typeface = Typeface.create(FontOption.entries[position].familyName, Typeface.NORMAL)
            return view
        }
    }
}
