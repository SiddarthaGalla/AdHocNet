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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wifi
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.data.database.ConnectionHistoryEntity
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.domain.models.TransportType
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.PillButton
import com.rescuemesh.ui.components.SectionHeader
import com.rescuemesh.ui.theme.AccentEmergency
import com.rescuemesh.ui.theme.AccentLavender
import com.rescuemesh.ui.theme.AccentMint
import com.rescuemesh.ui.theme.MeshBackground
import com.rescuemesh.ui.theme.MeshBorder
import com.rescuemesh.ui.theme.MeshSurfaceElevated
import com.rescuemesh.ui.theme.OnAccentLavender
import com.rescuemesh.ui.theme.OnAccentMint
import com.rescuemesh.ui.theme.TextMuted
import com.rescuemesh.ui.theme.TextSubtle
import com.rescuemesh.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConnectionManagementScreen(
    currentTransport: TransportType,
    connectedPeers: List<PeerDevice>,
    connectionEvents: List<ConnectionHistoryEntity>,
    onSelectTransport: (TransportType) -> Unit,
    onDisconnectPeer: (endpointId: String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MeshBackground)
            .padding(horizontal = 20.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(12.dp))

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
                    text = "✦",
                    fontSize = 20.sp,
                    color = AccentLavender
                )

                Box(modifier = Modifier.size(38.dp))
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Connection Transport Manager",
                style = MaterialTheme.typography.displayMedium,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Switch and monitor underlying wireless physical transports without breaking ad-hoc routing.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Transport Selector
            SectionHeader(number = 1, title = "Active Transport Protocol")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Option A: Nearby Connections
                val isNearby = currentTransport == TransportType.NEARBY_CONNECTIONS
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isNearby) AccentLavender else MeshSurfaceElevated)
                        .border(1.dp, if (isNearby) Color.Transparent else MeshBorder, RoundedCornerShape(18.dp))
                        .clickable { onSelectTransport(TransportType.NEARBY_CONNECTIONS) }
                        .padding(16.dp)
                ) {
                    Column {
                        Icon(
                            imageVector = Icons.Default.Router,
                            contentDescription = "Nearby",
                            tint = if (isNearby) OnAccentLavender else TextWhite,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Nearby P2P",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (isNearby) OnAccentLavender else TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "P2P_CLUSTER Multi-Link",
                            fontSize = 11.sp,
                            color = if (isNearby) OnAccentLavender.copy(alpha = 0.8f) else TextSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Option B: Wi-Fi Direct
                val isWifiDirect = currentTransport == TransportType.WIFI_DIRECT
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isWifiDirect) AccentMint else MeshSurfaceElevated)
                        .border(1.dp, if (isWifiDirect) Color.Transparent else MeshBorder, RoundedCornerShape(18.dp))
                        .clickable { onSelectTransport(TransportType.WIFI_DIRECT) }
                        .padding(16.dp)
                ) {
                    Column {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = "Wi-Fi Direct",
                            tint = if (isWifiDirect) OnAccentMint else TextWhite,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Wi-Fi Direct",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (isWifiDirect) OnAccentMint else TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Direct Socket TCP",
                            fontSize = 11.sp,
                            color = if (isWifiDirect) OnAccentMint.copy(alpha = 0.8f) else TextSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Active Connections Details
            SectionHeader(number = 2, title = "Active Sockets / Endpoints (${connectedPeers.size})")
        }

        if (connectedPeers.isEmpty()) {
            item {
                MeshCard {
                    Text(
                        text = "No active transport connections at the moment.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSubtle,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        } else {
            items(connectedPeers) { peer ->
                MeshCard(modifier = Modifier.padding(vertical = 5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = peer.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ID: ${peer.deviceId} · Endpoint: ${peer.endpointId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Transport: ${peer.transportType.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentMint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        PillButton(
                            text = "Drop Link",
                            onClick = { onDisconnectPeer(peer.endpointId) },
                            backgroundColor = MeshSurfaceElevated,
                            textColor = AccentEmergency,
                            borderColor = MeshBorder
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))

            // Recent Connection Events Log
            SectionHeader(number = 3, title = "Connection Event Log")
        }

        if (connectionEvents.isEmpty()) {
            item {
                MeshCard {
                    Text(
                        text = "No connection events logged yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSubtle,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        } else {
            items(connectionEvents.take(10)) { event ->
                MeshCard(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = event.eventType,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (event.eventType == "CONNECTED") AccentMint else if (event.eventType == "DISCONNECTED") AccentEmergency else AccentLavender,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = event.peerName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Peer ID: ${event.peerId} · ${event.transportType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = dateFormat.format(Date(event.timestamp)),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}
