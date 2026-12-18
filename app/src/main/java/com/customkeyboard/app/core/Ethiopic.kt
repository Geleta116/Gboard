package com.customkeyboard.app.core

/**
 * The Ethiopic syllable block (U+1200–U+137F). Each consonant has a row of 8 code points: orders
 * 0–6 are the vowel forms ä u i a e ə o (e.g. ሰ ሱ ሲ ሳ ሴ ስ ሶ) and slot 7 is usually the "wa" form (ሷ).
 */
object Ethiopic {
    const val ORDER_E = 0
    const val ORDER_U = 1
    const val ORDER_I = 2
    const val ORDER_A = 3
    const val ORDER_IE = 4
    const val ORDER_SADIS = 5
    const val ORDER_O = 6
    const val ROW_ALEF = 0x12A0
    const val ROW_AYIN = 0x12D0
    private const val ROW_SIZE = 8
    private const val WA_SLOT = 7

    /** First code points of the consonant rows covered (Amharic plus a few related letters). */
    private val ROWS = setOf(
        0x1200, 0x1208, 0x1210, 0x1218, 0x1220, 0x1228, 0x1230, 0x1238, 0x1240, 0x1250, 0x1260,
        0x1268, 0x1270, 0x1278, 0x1280, 0x1290, 0x1298, 0x12A0, 0x12A8, 0x12B8, 0x12C8, 0x12D0,
        0x12D8, 0x12E0, 0x12E8, 0x12F0, 0x12F8, 0x1300, 0x1308, 0x1318, 0x1320, 0x1328, 0x1330,
        0x1338, 0x1340, 0x1348, 0x1350,
    )

    /** Rows whose "wa" form is in a separate labialised row rather than in slot 7. */
    private val LABIALISED_WA = mapOf(0x1240 to 'ቋ', 0x1280 to 'ኋ', 0x12A8 to 'ኳ', 0x1308 to 'ጓ')

    /** Rows whose slot 7 is empty or not a "wa" form in common use. */
    private val NO_WA = setOf(0x1200, 0x1250, 0x12B8, 0x12C8, 0x12D0, 0x12E8, 0x12F8, 0x1318, 0x1340)

    private fun rowStart(code: Int): Int? {
        val row = code - Math.floorMod(code - 0x1200, ROW_SIZE)
        return row.takeIf { it in ROWS }
    }

    /** The row (first code point) of a syllable in orders 0–6, or null. */
    fun row(c: Char): Int? = rowStart(c.code)?.takeIf { c.code - it < WA_SLOT }

    /** The vowel order 0–6 of [c], or null if it is not such a syllable. */
    fun order(c: Char): Int? = row(c)?.let { c.code - it }

    fun form(row: Int, order: Int): Char = (row + order).toChar()

    fun sadis(row: Int): Char = form(row, ORDER_SADIS)

    /** The "wa" form of [row], or null when the row has none in common use. */
    fun wa(row: Int): Char? = LABIALISED_WA[row] ?: if (row in NO_WA) null else (row + WA_SLOT).toChar()

    /** The row of any form of a syllable, its "wa" form included. */
    private fun rowOfAnyForm(c: Char): Int? =
        row(c) ?: LABIALISED_WA.entries.firstOrNull { it.value == c }?.key
            ?: rowStart(c.code)?.takeIf { wa(it) == c }

    /** Every form of the syllable [c] (orders 0–6, then "wa" if any); empty if [c] is not one. */
    fun family(c: Char): List<String> {
        val row = rowOfAnyForm(c) ?: return emptyList()
        return (0..ORDER_O).map { form(row, it).toString() } + listOfNotNull(wa(row)?.toString())
    }
}

/**
 * Phonetic (SERA-style) Amharic typing on a QWERTY layout, as in common Amharic keyboards:
 * a consonant key types its sixth form (s → ስ), and a vowel typed right after it changes that
 * letter in place (s a → ሳ, s e → ሰ, s u → ሱ, s i → ሲ, s i e → ሴ, s o → ሶ, s u a → ሷ).
 * A vowel on its own types the አ series (a → አ, u → ኡ, i → ኢ, e → እ, o → ኦ); typing it
 * twice gives the ዐ series (a a → ዐ).
 */
