package tech.kuryentech.server.telemetry;

import io.vertx.core.json.JsonObject;

public record TelemetrySample(
        String deviceId,
        long timestamp,
        double voltage,
        double current,
        double power,
        double energyKwh,
        double frequency,
        double powerFactor
) {
    public JsonObject toJson() {
        return new JsonObject()
                .put("deviceId", deviceId)
                .put("timestamp", timestamp)
                .put("voltage", voltage)
                .put("current", current)
                .put("power", power)
                .put("energyKwh", energyKwh)
                .put("frequency", frequency)
                .put("powerFactor", powerFactor);
    }
}