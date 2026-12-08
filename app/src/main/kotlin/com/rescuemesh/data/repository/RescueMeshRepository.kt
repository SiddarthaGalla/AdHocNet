package com.rescuemesh.data.repository

import android.content.Context
import com.rescuemesh.data.database.ConnectionHistoryEntity
import com.rescuemesh.data.database.ForwardingHistoryEntity
import com.rescuemesh.data.database.MessageEntity
import com.rescuemesh.data.database.NetworkMetricEntity
import com.rescuemesh.data.database.PeerDeviceEntity
import com.rescuemesh.data.database.RescueMeshDatabase
import com.rescuemesh.domain.models.DeliveryStatus
import com.rescuemesh.domain.models.NetworkMessage
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.domain.models.PeerConnectionState
import com.rescuemesh.domain.models.TransportType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RescueMeshRepository(context: Context) {
    private val database = RescueMeshDatabase.getInstance(context)
    private val messageDao = database.messageDao()
    private val peerDeviceDao = database.peerDeviceDao()
    private val forwardingDao = database.forwardingHistoryDao()
    private val connectionDao = database.connectionHistoryDao()
    private val metricDao = database.networkMetricDao()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    // Reactive StateFlows for UI
    private val _messagesFlow = MutableStateFlow<List<MessageEntity>>(emptyList())
    val messagesFlow: StateFlow<List<MessageEntity>> = _messagesFlow.asStateFlow()

    private val _emergencyMessagesFlow = MutableStateFlow<List<MessageEntity>>(emptyList())
    val emergencyMessagesFlow: StateFlow<List<MessageEntity>> = _emergencyMessagesFlow.asStateFlow()

    private val _peersFlow = MutableStateFlow<List<PeerDeviceEntity>>(emptyList())
    val peersFlow: StateFlow<List<PeerDeviceEntity>> = _peersFlow.asStateFlow()

    private val _forwardingRecordsFlow = MutableStateFlow<List<ForwardingHistoryEntity>>(emptyList())
    val forwardingRecordsFlow: StateFlow<List<ForwardingHistoryEntity>> = _forwardingRecordsFlow.asStateFlow()

    private val _connectionHistoryFlow = MutableStateFlow<List<ConnectionHistoryEntity>>(emptyList())
    val connectionHistoryFlow: StateFlow<List<ConnectionHistoryEntity>> = _connectionHistoryFlow.asStateFlow()

    suspend fun refreshAll() = withContext(Dispatchers.IO) {
        _messagesFlow.value = messageDao.allMessages
        _emergencyMessagesFlow.value = messageDao.emergencyMessages
        _peersFlow.value = peerDeviceDao.allPeers
        _forwardingRecordsFlow.value = forwardingDao.allRecords
        _connectionHistoryFlow.value = connectionDao.allEvents
    }

    suspend fun saveMessage(message: NetworkMessage, status: DeliveryStatus, isIncoming: Boolean) = withContext(Dispatchers.IO) {
        val entity = MessageEntity(
            message.messageId,
            message.senderId,
            message.senderName,
            message.destinationId,
            message.messageType,
            message.emergencyCategory,
            message.content,
            message.timestamp,
            message.ttl,
            message.hopCount,
            message.lastForwardedBy,
            json.encodeToString(message.routeHistory),
            status.name,
            isIncoming,
            message.latitude,
            message.longitude,
            message.altitude
        )
        messageDao.insertMessage(entity)
        refreshAll()
    }

    suspend fun updateMessageStatus(messageId: String, status: DeliveryStatus) = withContext(Dispatchers.IO) {
        messageDao.updateDeliveryStatus(messageId, status.name)
        refreshAll()
    }

    suspend fun getMessageById(messageId: String): MessageEntity? = withContext(Dispatchers.IO) {
        messageDao.getMessageById(messageId)
    }

    suspend fun getPendingStoreAndForwardMessages(): List<MessageEntity> = withContext(Dispatchers.IO) {
        messageDao.pendingMessages
    }

    suspend fun getConversation(myId: String, peerId: String): List<MessageEntity> = withContext(Dispatchers.IO) {
        messageDao.getChatConversation(myId, peerId)
    }

    suspend fun recordPeer(peer: PeerDevice) = withContext(Dispatchers.IO) {
        val existing = peerDeviceDao.getPeerById(peer.deviceId)
        val entity = PeerDeviceEntity(
            peer.deviceId,
            peer.endpointId,
            peer.displayName,
            peer.nickname,
            if (peer.batteryPercent >= 0) peer.batteryPercent else (existing?.batteryPercent ?: -1),
            peer.connectionState.name,
            peer.transportType.name,
            peer.hopDistance,
            peer.lastSeenTimestamp,
            peer.latitude ?: existing?.latitude,
            peer.longitude ?: existing?.longitude,
            peer.altitude ?: existing?.altitude
        )
        peerDeviceDao.insertOrUpdatePeer(entity)
        refreshAll()
    }

    suspend fun updatePeerConnectionState(deviceId: String, state: PeerConnectionState) = withContext(Dispatchers.IO) {
        peerDeviceDao.updateConnectionState(deviceId, state.name)
        refreshAll()
    }

    suspend fun updatePeerBattery(deviceId: String, batteryPercent: Int) = withContext(Dispatchers.IO) {
        peerDeviceDao.updateBattery(deviceId, batteryPercent)
        refreshAll()
    }

    suspend fun updatePeerLocation(deviceId: String, latitude: Double?, longitude: Double?, altitude: Double?) = withContext(Dispatchers.IO) {
        if (latitude != null && longitude != null) {
            peerDeviceDao.updateLocation(deviceId, latitude, longitude, altitude, System.currentTimeMillis())
            refreshAll()
        }
    }

    suspend fun getConnectedPeers(): List<PeerDeviceEntity> = withContext(Dispatchers.IO) {
        peerDeviceDao.connectedPeers
    }

    suspend fun recordForwarding(
        messageId: String,
        senderId: String,
        destinationId: String,
        forwardedFrom: String,
        forwardedTo: String,
        hopCount: Int,
        status: String
    ) = withContext(Dispatchers.IO) {
        val record = ForwardingHistoryEntity(
            messageId,
            senderId,
            destinationId,
            forwardedFrom,
            forwardedTo,
            hopCount,
            System.currentTimeMillis(),
            status
        )
        forwardingDao.insertRecord(record)
        refreshAll()
    }

    suspend fun recordConnectionEvent(
        peerId: String,
        peerName: String,
        transport: TransportType,
        eventType: String
    ) = withContext(Dispatchers.IO) {
        val event = ConnectionHistoryEntity(
            peerId,
            peerName,
            transport.name,
            eventType,
            System.currentTimeMillis()
        )
        connectionDao.insertEvent(event)
        refreshAll()
    }

    suspend fun recordMetricSnapshot(metric: NetworkMetricEntity) = withContext(Dispatchers.IO) {
        metricDao.insertMetric(metric)
    }

    suspend fun getRecentMetrics(): List<NetworkMetricEntity> = withContext(Dispatchers.IO) {
        metricDao.recentMetrics
    }

    suspend fun getAnalyticsSummary(): Map<String, Any> = withContext(Dispatchers.IO) {
        val totalDiscovered = peerDeviceDao.totalDiscoveredCount
        val activeConnected = peerDeviceDao.connectedCount
        val totalMessages = messageDao.totalMessageCount
        val sentByMe = messageDao.sentByMeCount
        val delivered = messageDao.deliveredCount
        val failed = messageDao.failedCount
        val totalForwarded = forwardingDao.totalForwardingCount
        val pendingCount = messageDao.pendingMessages.size

        val deliveryRate = if (sentByMe > 0) {
            (delivered.toFloat() / sentByMe.toFloat()) * 100f
        } else if (totalMessages > 0) {
            (delivered.toFloat() / totalMessages.toFloat()) * 100f
        } else {
            100f
        }

        val allDeliveredMessages = messageDao.allMessages.filter { it.deliveryStatus == DeliveryStatus.DELIVERED.name }
        val avgHops = if (allDeliveredMessages.isNotEmpty()) {
            allDeliveredMessages.map { it.hopCount }.average().toFloat()
        } else {
            1.0f
        }
        val maxHops = allDeliveredMessages.maxOfOrNull { it.hopCount } ?: 1

        mapOf(
            "totalDiscovered" to totalDiscovered,
            "activeConnected" to activeConnected,
            "totalMessages" to totalMessages,
            "sentByMe" to sentByMe,
            "delivered" to delivered,
            "failed" to failed,
            "totalForwarded" to totalForwarded,
            "pendingCount" to pendingCount,
            "deliveryRate" to deliveryRate,
            "avgHops" to avgHops,
            "maxHops" to maxHops
        )
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        messageDao.clearAllMessages()
        forwardingDao.clearAll()
        connectionDao.clearAll()
        refreshAll()
    }
}
