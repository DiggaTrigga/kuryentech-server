package tech.kuryentech.server.device;

import io.vertx.core.json.JsonObject;

public record Device(
        String deviceId,
        String name,
        String firmwareVersion,
        boolean online,
        long lastSeen
) {
    public JsonObject toJson() {
        return new JsonObject()
                .put("deviceId", deviceId)
                .put("name", name)
                .put("firmwareVersion", firmwareVersion)
                .put("online", online)
                .put("lastSeen", lastSeen);
    }
}