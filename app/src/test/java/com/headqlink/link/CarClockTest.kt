package com.headqlink.link

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** #49: el T03 de wal manda la hora del dato una hora atrasada. */
class CarClockTest {
    private val min = 60_000L
    private val h = CarClock.HOUR

    @Before fun reset() = CarClock.resetForTest()

    @Test
    fun learnsOneHourAfterThreeFreshReadsLikeWalsLog() {
        var now = 1_796_000_000_000L
        var skew = 0L
        // Conduciendo: cada 5 min cambian los km y la hora llega 60 min atrasada.
        for ((i, km) in listOf(8484.0, 8485.0, 8486.0, 8487.0).withIndex()) {
            skew = CarClock.next(skew, now - 60 * min, km, 37.0, now)
            if (i < 3) assertEquals("lectura $i", 0L, skew)
            now += 5 * min
        }
        assertEquals(h, skew)
    }

    @Test
    fun aParkedCarWithOldDataTeachesNothing() {
        var now = 1_796_000_000_000L
        var skew = 0L
        repeat(6) {
            // Mismo km y batería: no hay prueba de que el dato sea nuevo.
            skew = CarClock.next(skew, now - 60 * min + it * 5 * min, 8486.0, 37.0, now)
            now += 5 * min
        }
        assertEquals(0L, skew)
    }

    @Test
    fun notWholeHoursTeachesNothing() {
        var now = 1_796_000_000_000L
        var skew = 0L
        for ((i, km) in listOf(1.0, 2.0, 3.0, 4.0, 5.0).withIndex()) {
            skew = CarClock.next(skew, now - 35 * min, km + i, 50.0, now)
            now += 5 * min
        }
        assertEquals(0L, skew)
    }

    @Test
    fun forgetsWhenTheCarClockIsRightAgain() {
        val now = 1_796_000_000_000L
        assertEquals(0L, CarClock.next(h, now - 30_000, 100.0, 50.0, now))
    }

    @Test
    fun keepsItWhileTheCarStillLagsAnHour() {
        val now = 1_796_000_000_000L
        assertEquals(h, CarClock.next(h, now - 61 * min, 100.0, 50.0, now))
        // Aparcado: dato viejo de verdad (5 h); se queda el desfase y el dato sigue viejo.
        assertEquals(h, CarClock.next(h, now - 5 * h, 100.0, 50.0, now + 5 * min))
    }
}
