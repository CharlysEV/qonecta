package com.headqlink.link

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.andrerinas.openheadunit.BuildConfig
import com.andrerinas.openheadunit.aap.AapTransport
import com.andrerinas.openheadunit.aap.protocol.messages.EnergyModelSensorEvent
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Le pasa a Google Maps la batería del coche mientras Android Auto está conectado, para que calcule con qué % se llega y
 * dónde cargar: manda la ficha (AaEnergyModel) en cuanto el móvil la pide y hay dato, y otra vez cuando cambian la
 * batería o el tiempo. El % es el de la nube de Leapmotor (o Mate), así que entre dos lecturas se resta lo que el modelo
 * calcula que se ha gastado. Solo eléctricos puros: a un REEV, Maps lo mandaría a cargar cada cien kilómetros.
 */
object AaEnergyFeed {
    /** El % que tiene Maps ahora, o -1 si no tiene ninguno (para los ajustes). */
    @JvmStatic
    fun sentPct(): Int {
        val s = sent
        return if (s == null || transport?.isAlive != true) -1 else (s.energyWh * 100.0 / s.capacityWh).roundToInt()
    }

    private val handler by lazy { Handler(Looper.getMainLooper()) }

    @Volatile
    private var transport: AapTransport? = null
    private var app: Context? = null

    @Volatile
    private var sent: Sent? = null
    private var waitingLogged = false
    private var lastForecastLog = ""
    private val estimate = SinceReading()

    private data class Sent(val energyWh: Int, val capacityWh: Int, val outsideC: Double, val atMs: Long)

    private val tick = object : Runnable {
        override fun run() {
            val current = transport ?: return
            if (!current.isAlive) return stop()
            runCatching { app?.let { sendIfNeeded(it, current, CarCloud.car()) } }.onFailure { L.w("batería en Maps: ${it.javaClass.simpleName}") }
            handler.postDelayed(this, if (sent == null) WAIT_MS else TICK_MS)
        }
    }

    /** ¿Se le ofrece a Android Auto? Con el ajuste puesto, un eléctrico puro y de dónde sacar la batería. */
    @JvmStatic
    fun offered(context: Context): Boolean = runCatching {
        val store = CarCloudStore(context)
        val cs = CarCloud.car()
        val source = (store.hasIdentity() && store.hasSession() && store.enabled()) || MateFeed.seen(context) ||
            cs?.hasData() == true
        Config(context).mapsBattery() && source && !isReev(cs)
    }.getOrDefault(false)

    /** El móvil pide la ficha del coche. */
    fun onRequested(context: Context, transport: AapTransport) {
        L.i("batería en Maps: Android Auto la pide")
        handler.post {
            this.transport = transport
            app = context.applicationContext
            sent = null
            waitingLogged = false
            lastForecastLog = ""
            // Sin el modo extendido nadie más está leyendo la nube.
            CarCloud.acquire(context.applicationContext, OWNER)
            handler.removeCallbacks(tick)
            tick.run()
        }
    }

    private fun stop() {
        handler.removeCallbacks(tick)
        transport = null
        sent = null
        app = null
        CarCloud.release(OWNER)
    }

    private fun isReev(cs: CarCloud.Snapshot?): Boolean =
        CarSpec.current().reev || (cs != null && cs.hasData() && cs.status.reev())

