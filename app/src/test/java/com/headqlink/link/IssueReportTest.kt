package com.headqlink.link

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.URLDecoder

/** «Informar de un problema» (IssueReport): el formulario de GitHub relleno, el navegador y el tope del ZIP. */
class IssueReportTest {
    private fun query(url: String): Map<String, String> =
        url.substringAfter('?').split('&').associate {
            val (k, v) = it.split('=', limit = 2)
            k to URLDecoder.decode(v, "UTF-8")
        }

    @Test
    fun theUrlOpensTheRepoFormWithTheFieldsFilledIn() {
        val url = IssueReport.url(IssueReport.Fields(
            "0.3.20-qdauto (7efc2ec9b1cb)", "samsung SM-S938B · Android 16 (API 36)", "18.0.664274-release",
            "usb · qdauto · aa_ext", "Qonecta-log-20261120-065625.zip"))
        assertTrue(url, url.startsWith("https://github.com/CharlysEV/qonecta/issues/new?template=bug_report.yml&"))
        val q = query(url)
        assertEquals("0.3.20-qdauto (7efc2ec9b1cb)", q["version"])
        assertEquals("samsung SM-S938B · Android 16 (API 36)", q["phone"])
        assertEquals("18.0.664274-release", q["aa"])
        assertEquals("usb · qdauto · aa_ext", q["link"])
        assertEquals("Downloads/Qonecta/Qonecta-log-20261120-065625.zip", q["log"])
        // Espacios como %20 (no «+», que GitHub deja tal cual en los campos) y nada sin codificar.
        assertFalse(url, url.contains('+'))
        assertFalse(url, url.contains(' '))
    }

    @Test
    fun emptyFieldsAreLeftOutAndLongOnesCut() {
        val q = query(IssueReport.url(IssueReport.Fields("v", "x".repeat(500), "", "", "")))
        assertFalse(q.containsKey("aa"))
        assertFalse(q.containsKey("link"))
        assertFalse(q.containsKey("log"))
        assertEquals(IssueReport.MAX_FIELD, q.getValue("phone").length)
    }

    @Test
    fun theFieldIdsAreTheOnesOfTheRepoForm() {
        // Los campos que rellena la app tienen que existir en el formulario (si no, GitHub los ignora sin avisar).
        val form = listOf(File("../.github/ISSUE_TEMPLATE/bug_report.yml"), File(".github/ISSUE_TEMPLATE/bug_report.yml"))
            .first { it.isFile }.readText()
        for (id in listOf("version", "phone", "aa", "link", "log", "what", "when")) {
            assertTrue("falta id: $id", Regex("""\n\s+id: $id\s*\n""").containsMatchIn(form))
        }
        assertTrue(form.contains("name: "))
    }

    @Test
    fun theBrowserIsNeverTheGithubAppNorTheChooser() {
        assertEquals("com.android.chrome", IssueReport.pickBrowser("com.android.chrome", listOf("com.android.chrome")))
        // Sin navegador por defecto (sale el selector, «android»): el primero que no sea la app de GitHub.
        assertEquals("org.mozilla.firefox",
            IssueReport.pickBrowser("android", listOf(IssueReport.GITHUB_APP, "org.mozilla.firefox", "com.android.chrome")))
        // La app de GitHub como «navegador» por defecto: se salta.
        assertEquals("com.sec.android.app.sbrowser",
            IssueReport.pickBrowser(IssueReport.GITHUB_APP, listOf(IssueReport.GITHUB_APP, "com.sec.android.app.sbrowser")))
        assertNull(IssueReport.pickBrowser(null, listOf(IssueReport.GITHUB_APP)))
        assertNull(IssueReport.pickBrowser(null, emptyList()))
    }

    @Test
    fun aZipTooBigForGithubIsRedoneSmallerInProportion() {
        val mib = 1024L * 1024
        // 200 MiB sin comprimir dieron un ZIP de 40 MiB y el tope es 20: la mitad, con margen.
        val next = HqlLogExport.shrinkCap(200 * mib, 40 * mib, 20 * mib)
        assertEquals((200.0 * mib * 20 / 40 * 0.85).toLong(), next)
        // Nunca por debajo del mínimo, y siempre menos que antes.
        assertEquals(HqlLogExport.MIN_TOTAL_BYTES, HqlLogExport.shrinkCap(20 * mib, 900 * mib, 20 * mib))
        assertTrue(HqlLogExport.shrinkCap(100 * mib, 21 * mib, 20 * mib) < 100 * mib)
        assertEquals(50 * mib, HqlLogExport.shrinkCap(50 * mib, 0, 20 * mib))
        assertTrue(HqlLogExport.GITHUB_ZIP_BYTES < 25L * 1000 * 1000)
    }
}
