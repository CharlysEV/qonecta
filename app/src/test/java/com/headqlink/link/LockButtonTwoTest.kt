package com.headqlink.link

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** «Dos botones: Cerrar y Abrir» (#165): siempre los dos, con el del estado del coche marcado. */
class LockButtonTwoTest {
    @Test
    fun twoButtonsNeverCollapseIntoOne() {
        for (state in CarOrders.Lock.values()) {
            assertFalse(CarOrders.LockButton(state, null, true).single())
        }
        // Sin el ajuste, como siempre: uno solo con el cierre conocido.
        assertTrue(CarOrders.LockButton(CarOrders.Lock.LOCKED, null).single())
        assertFalse(CarOrders.LockButton(CarOrders.Lock.UNKNOWN, null).single())
    }

    @Test
    fun theButtonOfTheCurrentStateIsMarked() {
        val locked = CarOrders.LockButton(CarOrders.Lock.LOCKED, null, true)
        assertTrue(locked.current("lock"))
        assertFalse(locked.current("unlock"))
        val open = CarOrders.LockButton(CarOrders.Lock.UNLOCKED, null, true)
        assertTrue(open.current("unlock"))
        assertFalse(open.current("lock"))
        val unknown = CarOrders.LockButton(CarOrders.Lock.UNKNOWN, null, true)
        assertFalse(unknown.current("lock") || unknown.current("unlock"))
        // Con un solo botón, nada marcado aparte.
        assertFalse(CarOrders.LockButton(CarOrders.Lock.LOCKED, null).current("lock"))
    }

    @Test
    fun onlyTheSentOrderShowsProgressAndTheModeRepaints() {
        val b = CarOrders.LockButton(CarOrders.Lock.LOCKED, "unlock", true)
        assertTrue(b.busy("unlock"))
        assertFalse(b.busy("lock"))
        assertNotEquals(CarOrders.LockButton(CarOrders.Lock.LOCKED, null).key(), CarOrders.LockButton(CarOrders.Lock.LOCKED, null, true).key())
        assertEquals("", CarOrders.LockButton(CarOrders.Lock.UNKNOWN, null).key())
    }
}
