package com.rescuemesh.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.domain.models.PeerConnectionState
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

@Composable
fun NearbyDevicesScreen(
    isAdvertising: Boolean,
    isDiscovering: Boolean,
    discoveredPeers: List<PeerDevice>,
    connectedPeers: List<PeerDevice>,
    onToggleAdvertising: (Boolean) -> Unit,
    onToggleDiscovery: (Boolean) -> Unit,
    onConnectToPeer: (PeerDevice) -> Unit,
    onDisconnectPeer: (endpointId: String) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (peerId: String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MeshBackground)
            .padding(horizontal = 20.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(12.dp))

            // Top Row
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
                    color = AccentMint
                )

                IconButton(
                    onClick = {
                        onToggleDiscovery(true)
                        onToggleAdvertising(true)
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .background(MeshSurfaceElevated, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        tint = TextWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Nearby Peer Discovery",
                style = MaterialTheme.typography.displayMedium,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Discover physical Android devices running RescueMesh within Bluetooth LE and Wi-Fi Direct range.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Controls Card
            MeshCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Advertise Availability",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        Text(
                            text = "Broadcast node presence to other devices",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSubtle
                        )
                    }
                    Switch(
                        checked = isAdvertising,
                        onCheckedChange = onToggleAdvertising,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnAccentLavender,
                            checkedTrackColor = AccentLavender
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Discover Nearby Peers",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        Text(
                            text = "Scan for broadcasting mesh nodes",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSubtle
                        )
                    }
                    Switch(
                        checked = isDiscovering,
                        onCheckedChange = onToggleDiscovery,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnAccentMint,
                            checkedTrackColor = AccentMint
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Connected Peers Section
            SectionHeader(number = 1, title = "Connected Mesh Peers (${connectedPeers.size})")
        }

        if (connectedPeers.isEmpty()) {
            item {
                MeshCard {
                    Text(
                        text = "No peers connected directly. Discovered nodes will appear below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSubtle,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        } else {
            items(connectedPeers) { peer ->
                MeshCard(modifier = Modifier.padding(vertical = 5.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(AccentMint.copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Connected",
                                        tint = AccentMint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = peer.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${peer.deviceId} · Direct Link",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AccentMint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .background(AccentMint.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentMint,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillButton(
                                text = "Chat",
                                onClick = { onNavigateToChat(peer.deviceId) },
                                backgroundColor = AccentLavender,
                                textColor = OnAccentLavender,
                                modifier = Modifier.weight(1f)
                            )
                            PillButton(
                                text = "Disconnect",
                                onClick = { onDisconnectPeer(peer.endpointId) },
                                backgroundColor = MeshSurfaceElevated,
                                textColor = AccentEmergency,
                                borderColor = MeshBorder,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(22.dp))

            // Discovered Peers Section
            SectionHeader(number = 2, title = "Discovered Devices (${discoveredPeers.size})")
        }

        if (discoveredPeers.isEmpty()) {
            item {
                MeshCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isDiscovering) {
                            CircularProgressIndicator(
                                color = AccentMint,
                                modifier = Modifier.size(32.dp),
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Scanning nearby frequencies...",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = "Ensure other Android devices have RescueMesh open.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSubtle,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = "Discovery is turned off",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            PillButton(
                                text = "Turn On Discovery",
                                onClick = { onToggleDiscovery(true) },
                                backgroundColor = AccentMint,
                                textColor = OnAccentMint
                            )
                        }
                    }
                }
            }
        } else {
            items(discoveredPeers) { peer ->
                MeshCard(modifier = Modifier.padding(vertical = 5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(MeshSurfaceElevated, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NearMe,
                                    contentDescription = "Discovered",
                                    tint = AccentLavender,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = peer.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${peer.deviceId} · Signal: ${peer.rssiOrSignal}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        PillButton(
                            text = "Connect",
                            onClick = { onConnectToPeer(peer) },
                            backgroundColor = AccentMint,
                            textColor = OnAccentMint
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
