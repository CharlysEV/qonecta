package com.headqlink.link

import com.google.protobuf.CodedOutputStream
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The car's «energy sheet» for Google Maps (Android Auto sensor 23): how much battery it has now, how much fits, what
 * it weighs, how it rolls and how fast it charges. With it Maps works out the battery on arrival and the charging
 * stops. The percentage alone (sensor 6) is not enough: the phone never even asks for it.
 *
 * Pure: car spec and live values in, bytes out. Everything is in SI units (Wh, W, N, m/s, °C) and only what we know
 * goes in; the rest of the format is left out on purpose.
 */
internal object AaEnergyModel {
    /** Driver and some luggage on top of the kerb weight. */
    private const val LOAD_KG = 120.0
    private const val GRAVITY = 9.81
    private const val ROLLING = 0.011
    private const val AIR_DENSITY = 1.225f
    /** Below this the tyres and the transmission roll worse, a bit more with each degree. */
    private const val MILD_TEMP_C = 15.0
    private const val COLD_ROLLING_PER_C = 0.012
    private const val COLD_STEP_C = 5.0
    /** The speed at which the sheet must spend what our own route planner says (110 km/h). */
    private const val MATCH_SPEED_MS = 110.0 / 3.6
    private const val CHARGER_EFFICIENCY = 0.95
    private const val DEFAULT_TEMP_C = 20.0

    /** Charger powers with a time table, in W: from a home socket to the fastest motorway chargers. */
    internal val CHARGER_WATTS = intArrayOf(
        2_300, 7_400, 11_000, 22_000, 25_000, 50_000, 75_000, 100_000, 150_000, 200_000, 250_000, 300_000, 350_000,
    )

    /** Heating, air conditioning and electronics at each outside temperature, in W. */
    private val AUX_WATTS = listOf(
        -20.0 to 4500, -10.0 to 3300, -5.0 to 2700, 0.0 to 2200, 5.0 to 1600, 10.0 to 1000, 15.0 to 600,
        20.0 to 450, 25.0 to 600, 30.0 to 1000, 35.0 to 1500, 40.0 to 2000,
    )
    private const val ELECTRONICS_W = 350

    data class RoadLoad(val constantN: Double, val quadratic: Double)

    /**
     * @param capacityWh usable battery, [energyWh] what is left in it now.
     * @param outsideC outside temperature, NaN when nobody knows it.
     */
    fun build(
        spec: CarSpec,
        capacityWh: Int,
        energyWh: Int,
        outsideC: Double,
    ): ByteArray {
        val temp = if (outsideC.isNaN()) DEFAULT_TEMP_C else outsideC.coerceIn(-40.0, 55.0)
        val road = roadLoad(spec, temp)
        return message {
            message(1) {
                quantity(2, massKg(spec).roundToInt())
                // Zero makes Maps throw the whole sheet away.
                quantity(3, energyWh.coerceIn(1, capacityWh))
                quantity(4, capacityWh)
                float(6, AIR_DENSITY)
                float(7, temp.toFloat())
                uint(9, (motorKw(spec) * 1000).roundToInt())
                uint(10, (spec.peakDcKw * 1000).roundToInt())
            }
            message(2) {
                message(1) { float(1, road.constantN.toFloat()) }
                message(2) { float(1, 0f) }
                message(3) { float(1, road.quadratic.toFloat()) }
            }
            message(3) {
                for (speed in SPEEDS_MS) message(7) {
                    float(1, speed.toFloat())
                    for (watts in wheelPowers(spec)) message(2) {
                        sint(1, watts)
                        quantity(2, drivetrainLossW(speed, watts.toDouble()).roundToInt())
                    }
                }
            }
            message(4) {
                for (pct in intArrayOf(0, 20, 40, 60, 80, 90, 95, 100)) message(1) {
                    int(1, whAt(pct.toDouble(), capacityWh))
                    uint(2, maxRegenW(spec, pct))
                }
            }
            message(5) {
                for (watts in batteryPowers(spec)) message(4) {
                    sint(1, watts)
                    quantity(2, batteryLossW(watts.toDouble(), capacityWh).roundToInt())
                }
            }
            for ((celsius, watts) in AUX_WATTS) message(7) {
                float(1, celsius.toFloat())
                quantity(2, watts - ELECTRONICS_W)
                quantity(4, watts)
            }
            message(8) {
                for (charger in CHARGER_WATTS) message(1) {
                    int(1, charger)
                    for ((missingWh, seconds) in chargeTable(spec, capacityWh, charger)) message(2) {
                        int(1, missingWh)
                        int(2, seconds)
                    }
                }
            }
        }
    }

