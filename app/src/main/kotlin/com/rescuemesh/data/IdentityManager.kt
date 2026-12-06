package com.rescuemesh.data

import android.content.Context
import android.content.SharedPreferences
import com.rescuemesh.domain.models.TransportType
import com.rescuemesh.domain.models.UserDeviceProfile
import java.util.UUID

class IdentityManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("rescue_mesh_identity", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_DEVICE_ID = "key_device_id"
        private const val KEY_DISPLAY_NAME = "key_display_name"
        private const val KEY_NICKNAME = "key_nickname"
        private const val KEY_SETUP_COMPLETED = "key_setup_completed"
        private const val KEY_DEFAULT_TTL = "key_default_ttl"
        private const val KEY_AUTO_ACCEPT = "key_auto_accept"
        private const val KEY_TRANSPORT = "key_transport"
        private const val KEY_EMERGENCY_SOUND = "key_emergency_sound"
    }

    init {
        if (!prefs.contains(KEY_DEVICE_ID)) {
            val randomId = "NODE-" + UUID.randomUUID().toString().take(6).uppercase()
            prefs.edit().putString(KEY_DEVICE_ID, randomId).apply()
        }
    }

    val deviceId: String
        get() = prefs.getString(KEY_DEVICE_ID, "NODE-000000") ?: "NODE-000000"

    fun getProfile(): UserDeviceProfile {
        val devId = deviceId
        val dispName = prefs.getString(KEY_DISPLAY_NAME, "RescueResponder") ?: "RescueResponder"
        val nick = prefs.getString(KEY_NICKNAME, "Alpha") ?: "Alpha"
        val isSetup = prefs.getBoolean(KEY_SETUP_COMPLETED, false)
        val ttl = prefs.getInt(KEY_DEFAULT_TTL, 5)
        val autoAccept = prefs.getBoolean(KEY_AUTO_ACCEPT, true)
        val transportStr = prefs.getString(KEY_TRANSPORT, TransportType.NEARBY_CONNECTIONS.name) ?: TransportType.NEARBY_CONNECTIONS.name
        val transport = runCatching { TransportType.valueOf(transportStr) }.getOrDefault(TransportType.NEARBY_CONNECTIONS)
        val emergencySound = prefs.getBoolean(KEY_EMERGENCY_SOUND, true)

        return UserDeviceProfile(
            deviceId = devId,
            displayName = dispName,
            nickname = nick,
            isSetupCompleted = isSetup,
            defaultTtl = ttl,
            autoAcceptConnections = autoAccept,
            preferredTransport = transport,
            emergencySoundEnabled = emergencySound
        )
    }

    fun saveProfile(displayName: String, nickname: String, isSetupCompleted: Boolean = true) {
        prefs.edit()
            .putString(KEY_DISPLAY_NAME, displayName)
            .putString(KEY_NICKNAME, nickname)
            .putBoolean(KEY_SETUP_COMPLETED, isSetupCompleted)
            .apply()
    }

    fun updateSettings(defaultTtl: Int, autoAccept: Boolean, transport: TransportType, emergencySound: Boolean) {
        prefs.edit()
            .putInt(KEY_DEFAULT_TTL, defaultTtl)
            .putBoolean(KEY_AUTO_ACCEPT, autoAccept)
            .putString(KEY_TRANSPORT, transport.name)
            .putBoolean(KEY_EMERGENCY_SOUND, emergencySound)
            .apply()
    }
}
