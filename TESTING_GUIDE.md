# RescueMesh – Multi-Device Testing & Verification Guide (4–6 Physical Android Devices)

This document provides a comprehensive, step-by-step testing protocol to evaluate **RescueMesh** across a testbed of 4 to 6 physical Android smartphones. It validates wireless ad hoc discovery, direct peer-to-peer links, multi-hop routing (A → B → C → D), store-and-forward persistence, loop suppression, topology visualization, and emergency SOS broadcasting.

---

## 1. Hardware & Testbed Preparation

### Devices Required
- **4 to 6 Physical Android Devices** running Android 8.0 (API 26) through Android 15/16 (API 35/36).
- USB debugging cables and Android Debug Bridge (`adb`).

### Device Role Assignment
Assign clear, distinguishable roles during first-launch setup:
| Device | Role Name | Node Identifier / Call Sign | Recommended Position |
| :--- | :--- | :--- | :--- |
| **Device A** | Command Post | `Alpha-Lead` | Base Station (Stationary) |
| **Device B** | Relay Station 1 | `Bravo-Relay` | Midway Corridor 1 |
| **Device C** | Relay Station 2 | `Charlie-Relay` | Midway Corridor 2 |
| **Device D** | Search Team East | `Delta-Rescue` | Distant Room / Zone 3 |
| **Device E** | Medical Team | `Echo-Medic` | Zone 4 (Optional 5th Node) |
| **Device F** | Logistics Transport | `Foxtrot-Logistics` | Zone 5 (Optional 6th Node) |

### Device Settings Checklist (All Devices)
1. **Enable Airplane Mode**: Turn Airplane Mode **ON** on all devices.
2. **Turn ON Bluetooth & Wi-Fi**: With Airplane Mode active, toggle **Bluetooth** and **Wi-Fi** back ON. *(This guarantees 100% off-grid operation with zero cellular or cloud internet interference).*
3. **Turn ON Location Services**: Android requires Location services enabled for Bluetooth Low Energy (BLE) scanning and Wi-Fi Direct peer discovery.
4. **Grant Runtime Permissions**:
   - Nearby devices / Bluetooth Scan, Advertise, Connect (`android.permission.BLUETOOTH_SCAN`, `BLUETOOTH_ADVERTISE`, `BLUETOOTH_CONNECT`).
   - Nearby Wi-Fi Devices (`android.permission.NEARBY_WIFI_DEVICES`).
   - Fine Location (`android.permission.ACCESS_FINE_LOCATION`).
   - Notifications (`android.permission.POST_NOTIFICATIONS`).

---

## 2. Installation Across Fleet via ADB

