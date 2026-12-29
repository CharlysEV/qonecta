package com.headqlink.link

import android.app.Application
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/** «Volumen extra»: solo con el coche conectado, y el dial. El refuerzo es de mentira. */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [35], application = Application::class)
class SoundBoostTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val log = mutableListOf<String>()

    private inner class Fake : SoundBoost.Fx {
        override fun gain(millibels: Int) { log += "+$millibels" }
        override fun release() { log += "fuera" }
    }

    @Before
    fun setUp() {
        LinkState.car = LinkState.Car.OFF
        SoundBoost.resetForTest(app) { log += "nuevo"; Fake() }
        log.clear()
    }

    @After
    fun tearDown() {
        LinkState.car = LinkState.Car.OFF
        SoundBoost.stop(app)
    }

    @Test
    fun percentBecomesMillibels() {
        assertEquals(0, SoundBoost.millibels(100))
        assertEquals(602, SoundBoost.millibels(200))
        assertEquals(954, SoundBoost.millibels(300))
        assertEquals(954, SoundBoost.millibels(900))
        assertEquals(0, SoundBoost.millibels(20))
        for (car in LinkState.Car.values()) {
            assertEquals(if (car == LinkState.Car.CONNECTED) 954 else 0, SoundBoost.wanted(300, car, false))
        }
    }

    @Test
    fun onlyWhileTheCarIsConnected() {
        SoundBoost.set(app, 300)
        assertTrue("sin coche no se toca el sonido: $log", log.isEmpty())
        LinkState.car = LinkState.Car.CONNECTED
        SoundBoost.refresh(app)
        SoundBoost.refresh(app)
        SoundBoost.set(app, 200)
        assertEquals(listOf("nuevo", "+954", "+602"), log)
        // Se va el coche (o queda esperándolo): fuera, que pueden ponerse unos auriculares.
        LinkState.car = LinkState.Car.RECONNECTING
        SoundBoost.refresh(app)
        assertEquals("fuera", log.last())
        assertEquals("el ajuste se queda para el próximo viaje", 200, SoundBoost.get(app))
    }

    @Test
    fun theVirtualCarCountsWhileItIsOpen() {
        SoundBoost.set(app, 300)
        SoundBoost.virtualCar(app, true)
        assertEquals(listOf("nuevo", "+954"), log)
        SoundBoost.virtualCar(app, false)
        assertEquals("fuera", log.last())
        // Con el coche de verdad conectado, cerrar el virtual no lo quita.
        LinkState.car = LinkState.Car.CONNECTED
        SoundBoost.refresh(app)
        SoundBoost.virtualCar(app, true)
        SoundBoost.virtualCar(app, false)
        assertEquals("+954", log.last())
    }

    @Test
    fun backToNormalReleasesIt() {
        LinkState.car = LinkState.Car.CONNECTED
        SoundBoost.set(app, 150)
        SoundBoost.set(app, 100)
        assertEquals(listOf("nuevo", "+352", "fuera"), log)
    }

    @Test
    fun aPhoneThatDoesNotAllowItSaysSoAndNothingBreaks() {
        SoundBoost.resetForTest(app) { throw UnsupportedOperationException() }
        LinkState.car = LinkState.Car.CONNECTED
        SoundBoost.set(app, 300)
        assertTrue(SoundBoost.unsupported())
        SoundBoost.resetForTest(app) { Fake() }
        SoundBoost.refresh(app)
        assertFalse(SoundBoost.unsupported())
    }

    @Test
    fun theDialTurnsWithTheFingerAndStopsAtTheEnds() {
        assertEquals(20f, SoundDial.turned(-170f, -150f), 0.01f)
        assertEquals(20f, SoundDial.turned(170f, -170f), 0.01f)
        assertEquals(200f, SoundDial.turn(100f, 135f), 0.01f)
        assertEquals(300f, SoundDial.turn(290f, 90f), 0.01f)
        assertEquals(100f, SoundDial.turn(110f, -90f), 0.01f)
    }
}
