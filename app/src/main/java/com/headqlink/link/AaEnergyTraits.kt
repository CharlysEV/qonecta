package com.headqlink.link

import com.google.protobuf.UnknownFieldSet

/**
 * #8 (Mario): at a Tesla Supercharger in Germany, Google Maps showed the wrong plugs, because Android Auto never
 * told it what the car is. Real head units declare it in the sensor service: fuel types (field 3) and EV connector
 * types (field 4), as in aa-proxy-rs and aasdk. Our proto predates those fields, so they go in as unknown fields.
 *
 * Leapmotor in Europe: CCS2 (Combo 2) for DC and Type 2 (Mennekes) for AC. The REEV also burns petrol.
 */
object AaEnergyTraits {
    const val FUEL_UNLEADED = 1L
    const val FUEL_ELECTRIC = 10L
    const val EV_CONNECTOR_MENNEKES = 2L
    const val EV_CONNECTOR_COMBO_2 = 5L

    private const val FIELD_FUEL_TYPES = 3
    private const val FIELD_EV_CONNECTORS = 4

    @JvmStatic
    fun unknownFields(reev: Boolean): UnknownFieldSet {
        val fuels = UnknownFieldSet.Field.newBuilder().addVarint(FUEL_ELECTRIC)
        if (reev) fuels.addVarint(FUEL_UNLEADED)
        val plugs = UnknownFieldSet.Field.newBuilder().addVarint(EV_CONNECTOR_COMBO_2).addVarint(EV_CONNECTOR_MENNEKES)
        return UnknownFieldSet.newBuilder()
            .addField(FIELD_FUEL_TYPES, fuels.build())
            .addField(FIELD_EV_CONNECTORS, plugs.build())
            .build()
    }

    /** The car in use is a REEV (CarSpec chosen from the cloud or by hand). */
    @JvmStatic
    fun currentIsReev(): Boolean = runCatching { CarSpec.current()?.reev == true }.getOrDefault(false)
}
