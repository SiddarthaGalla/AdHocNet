package com.rescuemesh.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.domain.models.UserDeviceProfile
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.SectionHeader
import com.rescuemesh.ui.components.StatTile
import com.rescuemesh.ui.theme.AccentLavender
import com.rescuemesh.ui.theme.AccentMint
import com.rescuemesh.ui.theme.MeshBackground
import com.rescuemesh.ui.theme.MeshSurfaceElevated
import com.rescuemesh.ui.theme.OnAccentLavender
import com.rescuemesh.ui.theme.OnAccentMint
import com.rescuemesh.ui.theme.TextMuted
import com.rescuemesh.ui.theme.TextSubtle
import com.rescuemesh.ui.theme.TextWhite
import com.rescuemesh.utils.BatteryStatus

@Composable
fun DeviceInfoScreen(
    profile: UserDeviceProfile,
    batteryStatus: BatteryStatus,
    onNavigateBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MeshBackground)
            .padding(horizontal = 20.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(12.dp))

            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(38.dp)
                        .background(MeshSurfaceElevated, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = TextWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = "✦ Node Diagnostics",
                    style = MaterialTheme.typography.titleMedium,
                    color = AccentLavender,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )

                Box(modifier = Modifier.size(38.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Device & Hardware Telemetry",
                style = MaterialTheme.typography.displayMedium,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Live hardware monitoring, radio interfaces, and local node state.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Battery Hero Tiles
            SectionHeader(number = 1, title = "Battery Telemetry")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    title = "Battery Level",
                    value = "${batteryStatus.percentage}%",
                    badgeText = if (batteryStatus.isCharging) "CHARGING" else "BATTERY",
                    badgeColor = AccentMint,
                    badgeTextColor = OnAccentMint,
                    subtitle = "Health: ${batteryStatus.health}",
                    modifier = Modifier.weight(1f)
                )

                StatTile(
                    title = "Temperature",
                    value = "${String.format("%.1f", batteryStatus.temperatureCelsius)}°C",
                    badgeText = "TEMP",
                    badgeColor = AccentLavender,
                    badgeTextColor = OnAccentLavender,
                    subtitle = "Thermal: Normal",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Identity Section
            SectionHeader(number = 2, title = "Node Identity")

            MeshCard {
                InfoItem("Node UUID", profile.deviceId)
                InfoItem("Display Name", profile.displayName)
                InfoItem("Mesh Nickname", profile.nickname)
                InfoItem("Account Type", "Decentralized Ad-Hoc Identity")
                InfoItem("Initial Session Battery", "${batteryStatus.initialBatteryPercentage}%")
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Hardware & OS Section
            SectionHeader(number = 3, title = "Platform & OS")

            MeshCard {
                InfoItem("Device Model", "${Build.MANUFACTURER.uppercase()} ${Build.MODEL}")
                InfoItem("Android OS Version", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                InfoItem("Radio Capabilities", "BLE 5.0+, Wi-Fi Direct P2P")
                InfoItem("Ad-Hoc Strategy", "P2P_CLUSTER M:N Mesh")
                InfoItem("Database Engine", "Room 2.6 / SQLite Local")
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
private fun InfoItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            modifier = Modifier
                .weight(0.42f)
                .padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextWhite,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}
