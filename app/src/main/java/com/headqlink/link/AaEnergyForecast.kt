package com.headqlink.link

import com.google.protobuf.CodedInputStream
import com.google.protobuf.WireFormat

/**
 * What Google Maps answers with a route on, once it has the [AaEnergyModel]: the battery left at each stop. It comes
 * through the navigation channel (message 0x8008), wrapped in one more message.
 */
data class AaEnergyForecast(
    val stops: List<Arrival>,
    /** Where the battery would run out, only when the route is longer than the range. */
    val emptyAtMeters: Int?,
) {
    /** [energyWh] can be negative (Maps thinks it does not get there) and is null while Maps is still working it out. */
    data class Arrival(val meters: Int, val energyWh: Int?, val chargerWatts: Int = 0, val chargeSeconds: Int = 0)

    companion object {
        const val MESSAGE_TYPE = 0x8008

        /** Null when the message says nothing usable. */
        fun parse(data: ByteArray, offset: Int, length: Int): AaEnergyForecast? = runCatching {
            var inner: ByteArray? = null
            CodedInputStream.newInstance(data, offset, length).each { field, wire ->
                if (field == 1 && wire == WireFormat.WIRETYPE_LENGTH_DELIMITED) { inner = readByteArray(); true } else false
            }
            parseForecast(inner ?: return null)
        }.getOrNull()

        private fun parseForecast(bytes: ByteArray): AaEnergyForecast? {
            var single: Arrival? = null
            var empty: Arrival? = null
            val stops = mutableListOf<Arrival>()
            CodedInputStream.newInstance(bytes).each { field, wire ->
                if (wire != WireFormat.WIRETYPE_LENGTH_DELIMITED) return@each false
                when (field) {
                    1 -> single = arrival(readByteArray())
                    2 -> empty = arrival(readByteArray())
                    5 -> stop(readByteArray())?.let { stops += it }
                    else -> return@each false
                }
                true
            }
            // Older versions of Maps only fill the next stop.
            val all = stops.ifEmpty { listOfNotNull(single) }
            val emptyAt = empty?.meters?.takeIf { it > 0 }
            return if (all.isEmpty() && emptyAt == null) null else AaEnergyForecast(all, emptyAt)
        }

        private fun stop(bytes: ByteArray): Arrival? {
            var arrival: Arrival? = null
            var watts = 0
            var seconds = 0
            CodedInputStream.newInstance(bytes).each { field, wire ->
                if (wire != WireFormat.WIRETYPE_LENGTH_DELIMITED) return@each false
                when (field) {
                    1 -> arrival = arrival(readByteArray())
                    2 -> CodedInputStream.newInstance(readByteArray()).each { f, w ->
                        if (w != WireFormat.WIRETYPE_VARINT) return@each false
                        when (f) {
                            2 -> watts = readInt32()
                            3 -> seconds = readInt32()
                            else -> return@each false
                        }
                        true
                    }
                    else -> return@each false
                }
                true
            }
            return arrival?.copy(chargerWatts = watts, chargeSeconds = seconds)
        }

        private fun arrival(bytes: ByteArray): Arrival? {
            var meters = 0
            var energy: Int? = null
            CodedInputStream.newInstance(bytes).each { field, wire ->
                if (wire != WireFormat.WIRETYPE_VARINT) return@each false
                when (field) {
                    1 -> meters = readInt32()
                    2 -> energy = readInt32()
                    else -> return@each false
                }
                true
            }
            return if (meters == 0 && energy == null) null else Arrival(meters, energy)
        }

        /** [body] reads the field and returns true, or returns false to have it skipped. */
        private inline fun CodedInputStream.each(body: CodedInputStream.(field: Int, wire: Int) -> Boolean) {
            while (true) {
                val tag = readTag()
                if (tag == 0) return
                if (!body(WireFormat.getTagFieldNumber(tag), WireFormat.getTagWireType(tag))) skipField(tag)
            }
        }
    }
}
