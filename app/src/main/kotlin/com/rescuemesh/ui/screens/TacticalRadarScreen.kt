package com.rescuemesh.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.rescuemesh.ui.theme.AccentEmergencyContainer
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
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
    headingDegrees: Float,
    connectedPeers: List<PeerDevice>,
    knownPeers: List<PeerDeviceEntity>,
    emergencyMessages: List<MessageEntity>,
    onStartTracking: () -> Unit,
    onStopTracking: () -> Unit,
    onRefreshGps: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (peerId: String) -> Unit
) {
    // 0 = Auto-scale to fit live peers smoothly, else fixed meters (50, 500, 2000)
    var selectedRangeMode by remember { mutableIntStateOf(0) }
    // true = Find My (Heading-Up, top = phone facing direction), false = Google Maps (North-Up + FOV beam)
    var isHeadingUpMode by remember { mutableStateOf(true) }
    var selectedPinId by remember { mutableStateOf<String?>(null) }

    // Breadcrumb trail of recent self positions for visual movement feedback
    val breadcrumbTrail = remember { mutableStateListOf<Pair<Double, Double>>() }

    // Start live GPS + Compass sensor while on radar; stop compass when exiting
    DisposableEffect(Unit) {
        onStartTracking()
        onDispose {
            onStopTracking()
        }
    }

    // Periodically refresh and broadcast live GPS beacon while watching radar (every 3.5s)
    LaunchedEffect(Unit) {
        while (isActive) {
            onRefreshGps()
            delay(3500L)
        }
    }

    // Append movement breadcrumbs whenever user moves >= 1.5 meters
    LaunchedEffect(localLocation.latitude, localLocation.longitude) {
        val lat = localLocation.latitude
        val lon = localLocation.longitude
        if (localLocation.hasFix && lat != null && lon != null) {
            val last = breadcrumbTrail.lastOrNull()
            if (last == null || OfflineLocationProvider.distanceMeters(last.first, last.second, lat, lon) >= 1.5) {
                breadcrumbTrail.add(lat to lon)
                if (breadcrumbTrail.size > 15) {
                    breadcrumbTrail.removeAt(0)
                }
            }
        }
    }

    // Smooth continuous heading accumulator so 359° -> 0° never spins backwards
    var continuousHeading by remember { mutableFloatStateOf(headingDegrees) }
    LaunchedEffect(headingDegrees) {
        var delta = (headingDegrees - (continuousHeading % 360f))
        while (delta > 180f) delta -= 360f
        while (delta < -180f) delta += 360f
        continuousHeading += delta
    }
    val animatedHeading by animateFloatAsState(
        targetValue = continuousHeading,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
        label = "compassHeading"
    )
    val displayAzimuth = ((animatedHeading % 360f) + 360f) % 360f

    val baseLat = localLocation.latitude
    val baseLon = localLocation.longitude

    val pins = remember(baseLat, baseLon, connectedPeers, knownPeers, emergencyMessages) {
        val result = mutableListOf<RadarPin>()
        if (baseLat != null && baseLon != null) {
            val peerMap = mutableMapOf<String, PeerDeviceEntity>()
            knownPeers.forEach { peerMap[it.deviceId] = it }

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

    // Dynamic maxRangeMeters calculation for Auto vs Fixed presets
    val maxRangeMeters = remember(selectedRangeMode, pins) {
        if (selectedRangeMode > 0) {
            selectedRangeMode
        } else {
            val maxDist = pins.maxOfOrNull { it.distanceMeters } ?: 0.0
            when {
                maxDist <= 20.0 -> 25
                maxDist <= 45.0 -> 50
                maxDist <= 90.0 -> 100
                maxDist <= 220.0 -> 250
                maxDist <= 460.0 -> 500
                maxDist <= 950.0 -> 1000
                else -> 2000
            }
        }
    }

    val ringDistances = remember(maxRangeMeters) {
        when (maxRangeMeters) {
            25 -> listOf(5, 10, 15, 25)
            50 -> listOf(10, 25, 35, 50)
            100 -> listOf(25, 50, 75, 100)
            250 -> listOf(50, 100, 175, 250)
            500 -> listOf(50, 100, 250, 500)
            1000 -> listOf(100, 250, 500, 1000)
            else -> listOf(250, 500, 1000, 2000)
        }
    }

    val activeSelectedPin = pins.find { it.id == selectedPinId } ?: pins.firstOrNull()
    val peersWithoutGpsCount = connectedPeers.count { p ->
        val db = knownPeers.find { it.deviceId == p.deviceId }
        (p.latitude ?: db?.latitude) == null
    }

    val infiniteTransition = rememberInfiniteTransition(label = "radarPulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseProgress"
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
                text = if (isHeadingUpMode) "✦ Find My Mesh Radar" else "✦ Tactical Map Radar",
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

        Spacer(modifier = Modifier.height(10.dp))

        // Offline GPS Lock + Compass Azimuth Readout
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
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                val speedText = if (localLocation.speedMps > 0.3f) {
                    " · ${String.format("%.1f", localLocation.speedMps)} m/s"
                } else ""
                Text(
                    text = "${localLocation.formatCoordinates()}$speedText",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (localLocation.hasFix) AccentMint else TextMuted,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Live Phone Compass Readout Pill
            Box(
                modifier = Modifier
                    .background(MeshSurfaceElevated, RoundedCornerShape(12.dp))
                    .border(1.dp, MeshBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${displayAzimuth.toInt()}° ${OfflineLocationProvider.compassCardinal(displayAzimuth.toDouble())}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentLavender,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Controls Row: Mode Toggle (Find My vs North-Up) + Zoom Presets (Auto, 50m, 500m, 2km)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RangePill(
                label = if (isHeadingUpMode) "🧭 Find My" else "🗺️ North-Up",
                isSelected = true,
                selectedBg = AccentLavender,
                selectedText = OnAccentLavender
            ) {
                isHeadingUpMode = !isHeadingUpMode
            }

            Spacer(modifier = Modifier.width(4.dp))

            RangePill("Auto", selectedRangeMode == 0) { selectedRangeMode = 0 }
            RangePill("50m", selectedRangeMode == 50) { selectedRangeMode = 50 }
            RangePill("500m", selectedRangeMode == 500) { selectedRangeMode = 500 }
            RangePill("2km", selectedRangeMode == 2000) { selectedRangeMode = 2000 }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Apple Find My / Google Maps Style Precision Live Radar Canvas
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
                    .pointerInput(pins, maxRangeMeters, isHeadingUpMode, displayAzimuth) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxRadius = minOf(size.width, size.height) * 0.42f
                            val rotationOffset = if (isHeadingUpMode) displayAzimuth.toDouble() else 0.0

                            val hit = pins.minByOrNull { pin ->
                                val ratio = (pin.distanceMeters / maxRangeMeters.toDouble()).coerceIn(0.06, 1.0).toFloat()
                                val r = maxRadius * ratio
                                val visualAngleDeg = pin.bearingDeg - rotationOffset
                                val rad = Math.toRadians(visualAngleDeg - 90.0)
                                val px = cx + (r * cos(rad)).toFloat()
                                val py = cy + (r * sin(rad)).toFloat()
                                (offset - Offset(px, py)).getDistance()
                            }

                            if (hit != null) {
                                val ratio = (hit.distanceMeters / maxRangeMeters.toDouble()).coerceIn(0.06, 1.0).toFloat()
                                val r = maxRadius * ratio
                                val visualAngleDeg = hit.bearingDeg - rotationOffset
                                val rad = Math.toRadians(visualAngleDeg - 90.0)
                                val px = cx + (r * cos(rad)).toFloat()
                                val py = cy + (r * sin(rad)).toFloat()
                                if ((offset - Offset(px, py)).getDistance() < 34.dp.toPx()) {
                                    selectedPinId = hit.id
                                }
                            }
                        }
                    }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxRadius = minOf(size.width, size.height) * 0.42f
                val rotationOffset = if (isHeadingUpMode) displayAzimuth.toDouble() else 0.0

                // 1. Directional Vision Cone (Google Maps blue/mint beam or Find My forward cone)
                val coneCenterScreenAngleDeg = if (isHeadingUpMode) -90f else (displayAzimuth - 90f)
                drawArc(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentMint.copy(alpha = 0.28f),
                            AccentMint.copy(alpha = 0.02f)
                        ),
                        center = Offset(cx, cy),
                        radius = maxRadius * 0.72f
                    ),
                    startAngle = coneCenterScreenAngleDeg - 26f,
                    sweepAngle = 52f,
                    useCenter = true,
                    topLeft = Offset(cx - maxRadius * 0.72f, cy - maxRadius * 0.72f),
                    size = Size(maxRadius * 1.44f, maxRadius * 1.44f)
                )

                // 2. GPS Accuracy Halo around center user dot
                val accMeters = localLocation.accuracyMeters ?: 12f
                val accRadiusPx = ((accMeters / maxRangeMeters.toFloat()) * maxRadius).coerceIn(14.dp.toPx(), maxRadius * 0.35f)
                drawCircle(
                    color = AccentLavender.copy(alpha = 0.14f),
                    radius = accRadiusPx,
                    center = Offset(cx, cy)
                )

                // 3. Rotating Crosshairs & Compass Points (N, E, S, W)
                val cardinalPoints = listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0)
                val compassPaint = android.graphics.Paint().apply {
                    textSize = 11.sp.toPx()
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                }
                cardinalPoints.forEach { (dir, absDeg) ->
                    val screenDeg = absDeg - rotationOffset - 90.0
                    val rad = Math.toRadians(screenDeg)
                    val edgeX = cx + (maxRadius * cos(rad)).toFloat()
                    val edgeY = cy + (maxRadius * sin(rad)).toFloat()
                    drawLine(
                        color = if (dir == "N") AccentEmergency.copy(alpha = 0.4f) else MeshBorder.copy(alpha = 0.6f),
                        start = Offset(cx, cy),
                        end = Offset(edgeX, edgeY),
                        strokeWidth = 1.dp.toPx()
                    )
                    compassPaint.color = if (dir == "N") android.graphics.Color.rgb(255, 110, 110) else android.graphics.Color.argb(210, 198, 181, 232)
                    val labelX = cx + ((maxRadius + 13.dp.toPx()) * cos(rad)).toFloat()
                    val labelY = cy + ((maxRadius + 13.dp.toPx()) * sin(rad)).toFloat() + 4.dp.toPx()
                    drawContext.canvas.nativeCanvas.drawText(dir, labelX, labelY, compassPaint)
                }

                // 4. Concentric Distance Rings
                val ringLabelPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(185, 155, 161, 174)
                    textSize = 10.sp.toPx()
                    textAlign = android.graphics.Paint.Align.LEFT
                }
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

                // 5. Walking Breadcrumb Trail (recent positions relative to current GPS)
                if (baseLat != null && baseLon != null && breadcrumbTrail.size > 1) {
                    breadcrumbTrail.dropLast(1).forEachIndexed { idx, (bLat, bLon) ->
                        val bDist = OfflineLocationProvider.distanceMeters(baseLat, baseLon, bLat, bLon)
                        if (bDist <= maxRangeMeters) {
                            val bBrng = OfflineLocationProvider.bearingDegrees(baseLat, baseLon, bLat, bLon)
                            val bRatio = (bDist / maxRangeMeters.toDouble()).toFloat()
                            val r = maxRadius * bRatio
                            val rad = Math.toRadians((bBrng - rotationOffset) - 90.0)
                            val bx = cx + (r * cos(rad)).toFloat()
                            val by = cy + (r * sin(rad)).toFloat()
                            val alpha = 0.15f + (idx.toFloat() / breadcrumbTrail.size) * 0.45f
                            drawCircle(
                                color = AccentLavender.copy(alpha = alpha),
                                radius = 3.dp.toPx(),
                                center = Offset(bx, by)
                            )
                        }
                    }
                }

                // 6. Plot Live Responder & SOS Pins
                val pinTextPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 10.sp.toPx()
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                }

                pins.forEach { pin ->
                    val isOutOfRange = pin.distanceMeters > maxRangeMeters
                    val ratio = (pin.distanceMeters / maxRangeMeters.toDouble()).coerceIn(0.06, 1.0).toFloat()
                    val r = maxRadius * ratio
                    val visualAngleDeg = pin.bearingDeg - rotationOffset
                    val rad = Math.toRadians(visualAngleDeg - 90.0)
                    val px = cx + (r * cos(rad)).toFloat()
                    val py = cy + (r * sin(rad)).toFloat()
                    val pos = Offset(px, py)

                    val isSelected = activeSelectedPin?.id == pin.id
                    val isAligned = isHeadingUpMode && abs(OfflineLocationProvider.relativeBearingDegrees(displayAzimuth, pin.bearingDeg)) <= 14.0
                    val pinColor = when {
                        pin.isSos -> AccentEmergency
                        isAligned -> AccentMint
                        else -> AccentLavender
                    }

                    // Guide line from center to selected pin
                    if (isSelected) {
                        drawLine(
                            color = pinColor.copy(alpha = 0.6f),
                            start = Offset(cx, cy),
                            end = pos,
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), pulseProgress * 14f)
                        )
                    }

                    // Expanding pulse on SOS or selected pin
                    if (pin.isSos || isSelected) {
                        drawCircle(
                            color = pinColor.copy(alpha = (1f - pulseProgress) * 0.55f),
                            radius = 10.dp.toPx() + pulseProgress * 14.dp.toPx(),
                            center = pos,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }

                    drawCircle(
                        color = pinColor.copy(alpha = 0.25f),
                        radius = if (isSelected) 16.dp.toPx() else 13.dp.toPx(),
                        center = pos
                    )
                    drawCircle(
                        color = pinColor,
                        radius = if (isSelected) 9.dp.toPx() else 7.5.dp.toPx(),
                        center = pos
                    )
                    drawCircle(
                        color = Color.White,
                        radius = if (isSelected) 9.dp.toPx() else 7.5.dp.toPx(),
                        center = pos,
                        style = Stroke(width = if (isSelected) 2.dp.toPx() else 1.5.dp.toPx())
                    )

                    val distLabel = if (pin.distanceMeters >= 1000) {
                        String.format("%.1fkm", pin.distanceMeters / 1000.0)
                    } else {
                        "${pin.distanceMeters.toInt()}m"
                    }
                    val prefix = if (isOutOfRange) "↗ " else ""
                    drawContext.canvas.nativeCanvas.drawText(
                        "$prefix${pin.label.take(9)} ($distLabel)",
                        px,
                        py + 19.dp.toPx(),
                        pinTextPaint
                    )
                }

                // 7. Center Local Device Directional Arrow ("You")
                val selfRadius = 10.dp.toPx()
                drawCircle(
                    color = AccentLavender,
                    radius = selfRadius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White,
                    radius = selfRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Small heading chevron tip pointing in cone direction
                val tipRad = Math.toRadians(coneCenterScreenAngleDeg.toDouble())
                val tipDist = selfRadius + 6.dp.toPx()
                val tipPos = Offset(cx + (tipDist * cos(tipRad)).toFloat(), cy + (tipDist * sin(tipRad)).toFloat())
                val leftWing = Offset(
                    cx + ((selfRadius + 1.dp.toPx()) * cos(tipRad - 0.35)).toFloat(),
                    cy + ((selfRadius + 1.dp.toPx()) * sin(tipRad - 0.35)).toFloat()
                )
                val rightWing = Offset(
                    cx + ((selfRadius + 1.dp.toPx()) * cos(tipRad + 0.35)).toFloat(),
                    cy + ((selfRadius + 1.dp.toPx()) * sin(tipRad + 0.35)).toFloat()
                )
                val arrowPath = Path().apply {
                    moveTo(tipPos.x, tipPos.y)
                    lineTo(leftWing.x, leftWing.y)
                    lineTo(rightWing.x, rightWing.y)
                    close()
                }
                drawPath(arrowPath, color = AccentMint)
            }

            // Legend Top Left
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RadarLegendDot(AccentLavender, "You")
                RadarLegendDot(AccentMint, "Aligned/Peer")
                RadarLegendDot(AccentEmergency, "SOS")
            }

            // Precision Find-My Live Guidance Pill Top Right
            if (activeSelectedPin != null && isHeadingUpMode) {
                val relDeg = OfflineLocationProvider.relativeBearingDegrees(displayAzimuth, activeSelectedPin.bearingDeg)
                val aligned = abs(relDeg) <= 14.0
                val distStr = if (activeSelectedPin.distanceMeters >= 1000) {
                    String.format("%.1fkm", activeSelectedPin.distanceMeters / 1000.0)
                } else {
                    "${activeSelectedPin.distanceMeters.toInt()}m"
                }
                val guideLabel = when {
                    aligned -> "↑ AHEAD · $distStr"
                    abs(relDeg) >= 145.0 -> "↓ BEHIND · $distStr"
                    relDeg > 0 -> "↱ RIGHT ${relDeg.toInt()}° · $distStr"
                    else -> "↰ LEFT ${abs(relDeg).toInt()}° · $distStr"
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(
                            if (aligned) AccentMint else MeshBackground.copy(alpha = 0.88f),
                            RoundedCornerShape(12.dp)
                        )
                        .border(1.dp, if (aligned) AccentMint else MeshBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = guideLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (aligned) OnAccentMint else TextWhite,
                        maxLines = 1
                    )
                }
            }

            // Bottom Right Range + Pin Count Badge
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .background(MeshBackground.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                val rangeStr = if (maxRangeMeters >= 1000) "${maxRangeMeters / 1000}km" else "${maxRangeMeters}m"
                Text(
                    text = "Ring: $rangeStr · ${pins.size} Pins",
                    fontSize = 10.sp,
                    color = AccentMint,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pin Detail or Radar Status Card
        if (activeSelectedPin != null) {
            val relDeg = OfflineLocationProvider.relativeBearingDegrees(displayAzimuth, activeSelectedPin.bearingDeg)
            val aligned = abs(relDeg) <= 14.0
            MeshCard(
                borderColor = when {
                    activeSelectedPin.isSos -> AccentEmergency
                    aligned && isHeadingUpMode -> AccentMint
                    else -> MeshBorder
                }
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
                                imageVector = if (activeSelectedPin.isSos) Icons.Default.Warning else Icons.Default.Navigation,
                                contentDescription = null,
                                tint = if (activeSelectedPin.isSos) AccentEmergency else AccentMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = activeSelectedPin.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        val bearingStr = "${activeSelectedPin.bearingDeg.toInt()}° ${OfflineLocationProvider.compassCardinal(activeSelectedPin.bearingDeg)}"
                        val distStr = if (activeSelectedPin.distanceMeters >= 1000) String.format("%.2f km", activeSelectedPin.distanceMeters / 1000.0) else "${activeSelectedPin.distanceMeters.toInt()} m"
                        val elevStr = activeSelectedPin.altitude?.let { " · Elev ${it.toInt()}m" } ?: ""
                        Text(
                            text = "Dist: $distStr · Bearing: $bearingStr$elevStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (activeSelectedPin.isSos) AccentEmergency else AccentMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeSelectedPin.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (activeSelectedPin.peerIdForChat != null) {
                        PillButton(
                            text = "Chat",
                            onClick = { onNavigateToChat(activeSelectedPin.peerIdForChat) },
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
                        "Acquiring live GPS/Fused fix... Move outdoors or near a window for real-time satellite tracking."
                    } else {
                        "Live GPS + Compass active ($selfName). Waiting for peers or SOS beacons to share GPS coordinates ($peersWithoutGpsCount connected awaiting GPS)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun RangePill(
    label: String,
    isSelected: Boolean,
    selectedBg: Color = AccentMint,
    selectedText: Color = OnAccentMint,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) selectedBg else MeshSurfaceElevated)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) selectedText else TextMuted,
            maxLines = 1,
            softWrap = false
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
