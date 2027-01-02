package de.dennisguse.opentracks.sensors;

import androidx.annotation.NonNull;

import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.sensors.driver.BluetoothDriver;
import de.dennisguse.opentracks.sensors.driver.Driver;
import de.dennisguse.opentracks.sensors.driver.TreadmillBluetooth;
import de.dennisguse.opentracks.sensors.sensorData.AggregatorTreadmill;

public class FitnessMachineTreadmillHandler extends SensorHandler<TreadmillBluetooth.Data, AggregatorTreadmill.Data> {

    protected FitnessMachineTreadmillHandler(SensorManager sensorManager) {
        super(sensorManager);
    }

    @NonNull
    @Override
    protected Driver createDriverBluetooth(String address) {
        return new BluetoothDriver<>(
                BluetoothUtils.getAdapter(getContext()),
                this,
                new TreadmillBluetooth()
        );
    }

    @NonNull
    @Override
    protected AggregatorTreadmill createAggregator(String sensorAddress, String sensorName) {
        return new AggregatorTreadmill("", null);
    }

    @Override
    protected int getSensorPreferenceKey() {
        return R.string.settings_sensor_bluetooth_treadmill_key;
    }
}
