package com.rescuemesh.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rescuemesh.RescueMeshApp
import com.rescuemesh.analytics.NetworkAnalyticsState
import com.rescuemesh.data.database.ConnectionHistoryEntity
import com.rescuemesh.data.database.ForwardingHistoryEntity
import com.rescuemesh.data.database.MessageEntity
import com.rescuemesh.data.database.PeerDeviceEntity
import com.rescuemesh.domain.models.MessageType
import com.rescuemesh.domain.models.NetworkMessage
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.domain.models.TransportType
import com.rescuemesh.domain.models.UserDeviceProfile
import com.rescuemesh.domain.routing.RouteEntry
import com.rescuemesh.utils.BatteryStatus
import com.rescuemesh.utils.OfflineLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RescueMeshViewModel : ViewModel() {
    private val app = RescueMeshApp.instance
    private val identityManager = app.identityManager
    private val repository = app.repository
    private val transportManager = app.transportManager
    private val routingEngine = app.routingEngine
    private val deviceMonitor = app.deviceMonitor
    private val offlineLocationProvider = app.offlineLocationProvider
    private val audioVoiceManager = app.audioVoiceManager
    private val analyticsManager = app.analyticsManager

    // User Profile
    private val _profile = MutableStateFlow(identityManager.getProfile())
    val profile: StateFlow<UserDeviceProfile> = _profile.asStateFlow()

    // Battery, Offline GPS & Live Compass Heading
    val batteryState: StateFlow<BatteryStatus> = deviceMonitor.batteryState
    val locationState: StateFlow<OfflineLocation> = offlineLocationProvider.locationState
    val headingDegrees: StateFlow<Float> = offlineLocationProvider.headingDegrees

    // Connected, Discovered & Persisted Peers
    val connectedPeers: StateFlow<Map<String, PeerDevice>> = transportManager.connectedPeers
    val discoveredPeers: StateFlow<Map<String, PeerDevice>> = transportManager.discoveredPeers
    val knownPeers: StateFlow<List<PeerDeviceEntity>> = repository.peersFlow
    val peerBatteries: StateFlow<Map<String, Int>> = routingEngine.peerBatteries

    // Advertising & Discovery states
    val isAdvertising: StateFlow<Boolean> = app.nearbyManager.isAdvertising
    val isDiscovering: StateFlow<Boolean> = app.nearbyManager.isDiscovering

    // Selected Transport
    val selectedTransport: StateFlow<TransportType> = transportManager.selectedTransport

    // Topology
    val networkEdges: StateFlow<Set<Pair<String, String>>> = routingEngine.networkEdges

    // Messages from DB
    val allMessages: StateFlow<List<MessageEntity>> = repository.messagesFlow
    val emergencyMessages: StateFlow<List<MessageEntity>> = repository.emergencyMessagesFlow
    val forwardingHistory: StateFlow<List<ForwardingHistoryEntity>> = repository.forwardingRecordsFlow
    val connectionHistory: StateFlow<List<ConnectionHistoryEntity>> = repository.connectionHistoryFlow

    // Voice Memo State
    val isRecordingVoice: StateFlow<Boolean> = audioVoiceManager.isRecording
    val recordingSeconds: StateFlow<Int> = audioVoiceManager.recordingSeconds
    val playingVoiceMessageId: StateFlow<String?> = audioVoiceManager.playingMessageId

    // Analytics
    val analyticsState: StateFlow<NetworkAnalyticsState> = analyticsManager.analyticsState

    init {
        viewModelScope.launch {
            repository.refreshAll()
        }
    }

    fun saveProfile(displayName: String, nickname: String) {
        identityManager.saveProfile(displayName, nickname, isSetupCompleted = true)
        val updated = identityManager.getProfile()
        _profile.value = updated
        routingEngine.updateDisplayName(updated.displayName)
        // Start mesh with new identity
        transportManager.start(updated.displayName, updated.deviceId)
    }

    fun updateSettings(defaultTtl: Int, autoAccept: Boolean, transport: TransportType, emergencySound: Boolean) {
        identityManager.updateSettings(defaultTtl, autoAccept, transport, emergencySound)
        _profile.value = identityManager.getProfile()
        app.nearbyManager.autoAcceptConnections = autoAccept
        transportManager.setSelectedTransport(transport)
    }

    fun toggleAdvertising(enable: Boolean) {
        val p = _profile.value
        if (enable) {
            app.nearbyManager.startAdvertising(p.displayName, p.deviceId)
        } else {
            app.nearbyManager.stopAdvertising()
        }
    }

    fun toggleDiscovery(enable: Boolean) {
        if (enable) {
            app.nearbyManager.startDiscovery()
        } else {
            app.nearbyManager.stopDiscovery()
        }
    }

    fun connectToPeer(peer: PeerDevice) {
        val p = _profile.value
        app.nearbyManager.requestConnection(peer.endpointId, "${p.deviceId}|${p.displayName}")
    }

    fun disconnectPeer(endpointId: String) {
        app.nearbyManager.disconnect(endpointId)
    }

    fun selectTransport(transport: TransportType) {
        transportManager.setSelectedTransport(transport)
        val p = _profile.value
        transportManager.start(p.displayName, p.deviceId)
    }

    fun refreshOfflineLocation() {
        offlineLocationProvider.start()
        offlineLocationProvider.refreshLastKnown()
        routingEngine.broadcastLocationBeacon()
    }

    fun startRadarTracking() {
        offlineLocationProvider.start()
        offlineLocationProvider.startCompass()
        routingEngine.broadcastLocationBeacon()
    }

    fun stopRadarTracking() {
        offlineLocationProvider.stopCompass()
    }

    fun sendChatMessage(destinationId: String, content: String) {
        viewModelScope.launch {
            val ttl = _profile.value.defaultTtl
            routingEngine.sendOutgoingMessage(
                destinationId = destinationId,
                content = content,
                messageType = MessageType.CHAT,
                customTtl = ttl
            )
        }
    }

    fun startVoiceRecording(destinationId: String): Boolean {
        return audioVoiceManager.startRecording { maxDurationPayload ->
            if (maxDurationPayload != null) {
                viewModelScope.launch {
                    val ttl = _profile.value.defaultTtl
                    routingEngine.sendOutgoingMessage(
                        destinationId = destinationId,
                        content = maxDurationPayload.encodedMessage,
                        messageType = MessageType.VOICE_MEMO,
                        customTtl = ttl
                    )
                }
            }
        }
    }

    fun stopAndSendVoiceMemo(destinationId: String) {
        val payload = audioVoiceManager.stopRecording() ?: return
        viewModelScope.launch {
            val ttl = _profile.value.defaultTtl
            routingEngine.sendOutgoingMessage(
                destinationId = destinationId,
                content = payload.encodedMessage,
                messageType = MessageType.VOICE_MEMO,
                customTtl = ttl
            )
        }
    }

    fun cancelVoiceRecording() {
        audioVoiceManager.cancelRecording()
    }

    fun togglePlayVoiceMemo(messageId: String, rawContent: String) {
        audioVoiceManager.togglePlayback(messageId, rawContent)
    }

    fun broadcastEmergencySos(category: String, note: String) {
        viewModelScope.launch {
            val ttl = _profile.value.defaultTtl
            routingEngine.sendOutgoingMessage(
                destinationId = NetworkMessage.BROADCAST_DESTINATION,
                content = note,
                messageType = MessageType.EMERGENCY_SOS,
                emergencyCategory = category,
                customTtl = ttl
            )
        }
    }

    fun getKnownRoutes(): List<RouteEntry> = routingEngine.getKnownRoutes()

    fun getUptimeFormatted(): String = analyticsManager.getUptimeFormatted()

    fun clearDatabaseHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}
