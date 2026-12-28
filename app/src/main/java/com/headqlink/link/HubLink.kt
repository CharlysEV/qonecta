package com.headqlink.link

import android.content.Context
import android.os.Build
import com.andrerinas.openheadunit.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * La cuenta de qonecta.app en el móvil: vincular con un código que se aprueba en la web, y «Enviar a Qonecta» (un fallo,
 * una idea o el registro). Solo para eso: las versiones nuevas siguen llegando de GitHub (UpdateCheck). La clave que da la
 * web vive en unas preferencias aparte (no van en la copia de ajustes) y solo sirve para esto; se puede quitar desde aquí o
 * desde la web. Todo bloquea: fuera del hilo principal.
 */
internal object HubLink {
    const val BASE = "https://qonecta.app"
    private const val PREFS = "hql_hub"
    private const val K_TOKEN = "token"
    private const val K_ACCOUNT = "account"

    class Start(val deviceCode: String, val userCode: String, val url: String, val expiresSec: Int, val intervalSec: Int)
    enum class Poll { PENDING, SLOW, DENIED, EXPIRED, APPROVED, OFFLINE }
    enum class Result { SENT, RELINK, TOO_MANY, FAILED }
    class Sent(val kind: String, val body: String, val status: String, val reply: String, val createdAt: String)

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isLinked(c: Context): Boolean = !prefs(c).getString(K_TOKEN, null).isNullOrEmpty()

    fun account(c: Context): String = prefs(c).getString(K_ACCOUNT, "").orEmpty().ifEmpty { "qonecta.app" }

    private fun forget(c: Context) = prefs(c).edit().clear().apply()

    fun start(): Start? = try {
        val label = "Qonecta+ · " + (Build.MANUFACTURER + " " + Build.MODEL).trim()
        val (code, j) = request("POST", "/api/car-link/start", null, JSONObject().put("label", label).put("edition", "qonecta_plus"))
        if (code != 200 || j == null) null
        else Start(j.getString("device_code"), j.getString("user_code"), safeUrl(j.optString("verification_uri_complete")),
            j.optInt("expires_in", 600), j.optInt("interval", 5).coerceIn(3, 30))
    } catch (e: Exception) {
        L.w("qonecta.app: pedir el código: " + Http.safeError(e))
        null
    }

    /** Puro: solo se abre en el navegador una dirección de qonecta.app. */
    fun safeUrl(u: String): String = if (u.startsWith("$BASE/")) u else "$BASE/?link"

    fun poll(c: Context, deviceCode: String): Poll {
        return try {
            val (code, j) = request("POST", "/api/car-link/poll", null, JSONObject().put("device_code", deviceCode))
            if (code == 429) return Poll.SLOW
            when (j?.optString("status")) {
                "pending" -> Poll.PENDING
                "slow_down" -> Poll.SLOW
                "denied" -> Poll.DENIED
                "expired" -> Poll.EXPIRED
                "approved" -> {
                    val token = j.optString("car_token")
                    if (!token.startsWith("qct_")) return Poll.OFFLINE
                    prefs(c).edit().putString(K_TOKEN, token).putString(K_ACCOUNT, j.optString("account")).apply()
                    L.i("qonecta.app: móvil vinculado")
                    Poll.APPROVED
                }
                else -> Poll.OFFLINE
            }
        } catch (e: Exception) {
            Poll.OFFLINE
        }
    }

    fun unlink(c: Context) {
        val token = prefs(c).getString(K_TOKEN, null)
        forget(c)
        if (token.isNullOrEmpty()) return
        try {
            request("POST", "/api/car-link/unlink", token, null)
        } catch (e: Exception) {
            L.w("qonecta.app: desvincular: " + Http.safeError(e))
        }
    }

    fun send(c: Context, kind: String, text: String, log: String): Result {
        val token = prefs(c).getString(K_TOKEN, null)
        if (token.isNullOrEmpty()) return Result.RELINK
        val body = JSONObject().put("kind", kind).put("body", text)
            .put("locale", java.util.Locale.getDefault().language)
        if (log.isNotBlank()) body.put("log", log)
        val code = try {
            request("POST", "/api/app-report", token, body).first
        } catch (e: Exception) {
            L.w("qonecta.app: enviar: " + Http.safeError(e))
            0
        }
        L.i("qonecta.app: enviado $kind · registro ${log.length} · HTTP $code")
        return when (code) {
            201 -> Result.SENT
            401 -> {
                forget(c)
                Result.RELINK
            }
            429 -> Result.TOO_MANY
            else -> Result.FAILED
        }
    }

    fun sent(c: Context): List<Sent> {
        val token = prefs(c).getString(K_TOKEN, null) ?: return emptyList()
        return try {
            val a = request("GET", "/api/app-report", token, null).second?.optJSONArray("reports") ?: return emptyList()
            (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map {
                Sent(it.optString("kind"), it.optString("body"), it.optString("status"), it.optString("reply"), it.optString("created_at"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun request(method: String, path: String, token: String?, body: JSONObject?): Pair<Int, JSONObject?> {
        val c = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 15_000
            c.readTimeout = 45_000
            c.instanceFollowRedirects = false
            c.useCaches = false
            c.setRequestProperty("User-Agent", "QonectaPlus/" + BuildConfig.VERSION_NAME)
            c.setRequestProperty("Accept", "application/json")
            if (token != null) c.setRequestProperty("Authorization", "Bearer $token")
            if (method == "POST") {
                val b = body?.toString()?.toByteArray(Charsets.UTF_8) ?: ByteArray(0)
                c.doOutput = true
                if (body != null) c.setRequestProperty("Content-Type", "application/json")
                c.setFixedLengthStreamingMode(b.size)
                c.outputStream.use { it.write(b) }
            }
            val code = c.responseCode
            val s = (if (code >= 400) c.errorStream else c.inputStream)?.use { it.readBytes() }
            val j = s?.takeIf { it.size < 1_000_000 }?.let { runCatching { JSONObject(String(it, Charsets.UTF_8)) }.getOrNull() }
            return code to j
        } finally {
            c.disconnect()
        }
    }
}
