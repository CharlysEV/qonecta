package com.headqlink.link

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BeatingHeartTest {
    @Test
    fun `it thumps twice, rests and never leaves its box`() {
        val scales = (0 until BeatingHeart.PERIOD_MS).map { BeatingHeart.beatScale(it) }
        assertEquals(1f, scales.first(), .001f)
        assertEquals(1f, scales.last(), .001f)
        assertTrue(scales.all { it in 1f..1.201f })
        val thumps = (1 until scales.size - 1).count { scales[it] > 1.1f && scales[it] >= scales[it - 1] && scales[it] > scales[it + 1] }
        assertEquals(2, thumps)
    }

    @Test
    fun `it does not redraw while it rests`() {
        assertEquals(33L, BeatingHeart.nextFrameDelay(100))
        assertEquals(500L, BeatingHeart.nextFrameDelay(BeatingHeart.PERIOD_MS - 500))
        assertTrue((0 until 4000L).all { BeatingHeart.nextFrameDelay(it) in 1..BeatingHeart.PERIOD_MS })
    }
}
