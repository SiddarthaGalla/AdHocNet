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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.domain.models.TransportType
import com.rescuemesh.domain.models.UserDeviceProfile
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.PillButton
import com.rescuemesh.ui.components.SectionHeader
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentProfile: UserDeviceProfile,
    onSaveProfile: (displayName: String, nickname: String) -> Unit,
    onSaveSettings: (defaultTtl: Int, autoAccept: Boolean, transport: TransportType, emergencySound: Boolean) -> Unit,
    onNavigateToDeviceInfo: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var displayName by remember { mutableStateOf(currentProfile.displayName) }
    var nickname by remember { mutableStateOf(currentProfile.nickname) }
    var ttlSlider by remember { mutableFloatStateOf(currentProfile.defaultTtl.toFloat()) }
    var autoAccept by remember { mutableStateOf(currentProfile.autoAcceptConnections) }
    var emergencySound by remember { mutableStateOf(currentProfile.emergencySoundEnabled) }
    var savedFeedback by remember { mutableStateOf(false) }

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
                    text = "✦ Mesh Settings",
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

                IconButton(
                    onClick = onNavigateToDeviceInfo,
                    modifier = Modifier
                        .size(38.dp)
                        .background(MeshSurfaceElevated, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Device Diagnostics",
                        tint = TextWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Settings & Parameters",
                style = MaterialTheme.typography.displayMedium,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Configure routing TTL, connection policies, and responder profile information.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Section 1: User Profile
            SectionHeader(number = 1, title = "Responder Profile")

            MeshCard {
                Text(text = "Display Name", style = MaterialTheme.typography.titleSmall, color = TextWhite)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentLavender,
                        unfocusedBorderColor = MeshBorder,
                        cursorColor = AccentLavender
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(text = "Node Nickname", style = MaterialTheme.typography.titleSmall, color = TextWhite)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentLavender,
                        unfocusedBorderColor = MeshBorder,
                        cursorColor = AccentLavender
                    )
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 2: Mesh Protocol Options
            SectionHeader(number = 2, title = "Multi-Hop & TTL Parameters")

            MeshCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Default Packet TTL",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite
                    )
                    Text(
                        text = "${ttlSlider.toInt()} Hops",
                        style = MaterialTheme.typography.titleMedium,
                        color = AccentMint,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Controls the maximum forwarding horizon before a packet expires.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSubtle
                )

                Slider(
                    value = ttlSlider,
                    onValueChange = { ttlSlider = it },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentMint,
                        activeTrackColor = AccentMint,
                        inactiveTrackColor = MeshSurfaceElevated
                    )
                )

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
                            text = "Auto-Accept Peer Links",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        Text(
                            text = "Automatically form cluster with nearby responders",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSubtle
                        )
                    }
                    Switch(
                        checked = autoAccept,
                        onCheckedChange = { autoAccept = it },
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
                            text = "Emergency Sound Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        Text(
                            text = "Play alarm tone on incoming SOS broadcasts",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSubtle
                        )
                    }
                    Switch(
                        checked = emergencySound,
                        onCheckedChange = { emergencySound = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnAccentMint,
                            checkedTrackColor = AccentMint
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            PillButton(
                text = if (savedFeedback) "Settings Saved! ✓" else "Save All Settings",
                onClick = {
                    onSaveProfile(displayName.trim(), nickname.trim())
                    onSaveSettings(ttlSlider.toInt(), autoAccept, currentProfile.preferredTransport, emergencySound)
                    savedFeedback = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                backgroundColor = if (savedFeedback) AccentMint else AccentLavender,
                textColor = if (savedFeedback) OnAccentMint else OnAccentLavender
            )

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}
