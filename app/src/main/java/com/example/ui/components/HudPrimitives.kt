package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BankayTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HudBackdropGrid(
    intensity: Float,
    modifier: Modifier = Modifier
) {
    val accent = BankayTheme.tokens.accent
    val alphaBase = (intensity.coerceIn(0f, 1f)) * 0.14f
    Canvas(modifier = modifier.fillMaxSize()) {
        if (alphaBase <= 0.005f) return@Canvas
        val step = 44.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = accent.copy(alpha = alphaBase * 0.6f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 0.7f
            )
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = accent.copy(alpha = alphaBase * 0.6f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 0.7f
            )
            y += step
        }
        // Subtle corner vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)),
                center = Offset(size.width * 0.5f, size.height * 0.45f),
                radius = size.maxDimension * 0.75f
            )
        )
    }
}

@Composable
fun HudPanelCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    padding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = BankayTheme.tokens
    val borderColor = if (accentBorder) tokens.hairlineStrong else tokens.hairline
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                // Precision HUD corner brackets
                val bracket = 10.dp.toPx()
                val stroke = 1.6.dp.toPx()
                val c = if (accentBorder) tokens.accent else tokens.accent.copy(alpha = 0.42f)
                // Top-left
                drawLine(c, Offset(0f, 0f), Offset(bracket, 0f), stroke)
                drawLine(c, Offset(0f, 0f), Offset(0f, bracket), stroke)
                // Top-right
                drawLine(c, Offset(size.width - bracket, 0f), Offset(size.width, 0f), stroke)
                drawLine(c, Offset(size.width, 0f), Offset(size.width, bracket), stroke)
                // Bottom-left
                drawLine(c, Offset(0f, size.height - bracket), Offset(0f, size.height), stroke)
                drawLine(c, Offset(0f, size.height), Offset(bracket, size.height), stroke)
                // Bottom-right
                drawLine(c, Offset(size.width - bracket, size.height), Offset(size.width, size.height), stroke)
                drawLine(c, Offset(size.width, size.height - bracket), Offset(size.width, size.height), stroke)
            },
        shape = RoundedCornerShape(8.dp),
        color = tokens.glassPanel,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun HudStatusPill(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(dotColor.copy(alpha = 0.14f))
            .border(1.dp, dotColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HudSectionHeader(
    code: String,
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    val tokens = BankayTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .size(width = 3.dp, height = 16.dp)
                    .background(tokens.accent)
            )
            Column {
                Text(
                    text = code,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accent
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun HudActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = BankayTheme.tokens
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) tokens.accent.copy(alpha = 0.65f) else tokens.hairline
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (enabled) tokens.accent.copy(alpha = 0.12f) else Color.Transparent,
            contentColor = if (enabled) tokens.accentSoft else tokens.textMuted,
            disabledContentColor = tokens.textMuted
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ArcCoreVisualizer(
    modifier: Modifier = Modifier,
    size: Dp = 196.dp,
    coreColor: Color = BankayTheme.tokens.accent,
    reducedMotion: Boolean = false,
    centerLabel: String = "HUD",
    centerSubLabel: String = "STANDBY"
) {
    val transition = rememberInfiniteTransition(label = "arc_core")
    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reducedMotion) 60000 else 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_angle"
    )
    val innerAngle by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reducedMotion) 60000 else 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reducedMotion) 4000 else 1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_pulse"
    )

    val tokens = BankayTheme.tokens
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = this.size.minDimension / 2f

            // Ambient radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.22f * pulse),
                        coreColor.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Outer telemetry tick ring
            val tickRadiusOuter = radius * 0.96f
            val tickRadiusInner = radius * 0.89f
            for (i in 0 until 48) {
                val angleRad = (i * 7.5) * PI / 180.0
                val major = i % 6 == 0
                val rIn = if (major) tickRadiusInner - 5.dp.toPx() else tickRadiusInner
                val start = Offset(
                    center.x + (rIn * cos(angleRad)).toFloat(),
                    center.y + (rIn * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickRadiusOuter * cos(angleRad)).toFloat(),
                    center.y + (tickRadiusOuter * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = coreColor.copy(alpha = if (major) 0.75f else 0.28f),
                    start = start,
                    end = end,
                    strokeWidth = if (major) 2f else 1f
                )
            }

            // Outer segmented arc
            rotate(degrees = if (reducedMotion) 0f else outerAngle, pivot = center) {
                val r = radius * 0.78f
                val topLeft = Offset(center.x - r, center.y - r)
                val arcSize = Size(r * 2f, r * 2f)
                listOf(0f to 78f, 110f to 64f, 200f to 82f, 305f to 36f).forEach { (start, sweep) ->
                    drawArc(
                        color = coreColor.copy(alpha = 0.78f),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }
            }

            // Inner counter-rotating arc
            rotate(degrees = if (reducedMotion) 0f else innerAngle, pivot = center) {
                val r = radius * 0.61f
                val topLeft = Offset(center.x - r, center.y - r)
                val arcSize = Size(r * 2f, r * 2f)
                listOf(20f to 95f, 150f to 70f, 260f to 80f).forEach { (start, sweep) ->
                    drawArc(
                        color = coreColor.copy(alpha = 0.50f),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }
            }

            // Inner precision circle
            drawCircle(
                color = coreColor.copy(alpha = 0.38f * pulse),
                radius = radius * 0.45f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = tokens.glassPanel,
                radius = radius * 0.43f,
                center = center
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.titleSmall,
                color = coreColor
            )
            Text(
                text = centerSubLabel,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
        }
    }
}

@Composable
fun TelemetryMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = BankayTheme.tokens.textPrimary
) {
    val tokens = BankayTheme.tokens
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(tokens.glassElevated.copy(alpha = 0.65f))
            .border(1.dp, tokens.hairline, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
