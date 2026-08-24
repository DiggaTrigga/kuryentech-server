package tech.kuryentech.server.device;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class DeviceRegistry {

    private final Map<String, Device> devices = new ConcurrentHashMap<>();
    private final List<Consumer<Device>> listeners = new CopyOnWriteArrayList<>();

    public Device register(Device device) {
        devices.put(device.deviceId(), device);
        notifyListeners(device);
        return device;
    }

    public Device updateStatus(String deviceId, boolean online) {
        Device existing = devices.get(deviceId);

        if (existing == null) {
            return null;
        }

        Device updated = new Device(
                existing.deviceId(),
                existing.name(),
                existing.firmwareVersion(),
                online,
                System.currentTimeMillis()
        );

        devices.put(deviceId, updated);
        notifyListeners(updated);

        return updated;
    }

    /**
     * Called when telemetry or heartbeat activity is received from a device.
     * If the device is unknown, it is automatically registered.
     */
    public Device touch(String deviceId) {
        if (deviceId == null || deviceId.isBlank()) {
            return null;
        }

        Device existing = devices.get(deviceId);

        if (existing == null) {
            Device created = new Device(
                    deviceId,
                    "Kuryentech Node " + deviceId,
                    "unknown",
                    true,
                    System.currentTimeMillis()
            );

            devices.put(deviceId, created);
            notifyListeners(created);

            return created;
        }

        Device updated = new Device(
                existing.deviceId(),
                existing.name(),
                existing.firmwareVersion(),
                true,
                System.currentTimeMillis()
        );

        devices.put(deviceId, updated);
        notifyListeners(updated);

        return updated;
    }

    public Collection<Device> getAll() {
        return devices.values();
    }

    public void addListener(Consumer<Device> listener) {
        listeners.add(listener);
    }

    public void removeListener(Consumer<Device> listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(Device device) {
        for (Consumer<Device> listener : listeners) {
            try {
                listener.accept(device);
            } catch (Exception exception) {
                System.err.println("Error notifying device listener: " + exception.getMessage());
            }
        }
    }
}