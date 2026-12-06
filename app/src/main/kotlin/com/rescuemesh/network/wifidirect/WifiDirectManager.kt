package com.rescuemesh.network.wifidirect

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.NetworkInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pDeviceList
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.util.Log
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
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

class WifiDirectManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "WifiDirectMesh"
        const val SOCKET_PORT = 8988
    }

    private val p2pManager: WifiP2pManager? =
        context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var channel: WifiP2pManager.Channel? = null

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val _isWifiP2pEnabled = MutableStateFlow(false)
    val isWifiP2pEnabled: StateFlow<Boolean> = _isWifiP2pEnabled.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _discoveredPeers = MutableStateFlow<Map<String, PeerDevice>>(emptyMap())
    val discoveredPeers: StateFlow<Map<String, PeerDevice>> = _discoveredPeers.asStateFlow()

    private val _connectedPeers = MutableStateFlow<Map<String, PeerDevice>>(emptyMap())
    val connectedPeers: StateFlow<Map<String, PeerDevice>> = _connectedPeers.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<NetworkMessage>(extraBufferCapacity = 64)
    val incomingMessages: SharedFlow<NetworkMessage> = _incomingMessages.asSharedFlow()

    private val _connectionEvents = MutableSharedFlow<Pair<PeerDevice, String>>(extraBufferCapacity = 32)
    val connectionEvents: SharedFlow<Pair<PeerDevice, String>> = _connectionEvents.asSharedFlow()

    // Active sockets mapped to remote IP
    private val activeSockets = ConcurrentHashMap<String, Socket>()
    private var serverSocket: ServerSocket? = null
    private var isServerRunning = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                    _isWifiP2pEnabled.value = (state == WifiP2pManager.WIFI_P2P_STATE_ENABLED)
                }
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    requestPeers()
                }
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    val networkInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(WifiP2pManager.EXTRA_NETWORK_INFO, NetworkInfo::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(WifiP2pManager.EXTRA_NETWORK_INFO)
                    }

                    if (networkInfo?.isConnected == true) {
                        p2pManager?.requestConnectionInfo(channel) { info ->
                            onP2pConnected(info)
                        }
                    } else {
                        onP2pDisconnected()
                    }
                }
            }
        }
    }

    init {
        p2pManager?.let {
            channel = it.initialize(context, context.mainLooper, null)
        }
    }

    fun start() {
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
        }
        context.registerReceiver(receiver, filter)
        startServer()
    }

    fun stop() {
        runCatching { context.unregisterReceiver(receiver) }
        stopServer()
        stopDiscovery()
    }

    fun startDiscovery() {
        val ch = channel ?: return
        p2pManager?.discoverPeers(ch, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                Log.d(TAG, "Wi-Fi Direct peer discovery started")
                _isDiscovering.value = true
            }

            override fun onFailure(reasonCode: Int) {
                Log.e(TAG, "Wi-Fi Direct discovery failed with code: $reasonCode")
                _isDiscovering.value = false
            }
        })
    }

    fun stopDiscovery() {
        val ch = channel ?: return
        p2pManager?.stopPeerDiscovery(ch, null)
        _isDiscovering.value = false
    }

    private fun requestPeers() {
        val ch = channel ?: return
        p2pManager?.requestPeers(ch) { peers: WifiP2pDeviceList? ->
            val peerMap = mutableMapOf<String, PeerDevice>()
            peers?.deviceList?.forEach { device: WifiP2pDevice ->
                val p = PeerDevice(
                    deviceId = device.deviceAddress,
                    endpointId = device.deviceAddress,
                    displayName = device.deviceName.ifBlank { "Wi-Fi Peer" },
                    nickname = device.deviceName.take(8).ifBlank { "P2P" },
                    connectionState = when (device.status) {
                        WifiP2pDevice.CONNECTED -> PeerConnectionState.CONNECTED
                        WifiP2pDevice.INVITED -> PeerConnectionState.CONNECTING
                        else -> PeerConnectionState.DISCOVERED
                    },
                    transportType = TransportType.WIFI_DIRECT,
                    rssiOrSignal = "Wi-Fi P2P"
                )
                peerMap[device.deviceAddress] = p
            }
            _discoveredPeers.value = peerMap
        }
    }

    fun connectToPeer(deviceAddress: String) {
        val ch = channel ?: return
        val config = WifiP2pConfig().apply {
            this.deviceAddress = deviceAddress
        }
        p2pManager?.connect(ch, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                Log.d(TAG, "Connecting to Wi-Fi Direct peer $deviceAddress")
            }

            override fun onFailure(reason: Int) {
                Log.e(TAG, "Failed connecting to peer $deviceAddress, reason: $reason")
            }
        })
    }

    fun disconnect() {
        val ch = channel ?: return
        p2pManager?.removeGroup(ch, null)
        onP2pDisconnected()
    }

    private fun onP2pConnected(info: WifiP2pInfo) {
        Log.d(TAG, "Wi-Fi Direct connected. GroupFormed: ${info.groupFormed}, IsGroupOwner: ${info.isGroupOwner}")
        if (info.groupFormed) {
            val ownerAddress = info.groupOwnerAddress?.hostAddress ?: return
            if (!info.isGroupOwner) {
                // Client connects to group owner
                connectSocketToHost(ownerAddress)
            }
        }
    }

    private fun onP2pDisconnected() {
        Log.d(TAG, "Wi-Fi Direct disconnected")
        val currentConnected = _connectedPeers.value
        _connectedPeers.value = emptyMap()
        currentConnected.values.forEach { peer ->
            scope.launch {
                _connectionEvents.emit(peer.copy(connectionState = PeerConnectionState.DISCONNECTED) to "DISCONNECTED")
            }
        }
        activeSockets.values.forEach { runCatching { it.close() } }
        activeSockets.clear()
    }

    private fun startServer() {
        if (isServerRunning) return
        isServerRunning = true
        scope.launch(Dispatchers.IO) {
            try {
                serverSocket = ServerSocket(SOCKET_PORT)
                Log.d(TAG, "Wi-Fi Direct Server socket listening on port $SOCKET_PORT")
                while (isServerRunning) {
                    val socket = serverSocket?.accept() ?: break
                    val clientIp = socket.inetAddress.hostAddress ?: "unknown"
                    activeSockets[clientIp] = socket
                    handleClientSocket(socket, clientIp)
                }
            } catch (e: Exception) {
                if (isServerRunning) {
                    Log.e(TAG, "Server socket error", e)
                }
            }
        }
    }

    private fun stopServer() {
        isServerRunning = false
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun connectSocketToHost(hostAddress: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(hostAddress, SOCKET_PORT), 5000)
                activeSockets[hostAddress] = socket
                handleClientSocket(socket, hostAddress)
            } catch (e: Exception) {
                Log.e(TAG, "Error connecting socket to $hostAddress", e)
            }
        }
    }

    private fun handleClientSocket(socket: Socket, hostKey: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                while (socket.isConnected && !socket.isClosed) {
                    val line = reader.readLine() ?: break
                    try {
                        val message = json.decodeFromString<NetworkMessage>(line)
                        _incomingMessages.emit(message)

                        // Update or add connected peer
                        val peer = PeerDevice(
                            deviceId = message.senderId,
                            endpointId = hostKey,
                            displayName = message.senderName,
                            nickname = message.senderName.take(8),
                            connectionState = PeerConnectionState.CONNECTED,
                            transportType = TransportType.WIFI_DIRECT
                        )
                        val map = _connectedPeers.value.toMutableMap()
                        map[hostKey] = peer
                        _connectedPeers.value = map

                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing incoming Wi-Fi Direct line", e)
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "Socket closed for $hostKey")
            } finally {
                activeSockets.remove(hostKey)
                runCatching { socket.close() }
            }
        }
    }

    suspend fun sendMessage(message: NetworkMessage): Boolean = withContext(Dispatchers.IO) {
        val line = json.encodeToString(message)
        var anySent = false
        activeSockets.forEach { (_, socket) ->
            try {
                if (socket.isConnected && !socket.isClosed) {
                    val writer = PrintWriter(socket.getOutputStream(), true)
                    writer.println(line)
                    anySent = true
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error sending line via Wi-Fi socket", e)
            }
        }
        anySent
    }
}
