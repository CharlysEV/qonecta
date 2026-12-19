package com.headqlink.link

import com.andrerinas.openheadunit.R
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config as RoboConfig
import org.robolectric.annotation.ConscryptMode
import java.io.StringReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URI

@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@RoboConfig(sdk = [35], application = android.app.Application::class)
class XtreamApiTest {
    private var server: ServerSocket? = null

    @Before
    fun strings() {
        Str.init(RuntimeEnvironment.getApplication())
    }

    @After
    fun stop() {
        server?.close()
    }

    /** A tiny HTTP/1.0 server: [handle] gets the request target and the User-Agent, returns (code, extra header, body). */
    private fun serve(handle: (URI, String) -> Triple<Int, String?, String>): String {
        val ss = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        server = ss
        Thread {
            while (!ss.isClosed) {
                val sock = runCatching { ss.accept() }.getOrNull() ?: break
                runCatching {
                    sock.use { c ->
                        val r = c.getInputStream().bufferedReader(Charsets.ISO_8859_1)
                        val target = r.readLine().split(' ')[1]
                        var ua = ""
                        while (true) {
                            val l = r.readLine() ?: break
                            if (l.isEmpty()) break
                            if (l.startsWith("User-Agent:", ignoreCase = true)) ua = l.substringAfter(':').trim()
                        }
                        val (code, header, body) = handle(URI(target), ua)
                        val bytes = body.toByteArray(Charsets.UTF_8)
                        val head = "HTTP/1.0 $code X\r\n" + (header?.let { "$it\r\n" } ?: "") +
                            "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                        c.getOutputStream().apply { write(head.toByteArray(Charsets.ISO_8859_1)); write(bytes); flush() }
                    }
                }
            }
        }.apply { isDaemon = true }.start()
        return "http://127.0.0.1:${ss.localPort}"
    }

    @Test
    fun getPhpAndPlayerApiLinksBecomeAnAccount() {
        val a = XtreamApi.parse("http://tv.example.com:8080/get.php?username=ana&password=p%40ss&type=m3u_plus&output=ts")!!
        assertEquals("http://tv.example.com:8080", a.base)
        assertEquals("p@ss", a.pass)
        assertEquals("http://tv.example.com:8080/player_api.php?username=ana&password=p%40ss&action=get_live_streams", a.api("get_live_streams"))
        assertEquals("http://tv.example.com:8080/live/ana/p%40ss/42.m3u8", a.liveUrl("42", "m3u8"))
        assertEquals("https://x.example/panel", XtreamApi.parse("https://x.example/panel/player_api.php?password=1&username=b")!!.base)
        assertNull(XtreamApi.parse("https://iptv-org.github.io/iptv/countries/es.m3u"))
        assertNull(XtreamApi.parse("http://tv.example.com/get.php?type=m3u_plus"))
    }

    @Test
    fun theAccountSaysWhyItIsClosed() {
        assertNull(XtreamApi.refusal("""{"user_info":{"auth":1,"status":"Active"}}"""))
        assertNull(XtreamApi.refusal("""{"user_info":{"auth":"1"}}"""))
        assertEquals("Expired", XtreamApi.refusal("""{"user_info":{"auth":1,"status":"Expired"}}"""))
        assertEquals("auth 0", XtreamApi.refusal("""{"user_info":{"auth":0}}"""))
        assertEquals("auth", XtreamApi.refusal("<html>403</html>"))
    }

    @Test
    fun liveChannelsBecomeAnM3uWithTheTsAsReserve() {
        val acc = XtreamApi.Account("http://s.example", "u", "p")
        val cats = XtreamApi.categories("""[{"category_id":"3","category_name":"Deportes \"HD\""}]""")
        val json = """[
            {"name":"M+ LaLiga TV HD","stream_type":"live","stream_id":101,"stream_icon":"http://i/1.png","category_id":"3"},
            {"name":"Película","stream_type":"movie","stream_id":5},
            {"name":"Raro","stream_id":"1/../2"},
            {"name":null,"stream_id":7,"category_id":null}
        ]"""
        val m3u = XtreamApi.toM3u(StringReader(json), acc, cats, 100)
        val list = IptvScreen.readText(m3u, arrayOfNulls(1))
        assertEquals(2, list.size)
        assertEquals("M+ LaLiga TV HD", list[0].name)
        assertEquals(listOf("http://s.example/live/u/p/101.m3u8", "http://s.example/live/u/p/101.ts"), list[0].urls)
        assertTrue(m3u.contains("group-title=\"Deportes 'HD'\""))
        assertEquals("Canal 7", list[1].name)
    }

    /** The provider of LeapTV's users: get.php answers 403; its API lets players in, after a redirect. */
    @Test
    fun aBlockedListLoadsThroughTheApiAsVlc() {
        val agents = java.util.Collections.synchronizedList(ArrayList<String>())
        val base = serve { uri, ua ->
            agents.add(ua)
            val q = uri.rawQuery ?: ""
            when {
                uri.path == "/get.php" -> Triple(403, null, "forbidden")
                uri.path == "/player_api.php" && !q.contains("moved=1") -> Triple(302, "Location: /player_api.php?moved=1&$q", "")
                q.contains("action=get_live_categories") -> Triple(200, null, """[{"category_id":"1","category_name":"Fútbol"}]""")
                q.contains("action=get_live_streams") -> Triple(200, null, """[{"name":"Canal","stream_id":9,"category_id":"1"}]""")
                else -> Triple(200, null, """{"user_info":{"auth":1,"status":"Active"}}""")
            }
        }
        val ctx = RuntimeEnvironment.getApplication()
        val got = M3uSource.load(ctx, "$base/get.php?username=u&password=p&type=m3u_plus", "")
        val list = IptvScreen.readText(got.text, arrayOfNulls(1))
        assertEquals(1, list.size)
        assertEquals("Canal", list[0].name)
        assertEquals("$base/live/u/p/9.m3u8", list[0].urls[0])
        assertTrue(agents.isNotEmpty())
        assertTrue(agents.all { it == XtreamApi.PLAYER_UA })
    }

    @Test
    fun aClosedAccountIsToldAsSuch() {
        val base = serve { uri, _ ->
            if (uri.path == "/get.php") Triple(403, null, "") else Triple(200, null, """{"user_info":{"auth":1,"status":"Expired"}}""")
        }
        try {
            M3uSource.load(RuntimeEnvironment.getApplication(), "$base/get.php?username=u&password=p", "")
            fail("an expired account must not load")
        } catch (e: M3uSource.ListError) {
            assertEquals(M3uSource.ListError.ACCOUNT, e.kind)
            assertTrue(e.text(R.string.hql_tv_read_failed).contains("Expired"))
        }
    }

    @Test
    fun whenTheApiFailsTooBothReasonsAreShown() {
        val base = serve { _, _ -> Triple(403, null, "") }
        try {
            M3uSource.load(RuntimeEnvironment.getApplication(), "$base/get.php?username=u&password=p", "")
            fail("nothing to load")
        } catch (e: M3uSource.ListError) {
            assertFalse(e.kind == M3uSource.ListError.ACCOUNT)
            assertTrue(e.message!!.contains("API: HTTP 403"))
            assertFalse(e.message!!.contains("password"))
        }
    }
}
