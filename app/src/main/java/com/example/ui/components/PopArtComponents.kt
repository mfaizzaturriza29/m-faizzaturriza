package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws staggered Ben-Day comic halftone dots behind a composable.
 */
fun Modifier.popHalftoneDots(
    dotColor: Color,
    dotRadius: Dp = 2.dp,
    spacing: Dp = 12.dp,
    cornerFadeOnly: Boolean = false
): Modifier = this.drawBehind {
    val r = dotRadius.toPx()
    val step = spacing.toPx()
    if (step <= 0f || r <= 0f) return@drawBehind

    val cols = (size.width / step).toInt() + 2
    val rows = (size.height / step).toInt() + 2
    val maxDim = maxOf(size.width, size.height, 1f)

    for (row in 0..rows) {
        val y = row * step
        val xShift = if (row % 2 == 1) step * 0.5f else 0f
        for (col in 0..cols) {
            val x = col * step + xShift
            if (x <= size.width + r && y <= size.height + r) {
                val radiusScale = if (cornerFadeOnly) {
                    val normX = (x / size.width).coerceIn(0f, 1f)
                    val normY = (1f - (y / size.height)).coerceIn(0f, 1f)
                    val dist = ((normX + normY) * 0.5f).coerceIn(0f, 1f)
                    if (dist < 0.32f) 0f else ((dist - 0.32f) / 0.68f) * 1.15f
                } else {
                    1f
                }
                val finalR = (r * radiusScale).coerceAtMost(step * 0.32f)
                if (finalR > 0.5f && size.width <= maxDim * 2f) {
                    drawCircle(
                        color = dotColor,
                        radius = finalR,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

/**
 * Retro Pop Art comic panel with crisp ink outline and hard offset drop shadow.
 */
@Composable
fun PopArtPanel(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    shadowColor: Color = MaterialTheme.colorScheme.outline,
    borderWidth: Dp = 2.dp,
    shadowOffset: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(color = shadowColor, shape = shape)
        )
        if (onClick != null) {
            Surface(
                onClick = onClick,
                shape = shape,
                color = containerColor,
                contentColor = contentColor,
                border = BorderStroke(borderWidth, borderColor),
                modifier = Modifier.matchParentSize()
            ) {
                Box(content = content)
            }
        } else {
            Surface(
                shape = shape,
                color = containerColor,
                contentColor = contentColor,
                border = BorderStroke(borderWidth, borderColor),
                modifier = Modifier.matchParentSize()
            ) {
                Box(content = content)
            }
        }
    }
}

/**
 * Sizing-safe Pop Art panel where the foreground surface wraps its own content cleanly
 * (no matchParentSize on foreground, so wrap-content heights work inside LazyColumns).
 */
@Composable
fun PopArtCardBox(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    shadowColor: Color = MaterialTheme.colorScheme.outline,
    borderWidth: Dp = 2.dp,
    shadowOffset: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(color = shadowColor, shape = shape)
        )
        if (onClick != null) {
            Surface(
                onClick = onClick,
                shape = shape,
                color = containerColor,
                contentColor = contentColor,
                border = BorderStroke(borderWidth, borderColor),
                content = content
            )
        } else {
            Surface(
                shape = shape,
                color = containerColor,
                contentColor = contentColor,
                border = BorderStroke(borderWidth, borderColor),
                content = content
            )
        }
    }
}

@Composable
fun PopArtActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    shape: Shape = MaterialTheme.shapes.medium,
    shadowOffset: Dp = 3.dp,
    content: @Composable RowScope.() -> Unit
) {
    val activeContainer = if (enabled) containerColor else containerColor.copy(alpha = 0.45f)
    val activeContent = if (enabled) contentColor else contentColor.copy(alpha = 0.65f)
    val activeShadow = if (enabled) borderColor else borderColor.copy(alpha = 0.35f)

    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(color = activeShadow, shape = shape)
        )
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            color = activeContainer,
            contentColor = activeContent,
            border = BorderStroke(2.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.45f)),
            modifier = Modifier.defaultMinSize(
                minWidth = ButtonDefaults.MinWidth,
                minHeight = 48.dp
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@Composable
fun PopArtStickerBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onTertiaryContainer,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    rotationDeg: Float = 0f,
    shape: Shape = RoundedCornerShape(6.dp)
) {
    Surface(
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.graphicsLayer { rotationZ = rotationDeg }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PopArtIconFrame(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    containerColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    shape: Shape = RoundedCornerShape(10.dp),
    shadowOffset: Dp = 2.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .offset(x = shadowOffset, y = shadowOffset)
                .background(color = borderColor, shape = shape)
        )
        Surface(
            shape = shape,
            color = containerColor,
            border = BorderStroke(2.dp, borderColor),
            modifier = Modifier.size(size)
        ) {
            Box(contentAlignment = Alignment.Center, content = content)
        }
    }
}

@Composable
fun PopArtSectionHeader(
    title: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val outlineColor = MaterialTheme.colorScheme.outline
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 8.dp, height = 20.dp)
                    .background(accentColor, RoundedCornerShape(3.dp))
                    .drawBehind {
                        drawRoundRect(
                            color = outlineColor,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                        )
                    }
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}
