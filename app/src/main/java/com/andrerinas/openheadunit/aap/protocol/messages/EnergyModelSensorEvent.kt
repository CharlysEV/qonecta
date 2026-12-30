package com.andrerinas.openheadunit.aap.protocol.messages

import com.andrerinas.openheadunit.aap.protocol.proto.Sensors
import com.google.protobuf.ByteString

/** The car's energy sheet for Google Maps, already written by `AaEnergyModel`. */
class EnergyModelSensorEvent(model: ByteArray) :
    SensorEvent(
        Sensors.SensorType.ENERGY_MODEL_VALUE,
        Sensors.SensorBatch.newBuilder().addEnergyModel(ByteString.copyFrom(model)).build(),
    )
