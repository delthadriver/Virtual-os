package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.data.local.JarvisCorePhase
import com.example.ui.theme.BankayTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.math.sin

private data class NervParticle(val x: Float, val y: Float, val z: Float)

@Composable
fun NervGraphicsCore(
    phase: JarvisCorePhase,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    val particles = remember {
        List(360) { index ->
            val y = 1f - 2f * (index + 0.5f) / 360f
            val radius = sqrt(1f - y * y)
            val angle = index * 2.3999632f
            NervParticle(
                x = cos(angle) * radius,
                y = y,
                z = sin(angle) * radius
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "nerv-core")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (phase == JarvisCorePhase.EXECUTING) 4_000 else 16_000, easing = LinearEasing)
        ),
        label = "nerv-core-rotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (phase == JarvisCorePhase.EXECUTING) 1.08f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (phase == JarvisCorePhase.THINKING) 900 else 1_800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nerv-core-pulse"
    )
    val phaseColors = when (phase) {
        JarvisCorePhase.LISTENING -> listOf(tokens.statusActive, tokens.accent, tokens.accentSoft)
        JarvisCorePhase.THINKING -> listOf(tokens.accentSoft, tokens.accent, tokens.statusActive)
        JarvisCorePhase.EXECUTING -> listOf(tokens.statusActive, tokens.accentSoft, tokens.statusWarning)
        JarvisCorePhase.SPEAKING -> listOf(tokens.accent, tokens.accentSoft, tokens.statusActive)
        JarvisCorePhase.STANDBY -> listOf(tokens.accent, tokens.statusWarning, tokens.accentSoft)
    }
    val phaseColor = phaseColors.first()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(224.dp)) {
            val center = Offset(size.width / 2f, size.height * 0.47f)
            val radius = size.height * 0.31f
            val glow = Brush.radialGradient(
                colors = listOf(phaseColor.copy(alpha = 0.22f), Color.Transparent),
                center = center,
                radius = radius * 2.2f
            )
            drawCircle(brush = glow, radius = radius * 2.2f, center = center)

            for (index in 0 until 5) {
                val ringColor = if (index % 2 == 0) phaseColor else tokens.accent
                val ringWidth = radius * (0.62f + index * 0.11f) * pulse
                val ringHeight = radius * (0.25f + index * 0.035f)
                rotate(degrees = rotation * if (index % 2 == 0) 1f else -0.72f, pivot = center) {
                    drawOval(
                        color = ringColor.copy(alpha = if (index == 0) 0.86f else 0.44f),
                        topLeft = Offset(center.x - ringWidth, center.y - ringHeight),
                        size = Size(ringWidth * 2f, ringHeight * 2f),
                        style = Stroke(width = if (index == 0) 2.dp.toPx() else 1.dp.toPx())
                    )
                }

                val angle = (rotation * (if (index % 2 == 0) 1f else -0.72f) + index * 72f) * PI / 180f
                val node = Offset(
                    x = center.x + cos(angle).toFloat() * ringWidth,
                    y = center.y + sin(angle).toFloat() * ringHeight
                )
                drawCircle(color = ringColor, radius = if (index == 0) 3.dp.toPx() else 2.dp.toPx(), center = node)
            }

            for ((index, particle) in particles.withIndex()) {
                val angle = rotation * PI.toFloat() / 180f
                val x = particle.x * cos(angle) - particle.z * sin(angle)
                val z = particle.x * sin(angle) + particle.z * cos(angle)
                val tilt = 0.24f
                val y = particle.y * cos(tilt) - z * sin(tilt)
                val depth = particle.y * sin(tilt) + z * cos(tilt)
                val perspective = 2.6f / (2.6f - depth)
                val projected = Offset(
                    x = center.x + x * radius * pulse * perspective,
                    y = center.y - y * radius * pulse * perspective
                )
                val color = phaseColors[index % phaseColors.size]
                drawCircle(
                    color = color.copy(alpha = (0.16f + 0.76f * (depth + 1f) / 2f).coerceIn(0f, 1f)),
                    radius = (0.55f + 1.3f * (depth + 1f) / 2f) * perspective,
                    center = projected
                )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.72f), phaseColor.copy(alpha = 0.52f), Color.Transparent),
                    center = center,
                    radius = radius * 0.47f * pulse
                ),
                radius = radius * 0.47f * pulse,
                center = center
            )
            drawCircle(
                color = phaseColor.copy(alpha = 0.64f),
                radius = radius * 0.78f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Text(
            text = "J.A.R.V.I.S.",
            modifier = Modifier.align(Alignment.Center).padding(top = 22.dp),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White
        )
        Text(
            text = phase.label,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
            style = MaterialTheme.typography.labelSmall,
            color = phaseColor
        )
    }
}
