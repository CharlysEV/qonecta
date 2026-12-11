package com.headqlink.link

import android.app.Application
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.util.Base64
import java.util.Random

/**
 * El protocolo nuevo de la nube (el de la app oficial V1.16.4-1, contratos de leapmotor-mate) con una capa HTTP de
 * mentira: cuándo se prueba, el login en el servidor global, la clave que sale del token y de r2 y r3, las cabeceras y
 * la firma de lo demás, la renovación (que trae clave nueva) y que una sesión guardada sigue siendo del protocolo nuevo.
 */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [35], application = Application::class)
class LeapApiV2Test {
    private fun identity(kp: java.security.KeyPair, cn: String) = LeapTls.Identity(kp.private, arrayOf(TestCerts.selfSigned(kp, cn)))

    private class Call(val identity: LeapTls.Identity, val where: String, val headers: Map<String, String>, val body: String)

    private class Fake(var handler: (Call) -> LeapApi.Response) : LeapApi.Transport {
        val calls = ArrayList<Call>()
        override fun post(identity: LeapTls.Identity, path: String, headers: Map<String, String>, body: String): LeapApi.Response {
            val c = Call(identity, "POST centro $path", HashMap(headers), body)
            calls.add(c)
            return handler(c)
        }

        override fun send(identity: LeapTls.Identity, method: String, origin: String, pathAndQuery: String,
                          headers: Map<String, String>, body: String): LeapApi.Response {
            val c = Call(identity, "$method $origin$pathAndQuery", HashMap(headers), body)
            calls.add(c)
            return handler(c)
        }
    }

    private val now = 1791297600000L
    private val clientId = identity(TestCerts.ec, "cliente")
    private val accountCert = TestCerts.selfSigned(TestCerts.rsa, "cuenta")
    private val sig1 = ByteArray(32) { it.toByte() }
    private val sig2 = ByteArray(32) { (200 - it).toByte() }
    private val r2 = ByteArray(32) { (it * 3).toByte() }
    private val r3 = ByteArray(32) { (it * 7 + 1).toByte() }
    private val token1 = jwt("a,b,dev-xyz,d", sig1)
    private val token2 = jwt("a,b,dev-xyz,d", sig2)

    private fun jwt(userName: String, sig: ByteArray) = "h." + Base64.getUrlEncoder().withoutPadding()
        .encodeToString("""{"user_name":"$userName"}""".toByteArray()) + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(sig)

    private fun key(sig: ByteArray, a: ByteArray, b: ByteArray) = ByteArray(32) { (sig[it].toInt() xor a[it].toInt() xor b[it].toInt()).toByte() }

    private fun b64(b: ByteArray) = Base64.getEncoder().encodeToString(b)

    private fun ok(data: String) = LeapApi.Response(200, """{"code":0,"message":"ok","data":$data}""")

    private fun loginData(): String {
        val pw = LeapCrypto.accountP12Password("1234567", "u-ABCDEFGH-0001").toCharArray()
        val p12 = b64(TestCerts.pkcs12(TestCerts.rsa.private, arrayOf(accountCert), pw))
        return """{"accountId":1234567,"accessToken":"$token1","refreshToken":"rt-1","tokenExpireTime":7200,
            |"refreshTokenExpireTime":604799,"uid":"u-ABCDEFGH-0001","base64Cert":"$p12",
            |"signParam":{"r2":"${b64(r2)}","r3":"${b64(r3)}"}}""".trimMargin()
    }

    private fun api(fake: Fake) = LeapApi(fake, clientId, { now }, Random(1), "0123456789abcdef0123456789abcdef")

    private val core = listOf("source", "channel", "acceptLanguage", "version", "deviceType", "nonce", "timestamp", "deviceId")

    /** La firma de una petición con sesión, rehecha con las ocho cabeceras firmadas y los campos del cuerpo. */
    private fun assertSigned(c: Call, k: ByteArray, extra: Map<String, String>) {
        val f = LinkedHashMap<String, String>()
        for (n in core) f[n] = c.headers[n]!!
        f.putAll(extra)
        assertEquals(LeapCrypto.sign(k, f), c.headers["sign"])
        assertEquals("V1.16.4-1", c.headers["version"])
        assertEquals("android", c.headers["deviceType"])
        assertEquals("en-US", c.headers["acceptLanguage"])
        assertEquals("2.0", c.headers["x-api-signature-version"])
        assertEquals("EU", c.headers["x-region"])
        assertEquals(token(c), c.headers["token"])
        assertEquals("1234567", c.headers["userId"])
    }

