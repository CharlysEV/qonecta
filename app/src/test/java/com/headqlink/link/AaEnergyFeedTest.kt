package com.headqlink.link

import android.app.Application
import com.andrerinas.openheadunit.aap.AapMessage
import com.andrerinas.openheadunit.aap.AapTransport
import com.andrerinas.openheadunit.aap.protocol.messages.SensorEvent
import com.andrerinas.openheadunit.aap.protocol.proto.Sensors
import com.google.protobuf.UnknownFieldSet
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Config as RoboConfig

/** La batería del coche para Google Maps: qué sale hacia Android Auto con cada lectura de la nube. */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@RoboConfig(sdk = [35], application = Application::class)
class AaEnergyFeedTest {
    private val ctx get() = RuntimeEnvironment.getApplication()
    private val out = mutableListOf<SensorEvent>()
    private val transport = mock<AapTransport> {
        on { isAlive } doReturn true
        on { send(any<SensorEvent>()) } doAnswer { out.add(it.getArgument(0)) }
    }

    @After
    fun back() {
        CarSpec.use(CarSpec.C10)
        RoutePlanner.setTestMode(false)
    }

    private var reading = 0L

    private fun car(soc: Int, ageMin: Long = 1, demo: Boolean = false): CarCloud.Snapshot {
        val now = System.currentTimeMillis()
        reading = now - ageMin * 60_000
        val data = JSONObject().put("collectTime", reading).put("signal", JSONObject().put("1204", soc))
        return CarCloud.Snapshot(CarCloud.State.OK, LeapStatus.parse(data), now, 100, 69.9, "C10", 0, demo)
    }

    private fun lastPct(): Double {
        val event = out.last() as AapMessage
        val batch = event.parse(Sensors.SensorBatch.newBuilder()).build()
        val sheet = UnknownFieldSet.parseFrom(batch.getEnergyModel(0))
        fun UnknownFieldSet.sub(f: Int) = UnknownFieldSet.parseFrom(getField(f).lengthDelimitedList[0])
        val battery = sheet.sub(1)
        return battery.sub(3).getField(1).varintList[0] * 100.0 / battery.sub(4).getField(1).varintList[0]
    }

    @Test
    fun theReadingOfTheCloudReachesMaps() {
        AaEnergyFeed.sendIfNeeded(ctx, transport, car(64))
        assertEquals(1, out.size)
        assertEquals(23, out[0].sensorType)
        assertEquals(64.0, lastPct(), 0.1)
        AaEnergyFeed.sendIfNeeded(ctx, transport, car(41))
        assertEquals(41.0, lastPct(), 0.1)
    }

    @Test
    fun nothingGoesWithoutARecentReadingNorForAReevNorInventedData() {
        AaEnergyFeed.sendIfNeeded(ctx, transport, null)
        AaEnergyFeed.sendIfNeeded(ctx, transport, CarCloud.Snapshot.of(CarCloud.State.NO_ACCOUNT))
        AaEnergyFeed.sendIfNeeded(ctx, transport, car(70, ageMin = 90))
        AaEnergyFeed.sendIfNeeded(ctx, transport, car(70, ageMin = 9 * 60))
        CarSpec.use(CarSpec.C10_REEV)
        AaEnergyFeed.sendIfNeeded(ctx, transport, car(70))
        CarSpec.use(CarSpec.C10)
        if (!com.andrerinas.openheadunit.BuildConfig.DEBUG) AaEnergyFeed.sendIfNeeded(ctx, transport, car(70, demo = true))
        assertTrue(out.isEmpty())
    }

    @Test
    fun theVirtualCarShowsTheLastReadingHoweverOld() {
        RoutePlanner.setTestMode(true)
        AaEnergyFeed.sendIfNeeded(ctx, transport, car(58, ageMin = 20 * 60))
        assertEquals(58.0, lastPct(), 0.1)
    }

    @Test
    fun theDriverCanTurnItOff() {
        assertTrue(Config(ctx).mapsBattery())
        Config(ctx).putBool(Config.MAPS_BATTERY, false)
        AaEnergyFeed.sendIfNeeded(ctx, transport, car(55))
        assertTrue(out.isEmpty())
        assertFalse(AaEnergyFeed.offered(ctx))
    }

    @Test
    fun withoutAnAccountAndroidAutoIsNotEvenOfferedIt() {
        assertFalse(AaEnergyFeed.offered(ctx))
    }
}
