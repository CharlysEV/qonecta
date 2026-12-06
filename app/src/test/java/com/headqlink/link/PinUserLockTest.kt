package com.headqlink.link

import android.app.Application
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.File
import java.security.GeneralSecurityException

/** «Proteger el PIN con huella» (#134): apagado de serie; encendido, el PIN solo se abre tras desbloquear el móvil. */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [35], application = Application::class)
class PinUserLockTest {

    @get:Rule val tmp = TemporaryFolder()

    private open class PlainBox : CarCloudStore.Box {
        override fun seal(plain: ByteArray): ByteArray = byteArrayOf(7) + plain.map { (it.toInt() xor 0x5A).toByte() }
        override fun open(sealed: ByteArray): ByteArray = sealed.drop(1).map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
        override fun destroy() {}
    }

    private class UserBox : PlainBox() {
        var unlocked = false
        var invalidated = false
        private fun check() {
            if (invalidated) throw GeneralSecurityException("KeyPermanentlyInvalidated")
            if (!unlocked) throw CarCloudStore.PinLockedException()
        }
        override fun seal(plain: ByteArray): ByteArray { check(); return super.seal(plain) }
        override fun open(sealed: ByteArray): ByteArray { check(); return super.open(sealed) }
    }

    private fun store(dir: File, box: CarCloudStore.Box, pinBox: CarCloudStore.Box?): CarCloudStore {
        val ctx = RuntimeEnvironment.getApplication()
        return CarCloudStore(dir, ctx.getSharedPreferences("pin_test_" + dir.name, Context.MODE_PRIVATE), box, pinBox)
    }

    private fun locked(block: () -> Unit) {
        try {
            block()
            fail("should ask to unlock the phone")
        } catch (e: CarCloudStore.PinLockedException) {
            // expected
        }
    }

    @Test fun offByDefaultTheAutomationsKeepWorking() {
        val dir = tmp.newFolder("carcloud")
        val st = store(dir, PlainBox(), UserBox())
        assertTrue(st.canLockPin())
        assertFalse(st.pinUserLock())
        st.savePin("1234")
        assertEquals("1234", st.pin())
        assertTrue(st.pinWorksUnattended())
    }

    @Test fun turningItOnMovesThePinAfterUnlockingAndStopsTheAutomations() {
        val dir = tmp.newFolder("carcloud")
        val user = UserBox()
        val st = store(dir, PlainBox(), user)
        st.savePin("1234")
        st.setPinUserLock(true)
        assertFalse(st.pinWorksUnattended())
        locked { st.pin() }
        user.unlocked = true
        assertEquals("1234", st.pin())
        assertTrue(File(dir, "pin_auth.bin").isFile)
        assertFalse(File(dir, "pin.bin").isFile)
        user.unlocked = false
        locked { st.pin() }
        locked { st.savePin("5678") }
        assertTrue(st.hasPin())
    }

    @Test fun turningItOffNeedsTheUserAndBringsThePinBack() {
        val dir = tmp.newFolder("carcloud")
        val user = UserBox().apply { unlocked = true }
        val st = store(dir, PlainBox(), user)
        st.setPinUserLock(true)
        st.savePin("2468")
        user.unlocked = false
        locked { st.setPinUserLock(false) }
        assertTrue(st.pinUserLock())
        user.unlocked = true
        st.setPinUserLock(false)
        user.unlocked = false
        assertFalse(st.pinUserLock())
        assertEquals("2468", st.pin())
        assertTrue(st.pinWorksUnattended())
    }

    @Test fun withoutScreenLockItCannotBeTurnedOn() {
        val dir = tmp.newFolder("carcloud")
        val st = store(dir, PlainBox(), null)
        assertFalse(st.canLockPin())
        try {
            st.setPinUserLock(true)
            fail("needs a screen lock")
        } catch (e: GeneralSecurityException) {
            // expected
        }
        st.savePin("1357")
        assertEquals("1357", st.pin())
    }

    @Test fun aProtectedPinThatCanNoLongerBeOpenedIsDropped() {
        val dir = tmp.newFolder("carcloud")
        val user = UserBox().apply { unlocked = true }
        val st = store(dir, PlainBox(), user)
        st.setPinUserLock(true)
        st.savePin("1111")
        user.invalidated = true
        assertNull(st.pin())
        assertFalse(st.hasPin())
    }
}
