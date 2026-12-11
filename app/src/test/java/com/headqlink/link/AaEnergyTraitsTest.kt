package com.headqlink.link

import com.andrerinas.openheadunit.aap.protocol.proto.Control
import com.google.protobuf.CodedInputStream
import com.google.protobuf.WireFormat
import org.junit.Assert.assertEquals
import org.junit.Test

/** #8: the sensor service tells Android Auto the car is electric with CCS2 + Type 2 plugs (aasdk fields 3 and 4). */
class AaEnergyTraitsTest {
    private fun fields(bytes: ByteArray): Map<Int, List<Long>> {
        val out = linkedMapOf<Int, MutableList<Long>>()
        val input = CodedInputStream.newInstance(bytes)
        while (true) {
            val tag = input.readTag()
            if (tag == 0) break
            val field = WireFormat.getTagFieldNumber(tag)
            if (WireFormat.getTagWireType(tag) == WireFormat.WIRETYPE_VARINT) {
                out.getOrPut(field) { mutableListOf() }.add(input.readInt64())
            } else {
                input.skipField(tag)
            }
        }
        return out
    }

    @Test
    fun declaresElectricWithCcs2AndType2() {
        val bev = Control.Service.SensorSourceService.newBuilder()
            .setUnknownFields(AaEnergyTraits.unknownFields(reev = false)).build().toByteArray()
        val f = fields(bev)
        assertEquals(listOf(10L), f[3])
        assertEquals(listOf(5L, 2L), f[4])

        val reev = Control.Service.SensorSourceService.newBuilder()
            .setUnknownFields(AaEnergyTraits.unknownFields(reev = true)).build().toByteArray()
        assertEquals(listOf(10L, 1L), fields(reev)[3])
        // Survives a round trip through the parser (the phone keeps them as unknown fields too).
        val again = Control.Service.SensorSourceService.parseFrom(reev).toByteArray()
        assertEquals(listOf(5L, 2L), fields(again)[4])
    }
}
