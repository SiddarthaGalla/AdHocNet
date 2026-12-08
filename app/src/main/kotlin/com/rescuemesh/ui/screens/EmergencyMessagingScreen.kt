package com.rescuemesh.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.rescuemesh.domain.models.EmergencyCategory
import com.rescuemesh.ui.components.EmergencyPulsingBadge
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.PillButton
import com.rescuemesh.ui.theme.AccentEmergency
import com.rescuemesh.ui.theme.AccentEmergencyContainer
import com.rescuemesh.ui.theme.AccentLavender
import com.rescuemesh.ui.theme.AccentMint
import com.rescuemesh.ui.theme.MeshBackground
import com.rescuemesh.ui.theme.MeshSurfaceElevated
import com.rescuemesh.ui.theme.OnAccentLavender
import com.rescuemesh.ui.theme.TextMuted
import com.rescuemesh.ui.theme.TextSubtle
import com.rescuemesh.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EmergencyMessagingScreen(
    messages: List<MessageEntity>,
    onNavigateToSos: () -> Unit,
    onNavigateToMessageDetails: (messageId: String) -> Unit,
    onNavigateToChat: (peerId: String) -> Unit
) {
    var selectedCategoryFilter by remember { mutableStateOf<String?>("ALL") }
    val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    val filteredMessages = messages.filter { msg ->
        if (selectedCategoryFilter == "ALL") true
        else if (selectedCategoryFilter == "SOS_ONLY") msg.messageType == "EMERGENCY_SOS"
        else msg.emergencyCategory == selectedCategoryFilter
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
                Text(
                    text = "Emergency Channel",
                    style = MaterialTheme.typography.displayMedium,
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )

                PillButton(
                    text = "Broadcast SOS",
                    onClick = onNavigateToSos,
                    backgroundColor = AccentEmergency,
                    textColor = Color.White
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Real-time ad-hoc messages routed across intermediate nodes without cellular infrastructure.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipItem(
                    label = "All Traffic",
                    isSelected = selectedCategoryFilter == "ALL",
                    onClick = { selectedCategoryFilter = "ALL" }
                )
                FilterChipItem(
                    label = "🚨 SOS Only",
                    isSelected = selectedCategoryFilter == "SOS_ONLY",
                    onClick = { selectedCategoryFilter = "SOS_ONLY" }
                )
                EmergencyCategory.values().forEach { cat ->
                    FilterChipItem(
                        label = "${cat.icon} ${cat.name}",
                        isSelected = selectedCategoryFilter == cat.name,
                        onClick = { selectedCategoryFilter = cat.name }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        if (filteredMessages.isEmpty()) {
            item {
                MeshCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No messages match filter",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Broadcast an emergency alert or send a chat to start.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSubtle,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredMessages) { msg ->
                val isSos = msg.messageType == "EMERGENCY_SOS"

                MeshCard(
                    backgroundColor = if (isSos) AccentEmergencyContainer.copy(alpha = 0.5f) else MeshSurfaceElevated,
                    modifier = Modifier
                        .padding(vertical = 5.dp)
                        .clickable { onNavigateToMessageDetails(msg.messageId) }
                ) {
                    Column {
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
                                        .size(36.dp)
                                        .background(
                                            if (isSos) AccentEmergency else AccentLavender,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isSos) "🚨" else "💬",
                                        fontSize = 16.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${dateFormat.format(Date(msg.timestamp))} · ${msg.senderId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (isSos && msg.emergencyCategory != null) {
                                EmergencyPulsingBadge(category = msg.emergencyCategory ?: "SOS")
                            } else {
                                Box(
                                    modifier = Modifier
                                        .background(MeshBackground, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${msg.hopCount} Hops",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentMint
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val displayContent = if (msg.content.startsWith("ENC:")) {
                            com.rescuemesh.utils.MeshCrypto.decryptDirectMessage(
                                msg.content,
                                msg.senderId,
                                msg.destinationId
                            )
                        } else {
                            msg.content
                        }
                        val formattedBody = if (com.rescuemesh.utils.AudioVoiceManager.isVoicePayload(displayContent)) {
                            "🎙️ Voice Memo (${com.rescuemesh.utils.AudioVoiceManager.parseVoiceDuration(displayContent)}s) · Tap Chat to play"
                        } else {
                            displayContent
                        }

                        Text(
                            text = formattedBody,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextWhite,
                            fontSize = 15.sp
                        )

                        if (msg.latitude != null && msg.longitude != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            val elev = msg.altitude?.let { " · Elev ${it.toInt()}m" } ?: ""
                            Text(
                                text = "📍 Offline GPS: ${String.format("%.5f, %.5f", msg.latitude, msg.longitude)}$elev",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentMint,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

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
                                val statusIcon = when (msg.deliveryStatus) {
                                    "DELIVERED" -> Icons.Default.DoneAll
                                    "PENDING_STORE_FORWARD" -> Icons.Default.HourglassTop
                                    else -> Icons.Default.Check
                                }
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = msg.deliveryStatus,
                                    tint = if (msg.deliveryStatus == "DELIVERED") AccentMint else AccentLavender,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = msg.deliveryStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSubtle,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Chat",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AccentMint,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable { onNavigateToChat(msg.senderId) }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Inspect Route",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AccentLavender,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Details",
                                    tint = AccentLavender,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) AccentLavender else MeshSurfaceElevated)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) OnAccentLavender else TextMuted
        )
    }
}
