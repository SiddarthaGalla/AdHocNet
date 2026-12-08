package com.rescuemesh.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.data.database.MessageEntity
import com.rescuemesh.data.database.PeerDeviceEntity
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.ui.components.MeshCard
import com.rescuemesh.ui.components.PillButton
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
import com.rescuemesh.utils.OfflineLocation
import com.rescuemesh.utils.OfflineLocationProvider
import kotlin.math.cos
import kotlin.math.sin

private data class RadarPin(
    val id: String,
    val label: String,
    val isSos: Boolean,
    val distanceMeters: Double,
    val bearingDeg: Double,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val batteryPercent: Int,
    val subtitle: String,
    val peerIdForChat: String?
)

@Composable
fun TacticalRadarScreen(
    selfId: String,
    selfName: String,
    localLocation: OfflineLocation,
    connectedPeers: List<PeerDevice>,
    knownPeers: List<PeerDeviceEntity>,
    emergencyMessages: List<MessageEntity>,
    onRefreshGps: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (peerId: String) -> Unit
) {
    // Max radar range: 500m (with rings 50m, 100m, 250m, 500m) or 2000m (250m, 500m, 1km, 2km)
    var maxRangeMeters by remember { mutableIntStateOf(500) }
    var selectedPin by remember { mutableStateOf<RadarPin?>(null) }

    val ringDistances = if (maxRangeMeters == 500) {
        listOf(50, 100, 250, 500)
    } else {
        listOf(250, 500, 1000, 2000)
    }

    // Build real GPS pins from peers & active SOS beacons
    val baseLat = localLocation.latitude
    val baseLon = localLocation.longitude

    val pins = remember(baseLat, baseLon, connectedPeers, knownPeers, emergencyMessages) {
        val result = mutableListOf<RadarPin>()
        if (baseLat != null && baseLon != null) {
            val peerMap = mutableMapOf<String, PeerDeviceEntity>()
            knownPeers.forEach { peerMap[it.deviceId] = it }

            // Responder pins
            val allResponderIds = (connectedPeers.map { it.deviceId } + knownPeers.map { it.deviceId }).distinct()
            allResponderIds.forEach { devId ->
                if (devId == selfId) return@forEach
                val live = connectedPeers.find { it.deviceId == devId }
                val db = peerMap[devId]
                val lat = live?.latitude ?: db?.latitude
                val lon = live?.longitude ?: db?.longitude
                val alt = live?.altitude ?: db?.altitude
                val name = live?.displayName ?: db?.displayName ?: devId
                val bat = live?.batteryPercent?.takeIf { it > 0 } ?: db?.batteryPercent ?: -1

                if (lat != null && lon != null) {
                    val dist = OfflineLocationProvider.distanceMeters(baseLat, baseLon, lat, lon)
                    val brng = OfflineLocationProvider.bearingDegrees(baseLat, baseLon, lat, lon)
                    result.add(
                        RadarPin(
                            id = "PEER_$devId",
                            label = name,
                            isSos = false,
                            distanceMeters = dist,
                            bearingDeg = brng,
                            latitude = lat,
                            longitude = lon,
                            altitude = alt,
                            batteryPercent = bat,
                            subtitle = if (live != null) "Connected Responder" else "Last Known Peer",
                            peerIdForChat = devId
                        )
                    )
                }
            }

            // Active SOS Distress Beacons with GPS
            emergencyMessages.filter { it.latitude != null && it.longitude != null }
                .distinctBy { "${it.senderId}:${it.emergencyCategory}" }
                .take(10)
                .forEach { sos ->
                    val lat = sos.latitude!!
                    val lon = sos.longitude!!
                    val dist = OfflineLocationProvider.distanceMeters(baseLat, baseLon, lat, lon)
                    val brng = OfflineLocationProvider.bearingDegrees(baseLat, baseLon, lat, lon)
                    result.add(
                        RadarPin(
                            id = "SOS_${sos.messageId}",
                            label = "SOS: ${sos.emergencyCategory ?: "ALERT"}",
                            isSos = true,
                            distanceMeters = dist,
                            bearingDeg = brng,
                            latitude = lat,
                            longitude = lon,
                            altitude = sos.altitude,
                            batteryPercent = -1,
                            subtitle = "${sos.senderName}: ${sos.content}",
                            peerIdForChat = if (sos.senderId != selfId) sos.senderId else null
                        )
                    )
                }
        }
        result
    }

    val peersWithoutGpsCount = connectedPeers.count { p ->
        val db = knownPeers.find { it.deviceId == p.deviceId }
        (p.latitude ?: db?.latitude) == null
    }

    val infiniteTransition = rememberInfiniteTransition(label = "radarSweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepAngle"
    )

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
                text = "✦ Tactical Radar Grid",
                style = MaterialTheme.typography.titleMedium,
                color = AccentMint,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )

            IconButton(
                onClick = onRefreshGps,
                modifier = Modifier
                    .size(38.dp)
                    .background(MeshSurfaceElevated, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh GPS",
                    tint = AccentMint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Offline GPS Lock Telemetry Strip + Range Toggle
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
                    contentDescription = "GPS",
                    tint = if (localLocation.hasFix) AccentMint else AccentLavender,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = localLocation.formatCoordinates(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (localLocation.hasFix) AccentMint else TextMuted,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RangePill(label = "500m", isSelected = maxRangeMeters == 500) { maxRangeMeters = 500 }
                RangePill(label = "2km", isSelected = maxRangeMeters == 2000) { maxRangeMeters = 2000 }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Offline Radar Grid Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MeshSurfaceElevated, RoundedCornerShape(24.dp))
                .padding(10.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(pins, maxRangeMeters) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxRadius = minOf(size.width, size.height) * 0.42f

                            val hit = pins.minByOrNull { pin ->
                                val clampedRatio = (pin.distanceMeters / maxRangeMeters.toDouble()).coerceIn(0.06, 1.0).toFloat()
                                val r = maxRadius * clampedRatio
                                val rad = Math.toRadians(pin.bearingDeg - 90.0)
                                val px = cx + (r * cos(rad)).toFloat()
                                val py = cy + (r * sin(rad)).toFloat()
                                (offset - Offset(px, py)).getDistance()
                            }

                            if (hit != null) {
                                val clampedRatio = (hit.distanceMeters / maxRangeMeters.toDouble()).coerceIn(0.06, 1.0).toFloat()
                                val r = maxRadius * clampedRatio
                                val rad = Math.toRadians(hit.bearingDeg - 90.0)
                                val px = cx + (r * cos(rad)).toFloat()
                                val py = cy + (r * sin(rad)).toFloat()
                                if ((offset - Offset(px, py)).getDistance() < 32.dp.toPx()) {
                                    selectedPin = hit
                                }
                            }
                        }
                    }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxRadius = minOf(size.width, size.height) * 0.42f

                // Crosshairs
                drawLine(
                    color = MeshBorder.copy(alpha = 0.7f),
                    start = Offset(cx - maxRadius, cy),
                    end = Offset(cx + maxRadius, cy),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = MeshBorder.copy(alpha = 0.7f),
                    start = Offset(cx, cy - maxRadius),
                    end = Offset(cx, cy + maxRadius),
                    strokeWidth = 1.dp.toPx()
                )

                val ringLabelPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(180, 155, 161, 174)
                    textSize = 10.sp.toPx()
                    textAlign = android.graphics.Paint.Align.LEFT
                }

                // Concentric Distance Rings (50m, 100m, 250m, 500m)
                ringDistances.forEach { dist ->
                    val ratio = dist.toFloat() / maxRangeMeters.toFloat()
                    val r = maxRadius * ratio
                    drawCircle(
                        color = AccentMint.copy(alpha = 0.25f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = if (dist == maxRangeMeters) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )
                    val label = if (dist >= 1000) "${dist / 1000}km" else "${dist}m"
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        cx + 4.dp.toPx(),
                        cy - r + 11.dp.toPx(),
                        ringLabelPaint
                    )
                }

                // Compass Labels (N, E, S, W)
                val compassPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(210, 198, 181, 232)
                    textSize = 11.sp.toPx()
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                }
                drawContext.canvas.nativeCanvas.drawText("N", cx, cy - maxRadius - 6.dp.toPx(), compassPaint)
                drawContext.canvas.nativeCanvas.drawText("S", cx, cy + maxRadius + 14.dp.toPx(), compassPaint)
                drawContext.canvas.nativeCanvas.drawText("E", cx + maxRadius + 10.dp.toPx(), cy + 4.dp.toPx(), compassPaint)
                drawContext.canvas.nativeCanvas.drawText("W", cx - maxRadius - 10.dp.toPx(), cy + 4.dp.toPx(), compassPaint)

                // Animated Radar Sweep Beam
                val sweepRad = Math.toRadians((sweepAngle - 90f).toDouble())
                val beamEnd = Offset(
                    cx + (maxRadius * cos(sweepRad)).toFloat(),
                    cy + (maxRadius * sin(sweepRad)).toFloat()
                )
                drawLine(
                    color = AccentMint.copy(alpha = 0.55f),
                    start = Offset(cx, cy),
                    end = beamEnd,
                    strokeWidth = 2.dp.toPx()
                )

                // Plot Live GPS Pins
                val pinTextPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 10.sp.toPx()
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                }

                pins.forEach { pin ->
                    val ratio = (pin.distanceMeters / maxRangeMeters.toDouble()).coerceIn(0.08, 1.0).toFloat()
                    val r = maxRadius * ratio
                    val rad = Math.toRadians(pin.bearingDeg - 90.0)
                    val px = cx + (r * cos(rad)).toFloat()
                    val py = cy + (r * sin(rad)).toFloat()
                    val pos = Offset(px, py)

                    val pinColor = if (pin.isSos) AccentEmergency else AccentMint
                    drawCircle(
                        color = pinColor.copy(alpha = 0.25f),
                        radius = 15.dp.toPx(),
                        center = pos
                    )
                    drawCircle(
                        color = pinColor,
                        radius = 8.dp.toPx(),
                        center = pos
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 8.dp.toPx(),
                        center = pos,
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    val distLabel = if (pin.distanceMeters >= 1000) {
                        String.format("%.1fkm", pin.distanceMeters / 1000.0)
                    } else {
                        "${pin.distanceMeters.toInt()}m"
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        "${pin.label.take(10)} ($distLabel)",
                        px,
                        py + 18.dp.toPx(),
                        pinTextPaint
                    )
                }

                // Center Local Device Marker
                drawCircle(
                    color = AccentLavender,
                    radius = 9.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White,
                    radius = 9.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Legend Top Left
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RadarLegendDot(AccentLavender, "You")
                RadarLegendDot(AccentMint, "Responder")
                RadarLegendDot(AccentEmergency, "SOS Beacon")
            }

            // Count Badge Bottom Right
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .background(MeshBackground.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${pins.size} GPS Pins",
                    fontSize = 10.sp,
                    color = AccentMint,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Pin Detail or Radar Status Card
        val currentPin = selectedPin
        if (currentPin != null) {
            MeshCard(
                borderColor = if (currentPin.isSos) AccentEmergency else MeshBorder
            ) {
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (currentPin.isSos) Icons.Default.Warning else Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = if (currentPin.isSos) AccentEmergency else AccentMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = currentPin.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        val bearingStr = "${currentPin.bearingDeg.toInt()}° ${OfflineLocationProvider.compassCardinal(currentPin.bearingDeg)}"
                        val distStr = if (currentPin.distanceMeters >= 1000) String.format("%.2f km", currentPin.distanceMeters / 1000.0) else "${currentPin.distanceMeters.toInt()} m"
                        val elevStr = currentPin.altitude?.let { " · Elev ${it.toInt()}m" } ?: ""
                        Text(
                            text = "Dist: $distStr · Bearing: $bearingStr$elevStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (currentPin.isSos) AccentEmergency else AccentMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentPin.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (currentPin.peerIdForChat != null) {
                        PillButton(
                            text = "Chat",
                            onClick = { onNavigateToChat(currentPin.peerIdForChat) },
                            backgroundColor = AccentLavender,
                            textColor = OnAccentLavender
                        )
                    }
                }
            }
        } else {
            MeshCard {
                Text(
                    text = if (!localLocation.hasFix) {
                        "Acquiring offline GPS satellite lock... Move near a window or outdoors for live coordinates."
                    } else if (pins.isEmpty()) {
                        "GPS locked ($selfName). Waiting for peers or SOS beacons to transmit GPS coordinates ($peersWithoutGpsCount connected without GPS fix yet)."
                    } else {
                        "Showing ${pins.size} live offline GPS pin(s). Tap any responder or SOS pin on the radar to inspect distance and bearing."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun RangePill(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) AccentMint else MeshSurfaceElevated)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) OnAccentMint else TextMuted
        )
    }
}

@Composable
private fun RadarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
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
