package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.model.BankayAppId
import com.example.ui.theme.BankayTheme

@Composable
fun VirtualWindowFrame(
    appId: BankayAppId,
    isActive: Boolean,
    isMaximized: Boolean,
    isFloatingMode: Boolean,
    zIndex: Float,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = BankayTheme.tokens
    val borderColor = if (isActive) tokens.hairlineStrong else tokens.hairline
    val cornerRadius = if (isMaximized || !isFloatingMode) 10.dp else 12.dp

    Surface(
        modifier = modifier
            .zIndex(zIndex)
            .clickable(enabled = !isActive) { onFocus() },
        shape = RoundedCornerShape(cornerRadius),
        color = tokens.glassPanel.copy(alpha = 0.94f),
        border = BorderStroke(if (isActive) 1.25.dp else 1.dp, borderColor),
        shadowElevation = if (isActive) 18.dp else 6.dp,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Window Title Bar (draggable on floating tablet mode)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(
                        if (isActive) tokens.glassElevated else tokens.chromeBar
                    )
                    .then(
                        if (isFloatingMode && !isMaximized) {
                            Modifier.pointerInput(appId) {
                                detectDragGestures(
                                    onDragStart = { onFocus() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onDrag(dragAmount.x, dragAmount.y)
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .padding(start = 12.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = appId.icon,
                    contentDescription = null,
                    tint = if (isActive) tokens.accent else tokens.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appId.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${appId.code} · ${if (isFloatingMode && !isMaximized) "Ventana flotante" else "Panel virtual"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Minimum 48.dp touch targets enforced on all window controls
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier.testTag("window_minimize_${appId.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = stringResource(R.string.cd_window_minimize),
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (isFloatingMode) {
                    IconButton(
                        onClick = onToggleMaximize,
                        modifier = Modifier.testTag("window_maximize_${appId.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = if (isMaximized) Icons.Outlined.CloseFullscreen else Icons.Outlined.OpenInFull,
                            contentDescription = stringResource(R.string.cd_window_maximize),
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("window_close_${appId.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_window_close),
                        tint = tokens.statusOffline.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = if (isActive) tokens.accent.copy(alpha = 0.45f) else tokens.hairline
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                content()
            }
        }
    }
}
