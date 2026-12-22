package com.headqlink.link

import android.app.Application
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/** La batería del coche en la barra junto a Android Auto (#208). */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [35], application = Application::class)
class RailCarBatteryTest {
    private val min = 60_000L

    private fun snap(socPct: Int, ageMs: Long, now: Long): CarCloud.Snapshot {
        val sig = JSONObject().put("1204", socPct)
        val data = JSONObject().put("collectTime", now - ageMs).put("signal", sig)
        return CarCloud.Snapshot(CarCloud.State.OK, LeapStatus.parse(data), now, 100, 67.0, "C10", 0, false)
    }

    @Test
    fun freshDataShowsPlainPercent() {
        val now = System.currentTimeMillis()
        val s = snap(78, 5 * min, now)
        assertEquals(78, RailCarBattery.percent(s, now))
        assertEquals("78 %", RailCarBattery.text(78, s, now))
    }

    @Test
    fun oldDataIsMarkedApproximate() {
        val now = System.currentTimeMillis()
        val s = snap(64, 2 * 60 * min, now)
        assertEquals(64, RailCarBattery.percent(s, now))
        assertEquals("\u224864 %", RailCarBattery.text(64, s, now))
        assertEquals("Coche \u224864 %", RailCarBattery.line("Coche 64 %", 64, s, now))
        assertEquals("Coche 78 %", RailCarBattery.line("Coche 78 %", 78, snap(78, 5 * min, now), now))
    }

    @Test
    fun tooOldOrMissingIsHidden() {
        val now = System.currentTimeMillis()
        assertEquals(-1, RailCarBattery.percent(snap(50, 7 * 60 * min, now), now))
        assertEquals(-1, RailCarBattery.percent(CarCloud.Snapshot.of(CarCloud.State.OK), now))
        assertEquals(-1, RailCarBattery.percent(null, now))
    }
}
