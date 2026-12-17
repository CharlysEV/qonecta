package com.headqlink.link

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Foro #198: decir el canal en la TV. */
class IptvVoiceSearchTest {
    private val names = listOf("La 1 HD", "La 2", "laSexta", "Rai 1", "Rai 1 HD", "Rai 2", "Canal Sur", "Antena 3", "Rai News 24")

    private fun said(s: String) = IptvScreen.voiceMatches(names, s).map { names[it] }

    @Test
    fun numbersSaidInWordsMatchDigits() {
        assertEquals(listOf("Rai 1", "Rai 1 HD"), said("Rai uno"))
        assertEquals(listOf("La 1 HD"), said("la uno"))
        assertEquals(listOf("Antena 3"), said("antena tres"))
    }

    @Test
    fun commandWordsAtTheStartDoNotCount() {
        assertEquals(listOf("laSexta"), said("pon la sexta"))
        assertEquals(listOf("Rai 2"), said("metti Rai due"))
        assertEquals(listOf("Rai 1", "Rai 1 HD"), said("canale Rai 1"))
    }

    @Test
    fun aCommandWordThatIsPartOfTheNameStillMatches() {
        assertEquals(listOf("Canal Sur"), said("Canal Sur"))
    }

    @Test
    fun partialNamesAndNothing() {
        assertEquals(listOf("Rai 1", "Rai 1 HD", "Rai 2", "Rai News 24"), said("Rai"))
        assertEquals(listOf("Rai News 24"), said("rai news"))
        assertTrue(said("Telecinco").isEmpty())
        assertTrue(said("").isEmpty())
    }

    @Test
    fun qualityIsIgnored() {
        assertEquals("la1", IptvScreen.voiceKey("La 1 HD"))
        assertEquals("la1", IptvScreen.voiceKey("LA 1 (FHD)"))
    }
}
