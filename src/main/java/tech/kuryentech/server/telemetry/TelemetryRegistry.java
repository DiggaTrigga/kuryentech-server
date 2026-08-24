package tech.kuryentech.server.telemetry;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TelemetryRegistry {

    private final Map<String, TelemetrySample> latestSamples = new ConcurrentHashMap<>();

    public void store(TelemetrySample sample) {
        if (sample == null || sample.deviceId() == null || sample.deviceId().isBlank()) {
            return;
        }

        latestSamples.put(sample.deviceId(), sample);
    }

    public Collection<TelemetrySample> getLatestSamples() {
        return latestSamples.values();
    }

    public TelemetrySample getLatestSample(String deviceId) {
        if (deviceId == null || deviceId.isBlank()) {
            return null;
        }

        return latestSamples.get(deviceId);
    }
}