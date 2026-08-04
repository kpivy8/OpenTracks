package de.dennisguse.opentracks.sensors.sensorData;

import androidx.annotation.NonNull;

import de.dennisguse.opentracks.data.models.Distance;
import de.dennisguse.opentracks.data.models.Speed;
import de.dennisguse.opentracks.sensors.driver.TreadmillBluetooth;

/**
 * Provides cadence in rpm and speed in milliseconds from Bluetooth LE Fitness Machine / Treadmill sensor.
 */
public final class AggregatorTreadmill extends Aggregator<TreadmillBluetooth.Data, AggregatorTreadmill.Data> {

    private static final String TAG = AggregatorRunning.class.getSimpleName();

    public AggregatorTreadmill(String sensorAddress, String sensorName) {
        super(sensorAddress, sensorName);
    }

    @Override
    public void computeValue(@NonNull Raw<TreadmillBluetooth.Data> current) {
        if (previous == null) {
            return;
        }

        Distance distance = null;
        if (previous.value().totalDistance() != null && current.value().totalDistance() != null) {
            distance = current.value().totalDistance().minus(previous.value().totalDistance());
            if (output != null) {
                distance = distance.plus(output.distance);
            }
        }

        output = new Data(current.value().speed(), distance);
    }

    @Override
    protected void resetOutdated() {
        Distance distance = output != null ? output.distance : Distance.ZERO;
        output = new Data(Speed.ZERO, distance);
    }

    @Override
    public void resetAggregated() {
        if (output != null) {
            output = new Data(output.speed, Distance.ZERO);
        }
    }

    public record Data(
            Speed speed,
            @NonNull Distance distance) {
    }
}

