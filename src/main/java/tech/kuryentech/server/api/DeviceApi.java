package tech.kuryentech.server.api;

import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.handler.BodyHandler;
import tech.kuryentech.server.device.Device;
import tech.kuryentech.server.device.DeviceRegistry;

public class DeviceApi {

    private DeviceApi() {
        // Static route registration utility.
    }

    public static void registerRoutes(Router router, DeviceRegistry registry) {
        router.post("/api/devices/register").handler(BodyHandler.create().setBodyLimit(100_000));

        // GET /api/devices
        router.get("/api/devices").handler(ctx -> {
            JsonArray array = new JsonArray();
            registry.getAll().forEach(device -> array.add(device.toJson()));

            ctx.response()
                    .putHeader("Content-Type", "application/json; charset=utf-8")
                    .end(array.encode());
        });

        // POST /api/devices/register
        router.post("/api/devices/register").handler(ctx -> {
            try {
                JsonObject body = ctx.body() != null ? ctx.body().asJsonObject() : null;

                if (body == null || !body.containsKey("deviceId")) {
                    ctx.response()
                            .setStatusCode(400)
                            .putHeader("Content-Type", "application/json; charset=utf-8")
                            .end(new JsonObject().put("error", "deviceId is required").encode());
                    return;
                }

                Device newDevice = new Device(
                        body.getString("deviceId"),
                        body.getString("name", "ESP32-PZEM Node"),
                        body.getString("firmwareVersion", "1.0.0"),
                        true,
                        System.currentTimeMillis()
                );

                registry.register(newDevice);

                ctx.response()
                        .setStatusCode(201)
                        .putHeader("Content-Type", "application/json; charset=utf-8")
                        .end(newDevice.toJson().encode());
            } catch (Exception exception) {
                ctx.response()
                        .setStatusCode(400)
                        .putHeader("Content-Type", "application/json; charset=utf-8")
                        .end(new JsonObject().put("error", "Invalid JSON payload").encode());
            }
        });

        // POST /api/devices/:id/heartbeat
        router.post("/api/devices/:id/heartbeat").handler(ctx -> {
            String deviceId = ctx.pathParam("id");
            Device updated = registry.touch(deviceId);

            if (updated != null) {
                ctx.response()
                        .putHeader("Content-Type", "application/json; charset=utf-8")
                        .end(updated.toJson().encode());
            } else {
                ctx.response()
                        .setStatusCode(400)
                        .putHeader("Content-Type", "application/json; charset=utf-8")
                        .end(new JsonObject().put("error", "Invalid device id").encode());
            }
        });
    }
}