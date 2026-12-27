package com.andrerinas.openheadunit.decoder.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class PeakLimiterTest {
    private fun run(amplitude: Double): DoubleArray {
        val limiter = PeakLimiter(48000, 2)
        val frame = DoubleArray(2)
        return DoubleArray(48000) { i ->
            val x = amplitude * sin(2 * PI * 440 * i / 48000)
            frame[0] = x; frame[1] = x
            limiter.frame(frame)
            frame[0]
        }
    }

    @Test fun `a loud song at 300 percent never clips`() {
        assertTrue(run(3 * 30000.0).maxOf { abs(it) } <= 32767.0)
    }

    @Test fun `a quiet song at 300 percent comes out three times louder and untouched`() {
        val out = run(3 * 5000.0)
        for (i in 96 until out.size) assertEquals(15000.0 * sin(2 * PI * 440 * (i - 96) / 48000), out[i], 0.01)
    }
}
