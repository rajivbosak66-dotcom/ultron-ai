package com.arav.ai.ui

import androidx.compose.animation.core.InfiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.arav.ai.ui.theme.AravGold
import com.arav.ai.ui.theme.AravGoldDeep
import com.arav.ai.ui.theme.AravGoldLight
import com.arav.ai.viewmodel.AravState
import kotlin.math.cos
import kotlin.math.sin

/**
 * The particle-network holographic orb - the ARAV visual identity.
 * Pure Compose Canvas, no external assets, scales its glow/speed with
 * AravState so the orb visibly reacts to listening/thinking/speaking.
 */
@Composable
fun OrbVisualizer(state: AravState, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "orb")

    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(if (state == AravState.LISTENING) 3000 else 7000, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "rotation"
    )

    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(if (state == AravState.SPEAKING) 350 else 1400, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier.size(230.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val baseRadius = size.minDimension / 2

        // outer glow halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AravGold.copy(alpha = 0.35f), Color.Transparent),
                center = center,
                radius = baseRadius * 1.15f
            ),
            radius = baseRadius * 1.15f,
            center = center
        )

        // rotating network rings
        rotate(degrees = rotation, pivot = center) {
            drawCircle(
                color = AravGold.copy(alpha = 0.45f),
                radius = baseRadius * 0.92f,
                center = center,
                style = Stroke(width = 1.2f)
            )
        }
        rotate(degrees = -rotation * 1.4f, pivot = center) {
            drawCircle(
                color = AravGoldLight.copy(alpha = 0.5f),
                radius = baseRadius * 0.68f,
                center = center,
                style = Stroke(width = 1f)
            )
        }

        // connecting node lines (8-point network, rotating)
        rotate(degrees = rotation * 0.6f, pivot = center) {
            val nodeRadius = baseRadius * 0.55f
            val points = (0 until 8).map { i ->
                val angle = Math.toRadians((i * 45).toDouble())
                Offset(
                    center.x + (nodeRadius * cos(angle)).toFloat(),
                    center.y + (nodeRadius * sin(angle)).toFloat()
                )
            }
            points.forEachIndexed { i, p ->
                drawLine(
                    color = AravGoldLight.copy(alpha = 0.6f),
                    start = center,
                    end = p,
                    strokeWidth = 0.8f
                )
                drawCircle(color = AravGoldLight, radius = 2.5f, center = p)
                val next = points[(i + 1) % points.size]
                drawLine(
                    color = AravGold.copy(alpha = 0.3f),
                    start = p,
                    end = next,
                    strokeWidth = 0.6f
                )
            }
        }

        // glowing core, pulses with state
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF3DD), AravGold, AravGoldDeep),
                center = center,
                radius = baseRadius * 0.22f * pulse
            ),
            radius = baseRadius * 0.22f * pulse,
            center = center
        )
    }
}
