const serverStatus = document.getElementById("server-status");
const serverDetails = document.getElementById("server-details");
const serverBadge = document.getElementById("server-badge");

const deviceList = document.getElementById("device-list");
const deviceCount = document.getElementById("device-count");
const btnAddDevice = document.getElementById("btn-add-device");

const telemetryList = document.getElementById("telemetry-list");
const telemetryCount = document.getElementById("telemetry-count");
const btnSimulateTelemetry = document.getElementById("btn-simulate-telemetry");

const devicesMap = new Map();
const telemetryMap = new Map();

let websocket = null;
let reconnectTimer = null;

function renderDevices() {
  deviceCount.textContent = `${devicesMap.size} device(s) registered.`;
  deviceList.innerHTML = "";

  if (devicesMap.size === 0) {
    deviceList.innerHTML = `
      <li class="device-placeholder">
        No devices connected. Click the button above to simulate one.
      </li>
    `;
    return;
  }

  const devices = Array.from(devicesMap.values()).sort(
    (a, b) => b.lastSeen - a.lastSeen,
  );

  for (const device of devices) {
    const li = document.createElement("li");
    li.className = `device-item ${device.online ? "online" : "offline"}`;

    const lastSeen = new Date(device.lastSeen).toLocaleTimeString();

    li.innerHTML = `
      <div class="device-info">
        <span class="device-name">${device.name}</span>
        <span class="device-id">
          ID: ${device.deviceId} · FW: ${device.firmwareVersion} · Last Seen: ${lastSeen}
        </span>
      </div>
      <span class="device-status">
        ${device.online ? "Online" : "Offline"}
      </span>
    `;

    deviceList.appendChild(li);
  }
}

function renderTelemetry() {
  telemetryCount.textContent = `${telemetryMap.size} device telemetry sample(s) stored.`;
  telemetryList.innerHTML = "";

  if (telemetryMap.size === 0) {
    telemetryList.innerHTML = `
      <li class="device-placeholder">
        No telemetry received yet.
      </li>
    `;
    return;
  }

  const samples = Array.from(telemetryMap.values()).sort(
    (a, b) => b.timestamp - a.timestamp,
  );

  for (const sample of samples) {
    const li = document.createElement("li");
    li.className = "telemetry-item";

    const time = new Date(sample.timestamp).toLocaleTimeString();

    li.innerHTML = `
      <div class="telemetry-device">
        ${sample.deviceId}
      </div>

      <div class="telemetry-values">
        <span>${sample.voltage.toFixed(2)} V</span>
        <span>${sample.current.toFixed(2)} A</span>
        <span>${sample.power.toFixed(2)} W</span>
        <span>${sample.energyKwh.toFixed(3)} kWh</span>
      </div>

      <div class="telemetry-time">
        ${time}
      </div>
    `;

    telemetryList.appendChild(li);
  }
}

function connectWebSocket() {
  const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
  const url = `${protocol}//${window.location.host}/api/ws/devices`;

  websocket = new WebSocket(url);

  websocket.onmessage = (event) => {
    const message = JSON.parse(event.data);

    if (message.type === "SNAPSHOT") {
      devicesMap.clear();
      message.data.forEach((device) => devicesMap.set(device.deviceId, device));
      renderDevices();
    }

    if (message.type === "UPDATE") {
      devicesMap.set(message.data.deviceId, message.data);
      renderDevices();
    }

    if (message.type === "TELEMETRY_SNAPSHOT") {
      telemetryMap.clear();
      message.data.forEach((sample) =>
        telemetryMap.set(sample.deviceId, sample),
      );
      renderTelemetry();
    }

    if (message.type === "TELEMETRY") {
      telemetryMap.set(message.data.deviceId, message.data);
      renderTelemetry();

      // Telemetry also means the device is active.
      devicesMap.set(message.data.deviceId, {
        deviceId: message.data.deviceId,
        name:
          devicesMap.get(message.data.deviceId)?.name ||
          `Kuryentech Node ${message.data.deviceId}`,
        firmwareVersion:
          devicesMap.get(message.data.deviceId)?.firmwareVersion || "unknown",
        online: true,
        lastSeen: message.data.timestamp,
      });

      renderDevices();
    }
  };

  websocket.onclose = () => {
    console.warn("WebSocket closed. Reconnecting in 3 seconds...");

    if (reconnectTimer) {
      clearTimeout(reconnectTimer);
    }

    reconnectTimer = setTimeout(connectWebSocket, 3000);
  };

  websocket.onerror = (error) => {
    console.error("WebSocket error:", error);
  };
}

