package tech.kuryentech.server.api;

import io.vertx.core.Vertx;
import io.vertx.core.eventbus.MessageConsumer;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import tech.kuryentech.server.device.Device;
import tech.kuryentech.server.device.DeviceRegistry;
import tech.kuryentech.server.service.EventBusAddresses;
import tech.kuryentech.server.telemetry.TelemetryRegistry;

import java.util.function.Consumer;

public class DeviceWebSocket {

    private DeviceWebSocket() {
        // Static route registration utility.
    }

    public static void registerRoutes(
            Router router,
            Vertx vertx,
            DeviceRegistry deviceRegistry,
            TelemetryRegistry telemetryRegistry
    ) {
        router.get("/api/ws/devices").handler(ctx -> {
            ctx.request().toWebSocket().onSuccess(ws -> {

                // Send device snapshot.
                JsonArray deviceSnapshot = new JsonArray();
                deviceRegistry.getAll().forEach(device -> deviceSnapshot.add(device.toJson()));

                ws.writeTextMessage(new JsonObject()
                        .put("type", "SNAPSHOT")
                        .put("data", deviceSnapshot)
                        .encode());

                // Send telemetry snapshot.
                JsonArray telemetrySnapshot = new JsonArray();
                telemetryRegistry.getLatestSamples().forEach(sample -> telemetrySnapshot.add(sample.toJson()));

                ws.writeTextMessage(new JsonObject()
                        .put("type", "TELEMETRY_SNAPSHOT")
                        .put("data", telemetrySnapshot)
                        .encode());

                // Listen for device updates.
                Consumer<Device> deviceListener = device -> {
                    if (!ws.isClosed()) {
                        ws.writeTextMessage(new JsonObject()
                                .put("type", "UPDATE")
                                .put("data", device.toJson())
                                .encode());
                    }
                };

                deviceRegistry.addListener(deviceListener);

                // Listen for telemetry updates via the Vert.x Event Bus.
                MessageConsumer<JsonObject> telemetryConsumer =
                        vertx.eventBus().consumer(EventBusAddresses.TELEMETRY_UPDATED);

                telemetryConsumer.handler(message -> {
                    if (!ws.isClosed()) {
                        ws.writeTextMessage(new JsonObject()
                                .put("type", "TELEMETRY")
                                .put("data", message.body())
                                .encode());
                    }
                });

                // Cleanup when WebSocket closes.
                ws.closeHandler(v -> {
                    deviceRegistry.removeListener(deviceListener);
                    telemetryConsumer.unregister();
                });

            }).onFailure(error -> {
                System.err.println("WebSocket upgrade failed: " + error.getMessage());
                ctx.fail(error);
            });
        });
    }
}