    private fun token(c: Call) = c.headers["token"]

    private fun loggedIn(handler: (Call) -> LeapApi.Response): Pair<LeapApi, Fake> {
        val fake = Fake { ok(loginData()) }
        val a = api(fake)
        a.loginV2("demo@example.com", "p@ss w0rd")
        fake.calls.clear()
        fake.handler = handler
        return a to fake
    }

    @Test
    fun theNewLoginIsTriedOnlyWhenTheCloudDidNotLookAtThePassword() {
        assertTrue(LeapApi.triesNewLogin(LeapApi.ApiException(200, -1, "Error occurred")))
        assertFalse(LeapApi.triesNewLogin(LeapApi.ApiException(200, LeapApi.BAD_CREDENTIALS_CODE, "Incorrect account or password")))
        assertFalse(LeapApi.triesNewLogin(LeapApi.ApiException(502, -1, "login: la respuesta no es JSON")))
    }

    @Test
    fun theNewLoginGoesToTheGlobalServerWithTheClientCertificate() {
        val fake = Fake { ok(loginData()) }
        val a = api(fake)
        val s = a.loginV2("demo@example.com", "p@ss w0rd")
        val c = fake.calls.single()
        assertEquals("POST " + LeapApi.V2_GLOBAL_ORIGIN + LeapApi.V2_PATH_LOGIN, c.where)
        assertSame("el login va con el certificado del usuario", clientId, c.identity)
        val body = JSONObject(c.body)
        assertEquals("demo@example.com", body.getString("identifier"))
        assertEquals("2", body.getString("identifierType"))
        assertEquals("p@ss w0rd", body.getString("security"))
        // «sign»: SHA-256 en mayúsculas de las ocho cabeceras y los tres campos del cuerpo, ordenados por nombre.
        val f = LinkedHashMap<String, String>()
        for (n in core) f[n] = c.headers[n]!!
        f["identifier"] = "demo@example.com"
        f["identifierType"] = "2"
        f["security"] = "p@ss w0rd"
        assertEquals(LeapCrypto.loginSignV2(f), c.headers["sign"])
        assertEquals("V1.16.4-1", c.headers["version"])
        assertEquals("android", c.headers["deviceType"])
        assertEquals("application/json", c.headers["Content-Type"])
        assertEquals("", c.headers["carvin"])
        assertEquals("", c.headers["cartype"])
        assertFalse("el login no lleva token", c.headers.containsKey("token"))
        // La sesión: del protocolo nuevo, con la cuenta como usuario, el deviceId del token y la clave de r2 y r3.
        assertTrue(s.v2())
        assertEquals("1234567", s.userId)
        assertEquals("1234567", s.accountId)
        assertEquals("dev-xyz", s.deviceId)
        assertEquals(token1, s.token)
        assertEquals("rt-1", s.refreshToken)
        assertTrue(a.loggedIn())
        assertTrue(a.v2())
        assertArrayEquals(key(sig1, r2, r3), LeapCrypto.signKeyV2(s.token, s.r2, s.r3))
        // Para el log: los nombres de los campos, nunca sus valores.
        assertTrue(a.lastLoginShape.contains("accessToken"))
        assertFalse(a.lastLoginShape.contains(token1))
    }

    @Test
    fun aNewSessionListsTheCarsOnTheGlobalServerAndReadsTheStatusWhereItAlwaysWas() {
        val (a, fake) = loggedIn { c ->
            if (c.where.endsWith(LeapApi.V2_PATH_VEHICLES)) ok("""{"bindcars":[],"sharedcars":[{"vin":"VIN123","carType":"C10","nickName":"Coche"}]}""")
            else ok("""{"soc":60}""")
        }
        val cars = a.vehicles()
        assertEquals("C10", cars.single().carType)
        assertTrue(cars.single().shared)
        val list = fake.calls.single()
        assertEquals("GET " + LeapApi.V2_GLOBAL_ORIGIN + LeapApi.V2_PATH_VEHICLES, list.where)
        assertEquals("lo demás va con el certificado de cuenta", accountCert, list.identity.leaf())
        assertSigned(list, key(sig1, r2, r3), emptyMap())
        assertEquals("dev-xyz", list.headers["deviceId"])

        a.status("VIN123", "C10")
        val st = fake.calls[1]
        assertEquals("POST centro " + LeapApi.PATH_STATUS + "c10", st.where)
        assertEquals("vin=VIN123", st.body)
        assertSigned(st, key(sig1, r2, r3), mapOf("vin" to "VIN123"))
        assertEquals("VIN123", st.headers["carvin"])
        assertEquals("C10", st.headers["cartype"])
        assertEquals("application/x-www-form-urlencoded", st.headers["Content-Type"])
    }