Connect each device in sequence or concurrently via a multi-port USB hub:
```powershell
# List attached devices
adb devices

# Batch install debug APK to all devices
adb -s <SERIAL_DEVICE_A> install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <SERIAL_DEVICE_B> install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <SERIAL_DEVICE_C> install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <SERIAL_DEVICE_D> install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <SERIAL_DEVICE_E> install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <SERIAL_DEVICE_F> install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 3. Test Scenarios & Step-by-Step Validation

### Scenario 1: Peer Discovery & Direct Link Establishment (A ↔ B)
**Objective**: Verify Nearby Connections discovery, advertising, and secure handshake.
1. Launch **RescueMesh** on **Device A** and **Device B**.
2. Complete setup by entering names:
   - Device A: `Alpha-Lead` (Nickname: `HQ`)
   - Device B: `Bravo-Relay` (Nickname: `R1`)
3. On both devices, navigate to **Nearby Devices** (Radar icon in the dock).
4. Tap **"Start Active Scanning"** on both devices.
5. **Expected Result**:
   - Device A detects `Bravo-Relay` with signal strength pill and node UUID.
   - Device B detects `Alpha-Lead`.
6. Tap **"Connect"** on Device A next to `Bravo-Relay`.
7. **Expected Result**:
   - Connection modal appears on Device B with pairing code. Tap **"Accept Connection"** (or auto-accepted if enabled in Settings).
   - Connection status updates to `CONNECTED` (Mint green indicator).
   - Background foreground service notification updates to: *"Mesh Connected: 1 active peer link"*.

---

### Scenario 2: Linear 4-Node Chain Formation (A ↔ B ↔ C ↔ D)
**Objective**: Build an ad hoc multi-hop topology where Device A cannot directly reach Device D.

```
[ Device A: Alpha ]  <── Direct ──>  [ Device B: Bravo ]  <── Direct ──>  [ Device C: Charlie ]  <── Direct ──>  [ Device D: Delta ]
```

1. **Physical Positioning**:
   - Position Device A and Device B within 5 meters.
   - Position Device B and Device C within 5 meters.
   - Position Device C and Device D within 5 meters.
   - *Ensure Device A is spaced at least 25–30 meters away from Device D (or separated by walls) so Device A does not have a direct radio link to Device D.*
2. **Connection Sequence**:
   - Connect **Device A** to **Device B**.
   - Connect **Device B** to **Device C**.
   - Connect **Device C** to **Device D**.
3. **Verify Routing Announcements**:
   - Upon connection, nodes exchange `ROUTING_ANNOUNCE` packets.
   - Navigate to **Settings → Topology** on **Device A**.
   - Device A will display:
     - Directly Connected: `Bravo-Relay` (1 hop).
     - Discovered Routes: `Charlie-Relay` (2 hops via Bravo), `Delta-Rescue` (3 hops via Charlie).

---

### Scenario 3: Real Multi-Hop Emergency Message Routing (A → D)
**Objective**: Transmit an ad hoc packet from Device A to Device D through intermediate relays B and C.

1. On **Device A**, open the **Emergency / Chat** screen and start a message directed to **Device D** (`Delta-Rescue`).
2. Type: `"Alpha to Delta: Water purification unit delivered at Sector 7."`
3. Tap **Send**.
4. **Observe Device A (Originator)**:
   - Initial message state shows: `IN_FLIGHT` (Single lavender checkmark).
   - Route path preview: `[Alpha-Lead] → [Bravo-Relay] → ...`
5. **Observe Device B (Intermediate Relay 1)**:
   - Device B receives packet.
   - Internal logic detects: `destinationId (Delta) != localNodeId (Bravo)`.
   - Checks TTL: decreases from 7 to 6.
   - Increments hop count: increases from 0 to 1.
   - Appends `Bravo` to `routeHistory`.
   - Forwards packet to **Device C**.
   - Records forward entry in local Room database (`forwarding_history`).
6. **Observe Device C (Intermediate Relay 2)**:
   - Device C receives packet.
   - Decreases TTL from 6 to 5.
   - Increments hop count from 1 to 2.
   - Appends `Charlie` to `routeHistory`.
   - Forwards packet to **Device D**.
7. **Observe Device D (Destination)**:
   - Device D detects: `destinationId == localNodeId`.
   - **Incoming Message Alert**: Audio tone chimes, phone vibrates.
   - Message displays prominently in chat:
     - Sender: `Alpha-Lead`
     - Content: `"Alpha to Delta: Water purification unit delivered at Sector 7."`
     - Hop Count: `3 hops`
     - Full Route Trail: `Alpha-Lead → Bravo-Relay → Charlie-Relay → Delta-Rescue`.
   - Device D autonomously constructs and dispatches a `DELIVERY_ACK` packet back along the route.
8. **Observe Reverse ACK on Device A**:
   - `DELIVERY_ACK` reaches Device A.
   - Message status indicator flips to `DELIVERED` (Double mint checkmark).
   - Delivery timestamp is recorded.

---

### Scenario 4: Store-and-Forward Intermittent Disconnection Test
**Objective**: Validate delay-tolerant store-and-forward persistence when an intermediate bridge is temporarily severed.

1. **Simulate Network Partition**:
   - Turn **OFF Bluetooth and Wi-Fi** on **Device C** (simulating a responder walking into an underground bunker or battery depletion).
   - Device B and Device D now experience a broken route.
2. **Send Message During Blackout**:
   - On **Device A**, send a message to **Device D**: `"Supplies needed at outpost Delta."`
   - Packet travels Device A → Device B.
   - Device B attempts to forward to Device C, but Device C is unreachable.
   - Device B commits packet to local Room database with status: `PENDING_STORE_FORWARD`.
   - Device B's Analytics screen shows `Store & Forward Queue: 1`.
3. **Restore Link**:
   - Turn **ON Bluetooth and Wi-Fi** on **Device C**.
   - Device B and Device C re-establish their wireless ad hoc link.
4. **Observe Autonomous Retransmission**:
   - On connection handshake, Device B's `RoutingEngine` checks pending messages in Room DB.
   - Device B automatically forwards the stored packet to Device C.
   - Device C forwards to Device D.
   - **Device D receives the stored message with zero user intervention!**
   - Device D sends ACK, updating Device A's chat state to `DELIVERED`.

---

### Scenario 5: Cyclic Topology & Loop Suppression Test
**Objective**: Verify packets never circulate endlessly in loops.

1. Form a triangle loop between 3 devices:
   - Connect **Device A** to **Device B**.
   - Connect **Device B** to **Device C**.
   - Connect **Device C** to **Device A**.
2. On **Device A**, broadcast an emergency chat message with TTL = 10.
3. **Observe Packet Traversal**:
   - Device A forwards to B and C.
   - Device B forwards to C.
   - When Device C receives the packet from B:
     - Device C checks `seenMessageIds` and `routeHistory`.
     - Detects message UUID already processed, or sees that Device C/A is already in the route history.
     - **Result**: Packet is immediately and silently dropped.
   - Verify in Logcat (`adb logcat -s RoutingEngine`):
     - `Dropped duplicate/loop message: <UUID> (Already in routeHistory)`
   - No CPU spikes or broadcast storms occur.

---

### Scenario 6: High-Urgency Emergency SOS Broadcast
**Objective**: Validate high-priority broadcast delivery, siren notifications, and vibration across all nodes.

1. On **Device A**, navigate to the **Emergency SOS** screen (Center pulsing button on the dock).
2. Select **"Medical Emergency"**.
3. Enter note: `"Paramedic required: responder suffering heat exhaustion."`
4. Tap the central pulsing **SOS** button.
5. In the confirmation dialog, tap **"BROADCAST SOS"**.
6. **Observe All Devices (B, C, D, E, F)**:
   - High-priority emergency heads-up notification appears on every phone screen even if the phone was locked or RescueMesh was minimized.
   - Emergency siren audio plays and vibration pattern pulses.
   - Emergency banner card renders at the top of the Home dashboard in vivid Emergency Crimson (`#FF6363`).
   - The alert message is stored in the Room Database with `messageType = EMERGENCY_SOS`.

