package com.rescuemesh

import android.app.Application
import com.rescuemesh.analytics.AnalyticsManager
import com.rescuemesh.data.IdentityManager
import com.rescuemesh.data.repository.RescueMeshRepository
import com.rescuemesh.domain.routing.RoutingEngine
import com.rescuemesh.network.nearby.NearbyConnectionsManager
import com.rescuemesh.network.transport.TransportManager
import com.rescuemesh.network.wifidirect.WifiDirectManager
import com.rescuemesh.utils.AudioVoiceManager
import com.rescuemesh.utils.DeviceMonitor
import com.rescuemesh.utils.EmergencyNotificationManager
import com.rescuemesh.utils.OfflineLocationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class RescueMeshApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var identityManager: IdentityManager
        private set
    lateinit var repository: RescueMeshRepository
        private set
    lateinit var deviceMonitor: DeviceMonitor
        private set
    lateinit var offlineLocationProvider: OfflineLocationProvider
        private set
    lateinit var audioVoiceManager: AudioVoiceManager
        private set
    lateinit var notificationManager: EmergencyNotificationManager
        private set
    lateinit var nearbyManager: NearbyConnectionsManager
        private set
    lateinit var wifiDirectManager: WifiDirectManager
        private set
    lateinit var transportManager: TransportManager
        private set
    lateinit var routingEngine: RoutingEngine
        private set
    lateinit var analyticsManager: AnalyticsManager
        private set

    companion object {
        lateinit var instance: RescueMeshApp
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        identityManager = IdentityManager(this)
        repository = RescueMeshRepository(this)
        deviceMonitor = DeviceMonitor(this).apply { start() }
        offlineLocationProvider = OfflineLocationProvider(this).apply { start() }
        audioVoiceManager = AudioVoiceManager(this, applicationScope)
        notificationManager = EmergencyNotificationManager(this)

        nearbyManager = NearbyConnectionsManager(this, applicationScope)
        wifiDirectManager = WifiDirectManager(this, applicationScope)

        transportManager = TransportManager(
            this,
            applicationScope,
            nearbyManager,
            wifiDirectManager
        )

        val profile = identityManager.getProfile()
        routingEngine = RoutingEngine(
            myDeviceId = profile.deviceId,
            myDisplayName = profile.displayName,
            transportManager = transportManager,
            repository = repository,
            notificationManager = notificationManager,
            deviceMonitor = deviceMonitor,
            offlineLocationProvider = offlineLocationProvider,
            scope = applicationScope
        )

        analyticsManager = AnalyticsManager(
            repository = repository,
            transportManager = transportManager,
            deviceMonitor = deviceMonitor,
            scope = applicationScope
        ).apply { start() }

        // Start mesh if setup completed
        if (profile.isSetupCompleted) {
            transportManager.start(profile.displayName, profile.deviceId)
        }
    }
}
