package com.rescuemesh.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.ui.theme.AccentEmergency
import com.rescuemesh.ui.theme.AccentLavender
import com.rescuemesh.ui.theme.MeshBorder
import com.rescuemesh.ui.theme.MeshSurface
import com.rescuemesh.ui.theme.OnAccentLavender
import com.rescuemesh.ui.theme.TextMuted
import com.rescuemesh.ui.theme.TextSubtle
import com.rescuemesh.ui.theme.TextWhite

enum class ScreenTab {
    HOME,
    NEARBY,
    SOS_ACTION,
    MESSAGES,
    TOPOLOGY_ANALYTICS
}

@Composable
fun FloatingDockBottomNav(
    currentTab: ScreenTab,
    onTabSelected: (ScreenTab) -> Unit,
    modifier: Modifier = Modifier,
    hasEmergencyActive: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Dock Background Pill
        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(MeshSurface)
                .border(1.dp, MeshBorder, RoundedCornerShape(32.dp))
                .padding(horizontal = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tab 1: Home
                NavIconItem(
                    icon = Icons.Default.Home,
                    contentDescription = "Home",
                    isSelected = currentTab == ScreenTab.HOME,
                    onClick = { onTabSelected(ScreenTab.HOME) }
                )

                // Tab 2: Nearby Peers
                NavIconItem(
                    icon = Icons.Default.WifiFind,
                    contentDescription = "Nearby",
                    isSelected = currentTab == ScreenTab.NEARBY,
                    onClick = { onTabSelected(ScreenTab.NEARBY) }
                )

                // Spacer for Center Action Button
                Box(modifier = Modifier.size(52.dp))

                // Tab 4: Messages
                NavIconItem(
                    icon = Icons.Default.ChatBubbleOutline,
                    contentDescription = "Messages",
                    isSelected = currentTab == ScreenTab.MESSAGES,
                    onClick = { onTabSelected(ScreenTab.MESSAGES) }
                )

                // Tab 5: Topology & Analytics
                NavIconItem(
                    icon = Icons.Default.Hub,
                    contentDescription = "Topology",
                    isSelected = currentTab == ScreenTab.TOPOLOGY_ANALYTICS,
                    onClick = { onTabSelected(ScreenTab.TOPOLOGY_ANALYTICS) }
                )
            }
        }

        // Center Floating Action Button (Elevated Lavender Pill/Circle with Star / SOS)
        Box(
            modifier = Modifier
                .offset(y = (-6).dp)
                .size(54.dp)
                .clip(CircleShape)
                .background(if (hasEmergencyActive) AccentEmergency else AccentLavender)
                .clickable { onTabSelected(ScreenTab.SOS_ACTION) }
                .border(2.dp, if (hasEmergencyActive) Color.White else MeshBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "✦",
                fontSize = 24.sp,
                color = if (hasEmergencyActive) Color.White else OnAccentLavender
            )
        }
    }
}

@Composable
private fun NavIconItem(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isSelected) TextWhite else TextSubtle,
            modifier = Modifier.size(22.dp)
        )
    }
}
