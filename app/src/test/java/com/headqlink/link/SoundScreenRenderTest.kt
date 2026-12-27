package com.headqlink.link

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Ajustes › Sonido, en el coche (C10 y T03) y en el móvil, dibujado en el PC. Solo con -Ppreview. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [35], application = Application::class, qualifiers = "es-rES-w411dp-h891dp-port-xxhdpi")
class SoundScreenRenderTest {
    private val dir get() = File(System.getProperty("hql.preview.dir")!!).apply { mkdirs() }

    @Test fun car() {
        assumeTrue(System.getProperty("hql.preview") == "1")
        val act = Robolectric.buildActivity(Activity::class.java).setup().get()
        Str.init(act)
        com.andrerinas.openheadunit.utils.Settings(act.applicationContext).apply { mediaVolumeOffset = 130; guidanceVolumeOffset = 40 }
        SettingsScreen::class.java.getDeclaredField("section").apply { isAccessible = true }.set(null, "sound")
        for ((name, w, h) in listOf(Triple("c10", 1920, 882), Triple("t03", 1024, 498))) {
            val scale = UiScale.forCar(w, h, 0)
            val cw = UiScale.canvas(w, scale)
            val ch = UiScale.canvas(h, scale)
            CarStyle.setUiScale(scale, scale < 1f)
            val host = object : CarScreen.Host {
                override fun context() = act
                override fun setContent(v: View) {}
                override fun width() = cw - 160
                override fun height() = ch
                override fun post(r: Runnable) = r.run()
                override fun setFullscreen(on: Boolean) {}
            }
            val v = SettingsScreen().create(host)
            val box = FrameLayout(act)
            box.addView(v, FrameLayout.LayoutParams(cw - 160, ch))
            save(box, cw - 160, ch, "sonido_coche_$name.png")
        }
        CarStyle.setUiScale(1f, false)
    }

    @Test fun phone() {
        assumeTrue(System.getProperty("hql.preview") == "1")
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        Str.init(app)
        val act = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val list = act.javaClass.getDeclaredField("target").apply { isAccessible = true }.get(act) as View
        (list.parent as? android.view.ViewGroup)?.removeView(list)
        list.setBackgroundColor(0xFF161C24.toInt())
        list.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
        save(list, 1080, minOf(list.measuredHeight, 6000), "sonido_movil.png")
    }

    private fun save(v: View, w: Int, h: Int, name: String) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        v.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        FileOutputStream(File(dir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
