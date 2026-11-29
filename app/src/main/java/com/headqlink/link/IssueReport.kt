package com.headqlink.link

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.andrerinas.openheadunit.R
import com.andrerinas.openheadunit.utils.ToastUtils
import java.net.URLEncoder

/**
 * «Informar de un problema» (menú del móvil y Diagnóstico): guarda el log en Descargas/Qonecta con un tope que GitHub
 * admite como adjunto ([HqlLogExport.GITHUB_ZIP_BYTES]) y abre en el navegador el formulario de incidencias del
 * repositorio (`.github/ISSUE_TEMPLATE/bug_report.yml`) con la versión, el móvil, Android Auto y la conexión ya
 * escritos. El usuario escribe qué pasó y a qué hora, adjunta el ZIP y envía: la app no sube nada sola (para eso haría
 * falta una clave de GitHub dentro de la app, que cualquiera podría sacar). Alternativa sin cuenta: la hoja de compartir
 * de siempre (Telegram, correo…).
 */
internal object IssueReport {
    /** El formulario del repositorio; los nombres de los campos son sus `id`. */
    const val TEMPLATE = "bug_report.yml"
    val NEW_ISSUE: String = About.REPO_URL + "/issues/new"

    /** La app de GitHub: con ella, el enlace no lleva el formulario relleno ni deja adjuntar el ZIP igual de fácil. */
    const val GITHUB_APP = "com.github.android"

    /** Lo que se escribe solo en el formulario. */
    class Fields(val version: String, val phone: String, val aa: String, val link: String, val logName: String)

    /** Cada campo, como mucho esto (la URL entera no debe pasar de unos 8 KB). */
    const val MAX_FIELD = 200

    /** Puro: la URL del formulario nuevo con los campos rellenos. */
    fun url(f: Fields): String {
        val log = if (f.logName.isEmpty()) "" else "Downloads/Qonecta/${f.logName}"
        val q = linkedMapOf(
            "template" to TEMPLATE,
            "version" to f.version,
            "phone" to f.phone,
            "aa" to f.aa,
            "link" to f.link,
            "log" to log,
        )
        return NEW_ISSUE + "?" + q.entries.filter { it.value.isNotEmpty() }
            .joinToString("&") { it.key + "=" + enc(it.value.take(MAX_FIELD)) }
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /** Los datos de este móvil y de la app para el formulario. */
    fun fields(ctx: Context, logName: String): Fields {
        val cfg = Config(ctx)
        val version = com.andrerinas.openheadunit.BuildConfig.VERSION_NAME + " (" +
            com.andrerinas.openheadunit.BuildConfig.GIT_SHA + ")"
        val phone = Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE +
            " (API " + Build.VERSION.SDK_INT + ")"
        val aa = try {
            AaVersions.lastName() ?: AaVersions.read(ctx) ?: ""
        } catch (e: RuntimeException) {
            ""
        }
        val link = try {
            LinkState.linkModeFor(cfg) + " · " + LinkState.engineFor(cfg) + " · " + cfg.mode()
        } catch (e: RuntimeException) {
            ""
        }
        return Fields(version, phone, aa, link, logName)
    }

    /**
     * El navegador por defecto (el que abre una web cualquiera), para que el formulario no lo coja la app de GitHub; null
     * si no se sabe (entonces, el enlace normal).
     */
    private fun browserPackage(ctx: Context): String? {
        return try {
            val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/")).addCategory(Intent.CATEGORY_BROWSABLE)
            val pm = ctx.packageManager
            val def = pm.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            pickBrowser(def, pm.queryIntentActivities(probe, 0).mapNotNull { it.activityInfo?.packageName })
        } catch (e: RuntimeException) {
            null
        }
    }

    /**
     * Puro: el navegador a usar. El por defecto si lo hay (no «android», que es el selector, ni la app de GitHub); si no,
     * el primero de los que abren webs que no sea la app de GitHub; null si ninguno.
     */
    fun pickBrowser(defaultPkg: String?, candidates: List<String>): String? {
        if (!defaultPkg.isNullOrEmpty() && defaultPkg != "android" && defaultPkg != GITHUB_APP) return defaultPkg
        return candidates.firstOrNull { it.isNotEmpty() && it != "android" && it != GITHUB_APP }
    }

    /** Abre la URL en el navegador; si ese navegador no la abre, con el enlace normal. false si no hay con qué. */
    private fun open(activity: Activity, url: String): Boolean {
        val uri = Uri.parse(url)
        val pkg = browserPackage(activity)
        if (pkg != null) {
            try {
                activity.startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE).setPackage(pkg))
                return true
            } catch (e: ActivityNotFoundException) {
                L.w("informar de un problema: $pkg no abre el enlace: $e")
            } catch (e: SecurityException) {
                L.w("informar de un problema: $pkg no abre el enlace: $e")
            }
        }
        return try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, uri))
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }

    /** El diálogo: qué va a pasar, que es público y la alternativa sin cuenta. Hilo principal. */
    @JvmStatic
    fun start(activity: Activity) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(activity)
            .setTitle(Str.get(R.string.hql_issue_menu))
            .setMessage(Str.get(R.string.hql_issue_text))
            .setPositiveButton(Str.get(R.string.hql_issue_github)) { _, _ -> exportThen(activity, true) }
            .setNeutralButton(Str.get(R.string.hql_issue_share)) { _, _ -> exportThen(activity, false) }
            .setNegativeButton(Str.get(R.string.hql_cancel), null)
            .show()
    }

    private fun exportThen(activity: Activity, github: Boolean) {
        ToastUtils.showToast(activity, Str.get(R.string.hql_export_running), Toast.LENGTH_SHORT, true)
        Thread({
            try {
                val ex = HqlLogExport.export(activity, HqlLogExport.GITHUB_ZIP_BYTES)
                val url = if (github) url(fields(activity, ex.displayName)) else ""
                activity.runOnUiThread {
                    if (activity.isFinishing) return@runOnUiThread
                    if (!github) {
                        ToastUtils.showToast(activity, Str.get(R.string.hql_export_done, ex.where), Toast.LENGTH_LONG, true)
                        try {
                            activity.startActivity(HqlLogExport.shareIntent(ex))
                        } catch (e: RuntimeException) {
                            L.w("no se pudo abrir la hoja de compartir: $e")
                        }
                        return@runOnUiThread
                    }
                    L.i("informar de un problema: log ${ex.displayName} listo; abro el formulario de GitHub")
                    if (open(activity, url)) {
                        ToastUtils.showToast(activity, Str.get(R.string.hql_issue_attach, ex.where), Toast.LENGTH_LONG, true)
                    } else {
                        ToastUtils.showToast(activity, Str.get(R.string.hql_issue_no_browser, ex.where), Toast.LENGTH_LONG, true)
                    }
                }
            } catch (e: Exception) {
                L.e("informar de un problema: exportar el log", e)
                activity.runOnUiThread {
                    ToastUtils.showToast(activity, Str.get(R.string.hql_export_failed, e.message.toString()), Toast.LENGTH_LONG, true)
                }
            }
        }, "hql-report").start()
    }
}
