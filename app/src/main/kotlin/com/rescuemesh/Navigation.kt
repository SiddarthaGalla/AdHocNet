package com.rescuemesh

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.ui.components.FloatingDockBottomNav
import com.rescuemesh.ui.components.ScreenTab
import com.rescuemesh.ui.main.RescueMeshViewModel
import com.rescuemesh.ui.screens.ConnectionManagementScreen
import com.rescuemesh.ui.screens.DeviceInfoScreen
import com.rescuemesh.ui.screens.DeviceSetupScreen
import com.rescuemesh.ui.screens.EmergencyMessagingScreen
import com.rescuemesh.ui.screens.HomeScreen
import com.rescuemesh.ui.screens.IndividualChatScreen
import com.rescuemesh.ui.screens.MessageHistoryScreen
import com.rescuemesh.ui.screens.MessageRoutingDetailsScreen
import com.rescuemesh.ui.screens.NearbyDevicesScreen
import com.rescuemesh.ui.screens.NetworkAnalyticsScreen
import com.rescuemesh.ui.screens.NetworkTopologyScreen
import com.rescuemesh.ui.screens.SettingsScreen
import com.rescuemesh.ui.screens.SosEmergencyScreen
import com.rescuemesh.ui.screens.SplashScreen
import com.rescuemesh.ui.screens.TacticalRadarScreen
import com.rescuemesh.ui.theme.MeshBackground

sealed class ScreenRoute {
    object Splash : ScreenRoute()
    object Setup : ScreenRoute()
    object Home : ScreenRoute()
    object Nearby : ScreenRoute()
    object Sos : ScreenRoute()
    object Messages : ScreenRoute()
    object Topology : ScreenRoute()
    object TacticalRadar : ScreenRoute()
    object Analytics : ScreenRoute()
    object ConnectionManager : ScreenRoute()
    object MessageHistory : ScreenRoute()
    object DeviceInfo : ScreenRoute()
    object Settings : ScreenRoute()
    data class Chat(val peerId: String) : ScreenRoute()
    data class MessageRouting(val messageId: String) : ScreenRoute()
}