object AmharicComposer {
    /** The result of one key: replace the previous character or not, then insert [char]. */
    data class Step(val replacePrevious: Boolean, val char: Char)

    /** Consonant keys and the row they type. Upper case keys are the shifted layer. */
    val CONSONANTS: Map<Char, Int> = mapOf(
        'h' to 0x1200, 'l' to 0x1208, 'H' to 0x1210, 'm' to 0x1218, 'S' to 0x1220, 'r' to 0x1228,
        's' to 0x1230, 'x' to 0x1238, 'q' to 0x1240, 'b' to 0x1260, 'v' to 0x1268, 't' to 0x1270,
        'c' to 0x1278, 'n' to 0x1290, 'N' to 0x1298, 'k' to 0x12A8, 'K' to 0x12B8, 'w' to 0x12C8,
        'A' to 0x12D0, 'z' to 0x12D8, 'Z' to 0x12E0, 'y' to 0x12E8, 'd' to 0x12F0, 'j' to 0x1300,
        'g' to 0x1308, 'T' to 0x1320, 'C' to 0x1328, 'P' to 0x1330, 'X' to 0x1338, 'Q' to 0x1340,
        'f' to 0x1348, 'p' to 0x1350,
    )

    /** Vowel keys and the order they give after a consonant. */
    private val VOWEL_AFTER_CONSONANT = mapOf(
        'e' to Ethiopic.ORDER_E, 'u' to Ethiopic.ORDER_U, 'i' to Ethiopic.ORDER_I,
        'a' to Ethiopic.ORDER_A, 'E' to Ethiopic.ORDER_IE, 'o' to Ethiopic.ORDER_O,
    )

    /** Vowel keys and the order they give on their own (the አ series). */
    private val VOWEL_ALONE = mapOf(
        'a' to Ethiopic.ORDER_E, 'u' to Ethiopic.ORDER_U, 'i' to Ethiopic.ORDER_I,
        'e' to Ethiopic.ORDER_SADIS, 'E' to Ethiopic.ORDER_IE, 'o' to Ethiopic.ORDER_O,
    )

    /** Typing h after ህ gives ሕ, and h after ሕ gives ኅ. */
    private val REPEATED = mapOf(('ህ' to 'h') to 0x1210, ('ሕ' to 'h') to 0x1280)

    val KEYS: Set<Char> = CONSONANTS.keys + VOWEL_AFTER_CONSONANT.keys

    /**
     * What typing [key] does, given [previous]: the character this composer typed just before,
     * still right before the cursor, or null if there is none (any other key, a cursor move, or
     * the start of a field).
     */
    fun type(key: Char, previous: Char?): Step {
        CONSONANTS[key]?.let { row ->
            val repeated = previous?.let { REPEATED[it to key] }
            return if (repeated != null) Step(true, Ethiopic.sadis(repeated)) else Step(false, Ethiopic.sadis(row))
        }
        val alone = requireNotNull(VOWEL_ALONE[key]) { "Not an Amharic key: $key" }
        val row = previous?.let { Ethiopic.row(it) }
        val order = previous?.let { Ethiopic.order(it) }
        if (row == null || order == null) return Step(false, Ethiopic.form(Ethiopic.ROW_ALEF, alone))

        if (row == Ethiopic.ROW_ALEF) {
            return when {
                order == alone -> Step(true, Ethiopic.form(Ethiopic.ROW_AYIN, alone))
                order == Ethiopic.ORDER_I && key == 'e' -> Step(true, Ethiopic.form(row, Ethiopic.ORDER_IE))
                else -> Step(false, Ethiopic.form(Ethiopic.ROW_ALEF, alone))
            }
        }
        val changed: Char? = when {
            order == Ethiopic.ORDER_SADIS -> Ethiopic.form(row, VOWEL_AFTER_CONSONANT.getValue(key))
            key == 'e' && (order == Ethiopic.ORDER_I || order == Ethiopic.ORDER_E) ->
                Ethiopic.form(row, Ethiopic.ORDER_IE)
            key == 'a' && order == Ethiopic.ORDER_U -> Ethiopic.wa(row)
            else -> null
        }
        return if (changed != null) Step(true, changed) else Step(false, Ethiopic.form(Ethiopic.ROW_ALEF, alone))
    }
}