    internal fun sendIfNeeded(context: Context, transport: AapTransport, cs: CarCloud.Snapshot?) {
        if (!Config(context).mapsBattery()) return
        // Ofrecida antes de saberlo: un REEV que se descubre después sigue sin recibir nada.
        if (isReev(cs)) return
        // Los datos inventados de la demostración nunca van a un Maps de verdad (sí en las compilaciones de prueba).
        if (cs != null && cs.demo && !BuildConfig.DEBUG) return
        val now = DemoMode.wallClockMs()
        // En el coche virtual vale la última lectura aunque sea de ayer: es para verlo, no para viajar.
        val virtual = RoutePlanner.testMode()
        val real = cs?.soc(now, if (virtual) Long.MAX_VALUE else CarCloud.SOC_MAX_AGE_MS) ?: Double.NaN
        val capacity = ((cs?.capacityKwh?.takeIf { it > 0 } ?: CarSpec.current().grossKwh) * 1000).roundToInt()
        val soc = if (cs == null || real.isNaN()) {
            Double.NaN
        } else {
            estimate.pct(
                real, capacity / 1000.0, cs.dataTimeMs(), RoutePlanner.get()?.sensorSnapshot()?.kwhTotal ?: Double.NaN,
                !virtual && CarCloud.socStale(cs, now),
            )
        }
        if (soc.isNaN() || soc <= 0.0) {
            if (!waitingLogged) L.i("batería en Maps: aún no hay un dato reciente del coche, se espera")
            waitingLogged = true
            return
        }
        val energy = (capacity * soc / 100.0).roundToInt()
        val outside = CarSensors.outsideTempC()
        val at = SystemClock.elapsedRealtime()
        if (!isDue(sent?.energyWh, sent?.outsideC ?: Double.NaN, at - (sent?.atMs ?: 0L), energy, outside)) return
        val bytes = AaEnergyModel.build(CarSpec.current(), capacity, energy, outside)
        if (!transport.send(EnergyModelSensorEvent(bytes))) return
        val first = sent == null
        val before = sentPct()
        sent = Sent(energy, capacity, outside, at)
        if (first || sentPct() != before) {
            L.i("batería en Maps: enviado ${soc.roundToInt()} % ($energy de $capacity Wh, ${bytes.size} bytes)")
        }
    }

    /** Mensaje de navegación 0x8008: lo que Maps cree que hará la batería en la ruta. */
    fun onForecast(data: ByteArray, offset: Int, length: Int) {
        val forecast = AaEnergyForecast.parse(data, offset, length)
        val text = forecast?.let { describe(it, sent?.capacityWh ?: 0) } ?: "nada"
        if (text != lastForecastLog) {
            lastForecastLog = text
            L.i("batería en Maps: contesta $text")
        }
    }

    internal fun describe(forecast: AaEnergyForecast, capacityWh: Int): String {
        val stops = forecast.stops.joinToString(", ") { stop ->
            val left = when {
                stop.energyWh == null -> "?"
                capacityWh > 0 -> "${(stop.energyWh * 100.0 / capacityWh).roundToInt()} %"
                else -> "${stop.energyWh} Wh"
            }
            val charge = if (stop.chargerWatts > 0) " (cargar ${stop.chargeSeconds / 60} min a ${stop.chargerWatts / 1000} kW)" else ""
            "$left en ${stop.meters / 1000} km$charge"
        }
        val empty = forecast.emptyAtMeters?.let { " · vacía en ${it / 1000} km" }.orEmpty()
        return (stops + empty).ifBlank { "nada" }
    }

    /** Enseguida si algo cambia, y de vez en cuando de todas formas por si el móvil lo ha perdido. */
    internal fun isDue(sentWh: Int?, sentC: Double, ageMs: Long, energyWh: Int, outsideC: Double): Boolean {
        if (sentWh == null || ageMs >= REPEAT_MS) return true
        if (abs(energyWh - sentWh) >= MIN_CHANGE_WH) return true
        return !outsideC.isNaN() && (sentC.isNaN() || abs(outsideC - sentC) >= MIN_CHANGE_C)
    }

    /**
     * El % de ahora a partir de la última lectura de la nube: le resta lo gastado desde que llegó. Un primer dato ya viejo
     * con el coche desenchufado no vale (ha podido conducirse sin cobertura); si envejece durante el viaje, se sigue
     * restando.
     */
    internal class SinceReading {
        private var dataMs = Long.MIN_VALUE
        private var kwhAtReading = Double.NaN
        private var trusted = false

        fun pct(real: Double, capacityKwh: Double, readingMs: Long, kwhNow: Double, stale: Boolean): Double {
            if (readingMs != dataMs || kwhNow < kwhAtReading) {
                dataMs = readingMs
                kwhAtReading = kwhNow
                trusted = !stale
            } else if (kwhAtReading.isNaN()) {
                kwhAtReading = kwhNow
            }
            if (!stale) trusted = true
            if (!trusted) return Double.NaN
            return RoutePlanner.estimatedSoc(real, capacityKwh, kwhNow - kwhAtReading)
        }
    }

    private const val OWNER = "maps"
    private const val TICK_MS = 5_000L
    private const val WAIT_MS = 2_000L
    private const val REPEAT_MS = 30_000L
    private const val MIN_CHANGE_WH = 100
    private const val MIN_CHANGE_C = 2.0
}
