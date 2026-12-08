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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Route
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
import com.rescuemesh.data.database.ForwardingHistoryEntity
import com.rescuemesh.data.database.MessageEntity
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.SectionHeader
import com.rescuemesh.ui.theme.AccentEmergency
import com.rescuemesh.ui.theme.AccentLavender
import com.rescuemesh.ui.theme.AccentMint
import com.rescuemesh.ui.theme.MeshBackground
import com.rescuemesh.ui.theme.MeshSurfaceElevated
import com.rescuemesh.ui.theme.TextMuted
import com.rescuemesh.ui.theme.TextSubtle
import com.rescuemesh.ui.theme.TextWhite
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MessageRoutingDetailsScreen(
    message: MessageEntity?,
    forwardingRecords: List<ForwardingHistoryEntity>,
    onNavigateBack: () -> Unit
) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    val routeNodes: List<String> = try {
        if (message?.routeHistoryJson != null) {
            Json.decodeFromString<List<String>>(message.routeHistoryJson)
        } else {
            emptyList()
        }
    } catch (e: Exception) {
        emptyList()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MeshBackground)
            .padding(horizontal = 20.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(12.dp))

            // Header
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
                    text = "✦ Routing Analysis",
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
                text = "Message Journey & Multi-Hop Path",
                style = MaterialTheme.typography.displayMedium,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "End-to-end hop inspection, TTL decrements, loop avoidance verification, and delivery acknowledgements.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(22.dp))
        }

        if (message == null) {
            item {
                MeshCard {
                    Text(
                        text = "Message details not found.",
                        color = TextSubtle,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            item {
                // Section 1: Message Core Info
                SectionHeader(number = 1, title = "Packet Metadata")

                MeshCard {
                    Column {
                        DetailRow("Message ID", message.messageId)
                        DetailRow("Type", message.messageType)
                        if (message.emergencyCategory != null) {
                            DetailRow("Category", message.emergencyCategory ?: "")
                        }
                        DetailRow("Origin Sender", "${message.senderName} (${message.senderId})")
                        DetailRow("Target Destination", message.destinationId)
                        DetailRow("Created At", dateFormat.format(Date(message.timestamp)))
                        DetailRow("Hop Count", "${message.hopCount} hop(s)")
                        DetailRow("Remaining TTL", "${message.ttl}")
                        DetailRow("Delivery State", message.deliveryStatus)
                        if (message.latitude != null && message.longitude != null) {
                            val alt = message.altitude?.let { " (Elev ${it.toInt()}m)" } ?: ""
                            DetailRow(
                                "Offline GPS",
                                "${String.format("%.5f, %.5f", message.latitude, message.longitude)}$alt"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 2: Visual Route Breadcrumbs
                SectionHeader(number = 2, title = "Multi-Hop Traversal Path")

                MeshCard {
                    if (routeNodes.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${message.senderId} (Origin)",
                                color = AccentLavender,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "──>", color = AccentMint)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${message.destinationId} (Dest)",
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    } else {
                        Column {
                            routeNodes.forEachIndexed { index, node ->
                                val isFirst = index == 0
                                val isLast = index == routeNodes.size - 1

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(
                                                if (isFirst) AccentLavender else if (isLast) AccentMint else MeshSurfaceElevated,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = (index + 1).toString(),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFirst || isLast) Color.Black else TextWhite
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column {
                                        Text(
                                            text = node,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isFirst) "Origin Source Node" else if (isLast) "Final Destination Recipient" else "Intermediate Relay Hop",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isFirst) AccentLavender else if (isLast) AccentMint else TextSubtle
                                        )
                                    }
                                }

                                if (!isLast) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 13.dp)
                                            .width(2.dp)
                                            .height(18.dp)
                                            .background(AccentMint.copy(alpha = 0.5f))
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 3: Content Body
                SectionHeader(number = 3, title = "Payload Content")

                MeshCard {
                    val displayContent = if (message.content.startsWith("ENC:")) {
                        com.rescuemesh.utils.MeshCrypto.decryptDirectMessage(
                            message.content,
                            message.senderId,
                            message.destinationId
                        )
                    } else {
                        message.content
                    }
                    val readablePayload = if (com.rescuemesh.utils.AudioVoiceManager.isVoicePayload(displayContent)) {
                        "🎙️ Encrypted Push-to-Talk Voice Memo (${com.rescuemesh.utils.AudioVoiceManager.parseVoiceDuration(displayContent)}s)"
                    } else {
                        displayContent
                    }
                    Text(
                        text = readablePayload,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextWhite,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 4: Forwarding History Records
                SectionHeader(number = 4, title = "Forwarding & Relay Logs (${forwardingRecords.size})")
            }

            if (forwardingRecords.isEmpty()) {
                item {
                    MeshCard {
                        Text(
                            text = "No intermediate forwarding hops recorded for this packet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSubtle,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                items(forwardingRecords) { rec ->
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
                                Text(
                                    text = "${rec.forwardedFrom} ──> ${rec.forwardedTo}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Hop #${rec.hopCount} · Status: ${rec.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AccentMint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = dateFormat.format(Date(rec.timestamp)),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSubtle,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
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
                .weight(0.4f)
                .padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextWhite,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.6f)
        )
    }
}
