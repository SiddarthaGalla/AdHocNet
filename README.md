# RescueMesh – Wireless Ad Hoc Network Visualizer & Emergency Messaging

[![License: MIT](https://img.shields.io/badge/License-MIT-C6B5E8.svg)](./LICENSE)
[![Platform: Android](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026--36)-D2F4B3.svg)](./app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF.svg)](./gradle/libs.versions.toml)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20Material%203-4285F4.svg)](./app/build.gradle.kts)

**RescueMesh** is an off-grid, peer-to-peer wireless ad hoc emergency messaging and network visualization application built for Android. Designed as a Mobile Computing capstone project, RescueMesh enables clusters of physical Android smartphones to autonomously discover each other, form mesh topologies without internet access or cellular base stations, route encrypted private chats and emergency SOS alerts across multiple hops (`Device A → B → C → D`), store and forward messages during intermittent disconnections, and visualize network dynamics in real time.

<p align="center">
  <img src="./ui_images/00_rescuemesh_3d_mockup_showcase.jpg" alt="RescueMesh 3D Multi-Device Showcase" width="100%"/>
</p>

---

## ✦ UI & Features Gallery

All interface previews and device showcase renders are stored in the [`ui_images/`](./ui_images) directory:

| Screen | Preview | Description |
| :--- | :---: | :--- |
| **Home Dashboard** | <img src="./ui_images/01_home_dashboard.png" width="180"/> | Editorial serif header, 2×2 live telemetry tiles, throughput sparkline, battery monitor, and floating pill navigation dock. |
| **Network Topology** | <img src="./ui_images/02_network_topology.png" width="180"/> | Real-time interactive Canvas mesh graph displaying local node, direct 1-hop links, multi-hop nodes, and animated packet flows. |
| **Emergency SOS** | <img src="./ui_images/03_emergency_sos.png" width="180"/> | High-urgency SOS broadcaster with pulsing crimson button, category selection, situational note, and confirmation safety dialog. |
| **Multi-Hop Chat** | <img src="./ui_images/04_multi_hop_chat.png" width="180"/> | End-to-end encrypted (`AES/GCM`) direct & multi-hop chat with delivery ACKs, hop trail indicators, and quick-response chips. |
| **Routing Inspector** | <img src="./ui_images/05_message_routing_trace.png" width="180"/> | Per-packet hop-by-hop trace showing originator, intermediate forwarders, TTL decrements, and reverse `DELIVERY_ACK`. |
| **Network Analytics** | <img src="./ui_images/06_network_analytics.png" width="180"/> | Real-time calculated metrics from Room SQLite logs: Delivery Rate %, Avg/Max Hops, Forwarding Volume, Uptime, and Battery Delta. |
| **Nearby Discovery** | <img src="./ui_images/07_nearby_discovery.png" width="180"/> | Autonomous BLE & Wi-Fi Aware discovery radar with peer cards, signal info, and connection controls. |
| **Transport Manager** | <img src="./ui_images/08_connection_manager.png" width="180"/> | Switch between Google Nearby Connections (`P2P_CLUSTER`) and native Wi-Fi Direct TCP sockets (port `8988`). |

---

## ✦ Key Capabilities

1. **Hardware-Level Wireless Ad Hoc Transports**
   - **Google Play Services Nearby Connections API**: Configured with `Strategy.P2P_CLUSTER` for multi-peer mesh topologies operating over Bluetooth Low Energy (BLE), Wi-Fi Direct, and Wi-Fi Aware.
   - **Native Android Wi-Fi Direct (P2P)**: Direct peer-to-peer transport manager with group negotiation and TCP streaming sockets (`ServerSocket` on port `8988`).
   - Unified `TransportManager` bridging both communication layers.

2. **Application-Level Multi-Hop Routing Engine**
   - Real multi-hop packet forwarding without simulated nodes or fake routing:
     `Device A ──► Device B ──► Device C ──► Device D`
   - **Hop Count & TTL Management**: Decrements `ttl` and increments `hopCount` at every hop; drops packets safely when `ttl <= 1` before forwarding.
   - **Loop Suppression**: Dual-layer loop prevention combining an in-memory `seenMessageIds` cache with traversal path inspection (`routeHistory: List<String>`).
   - **Dynamic Route Announcements**: Nodes broadcast `ROUTING_ANNOUNCE` control messages upon link changes to advertise reachable peers and hop distances.
   - **Reverse Delivery Acknowledgements (`DELIVERY_ACK`)**: Destination nodes dispatch paired ACKs back toward the original sender, updating message status to `DELIVERED`.
   - **Battery-Aware Smart Routing**: Scores candidate paths using hop count + peer battery telemetry, autonomously avoiding `< 15%` battery relays whenever healthier paths exist to prevent network exhaustion.

