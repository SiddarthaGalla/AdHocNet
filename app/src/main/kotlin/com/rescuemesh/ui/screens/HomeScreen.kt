package com.rescuemesh.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.data.database.MessageEntity
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.ui.components.EmergencyPulsingBadge
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.MetricWaveChart
import com.rescuemesh.ui.components.PastelBannerCard
import com.rescuemesh.ui.components.PillButton
import com.rescuemesh.ui.components.StatTile
import com.rescuemesh.ui.theme.AccentEmergency
import com.rescuemesh.ui.theme.AccentLavender
import com.rescuemesh.ui.theme.AccentMint
import com.rescuemesh.ui.theme.MeshBackground
import com.rescuemesh.ui.theme.MeshBorder
import com.rescuemesh.ui.theme.MeshSurface
import com.rescuemesh.ui.theme.MeshSurfaceElevated
import com.rescuemesh.ui.theme.OnAccentLavender
import com.rescuemesh.ui.theme.OnAccentMint
import com.rescuemesh.ui.theme.TextMuted
import com.rescuemesh.ui.theme.TextSubtle
import com.rescuemesh.ui.theme.TextWhite

@Composable
fun HomeScreen(
    localDeviceId: String,
    localNickname: String,
    localBattery: Int,
    connectedPeers: List<PeerDevice>,
    discoveredPeersCount: Int,
    recentMessages: List<MessageEntity>,
    deliveryRatePercent: Float,
    averageHops: Float,
    throughputPoints: List<Float>,
    onNavigateToDiscovery: () -> Unit,
    onNavigateToSos: () -> Unit,
    onNavigateToTopology: () -> Unit,
    onNavigateToRadar: () -> Unit = {},
    onNavigateToChat: (peerId: String) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToMessageDetails: (messageId: String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MeshBackground)
            .padding(horizontal = 20.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(14.dp))

            // 1. Top Bar (Matching design reference header: Pill on left, Bell & Avatar on right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Pill Buttons: "Scan Peers" & "Radar"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    PillButton(
                        text = "Scan Peers",
                        onClick = onNavigateToDiscovery,
                        backgroundColor = MeshSurfaceElevated,
                        textColor = TextWhite,
                        borderColor = MeshBorder,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.WifiTethering,
                                contentDescription = "Scan",
                                tint = AccentMint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    PillButton(
                        text = "Radar",
                        onClick = onNavigateToRadar,
                        backgroundColor = MeshSurfaceElevated,
                        textColor = AccentMint,
                        borderColor = MeshBorder,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.GpsFixed,
                                contentDescription = "Offline Radar",
                                tint = AccentMint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Notification Icon with badge
                    IconButton(
                        onClick = onNavigateToSos,
                        modifier = Modifier
                            .size(38.dp)
                            .background(MeshSurfaceElevated, CircleShape)
                            .border(1.dp, MeshBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Alerts",
                            tint = TextWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // User Avatar Icon
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AccentLavender)
                            .clickable { onNavigateToSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = localNickname.take(2).uppercase(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnAccentLavender
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 2. Main Hero Metric & Area Sparkline Chart (Matching CashPilot balance display)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "RescueMesh Status",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(AccentMint, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ad-Hoc Active",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentMint,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${connectedPeers.size} Connected Peers",
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Smooth Area Wave Chart
                MetricWaveChart(
                    dataPoints = throughputPoints,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3. 2x2 Grid Stat Cards (Matching CashPilot "Cash" and "Investments" tiles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    title = "Discovered",
                    value = "$discoveredPeersCount Nodes",
                    badgeText = "P2P",
                    badgeColor = AccentMint,
                    badgeTextColor = OnAccentMint,
                    subtitle = "Nearby Wi-Fi / BLE",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToDiscovery
                )

                StatTile(
                    title = "Delivery Rate",
                    value = "${String.format("%.1f", deliveryRatePercent)}%",
                    badgeText = "ACK",
                    badgeColor = AccentLavender,
                    badgeTextColor = OnAccentLavender,
                    subtitle = "Avg ${String.format("%.1f", averageHops)} hops",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToTopology
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    title = "Local Device",
                    value = localNickname,
                    badgeText = "$localBattery%",
                    badgeColor = AccentMint,
                    badgeTextColor = OnAccentMint,
                    subtitle = localDeviceId,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToSettings
                )

                StatTile(
                    title = "Emergency SOS",
                    value = "Ready",
                    badgeText = "1-TAP",
                    badgeColor = AccentEmergency,
                    badgeTextColor = Color.White,
                    subtitle = "Multi-Hop Flood",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToSos
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 4. Pastel Banner Card (Mint style from CashPilot reference)
            PastelBannerCard(
                title = "Emergency Standby Mesh",
                description = "Offline wireless cluster formed. Multi-hop packet relay is actively forwarding traffic across physical devices.",
                backgroundColor = AccentMint,
                textColor = OnAccentMint,
                actionButtonText = "Trigger SOS",
                onActionClick = onNavigateToSos
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 5. Recent Activity / Messages Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Mesh Messages",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextWhite,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(MeshSurfaceElevated, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = recentMessages.size.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        if (recentMessages.isEmpty()) {
            item {
                MeshCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No mesh messages yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Connect to nearby devices or trigger an SOS broadcast to test.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSubtle,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(recentMessages.take(6)) { message ->
                MeshCard(
                    modifier = Modifier
                        .padding(vertical = 5.dp)
                        .clickable { onNavigateToMessageDetails(message.messageId) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (message.messageType == "EMERGENCY_SOS") AccentEmergency.copy(alpha = 0.2f) else MeshSurfaceElevated,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (message.messageType == "EMERGENCY_SOS") "🚨" else "💬",
                                    fontSize = 18.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.padding(end = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = message.senderName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (message.messageType == "EMERGENCY_SOS") {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(AccentEmergency, RoundedCornerShape(8.dp))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "SOS",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                val previewContent = if (message.content.startsWith("ENC:")) {
                                    if (message.senderId == localDeviceId || message.destinationId == localDeviceId) {
                                        com.rescuemesh.utils.MeshCrypto.decryptDirectMessage(
                                            message.content,
                                            message.senderId,
                                            message.destinationId
                                        )
                                    } else {
                                        "🔒 Encrypted Relay Packet"
                                    }
                                } else {
                                    message.content
                                }
                                val cleanPreview = if (com.rescuemesh.utils.AudioVoiceManager.isVoicePayload(previewContent)) {
                                    "🎙️ Voice Memo (${com.rescuemesh.utils.AudioVoiceManager.parseVoiceDuration(previewContent)}s)"
                                } else if (message.latitude != null && message.longitude != null) {
                                    "$previewContent · 📍 GPS"
                                } else {
                                    previewContent
                                }
                                Text(
                                    text = cleanPreview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${message.hopCount} hop(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AccentMint,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = message.deliveryStatus.replace("_STORE_FORWARD", ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSubtle,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Details",
                                tint = TextSubtle,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(100.dp)) // Space for floating bottom nav
        }
    }
}
