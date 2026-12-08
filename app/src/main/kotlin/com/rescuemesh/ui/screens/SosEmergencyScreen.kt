package com.rescuemesh.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.domain.models.EmergencyCategory
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.PillButton
import com.rescuemesh.ui.theme.AccentEmergency
import com.rescuemesh.ui.theme.AccentEmergencyContainer
import com.rescuemesh.ui.theme.AccentMint
import com.rescuemesh.ui.theme.MeshBackground
import com.rescuemesh.ui.theme.MeshBorder
import com.rescuemesh.ui.theme.MeshSurfaceElevated
import com.rescuemesh.ui.theme.TextMuted
import com.rescuemesh.ui.theme.TextSubtle
import com.rescuemesh.ui.theme.TextWhite
import com.rescuemesh.utils.OfflineLocation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SosEmergencyScreen(
    localLocation: OfflineLocation,
    onRefreshGps: () -> Unit,
    onBroadcastSos: (category: String, note: String) -> Unit,
    onNavigateBack: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(EmergencyCategory.MEDICAL) }
    var emergencyNote by remember { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sosPulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MeshBackground)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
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

            Box(
                modifier = Modifier
                    .background(AccentEmergency.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    .border(1.dp, AccentEmergency, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "EMERGENCY BROADCAST",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentEmergency
                )
            }

            Box(modifier = Modifier.size(38.dp))
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Broadcast Emergency SOS",
            style = MaterialTheme.typography.displayMedium,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            color = TextWhite,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "SOS broadcasts are propagated through every connected peer and relay across the ad-hoc mesh with high priority.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Offline GPS Telemetry Card (auto-attached to SOS without internet)
        MeshCard(
            borderColor = if (localLocation.hasFix) AccentMint.copy(alpha = 0.6f) else MeshBorder
        ) {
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
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = "Offline GPS",
                        tint = if (localLocation.hasFix) AccentMint else AccentEmergency,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (localLocation.hasFix) "Offline GPS Locked (Auto-Attached)" else "Acquiring Offline GPS Satellites...",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detailText = if (localLocation.hasFix && localLocation.latitude != null && localLocation.longitude != null) {
                            val elev = localLocation.altitudeMeters?.let { " · Elev: ${it.toInt()}m" } ?: ""
                            val acc = localLocation.accuracyMeters?.let { " (±${it.toInt()}m)" } ?: ""
                            "${String.format("%.5f, %.5f", localLocation.latitude, localLocation.longitude)}$elev$acc"
                        } else {
                            "Works 100% offline via hardware GPS without internet"
                        }
                        Text(
                            text = detailText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (localLocation.hasFix) AccentMint else TextSubtle,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onRefreshGps,
                    modifier = Modifier
                        .size(34.dp)
                        .background(MeshSurfaceElevated, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh GPS",
                        tint = AccentMint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Center Pulsing SOS Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(AccentEmergency)
                    .border(4.dp, Color.White, CircleShape)
                    .clickable { showConfirmDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SOS",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = "TAP TO TRIGGER",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Category Selection
        Text(
            text = "Select Emergency Category",
            style = MaterialTheme.typography.headlineSmall,
            color = TextWhite,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(12.dp))

        EmergencyCategory.values().forEach { cat ->
            val isSelected = selectedCategory == cat
            MeshCard(
                backgroundColor = if (isSelected) AccentEmergencyContainer else MeshSurfaceElevated,
                borderColor = if (isSelected) AccentEmergency else MeshBorder,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .clickable { selectedCategory = cat }
            ) {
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
                        Text(text = cat.icon, fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Code: ${cat.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) AccentEmergency else TextSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) AccentEmergency else Color.Transparent)
                            .border(2.dp, if (isSelected) AccentEmergency else TextSubtle, CircleShape)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Emergency Note Input
        Text(
            text = "Emergency Situation Note (Optional)",
            style = MaterialTheme.typography.titleMedium,
            color = TextWhite
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = emergencyNote,
            onValueChange = { emergencyNote = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("e.g. 2 victims injured at building 4 collapse, need stretcher.", color = TextSubtle) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentEmergency,
                unfocusedBorderColor = MeshBorder,
                cursorColor = AccentEmergency
            ),
            maxLines = 3
        )

        Spacer(modifier = Modifier.height(28.dp))

        PillButton(
            text = "Broadcast ${selectedCategory.label} SOS",
            onClick = { showConfirmDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            backgroundColor = AccentEmergency,
            textColor = Color.White
        )

        Spacer(modifier = Modifier.height(40.dp))
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = {
                Text(
                    text = "Confirm Emergency SOS Broadcast",
                    color = AccentEmergency,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val gpsConfirm = if (localLocation.hasFix) {
                    "\n\nAttached Offline GPS: ${localLocation.formatCoordinates()}"
                } else {
                    "\n\n(No GPS fix yet — alert will broadcast without coordinates)"
                }
                Text(
                    text = "This will broadcast a high-priority ${selectedCategory.label} alert across all physical devices in the mesh with vibration and emergency alarms.$gpsConfirm\n\nProceed?",
                    color = TextWhite
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        onBroadcastSos(
                            selectedCategory.name,
                            emergencyNote.ifBlank { "EMERGENCY ALERT: ${selectedCategory.label}" }
                        )
                        onNavigateBack()
                    }
                ) {
                    Text("BROADCAST SOS", color = AccentEmergency, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            },
            containerColor = MeshSurfaceElevated
        )
    }
}
