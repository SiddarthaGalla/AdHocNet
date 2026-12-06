package com.rescuemesh.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rescuemesh.domain.models.PeerDevice
import com.rescuemesh.domain.routing.RouteEntry
import com.rescuemesh.ui.theme.AccentEmergency
import com.rescuemesh.ui.theme.AccentLavender
import com.rescuemesh.ui.theme.AccentMint
import com.rescuemesh.ui.theme.MeshBorder
import com.rescuemesh.ui.theme.NodeColorEmergency
import com.rescuemesh.ui.theme.NodeColorPeerDirect
import com.rescuemesh.ui.theme.NodeColorPeerHop2
import com.rescuemesh.ui.theme.NodeColorSelf
import kotlin.math.cos
import kotlin.math.sin

data class VisualNode(
    val id: String,
    val label: String,
    val isSelf: Boolean,
    val hopDistance: Int,
    val batteryPercent: Int,
    val position: Offset = Offset.Zero
)

@Composable
fun TopologyVisualizer(
    selfId: String,
    selfName: String,
    selfBattery: Int,
    connectedPeers: List<PeerDevice>,
    edges: Set<Pair<String, String>>,
    onNodeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    routes: List<RouteEntry> = emptyList(),
    hasActiveEmergency: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseProgress"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(connectedPeers, edges) {
                detectTapGestures { offset ->
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f

                    // Check if self tapped
                    val distSelf = (offset - Offset(centerX, centerY)).getDistance()
                    if (distSelf < 32.dp.toPx()) {
                        onNodeSelected(selfId)
                        return@detectTapGestures
                    }

                    // Check connected peers
                    val peerCount = connectedPeers.size
                    if (peerCount > 0) {
                        val radius = minOf(size.width, size.height) * 0.30f
                        val angleStep = (2 * Math.PI) / peerCount
                        connectedPeers.forEachIndexed { index, peer ->
                            val angle = index * angleStep - (Math.PI / 2)
                            val px = centerX + (radius * cos(angle)).toFloat()
                            val py = centerY + (radius * sin(angle)).toFloat()
                            val dist = (offset - Offset(px, py)).getDistance()
                            if (dist < 28.dp.toPx()) {
                                onNodeSelected(peer.deviceId)
                                return@detectTapGestures
                            }
                        }
                    }
                }
            }
    ) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val radius = minOf(size.width, size.height) * 0.30f

        val nodePositions = mutableMapOf<String, Offset>()
        nodePositions[selfId] = Offset(centerX, centerY)

        val peerCount = connectedPeers.size
        if (peerCount > 0) {
            val angleStep = (2 * Math.PI) / peerCount
            connectedPeers.forEachIndexed { index, peer ->
                val angle = index * angleStep - (Math.PI / 2)
                val px = centerX + (radius * cos(angle)).toFloat()
                val py = centerY + (radius * sin(angle)).toFloat()
                nodePositions[peer.deviceId] = Offset(px, py)
            }
        }

        // Multi-hop routes positioning
        val multiHopRoutes = routes.filter { it.hopDistance >= 2 && !nodePositions.containsKey(it.destinationId) }
        if (multiHopRoutes.isNotEmpty()) {
            val outerRadius = radius * 1.38f
            val mAngleStep = (2 * Math.PI) / multiHopRoutes.size
            multiHopRoutes.forEachIndexed { index, route ->
                val nextHopPos = nodePositions[route.nextHopDeviceId]
                val baseAngle = if (nextHopPos != null) {
                    Math.atan2((nextHopPos.y - centerY).toDouble(), (nextHopPos.x - centerX).toDouble()) + 0.3
                } else {
                    index * mAngleStep
                }
                val px = centerX + (outerRadius * cos(baseAngle)).toFloat()
                val py = centerY + (outerRadius * sin(baseAngle)).toFloat()
                nodePositions[route.destinationId] = Offset(px, py)
            }
        }

        // 1. Draw Wireless Link Edges
        edges.forEach { (a, b) ->
            val posA = nodePositions[a]
            val posB = nodePositions[b]
            if (posA != null && posB != null) {
                // Link Line
                drawLine(
                    color = AccentMint.copy(alpha = 0.55f),
                    start = posA,
                    end = posB,
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), pulseProgress * 22f)
                )

                // In-Flight Packet animation particle
                val particleX = posA.x + (posB.x - posA.x) * pulseProgress
                val particleY = posA.y + (posB.y - posA.y) * pulseProgress
                drawCircle(
                    color = if (hasActiveEmergency) AccentEmergency else AccentLavender,
                    radius = 5.5f,
                    center = Offset(particleX, particleY)
                )
            }
        }

        // Direct links from self to any connected peer
        connectedPeers.forEach { peer ->
            val posPeer = nodePositions[peer.deviceId]
            if (posPeer != null) {
                drawLine(
                    color = AccentMint.copy(alpha = 0.7f),
                    start = Offset(centerX, centerY),
                    end = posPeer,
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), pulseProgress * 22f)
                )

                // Particle flowing from self to peer
                val pX = centerX + (posPeer.x - centerX) * pulseProgress
                val pY = centerY + (posPeer.y - centerY) * pulseProgress
                drawCircle(
                    color = AccentMint,
                    radius = 4.5f,
                    center = Offset(pX, pY)
                )
            }
        }

        // 2. Draw Multi-Hop Nodes (Hop 2+)
        multiHopRoutes.forEach { route ->
            val pos = nodePositions[route.destinationId] ?: return@forEach
            drawCircle(
                color = NodeColorPeerHop2.copy(alpha = 0.2f),
                radius = 16.dp.toPx(),
                center = pos
            )
            drawCircle(
                color = NodeColorPeerHop2,
                radius = 11.dp.toPx(),
                center = pos
            )
            drawCircle(
                color = Color.Black,
                radius = 11.dp.toPx(),
                center = pos,
                style = Stroke(width = 1.5.dp.toPx())
            )

            val textPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 11.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            drawContext.canvas.nativeCanvas.drawText(
                "${route.destinationId.take(8)} (${route.hopDistance}h)",
                pos.x,
                pos.y + 22.dp.toPx(),
                textPaint
            )
        }

        // 3. Draw Peer Nodes (Direct)
        connectedPeers.forEach { peer ->
            val pos = nodePositions[peer.deviceId] ?: return@forEach

            // Glow / ring
            drawCircle(
                color = NodeColorPeerDirect.copy(alpha = 0.2f),
                radius = 18.dp.toPx(),
                center = pos
            )
            // Main node circle
            drawCircle(
                color = NodeColorPeerDirect,
                radius = 12.dp.toPx(),
                center = pos
            )
            drawCircle(
                color = Color.Black,
                radius = 12.dp.toPx(),
                center = pos,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Peer label
            val textPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 12.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }

            val batteryLabel = if (peer.batteryPercent > 0) " (${peer.batteryPercent}%)" else ""
            drawContext.canvas.nativeCanvas.drawText(
                "${peer.nickname}$batteryLabel",
                pos.x,
                pos.y + 26.dp.toPx(),
                textPaint
            )
        }

        // 3. Draw Central Node ("You")
        // Pulsing radar wave around self
        drawCircle(
            color = if (hasActiveEmergency) AccentEmergency.copy(alpha = 1f - pulseProgress) else AccentLavender.copy(alpha = (1f - pulseProgress) * 0.6f),
            radius = 16.dp.toPx() + (pulseProgress * 24.dp.toPx()),
            center = Offset(centerX, centerY),
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Center Node Core
        drawCircle(
            color = if (hasActiveEmergency) NodeColorEmergency else NodeColorSelf,
            radius = 16.dp.toPx(),
            center = Offset(centerX, centerY)
        )
        drawCircle(
            color = Color.White,
            radius = 16.dp.toPx(),
            center = Offset(centerX, centerY),
            style = Stroke(width = 2.dp.toPx())
        )

        // Center Node Label
        val selfPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 13.sp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
        drawContext.canvas.nativeCanvas.drawText(
            "$selfName (You · $selfBattery%)",
            centerX,
            centerY + 34.dp.toPx(),
            selfPaint
        )
    }
}
