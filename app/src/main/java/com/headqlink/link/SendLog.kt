package com.headqlink.link

import android.content.Context
import java.io.File
import java.io.RandomAccessFile

/**
 * El registro que acompaña a un «Enviar a Qonecta»: el resumen y el final de los ficheros más nuevos (los mismos que
 * elige «Exportar log»: sin viajes ni capturas), como texto, en un tope que la web admite, y limpio de posiciones,
 * direcciones, claves y correos (la web lo vuelve a limpiar).
 */
internal object SendLog {
    const val MAX = 900_000
    private const val PER_FILE = 220_000
    /** Ninguna línea útil es más larga; una sin fin haría eternas las reglas. */
    private const val LINE = 4_000

    private val rules: List<Pair<Regex, String>> = listOf(
        Regex("(?i)\\b(lat|latitude|latitud|lon|lng|long|longitude|longitud)\\b([\"']?\\s*[=:]\\s*[\"']?)-?\\d{1,3}[.,]\\d+") to "$1$2[gps]",
        Regex("(?<![\\d.])-?\\d{1,3}\\.\\d{3,}\\s*[,;/ ]\\s*-?\\d{1,3}\\.\\d{3,}(?![\\d.])") to "[gps]",
        Regex("(?i)\\bqct_[0-9a-f]{16,}") to "[token]",
        Regex("(?i)\\b(Bearer|Basic)\\s+[A-Za-z0-9._~+/=-]{8,}") to "$1 [token]",
        Regex("(?i)\\b(user(?:name)?|pass(?:word)?|token|api_?key|pwd)=[^\\s&\"']+") to "$1=[hidden]",
        Regex("://[^\\s/@:]{1,200}:[^\\s/@]{1,200}@") to "://[hidden]@",
        Regex("[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9-]{1,63}(?:\\.[A-Za-z0-9-]{1,63})+") to "[email]",
        Regex("(?i)\\b(?:[0-9a-f]{2}:){5}[0-9a-f]{2}\\b") to "[address]",
        Regex("\\b(?=[0-9]{0,11}[A-HJ-NPR-Z])[A-HJ-NPR-Z0-9]{11}\\d{6}\\b") to "[vin]",
    )

    /** Puro. */
    fun clean(raw: String): String = raw.lineSequence().joinToString("\n") { l ->
        rules.fold(Redact.line(l.take(LINE))) { s, (r, to) -> r.replace(s, to) }
    }

    fun build(c: Context): String {
        L.flush()
        CarTrace.flush()
        PerfTrace.flush()
        QdTrace.flush(3_000)
        val base = c.getExternalFilesDir(null) ?: return ""
        val sel = HqlLogExport.select(base)
        return clean(assemble(HqlLogExport.summary(c, base, sel), sel.included))
    }

    /** Puro salvo leer los ficheros: el resumen y, de cada uno, el final, hasta [MAX]. */
    fun assemble(summary: String, files: List<Pair<String, File>>): String = buildString {
        append(summary)
        // Lo último primero: el tope no debe dejar fuera el fichero de la sesión que falló.
        for ((name, f) in files.sortedByDescending { it.second.lastModified() }) {
            val room = MAX - length - name.length - 20
            if (room < 2_000) break
            append("\n--- ").append(name).append(" ---\n").append(tail(f, minOf(PER_FILE, room)))
        }
    }.take(MAX)

    private fun tail(f: File, max: Int): String = try {
        RandomAccessFile(f, "r").use { r ->
            val n = minOf(r.length(), max.toLong()).toInt()
            r.seek(r.length() - n)
            val b = ByteArray(n)
            r.readFully(b)
            val s = String(b, Charsets.UTF_8)
            // Si se empieza a media línea, desde la siguiente.
            if (n < r.length()) s.substringAfter('\n', s) else s
        }
    } catch (e: java.io.IOException) {
        "(no se pudo leer)\n"
    }
}
