package com.reau.app.aa

import com.google.protobuf.Message
import com.reau.app.aa.proto.Sensors

class ParkingBrakeEvent(parked: Boolean = true)
    : AapMessage(Channel.ID_SEN, Sensors.SensorsMsgType.SENSOR_EVENT_VALUE, makeProto(parked)) {

    companion object {
        private fun makeProto(parked: Boolean): Message =
            Sensors.SensorBatch.newBuilder()
                .addParkingbrakeData(Sensors.SensorBatch.ParkingBrakeData.newBuilder().setIsEngaged(parked))
                .build()
    }
}
