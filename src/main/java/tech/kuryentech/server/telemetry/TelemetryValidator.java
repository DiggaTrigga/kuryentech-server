package tech.kuryentech.server.telemetry;

import io.vertx.core.json.JsonObject;

public final class TelemetryValidator {

    private TelemetryValidator() {
        // Static utility.
    }

    public static TelemetrySample parseAndValidate(String deviceId, JsonObject json) {
        if (deviceId == null || deviceId.isBlank()) {
            throw new IllegalArgumentException("deviceId is required");
        }

        if (json == null) {
            throw new IllegalArgumentException("Telemetry payload is required");
        }

        long timestamp = optionalLong(json, "timestamp", System.currentTimeMillis());
        if (timestamp <= 0) {
            timestamp = System.currentTimeMillis();
        }

        double voltage = requireDouble(json, "voltage");
        double current = requireDouble(json, "current");
        double power = requireDouble(json, "power");
        double energyKwh = requireDouble(json, "energyKwh");

        double frequency = optionalDouble(json, "frequency", 0.0);
        double powerFactor = optionalDouble(json, "powerFactor", 1.0);

        validateFinite("voltage", voltage);
        validateFinite("current", current);
        validateFinite("power", power);
        validateFinite("energyKwh", energyKwh);
        validateFinite("frequency", frequency);
        validateFinite("powerFactor", powerFactor);

        // Reasonable electrical bounds for preliminary validation.
        if (voltage < 0.0 || voltage > 1000.0) {
            throw new IllegalArgumentException("voltage is out of range");
        }

        if (current < 0.0 || current > 1000.0) {
            throw new IllegalArgumentException("current is out of range");
        }

        if (power < 0.0 || power > 1_000_000.0) {
            throw new IllegalArgumentException("power is out of range");
        }

        if (energyKwh < 0.0 || energyKwh > 1_000_000_000.0) {
            throw new IllegalArgumentException("energyKwh is out of range");
        }

        if (frequency < 0.0 || frequency > 100.0) {
            throw new IllegalArgumentException("frequency is out of range");
        }

        if (powerFactor < -1.0 || powerFactor > 1.0) {
            throw new IllegalArgumentException("powerFactor is out of range");
        }

        return new TelemetrySample(
                deviceId,
                timestamp,
                voltage,
                current,
                power,
                energyKwh,
                frequency,
                powerFactor
        );
    }

    private static void validateFinite(String fieldName, double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(fieldName + " must be a finite number");
        }
    }

    private static double requireDouble(JsonObject json, String field) {
        Object value = json.getValue(field);

        if (value == null) {
            throw new IllegalArgumentException(field + " is required");
        }

        if (value instanceof Number number) {
            return number.doubleValue();
        }

        try {
            return Double.parseDouble(value.toString().trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(field + " must be numeric");
        }
    }

    private static double optionalDouble(JsonObject json, String field, double defaultValue) {
        Object value = json.getValue(field);

        if (value == null) {
            return defaultValue;
        }

        if (value instanceof Number number) {
            return number.doubleValue();
        }

        try {
            return Double.parseDouble(value.toString().trim());
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }

    private static long optionalLong(JsonObject json, String field, long defaultValue) {
        Object value = json.getValue(field);

        if (value == null) {
            return defaultValue;
        }

        if (value instanceof Number number) {
            return number.longValue();
        }

        try {
            return Long.parseLong(value.toString().trim());
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }
}