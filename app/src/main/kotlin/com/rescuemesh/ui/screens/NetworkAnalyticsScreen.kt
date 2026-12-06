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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.rescuemesh.analytics.NetworkAnalyticsState
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.MetricWaveChart
import com.rescuemesh.ui.components.PastelBannerCard
import com.rescuemesh.ui.components.SectionHeader
import com.rescuemesh.ui.components.StatTile
import com.rescuemesh.ui.theme.AccentEmergency
import com.rescuemesh.ui.theme.AccentLavender
import com.rescuemesh.ui.theme.AccentMint
import com.rescuemesh.ui.theme.MeshBackground
import com.rescuemesh.ui.theme.MeshSurfaceElevated
import com.rescuemesh.ui.theme.OnAccentLavender
import com.rescuemesh.ui.theme.OnAccentMint
import com.rescuemesh.ui.theme.TextMuted
import com.rescuemesh.ui.theme.TextSubtle
import com.rescuemesh.ui.theme.TextWhite

@Composable
fun NetworkAnalyticsScreen(
    analyticsState: NetworkAnalyticsState,
    uptimeFormatted: String,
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
                    text = "✦ Performance Analytics",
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
                text = "Network Analytics Dashboard",
                style = MaterialTheme.typography.displayMedium,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Live measurable metrics calculated from real ad-hoc packets and peer connection logs.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Wave Chart for Packet Throughput over time
            Text(
                text = "Packets Processed Over Time",
                style = MaterialTheme.typography.titleMedium,
                color = TextWhite
            )

            Spacer(modifier = Modifier.height(8.dp))

            MetricWaveChart(
                dataPoints = analyticsState.throughputHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Primary 2x2 Grid Stats
            SectionHeader(number = 1, title = "Message Delivery Metrics")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    title = "Delivery Rate",
                    value = "${String.format("%.1f", analyticsState.deliveryRatePercent)}%",
                    badgeText = "ACK RATIO",
                    badgeColor = AccentMint,
                    badgeTextColor = OnAccentMint,
                    subtitle = "${analyticsState.successfullyDelivered} / ${analyticsState.totalMessagesTransmitted} Delivered",
                    modifier = Modifier.weight(1f)
                )

                StatTile(
                    title = "Average Hops",
                    value = String.format("%.2f", analyticsState.averageHopCount),
                    badgeText = "MAX ${analyticsState.maxHopCount}",
                    badgeColor = AccentLavender,
                    badgeTextColor = OnAccentLavender,
                    subtitle = "Per delivered packet",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    title = "Packets Relayed",
                    value = "${analyticsState.totalForwardedCount}",
                    badgeText = "MULTI-HOP",
                    badgeColor = AccentMint,
                    badgeTextColor = OnAccentMint,
                    subtitle = "Forwarded for peers",
                    modifier = Modifier.weight(1f)
                )

                StatTile(
                    title = "Store & Forward",
                    value = "${analyticsState.pendingMessages}",
                    badgeText = "QUEUE",
                    badgeColor = if (analyticsState.pendingMessages > 0) AccentEmergency else AccentLavender,
                    badgeTextColor = Color.White,
                    subtitle = "Awaiting peer route",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Section 2: Session & Energy Metrics
            SectionHeader(number = 2, title = "Hardware & Mesh Uptime")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    title = "Mesh Uptime",
                    value = uptimeFormatted,
                    badgeText = "LIVE",
                    badgeColor = AccentMint,
                    badgeTextColor = OnAccentMint,
                    subtitle = "Measurement session",
                    modifier = Modifier.weight(1f)
                )

                StatTile(
                    title = "Battery Delta",
                    value = "${analyticsState.batteryConsumptionDelta}%",
                    badgeText = "DRAIN",
                    badgeColor = AccentLavender,
                    badgeTextColor = OnAccentLavender,
                    subtitle = "Consumption since launch",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Pastel Banner Info Card
            PastelBannerCard(
                title = "Mathematical Formulation",
                description = "Message Delivery Rate = (Delivered Messages / Total Messages Sent) × 100\nAverage Hop Count = Total Hops of Delivered Messages / Number of Delivered Messages",
                backgroundColor = AccentLavender,
                textColor = OnAccentLavender
            )

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}
