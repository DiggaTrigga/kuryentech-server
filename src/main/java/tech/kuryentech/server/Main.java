package tech.kuryentech.server;

import io.vertx.core.Vertx;
import io.vertx.core.VertxOptions;
import io.vertx.core.http.HttpServerOptions;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.handler.StaticHandler;
import tech.kuryentech.server.api.DeviceApi;
import tech.kuryentech.server.api.DeviceWebSocket;
import tech.kuryentech.server.api.TelemetryApi;
import tech.kuryentech.server.device.DeviceRegistry;
import tech.kuryentech.server.mqtt.MqttTelemetryService;
import tech.kuryentech.server.telemetry.TelemetryRegistry;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class Main {

    private static final String DEFAULT_HOST = "0.0.0.0";
    private static final int DEFAULT_HTTP_PORT = 8080;
    private static final int DEFAULT_MQTT_PORT = 1883;

    private Main() {
        // Utility class, no instantiation.
    }

    public static void main(String[] args) {
        String host = System.getenv().getOrDefault("HOST", DEFAULT_HOST);

        int httpPort = parsePort(
                System.getenv().getOrDefault("PORT", String.valueOf(DEFAULT_HTTP_PORT)),
                DEFAULT_HTTP_PORT
        );

        int mqttPort = parsePort(
                System.getenv().getOrDefault("MQTT_PORT", String.valueOf(DEFAULT_MQTT_PORT)),
                DEFAULT_MQTT_PORT
        );

        boolean simulatorEnabled = Boolean.parseBoolean(
                System.getenv().getOrDefault("ENABLE_SIMULATOR", "true")
        );

        Vertx vertx = Vertx.vertx(new VertxOptions());
        Router router = Router.router(vertx);

        DeviceRegistry deviceRegistry = new DeviceRegistry();
        TelemetryRegistry telemetryRegistry = new TelemetryRegistry();

        MqttTelemetryService mqttTelemetryService = new MqttTelemetryService(
                vertx,
                deviceRegistry,
                telemetryRegistry
        );

        mqttTelemetryService.start(host, mqttPort);

        registerHealthEndpoint(router, mqttPort, simulatorEnabled);
        DeviceApi.registerRoutes(router, deviceRegistry);
        TelemetryApi.registerRoutes(router, vertx, deviceRegistry, telemetryRegistry, simulatorEnabled);
        DeviceWebSocket.registerRoutes(router, vertx, deviceRegistry, telemetryRegistry);
        registerStaticDashboard(router);

        HttpServerOptions serverOptions = new HttpServerOptions()
                .setHost(host)
                .setPort(httpPort)
                .setCompressionSupported(true)
                .setTcpKeepAlive(true);

        vertx.createHttpServer(serverOptions)
                .requestHandler(router)
                .listen()
                .onSuccess(server -> {
                    int actualPort = server.actualPort();

                    System.out.println("-------------------------------------------------------");
                    System.out.println("Kuryentech server started successfully.");
                    System.out.println("HTTP dashboard: http://localhost:" + actualPort);
                    System.out.println("Health check:   http://localhost:" + actualPort + "/api/health");
                    System.out.println("Devices API:    http://localhost:" + actualPort + "/api/devices");
                    System.out.println("Telemetry API:  http://localhost:" + actualPort + "/api/telemetry/latest");
                    System.out.println("WebSocket:      ws://localhost:" + actualPort + "/api/ws/devices");
                    System.out.println("MQTT endpoint:  mqtt://" + host + ":" + mqttPort);
                    System.out.println("MQTT topic:     kuryentech/devices/{deviceId}/telemetry");
                    System.out.println("Simulator:      " + (simulatorEnabled ? "enabled" : "disabled"));
                    System.out.println("-------------------------------------------------------");
                })
                .onFailure(error -> {
                    System.err.println("Failed to start Kuryentech HTTP server.");
                    System.err.println("Reason: " + error.getMessage());

                    vertx.close().onComplete(closeResult -> {
                        System.exit(1);
                    });
                });

        registerShutdownHook(vertx);
    }

    private static int parsePort(String rawPort, int fallbackPort) {
        try {
            int port = Integer.parseInt(rawPort.trim());

            if (port <= 0 || port > 65535) {
                System.err.println("Invalid port value: " + rawPort + ". Falling back to " + fallbackPort);
                return fallbackPort;
            }

            return port;
        } catch (NumberFormatException exception) {
            System.err.println("Invalid port value: " + rawPort + ". Falling back to " + fallbackPort);
            return fallbackPort;
        }
    }

    private static void registerHealthEndpoint(Router router, int mqttPort, boolean simulatorEnabled) {
        router.get("/api/health").handler(context -> {
            JsonObject payload = new JsonObject()
                    .put("status", "UP")
                    .put("service", "KuryentechServer")
                    .put("version", "0.3.0-SNAPSHOT")
                    .put("timestamp", System.currentTimeMillis())
                    .put("modules", new JsonObject()
                            .put("http", true)
                            .put("webDashboard", true)
                            .put("deviceRegistry", true)
                            .put("websocket", true)
                            .put("telemetry", true)
                            .put("mqtt", true)
                            .put("simulator", simulatorEnabled)
                            .put("influxdb", false)
                            .put("billing", false)
                    )
                    .put("mqttPort", mqttPort);

            context.response()
                    .putHeader("Content-Type", "application/json; charset=utf-8")
                    .putHeader("Cache-Control", "no-store")
                    .end(payload.encode());
        });
    }

    private static void registerStaticDashboard(Router router) {
        StaticHandler staticHandler = StaticHandler.create("webroot")
                .setCachingEnabled(false)
                .setDirectoryListing(false);

        router.route().handler(staticHandler);
    }

    private static void registerShutdownHook(Vertx vertx) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutting down Kuryentech server...");

            CountDownLatch shutdownLatch = new CountDownLatch(1);

            vertx.close().onComplete(result -> shutdownLatch.countDown());

            try {
                if (!shutdownLatch.await(10, TimeUnit.SECONDS)) {
                    System.err.println("Vert.x shutdown timed out.");
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }

            System.out.println("Kuryentech server stopped.");
        }, "kuryentech-shutdown"));
    }
}