package com.rescuemesh.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.PillButton
import com.rescuemesh.ui.theme.AccentEmergency
import com.rescuemesh.ui.theme.AccentLavender
import com.rescuemesh.ui.theme.AccentMint
import com.rescuemesh.ui.theme.MeshBackground
import com.rescuemesh.ui.theme.MeshBorder
import com.rescuemesh.ui.theme.OnAccentLavender
import com.rescuemesh.ui.theme.TextMuted
import com.rescuemesh.ui.theme.TextSubtle
import com.rescuemesh.ui.theme.TextWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceSetupScreen(
    initialDeviceId: String,
    initialDisplayName: String,
    initialNickname: String,
    currentBattery: Int,
    onSaveSetup: (displayName: String, nickname: String) -> Unit
) {
    var displayName by remember { mutableStateOf(initialDisplayName) }
    var nickname by remember { mutableStateOf(initialNickname) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MeshBackground)
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Comfortable top margin below safeDrawingPadding
        Spacer(modifier = Modifier.height(24.dp))

        // 1. Sleek Layered RescueMesh Radar Logo
        Box(
            modifier = Modifier
                .size(76.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(AccentLavender.copy(alpha = 0.35f), Color.Transparent)
                    ),
                    CircleShape
                )
                .border(1.5.dp, AccentLavender.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(AccentLavender, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WifiTethering,
                    contentDescription = "RescueMesh Logo",
                    tint = OnAccentLavender,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Brand Title & Tagline
        Text(
            text = "RescueMesh",
            style = MaterialTheme.typography.headlineLarge,
            fontSize = 28.sp,
            color = TextWhite,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Off-Grid Ad-Hoc Emergency Network",
            style = MaterialTheme.typography.bodyMedium,
            color = AccentMint,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(28.dp))

        // 2. Credentials Entry Card (Directly Below Logo)
        MeshCard {
            Text(
                text = "Responder Identity",
                style = MaterialTheme.typography.titleMedium,
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Set your credentials so nearby mesh nodes can identify you.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Display Name Field
            Text(
                text = "Display Name / Callsign",
                style = MaterialTheme.typography.bodySmall,
                color = TextWhite,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it; errorMessage = null },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("e.g. Dr. Sarah Jenkins (EMT)", color = TextSubtle, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Name",
                        tint = AccentLavender,
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentLavender,
                    unfocusedBorderColor = MeshBorder,
                    cursorColor = AccentLavender,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Mesh Nickname Field
            Text(
                text = "Mesh Nickname (Short Tag)",
                style = MaterialTheme.typography.bodySmall,
                color = TextWhite,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it; errorMessage = null },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("e.g. Alpha-HQ", color = TextSubtle, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Tag",
                        tint = AccentMint,
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentLavender,
                    unfocusedBorderColor = MeshBorder,
                    cursorColor = AccentLavender,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                shape = RoundedCornerShape(14.dp)
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = AccentEmergency,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Compact Hardware Node Info (No password/cloud needed)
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
                        text = "Assigned Node ID",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSubtle
                    )
                    Text(
                        text = initialDeviceId,
                        style = MaterialTheme.typography.titleMedium,
                        color = AccentMint,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.BatteryFull,
                        contentDescription = "Battery",
                        tint = AccentMint,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$currentBattery%",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(AccentMint.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "ONLINE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentMint
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 4. Join Action Button
        PillButton(
            text = "Join Rescue Mesh Network",
            onClick = {
                if (displayName.isBlank() || nickname.isBlank()) {
                    errorMessage = "Please enter both display name and nickname."
                } else {
                    onSaveSetup(displayName.trim(), nickname.trim())
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            backgroundColor = AccentLavender,
            textColor = OnAccentLavender,
            icon = {
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = null,
                    tint = OnAccentLavender,
                    modifier = Modifier.size(18.dp)
                )
            }
        )

        Spacer(modifier = Modifier.height(36.dp))
    }
}