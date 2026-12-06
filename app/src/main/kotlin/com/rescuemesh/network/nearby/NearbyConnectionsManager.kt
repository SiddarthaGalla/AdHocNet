package com.rescuemesh.network.nearby

import android.content.Context
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import com.rescuemesh.domain.models.NetworkMessage
import com.rescuemesh.domain.models.PeerConnectionState
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.domain.models.TransportType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

class NearbyConnectionsManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val client = Nearby.getConnectionsClient(context)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val pendingInitiatedPeers = ConcurrentHashMap<String, PeerDevice>()

    companion object {
        private const val TAG = "NearbyMeshManager"
        const val SERVICE_ID = "com.rescuemesh.mesh"
        val STRATEGY: Strategy = Strategy.P2P_CLUSTER
    }

    private val _isAdvertising = MutableStateFlow(false)
    private var myDeviceId: String = ""
    private var myEndpointName: String = ""
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    // Map of endpointId -> PeerDevice
    private val _connectedPeers = MutableStateFlow<Map<String, PeerDevice>>(emptyMap())
    val connectedPeers: StateFlow<Map<String, PeerDevice>> = _connectedPeers.asStateFlow()

    // Map of endpointId -> PeerDevice for discovered but not yet connected
    private val _discoveredPeers = MutableStateFlow<Map<String, PeerDevice>>(emptyMap())
    val discoveredPeers: StateFlow<Map<String, PeerDevice>> = _discoveredPeers.asStateFlow()

    // Incoming raw network messages shared flow
    private val _incomingMessages = MutableSharedFlow<NetworkMessage>(extraBufferCapacity = 64)
    val incomingMessages: SharedFlow<NetworkMessage> = _incomingMessages.asSharedFlow()

    // Connection events shared flow: (PeerDevice, EventType)
    private val _connectionEvents = MutableSharedFlow<Pair<PeerDevice, String>>(extraBufferCapacity = 32)
    val connectionEvents: SharedFlow<Pair<PeerDevice, String>> = _connectionEvents.asSharedFlow()

    var autoAcceptConnections: Boolean = true

    // Callbacks
    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type == Payload.Type.BYTES) {
                val bytes = payload.asBytes() ?: return
                val jsonString = String(bytes, StandardCharsets.UTF_8)
                try {
                    val message = json.decodeFromString<NetworkMessage>(jsonString)
                    scope.launch {
                        _incomingMessages.emit(message)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error deserializing incoming message from $endpointId", e)
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            // Can monitor byte transfer progress if needed
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            Log.d(TAG, "Connection initiated from: ${connectionInfo.endpointName} ($endpointId)")
            val peer = parsePeerInfo(endpointId, connectionInfo.endpointName)
            pendingInitiatedPeers[endpointId] = peer

            if (autoAcceptConnections) {
                client.acceptConnection(endpointId, payloadCallback)
            }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            when (result.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> {
                    Log.d(TAG, "Connected successfully to $endpointId")
                    val existing = pendingInitiatedPeers.remove(endpointId) ?: _discoveredPeers.value[endpointId]
                    val peer = (existing ?: PeerDevice(
                        deviceId = endpointId,
                        endpointId = endpointId,
                        displayName = "Peer $endpointId",
                        nickname = "Peer",
                        connectionState = PeerConnectionState.CONNECTED
                    )).copy(connectionState = PeerConnectionState.CONNECTED)

                    val newConnected = _connectedPeers.value.toMutableMap()
                    newConnected[endpointId] = peer
                    _connectedPeers.value = newConnected

                    val newDiscovered = _discoveredPeers.value.toMutableMap()
                    newDiscovered.remove(endpointId)
                    _discoveredPeers.value = newDiscovered

                    scope.launch {
                        _connectionEvents.emit(peer to "CONNECTED")
                    }
                }
                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> {
                    pendingInitiatedPeers.remove(endpointId)
                    Log.w(TAG, "Connection rejected by $endpointId")
                }
                else -> {
                    pendingInitiatedPeers.remove(endpointId)
                    Log.e(TAG, "Connection to $endpointId failed with status: ${result.status.statusCode}")
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            Log.d(TAG, "Disconnected from $endpointId")
            val peer = _connectedPeers.value[endpointId]
            if (peer != null) {
                val updatedPeer = peer.copy(connectionState = PeerConnectionState.DISCONNECTED)
                val newConnected = _connectedPeers.value.toMutableMap()
                newConnected.remove(endpointId)
                _connectedPeers.value = newConnected

                scope.launch {
                    _connectionEvents.emit(updatedPeer to "DISCONNECTED")
                }
            }
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
                override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            val peer = parsePeerInfo(endpointId, info.endpointName)

            // Block your own device from ever appearing in discovered/connected peers
            if (peer.deviceId == myDeviceId) {
                return
            }

            val newDiscovered = _discoveredPeers.value.toMutableMap()
            newDiscovered[endpointId] = peer
            _discoveredPeers.value = newDiscovered

            scope.launch {
                _connectionEvents.emit(peer to "DISCOVERED")
            }

            // Auto-connect passes YOUR OWN endpoint name (fixes the self-chat bug!)
            if (autoAcceptConnections && !_connectedPeers.value.containsKey(endpointId)) {
                val localName = if (myEndpointName.isNotBlank()) myEndpointName else "RescueNode|$myDeviceId"
                requestConnection(endpointId, localName)
            }
        }

        override fun onEndpointLost(endpointId: String) {
            Log.d(TAG, "Endpoint lost: $endpointId")
            val newDiscovered = _discoveredPeers.value.toMutableMap()
            newDiscovered.remove(endpointId)
            _discoveredPeers.value = newDiscovered
        }
    }

    fun startAdvertising(localDisplayName: String, localDeviceId: String) {
        this.myDeviceId = localDeviceId
        this.myEndpointName = encodeEndpointName(localDeviceId, localDisplayName)
        val endpointName = this.myEndpointName
        val options = AdvertisingOptions.Builder().setStrategy(STRATEGY).build()

        client.startAdvertising(endpointName, SERVICE_ID, connectionLifecycleCallback, options)
            .addOnSuccessListener {
                Log.d(TAG, "Advertising started as $endpointName")
                _isAdvertising.value = true
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to start advertising", e)
                _isAdvertising.value = false
            }
    }

    fun stopAdvertising() {
        client.stopAdvertising()
        _isAdvertising.value = false
    }

    fun startDiscovery() {
        val options = DiscoveryOptions.Builder().setStrategy(STRATEGY).build()

        client.startDiscovery(SERVICE_ID, endpointDiscoveryCallback, options)
            .addOnSuccessListener {
                Log.d(TAG, "Discovery started")
                _isDiscovering.value = true
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to start discovery", e)
                _isDiscovering.value = false
            }
    }

    fun stopDiscovery() {
        client.stopDiscovery()
        _isDiscovering.value = false
    }

    fun requestConnection(endpointId: String, localEndpointName: String) {
        client.requestConnection(localEndpointName, endpointId, connectionLifecycleCallback)
            .addOnSuccessListener {
                Log.d(TAG, "Requested connection to $endpointId")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to request connection to $endpointId", e)
            }
    }

    fun acceptConnection(endpointId: String) {
        client.acceptConnection(endpointId, payloadCallback)
    }

    fun rejectConnection(endpointId: String) {
        client.rejectConnection(endpointId)
    }

    fun disconnect(endpointId: String) {
        client.disconnectFromEndpoint(endpointId)
        val newConnected = _connectedPeers.value.toMutableMap()
        val removed = newConnected.remove(endpointId)
        _connectedPeers.value = newConnected
        if (removed != null) {
            scope.launch {
                _connectionEvents.emit(removed.copy(connectionState = PeerConnectionState.DISCONNECTED) to "DISCONNECTED")
            }
        }
    }

    fun stopAll() {
        stopAdvertising()
        stopDiscovery()
        client.stopAllEndpoints()
        _connectedPeers.value = emptyMap()
        _discoveredPeers.value = emptyMap()
    }

    /**
     * Send structured NetworkMessage to a specific endpoint
     */
    fun sendMessageToEndpoint(endpointId: String, message: NetworkMessage, onResult: (Boolean) -> Unit) {
        try {
            val jsonBytes = json.encodeToString(message).toByteArray(StandardCharsets.UTF_8)
            val payload = Payload.fromBytes(jsonBytes)
            client.sendPayload(endpointId, payload)
                .addOnSuccessListener {
                    onResult(true)
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Failed to send payload to $endpointId", e)
                    onResult(false)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Error encoding message to $endpointId", e)
            onResult(false)
        }
    }

    /**
     * Broadcast structured NetworkMessage to all connected endpoints
     */
    fun broadcastToAll(message: NetworkMessage, excludeEndpointId: String? = null) {
        val endpoints = _connectedPeers.value.keys.filter { it != excludeEndpointId }
        if (endpoints.isEmpty()) return

        try {
            val jsonBytes = json.encodeToString(message).toByteArray(StandardCharsets.UTF_8)
            val payload = Payload.fromBytes(jsonBytes)
            client.sendPayload(endpoints.toList(), payload)
                .addOnFailureListener { e ->
                    Log.e(TAG, "Failed to broadcast payload to endpoints: $endpoints", e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Error broadcasting message", e)
        }
    }

    private fun encodeEndpointName(deviceId: String, displayName: String): String {
        return "$deviceId|$displayName"
    }

    private fun parsePeerInfo(endpointId: String, endpointName: String): PeerDevice {
        val parts = endpointName.split("|")
        val devId = if (parts.size >= 2) parts[0] else endpointId
        val name = if (parts.size >= 2) parts[1] else endpointName

        return PeerDevice(
            deviceId = devId,
            endpointId = endpointId,
            displayName = name,
            nickname = name.take(8),
            connectionState = PeerConnectionState.DISCOVERED,
            transportType = TransportType.NEARBY_CONNECTIONS
        )
    }
}
