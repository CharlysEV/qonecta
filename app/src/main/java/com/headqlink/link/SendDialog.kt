package com.headqlink.link

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.SystemClock
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.andrerinas.openheadunit.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * «Enviar a Qonecta» (menú del móvil): un fallo, una idea o el registro, y debajo lo ya enviado con nuestras respuestas.
 * La primera vez vincula el móvil con la cuenta de qonecta.app. Nada sale solo: lo escribe el usuario, elige si va el
 * registro y puede leerlo entero antes. Quien no quiera cuenta tiene «Informar de un problema» (IssueReport).
 */
internal object SendDialog {
    /** Puro: un fallo o una idea piden unas palabras; el registro solo, el registro. */
    fun canSend(kind: String, text: String, withLog: Boolean): Boolean = if (kind == "log") withLog else text.trim().length >= 5

    @JvmStatic
    fun start(a: Activity) {
        if (HubLink.isLinked(a)) form(a) else link(a)
    }

    private fun bg(a: Activity, work: () -> Unit) = Thread({
        try {
            work()
        } catch (e: RuntimeException) {
            L.e("enviar a Qonecta", e)
        }
    }, "hql-send").start()

    private fun Activity.ui(block: () -> Unit) = runOnUiThread { if (!isFinishing && !isDestroyed) block() }

    private fun label(a: Activity, s: String, color: Int, sp: Float) = TextView(a).apply {
        text = s
        textSize = sp
        setTextColor(ContextCompat.getColor(a, color))
    }

