package de.dennisguse.opentracks.sensors.driver;

import android.bluetooth.BluetoothGattCharacteristic;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import java.math.BigInteger;
import java.util.List;
import java.util.UUID;

import de.dennisguse.opentracks.data.models.Distance;
import de.dennisguse.opentracks.data.models.Speed;
import de.dennisguse.opentracks.sensors.ServiceMeasurementUUID;

public class TreadmillBluetooth implements BluetoothDriver.BluetoothParser<TreadmillBluetooth.Data> {

    public static final ServiceMeasurementUUID FITNESSMACHINE_TREADMILL = new ServiceMeasurementUUID(
            new UUID(0x182600001000L, 0x800000805f9b34fbL),
            new UUID(0x2ACD00001000L, 0x800000805f9b34fbL)
    );

    @Override
    public List<ServiceMeasurementUUID> getServices() {
        return List.of(FITNESSMACHINE_TREADMILL);
    }

    @Override
    public Data parsePayload(ServiceMeasurementUUID serviceMeasurementUUID, String sensorName, BluetoothGattCharacteristic characteristic) {
        return parse(sensorName, characteristic);
    }

    @VisibleForTesting
    public static Data parse(String sensorName, @NonNull BluetoothGattCharacteristic characteristic) {
        // DOCUMENTATION https://www.bluetooth.com/wp-content/uploads/Sitecore-Media-Library/Gatt/Xml/Characteristics/org.bluetooth.characteristic.treadmill_data.xml
        int valueLength = characteristic.getValue().length;
        if (valueLength == 0) {
            return null;
        }

        BigInteger flags = BigInteger.valueOf(characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT16, 0));
        //bytes are ordered LSO to MSO
        boolean hasSpeed = flags.testBit(8); //Called "More Data"
        boolean hasAverageSpeed = flags.testBit(9);
        boolean hasTotalDistance = flags.testBit(10);

        int index = 2;
        Speed speed = null;
        if (hasSpeed && valueLength - index >= 2) {
            speed = Speed.ofKMH(characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT16, index) / 100f);
        }

        index = 4;
        Distance totalDistance = null;
        if (hasTotalDistance && valueLength - index >= 3) {
            //UINT24: manually decoding as not supported by BluetoothGattCharacteristic
            int value1 = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT8, index);
            int value2 = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT8, index + 1) << 8;
            int value3 = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT8, index + 2) << 16;

            totalDistance = Distance.of(value1 + value2 + value3);
        }

        return new Data(speed, totalDistance);
    }

    public record Data(Speed speed, Distance totalDistance) {
    }
}
