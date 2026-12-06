# RescueMesh – Wireless Ad Hoc Networking Limitations & Technical Analysis

This document outlines the technical boundaries, protocol trade-offs, wireless physics, and Android operating system constraints inherent to **RescueMesh** and decentralized mobile ad hoc networks (MANETs).

---

## 1. Physical Wireless Layer & Radio Range

### 1.1 Radio Range & Environmental Attenuation
- **Bluetooth Low Energy (BLE)**:
  - Theoretical free-space range: Up to 100 meters.
  - Realistic indoor / urban disaster range: **10 to 30 meters**.
  - Physical obstructions (reinforced concrete walls, steel rebars, collapsed debris, heavy foliage) significantly attenuate 2.4 GHz RF signals, reducing link margin by 10 to 25 dB per wall.
- **Wi-Fi Direct / Wi-Fi Aware**:
  - High transmission throughput (up to 54–300 Mbps), but requires greater transmission power and experiences similar line-of-sight attenuation.
  - Typical peer-to-peer distance without directional antennas: **20 to 50 meters**.

### 1.2 Radio Chipset Hardware Constraints
- Modern consumer Android smartphones contain single-chip Wi-Fi / Bluetooth combo radios (e.g., Broadcom, Qualcomm Atheros, MediaTek).
- **Concurrent Connection Limits**:
  - Most commercial Android devices support a hardware ceiling of **4 to 7 concurrent BLE connections** simultaneously.
  - Attempting to establish direct links to more than 7 peers from a single phone will result in connection rejection at the Bluetooth Host Controller Interface (HCI) layer.
  - **RescueMesh Strategy**: Relies on multi-hop clustering rather than a single hub star topology, keeping the direct degree of each node to 2–4 peers.

---

## 2. Routing Protocol Trade-offs (Opportunistic vs. Link-State vs. Reactive)

RescueMesh employs an **application-layer opportunistic forwarding protocol** with dynamic route announcements, selective next-hop dispatch, Store-and-Forward delay tolerance, and reverse delivery acknowledgements.

| Protocol Class | Examples | Advantages | Drawbacks in Mobile Disasters | RescueMesh Approach |
| :--- | :--- | :--- | :--- | :--- |
| **Proactive / Link-State** | OLSR, Babel | Routes are instantly known; zero pre-send latency. | Generates continuous periodic heartbeat broadcasts. Quickly drains phone batteries even when no messages are transmitted. | Replaced by lightweight, event-driven `ROUTING_ANNOUNCE` packets sent only upon peer link change. |
| **Reactive / On-Demand** | AODV, DSR | Only discovers routes when needed; low idle bandwidth. | High route discovery latency (Route Request flood must complete before first data byte sends). Fragile if intermediate node moves. | Optimized: Checks direct peer table first; if destination is known via 2 hops, forwards immediately; otherwise falls back to Store-and-Forward. |
| **Epidemic / Gossip** | Epidemic Routing | High delivery probability in partitioned networks. | Uncontrolled flooding saturates radio channels, causing catastrophic packet collision storms. | Strict loop suppression (in-memory UUID cache + traversal trail `routeHistory`) and explicit TTL decrementation. |

### 2.1 Route Breakages in Dynamic Topologies
- In a mobile emergency scenario, responders move continuously. If an intermediate relay (e.g. Device B in $A \to B \to C \to D$) moves out of radio range while a message is in flight:
  - The link is severed.
  - Real-time stream delivery is interrupted.
- **RescueMesh Mitigation**:
  - The node buffers the un-acknowledged packet in the local Room SQLite database as `PENDING_STORE_FORWARD`.
  - As soon as Device B re-encounters another node or alternative route, the packet resumes its journey.

---

## 3. Android OS Constraints & Background Restrictions

### 3.1 Android Doze Mode & App Standby
- Starting in Android 6.0 and reinforced through Android 15/16, Android enforces aggressive power-saving states when the screen is turned off and the device is stationary.
- Under deep Doze:
  - Network access is suspended.
  - Wake locks are ignored.
  - AlarmManager alarms are deferred to periodic maintenance windows.
- **RescueMesh Architecture Countermeasure**:
  - RescueMesh runs a persistent Android **Foreground Service** (`MeshService`) displaying an ongoing notification.
  - Declares the `connectedDevice` foreground service type (`android:foregroundServiceType="connectedDevice"`).
  - Holds a `PARTIAL_WAKE_LOCK` and Wi-Fi lock to ensure radio interfaces remain powered during relay duties.

### 3.2 Manufacturer-Specific Background Killers (OEM Customizations)
- Aggressive task managers implemented by vendors (e.g., Xiaomi MIUI/HyperOS, Huawei EMUI, Samsung OneUI, OnePlus OxygenOS) aggressively terminate third-party background services despite foreground service status.
- **Operational Requirement**:
  - During disaster deployment, users must configure the system battery setting to **"Unrestricted"** for RescueMesh to prevent OEM background process termination.

### 3.3 Hardware Location Requirement for Wireless Discovery
- Android OS enforces a strict privacy policy: any application that performs Bluetooth Low Energy scanning or Wi-Fi Direct peer discovery **must** have runtime Location permission (`ACCESS_FINE_LOCATION`) and the system-wide Master Location switch enabled.
- If the phone's master Location toggle is disabled by the user, the Android Hardware Abstraction Layer (HAL) will return empty scan results, preventing nearby peer discovery even though GPS coordinates are not used for routing.

---

## 4. Scalability Boundaries

- **Optimal Network Size**: **4 to 12 physical devices** operating within a tactical incident response area (e.g., search-and-rescue team, collapsed structure perimeter, wildland fire division).
- **Scalability Limit**: In a single wireless broadcast domain without channel separation, networks exceeding **25 to 30 nodes** may experience increased CSMA/CA RF channel contention and packet drop rates if multiple emergency broadcasts occur concurrently.
- **Message Payload Sizing**:
  - RescueMesh is optimized for text, structured situational reports, telemetry, and emergency alerts (payload sizes $\le 64\text{ KB}$).
  - Streaming large multimedia files (such as high-resolution video streams) across multi-hop BLE links is impractical due to BLE physical layer throughput constraints (~1 Mbps PHY). For bulk media, Wi-Fi Direct transport mode should be selected.