---

### Scenario 7: Real-Time Network Topology Visualizer Verification
**Objective**: Validate the dynamic Canvas network graph.

1. Open the **Topology** screen (Graph icon in the dock) on **Device A**.
2. **Observe**:
   - Central purple node representing the local device (`Alpha-Lead`) with concentric pulsing aura.
   - Connected peer nodes placed radially around the center.
   - Dashed wireless link lines connecting peers.
   - Signal strength badges and battery percentages displayed next to each node.
3. While watching the screen on Device A, have **Device D** send a chat message to **Device A**.
4. **Observe**: Animated light particle traverses the edge from the peer node to the center node in real time.
5. Disconnect **Device B**:
   - Graph dynamically repaints; node B vanishes and remaining nodes reposition smoothly.

---

### Scenario 8: Network Analytics & Mathematical Validation
**Objective**: Confirm calculated metrics match physical test actions.

1. Open **Network Analytics** screen on **Device A**.
2. Compare metrics against the test actions performed:
   - **Total Transmitted**: Exactly equals total messages originated by Device A.
   - **Delivered Messages**: Matches count of messages that received an ACK.
   - **Message Delivery Rate**: Calculated as $\frac{\text{Delivered}}{\text{Total Sent}} \times 100\%$.
   - **Average Hop Count**: Correct arithmetic average of delivered packet hop counts.
   - **Session Uptime**: Running counter in `HH:mm:ss`.
   - **Battery Level & Delta**: Real hardware percentage read from Android `BatteryManager`.
3. Verify all metrics persist across application re-launch via Room SQLite database.