@Composable
fun RescueMeshNavHost(
    viewModel: RescueMeshViewModel = viewModel()
) {
    val profile by viewModel.profile.collectAsState()
    val batteryState by viewModel.batteryState.collectAsState()
    val locationState by viewModel.locationState.collectAsState()
    val headingDegrees by viewModel.headingDegrees.collectAsState()
    val connectedPeersMap by viewModel.connectedPeers.collectAsState()
    val discoveredPeersMap by viewModel.discoveredPeers.collectAsState()
    val knownPeers by viewModel.knownPeers.collectAsState()
    val peerBatteries by viewModel.peerBatteries.collectAsState()
    val isAdvertising by viewModel.isAdvertising.collectAsState()
    val isDiscovering by viewModel.isDiscovering.collectAsState()
    val allMessages by viewModel.allMessages.collectAsState()
    val emergencyMessages by viewModel.emergencyMessages.collectAsState()
    val forwardingHistory by viewModel.forwardingHistory.collectAsState()
    val connectionHistory by viewModel.connectionHistory.collectAsState()
    val networkEdges by viewModel.networkEdges.collectAsState()
    val analyticsState by viewModel.analyticsState.collectAsState()
    val selectedTransport by viewModel.selectedTransport.collectAsState()
    val isRecordingVoice by viewModel.isRecordingVoice.collectAsState()
    val recordingSeconds by viewModel.recordingSeconds.collectAsState()
    val playingVoiceMessageId by viewModel.playingVoiceMessageId.collectAsState()

    val connectedList = connectedPeersMap.values.map { peer ->
        val liveBat = peerBatteries[peer.deviceId] ?: peer.batteryPercent
        val dbPeer = knownPeers.find { it.deviceId == peer.deviceId }
        peer.copy(
            batteryPercent = if (liveBat > 0) liveBat else (dbPeer?.batteryPercent ?: -1),
            latitude = peer.latitude ?: dbPeer?.latitude,
            longitude = peer.longitude ?: dbPeer?.longitude,
            altitude = peer.altitude ?: dbPeer?.altitude
        )
    }
    val discoveredList = discoveredPeersMap.values.toList()

    var backStack by remember { mutableStateOf<List<ScreenRoute>>(listOf(ScreenRoute.Splash)) }
    val currentRoute = backStack.lastOrNull() ?: ScreenRoute.Home

    fun navigateTo(route: ScreenRoute) {
        backStack = backStack + route
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack = backStack.dropLast(1)
        }
    }

    fun replaceTop(route: ScreenRoute) {
        backStack = listOf(route)
    }

    BackHandler(enabled = backStack.size > 1) {
        popBack()
    }

    val isPrimaryTab = currentRoute is ScreenRoute.Home ||
                       currentRoute is ScreenRoute.Nearby ||
                       currentRoute is ScreenRoute.Messages ||
                       currentRoute is ScreenRoute.Topology

    val currentTab = when (currentRoute) {
        ScreenRoute.Home -> ScreenTab.HOME
        ScreenRoute.Nearby -> ScreenTab.NEARBY
        ScreenRoute.Messages -> ScreenTab.MESSAGES
        ScreenRoute.Topology -> ScreenTab.TOPOLOGY_ANALYTICS
        else -> ScreenTab.HOME
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MeshBackground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screenTransition"
            ) { route ->
            when (route) {
                ScreenRoute.Splash -> {
                    SplashScreen(
                        isSetupCompleted = profile.isSetupCompleted,
                        onNavigateNext = { isSetup ->
                            if (isSetup) {
                                replaceTop(ScreenRoute.Home)
                            } else {
                                replaceTop(ScreenRoute.Setup)
                            }
                        }
                    )
                }

                ScreenRoute.Setup -> {
                    DeviceSetupScreen(
                        initialDeviceId = profile.deviceId,
                        initialDisplayName = profile.displayName,
                        initialNickname = profile.nickname,
                        currentBattery = batteryState.percentage,
                        onSaveSetup = { dispName, nick ->
                            viewModel.saveProfile(dispName, nick)
                            replaceTop(ScreenRoute.Home)
                        }
                    )
                }

                ScreenRoute.Home -> {
                    HomeScreen(
                        localDeviceId = profile.deviceId,
                        localNickname = profile.nickname,
                        localBattery = batteryState.percentage,
                        connectedPeers = connectedList,
                        discoveredPeersCount = discoveredList.size,
                        recentMessages = allMessages,
                        deliveryRatePercent = analyticsState.deliveryRatePercent,
                        averageHops = analyticsState.averageHopCount,
                        throughputPoints = analyticsState.throughputHistory,
                        onNavigateToDiscovery = { navigateTo(ScreenRoute.Nearby) },
                        onNavigateToSos = { navigateTo(ScreenRoute.Sos) },
                        onNavigateToTopology = { navigateTo(ScreenRoute.Topology) },
                        onNavigateToRadar = { navigateTo(ScreenRoute.TacticalRadar) },
                        onNavigateToChat = { peerId -> navigateTo(ScreenRoute.Chat(peerId)) },
                        onNavigateToSettings = { navigateTo(ScreenRoute.Settings) },
                        onNavigateToMessageDetails = { msgId -> navigateTo(ScreenRoute.MessageRouting(msgId)) }
                    )
                }

                ScreenRoute.Nearby -> {
                    NearbyDevicesScreen(
                        isAdvertising = isAdvertising,
                        isDiscovering = isDiscovering,
                        discoveredPeers = discoveredList,
                        connectedPeers = connectedList,
                        onToggleAdvertising = { viewModel.toggleAdvertising(it) },
                        onToggleDiscovery = { viewModel.toggleDiscovery(it) },
                        onConnectToPeer = { viewModel.connectToPeer(it) },
                        onDisconnectPeer = { viewModel.disconnectPeer(it) },
                        onNavigateBack = { popBack() },
                        onNavigateToChat = { peerId -> navigateTo(ScreenRoute.Chat(peerId)) }
                    )
                }

                ScreenRoute.Messages -> {
                    EmergencyMessagingScreen(
                        messages = allMessages,
                        onNavigateToSos = { navigateTo(ScreenRoute.Sos) },
                        onNavigateToMessageDetails = { msgId -> navigateTo(ScreenRoute.MessageRouting(msgId)) },
                        onNavigateToChat = { peerId -> navigateTo(ScreenRoute.Chat(peerId)) }
                    )
                }

                ScreenRoute.Topology -> {
                    NetworkTopologyScreen(
                        selfId = profile.deviceId,
                        selfName = profile.nickname,
                        selfBattery = batteryState.percentage,
                        connectedPeers = connectedList,
                        edges = networkEdges,
                        routes = viewModel.getKnownRoutes(),
                        onNavigateBack = { popBack() },
                        onNavigateToChat = { peerId -> navigateTo(ScreenRoute.Chat(peerId)) },
                        onNavigateToRadar = { navigateTo(ScreenRoute.TacticalRadar) }
                    )
                }

                ScreenRoute.TacticalRadar -> {
                    TacticalRadarScreen(
                        selfId = profile.deviceId,
                        selfName = profile.nickname,
                        localLocation = locationState,
                        headingDegrees = headingDegrees,
                        connectedPeers = connectedList,
                        knownPeers = knownPeers,
                        emergencyMessages = emergencyMessages,
                        onStartTracking = { viewModel.startRadarTracking() },
                        onStopTracking = { viewModel.stopRadarTracking() },
                        onRefreshGps = { viewModel.refreshOfflineLocation() },
                        onNavigateBack = { popBack() },
                        onNavigateToChat = { peerId -> navigateTo(ScreenRoute.Chat(peerId)) }
                    )
                }

                ScreenRoute.Sos -> {
                    SosEmergencyScreen(
                        localLocation = locationState,
                        onRefreshGps = { viewModel.refreshOfflineLocation() },
                        onBroadcastSos = { cat, note ->
                            viewModel.broadcastEmergencySos(cat, note)
                        },
                        onNavigateBack = { popBack() }
                    )
                }

                is ScreenRoute.Chat -> {
                    val livePeer = connectedList.find { it.deviceId == route.peerId }
                    val dbPeer = knownPeers.find { it.deviceId == route.peerId }
                    val resolvedName = livePeer?.displayName ?: dbPeer?.displayName ?: "Peer ${route.peerId}"
                    val resolvedBattery = livePeer?.batteryPercent?.takeIf { it > 0 } ?: dbPeer?.batteryPercent ?: -1

                    // WhatsApp-style unified chronological thread: all direct chats, voice notes, and peer SOS in one chat
                    val conversation = allMessages.filter {
                        (it.senderId == route.peerId && (it.destinationId == profile.deviceId || it.destinationId == "BROADCAST")) ||
                        (it.senderId == profile.deviceId && it.destinationId == route.peerId)
                    }.sortedBy { it.timestamp }

                    IndividualChatScreen(
                        peerId = route.peerId,
                        peerName = resolvedName,
                        peerBattery = resolvedBattery,
                        isDirectlyConnected = livePeer != null,
                        messages = conversation,
                        isRecordingVoice = isRecordingVoice,
                        recordingSeconds = recordingSeconds,
                        playingVoiceMessageId = playingVoiceMessageId,
                        onSendMessage = { content ->
                            viewModel.sendChatMessage(route.peerId, content)
                        },
                        onStartVoiceRecord = {
                            viewModel.startVoiceRecording(route.peerId)
                        },
                        onStopAndSendVoice = {
                            viewModel.stopAndSendVoiceMemo(route.peerId)
                        },
                        onCancelVoiceRecord = {
                            viewModel.cancelVoiceRecording()
                        },
                        onTogglePlayVoice = { msgId, rawVoice ->
                            viewModel.togglePlayVoiceMemo(msgId, rawVoice)
                        },
                        onNavigateBack = { popBack() }
                    )
                }

                is ScreenRoute.MessageRouting -> {
                    val msg = allMessages.find { it.messageId == route.messageId }
                    val records = forwardingHistory.filter { it.messageId == route.messageId }
                    MessageRoutingDetailsScreen(
                        message = msg,
                        forwardingRecords = records,
                        onNavigateBack = { popBack() }
                    )
                }

                ScreenRoute.Analytics -> {
                    NetworkAnalyticsScreen(
                        analyticsState = analyticsState,
                        uptimeFormatted = viewModel.getUptimeFormatted(),
                        onNavigateBack = { popBack() }
                    )
                }

                ScreenRoute.ConnectionManager -> {
                    ConnectionManagementScreen(
                        currentTransport = selectedTransport,
                        connectedPeers = connectedList,
                        connectionEvents = connectionHistory,
                        onSelectTransport = { viewModel.selectTransport(it) },
                        onDisconnectPeer = { viewModel.disconnectPeer(it) },
                        onNavigateBack = { popBack() }
                    )
                }

                ScreenRoute.MessageHistory -> {
                    MessageHistoryScreen(
                        messages = allMessages,
                        onClearHistory = { viewModel.clearDatabaseHistory() },
                        onNavigateBack = { popBack() },
                        onNavigateToMessageDetails = { msgId -> navigateTo(ScreenRoute.MessageRouting(msgId)) }
                    )
                }

                ScreenRoute.DeviceInfo -> {
                    DeviceInfoScreen(
                        profile = profile,
                        batteryStatus = batteryState,
                        onNavigateBack = { popBack() }
                    )
                }

                ScreenRoute.Settings -> {
                    SettingsScreen(
                        currentProfile = profile,
                        onSaveProfile = { disp, nick -> viewModel.saveProfile(disp, nick) },
                        onSaveSettings = { ttl, accept, trans, sound ->
                            viewModel.updateSettings(ttl, accept, trans, sound)
                        },
                        onNavigateToDeviceInfo = { navigateTo(ScreenRoute.DeviceInfo) },
                        onNavigateBack = { popBack() }
                    )
                }
            }
        }

        // Floating Bottom Navigation Bar (Rendered on primary screens)
            if (isPrimaryTab) {
                FloatingDockBottomNav(
                    currentTab = currentTab,
                    onTabSelected = { tab ->
                        when (tab) {
                            ScreenTab.HOME -> replaceTop(ScreenRoute.Home)
                            ScreenTab.NEARBY -> navigateTo(ScreenRoute.Nearby)
                            ScreenTab.SOS_ACTION -> navigateTo(ScreenRoute.Sos)
                            ScreenTab.MESSAGES -> navigateTo(ScreenRoute.Messages)
                            ScreenTab.TOPOLOGY_ANALYTICS -> navigateTo(ScreenRoute.Topology)
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    hasEmergencyActive = emergencyMessages.isNotEmpty()
                )
            }
        }
    }
}
