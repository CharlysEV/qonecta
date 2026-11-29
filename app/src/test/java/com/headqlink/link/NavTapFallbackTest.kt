package com.headqlink.link

import android.app.Application
import com.andrerinas.openheadunit.aap.NavTap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [35], application = Application::class)
class NavTapFallbackTest {

    @Test
    fun mapsCardReadPreservesOptionalKmAndFallsBackToNaN() {
        val twoArg = MapsCard.Read(listOf("Lisboa"), "Lisboa")
        assertTrue(twoArg.km.isNaN())
        assertEquals(listOf("Lisboa"), twoArg.queries)

        val threeArg = MapsCard.Read(listOf("Lisboa"), "Lisboa", 14.2)
        assertEquals(14.2, threeArg.km, 1e-6)
    }

    @Test
    fun mapsOrNavRoutingTracksNavTapWhenMapsNotificationIsMissing() {
        NavTap.setForTest(NavTap.Info())
        assertFalse(RoutePlanner.mapsOrNavRouting())

        val active = NavTap.Info().apply {
            this.active = true
            this.startedMs = 12345L
            this.remainingMeters = -1
        }
        NavTap.setForTest(active)
        assertTrue(RoutePlanner.mapsOrNavRouting())
        assertEquals(12345L, NavTap.info.startedMs)

        val inactive = NavTap.Info().apply {
            this.active = false
            this.startedMs = 0L
        }
        NavTap.setForTest(inactive)
        assertFalse(RoutePlanner.mapsOrNavRouting())
    }
}
