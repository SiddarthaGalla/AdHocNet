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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.domain.routing.RouteEntry
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.PillButton
import com.rescuemesh.ui.components.TopologyVisualizer
import com.rescuemesh.ui.theme.AccentLavender
import com.rescuemesh.ui.theme.AccentMint
import com.rescuemesh.ui.theme.MeshBackground
import com.rescuemesh.ui.theme.MeshSurfaceElevated
import com.rescuemesh.ui.theme.OnAccentLavender
import com.rescuemesh.ui.theme.TextMuted
import com.rescuemesh.ui.theme.TextSubtle
import com.rescuemesh.ui.theme.TextWhite

@Composable
fun NetworkTopologyScreen(
    selfId: String,
    selfName: String,
    selfBattery: Int,
    connectedPeers: List<PeerDevice>,
    edges: Set<Pair<String, String>>,
    routes: List<RouteEntry>,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (peerId: String) -> Unit,
    onNavigateToRadar: () -> Unit = {}
) {
    var selectedNodeId by remember { mutableStateOf<String?>(null) }

    val selectedPeer = connectedPeers.find { it.deviceId == selectedNodeId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MeshBackground)
            .padding(horizontal = 20.dp)
    ) {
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
                text = "✦ Network Topology",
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

            Box(
                modifier = Modifier
                    .background(AccentMint.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${connectedPeers.size} PEERS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentMint,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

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
                    text = "Real-Time Mesh Graph",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Battery-aware routing (<15% protected). Tap node to inspect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            PillButton(
                text = "Radar Grid",
                onClick = onNavigateToRadar,
                backgroundColor = AccentMint,
                textColor = com.rescuemesh.ui.theme.OnAccentMint,
                icon = {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = "Tactical Radar",
                        tint = com.rescuemesh.ui.theme.OnAccentMint,
                        modifier = Modifier.size(15.dp)
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Topology Interactive Canvas Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MeshSurfaceElevated, RoundedCornerShape(24.dp))
                .padding(12.dp)
        ) {
            TopologyVisualizer(
                selfId = selfId,
                selfName = selfName,
                selfBattery = selfBattery,
                connectedPeers = connectedPeers,
                edges = edges,
                routes = routes,
                onNodeSelected = { selectedNodeId = it },
                modifier = Modifier.fillMaxSize()
            )

            // Legend Overlay
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LegendItem(color = AccentLavender, label = "You")
                LegendItem(color = AccentMint, label = "Direct Link")
                LegendItem(color = Color(0xFF80CAFF), label = "2+ Hops")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Selected Node Inspection Card
        if (selectedPeer != null) {
            MeshCard {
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
                            text = selectedPeer.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Node ID: ${selectedPeer.deviceId} · Direct",
                            style = MaterialTheme.typography.bodySmall,
                            color = AccentMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selectedPeer.batteryPercent > 0) {
                            val isLowBat = selectedPeer.batteryPercent < 15
                            Text(
                                text = if (isLowBat) {
                                    "Battery: ${selectedPeer.batteryPercent}% (Protected from relay)"
                                } else {
                                    "Reported Battery: ${selectedPeer.batteryPercent}%"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLowBat) com.rescuemesh.ui.theme.AccentEmergency else TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    PillButton(
                        text = "Message",
                        onClick = { onNavigateToChat(selectedPeer.deviceId) },
                        backgroundColor = AccentLavender,
                        textColor = OnAccentLavender
                    )
                }
            }
        } else if (selectedNodeId == selfId) {
            MeshCard {
                Text(
                    text = "$selfName (Current Device)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ID: $selfId · Battery: $selfBattery% · Active Origin Node",
                    style = MaterialTheme.typography.bodySmall,
                    color = AccentLavender
                )
            }
        } else {
            MeshCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info",
                        tint = TextSubtle,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tap any node on the graph to inspect connection route.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSubtle
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(96.dp))
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = TextMuted,
            fontWeight = FontWeight.Medium
        )
    }
}