3. **End-to-End Encrypted Chat & PTT Offline Voice Notes (`MeshCrypto`, `AudioVoiceManager`)**
   - Direct `CHAT` and `VOICE_MEMO` payloads are encrypted with `AES/GCM/NoPadding` (`ENC:<iv>:<ciphertext>`) using deterministic peer-pair SHA-256 derived keys (`MeshCrypto.kt`), so intermediate relay nodes forward the routing envelope without reading private message contents.
   - **Push-to-Talk (PTT) Offline Voice Notes**: Record compact AAC/MPEG-4 voice memos (up to 10s) right inside the unified WhatsApp-style chronological chat screen, transmit over the ad hoc mesh, and play them back completely offline with live waveform & `Received` / `Delivered ✓✓` receipts.
   - `EMERGENCY_SOS` broadcasts remain plaintext so every responder in range can immediately read and display urgent alerts.

4. **Autonomous Store-and-Forward Mechanism**
   - Unreachable or disconnected outgoing/relay messages are persisted in the local Room SQLite database with status `PENDING_STORE_FORWARD`.
   - When new peer connections are established, `RoutingEngine.triggerStoreAndForward()` automatically re-evaluates and forwards queued packets.

5. **Real-Time Network Topology & Offline Tactical Radar Grid Map**
   - Custom Jetpack Compose `Canvas` (`TopologyVisualizer.kt`) rendering connected peers and multi-hop routes from live state with pulsing rings, dashed link edges, and animated packet particles.
   - **Offline Tactical Radar Grid Map (`TacticalRadarScreen.kt`)**: Zero-internet radar view with concentric distance rings (`50m`, `100m`, `250m`, `500m` / `2km`), compass rose, live responder pins, and pulsing crimson SOS distress pins plotted via Haversine distance & bearing.

6. **Hardware Telemetry, Offline GPS, Foreground Service & Analytics**
   - **Offline GPS Coordinates in SOS (`OfflineLocationProvider.kt`)**: Uses hardware `LocationManager` (GPS/Passive providers, zero internet required) to attach exact latitude, longitude, and elevation (altitude) automatically to SOS distress beacons and location beacons.
   - Real-time `BatteryManager` monitoring (`DeviceMonitor.kt`) with `BATTERY_INFO` peer telemetry sharing.
   - Persistent `MeshService` foreground service (`connectedDevice` type) holding a partial wake lock and live peer count notification.
   - Real analytics (`AnalyticsManager.kt`) computed from Room DAOs:
     - `Message Delivery Rate (%) = (Delivered Messages / Sent Messages) × 100`
     - `Average Hop Count = Average hops across Delivered Messages`
     - Total discovered peers, active connections, max hops, forwarding volume, pending queue, and session uptime.

7. **High-Urgency Emergency SOS System**
   - 4 Emergency Categories: **Medical**, **Accident**, **Fire**, and **General Emergency**.
   - Double-confirmation SOS trigger dialog to prevent accidental alerts.
   - Dedicated Android `NotificationChannel` (`IMPORTANCE_HIGH`) with alarm audio usage and vibration alerts.

---

## ✦ System Architecture & Package Structure

