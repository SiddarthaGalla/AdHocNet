package com.rescuemesh.network.transport

import android.content.Context
import com.rescuemesh.domain.models.NetworkMessage
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.domain.models.TransportType
import com.rescuemesh.network.nearby.NearbyConnectionsManager
import com.rescuemesh.network.wifidirect.WifiDirectManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

class TransportManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val nearbyManager: NearbyConnectionsManager,
    private val wifiDirectManager: WifiDirectManager
) {
    private val _selectedTransport = MutableStateFlow(TransportType.NEARBY_CONNECTIONS)
    val selectedTransport: StateFlow<TransportType> = _selectedTransport.asStateFlow()

    // Unified incoming messages flow
    val incomingMessages: Flow<NetworkMessage> =
        merge(nearbyManager.incomingMessages, wifiDirectManager.incomingMessages)

    // Unified connection events flow
    val connectionEvents: Flow<Pair<PeerDevice, String>> =
        merge(nearbyManager.connectionEvents, wifiDirectManager.connectionEvents)

    // Combined active peers
    val connectedPeers: StateFlow<Map<String, PeerDevice>>
        get() = if (_selectedTransport.value == TransportType.NEARBY_CONNECTIONS) {
            nearbyManager.connectedPeers
        } else {
            wifiDirectManager.connectedPeers
        }

    val discoveredPeers: StateFlow<Map<String, PeerDevice>>
        get() = if (_selectedTransport.value == TransportType.NEARBY_CONNECTIONS) {
            nearbyManager.discoveredPeers
        } else {
            wifiDirectManager.discoveredPeers
        }

    fun setSelectedTransport(transport: TransportType) {
        if (_selectedTransport.value != transport) {
            _selectedTransport.value = transport
        }
    }

    fun start(displayName: String, deviceId: String) {
        if (_selectedTransport.value == TransportType.NEARBY_CONNECTIONS) {
            nearbyManager.startAdvertising(displayName, deviceId)
            nearbyManager.startDiscovery()
        } else {
            wifiDirectManager.start()
            wifiDirectManager.startDiscovery()
        }
    }

    fun stop() {
        nearbyManager.stopAll()
        wifiDirectManager.stop()
    }

    fun sendMessageToPeer(peerEndpointOrId: String, message: NetworkMessage, onResult: (Boolean) -> Unit) {
        if (_selectedTransport.value == TransportType.NEARBY_CONNECTIONS) {
            nearbyManager.sendMessageToEndpoint(peerEndpointOrId, message, onResult)
        } else {
            scope.launch {
                val ok = wifiDirectManager.sendMessage(message)
                onResult(ok)
            }
        }
    }

    fun broadcastMessage(message: NetworkMessage, excludeEndpoint: String? = null) {
        if (_selectedTransport.value == TransportType.NEARBY_CONNECTIONS) {
            nearbyManager.broadcastToAll(message, excludeEndpoint)
        } else {
            scope.launch {
                wifiDirectManager.sendMessage(message)
            }
        }
    }
}