    internal fun massKg(spec: CarSpec): Double =
        spec.massKg + LOAD_KG

    /** The most the motor gives. CarSpec does not have it: nothing else in the app needs it. */
    internal fun motorKw(spec: CarSpec): Double = when {
        spec.isT03 -> 70.0
        spec === CarSpec.C10_PROMAX -> 220.0
        else -> 160.0
    }

    /** Aerodynamic drag, N per (m/s)² with the air at [AIR_DENSITY]. */
    private fun drag(spec: CarSpec): Double = 0.5 * AIR_DENSITY * spec.cda

    /**
     * Rolling plus air drag, both moved by the same factor so that at 110 km/h, on the flat and with mild weather, the
     * car spends exactly what the Route tab says for that variant. So both planners start from the same consumption.
     */
    internal fun roadLoad(spec: CarSpec, outsideC: Double): RoadLoad {
        val rolling = massKg(spec) * GRAVITY * ROLLING
        val drag = drag(spec)
        val v = MATCH_SPEED_MS
        val targetW = plannerKwhPer100(spec) * 1000.0 / 100.0 * 110.0
        // Bisection: more force means more losses too, so there is no direct formula.
        var low = 0.3
        var high = 3.0
        repeat(40) {
            val mid = (low + high) / 2
            val wheel = mid * (rolling + drag * v * v) * v
            if (batteryPowerW(v, wheel, (spec.grossKwh * 1000).roundToInt(), 20.0) < targetW) low = mid else high = mid
        }
        val factor = (low + high) / 2
        // In steps: Maps plans the route again each time this changes noticeably.
        val coldSteps = ((MILD_TEMP_C - outsideC) / COLD_STEP_C).toInt().coerceAtLeast(0)
        val cold = 1.0 + COLD_ROLLING_PER_C * COLD_STEP_C * coldSteps
        return RoadLoad(factor * rolling * cold, factor * drag)
    }

    /** What our Route tab counts at 110 km/h on the flat with mild weather, kWh/100 km. */
    internal fun plannerKwhPer100(spec: CarSpec): Double {
        val wheelKw = (0.5 * AIR_DENSITY * spec.cda * MATCH_SPEED_MS * MATCH_SPEED_MS +
            EnergyModel.CRR * (spec.massKg + 90) * GRAVITY) * MATCH_SPEED_MS / 1000
        return (wheelKw / EnergyModel.DRIVE_EFF + EnergyModel.AUX_KW + 0.1) / 110.0 * 100.0
    }

    /** Power leaving the battery for a power at the wheels, with its losses and the extras. */
    internal fun batteryPowerW(speedMs: Double, wheelW: Double, capacityWh: Int, outsideC: Double): Double {
        val terminals = wheelW + drivetrainLossW(speedMs, wheelW) + auxW(outsideC)
        return terminals + batteryLossW(terminals, capacityWh)
    }

    internal fun auxW(celsius: Double): Double {
        val first = AUX_WATTS.first()
        val last = AUX_WATTS.last()
        if (celsius <= first.first) return first.second.toDouble()
        if (celsius >= last.first) return last.second.toDouble()
        val i = AUX_WATTS.indexOfFirst { it.first >= celsius }
        val (t1, w1) = AUX_WATTS[i]
        val (t0, w0) = AUX_WATTS[i - 1]
        return w0 + (w1 - w0) * (celsius - t0) / (t1 - t0)
    }

    private val SPEEDS_MS = doubleArrayOf(0.0, 4.0, 8.0, 12.0, 16.0, 20.0, 25.0, 30.0, 35.0, 40.0, 46.0)