async function refreshServerHealth() {
  try {
    const response = await fetch("/api/health", {
      cache: "no-store",
    });

    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }

    const data = await response.json();

    serverStatus.textContent = data.status;
    serverStatus.classList.remove("offline");
    serverStatus.classList.add("online");

    serverBadge.textContent = "Server Online";
    serverBadge.classList.remove("offline");
    serverBadge.classList.add("online");

    const timestamp = new Date(data.timestamp).toLocaleString();

    serverDetails.textContent =
      `Service: ${data.service} · ` +
      `Version: ${data.version} · ` +
      `MQTT Port: ${data.mqttPort ?? "unknown"} · ` +
      `Last checked: ${timestamp}`;
  } catch (error) {
    serverStatus.textContent = "DOWN";
    serverStatus.classList.remove("online");
    serverStatus.classList.add("offline");

    serverBadge.textContent = "Server Offline";
    serverBadge.classList.remove("online");
    serverBadge.classList.add("offline");

    serverDetails.textContent = `Unable to reach Kuryentech server. ${error.message}`;
  }
}

async function refreshDevices() {
  try {
    const response = await fetch("/api/devices", {
      cache: "no-store",
    });

    if (!response.ok) {
      return;
    }

    const devices = await response.json();

    devicesMap.clear();
    devices.forEach((device) => devicesMap.set(device.deviceId, device));
    renderDevices();
  } catch (error) {
    console.error("Failed to refresh devices:", error);
  }
}

async function refreshTelemetry() {
  try {
    const response = await fetch("/api/telemetry/latest", {
      cache: "no-store",
    });

    if (!response.ok) {
      return;
    }

    const samples = await response.json();

    telemetryMap.clear();
    samples.forEach((sample) => telemetryMap.set(sample.deviceId, sample));
    renderTelemetry();
  } catch (error) {
    console.error("Failed to refresh telemetry:", error);
  }
}

async function simulateDeviceConnection() {
  const randomId = "ESP-" + Math.floor(Math.random() * 10000);

  btnAddDevice.disabled = true;
  btnAddDevice.textContent = "Registering...";

  try {
    await fetch("/api/devices/register", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        deviceId: randomId,
        name: "Kuryentech Node " + randomId,
        firmwareVersion: "1.0.4",
      }),
    });
  } catch (error) {
    console.error("Failed to register simulated device:", error);
  } finally {
    btnAddDevice.disabled = false;
    btnAddDevice.textContent = "+ Simulate Device Connection";
  }
}

async function simulateTelemetry() {
  btnSimulateTelemetry.disabled = true;
  btnSimulateTelemetry.textContent = "Publishing...";

  try {
    await fetch("/api/simulator/telemetry", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({}),
    });
  } catch (error) {
    console.error("Failed to simulate telemetry:", error);
  } finally {
    btnSimulateTelemetry.disabled = false;
    btnSimulateTelemetry.textContent = "+ Simulate Telemetry";
  }
}

btnAddDevice.addEventListener("click", simulateDeviceConnection);
btnSimulateTelemetry.addEventListener("click", simulateTelemetry);

refreshServerHealth();
refreshDevices();
refreshTelemetry();
connectWebSocket();

setInterval(() => {
  refreshServerHealth();
}, 5000);
