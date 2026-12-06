package com.rescuemesh.analytics

import com.rescuemesh.data.database.NetworkMetricEntity
import com.rescuemesh.data.repository.RescueMeshRepository
import com.rescuemesh.network.transport.TransportManager
import com.rescuemesh.utils.DeviceMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NetworkAnalyticsState(
    val totalDiscovered: Int = 0,
    val activeConnected: Int = 0,
    val totalMessagesTransmitted: Int = 0,
    val successfullyDelivered: Int = 0,
    val failedMessages: Int = 0,
    val pendingMessages: Int = 0,
    val deliveryRatePercent: Float = 100f,
    val averageHopCount: Float = 1.0f,
    val maxHopCount: Int = 1,
    val totalForwardedCount: Int = 0,
    val sessionUptimeSeconds: Long = 0L,
    val batteryConsumptionDelta: Int = 0,
    val throughputHistory: List<Float> = listOf(0f, 1f, 3f, 2f, 4f, 6f, 5f, 7f)
)

class AnalyticsManager(
    private val repository: RescueMeshRepository,
    private val transportManager: TransportManager,
    private val deviceMonitor: DeviceMonitor,
    private val scope: CoroutineScope
) {
    private val sessionStartTime = System.currentTimeMillis()

    private val _analyticsState = MutableStateFlow(NetworkAnalyticsState())
    val analyticsState: StateFlow<NetworkAnalyticsState> = _analyticsState.asStateFlow()

    fun start() {
        // Periodic background metrics calculation every 3 seconds
        scope.launch(Dispatchers.IO) {
            while (isActive) {
                calculateMetrics()
                delay(3000)
            }
        }
    }

    private suspend fun calculateMetrics() = withContext(Dispatchers.IO) {
        val summary = repository.getAnalyticsSummary()

        val discovered = (summary["totalDiscovered"] as? Int) ?: transportManager.discoveredPeers.value.size
        val connected = (summary["activeConnected"] as? Int) ?: transportManager.connectedPeers.value.size
        val totalMsgs = (summary["totalMessages"] as? Int) ?: 0
        val delivered = (summary["delivered"] as? Int) ?: 0
        val failed = (summary["failed"] as? Int) ?: 0
        val pending = (summary["pendingCount"] as? Int) ?: 0
        val forwarded = (summary["totalForwarded"] as? Int) ?: 0
        val deliveryRate = (summary["deliveryRate"] as? Float) ?: 100f
        val avgHops = (summary["avgHops"] as? Float) ?: 1f
        val maxHops = (summary["maxHops"] as? Int) ?: 1

        val uptimeSec = (System.currentTimeMillis() - sessionStartTime) / 1000
        val batteryDelta = deviceMonitor.batteryConsumptionDelta

        // Construct dynamic chart history
        val existingHistory = _analyticsState.value.throughputHistory
        val newPoint = (delivered + forwarded).toFloat()
        val updatedHistory = (existingHistory + newPoint).takeLast(12)

        val newState = NetworkAnalyticsState(
            totalDiscovered = discovered,
            activeConnected = connected,
            totalMessagesTransmitted = totalMsgs,
            successfullyDelivered = delivered,
            failedMessages = failed,
            pendingMessages = pending,
            deliveryRatePercent = deliveryRate,
            averageHopCount = avgHops,
            maxHopCount = maxHops,
            totalForwardedCount = forwarded,
            sessionUptimeSeconds = uptimeSec,
            batteryConsumptionDelta = batteryDelta,
            throughputHistory = if (updatedHistory.size >= 2) updatedHistory else listOf(0f, 1f, 2f)
        )

        _analyticsState.value = newState

        // Save snapshot to DB
        repository.recordMetricSnapshot(
            NetworkMetricEntity(
                System.currentTimeMillis(),
                discovered,
                connected,
                totalMsgs,
                delivered,
                failed,
                forwarded,
                pending,
                deliveryRate,
                avgHops,
                maxHops,
                deviceMonitor.batteryPercentage
            )
        )
    }

    fun getUptimeFormatted(): String {
        val seconds = _analyticsState.value.sessionUptimeSeconds
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hours > 0) {
            String.format("%02dh %02dm %02ds", hours, minutes, secs)
        } else {
            String.format("%02dm %02ds", minutes, secs)
        }
    }
}
