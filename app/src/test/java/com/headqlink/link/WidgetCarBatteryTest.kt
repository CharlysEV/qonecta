package com.headqlink.link

import org.junit.Assert.assertEquals
import org.junit.Test

/** La batería del coche en el widget cuando la app estaba cerrada (#214): lo último guardado. */
class WidgetCarBatteryTest {
    private val min = 60_000L
    private val now = 1_800_000_000_000L

    @Test
    fun recentSavedPercentShowsAsIs() = assertEquals("78 %", WidgetCarBattery.saved(78, now - 5 * min, now))

    @Test
    fun olderThanHalfAnHourIsApproximate() = assertEquals("\u224878 %", WidgetCarBattery.saved(78, now - 45 * min, now))

    @Test
    fun nothingAfterSixHoursOrWithoutData() {
        assertEquals("", WidgetCarBattery.saved(78, now - 7 * 60 * min, now))
        assertEquals("", WidgetCarBattery.saved(-1, now - min, now))
        assertEquals("", WidgetCarBattery.saved(78, 0, now))
    }
}
