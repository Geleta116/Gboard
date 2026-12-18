# GBOARD (Android keyboard)

An Android input method (keyboard). The app and keyboard are named **GBOARD**. That is close to
Google's trademarked "Gboard", so give it a different name before publishing it anywhere.

## Features

- **Toolbar** above the keys: emoji, GIFs, stickers, clipboard, text editing, voice typing,
  switch keyboard, settings. While you type, the toolbar shows word suggestions instead.
- **Emoji**: about 1,900 emoji in 9 categories plus recently used. Emoji the phone can't draw are hidden.
- **GIFs and stickers** from GIPHY: trending, categories and search. They are sent as images to apps
  that accept them (messaging apps); other apps get a short notice. They need your own free GIPHY
  API key, entered in settings (get one at https://developers.giphy.com/dashboard/).
- **Number row** (optional), symbol pages (`?123`, `=\<`), and a number pad for number and phone fields.
- **Long-press a key** for accents and extra characters (é, ñ, ½, ¿ …).
- **Word suggestions** from a 20,000-word English list; **double-space** types a period.
- **Amharic (አማርኛ)**, turned on in settings under Languages. A 🌐 key then switches between English
  and Amharic, and the space bar shows the current language. Amharic is typed by sound on a QWERTY layout
  labelled in Ethiopic: a consonant types its sixth form and a following vowel changes it
  (s → ስ, s a → ሳ, s e → ሰ, s u → ሱ, s i → ሲ, s i e → ሴ, s o → ሶ, s u a → ሷ). A vowel alone gives
  አ ኡ ኢ እ ኦ, and typed twice it gives the ዐ letters. Shift shows ጠ ጨ ጰ ጸ ፀ ሐ ሠ ኘ ኸ ዠ ዐ ኤ, and h h
  gives ሕ (h h h gives ኅ). The bar above the keys shows every form of the letter before the cursor;
  tap one to swap it in. Long-press a key for its forms too. Bottom keys are ፣ and ። (long-press ።
  for ፡ ፤ ፥ ፦ ፧), and double-space types ።. Passwords, email and web address fields always use English.
- **Space bar**: swipe left or right to move the cursor; long-press to pick another keyboard.
- **Clipboard history** for this session (kept in memory only; clips marked sensitive are skipped).
- **Edit panel**: arrow keys, select, select all, copy, cut, paste, undo.
- **Voice typing** hands over to the phone's voice input (e.g. Google voice typing), if one is enabled.
- **Look**: 13 themes, including 5 sci-fi themes with glowing neon labels and outlined keys (Neon blue,
  Cyberpunk, Terminal green, Synthwave, Amber terminal), 8 fonts, bold, text size, key height (36–80 dp), key gap (0–12 dp).
- **Delay before the next key press**: 0–1000 ms. A press that comes sooner than this after the
  last accepted one is ignored. 0 turns it off. Presses are timed from when the key is touched, so
  how long a key is held does not change the result. Space and delete (tapped or held) are never
  delayed and do not start the delay.
- Vibration and sound on key press can be turned on and off.

Settings apply live, both to the preview in the app and to the open keyboard.

Not included: swipe/glide typing, autocorrect, learning new words, Amharic word suggestions,
Ethiopic numerals (፩ ፪ …), languages other than English and Amharic, emoji skin tones and emoji search.

## Build and install

Requires JDK 17+ and the Android SDK (path in `local.properties`).

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open **GBOARD** on the phone and use **Turn on keyboard**, then **Switch keyboard**.

## Code layout

- `core/`: logic with no Android dependency, covered by unit tests (settings and limits, key-delay
  gate, shift state, layouts, themes, Enter key, text rules, suggestions, accents, history,
  Amharic phonetic typing and Ethiopic letter forms (`Ethiopic.kt`),
  emoji catalog parsing, GIPHY request/response handling)
- `ui/`: the keyboard's views (top bar, emoji / GIF / clipboard / edit panels, style)
- `media/`: GIPHY client, image loading, and the content provider that shares GIFs with apps
- `CustomKeyboardService.kt`: the input method service
- `SettingsActivity.kt` / `SettingsStore.kt`: settings screen and storage (SharedPreferences)

## Data sources

- `assets/emoji.txt`: generated from Unicode's `emoji-test.txt` (Unicode License v3).
- `assets/words.txt`: from FrequencyWords `en_50k` by Hermit Dave (CC BY-SA 4.0),
  limited to words in the system English dictionary.
- GIFs and stickers: GIPHY API ("Powered by GIPHY" is shown in the panel, as GIPHY requires).
