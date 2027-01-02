package de.dennisguse.opentracks.sensors.driver;

import static org.junit.Assert.assertEquals;

import android.bluetooth.BluetoothGattCharacteristic;

import org.junit.Test;

import de.dennisguse.opentracks.data.models.Distance;
import de.dennisguse.opentracks.data.models.Speed;

public class TreadmillBluetoothTest {

    @Test
    public void parse() {
        BluetoothGattCharacteristic characteristic = new BluetoothGattCharacteristic(TreadmillBluetooth.FITNESSMACHINE_TREADMILL.serviceUUID(), 0, 0);
//        characteristic.setValue(new byte[]{-124, 5, 100, 0, 42, 0, 0, 1, 0, 42, 0, 0, 0, -103, 0});
        characteristic.setValue(new byte[]{(byte) 0x84, 0x05, 0x64, 0x00, 0x2A, 0x00, 0x00, 0x01, 0x00, 0x2A, 0x00, 0x00, 0x00, (byte) 0x99, 0x00});

        // when
        TreadmillBluetooth.Data sensor = TreadmillBluetooth.parse("sensorName", characteristic);

        // then
        assertEquals(Speed.of(0.2777777777777778), sensor.speed());
        assertEquals(Distance.of(42), sensor.totalDistance());
    }
}