package com.customkeyboard.app

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Paint
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo
import android.view.inputmethod.InputMethodManager
import com.customkeyboard.app.core.AmharicComposer
import com.customkeyboard.app.core.ClipboardHistory
import com.customkeyboard.app.core.EditorRules
import com.customkeyboard.app.core.EmojiCatalog
import com.customkeyboard.app.core.EmojiCategory
import com.customkeyboard.app.core.EnterKey
import com.customkeyboard.app.core.EnterKeyResolver
import com.customkeyboard.app.core.EnterType
import com.customkeyboard.app.core.Ethiopic
import com.customkeyboard.app.core.GiphyApi
import com.customkeyboard.app.core.KeyAction
import com.customkeyboard.app.core.KeyPressGate
import com.customkeyboard.app.core.KeyboardLanguage
import com.customkeyboard.app.core.KeyboardLayout
import com.customkeyboard.app.core.KeyboardLayouts
import com.customkeyboard.app.core.KeyboardPalettes
import com.customkeyboard.app.core.KeyboardSettings
import com.customkeyboard.app.core.MediaItem
import com.customkeyboard.app.core.MediaKind
import com.customkeyboard.app.core.RecentList
import com.customkeyboard.app.core.ShiftMode
import com.customkeyboard.app.core.ShiftState
import com.customkeyboard.app.core.Suggestions
import com.customkeyboard.app.core.TextRules
import com.customkeyboard.app.core.WordDictionary
import com.customkeyboard.app.media.GiphyClient
import com.customkeyboard.app.media.MediaLoader
import com.customkeyboard.app.media.MediaProvider
import com.customkeyboard.app.ui.EditAction
import com.customkeyboard.app.ui.KeyboardHost
import com.customkeyboard.app.ui.KeyboardRootView
import com.customkeyboard.app.ui.KeyboardStyle
import com.customkeyboard.app.ui.KeyboardUiState
import com.customkeyboard.app.ui.LetterForms
import com.customkeyboard.app.ui.Panel
import com.customkeyboard.app.ui.PanelDeps
import com.customkeyboard.app.ui.SearchState
import com.customkeyboard.app.ui.ToolbarAction
import java.io.IOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CustomKeyboardService : InputMethodService(), KeyboardHost, PanelDeps {

    private lateinit var store: SettingsStore
    private lateinit var stateStore: KeyboardStateStore
    private var settings = KeyboardSettings()
    private val clock = { SystemClock.uptimeMillis() }
    private val gate = KeyPressGate(clock)
    private val shift = ShiftState(clock)
    private val main = Handler(Looper.getMainLooper())
    private val executor: ExecutorService = Executors.newFixedThreadPool(WORKER_THREADS)

    override val giphy = GiphyClient(executor)
    override val mediaLoader = MediaLoader(executor)

    private var layout: KeyboardLayout = KeyboardLayouts.LETTERS_WITH_NUMBER_ROW
    private var panel: Panel? = null
    private var search: SearchState? = null
    private var selecting = false
    private var suggestions: List<String> = emptyList()
    private var letterForms: LetterForms? = null
    /** The language chosen with the language key; see [activeLanguage]. */
    private var language = KeyboardLanguage.ENGLISH
    /** The Amharic letter just typed, which a following vowel may change; null otherwise. */
    private var amharicPrevious: Char? = null
    private var root: KeyboardRootView? = null

    private val clipboardHistory = ClipboardHistory()
    private var recentEmojis: List<String> = emptyList()
    private var dictionary: WordDictionary? = null
    private var emojiCategories: List<EmojiCategory>? = null
    private var lastSpaceAt: Long? = null
    /** Incremented per editor so async work (GIF downloads) never lands in a different field. */
    private var inputGeneration = 0
    private var sendingMedia = false

    // Held in a field: SharedPreferences keeps only a weak reference to listeners.
    private val settingsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        applySettings(store.load())
    }
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { captureClipboard() }

    override fun onCreate() {
        super.onCreate()
        store = SettingsStore(this)
        stateStore = KeyboardStateStore(this)
        settings = store.load()
        gate.minIntervalMs = settings.keyPressDelayMs.toLong()
        recentEmojis = stateStore.recentEmojis()
        language = stateStore.language()
        store.registerListener(settingsListener)
        getSystemService(ClipboardManager::class.java).addPrimaryClipChangedListener(clipListener)
        loadAssets()
    }

    override fun onDestroy() {
        store.unregisterListener(settingsListener)
        getSystemService(ClipboardManager::class.java).removePrimaryClipChangedListener(clipListener)
        executor.shutdownNow()
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val view = KeyboardRootView(this, this, this)
        view.setOnApplyWindowInsetsListener { v, insets ->
            (v as KeyboardRootView).bottomInsetPx = navigationBarInset(insets)
            insets
        }
        view.applyStyle(buildStyle())
        root = view
        render()
        return view
    }

    override fun onStartInput(attribute: EditorInfo, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        if (!restarting) inputGeneration++
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        layout = EditorRules.layoutFor(info.inputType, lettersLayout())
        amharicPrevious = null
        panel = null
        search = null
        selecting = false
        lastSpaceAt = null
        gate.reset()
        shift.reset()
        refreshAutoCaps()
        refreshSuggestions()
        render()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        root?.stopRepeats()
        super.onFinishInputView(finishingInput)
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (search != null) return
        refreshAutoCaps()
        refreshSuggestions()
        render()
    }

    // region KeyboardHost

    override fun onKeyPressed(action: KeyAction, pressedAt: Long): Boolean {
        if (KeyPressGate.appliesTo(action) && !gate.tryAccept(pressedAt)) return false
        feedback(action)
        val activeSearch = search
        if (activeSearch != null && handleSearchKey(action, activeSearch)) return true
        if (action !is KeyAction.Phonetic && action != KeyAction.Shift) amharicPrevious = null
        when (action) {
            is KeyAction.Text -> commitTyped(action.value)
            is KeyAction.Phonetic -> commitPhonetic(action.code)
            KeyAction.Space -> typeSpace()
            KeyAction.Delete -> deleteBackward()
            KeyAction.Enter -> performEnter()
            KeyAction.Shift -> shift.onShiftTapped()
            KeyAction.ToLetters -> layout = lettersLayout()
            KeyAction.ToSymbols -> layout = KeyboardLayouts.SYMBOLS
            KeyAction.ToMoreSymbols -> layout = KeyboardLayouts.MORE_SYMBOLS
            KeyAction.OpenEmoji -> panel = Panel.EMOJI
            KeyAction.SwitchKeyboard -> showKeyboardPicker()
            KeyAction.SwitchLanguage -> switchLanguage()
        }
        render()
        return true
    }

    override fun onDeleteRepeat() {
        val activeSearch = search
        if (activeSearch != null) {
            search = activeSearch.copy(query = TextRules.dropLastCodePoint(activeSearch.query))
            render()
        } else {
            deleteBackward()
        }
    }

    override fun onTextChosen(text: String) {
        if (!gate.tryAccept()) return
        feedback(null)
        val activeSearch = search
        if (activeSearch != null) {
            search = activeSearch.copy(query = (activeSearch.query + text).take(GiphyApi.MAX_QUERY_LENGTH))
        } else {
            amharicPrevious = null
            commitTyped(text)
        }
        render()
    }

    override fun onEmojiChosen(emoji: String) {
        if (!gate.tryAccept()) return
        feedback(null)
        currentInputConnection?.commitText(emoji, 1) ?: return
        lastSpaceAt = null
        amharicPrevious = null
        recentEmojis = RecentList.push(recentEmojis, emoji, MAX_RECENT_EMOJIS)
        stateStore.saveRecentEmojis(recentEmojis)
    }

    override fun onSuggestionChosen(word: String) {
        if (!gate.tryAccept()) return
        feedback(null)
        val ic = currentInputConnection ?: return
        val typed = TextRules.currentWord(ic.getTextBeforeCursor(TextRules.MAX_WORD_LOOKBACK, 0) ?: "")
        ic.beginBatchEdit()
        if (typed.isNotEmpty()) ic.deleteSurroundingText(typed.length, 0)
        ic.commitText("$word ", 1)
        ic.endBatchEdit()
        lastSpaceAt = clock()
        amharicPrevious = null
    }

    override fun onLetterFormChosen(form: String) {
        if (!gate.tryAccept()) return
        feedback(null)
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(1, 0)?.singleOrNull() ?: return
        // The strip may be stale if the text changed since it was drawn; only swap a matching letter.
        if (form !in Ethiopic.family(before)) return
        ic.beginBatchEdit()
        ic.deleteSurroundingText(1, 0)
        ic.commitText(form, 1)
        ic.endBatchEdit()
        lastSpaceAt = null
        amharicPrevious = form.single()
        // Swapping one letter for another leaves the cursor where it was, so no selection
        // update arrives to refresh the strip.
        refreshSuggestions()
        render()
    }

    override fun onClipChosen(text: String) {
        amharicPrevious = null
        currentInputConnection?.commitText(text, 1)
    }

    override fun onCursorMove(steps: Int) {
        amharicPrevious = null
        val code = if (steps < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        repeat(kotlin.math.abs(steps)) { sendKey(code, 0) }
    }

    override fun onEditAction(action: EditAction) {
        val ic = currentInputConnection ?: return
        amharicPrevious = null
        val selectMeta = if (selecting) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0
        when (action) {
            EditAction.LEFT -> sendKey(KeyEvent.KEYCODE_DPAD_LEFT, selectMeta)
            EditAction.RIGHT -> sendKey(KeyEvent.KEYCODE_DPAD_RIGHT, selectMeta)
            EditAction.UP -> sendKey(KeyEvent.KEYCODE_DPAD_UP, selectMeta)
            EditAction.DOWN -> sendKey(KeyEvent.KEYCODE_DPAD_DOWN, selectMeta)
            EditAction.HOME -> sendKey(KeyEvent.KEYCODE_MOVE_HOME, selectMeta)
            EditAction.END -> sendKey(KeyEvent.KEYCODE_MOVE_END, selectMeta)
            EditAction.SELECT -> selecting = !selecting
            EditAction.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
            EditAction.COPY -> ic.performContextMenuAction(android.R.id.copy)
            EditAction.CUT -> ic.performContextMenuAction(android.R.id.cut)
            EditAction.PASTE -> ic.performContextMenuAction(android.R.id.paste)
            EditAction.UNDO -> sendKey(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON)
        }
        feedback(null)
        render()
    }

    override fun onToolbarAction(action: ToolbarAction) {
        fun toggle(target: Panel) {
            panel = if (panel == target) null else target
            search = null
            selecting = false
        }
        when (action) {
            ToolbarAction.EMOJI -> toggle(Panel.EMOJI)
            ToolbarAction.GIF -> toggle(Panel.GIF)
            ToolbarAction.STICKER -> toggle(Panel.STICKER)
            ToolbarAction.CLIPBOARD -> {
                captureClipboard()
                toggle(Panel.CLIPBOARD)
            }
            ToolbarAction.EDIT -> toggle(Panel.EDIT)
            ToolbarAction.VOICE -> startVoiceInput()
            ToolbarAction.SWITCH_KEYBOARD -> showKeyboardPicker()
            ToolbarAction.SETTINGS -> openSettings()
        }
        render()
    }

    override fun onMediaChosen(kind: MediaKind, item: MediaItem) {
        val info = currentInputEditorInfo ?: return
        if (sendingMedia) return
        if (!acceptsGif(info)) {
            root?.showMediaMessage(kind, getString(R.string.media_not_supported))
            return
        }
        sendingMedia = true
        root?.showMediaMessage(kind, getString(R.string.media_sending))
        val generation = inputGeneration
        executor.execute {
            val file = try {
                MediaProvider.save(this, kind.name.lowercase(), item.id, mediaLoader.download(item.sendUrl))
            } catch (e: IOException) {
                Log.w(TAG, "Media download failed: ${e.javaClass.simpleName}")
                null
            }
            main.post {
                sendingMedia = false
                if (generation != inputGeneration) return@post // the user moved to another field
                val ic = currentInputConnection
                val sent = file != null && ic != null && ic.commitContent(
                    InputContentInfo(
                        MediaProvider.uriFor(this, file),
                        ClipDescription(item.title.ifBlank { kind.name }, arrayOf(MediaProvider.MIME_GIF)),
                    ),
                    InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                    null,
                )
                root?.showMediaMessage(
                    kind,
                    when {
                        sent -> null
                        file == null -> getString(R.string.media_send_failed)
                        else -> getString(R.string.media_not_supported)
                    },
                )
            }
        }
    }

    override fun onSearchStart(kind: MediaKind) {
        search = SearchState(kind, "")
        panel = null
        layout = KeyboardLayouts.letters(settings.numberRow)
        shift.reset()
        render()
    }

    override fun onSearchCancel() {
        val activeSearch = search ?: return
        search = null
        panel = if (activeSearch.kind == MediaKind.GIF) Panel.GIF else Panel.STICKER
        render()
    }

    override fun closePanel() {
        panel = null
        selecting = false
        layout = EditorRules.layoutFor(currentInputEditorInfo?.inputType ?: 0, lettersLayout())
        refreshSuggestions()
        render()
    }

    override fun showKeyboardPicker() {
        getSystemService(InputMethodManager::class.java).showInputMethodPicker()
    }

    // endregion

    // region PanelDeps

    override fun giphyApiKey() = settings.giphyApiKey

    override fun emojiCatalog() = emojiCategories

    override fun recentEmojis() = recentEmojis

    override fun clipboardEntries() = clipboardHistory.entries

    override fun clearClipboard() = clipboardHistory.clear()

    override fun openSettings() {
        requestHideSelf(0)
        startActivity(Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // endregion

    /** Search mode routes typing into the GIF/sticker query. Returns false for keys handled normally. */
    private fun handleSearchKey(action: KeyAction, active: SearchState): Boolean {
        val query = when (action) {
            is KeyAction.Text -> active.query + if (shift.mode != ShiftMode.OFF) action.value.uppercase() else action.value
            KeyAction.Space -> "${active.query} "
            KeyAction.Delete -> TextRules.dropLastCodePoint(active.query)
            KeyAction.Enter -> {
                search = null
                panel = if (active.kind == MediaKind.GIF) Panel.GIF else Panel.STICKER
                render()
                root?.runMediaSearch(active.kind, active.query)
                return true
            }
            KeyAction.OpenEmoji, KeyAction.SwitchKeyboard, KeyAction.SwitchLanguage, is KeyAction.Phonetic -> return true
            else -> return false
        }
        if (action is KeyAction.Text) shift.onCharacterTyped()
        search = active.copy(query = query.take(GiphyApi.MAX_QUERY_LENGTH))
        render()
        return true
    }

    private fun applySettings(newSettings: KeyboardSettings) {
        settings = newSettings
        gate.minIntervalMs = newSettings.keyPressDelayMs.toLong()
        if (layout.language != null && search == null) layout = lettersLayout()
        root?.applyStyle(buildStyle())
        refreshSuggestions()
        render()
    }

    private fun buildStyle() = KeyboardStyle(
        this, settings, KeyboardPalettes.forTheme(settings.theme, isSystemDark()),
    )

    private fun render() {
        val view = root ?: return
        val enterKey = if (search != null) EnterKey(EnterType.SEARCH, null)
        else EnterKeyResolver.resolve(currentInputEditorInfo?.imeOptions ?: 0)
        // Amharic has no capitals: while shift is on, its second set of letters is shown instead.
        val shown = if (layout.language == KeyboardLanguage.AMHARIC && shift.mode != ShiftMode.OFF) {
            lettersLayout(shifted = true)
        } else {
            layout
        }
        val typing = panel == null && search == null
        view.render(
            KeyboardUiState(
                layout = shown,
                shiftMode = shift.mode,
                enterKey = enterKey,
                panel = panel,
                search = search,
                suggestions = if (typing) suggestions else emptyList(),
                selecting = selecting,
                letterForms = if (typing) letterForms else null,
            ),
        )
    }

    /**
     * The language to type in: English unless Amharic is turned on, and always English in
     * passwords, email addresses and web addresses.
     */
    private fun activeLanguage(): KeyboardLanguage {
        val latinOnly = EditorRules.isLatinOnly(currentInputEditorInfo?.inputType ?: 0)
        return if (settings.amharic && !latinOnly) language else KeyboardLanguage.ENGLISH
    }

    private fun lettersLayout(shifted: Boolean = false): KeyboardLayout {
        val languageKey = settings.amharic && !EditorRules.isLatinOnly(currentInputEditorInfo?.inputType ?: 0)
        return KeyboardLayouts.letters(settings.numberRow, activeLanguage(), shifted, languageKey)
    }

    private fun switchLanguage() {
        language = if (language == KeyboardLanguage.ENGLISH) KeyboardLanguage.AMHARIC else KeyboardLanguage.ENGLISH
        stateStore.saveLanguage(language)
        layout = lettersLayout()
        shift.reset()
        refreshAutoCaps()
        refreshSuggestions()
    }

    private fun commitPhonetic(code: Char) {
        val ic = currentInputConnection ?: return
        // Only change a letter this keyboard just typed and that is still right before the cursor.
        val previous = amharicPrevious?.takeIf { prev ->
            ic.getSelectedText(0).isNullOrEmpty() && ic.getTextBeforeCursor(1, 0)?.singleOrNull() == prev
        }
        val step = AmharicComposer.type(code, previous)
        if (step.replacePrevious) {
            ic.beginBatchEdit()
            ic.deleteSurroundingText(1, 0)
            ic.commitText(step.char.toString(), 1)
            ic.endBatchEdit()
        } else {
            ic.commitText(step.char.toString(), 1)
        }
        amharicPrevious = step.char
        shift.onCharacterTyped()
        lastSpaceAt = null
        // A replaced letter leaves the cursor in place, so no selection update refreshes the strip.
        if (step.replacePrevious) refreshSuggestions()
    }

    private fun commitTyped(text: String) {
        val ic = currentInputConnection ?: return
        val output = if (layout.shiftable && shift.mode != ShiftMode.OFF) text.uppercase() else text
        ic.commitText(output, 1)
        shift.onCharacterTyped()
        lastSpaceAt = null
    }

    private fun typeSpace() {
        val ic = currentInputConnection ?: return
        val now = clock()
        val before = ic.getTextBeforeCursor(2, 0) ?: ""
        val sinceLastSpace = lastSpaceAt?.let { now - it }
        val allowPeriod = settings.doubleSpacePeriod &&
            EditorRules.allowsSuggestions(currentInputEditorInfo?.inputType ?: 0)
        if (allowPeriod && TextRules.shouldInsertPeriod(before, sinceLastSpace, TextRules.DOUBLE_SPACE_WINDOW_MS)) {
            ic.beginBatchEdit()
            ic.deleteSurroundingText(1, 0)
            ic.commitText(if (layout.language == KeyboardLanguage.AMHARIC) "። " else ". ", 1)
            ic.endBatchEdit()
            lastSpaceAt = null
        } else {
            ic.commitText(" ", 1)
            lastSpaceAt = now
        }
        shift.onCharacterTyped()
    }

    private fun deleteBackward() {
        val ic = currentInputConnection ?: return
        lastSpaceAt = null
        if (currentInputEditorInfo?.inputType == InputType.TYPE_NULL) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            return
        }
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingTextInCodePoints(1, 0)
        }
    }

    private fun performEnter() {
        val ic = currentInputConnection ?: return
        lastSpaceAt = null
        val action = EnterKeyResolver.resolve(currentInputEditorInfo?.imeOptions ?: 0).editorAction
        if (action != null) {
            ic.performEditorAction(action)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    private fun sendKey(code: Int, meta: Int) {
        val ic = currentInputConnection ?: return
        val time = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_DOWN, code, 0, meta))
        ic.sendKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_UP, code, 0, meta))
    }

    private fun feedback(action: KeyAction?) {
        if (settings.vibrate) root?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (settings.sound) {
            val effect = when (action) {
                KeyAction.Delete -> AudioManager.FX_KEYPRESS_DELETE
                KeyAction.Space -> AudioManager.FX_KEYPRESS_SPACEBAR
                KeyAction.Enter -> AudioManager.FX_KEYPRESS_RETURN
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            getSystemService(AudioManager::class.java).playSoundEffect(effect, -1f)
        }
    }

    private fun refreshAutoCaps() {
        val info = currentInputEditorInfo ?: return
        val ic = currentInputConnection ?: return
        // Amharic has no capital letters, so it never turns shift on by itself.
        val capitalize = layout.language != KeyboardLanguage.AMHARIC &&
            EditorRules.isText(info.inputType) && ic.getCursorCapsMode(info.inputType) != 0
        shift.applyAutoCaps(capitalize)
    }

    private fun refreshSuggestions() {
        letterForms = if (layout.language == KeyboardLanguage.AMHARIC) {
            val before = currentInputConnection?.getTextBeforeCursor(1, 0)?.singleOrNull()
            before?.let { c -> Ethiopic.family(c).takeIf { it.isNotEmpty() }?.let { LetterForms(c.toString(), it) } }
        } else {
            null
        }
        val info = currentInputEditorInfo
        val dict = dictionary
        val ic = currentInputConnection
        suggestions = if (!settings.suggestions || info == null || dict == null || ic == null ||
            layout.language == KeyboardLanguage.AMHARIC || !EditorRules.allowsSuggestions(info.inputType)
        ) {
            emptyList()
        } else {
            val typed = TextRules.currentWord(ic.getTextBeforeCursor(TextRules.MAX_WORD_LOOKBACK, 0) ?: "")
            Suggestions.build(typed, dict)
        }
    }

    private fun captureClipboard() {
        val clip = getSystemService(ClipboardManager::class.java).primaryClip ?: return
        val sensitive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            clip.description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) == true
        if (sensitive || clip.itemCount == 0) return
        val text = clip.getItemAt(0).text?.toString() ?: return
        clipboardHistory.add(text)
        root?.onClipboardChanged()
    }

    /** Switches to an enabled voice-typing service, preferring one built only for voice. */
    private fun startVoiceInput() {
        val imm = getSystemService(InputMethodManager::class.java)
        val candidates = imm.enabledInputMethodList
            .filter { it.packageName != packageName }
            .map { it to imm.getEnabledInputMethodSubtypeList(it, true).firstOrNull { s -> s.mode == "voice" } }
            .filter { (info, subtype) -> subtype != null || info.id.contains("voice", ignoreCase = true) }
        // A dedicated voice service hands control back when it is done; a full keyboard that
        // merely has a voice subtype (such as Google's) would stay selected instead.
        val choice = candidates.firstOrNull { (info, _) -> info.id.contains("voice", ignoreCase = true) }
            ?: candidates.firstOrNull()
        if (choice != null) {
            val (info, voiceSubtype) = choice
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                switchInputMethod(info.id, voiceSubtype)
            } else {
                val token = window.window?.attributes?.token ?: return
                @Suppress("DEPRECATION")
                imm.setInputMethodAndSubtype(token, info.id, voiceSubtype)
            }
            return
        }
        root?.showMessage(getString(R.string.voice_unavailable))
    }

    private fun acceptsGif(info: EditorInfo): Boolean =
        info.contentMimeTypes?.any { ClipDescription.compareMimeTypes(MediaProvider.MIME_GIF, it) } == true

    private fun loadAssets() {
        executor.execute {
            MediaProvider.pruneOld(this, System.currentTimeMillis())
            val words = try {
                assets.open(WORDS_ASSET).bufferedReader().useLines { lines -> lines.toList() }
            } catch (e: IOException) {
                Log.e(TAG, "Word list missing; suggestions disabled", e)
                null
            }
            val dict = words?.let { WordDictionary(it) }
            main.post {
                dictionary = dict
                refreshSuggestions()
                render()
            }
        }
        executor.execute {
            val paint = Paint()
            val categories = try {
                assets.open(EMOJI_ASSET).bufferedReader().useLines { lines ->
                    EmojiCatalog.parse(lines) { paint.hasGlyph(it) }
                }
            } catch (e: IOException) {
                Log.e(TAG, "Emoji list missing", e)
                emptyList()
            }
            main.post {
                emojiCategories = categories
                root?.onEmojiCatalogReady()
            }
        }
    }

    private fun isSystemDark(): Boolean =
        resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    /**
     * Space to leave for the system navigation bar. With gesture navigation, the keyboard's own
     * back/switcher bar is reported to the keyboard as a caption bar, so both types are counted.
     */
    private fun navigationBarInset(insets: WindowInsets): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            insets.getInsets(WindowInsets.Type.navigationBars() or WindowInsets.Type.captionBar()).bottom
        } else {
            @Suppress("DEPRECATION")
            insets.systemWindowInsetBottom
        }

    private companion object {
        const val TAG = "GboardService"
        const val WORKER_THREADS = 4
        const val MAX_RECENT_EMOJIS = 40
        const val WORDS_ASSET = "words.txt"
        const val EMOJI_ASSET = "emoji.txt"
    }
}