    private fun column(a: Activity): LinearLayout {
        val d = a.resources.displayMetrics.density
        return LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((24 * d).toInt(), (8 * d).toInt(), (24 * d).toInt(), 0)
        }
    }

    // ------------------------------------------------------------------ vincular

    private fun link(a: Activity) {
        val col = column(a)
        col.addView(label(a, Str.get(R.string.hql_send_link_text), R.color.hql_text, 15f))
        val code = label(a, "", R.color.hql_accent, 30f).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 8)
        }
        val state = label(a, Str.get(R.string.hql_send_link_wait_code), R.color.hql_text_dim, 14f)
        col.addView(code)
        col.addView(state)
        val dlg = MaterialAlertDialogBuilder(a)
            .setTitle(Str.get(R.string.hql_send_menu))
            .setView(ScrollView(a).apply { addView(col) })
            .setPositiveButton(Str.get(R.string.hql_send_link_open), null)
            .setNegativeButton(Str.get(R.string.hql_cancel), null)
            .create()
        dlg.show()
        val open = dlg.getButton(AlertDialog.BUTTON_POSITIVE)
        open.isEnabled = false
        bg(a) {
            val st = HubLink.start()
            if (st == null) {
                a.ui { state.text = Str.get(R.string.hql_send_no_net) }
                return@bg
            }
            a.ui {
                code.text = st.userCode
                state.text = Str.get(R.string.hql_send_link_waiting)
                open.isEnabled = true
                open.setOnClickListener {
                    try {
                        a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(st.url)).addCategory(Intent.CATEGORY_BROWSABLE))
                    } catch (e: ActivityNotFoundException) {
                        state.text = HubLink.BASE + "/?link"
                    }
                }
            }
            val until = SystemClock.elapsedRealtime() + st.expiresSec * 1000L
            var wait = st.intervalSec
            while (dlg.isShowing && SystemClock.elapsedRealtime() < until) {
                Thread.sleep(wait * 1000L)
                when (HubLink.poll(a, st.deviceCode)) {
                    HubLink.Poll.APPROVED -> {
                        a.ui {
                            dlg.dismiss()
                            form(a)
                        }
                        return@bg
                    }
                    HubLink.Poll.DENIED -> {
                        a.ui { state.text = Str.get(R.string.hql_send_link_denied); open.isEnabled = false }
                        return@bg
                    }
                    HubLink.Poll.EXPIRED -> break
                    HubLink.Poll.SLOW -> wait = minOf(wait + 3, 30)
                    HubLink.Poll.PENDING, HubLink.Poll.OFFLINE -> Unit
                }
            }
            a.ui { state.text = Str.get(R.string.hql_send_link_expired); open.isEnabled = false }
        }
    }

    // ------------------------------------------------------------------ escribir y enviar

    private fun form(a: Activity) {
        val d = a.resources.displayMetrics.density
        val col = column(a)
        col.addView(label(a, Str.get(R.string.hql_send_intro, HubLink.account(a)), R.color.hql_text_dim, 14f))
        val kinds = listOf("bug" to R.string.hql_send_bug, "idea" to R.string.hql_send_idea, "log" to R.string.hql_send_log)
        var kind = "bug"
        val group = ChipGroup(a).apply { isSingleSelection = true; isSelectionRequired = true }
        val field = EditText(a).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 4
            maxLines = 8
            gravity = Gravity.TOP or Gravity.START
            filters = arrayOf(InputFilter.LengthFilter(4000))
            hint = Str.get(R.string.hql_send_hint_bug)
        }
        val attach = CheckBox(a).apply { text = Str.get(R.string.hql_send_attach); isChecked = true }
        for ((k, s) in kinds) {
            group.addView(Chip(a).apply {
                id = View.generateViewId()
                text = Str.get(s)
                isCheckable = true
                isChecked = k == kind
                setOnClickListener {
                    kind = k
                    attach.isChecked = k != "idea"
                    attach.isEnabled = k != "log"
                    field.hint = Str.get(when (k) {
                        "bug" -> R.string.hql_send_hint_bug
                        "idea" -> R.string.hql_send_hint_idea
                        else -> R.string.hql_send_hint_log
                    })
                }
            })
        }
        col.addView(group, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = (10 * d).toInt() })
        col.addView(field, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        col.addView(attach)
        val state = label(a, "", R.color.hql_text, 15f)
        var log: String? = null
        fun outlined(s: String, f: () -> Unit) = MaterialButton(a, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = s
            setOnClickListener { f() }
        }
        col.addView(outlined(Str.get(R.string.hql_send_see_log)) {
            state.text = Str.get(R.string.hql_send_preparing)
            bg(a) {
                val l = log ?: SendLog.build(a.applicationContext).also { log = it }
                a.ui {
                    state.text = ""
                    showLog(a, l)
                }
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        col.addView(state)
        val sent = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        col.addView(sent)
        fun loadSent() = bg(a) {
            val list = HubLink.sent(a)
            a.ui {
                sent.removeAllViews()
                if (list.isEmpty()) return@ui
                sent.addView(label(a, Str.get(R.string.hql_send_list), R.color.hql_accent, 15f).apply { setPadding(0, (16 * d).toInt(), 0, 0) })
                for (r in list.take(10)) {
                    val icon = when (r.kind) { "bug" -> "🐞"; "idea" -> "💡"; else -> "📄" }
                    val st = Str.get(when (r.status) {
                        "done" -> R.string.hql_send_state_done
                        "seen" -> R.string.hql_send_state_seen
                        else -> R.string.hql_send_state_new
                    })
                    sent.addView(label(a, "$icon ${r.createdAt.take(10)} · $st", R.color.hql_text_dim, 13f).apply { setPadding(0, (10 * d).toInt(), 0, 0) })
                    if (r.body.isNotBlank()) sent.addView(label(a, r.body, R.color.hql_text_dim, 14f).apply {
                        maxLines = 3
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    })
                    if (r.reply.isNotBlank()) sent.addView(label(a, "💬 " + r.reply, R.color.hql_text, 15f))
                }
            }
        }

        val dlg = MaterialAlertDialogBuilder(a)
            .setTitle(Str.get(R.string.hql_send_menu))
            .setView(ScrollView(a).apply { addView(col) })
            .setPositiveButton(Str.get(R.string.hql_send_go), null)
            .setNegativeButton(Str.get(R.string.hql_close), null)
            .create()
        dlg.show()
        // Al final del texto y no como tercer botón: con la letra grande, tres botones no caben y se cortan.
        col.addView(outlined(Str.get(R.string.hql_send_unlink)) {
            MaterialAlertDialogBuilder(a)
                .setMessage(Str.get(R.string.hql_send_unlink_ask, HubLink.account(a)))
                .setPositiveButton(Str.get(R.string.hql_send_unlink)) { _, _ ->
                    dlg.dismiss()
                    val app = a.applicationContext
                    bg(a) { HubLink.unlink(app) }
                }
                .setNegativeButton(Str.get(R.string.hql_cancel), null)
                .show()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = (16 * d).toInt() })
        val go = dlg.getButton(AlertDialog.BUTTON_POSITIVE)
        go.setOnClickListener {
            val text = field.text.toString().trim()
            val withLog = attach.isChecked
            val k = kind
            if (!canSend(k, text, withLog)) {
                state.text = Str.get(R.string.hql_send_write_first)
                return@setOnClickListener
            }
            go.isEnabled = false
            state.text = Str.get(R.string.hql_send_sending)
            bg(a) {
                val l = if (withLog) log ?: SendLog.build(a.applicationContext) else ""
                val r = HubLink.send(a, k, text, l)
                a.ui {
                    go.isEnabled = true
                    when (r) {
                        HubLink.Result.SENT -> {
                            field.setText("")
                            log = null
                            state.text = Str.get(R.string.hql_send_sent)
                            loadSent()
                        }
                        HubLink.Result.RELINK -> {
                            // Desvinculado desde la web: se pide otro código sin cerrar lo escrito.
                            state.text = Str.get(R.string.hql_send_relink)
                            link(a)
                        }
                        HubLink.Result.TOO_MANY -> state.text = Str.get(R.string.hql_send_too_many)
                        HubLink.Result.FAILED -> state.text = Str.get(R.string.hql_send_no_net)
                    }
                }
            }
        }
        loadSent()
    }

    /** El registro entero, una fila por línea: en un solo texto, un móvil modesto se queda parado. */
    private fun showLog(a: Activity, log: String) {
        val lines = log.lines()
        val list = ListView(a).apply {
            divider = null
            isFastScrollEnabled = true
            adapter = object : BaseAdapter() {
                override fun getCount() = lines.size
                override fun getItem(position: Int) = lines[position]
                override fun getItemId(position: Int) = position.toLong()
                override fun getView(position: Int, old: View?, parent: ViewGroup?): View =
                    ((old as? TextView) ?: label(a, "", R.color.hql_text_dim, 11f).apply {
                        typeface = Typeface.MONOSPACE
                        setPadding(24, 0, 24, 0)
                    }).also { it.text = lines[position] }
            }
        }
        MaterialAlertDialogBuilder(a)
            .setTitle(Str.get(R.string.hql_send_see_log))
            .setView(list)
            .setPositiveButton(Str.get(R.string.hql_close), null)
            .show()
    }
}
