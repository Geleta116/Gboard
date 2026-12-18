package com.customkeyboard.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EthiopicTest {
    /** Types [keys] the way the keyboard does, feeding each result back as the previous letter. */
    private fun type(keys: String): String {
        val out = StringBuilder()
        var previous: Char? = null
        for (key in keys) {
            if (key == ' ') {
                out.append(' ')
                previous = null
                continue
            }
            val step = AmharicComposer.type(key, previous)
            if (step.replacePrevious) out.setLength(out.length - 1)
            out.append(step.char)
            previous = step.char
        }
        return out.toString()
    }

    @Test
    fun `a consonant types its sixth form`() {
        assertEquals("ስ", type("s"))
        assertEquals("ብ", type("b"))
        assertEquals("ጥ", type("T"))
    }

    @Test
    fun `a vowel after a consonant changes it to that form`() {
        assertEquals("ሰ", type("se"))
        assertEquals("ሱ", type("su"))
        assertEquals("ሲ", type("si"))
        assertEquals("ሳ", type("sa"))
        assertEquals("ሴ", type("sie"))
        assertEquals("ሴ", type("see"))
        assertEquals("ሴ", type("sE"))
        assertEquals("ሶ", type("so"))
        assertEquals("ሷ", type("sua"))
    }

    @Test
    fun `labialised rows give their own wa form`() {
        assertEquals("ቋ", type("qua"))
        assertEquals("ኳ", type("kua"))
        assertEquals("ጓ", type("gua"))
    }

    @Test
    fun `vowels on their own type the alef series and doubled the ayin series`() {
        assertEquals("አ", type("a"))
        assertEquals("ኡ", type("u"))
        assertEquals("ኢ", type("i"))
        assertEquals("እ", type("e"))
        assertEquals("ኦ", type("o"))
        assertEquals("ኤ", type("ie"))
        assertEquals("ዐ", type("aa"))
        assertEquals("ዓ", type("Aa"))
    }

    @Test
    fun `repeated h gives the other h letters`() {
        assertEquals("ሕ", type("hh"))
        assertEquals("ኅ", type("hhh"))
        assertEquals("ሐ", type("hhe"))
    }

    @Test
    fun `whole words`() {
        assertEquals("ሰላም", type("selam"))
        assertEquals("አማርኛ", type("amarNa"))
        assertEquals("ኢትዮጵያ", type("ityoPya"))
        assertEquals("እንዴት ነህ", type("endiet neh"))
        assertEquals("ቡና", type("buna"))
        assertEquals("ጤና ይስጥልኝ", type("TEna ysTlN"))
    }

    @Test
    fun `a vowel with no letter to change starts a new letter`() {
        // "o" after the seventh form ሶ cannot change it further.
        assertEquals("ሶኦ", type("soo"))
        assertEquals("ሳአ", type("saa"))
    }

    @Test
    fun `every key types a letter`() {
        for (key in AmharicComposer.KEYS) {
            val step = AmharicComposer.type(key, null)
            assertTrue("$key", Ethiopic.family(step.char).isNotEmpty())
        }
    }

    @Test
    fun `family lists all forms and the wa form`() {
        assertEquals("ሰ ሱ ሲ ሳ ሴ ስ ሶ ሷ".split(" "), Ethiopic.family('ስ'))
        assertEquals(Ethiopic.family('ሰ'), Ethiopic.family('ሷ'))
        assertEquals("ቀ ቁ ቂ ቃ ቄ ቅ ቆ ቋ".split(" "), Ethiopic.family('ቋ'))
        assertEquals("አ ኡ ኢ ኣ ኤ እ ኦ ኧ".split(" "), Ethiopic.family('አ'))
        // ዐ has no wa form.
        assertEquals(7, Ethiopic.family('ዐ').size)
    }

    @Test
    fun `non Ethiopic characters have no family`() {
        assertEquals(emptyList<String>(), Ethiopic.family('a'))
        assertEquals(emptyList<String>(), Ethiopic.family('።'))
        assertEquals(emptyList<String>(), Ethiopic.family('፩'))
        assertNull(Ethiopic.order('a'))
    }
}
