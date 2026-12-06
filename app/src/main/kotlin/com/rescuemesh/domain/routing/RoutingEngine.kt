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
    val timestamp: Long = System.currentTimeMillis()
)

class RoutingEngine(
    private val myDeviceId: String,
    private var myDisplayName: String,
    private val transportManager: TransportManager,
    private val repository: RescueMeshRepository,
    private val notificationManager: EmergencyNotificationManager,
    private val deviceMonitor: DeviceMonitor,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "RoutingEngine"
        private const val SEEN_CACHE_MAX_SIZE = 1500
    }

    // Routing table: destinationId -> RouteEntry
    private val routingTable = ConcurrentHashMap<String, RouteEntry>()

    // Duplicate prevention cache: messageId -> firstSeenTimestamp
    private val seenMessageIds = ConcurrentHashMap<String, Long>()

    // Topology links for visualization: Pair(nodeA, nodeB)
    private val _networkEdges = MutableStateFlow<Set<Pair<String, String>>>(emptySet())
    val networkEdges: StateFlow<Set<Pair<String, String>>> = _networkEdges.asStateFlow()

    // Live messages delivered for UI feedback
    private val _liveDeliveredMessages = MutableSharedFlow<NetworkMessage>(extraBufferCapacity = 32)
    val liveDeliveredMessages: SharedFlow<NetworkMessage> = _liveDeliveredMessages.asSharedFlow()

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
    }

    private fun handleConnectionEvent(peer: PeerDevice, event: String) {
        when (event) {
            "CONNECTED" -> {
                // Add direct route
                routingTable[peer.deviceId] = RouteEntry(
                    destinationId = peer.deviceId,
                    nextHopEndpointId = peer.endpointId,
                    nextHopDeviceId = peer.deviceId,
                    hopDistance = 1
                )
                updateNetworkTopology()

                // Save to Room DB for persistence & analytics
                scope.launch {
                    repository.recordPeer(peer)
                    repository.recordConnectionEvent(
                        peer.deviceId,
                        peer.displayName,
                        peer.transportType,
                        "CONNECTED"
                    )
                }

                // Announce our presence and known routes to the new peer
                broadcastRouteAnnounce()

                // Share our battery status with the new peer
                broadcastBatteryStatus()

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

                // Update Room DB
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
        val contentToSend = if (messageType == MessageType.EMERGENCY_SOS || destinationId == NetworkMessage.BROADCAST_DESTINATION) {
            content
        } else {
            com.rescuemesh.utils.MeshCrypto.encryptDirectMessage(content, myDeviceId, destinationId)
        }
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
            routeHistory = listOf(myDeviceId)
        )

        // Mark as seen to avoid echoing back
        markMessageSeen(messageId)

        val connectedPeers = transportManager.connectedPeers.value

        if (destinationId == NetworkMessage.BROADCAST_DESTINATION) {
            // Broadcast alert to all connected peers
            repository.saveMessage(message, DeliveryStatus.SENT, isIncoming = false)
            transportManager.broadcastMessage(message)
            return@withContext message
        }

        // Direct connection check
        val directPeer = connectedPeers.values.find { it.deviceId == destinationId }
        if (directPeer != null) {
            repository.saveMessage(message, DeliveryStatus.SENDING, isIncoming = false)
            transportManager.sendMessageToPeer(directPeer.endpointId, message) { success ->
                scope.launch {
                    val status = if (success) DeliveryStatus.SENT else DeliveryStatus.PENDING_STORE_FORWARD
                    repository.updateMessageStatus(messageId, status)
                }
            }
            return@withContext message
        }

        // Multi-hop routing table lookup
        val route = routingTable[destinationId]
        if (route != null && connectedPeers.containsKey(route.nextHopEndpointId)) {
            repository.saveMessage(message, DeliveryStatus.SENDING, isIncoming = false)
            transportManager.sendMessageToPeer(route.nextHopEndpointId, message) { success ->
                scope.launch {
                    val status = if (success) DeliveryStatus.SENT else DeliveryStatus.PENDING_STORE_FORWARD
                    repository.updateMessageStatus(messageId, status)
                }
            }
            return@withContext message
        }

        // If no direct or known route, but we have connected peers: Ad-hoc controlled flood
        if (connectedPeers.isNotEmpty()) {
            repository.saveMessage(message, DeliveryStatus.SENT, isIncoming = false)
            transportManager.broadcastMessage(message)
        } else {
            // Store and forward: no connected peers currently available
            Log.d(TAG, "No peers available. Storing message $messageId in pending queue")
            repository.saveMessage(message, DeliveryStatus.PENDING_STORE_FORWARD, isIncoming = false)
        }

        return@withContext message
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
                MessageType.DELIVERY_ACK.name -> {
                    handleDeliveryAck(message)
                    return@launch
                }
            }

            // 4. Check if I am the final destination or if it's a broadcast
            val isForMe = message.destinationId == myDeviceId
            val isBroadcast = message.destinationId == NetworkMessage.BROADCAST_DESTINATION

                        if (isForMe || isBroadcast) {
                // Delivered to me!
                val finalContent = if (message.messageType == MessageType.CHAT.name) {
                    com.rescuemesh.utils.MeshCrypto.decryptDirectMessage(message.content, message.senderId, myDeviceId)
                } else {
                    message.content
                }
                val deliveredMessage = message.copy(content = finalContent)
                repository.saveMessage(deliveredMessage, DeliveryStatus.DELIVERED, isIncoming = true)
                _liveDeliveredMessages.emit(deliveredMessage)

                // Trigger alerts
                if (message.messageType == MessageType.EMERGENCY_SOS.name) {
                    notificationManager.showEmergencyAlert(message)
                } else if (message.messageType == MessageType.CHAT.name) {
                    notificationManager.showNormalMessageNotification(message)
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

        // Direct check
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

        // Routing table check
        val route = routingTable[message.destinationId]
        if (route != null && connectedPeers.containsKey(route.nextHopEndpointId)) {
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
        }

        // Ad-hoc relay flood: forward to all connected peers EXCEPT sender and nodes already visited
        val eligiblePeers = connectedPeers.values.filter { peer ->
            peer.deviceId != message.lastForwardedBy &&
            !message.routeHistory.contains(peer.deviceId)
        }

        for (peer in eligiblePeers) {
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
            ackForMessageId = originalMessage.messageId
        )

        Log.d(TAG, "Sending delivery ACK for message ${originalMessage.messageId} to ${originalMessage.senderId}")
        markMessageSeen(ackMessage.messageId)
        relayMessage(ackMessage)
    }

    private suspend fun handleDeliveryAck(ackMessage: NetworkMessage) {
        val targetMessageId = ackMessage.ackForMessageId ?: return
        Log.d(TAG, "Received ACK for message $targetMessageId from ${ackMessage.senderName}")
        repository.updateMessageStatus(targetMessageId, DeliveryStatus.DELIVERED)

        // If I am not the original sender of the message being acknowledged, continue propagating ACK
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

        // Parse advertised routes from content e.g. "NODE-123:1,NODE-456:2"
        val pairs = message.content.split(",")
        pairs.forEach { pair ->
            val parts = pair.split(":")
            if (parts.size == 2) {
                val destId = parts[0]
                val hops = parts[1].toIntOrNull() ?: 1
                if (destId != myDeviceId) {
                    val existing = routingTable[destId]
                    val newHops = hops + 1
                    if (existing == null || newHops < existing.hopDistance) {
                        routingTable[destId] = RouteEntry(
                            destinationId = destId,
                            nextHopEndpointId = senderPeer.endpointId,
                            nextHopDeviceId = senderPeer.deviceId,
                            hopDistance = newHops
                        )
                    }
                }
            }
        }
        updateNetworkTopology()
    }

    private fun handleBatteryInfo(message: NetworkMessage) {
        val battery = message.content.toIntOrNull() ?: return
        scope.launch {
            repository.updatePeerBattery(message.senderId, battery)
        }
    }

    private fun broadcastRouteAnnounce() {
        val directNeighbors = transportManager.connectedPeers.value.values.map { "${it.deviceId}:1" }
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
            lastForwardedBy = myDeviceId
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
            lastForwardedBy = myDeviceId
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
                val msg = NetworkMessage(
                    messageId = entity.messageId,
                    senderId = entity.senderId,
                    senderName = entity.senderName,
                    destinationId = entity.destinationId,
                    messageType = entity.messageType,
                    emergencyCategory = entity.emergencyCategory,
                    content = entity.content,
                    timestamp = entity.timestamp,
                    ttl = entity.ttl,
                    hopCount = entity.hopCount,
                    lastForwardedBy = myDeviceId,
                    routeHistory = listOf(myDeviceId)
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
                val existing = routingTable[originalSender]
                if (existing == null || hops < existing.hopDistance) {
                    routingTable[originalSender] = RouteEntry(
                        destinationId = originalSender,
                        nextHopEndpointId = peer.endpointId,
                        nextHopDeviceId = peer.deviceId,
                        hopDistance = hops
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