    @Test
    fun theRenewalBringsANewTokenAndANewKey() {
        val r2b = ByteArray(32) { (it + 9).toByte() }
        val r3b = ByteArray(32) { (it * 5).toByte() }
        val (a, fake) = loggedIn { c ->
            if (c.where.endsWith(LeapApi.V2_PATH_REFRESH)) {
                ok("""{"accessToken":"$token2","refreshToken":"rt-2","tokenExpireTime":7200,"signParam":{"r2":"${b64(r2b)}","r3":"${b64(r3b)}"}}""")
            } else ok("""{"bindcars":[],"sharedcars":[]}""")
        }
        a.refresh()
        val c = fake.calls.single()
        assertEquals("POST " + LeapApi.V2_GLOBAL_ORIGIN + LeapApi.V2_PATH_REFRESH, c.where)
        assertEquals("rt-1", JSONObject(c.body).getString("refreshToken"))
        assertEquals("application/json", c.headers["Content-Type"])
        assertEquals(token1, c.headers["token"])
        assertSigned(c, key(sig1, r2, r3), mapOf("refreshToken" to "rt-1"))
        assertEquals(token2, a.session().token)
        assertEquals("rt-2", a.session().refreshToken)
        // Lo siguiente ya va con el token y la clave nuevos.
        a.vehicles()
        assertEquals(token2, fake.calls[1].headers["token"])
        assertSigned(fake.calls[1], key(sig2, r2b, r3b), emptyMap())
    }

    @Test
    fun aRenewalWithoutSigningParametersDoesNotLeaveAHalfSession() {
        val (a, _) = loggedIn { ok("""{"accessToken":"$token2","refreshToken":"rt-2"}""") }
        try {
            a.refresh()
            fail("sin r2 y r3 no hay con qué firmar")
        } catch (e: LeapApi.SessionExpiredException) {
            assertEquals(token1, a.session().token)
        }
    }

    @Test
    fun aRejectedRenewalIsAskedTwiceAndThenReported() {
        LeapApi.refreshRetryDelayMs = 0
        val (a, fake) = loggedIn { LeapApi.Response(200, """{"code":302010219,"message":"Token refresh error"}""") }
        try {
            a.refresh()
            fail("la nube la rechazó")
        } catch (e: LeapApi.SessionExpiredException) {
            assertEquals(302010219, e.apiCode)
            assertEquals(2, fake.calls.size)
        } finally {
            LeapApi.refreshRetryDelayMs = 4_000L
        }
    }

    @Test
    fun aSavedNewSessionIsRestoredAsNew() {
        val (a, _) = loggedIn { ok("{}") }
        val back = LeapApi.Session.fromJson(JSONObject(a.session().toJson().toString()))
        assertTrue(back.v2())
        assertTrue(back.usable())
        val fake = Fake { ok("""{"bindcars":[],"sharedcars":[]}""") }
        val b = api(fake)
        b.restore(back)
        b.vehicles()
        assertSigned(fake.calls.single(), key(sig1, r2, r3), emptyMap())
    }

    @Test
    fun anOldSavedSessionStaysOld() {
        val s = LeapApi.Session()
        s.userId = "1"; s.token = "t"; s.base64Cert = "c"; s.signIkm = "ikm"
        val o = s.toJson()
        assertFalse(o.has("proto"))
        val back = LeapApi.Session.fromJson(o)
        assertFalse(back.v2())
        assertTrue(back.usable())
    }

    @Test
    fun theRealTransportOnlyTalksToTheGlobalServersOwnPaths() {
        val h = LeapHttps(null)
        for ((origin, path) in listOf("https://evil.example" to LeapApi.V2_PATH_LOGIN, LeapApi.BASE_URL to LeapApi.V2_PATH_LOGIN,
            LeapApi.V2_GLOBAL_ORIGIN to "/otra/ruta")) {
            try {
                h.send(null, "POST", origin, path, HashMap(), "")
                fail("debía rechazar $origin$path")
            } catch (e: java.io.IOException) {
                assertTrue(e.message!!.contains("ruta no permitida"))
            }
        }
    }
}
