package tech.kuryentech.server.mqtt;

import io.netty.handler.codec.mqtt.MqttQoS; // FIXED: Uses Netty's MqttQoS
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import io.vertx.mqtt.MqttEndpoint;
import io.vertx.mqtt.MqttServer;
import io.vertx.mqtt.MqttServerOptions;
import io.vertx.mqtt.messages.MqttPublishMessage;
import io.vertx.mqtt.messages.MqttSubscribeMessage;
import tech.kuryentech.server.device.DeviceRegistry;
import tech.kuryentech.server.service.EventBusAddresses;
import tech.kuryentech.server.telemetry.TelemetryRegistry;
import tech.kuryentech.server.telemetry.TelemetrySample;
import tech.kuryentech.server.telemetry.TelemetryValidator;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MqttTelemetryService {

    private static final String TOPIC_PREFIX = "kuryentech/devices/";
    private static final String TELEMETRY_SUFFIX = "/telemetry";

    private final Vertx vertx;
    private final DeviceRegistry deviceRegistry;
    private final TelemetryRegistry telemetryRegistry;

    public MqttTelemetryService(
            Vertx vertx,
            DeviceRegistry deviceRegistry,
            TelemetryRegistry telemetryRegistry
    ) {
        this.vertx = vertx;
        this.deviceRegistry = deviceRegistry;
        this.telemetryRegistry = telemetryRegistry;
    }

    public void start(String host, int port) {
        MqttServerOptions options = new MqttServerOptions();
        options.setHost(host);
        options.setPort(port);

        MqttServer mqttServer = MqttServer.create(vertx, options);

        mqttServer
                .endpointHandler(this::handleEndpoint)
                .listen()
                .onSuccess(server -> {
                    System.out.println("MQTT telemetry endpoint listening on mqtt://" + host + ":" + port);
                    System.out.println("Expected telemetry topic: " + TOPIC_PREFIX + "{deviceId}" + TELEMETRY_SUFFIX);
                })
                .onFailure(error -> {
                    System.err.println("Failed to start MQTT telemetry endpoint.");
                    System.err.println("Reason: " + error.getMessage());
                });
    }

    private void handleEndpoint(MqttEndpoint endpoint) {
        endpoint.publishHandler(message -> handlePublish(endpoint, message));
        // FIXED: Pass the endpoint into the subscribe handler
        endpoint.subscribeHandler(subscribe -> handleSubscribe(endpoint, subscribe));

        // Send CONNACK to the MQTT client.
        endpoint.accept();
    }

    // FIXED: Added MqttEndpoint to parameters
    private void handleSubscribe(MqttEndpoint endpoint, MqttSubscribeMessage subscribe) {
        List<MqttQoS> grantedQosLevels = new ArrayList<>();

        for (int i = 0; i < subscribe.topicSubscriptions().size(); i++) {
            grantedQosLevels.add(MqttQoS.AT_MOST_ONCE);
        }

        endpoint.subscribeAcknowledge(subscribe.messageId(), grantedQosLevels);
    }

    private void handlePublish(MqttEndpoint endpoint, MqttPublishMessage message) {
        String topic = message.topicName();

        try {
            String deviceId = extractDeviceId(topic);

            if (deviceId == null) {
                System.err.println("Ignored MQTT message on unsupported topic: " + topic);
                return;
            }

            if (message.payload() == null) {
                System.err.println("Rejected empty MQTT payload from device: " + deviceId);
                return;
            }

            String payload = message.payload().toString(StandardCharsets.UTF_8);
            JsonObject json = new JsonObject(payload);

            TelemetrySample sample = TelemetryValidator.parseAndValidate(deviceId, json);

            deviceRegistry.touch(sample.deviceId());
            telemetryRegistry.store(sample);

            vertx.eventBus().publish(EventBusAddresses.TELEMETRY_UPDATED, sample.toJson());

            System.out.println(
                    "Telemetry accepted from device " + sample.deviceId() +
                    " | V=" + sample.voltage() +
                    " | I=" + sample.current() +
                    " | P=" + sample.power() +
                    " | kWh=" + sample.energyKwh()
            );

            if (message.qosLevel() == MqttQoS.AT_LEAST_ONCE) {
                endpoint.publishAcknowledge(message.messageId());
            }
        } catch (Exception exception) {
            System.err.println("Rejected MQTT telemetry on topic " + topic + ": " + exception.getMessage());
        }
    }

    private String extractDeviceId(String topic) {
        if (topic == null) {
            return null;
        }

        if (!topic.startsWith(TOPIC_PREFIX) || !topic.endsWith(TELEMETRY_SUFFIX)) {
            return null;
        }

        int startIndex = TOPIC_PREFIX.length();
        int endIndex = topic.length() - TELEMETRY_SUFFIX.length();

        if (endIndex <= startIndex) {
            return null;
        }

        String deviceId = topic.substring(startIndex, endIndex);

        if (deviceId.isBlank() || deviceId.contains("/")) {
            return null;
        }

        return deviceId;
    }
}