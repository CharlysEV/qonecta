package com.headqlink.link

import android.app.Application
import android.app.NotificationManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.IOException
import java.util.Random

/**
 * «Solo si me he alejado de verdad» (#240): perder el Bluetooth no es alejarse (el T03 lo apaga al quitar el contacto).
 * Con un coche de mentira y posiciones inventadas (el centro de Madrid): ni órdenes ni lecturas de verdad.
 */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [35], application = Application::class)
class AutoLockAwayTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val t0 = 1_780_000_000_000L
    private val lat = 40.4168
    private val lon = -3.7038
    private fun north(m: Double) = lat + m / 111_195.0

    private class FakeCar(vararg reads: LeapStatus) : AutoLock.Car {
        val queue = ArrayDeque(reads.toList())
        var readsDone = 0
        var locksSent = 0
        override fun ready() = true
        override fun read(): LeapStatus {
            readsDone++
            return queue.removeFirstOrNull() ?: throw IOException("sin red")
        }
        override fun lock(): Boolean {
            locksSent++
            return true
        }
        override fun pause(ms: Long) {}
    }

    private class Notes : AutoLock.Notifier {
        val got = mutableListOf<String>()
        override fun locked() { got += "locked" }
        override fun stillOpen(open: List<Int>) { got += "open:$open" }
        override fun notAway() { got += "notAway" }
        override fun unknown() { got += "unknown" }
        override fun lockFailed(why: String) { got += "failed" }
    }

    private fun status(locked: Int = 0, door: Int = 0): LeapStatus {
        val sig = JSONObject().put("1298", locked).put("1277", door).put("1278", 0).put("1279", 0).put("1280", 0).put("1281", 0)
        return LeapStatus.parse(JSONObject().put("signal", sig).put("collectTime", t0))
    }

    @Before
    fun setUp() {
        Str.init(app)
        AutoLock.resetForTest(app)
        com.headqlink.link.Config(app).putBool(AutoLock.K_ENABLED, true)
        com.headqlink.link.Config(app).putBool(AutoLock.K_ONLY_AWAY, true)
        AutoLock.markGone(app, t0)
    }

    // ------------------------------------------------------------------ ¿se ha movido?

    @Test
    fun phoneLeftInTheCarNeverCountsAsAway() {
        // El GPS de un móvil quieto baila; con su propio error, ocho minutos de posiciones no son alejarse.
        val rnd = Random(240)
        for (acc in listOf(5f, 12f, 30f, 60f)) {
            val t = AutoLockTrack()
            repeat(120) {
                val m = rnd.nextGaussian().coerceIn(-1.5, 1.5) * acc
                assertFalse("quieto con error $acc", t.add(north(m), lon, acc))
            }
        }
    }

    @Test
    fun walkingAwayCountsInUnderAMinute() {
        val t = AutoLockTrack()
        var at = -1
        for (s in 0..90 step 4) if (t.add(north(s * 1.3), lon, 6f)) { at = s; break }
        assertTrue("a los $at s", at in 25..50)
    }

    @Test
    fun oneJumpIsNotEnoughAndUselessFixesDontCount() {
        val t = AutoLockTrack()
        assertFalse(t.add(lat, lon, 8f))
        assertFalse(t.add(north(90.0), lon, 8f)) // un salto suelto
        assertFalse(t.add(north(2.0), lon, 8f))
        assertFalse(t.add(north(90.0), lon, 8f))
        // Sin precisión o con demasiado error: ni cuentan ni borran nada.
        assertFalse(t.add(north(900.0), lon, 0f))
        assertFalse(t.add(north(900.0), lon, 500f))
        assertTrue(t.add(north(92.0), lon, 8f))
    }

    @Test
    fun aCoarseFirstFixIsImprovedWhileStillNear() {
        val t = AutoLockTrack()
        assertFalse(t.add(lat, lon, 90f))
        assertFalse(t.add(north(5.0), lon, 6f))
        assertFalse(t.add(north(50.0), lon, 6f))
        assertTrue(t.add(north(55.0), lon, 6f))
    }

    // ------------------------------------------------------------------ lo que hace con el coche

    @Test
    fun notAwayWarnsInsteadOfLockingAndLockNowLocks() {
        val car = FakeCar(status(), status())
        val notes = Notes()
        assertEquals(AutoLock.Verdict.NOT_AWAY, AutoLock.run(app, car, notes, t0 + AutoLock.AWAY_MAX_MS, false, false))
        assertEquals(0, car.locksSent)
        assertEquals(listOf("notAway"), notes.got)
        // El trabajo de reserva, después, no repite el aviso.
        assertEquals(AutoLock.Verdict.NOTHING, AutoLock.run(app, car, notes, t0 + AutoLock.AWAY_MAX_MS + 45_000, false))
        // «Cerrar ya»: lo pide el usuario, sin mirar dónde está.
        assertEquals(AutoLock.Verdict.LOCK, AutoLock.run(app, car, notes, t0 + AutoLock.AWAY_MAX_MS + 60_000, true))
        assertEquals(1, car.locksSent)
        assertEquals(listOf("notAway", "locked"), notes.got)
    }

    @Test
    fun awayLocksAsAlways() {
        val car = FakeCar(status())
        val notes = Notes()
        assertEquals(AutoLock.Verdict.LOCK, AutoLock.run(app, car, notes, t0 + AutoLock.WAIT_MS, false, true))
        assertEquals(1, car.locksSent)
        assertEquals(listOf("locked"), notes.got)
    }

    @Test
    fun theJobAloneNeverLocksWithTheOptionOnAndLocksWithItOff() {
        // Sin el servicio (sin permiso de ubicación, o Android lo mató) no se sabe: aviso.
        val car = FakeCar(status(), status())
        val notes = Notes()
        assertEquals(AutoLock.Verdict.NOT_AWAY, AutoLock.run(app, car, notes, t0 + AutoLock.WAIT_MS, false))
        assertEquals(0, car.locksSent)
        // Apagada, como siempre.
        com.headqlink.link.Config(app).putBool(AutoLock.K_ONLY_AWAY, false)
        AutoLock.resetForTest(app)
        AutoLock.markGone(app, t0)
        assertEquals(AutoLock.Verdict.LOCK, AutoLock.run(app, car, notes, t0 + AutoLock.WAIT_MS, false))
        assertEquals(1, car.locksSent)
    }

    @Test
    fun alreadyLockedStaysSilentEvenIfNotAway() {
        val notes = Notes()
        assertEquals(AutoLock.Verdict.NOTHING, AutoLock.run(app, FakeCar(status(locked = 1)), notes, t0 + AutoLock.AWAY_MAX_MS, false, false))
        assertTrue(notes.got.isEmpty())
        AutoLock.markGone(app, t0 + 1)
        assertTrue(AutoLock.nothingToDo(app, FakeCar(status(locked = 1))))
        assertFalse(AutoLock.nothingToDo(app, FakeCar(status())))
        assertFalse(AutoLock.nothingToDo(app, FakeCar())) // sin red: se sigue mirando
    }

    @Test
    fun notThisTimeSettlesItAndTheGuardFitsBeforeItIsTooLate() {
        AutoLock.skip(app)
        val car = FakeCar(status())
        assertEquals(AutoLock.Verdict.NOTHING, AutoLock.run(app, car, Notes(), t0 + AutoLock.WAIT_MS, false, true))
        assertEquals(0, car.readsDone)
        assertTrue(AutoLock.AWAY_MAX_MS + 60_000 < AutoLock.LATE_MS)
    }

    @Test
    fun theNotAwayNoticeHasTheLockNowButton() {
        AutoLockJob.Notices(app).notAway()
        val n = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.single()
        assertEquals(Str.get(com.andrerinas.openheadunit.R.string.hql_autolock_open_title), shadowOf(n).contentTitle)
        assertEquals(listOf(Str.get(com.andrerinas.openheadunit.R.string.hql_autolock_lock_now)), n.actions.map { it.title.toString() })
    }

    // ------------------------------------------------------------------ el servicio

    @Test
    fun withoutLocationAllTheTimeItDoesNotStart() {
        assertFalse(AutoLockWatch.start(app))
        shadowOf(app).grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION)
        assertFalse(AutoLockWatch.start(app))
        shadowOf(app).grantPermissions(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        shadowOf(app.getSystemService(LocationManager::class.java)).setLocationEnabled(true)
        assertTrue(AutoLockWatch.start(app))
    }

    @Test
    fun theServiceShowsItsNoticeListensAndStopsListening() {
        shadowOf(app).grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        val lm = app.getSystemService(LocationManager::class.java)
        shadowOf(lm).setLocationEnabled(true)
        shadowOf(lm).setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        AutoLock.markGone(app, System.currentTimeMillis())
        val c = Robolectric.buildService(AutoLockWatch::class.java).create().startCommand(0, 1)
        val n = shadowOf(c.get()).lastForegroundNotification
        assertEquals(Str.get(com.andrerinas.openheadunit.R.string.hql_autolock_watch_title), shadowOf(n).contentTitle)
        assertEquals(2, n.actions.size)
        assertEquals(1, shadowOf(lm).getLegacyLocationRequests(LocationManager.GPS_PROVIDER).size)
        // Andando: al constar que se ha alejado, deja de pedir ubicación (y espera al minuto).
        for (s in 0..48 step 4) {
            shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(4))
            shadowOf(lm).simulateLocation(Location(LocationManager.GPS_PROVIDER).apply {
                latitude = north(s * 1.3); longitude = lon; accuracy = 6f
                time = System.currentTimeMillis(); elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            })
            shadowOf(Looper.getMainLooper()).idle()
        }
        assertEquals(0, shadowOf(lm).getLegacyLocationRequests(LocationManager.GPS_PROVIDER).size)
        c.destroy()
    }
}
