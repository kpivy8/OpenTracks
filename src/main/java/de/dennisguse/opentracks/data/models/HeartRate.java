package de.dennisguse.opentracks.data.models;

import androidx.annotation.Nullable;

public record HeartRate(float value) {
    public static HeartRate INVALID = HeartRate.of(0.0f);

    public static HeartRate of(float value) {
        return new HeartRate(value);
    }

    @Nullable
    public static HeartRate ofOrNull(Float value) {
        if (value == null) return null;
        HeartRate rate = of(value);
        if (rate.isValid()) return rate;

        return null;
    }

    public float getBPM() {
        return value;
    }

    public boolean isValid() {
        return !this.equals(INVALID);
    }
}
