package tech.kuryentech.server.api;

import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.handler.BodyHandler;
import tech.kuryentech.server.device.DeviceRegistry;
import tech.kuryentech.server.service.EventBusAddresses;
import tech.kuryentech.server.telemetry.TelemetryRegistry;
import tech.kuryentech.server.telemetry.TelemetrySample;
import tech.kuryentech.server.telemetry.TelemetryValidator;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class TelemetryApi {

    private TelemetryApi() {
        // Static route registration utility.
    }

    public static void registerRoutes(
            Router router,
            Vertx vertx,
            DeviceRegistry deviceRegistry,
            TelemetryRegistry telemetryRegistry,
            boolean simulatorEnabled
    ) {
        router.get("/api/telemetry/latest").handler(ctx -> {
            JsonArray array = new JsonArray();

            telemetryRegistry.getLatestSamples().forEach(sample -> array.add(sample.toJson()));

            ctx.response()
                    .putHeader("Content-Type", "application/json; charset=utf-8")
                    .end(array.encode());
        });

        router.get("/api/telemetry/latest/:deviceId").handler(ctx -> {
            String deviceId = ctx.pathParam("deviceId");
            TelemetrySample sample = telemetryRegistry.getLatestSample(deviceId);

            if (sample == null) {
                ctx.response()
                        .setStatusCode(404)
                        .putHeader("Content-Type", "application/json; charset=utf-8")
                        .end(new JsonObject().put("error", "No telemetry found for device " + deviceId).encode());
                return;
            }

            ctx.response()
                    .putHeader("Content-Type", "application/json; charset=utf-8")
                    .end(sample.toJson().encode());
        });

        if (simulatorEnabled) {
            router.post("/api/simulator/telemetry").handler(BodyHandler.create().setBodyLimit(100_000));

            router.post("/api/simulator/telemetry").handler(ctx -> {
                try {
                    JsonObject body = ctx.body() != null ? ctx.body().asJsonObject() : null;

                    if (body == null) {
                        body = new JsonObject();
                    }

                    String deviceId = body.getString("deviceId");

                    if (deviceId == null || deviceId.isBlank()) {
                        deviceId = "SIM-" + UUID.randomUUID().toString().substring(0, 8);
                    }

                    JsonObject sampleJson = body.copy();
                    sampleJson.put("deviceId", deviceId);

                    if (!sampleJson.containsKey("timestamp")) {
                        sampleJson.put("timestamp", System.currentTimeMillis());
                    }

                    if (!sampleJson.containsKey("voltage")) {
                        sampleJson.put("voltage", randomValue(210.0, 240.0));
                    }

                    if (!sampleJson.containsKey("current")) {
                        sampleJson.put("current", randomValue(0.2, 5.0));
                    }

                    if (!sampleJson.containsKey("power")) {
                        double voltage = sampleJson.getDouble("voltage");
                        double current = sampleJson.getDouble("current");
                        double power = voltage * current * randomValue(0.92, 0.99);
                        sampleJson.put("power", Math.round(power * 100.0) / 100.0);
                    }

                    if (!sampleJson.containsKey("energyKwh")) {
                        sampleJson.put("energyKwh", randomValue(0.0, 100.0));
                    }

                    if (!sampleJson.containsKey("frequency")) {
                        sampleJson.put("frequency", randomValue(59.7, 60.3));
                    }

                    if (!sampleJson.containsKey("powerFactor")) {
                        sampleJson.put("powerFactor", randomValue(0.85, 1.0));
                    }

                    TelemetrySample sample = TelemetryValidator.parseAndValidate(deviceId, sampleJson);

                    deviceRegistry.touch(sample.deviceId());
                    telemetryRegistry.store(sample);

                    vertx.eventBus().publish(EventBusAddresses.TELEMETRY_UPDATED, sample.toJson());

                    ctx.response()
                            .setStatusCode(201)
                            .putHeader("Content-Type", "application/json; charset=utf-8")
                            .end(sample.toJson().encode());
                } catch (Exception exception) {
                    ctx.response()
                            .setStatusCode(400)
                            .putHeader("Content-Type", "application/json; charset=utf-8")
                            .end(new JsonObject().put("error", exception.getMessage()).encode());
                }
            });
        }
    }

    private static double randomValue(double min, double max) {
        double value = ThreadLocalRandom.current().nextDouble(min, max);
        return Math.round(value * 100.0) / 100.0;
    }
}