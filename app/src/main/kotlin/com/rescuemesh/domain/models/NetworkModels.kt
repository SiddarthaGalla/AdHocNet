package com.rescuemesh.domain.models

import kotlinx.serialization.Serializable

/**
 * Message Types in RescueMesh Ad-hoc Network
 */
enum class MessageType {
    CHAT,
    VOICE_MEMO,
    EMERGENCY_SOS,
    ROUTING_ANNOUNCE,
    DELIVERY_ACK,
    BATTERY_INFO,
    LOCATION_BEACON,
    TOPOLOGY_EXCHANGE
}

/**
 * Emergency Categories for Rescue Operations
 */
enum class EmergencyCategory(val label: String, val icon: String) {
    MEDICAL("Medical Emergency", "🚑"),
    ACCIDENT("Accident / Trauma", "⚠️"),
    FIRE("Fire / Explosion", "🔥"),
    NATURAL_DISASTER("Disaster / Flood", "🌊"),
    GENERAL("General SOS", "🚨")
}

/**
 * Message Delivery Status
 */
enum class DeliveryStatus {
    PENDING_STORE_FORWARD,
    SENDING,
    SENT,
    DELIVERED,
    FORWARDED,
    FAILED
}

/**
 * Transport Layer Type
 */
enum class TransportType {
    NEARBY_CONNECTIONS,
    WIFI_DIRECT
}

/**
 * Peer Connection State
 */
enum class PeerConnectionState {
    DISCOVERED,
    CONNECTING,
    CONNECTED,
    DISCONNECTED
}

/**
 * Peer Device Information
 */
data class PeerDevice(
    val deviceId: String,
    val endpointId: String = "",
    val displayName: String,
    val nickname: String,
    val batteryPercent: Int = -1,
    val connectionState: PeerConnectionState = PeerConnectionState.DISCOVERED,
    val transportType: TransportType = TransportType.NEARBY_CONNECTIONS,
    val hopDistance: Int = 1,
    val lastSeenTimestamp: Long = System.currentTimeMillis(),
    val rssiOrSignal: String = "Good",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitude: Double? = null
)

/**
 * Wire-format Structured Network Message
 */
@Serializable
data class NetworkMessage(
    val messageId: String,
    val senderId: String,
    val senderName: String,
    val destinationId: String, // Specific Device ID or "BROADCAST"
    val messageType: String, // String representation of MessageType
    val emergencyCategory: String? = null,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val ttl: Int = 5,
    val hopCount: Int = 0,
    val lastForwardedBy: String = "",
    val routeHistory: List<String> = emptyList(),
    val ackForMessageId: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitude: Double? = null,
    val senderBattery: Int = -1
) {
    companion object {
        const val BROADCAST_DESTINATION = "BROADCAST"
        const val DEFAULT_TTL = 5
    }
}

/**
 * Local User / Device Profile
 */
data class UserDeviceProfile(
    val deviceId: String,
    val displayName: String,
    val nickname: String,
    val isSetupCompleted: Boolean = false,
    val defaultTtl: Int = 5,
    val autoAcceptConnections: Boolean = true,
    val preferredTransport: TransportType = TransportType.NEARBY_CONNECTIONS,
    val emergencySoundEnabled: Boolean = true
)