    private fun wheelPowers(spec: CarSpec): List<Int> =
        powers((motorKw(spec) * 1000).roundToInt())

    private fun batteryPowers(spec: CarSpec): List<Int> =
        powers((motorKw(spec) * 1100).roundToInt())

    /** From strong regeneration to full power, closer together where one really drives. Ascending. */
    private fun powers(maxW: Int): List<Int> =
        (listOf(-100, -80, -60, -40, -30, -20, -10, -5, 0, 5, 10, 15, 20, 30, 40, 60, 80, 100, 140).map { it * 1000 }
            .filter { it < maxW } + maxW)

    /** Motor, inverter and gears: something for spinning at that speed and a share of the power they carry. */
    internal fun drivetrainLossW(speedMs: Double, wheelW: Double): Double {
        val p = abs(wheelW)
        return 150.0 + 12.0 * speedMs + 0.4 * speedMs * speedMs + 0.055 * p + 1.2e-7 * p * p
    }

    /** Heat inside the battery: with the square of the power, and less the bigger the battery. */
    internal fun batteryLossW(terminalW: Double, capacityWh: Int): Double =
        3.7e-7 * (70_000.0 / capacityWh.coerceAtLeast(10_000)) * terminalW * terminalW

    /** The most it can take back when braking: a full battery takes nearly nothing. */
    internal fun maxRegenW(spec: CarSpec, pct: Int): Int {
        val top = min(motorKw(spec) * 0.6, 120.0) * 1000
        return when {
            pct <= 80 -> top
            pct <= 90 -> top * 0.7
            pct <= 95 -> top * 0.35
            else -> 5_000.0
        }.roundToInt()
    }

    private fun whAt(pct: Double, capacityWh: Int): Int = (capacityWh * pct / 100.0).roundToInt()

    /** Power into the battery at that charge, from the car's own curve and the charger's limit. */
    internal fun chargePowerW(spec: CarSpec, pct: Double, chargerW: Int): Double {
        val offered = chargerW * CHARGER_EFFICIENCY
        if (chargerW <= 22_000) return min(offered, spec.acKw * 1000 * CHARGER_EFFICIENCY)
        val kw = ChargePlanner.carPowerKw(pct, spec.peakDcKw)
        return min(offered, kw * 1000)
    }

    /**
     * Pairs of (Wh missing to be full, seconds to be full), from empty to nearly full: the order in which cars that
     * already work with Maps send it.
     */
    internal fun chargeTable(
        spec: CarSpec,
        capacityWh: Int,
        chargerW: Int,
    ): List<Pair<Int, Int>> {
        val slice = 0.5
        val slices = (100 / slice).roundToInt()
        val secondsFrom = DoubleArray(slices + 1)
        for (i in slices - 1 downTo 0) {
            val watts = chargePowerW(spec, (i + 0.5) * slice, chargerW)
            secondsFrom[i] = secondsFrom[i + 1] + capacityWh * slice / 100.0 * 3600.0 / watts
        }
        val points = (0..90 step 5) + (91..99)
        return points.map { pct -> whAt(100.0 - pct, capacityWh) to secondsFrom[(pct / slice).roundToInt()].roundToInt() }
    }

    // --- Writing the message -------------------------------------------------------------------------------------

    private class Fields {
        val bytes = ByteArrayOutputStream()
        val out: CodedOutputStream = CodedOutputStream.newInstance(bytes)

        fun int(field: Int, value: Int) = out.writeInt32(field, value)
        fun uint(field: Int, value: Int) = out.writeUInt32(field, value)
        fun sint(field: Int, value: Int) = out.writeSInt32(field, value)
        fun float(field: Int, value: Float) = out.writeFloat(field, value)
        fun quantity(field: Int, value: Int) = message(field) { int(1, value) }
        fun message(field: Int, body: Fields.() -> Unit) = out.writeByteArray(field, message(body))
    }

    private fun message(body: Fields.() -> Unit): ByteArray {
        val fields = Fields()
        fields.body()
        fields.out.flush()
        return fields.bytes.toByteArray()
    }
}
