package com.headqlink.link

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.andrerinas.openheadunit.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config as RoboConfig
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode

/**
 * «Estirar a lo ancho» (foro #186): a pantalla completa el juego ocupa toda la pantalla, de borde a borde, aunque se
 * deforme. Apagada o fuera de la pantalla completa, como siempre: con su forma y negro a los lados.
 */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RoboConfig(sdk = [35], application = Application::class)
class GameStretchTest {
    private val ctx = RuntimeEnvironment.getApplication().also { Str.init(it) }

    private val host = object : CarScreen.Host {
        override fun context() = ctx
        override fun setContent(v: View) {}
        override fun width() = 1480
        override fun height() = 720
        override fun post(r: Runnable) = r.run()
        override fun setFullscreen(on: Boolean) {}
    }

    private fun find(v: View, text: String): TextView? {
        if (v is TextView && v.text.toString() == text) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i), text)?.let { return it }
        return null
    }

    /** Un fotograma rojo de SNES (256x224) dibujado en el lienzo del T03 (1480x720). */
    private fun draw(full: Boolean, stretch: Boolean): Bitmap {
        val v = NesScreen.NesView(ctx)
        v.frame = Bitmap.createBitmap(256, 224, Bitmap.Config.ARGB_8888).also { it.eraseColor(Color.RED) }
        v.full = full
        v.stretch = stretch
        v.measure(
            View.MeasureSpec.makeMeasureSpec(1480, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
        )
        v.layout(0, 0, 1480, 720)
        val out = Bitmap.createBitmap(1480, 720, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(out))
        return out
    }

    @Test fun stretchedTheGameReachesEveryEdge() {
        val out = draw(full = true, stretch = true)
        for ((x, y) in listOf(2 to 2, 1477 to 2, 2 to 717, 1477 to 717, 740 to 360)) {
            assertEquals("($x, $y)", Color.RED, out.getPixel(x, y))
        }
    }

    @Test fun withoutItTheSidesStayEmpty() {
        for (out in listOf(draw(full = true, stretch = false), draw(full = false, stretch = true))) {
            assertNotEquals(Color.RED, out.getPixel(2, 360))
            assertNotEquals(Color.RED, out.getPixel(1477, 360))
            assertEquals(Color.RED, out.getPixel(740, 360))
        }
    }

    @Test fun theConsoleListSwitchesIt() {
        Config(ctx).putBool(Config.GAME_STRETCH, false)
        for (console in listOf(GameConsole.NES, GameConsole.PSX)) {
            val list = NesScreen(host, {}, console).browser()
            val toggle = find(list, Str.get(R.string.hql_game_stretch))
            assertNotNull(console.title, toggle)
            assertFalse(Config(ctx).gameStretch())
            toggle!!.performClick()
            assertTrue(Config(ctx).gameStretch())
            toggle.performClick()
            assertFalse(Config(ctx).gameStretch())
        }
    }
}
