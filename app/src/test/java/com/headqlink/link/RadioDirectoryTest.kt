package com.headqlink.link

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Config as RoboConfig

@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@RoboConfig(sdk = [35], application = android.app.Application::class)
class RadioDirectoryTest {
    private fun st(n: String, u: String) = RadioPlayer.Station().apply { name = n; url = u }

    @Test
    fun `search asks for the name, in the country or everywhere`() {
        assertTrue(RadioDirectory.searchPath(" Radio Köln ", "DE").startsWith("/json/stations/search?name=Radio+K%C3%B6ln&countrycode=DE&"))
        assertFalse(RadioDirectory.searchPath("bob", "").contains("countrycode"))
        assertTrue(RadioDirectory.popularPath("DE").contains("countrycode=DE&order=clickcount"))
    }

    @Test
    fun `one letter is not enough to ask`() {
        assertFalse(RadioDirectory.searchable(" a "))
        assertFalse(RadioDirectory.searchable(null))
        assertTrue(RadioDirectory.searchable("n1"))
    }

    @Test
    fun `an empty resolved address falls back to the original one`() {
        val l = RadioDirectory.parse("""[{"name":" A ","url_resolved":"","url":"http://a"},{"name":"","url":"http://b"},{"name":"C"}]""")
        assertEquals(listOf("A" to "http://a"), l.map { it.name to it.url })
    }

    @Test
    fun `merge keeps the first ones and drops repeats`() {
        val l = RadioDirectory.merge(listOf(st("A", "1"), st("B", "2")), listOf(st("B bis", "2"), st("C", "3"), st("C bis", "3")))
        assertEquals(listOf("A", "B", "C"), l.map { it.name })
    }
}
