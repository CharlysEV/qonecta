package com.headqlink.link

import android.app.Application
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.time.Duration

/** #195: con «Barra lateral siempre visible» apagado, AA ocupa todo el ancho y la pestaña del borde saca y guarda el panel. */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [35], application = Application::class)
class CarUiRailAwayTest {
    private class Car(railAlways: Boolean) {
        val regions = ArrayList<Pair<Int, Int>>()
        val ui: CarUi
        val context: Application = RuntimeEnvironment.getApplication()

        init {
            Str.init(context)
            com.headqlink.link.Config(context).putBool(com.headqlink.link.Config.RAIL_ALWAYS, railAlways)
            ui = CarUi(context, 1920, 882, 320, 200, 1f, object : CarUi.Listener {
                override fun onAaVisible(visible: Boolean) {}
                override fun onAaRegion(x: Int, w: Int) { regions.add(x to w) }
            })
            call("buildRoot", android.content.Context::class.java, context)
            call("open", String::class.java, "aa")
            settle()
        }

        fun call(name: String, type: Class<*>, arg: Any) {
            CarUi::class.java.getDeclaredMethod(name, type).apply { isAccessible = true }.invoke(ui, arg)
        }

        fun hide(on: Boolean) { call("setHidden", Boolean::class.javaPrimitiveType!!, on); settle() }
        fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(600))

        @Suppress("UNCHECKED_CAST")
        fun <T> field(name: String): T = CarUi::class.java.getDeclaredField(name).apply { isAccessible = true }.get(ui) as T
        val panel: View get() = field("panel")
        val tab: View get() = field("edgeTab")
        fun close() { ui.stop(); settle() }
    }

    @Test fun theBarGoesAwayAndTheTabBringsItBackWithoutRebuildingAndroidAuto() {
        val car = Car(railAlways = false)
        try {
            car.hide(true)
            assertEquals(View.GONE, car.panel.visibility)
            assertEquals(View.VISIBLE, car.tab.visibility)
            assertEquals(0 to 1920, car.regions.last())
            // La pestaña es nuestra; el resto del borde, de Android Auto.
            assertTrue(car.ui.floatHit(10f, 441f))
            assertFalse(car.ui.floatHit(10f, 60f))
            car.tab.performClick()
            car.settle()
            assertEquals(View.VISIBLE, car.panel.visibility)
            assertTrue(car.ui.floatHit(10f, 60f))
            assertTrue(car.ui.floatHit(330f, 441f))
            car.tab.performClick()
            car.settle()
            assertEquals(View.GONE, car.panel.visibility)
            assertTrue("AA cambió de sitio: ${car.regions}", car.regions.all { it == (0 to 1920) })
        } finally {
            car.close()
        }
    }

    /** Lo que pidió el del #195: también en la TV, la Web y los vídeos, sin que la pantalla cambie de ancho. */
    @Test fun theTvUsesTheWholeWidthToo() {
        val car = Car(railAlways = false)
        try {
            car.hide(true)
            car.call("open", String::class.java, "tv")
            car.settle()
            // Al abrir, el panel se enseña (y se recoge solo a los segundos): aquí se recoge a mano.
            car.hide(true)
            fun content() = car.field<FrameLayout>("content").layoutParams as FrameLayout.LayoutParams
            assertEquals(View.GONE, car.panel.visibility)
            assertEquals(View.VISIBLE, car.tab.visibility)
            assertEquals(0 to 1920, content().leftMargin to content().width)
            car.tab.performClick()
            car.settle()
            assertEquals(View.VISIBLE, car.panel.visibility)
            assertEquals(0 to 1920, content().leftMargin to content().width)
            assertEquals(car.panel.layoutParams.width, (car.tab.layoutParams as FrameLayout.LayoutParams).leftMargin)
            car.tab.performClick()
            car.settle()
            assertEquals(View.GONE, car.panel.visibility)
        } finally {
            car.close()
        }
    }

    @Test fun onlyScreensToWatchHideTheBar() {
        for (s in listOf("web", "tv", "videos")) assertTrue(s, CarUi.railAwayScreen(s))
        for (s in listOf("games", "car", "settings", "guide", "radio", null)) assertFalse("$s", CarUi.railAwayScreen(s))
    }

    @Test fun ourOwnScreensKeepTheBar() {
        val car = Car(railAlways = false)
        try {
            car.hide(true)
            car.call("open", String::class.java, "games")
            car.settle()
            assertEquals(View.VISIBLE, car.panel.visibility)
            assertEquals(View.GONE, car.tab.visibility)
            assertTrue((car.field<FrameLayout>("content").layoutParams as FrameLayout.LayoutParams).leftMargin > 0)
        } finally {
            car.close()
        }
    }

    @Test fun withTheOptionOnNothingChanges() {
        val car = Car(railAlways = true)
        try {
            car.hide(true)
            assertEquals(View.VISIBLE, car.panel.visibility)
            assertEquals(View.GONE, car.tab.visibility)
            assertEquals(96 to 1824, car.regions.last())
            assertFalse(car.ui.floatHit(110f, 441f))
        } finally {
            car.close()
        }
    }

    @Test fun theTabSitsNextToThePanelOnEitherSide() {
        assertArrayEquals(intArrayOf(0, 366, 48, 150), CarUi.edgeTabPlace(1920, 882, 0, 48, 150, false))
        assertArrayEquals(intArrayOf(320, 366, 48, 150), CarUi.edgeTabPlace(1920, 882, 320, 48, 150, false))
        assertArrayEquals(intArrayOf(1872, 366, 48, 150), CarUi.edgeTabPlace(1920, 882, 0, 48, 150, true))
    }
}
