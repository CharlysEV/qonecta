package com.headqlink.link

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SendLogTest {
    @Test
    fun niPosicionesNiClaves() {
        val out = SendLog.clean(
            "lat=40.41678 lon=-3.70379\nen 40.41678, -3.70379\nhttp://u1:secret1@tv.example/get.php?username=u2&password=secret2\n" +
                "Authorization: Bearer qct_0123456789abcdef0123456789abcdef\nde yo@example.com 11:22:33:44:55:66",
        )
        assertFalse(out, Regex("40\\.41|3\\.703|secret|u2|qct_|yo@|11:22").containsMatchIn(out))
    }

    @Test(timeout = 5_000)
    fun unaLineaSinFinNoLoCuelga() {
        for (c in listOf("x", "1", "a.", "1.234", "://a:", "lat=")) SendLog.clean(c.repeat(800_000 / c.length))
    }

    @Test
    fun elFinalDeCadaFicheroYElMasNuevoPrimero() {
        val dir = File.createTempFile("send", "").let { it.delete(); it.mkdirs(); it }
        try {
            val old = File(dir, "a.log").apply { writeText("viejo\n"); setLastModified(1_000_000L) }
            val new = File(dir, "b.log").apply { writeText("x\n".repeat(600_000) + "FIN\n"); setLastModified(2_000_000L) }
            val out = SendLog.assemble("resumen\n", listOf("a.log" to old, "b.log" to new))
            assertTrue(out.length <= SendLog.MAX)
            assertTrue(out.startsWith("resumen"))
            assertTrue(out.indexOf("b.log") < out.indexOf("a.log"))
            assertTrue(out.contains("FIN") && out.contains("viejo"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun quePideCadaEnvio() {
        assertFalse(SendDialog.canSend("bug", "  no ", true))
        assertTrue(SendDialog.canSend("idea", "un reloj", false))
        assertTrue(SendDialog.canSend("log", "", true))
        assertFalse(SendDialog.canSend("log", "nota", false))
    }

    @Test
    fun soloSeAbreQonecta() {
        assertEquals("https://qonecta.app/?link=AB", HubLink.safeUrl("https://qonecta.app/?link=AB"))
        assertEquals("https://qonecta.app/?link", HubLink.safeUrl("https://qonecta.app.malo.com/x"))
    }
}
