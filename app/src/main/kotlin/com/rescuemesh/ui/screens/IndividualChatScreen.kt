package com.rescuemesh.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.rescuemesh.data.database.MessageEntity
import com.rescuemesh.ui.theme.AccentEmergency
import com.rescuemesh.ui.theme.AccentEmergencyContainer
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
import com.rescuemesh.utils.AudioVoiceManager
import com.rescuemesh.utils.MeshCrypto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndividualChatScreen(
    peerId: String,
    peerName: String,
    peerBattery: Int,
    isDirectlyConnected: Boolean,
    messages: List<MessageEntity>,
    isRecordingVoice: Boolean,
    recordingSeconds: Int,
    playingVoiceMessageId: String?,
    onSendMessage: (content: String) -> Unit,
    onStartVoiceRecord: () -> Boolean,
    onStopAndSendVoice: () -> Unit,
    onCancelVoiceRecord: () -> Unit,
    onTogglePlayVoice: (messageId: String, rawVoiceContent: String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var textInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    val quickResponses = listOf("Safe here", "Need medical assistance", "Location confirmed", "En route to extraction", "Acknowledged")

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceRecord()
        } else {
            Toast.makeText(context, "Microphone permission is required for PTT voice notes.", Toast.LENGTH_SHORT).show()
        }
    }

    // Ensure WhatsApp-like chronological order (oldest at top, newest at bottom)
    val orderedMessages = remember(messages) {
        messages.sortedBy { it.timestamp }
    }

    LaunchedEffect(orderedMessages.size) {
        if (orderedMessages.isNotEmpty()) {
            listState.animateScrollToItem(orderedMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MeshBackground)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MeshSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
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

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = peerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(if (isDirectlyConnected) AccentMint else AccentLavender, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isDirectlyConnected) "Direct Peer" else "Multi-Hop / Offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDirectlyConnected) AccentMint else AccentLavender,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (peerBattery > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "· $peerBattery%",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (peerBattery < 15) AccentEmergency else TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .background(MeshSurfaceElevated, RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = peerId,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    maxLines = 1
                )
            }
        }

        // Messages List (WhatsApp-style unified thread)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🔒 End-to-End Encrypted Ad-Hoc Chat & PTT Voice",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSubtle,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            items(orderedMessages, key = { it.messageId }) { msg ->
                val isMe = !msg.isIncoming
                val isSos = msg.messageType == "EMERGENCY_SOS"

                val decryptedContent = remember(msg.messageId, msg.content) {
                    if (msg.content.startsWith("ENC:")) {
                        MeshCrypto.decryptDirectMessage(msg.content, msg.senderId, msg.destinationId)
                    } else {
                        msg.content
                    }
                }
                val isVoice = msg.messageType == "VOICE_MEMO" || AudioVoiceManager.isVoicePayload(decryptedContent)

                val bubbleColor = when {
                    isSos -> AccentEmergencyContainer
                    isMe -> AccentLavender
                    else -> MeshSurfaceElevated
                }
                val primaryTextColor = when {
                    isSos -> TextWhite
                    isMe -> OnAccentLavender
                    else -> TextWhite
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isMe) 16.dp else 4.dp,
                                    bottomEnd = if (isMe) 4.dp else 16.dp
                                )
                            )
                            .background(bubbleColor)
                            .then(
                                if (isSos) Modifier.border(1.dp, AccentEmergency, RoundedCornerShape(16.dp)) else Modifier
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column {
                            if (isSos) {
                                Text(
                                    text = "🚨 SOS: ${msg.emergencyCategory ?: "EMERGENCY"}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentEmergency
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                            }

                            if (isVoice) {
                                val durationSec = AudioVoiceManager.parseVoiceDuration(decryptedContent)
                                val isPlaying = playingVoiceMessageId == msg.messageId
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onTogglePlayVoice(msg.messageId, decryptedContent) }
                                        .padding(vertical = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(
                                                if (isMe) OnAccentLavender.copy(alpha = 0.16f) else AccentMint.copy(alpha = 0.2f),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                            tint = if (isMe) OnAccentLavender else AccentMint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = null,
                                        tint = primaryTextColor.copy(alpha = 0.85f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isPlaying) "Playing · 0:${String.format("%02d", durationSec)}" else "Voice Memo · 0:${String.format("%02d", durationSec)}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryTextColor
                                    )
                                }
                            } else {
                                Text(
                                    text = decryptedContent,
                                    fontSize = 14.sp,
                                    color = primaryTextColor
                                )
                            }

                            if (msg.latitude != null && msg.longitude != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                val alt = msg.altitude?.let { " · ${it.toInt()}m" } ?: ""
                                Text(
                                    text = "📍 ${String.format("%.4f, %.4f", msg.latitude, msg.longitude)}$alt",
                                    fontSize = 10.sp,
                                    color = if (isMe) OnAccentLavender.copy(alpha = 0.85f) else AccentMint,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(
                                    text = dateFormat.format(Date(msg.timestamp)),
                                    fontSize = 10.sp,
                                    color = if (isMe && !isSos) OnAccentLavender.copy(alpha = 0.72f) else TextSubtle
                                )

                                Spacer(modifier = Modifier.width(5.dp))

                                if (isMe) {
                                    val statusLabel = when (msg.deliveryStatus) {
                                        "DELIVERED" -> "Delivered"
                                        "PENDING_STORE_FORWARD" -> "Queued"
                                        "SENDING" -> "Sending"
                                        else -> "Sent"
                                    }
                                    val icon = when (msg.deliveryStatus) {
                                        "DELIVERED" -> Icons.Default.DoneAll
                                        "PENDING_STORE_FORWARD", "SENDING" -> Icons.Default.HourglassTop
                                        else -> Icons.Default.Check
                                    }
                                    Text(
                                        text = statusLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (msg.deliveryStatus == "DELIVERED") {
                                            if (isSos) AccentMint else OnAccentMint
                                        } else {
                                            primaryTextColor.copy(alpha = 0.78f)
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = msg.deliveryStatus,
                                        tint = if (msg.deliveryStatus == "DELIVERED") {
                                            if (isSos) AccentMint else OnAccentMint
                                        } else {
                                            primaryTextColor
                                        },
                                        modifier = Modifier.size(13.dp)
                                    )
                                } else {
                                    val hopInfo = if (msg.hopCount > 0) " (${msg.hopCount}h)" else ""
                                    Text(
                                        text = "Received$hopInfo",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AccentMint
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.Default.DoneAll,
                                        contentDescription = "Received",
                                        tint = AccentMint,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Quick responses bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickResponses.forEach { qr ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MeshSurfaceElevated)
                        .clickable { onSendMessage(qr) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = qr,
                        fontSize = 11.sp,
                        color = AccentMint
                    )
                }
            }
        }

        // Bottom PTT Recording Overlay OR Standard Text + Mic Input Bar
        if (isRecordingVoice) {
            val infiniteTransition = rememberInfiniteTransition(label = "micPulse")
            val pulseScale by infiniteTransition.animateFloat(
                initialValue = 0.9f,
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(
                    animation = tween(500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "micPulseScale"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AccentEmergencyContainer)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .scale(pulseScale)
                            .background(AccentEmergency, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Recording Voice · 0:${String.format("%02d", recordingSeconds)} / 0:10",
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onCancelVoiceRecord,
                    modifier = Modifier
                        .size(38.dp)
                        .background(MeshSurfaceElevated, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel Voice",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onStopAndSendVoice,
                    modifier = Modifier
                        .size(44.dp)
                        .background(AccentMint, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "Send Voice Note",
                        tint = OnAccentMint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MeshSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message or tap mic...", color = TextSubtle, fontSize = 13.sp) },
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentLavender,
                        unfocusedBorderColor = MeshBorder,
                        cursorColor = AccentLavender,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.width(8.dp))

                // PTT Mic Button
                IconButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            onStartVoiceRecord()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .background(MeshSurfaceElevated, CircleShape)
                        .border(1.dp, MeshBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Record PTT Voice Note",
                        tint = AccentMint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            onSendMessage(textInput.trim())
                            textInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .background(AccentLavender, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send",
                        tint = OnAccentLavender,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
