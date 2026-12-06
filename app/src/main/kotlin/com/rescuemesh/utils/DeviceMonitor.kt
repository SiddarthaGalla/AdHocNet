package com.rescuemesh.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BatteryStatus(
    val percentage: Int = 100,
    val isCharging: Boolean = false,
    val health: String = "Good",
    val temperatureCelsius: Float = 25.0f,
    val initialBatteryPercentage: Int = 100
)

class DeviceMonitor(private val context: Context) {
    private val _batteryState = MutableStateFlow(BatteryStatus())
    val batteryState: StateFlow<BatteryStatus> = _batteryState.asStateFlow()

    private var initialBattery: Int = -1

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
                val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f

                val pct = if (level >= 0 && scale > 0) {
                    ((level.toFloat() / scale.toFloat()) * 100).toInt()
                } else {
                    100
                }

                if (initialBattery == -1) {
                    initialBattery = pct
                }

                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                                status == BatteryManager.BATTERY_STATUS_FULL

                val healthStr = when (health) {
                    BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                    BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                    BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                    else -> "Normal"
                }

                _batteryState.value = BatteryStatus(
                    percentage = pct,
                    isCharging = isCharging,
                    health = healthStr,
                    temperatureCelsius = temp,
                    initialBatteryPercentage = initialBattery
                )
            }
        }
    }

    fun start() {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val stickyIntent = context.registerReceiver(receiver, filter)
        if (stickyIntent != null) {
            receiver.onReceive(context, stickyIntent)
        }
    }

    fun stop() {
        runCatching {
            context.unregisterReceiver(receiver)
        }
    }

    val batteryPercentage: Int
        get() = _batteryState.value.percentage

    val batteryConsumptionDelta: Int
        get() = if (initialBattery > 0) {
            (initialBattery - _batteryState.value.percentage).coerceAtLeast(0)
        } else {
            0
        }
}
