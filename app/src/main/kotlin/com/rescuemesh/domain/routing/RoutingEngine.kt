package com.rescuemesh.domain.routing

import android.util.Log
import com.rescuemesh.data.repository.RescueMeshRepository
import com.rescuemesh.domain.models.DeliveryStatus
import com.rescuemesh.domain.models.MessageType
import com.rescuemesh.domain.models.NetworkMessage
import com.rescuemesh.domain.models.PeerConnectionState
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.network.transport.TransportManager
import com.rescuemesh.utils.DeviceMonitor
import com.rescuemesh.utils.EmergencyNotificationManager
import com.rescuemesh.utils.MeshCrypto
import com.rescuemesh.utils.OfflineLocationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class RouteEntry(
    val destinationId: String,
    val nextHopEndpointId: String,
    val nextHopDeviceId: String,
    val hopDistance: Int,
    val nextHopBattery: Int = -1,
    val timestamp: Long = System.currentTimeMillis()
)

class RoutingEngine(
    private val myDeviceId: String,
    private var myDisplayName: String,
    private val transportManager: TransportManager,
    private val repository: RescueMeshRepository,
    private val notificationManager: EmergencyNotificationManager,
    private val deviceMonitor: DeviceMonitor,
    private val offlineLocationProvider: OfflineLocationProvider,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "RoutingEngine"
        private const val SEEN_CACHE_MAX_SIZE = 1500
        const val LOW_BATTERY_THRESHOLD = 15
    }

    // Routing table: destinationId -> RouteEntry
    private val routingTable = ConcurrentHashMap<String, RouteEntry>()

    // Real-time battery map: deviceId -> batteryPercent
    private val peerBatteryMap = ConcurrentHashMap<String, Int>()
    private val _peerBatteries = MutableStateFlow<Map<String, Int>>(emptyMap())
    val peerBatteries: StateFlow<Map<String, Int>> = _peerBatteries.asStateFlow()

    // Duplicate prevention cache: messageId -> firstSeenTimestamp
    private val seenMessageIds = ConcurrentHashMap<String, Long>()

    // Topology links for visualization: Pair(nodeA, nodeB)
    private val _networkEdges = MutableStateFlow<Set<Pair<String, String>>>(emptySet())
    val networkEdges: StateFlow<Set<Pair<String, String>>> = _networkEdges.asStateFlow()

    // Live messages delivered for UI feedback
    private val _liveDeliveredMessages = MutableSharedFlow<NetworkMessage>(extraBufferCapacity = 32)
    val liveDeliveredMessages: SharedFlow<NetworkMessage> = _liveDeliveredMessages.asSharedFlow()

    private var lastBroadcastBattery = -1

    init {
        // Collect incoming messages from transport layer
        scope.launch {
            transportManager.incomingMessages.collect { rawMessage ->
                handleIncomingMessage(rawMessage)
            }
        }

        // Collect connection events to update routing table and trigger Store-and-Forward
        scope.launch {
            transportManager.connectionEvents.collect { (peer, event) ->
                handleConnectionEvent(peer, event)
            }
        }

        // Broadcast local battery updates when battery percentage changes
        scope.launch {
            deviceMonitor.batteryState.collect { status ->
                if (status.percentage != lastBroadcastBattery && transportManager.connectedPeers.value.isNotEmpty()) {
                    lastBroadcastBattery = status.percentage
                    broadcastBatteryStatus()
                }
            }
        }

        // Broadcast offline GPS location beacons to connected peers when fix updates
        scope.launch {
            offlineLocationProvider.locationState.collect { loc ->
                if (loc.hasFix && transportManager.connectedPeers.value.isNotEmpty()) {
                    broadcastLocationBeacon()
                }
            }
        }
    }

    /**
     * Lower score = better route.
     * Heavily penalizes paths whose next hop is below 15% battery so low-battery devices are protected.
     */
    private fun computeRouteScore(hopDistance: Int, nextHopBattery: Int): Int {
        val hopCost = hopDistance * 100
        val batteryPenalty = when {
            nextHopBattery in 1 until LOW_BATTERY_THRESHOLD -> 10_000
            nextHopBattery in LOW_BATTERY_THRESHOLD..100 -> (100 - nextHopBattery)
            else -> 30
        }
        return hopCost + batteryPenalty
    }

    private fun getKnownPeerBattery(deviceId: String): Int {
        return peerBatteryMap[deviceId]
            ?: transportManager.connectedPeers.value.values.find { it.deviceId == deviceId }?.batteryPercent
            ?: -1
    }

    private fun isLowBatteryProtected(deviceId: String): Boolean {
        val bat = getKnownPeerBattery(deviceId)
        return bat in 1 until LOW_BATTERY_THRESHOLD
    }

    private fun handleConnectionEvent(peer: PeerDevice, event: String) {
        when (event) {
            "CONNECTED" -> {
                val peerBat = if (peer.batteryPercent > 0) peer.batteryPercent else getKnownPeerBattery(peer.deviceId)
                if (peerBat > 0) {
                    peerBatteryMap[peer.deviceId] = peerBat
                    _peerBatteries.value = peerBatteryMap.toMap()
                }

                // Add direct route
                routingTable[peer.deviceId] = RouteEntry(
                    destinationId = peer.deviceId,
                    nextHopEndpointId = peer.endpointId,
                    nextHopDeviceId = peer.deviceId,
                    hopDistance = 1,
                    nextHopBattery = peerBat
                )
                updateNetworkTopology()

                // Save to Room DB for persistence & analytics
                scope.launch {
                    repository.recordPeer(peer.copy(batteryPercent = peerBat))
                    repository.recordConnectionEvent(
                        peer.deviceId,
                        peer.displayName,
                        peer.transportType,
                        "CONNECTED"
                    )
                }

                // Announce our presence, known routes, battery, and offline GPS location to the new peer
                broadcastRouteAnnounce()
                broadcastBatteryStatus()
                broadcastLocationBeacon()

                // Trigger Store-and-Forward retry for pending messages
                triggerStoreAndForward()
            }
            "DISCONNECTED" -> {
                routingTable.remove(peer.deviceId)
                // Remove any routes that had this peer as next hop
                val iterator = routingTable.entries.iterator()
                while (iterator.hasNext()) {
                    val entry = iterator.next()
                    if (entry.value.nextHopDeviceId == peer.deviceId) {
                        iterator.remove()
                    }
                }
                updateNetworkTopology()

                scope.launch {
                    repository.recordPeer(peer.copy(connectionState = PeerConnectionState.DISCONNECTED))
                    repository.recordConnectionEvent(
                        peer.deviceId,
                        peer.displayName,
                        peer.transportType,
                        "DISCONNECTED"
                    )
                }
            }
        }
    }

    /**
     * Send an outgoing message originated on this device
     */
    suspend fun sendOutgoingMessage(
        destinationId: String,
        content: String,
        messageType: MessageType = MessageType.CHAT,
        emergencyCategory: String? = null,
        customTtl: Int = NetworkMessage.DEFAULT_TTL
    ): NetworkMessage = withContext(Dispatchers.IO) {
        val messageId = UUID.randomUUID().toString()
        val isPrivateUnicast = (messageType == MessageType.CHAT || messageType == MessageType.VOICE_MEMO) &&
            destinationId != NetworkMessage.BROADCAST_DESTINATION

        val contentToSend = if (isPrivateUnicast) {
            MeshCrypto.encryptDirectMessage(content, myDeviceId, destinationId)
        } else {
            content
        }

        // Refresh offline hardware GPS coordinates without internet
        offlineLocationProvider.refreshLastKnown()
        val loc = offlineLocationProvider.locationState.value
        val attachGps = loc.hasFix && (messageType == MessageType.EMERGENCY_SOS || messageType == MessageType.LOCATION_BEACON)

        val message = NetworkMessage(
            messageId = messageId,
            senderId = myDeviceId,
            senderName = myDisplayName,
            destinationId = destinationId,
            messageType = messageType.name,
            emergencyCategory = emergencyCategory,
            content = contentToSend,
            timestamp = System.currentTimeMillis(),
            ttl = customTtl,
            hopCount = 0,
            lastForwardedBy = myDeviceId,
            routeHistory = listOf(myDeviceId),
            latitude = if (attachGps) loc.latitude else null,
            longitude = if (attachGps) loc.longitude else null,
            altitude = if (attachGps) loc.altitudeMeters else null,
            senderBattery = deviceMonitor.batteryPercentage
        )

        // Save readable plaintext locally for sender's own history/chat UI while transmitting encrypted packet
        val localDisplayMessage = message.copy(content = content)

        // Mark as seen to avoid echoing back
        markMessageSeen(messageId)

        val connectedPeers = transportManager.connectedPeers.value

        if (destinationId == NetworkMessage.BROADCAST_DESTINATION) {
            repository.saveMessage(localDisplayMessage, DeliveryStatus.SENT, isIncoming = false)
            transportManager.broadcastMessage(message)
            return@withContext localDisplayMessage
        }

        // Direct connection check
        val directPeer = connectedPeers.values.find { it.deviceId == destinationId }
        if (directPeer != null) {
            repository.saveMessage(localDisplayMessage, DeliveryStatus.SENDING, isIncoming = false)
            transportManager.sendMessageToPeer(directPeer.endpointId, message) { success ->
                scope.launch {
                    val status = if (success) DeliveryStatus.SENT else DeliveryStatus.PENDING_STORE_FORWARD
                    repository.updateMessageStatus(messageId, status)
                }
            }
            return@withContext localDisplayMessage
        }

        // Battery-aware multi-hop routing table lookup
        val route = routingTable[destinationId]
        val routeBatteryHealthy = route != null && !isLowBatteryProtected(route.nextHopDeviceId)
        if (route != null && connectedPeers.containsKey(route.nextHopEndpointId) && routeBatteryHealthy) {
            repository.saveMessage(localDisplayMessage, DeliveryStatus.SENDING, isIncoming = false)
            transportManager.sendMessageToPeer(route.nextHopEndpointId, message) { success ->
                scope.launch {
                    val status = if (success) DeliveryStatus.SENT else DeliveryStatus.PENDING_STORE_FORWARD
                    repository.updateMessageStatus(messageId, status)
                }
            }
            return@withContext localDisplayMessage
        }

        // Battery-aware controlled ad-hoc relay: prefer peers with battery >= 15%
        val healthyPeers = connectedPeers.values.filter { !isLowBatteryProtected(it.deviceId) }
        val targetPeers = if (healthyPeers.isNotEmpty()) healthyPeers else connectedPeers.values.toList()

        if (targetPeers.isNotEmpty()) {
            repository.saveMessage(localDisplayMessage, DeliveryStatus.SENT, isIncoming = false)
            if (healthyPeers.size == connectedPeers.size) {
                transportManager.broadcastMessage(message)
            } else {
                targetPeers
                    .sortedByDescending { getKnownPeerBattery(it.deviceId) }
                    .forEach { peer ->
                        transportManager.sendMessageToPeer(peer.endpointId, message) {}
                    }
            }
        } else {
            Log.d(TAG, "No peers available. Storing message $messageId in pending queue")
            repository.saveMessage(localDisplayMessage, DeliveryStatus.PENDING_STORE_FORWARD, isIncoming = false)
        }

        return@withContext localDisplayMessage
    }

    /**
     * Core Multi-Hop Forwarding & Processing Engine
     */
    private fun handleIncomingMessage(message: NetworkMessage) {
        scope.launch(Dispatchers.IO) {
            // 1. Loop Prevention: check if we already processed this message ID
            if (isMessageDuplicate(message.messageId)) {
                Log.d(TAG, "Duplicate message ${message.messageId} dropped")
                return@launch
            }

            // 2. Loop Prevention: check if myDeviceId is already in route history
            if (message.routeHistory.contains(myDeviceId)) {
                Log.d(TAG, "Routing loop detected for ${message.messageId}. Dropping.")
                return@launch
            }

            markMessageSeen(message.messageId)

            // Passive battery & GPS telemetry sync from header
            if (message.senderBattery > 0 && message.senderId != myDeviceId) {
                peerBatteryMap[message.senderId] = message.senderBattery
                _peerBatteries.value = peerBatteryMap.toMap()
                repository.updatePeerBattery(message.senderId, message.senderBattery)
            }
            if (message.latitude != null && message.longitude != null && message.senderId != myDeviceId) {
                repository.updatePeerLocation(message.senderId, message.latitude, message.longitude, message.altitude)
            }

            // Update routing topology based on route history
            learnRouteFromMessage(message)

            // 3. Handle Special Internal Message Types
            when (message.messageType) {
                MessageType.ROUTING_ANNOUNCE.name -> {
                    handleRouteAnnounce(message)
                    return@launch
                }
                MessageType.BATTERY_INFO.name -> {
                    handleBatteryInfo(message)
                    return@launch
                }
                MessageType.LOCATION_BEACON.name -> {
                    // Location already updated above from header
                    return@launch
                }
                MessageType.DELIVERY_ACK.name -> {
                    handleDeliveryAck(message)
                    return@launch
                }
            }

            // 4. Check if I am the final destination or if it's a broadcast
            val isForMe = message.destinationId == myDeviceId
            val isBroadcast = message.destinationId == NetworkMessage.BROADCAST_DESTINATION

            if (isForMe || isBroadcast) {
                val finalContent = if (message.messageType == MessageType.CHAT.name || message.messageType == MessageType.VOICE_MEMO.name) {
                    MeshCrypto.decryptDirectMessage(message.content, message.senderId, myDeviceId)
                } else {
                    message.content
                }
                val deliveredMessage = message.copy(content = finalContent)
                repository.saveMessage(deliveredMessage, DeliveryStatus.DELIVERED, isIncoming = true)
                _liveDeliveredMessages.emit(deliveredMessage)

                // Trigger alerts using decrypted deliveredMessage
                if (deliveredMessage.messageType == MessageType.EMERGENCY_SOS.name) {
                    notificationManager.showEmergencyAlert(deliveredMessage)
                } else if (deliveredMessage.messageType == MessageType.CHAT.name || deliveredMessage.messageType == MessageType.VOICE_MEMO.name) {
                    notificationManager.showNormalMessageNotification(deliveredMessage)
                }

                // If message was specifically for me (unicast), send Delivery Acknowledgement back!
                if (isForMe && message.messageType != MessageType.DELIVERY_ACK.name) {
                    sendDeliveryAcknowledgement(message)
                }

                // If it's a broadcast, continue relaying to others if TTL allows
                if (!isBroadcast) {
                    return@launch
                }
            }

            // 5. Multi-Hop Intermediate Forwarding
            if (message.ttl <= 1) {
                Log.d(TAG, "Message ${message.messageId} reached TTL=0. Forwarding stopped.")
                repository.recordForwarding(
                    message.messageId,
                    message.senderId,
                    message.destinationId,
                    message.lastForwardedBy,
                    "DROPPED_TTL_EXPIRED",
                    message.hopCount,
                    "TTL_EXPIRED"
                )
                return@launch
            }

            // Decrement TTL and increment Hop Count
            val forwardedMessage = message.copy(
                ttl = message.ttl - 1,
                hopCount = message.hopCount + 1,
                lastForwardedBy = myDeviceId,
                routeHistory = message.routeHistory + myDeviceId
            )

            relayMessage(forwardedMessage)
        }
    }

    private suspend fun relayMessage(message: NetworkMessage) {
        val connectedPeers = transportManager.connectedPeers.value
        if (connectedPeers.isEmpty()) {
            Log.d(TAG, "No peers available to relay ${message.messageId}. Storing.")
            repository.saveMessage(message, DeliveryStatus.PENDING_STORE_FORWARD, isIncoming = true)
            return
        }

        // Direct destination check (always deliver directly even if destination battery is low)
        val directPeer = connectedPeers.values.find { it.deviceId == message.destinationId }
        if (directPeer != null) {
            transportManager.sendMessageToPeer(directPeer.endpointId, message) { success ->
                scope.launch {
                    repository.recordForwarding(
                        message.messageId,
                        message.senderId,
                        message.destinationId,
                        myDeviceId,
                        directPeer.deviceId,
                        message.hopCount,
                        if (success) "SUCCESS" else "FAILED"
                    )
                }
            }
            return
        }

        // Battery-Aware Routing table check
        val route = routingTable[message.destinationId]
        if (route != null && connectedPeers.containsKey(route.nextHopEndpointId)) {
            val nextHopLowBat = isLowBatteryProtected(route.nextHopDeviceId)
            val hasHealthyAlternate = connectedPeers.values.any { peer ->
                peer.deviceId != message.lastForwardedBy &&
                    !message.routeHistory.contains(peer.deviceId) &&
                    !isLowBatteryProtected(peer.deviceId)
            }
            if (!nextHopLowBat || !hasHealthyAlternate) {
                transportManager.sendMessageToPeer(route.nextHopEndpointId, message) { success ->
                    scope.launch {
                        repository.recordForwarding(
                            message.messageId,
                            message.senderId,
                            message.destinationId,
                            myDeviceId,
                            route.nextHopDeviceId,
                            message.hopCount,
                            if (success) "SUCCESS" else "FAILED"
                        )
                    }
                }
                return
            } else {
                Log.d(TAG, "Battery-Aware Routing: bypassing low-battery relay ${route.nextHopDeviceId} (<15%)")
            }
        }

        // Battery-Aware Ad-hoc relay: forward to eligible peers EXCEPT sender and visited nodes
        val eligiblePeers = connectedPeers.values.filter { peer ->
            peer.deviceId != message.lastForwardedBy &&
                !message.routeHistory.contains(peer.deviceId)
        }

        if (eligiblePeers.isEmpty()) return

        val healthyRelays = eligiblePeers.filter { !isLowBatteryProtected(it.deviceId) }
        val selectedRelays = if (healthyRelays.isNotEmpty()) {
            // Protect <15% battery devices from intermediate relay exhaustion
            healthyRelays.sortedByDescending { getKnownPeerBattery(it.deviceId) }
        } else if (message.messageType == MessageType.EMERGENCY_SOS.name) {
            // In life-safety SOS with zero healthy alternatives, still forward
            eligiblePeers
        } else {
            // Non-critical traffic avoids draining <15% relays if no healthy bridge is available; store & forward instead
            repository.saveMessage(message, DeliveryStatus.PENDING_STORE_FORWARD, isIncoming = true)
            Log.d(TAG, "Protected low-battery peers from relay drain; queued ${message.messageId}")
            return
        }

        for (peer in selectedRelays) {
            transportManager.sendMessageToPeer(peer.endpointId, message) { success ->
                scope.launch {
                    repository.recordForwarding(
                        message.messageId,
                        message.senderId,
                        message.destinationId,
                        myDeviceId,
                        peer.deviceId,
                        message.hopCount,
                        if (success) "RELAYED" else "FAILED"
                    )
                }
            }
        }
    }

    private suspend fun sendDeliveryAcknowledgement(originalMessage: NetworkMessage) {
        val ackMessage = NetworkMessage(
            messageId = UUID.randomUUID().toString(),
            senderId = myDeviceId,
            senderName = myDisplayName,
            destinationId = originalMessage.senderId,
            messageType = MessageType.DELIVERY_ACK.name,
            content = "ACK",
            timestamp = System.currentTimeMillis(),
            ttl = NetworkMessage.DEFAULT_TTL,
            hopCount = 0,
            lastForwardedBy = myDeviceId,
            routeHistory = listOf(myDeviceId),
            ackForMessageId = originalMessage.messageId,
            senderBattery = deviceMonitor.batteryPercentage
        )

        Log.d(TAG, "Sending delivery ACK for message ${originalMessage.messageId} to ${originalMessage.senderId}")
        markMessageSeen(ackMessage.messageId)
        relayMessage(ackMessage)
    }

    private suspend fun handleDeliveryAck(ackMessage: NetworkMessage) {
        val targetMessageId = ackMessage.ackForMessageId ?: return
        Log.d(TAG, "Received ACK for message $targetMessageId from ${ackMessage.senderName}")
        repository.updateMessageStatus(targetMessageId, DeliveryStatus.DELIVERED)

        if (ackMessage.destinationId != myDeviceId && ackMessage.ttl > 1) {
            val forwardedAck = ackMessage.copy(
                ttl = ackMessage.ttl - 1,
                hopCount = ackMessage.hopCount + 1,
                lastForwardedBy = myDeviceId,
                routeHistory = ackMessage.routeHistory + myDeviceId
            )
            relayMessage(forwardedAck)
        }
    }

    private fun handleRouteAnnounce(message: NetworkMessage) {
        val senderPeer = transportManager.connectedPeers.value.values.find {
            it.deviceId == message.senderId || it.deviceId == message.lastForwardedBy || it.endpointId == message.lastForwardedBy
        } ?: return

        val senderBattery = if (message.senderBattery > 0) message.senderBattery else getKnownPeerBattery(senderPeer.deviceId)

        // Parse advertised routes e.g. "NODE-123:1:85,NODE-456:2:42" or legacy "NODE-123:1"
        val pairs = message.content.split(",")
        pairs.forEach { pair ->
            val parts = pair.split(":")
            if (parts.size >= 2) {
                val destId = parts[0]
                val hops = parts[1].toIntOrNull() ?: 1
                val remoteBat = parts.getOrNull(2)?.toIntOrNull() ?: senderBattery
                val effectivePathBattery = when {
                    senderBattery > 0 && remoteBat > 0 -> minOf(senderBattery, remoteBat)
                    senderBattery > 0 -> senderBattery
                    else -> remoteBat
                }

                if (destId != myDeviceId) {
                    val existing = routingTable[destId]
                    val newHops = hops + 1
                    val newScore = computeRouteScore(newHops, effectivePathBattery)
                    val oldScore = existing?.let { computeRouteScore(it.hopDistance, it.nextHopBattery) } ?: Int.MAX_VALUE

                    if (existing == null || newScore < oldScore) {
                        routingTable[destId] = RouteEntry(
                            destinationId = destId,
                            nextHopEndpointId = senderPeer.endpointId,
                            nextHopDeviceId = senderPeer.deviceId,
                            hopDistance = newHops,
                            nextHopBattery = effectivePathBattery
                        )
                    }
                }
            }
        }
        updateNetworkTopology()
    }

    private fun handleBatteryInfo(message: NetworkMessage) {
        val battery = message.content.toIntOrNull() ?: return
        peerBatteryMap[message.senderId] = battery
        _peerBatteries.value = peerBatteryMap.toMap()

        // Refresh route entry battery score if we route through this peer
        routingTable.values.filter { it.nextHopDeviceId == message.senderId }.forEach { entry ->
            routingTable[entry.destinationId] = entry.copy(nextHopBattery = battery)
        }

        scope.launch {
            repository.updatePeerBattery(message.senderId, battery)
        }
    }

    private fun broadcastRouteAnnounce() {
        val directNeighbors = transportManager.connectedPeers.value.values.map {
            val bat = getKnownPeerBattery(it.deviceId)
            "${it.deviceId}:1:$bat"
        }
        val announceContent = directNeighbors.joinToString(",")
        if (announceContent.isBlank()) return

        val msg = NetworkMessage(
            messageId = UUID.randomUUID().toString(),
            senderId = myDeviceId,
            senderName = myDisplayName,
            destinationId = NetworkMessage.BROADCAST_DESTINATION,
            messageType = MessageType.ROUTING_ANNOUNCE.name,
            content = announceContent,
            ttl = 1,
            lastForwardedBy = myDeviceId,
            senderBattery = deviceMonitor.batteryPercentage
        )
        transportManager.broadcastMessage(msg)
    }

    fun broadcastBatteryStatus() {
        val currentBattery = deviceMonitor.batteryPercentage
        val msg = NetworkMessage(
            messageId = UUID.randomUUID().toString(),
            senderId = myDeviceId,
            senderName = myDisplayName,
            destinationId = NetworkMessage.BROADCAST_DESTINATION,
            messageType = MessageType.BATTERY_INFO.name,
            content = currentBattery.toString(),
            ttl = 1,
            lastForwardedBy = myDeviceId,
            senderBattery = currentBattery
        )
        transportManager.broadcastMessage(msg)
    }

    fun broadcastLocationBeacon() {
        val loc = offlineLocationProvider.locationState.value
        if (!loc.hasFix || loc.latitude == null || loc.longitude == null) return

        val msg = NetworkMessage(
            messageId = UUID.randomUUID().toString(),
            senderId = myDeviceId,
            senderName = myDisplayName,
            destinationId = NetworkMessage.BROADCAST_DESTINATION,
            messageType = MessageType.LOCATION_BEACON.name,
            content = loc.formatCoordinates(),
            ttl = 2,
            lastForwardedBy = myDeviceId,
            routeHistory = listOf(myDeviceId),
            latitude = loc.latitude,
            longitude = loc.longitude,
            altitude = loc.altitudeMeters,
            senderBattery = deviceMonitor.batteryPercentage
        )
        transportManager.broadcastMessage(msg)
    }

    /**
     * Store and Forward: triggered on reconnection
     */
    fun triggerStoreAndForward() {
        scope.launch(Dispatchers.IO) {
            val pending = repository.getPendingStoreAndForwardMessages()
            if (pending.isEmpty()) return@launch

            Log.d(TAG, "Store-and-Forward processing ${pending.size} pending messages")
            for (entity in pending) {
                val isPrivate = (entity.messageType == MessageType.CHAT.name || entity.messageType == MessageType.VOICE_MEMO.name) &&
                    entity.destinationId != NetworkMessage.BROADCAST_DESTINATION &&
                    !entity.content.startsWith("ENC:")

                val wireContent = if (isPrivate && entity.senderId == myDeviceId) {
                    MeshCrypto.encryptDirectMessage(entity.content, entity.senderId, entity.destinationId)
                } else {
                    entity.content
                }

                val msg = NetworkMessage(
                    messageId = entity.messageId,
                    senderId = entity.senderId,
                    senderName = entity.senderName,
                    destinationId = entity.destinationId,
                    messageType = entity.messageType,
                    emergencyCategory = entity.emergencyCategory,
                    content = wireContent,
                    timestamp = entity.timestamp,
                    ttl = entity.ttl,
                    hopCount = entity.hopCount,
                    lastForwardedBy = myDeviceId,
                    routeHistory = listOf(myDeviceId),
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    altitude = entity.altitude,
                    senderBattery = deviceMonitor.batteryPercentage
                )
                relayMessage(msg)
                repository.updateMessageStatus(entity.messageId, DeliveryStatus.SENT)
            }
        }
    }

    private fun learnRouteFromMessage(message: NetworkMessage) {
        val path = message.routeHistory
        if (path.isNotEmpty()) {
            val originalSender = message.senderId
            val hops = message.hopCount
            val nextHop = message.lastForwardedBy
            val peer = transportManager.connectedPeers.value.values.find { it.endpointId == nextHop || it.deviceId == nextHop }

            if (peer != null && originalSender != myDeviceId) {
                val nextBat = getKnownPeerBattery(peer.deviceId)
                val existing = routingTable[originalSender]
                val newScore = computeRouteScore(hops, nextBat)
                val oldScore = existing?.let { computeRouteScore(it.hopDistance, it.nextHopBattery) } ?: Int.MAX_VALUE
                if (existing == null || newScore < oldScore) {
                    routingTable[originalSender] = RouteEntry(
                        destinationId = originalSender,
                        nextHopEndpointId = peer.endpointId,
                        nextHopDeviceId = peer.deviceId,
                        hopDistance = hops,
                        nextHopBattery = nextBat
                    )
                }
            }
        }
        updateNetworkTopology()
    }

    private fun updateNetworkTopology() {
        val edges = mutableSetOf<Pair<String, String>>()
        val connected = transportManager.connectedPeers.value
        connected.values.forEach { peer ->
            edges.add(myDeviceId to peer.deviceId)
        }
        routingTable.values.forEach { entry ->
            if (entry.hopDistance > 1) {
                edges.add(entry.nextHopDeviceId to entry.destinationId)
            }
        }
        _networkEdges.value = edges
    }

    private fun isMessageDuplicate(messageId: String): Boolean {
        return seenMessageIds.containsKey(messageId)
    }

    private fun markMessageSeen(messageId: String) {
        if (seenMessageIds.size > SEEN_CACHE_MAX_SIZE) {
            seenMessageIds.clear()
        }
        seenMessageIds[messageId] = System.currentTimeMillis()
    }

    fun getKnownRoutes(): List<RouteEntry> = routingTable.values.toList()

    fun updateDisplayName(newDisplayName: String) {
        myDisplayName = newDisplayName
    }
}
