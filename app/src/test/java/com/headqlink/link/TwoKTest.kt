package com.headqlink.link

import android.app.Application
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config as RoboConfig
import org.robolectric.annotation.ConscryptMode

/** «Imagen 2K»: el tamaño, los datos y que sin un «sí» en el coche vuelve sola la imagen normal. */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@RoboConfig(sdk = [35], application = Application::class)
class TwoKTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private lateinit var cfg: Config
    private val c10 = VideoPlan.Car(1920, 882, 1920, 882, 30, 5_080_320, 3, 3, true)
    private val t03 = VideoPlan.Car(1024, 498, 1024, 498, 30, 1_529_856, 3, 3, true)

    @Before
    fun setUp() {
        Str.init(app)
        cfg = Config(app)
        cfg.setMode(Config.MODE_AA_EXT)
        cfg.setVideoProfile(VideoProfile.BEST)
        TwoK.off(cfg, "prueba")
    }

    @Test
    fun onlyTheBigScreensGrow() {
        val c = intArrayOf(1920, 882)
        assertArrayEquals(intArrayOf(2560, 1176), TwoK.size(true, false, 1920, 882, c))
        assertArrayEquals(intArrayOf(2560, 1440), TwoK.size(true, false, 1920, 1080, c))
        assertArrayEquals("apagada", c, TwoK.size(false, false, 1920, 882, c))
        assertArrayEquals("a 720p por el calor", c, TwoK.size(true, true, 1920, 882, c))
        val small = intArrayOf(1024, 498)
        assertArrayEquals("T03", small, TwoK.size(true, false, 1024, 498, small))
        val tall = intArrayOf(1920, 1200)
        assertArrayEquals("no cabe en los 1440 de Android Auto", tall, TwoK.size(true, false, 1920, 1200, tall))
    }

    @Test
    fun moreDataButWithinTheLink() {
        assertEquals(12_000_000, TwoK.bitrate(8_000_000, 60))
        assertEquals(16_000_000, TwoK.bitrate(12_000_000, 60))
        assertEquals(7_620_480, TwoK.bitrate(5_080_320, 30))
        assertEquals(8_000_000, TwoK.bitrate(6_000_000, 30))
        assertEquals("nunca menos que antes", 20_000_000, TwoK.bitrate(20_000_000, 60))
    }

    @Test
    fun thePlanFollowsTheSwitch() {
        assertEquals(1920, VideoPlan.compute(cfg, c10).videoW)
        TwoK.set(cfg, true)
        val plan = VideoPlan.compute(cfg, c10)
        assertEquals(2560, plan.videoW)
        assertEquals(1176, plan.videoH)
        assertEquals("los toques siguen en la pantalla del coche", 1920, plan.car.carW)
        assertEquals(1024, VideoPlan.compute(cfg, t03).videoW)
        cfg.setMode(Config.MODE_AA)
        assertEquals("fuera de Auto extendido no hay dónde preguntar", 1920, VideoPlan.compute(cfg, c10).videoW)
    }

    @Test
    fun withoutAYesItGoesBack() {
        TwoK.set(cfg, true)
        TwoK.onStart(app, 2560, 1176)
        assertTrue(TwoK.enabled(cfg))
        assertTrue(TwoK.asking(app, 2560))
        TwoK.revert(app, "prueba")
        assertFalse(TwoK.enabled(cfg))
        // Dos vídeos sin confirmar (la sesión se cortó): el tercero ya es el normal.
        TwoK.set(cfg, true)
        repeat(TwoK.MAX_TRIES) { TwoK.onStart(app, 2560, 1176) }
        assertEquals(1920, VideoPlan.compute(cfg, c10).videoW)
    }

    @Test
    fun aYesKeepsIt() {
        TwoK.set(cfg, true)
        TwoK.onStart(app, 2560, 1176)
        TwoK.confirm(app)
        TwoK.revert(app, "un plazo viejo")
        repeat(5) { TwoK.onStart(app, 2560, 1176) }
        assertTrue(TwoK.enabled(cfg))
        assertFalse(TwoK.asking(app, 2560))
        assertEquals(2560, VideoPlan.compute(cfg, c10).videoW)
    }

    @Test
    fun theLabelSays2K() {
        assertEquals("2K · 60 fps · 38 °C", CarUi.videoInfoLine(2560, 60, 38.0))
        assertEquals("1080p · 30 fps", CarUi.videoInfoLine(1920, 30, Double.NaN))
    }
}