```text
app/src/main/
├── AndroidManifest.xml                   # BLE, Wi-Fi Direct, Location, Foreground Service permissions
├── java/com/rescuemesh/data/database/
│   ├── ConnectionHistoryDao.java         # Connection lifecycle DAO
│   ├── ConnectionHistoryEntity.java      # Peer join/leave log entity
│   ├── ForwardingHistoryDao.java         # Multi-hop forward log DAO
│   ├── ForwardingHistoryEntity.java      # Forwarding hops entity
│   ├── MessageDao.java                   # Message & chat log DAO
│   ├── MessageEntity.java                # Room SQLite message entity
│   ├── NetworkMetricDao.java             # Periodic analytics snapshot DAO
│   ├── NetworkMetricEntity.java          # Metric snapshot entity
│   ├── PeerDeviceDao.java                # Known peers table DAO
│   ├── PeerDeviceEntity.java             # Discovered/connected peer entity
│   └── RescueMeshDatabase.java           # Room database configuration
└── kotlin/com/rescuemesh/
    ├── analytics/
    │   └── AnalyticsManager.kt           # Calculates delivery rates, hop averages, uptime
    ├── data/
    │   ├── IdentityManager.kt            # Local node ID, display name, nickname, settings
    │   └── repository/
    │       └── RescueMeshRepository.kt   # Coroutine StateFlow database abstraction
    ├── domain/
    │   ├── models/
    │   │   └── NetworkModels.kt          # NetworkMessage, PeerDevice, Transport/Status enums
    │   └── routing/
    │       └── RoutingEngine.kt          # Multi-hop forwarding, TTL, loops, ACKs, Store-and-Forward
    ├── network/
    │   ├── nearby/
    │   │   └── NearbyConnectionsManager.kt # Google Play Services P2P_CLUSTER manager
    │   ├── transport/
    │   │   └── TransportManager.kt       # Unified bridge for Nearby & Wi-Fi Direct
    │   └── wifidirect/
    │       └── WifiDirectManager.kt      # Wi-Fi P2P Group & TCP Socket engine (port 8988)
    ├── services/
    │   └── MeshService.kt                # Foreground service for persistent ad hoc mesh
    ├── ui/
    │   ├── components/
    │   │   ├── BottomNavBar.kt           # Floating pill bottom navigation bar
    │   │   ├── CommonComponents.kt       # MeshCard, StatTile, PastelBannerCard, PillButton
    │   │   └── TopologyVisualizer.kt     # Canvas with animated pulsing nodes & packet flows
    │   ├── main/
    │   │   └── RescueMeshViewModel.kt    # Central MVVM ViewModel
    │   ├── screens/                      # All 15 Jetpack Compose screens (including TacticalRadarScreen)
    │   └── theme/                        # Dark theme palette, Material 3 theme & typography
    ├── utils/
    │   ├── AudioVoiceManager.kt          # Offline PTT AAC voice memo recorder & player
    │   ├── DeviceMonitor.kt              # BatteryManager receiver & hardware info
    │   ├── EmergencyNotificationManager.kt # Heads-up notification channels & audio alerts
    │   ├── MeshCrypto.kt                 # AES/GCM end-to-end encryption helper
    │   └── OfflineLocationProvider.kt    # Hardware GPS & Haversine distance/bearing math
    ├── MainActivity.kt                   # Runtime permissions & Compose entry point
    ├── Navigation.kt                     # Backstack routing host for all 15 screens
    └── RescueMeshApp.kt                  # Application class & singleton initialization
```

---

## ✦ Getting Started & Build Instructions

### Prerequisites
- **Android Studio**: Ladybug (2024.2.1) or newer.
- **Java Development Kit**: JDK 21 (with `jlink`).
- **Android SDK**: Compile SDK `36`, Target SDK `35`, Minimum SDK `26` (Android 8.0 Oreo).
- **Physical Test Devices**: 2 to 6 physical Android devices with Bluetooth LE and Wi-Fi Direct support.

### Building via Command Line
```powershell
# Clone the repository
git clone https://github.com/SiddarthaGalla/AdHocNet.git
cd AdHocNet

# Build Debug APK
./gradlew assembleDebug

# Output APK path:
# app/build/outputs/apk/debug/app-debug.apk
```

### Installing on Multiple Physical Devices
```powershell
adb devices
adb -s <DEVICE_SERIAL_1> install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <DEVICE_SERIAL_2> install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## ✦ Documentation & Testing

- **[TESTING_GUIDE.md](./TESTING_GUIDE.md)** – Step-by-step evaluation scenarios across 4–6 physical Android devices (discovery, linear `A → B → C → D` multi-hop routing, store-and-forward disconnections, cyclic loop suppression, and SOS broadcasting).
- **[LIMITATIONS.md](./LIMITATIONS.md)** – Technical analysis of wireless physics, radio range, BLE vs. Wi-Fi Direct trade-offs, opportunistic routing behavior, and Android OS background restrictions.
- **[LICENSE](./LICENSE)** – MIT License.
