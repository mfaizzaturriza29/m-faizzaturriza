package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AgeGroupStat
import com.example.domain.CategoryStat
import com.example.ui.theme.ChartBubblegum
import com.example.ui.theme.ChartCobalt
import com.example.ui.theme.ChartCrimson
import com.example.ui.theme.ChartCyan
import com.example.ui.theme.ChartGold
import com.example.ui.theme.ChartMint
import com.example.ui.theme.ChartOrange
import com.example.ui.theme.ChartViolet
import java.util.Locale

private val chartPalette = listOf(
    ChartCrimson,
    ChartCobalt,
    ChartGold,
    ChartCyan,
    ChartOrange,
    ChartViolet,
    ChartMint,
    ChartBubblegum
)

@Composable
fun GenderDonutChartCard(
    lakiLaki: Int,
    perempuan: Int,
    totalPenduduk: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(lakiLaki, perempuan) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
    }

    val safeTotal = totalPenduduk.coerceAtLeast(1)
    val maleAngle = 360f * (lakiLaki.toFloat() / safeTotal)
    val femaleAngle = 360f * (perempuan.toFloat() / safeTotal)
    val malePct = lakiLaki * 100f / safeTotal
    val femalePct = perempuan * 100f / safeTotal
    val outlineColor = MaterialTheme.colorScheme.outline

    PopArtCardBox(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        shadowOffset = 4.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            PopArtSectionHeader(
                title = "Komposisi Jenis Kelamin",
                accentColor = ChartCobalt
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Distribusi penduduk laki-laki dan perempuan",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(136.dp)
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(modifier = Modifier.size(124.dp)) {
                        val strokeWidth = 22.dp.toPx()
                        val diameter = size.minDimension - strokeWidth
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                        val arcSize = Size(diameter, diameter)

                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth)
                        )
                        if (totalPenduduk > 0) {
                            drawArc(
                                color = ChartCobalt,
                                startAngle = -90f,
                                sweepAngle = (maleAngle * progress.value).coerceAtLeast(0f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            drawArc(
                                color = ChartCrimson,
                                startAngle = -90f + maleAngle * progress.value,
                                sweepAngle = (femaleAngle * progress.value).coerceAtLeast(0f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                        }
                        // Comic ink outlines around donut inner & outer rims
                        val inkPx = 1.6.dp.toPx()
                        drawCircle(
                            color = outlineColor,
                            radius = size.minDimension / 2f,
                            style = Stroke(width = inkPx)
                        )
                        drawCircle(
                            color = outlineColor,
                            radius = (size.minDimension / 2f) - strokeWidth,
                            style = Stroke(width = inkPx)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = totalPenduduk.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Jiwa",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    LegendStatRow(
                        color = ChartCobalt,
                        outlineColor = outlineColor,
                        label = "Laki-laki (Lk)",
                        count = lakiLaki,
                        percentage = malePct
                    )
                    LegendStatRow(
                        color = ChartCrimson,
                        outlineColor = outlineColor,
                        label = "Perempuan (Pr)",
                        count = perempuan,
                        percentage = femalePct
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendStatRow(
    color: Color,
    outlineColor: Color,
    label: String,
    count: Int,
    percentage: Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(
                        Modifier.clip(CircleShape)
                    )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = String.format(Locale.US, "%d jiwa (%.1f%%)", count, percentage),
            style = MaterialTheme.typography.titleSmall,
            color = outlineColor.copy(alpha = 0.8f),
            modifier = Modifier.padding(start = 20.dp)
        )
    }
}

@Composable
fun AgePyramidChartCard(
    ageGroups: List<AgeGroupStat>,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(ageGroups) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(800, easing = FastOutSlowInEasing))
    }

    val maxBucket = (ageGroups.maxOfOrNull { maxOf(it.maleCount, it.femaleCount) } ?: 1).coerceAtLeast(1)
    val outlineColor = MaterialTheme.colorScheme.outline

    PopArtCardBox(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        shadowOffset = 4.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            PopArtSectionHeader(
                title = "Piramida Kelompok Usia",
                accentColor = ChartCrimson
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Sebaran umur warga menurut jenis kelamin (Lk vs Pr)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(11.dp).clip(CircleShape).background(ChartCobalt))
                    Spacer(Modifier.width(6.dp))
                    Text("Laki-laki", style = MaterialTheme.typography.labelMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(11.dp).clip(CircleShape).background(ChartCrimson))
                    Spacer(Modifier.width(6.dp))
                    Text("Perempuan", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            ageGroups.forEach { group ->
                Column(modifier = Modifier.padding(vertical = 5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${group.maleCount} Lk",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChartCobalt
                        )
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${group.femaleCount} Pr",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChartCrimson
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                    ) {
                        val gap = 6.dp.toPx()
                        val halfWidth = (size.width - gap) / 2f
                        val barH = size.height
                        val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        val borderStroke = Stroke(width = 1.2.dp.toPx())

                        // Left track & male bar
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(0f, 0f),
                            size = Size(halfWidth, barH),
                            cornerRadius = corner
                        )
                        val maleW = halfWidth * (group.maleCount.toFloat() / maxBucket) * progress.value
                        if (maleW > 0f) {
                            drawRoundRect(
                                color = ChartCobalt,
                                topLeft = Offset(halfWidth - maleW, 0f),
                                size = Size(maleW, barH),
                                cornerRadius = corner
                            )
                        }
                        drawRoundRect(
                            color = outlineColor,
                            topLeft = Offset(0f, 0f),
                            size = Size(halfWidth, barH),
                            cornerRadius = corner,
                            style = borderStroke
                        )

                        // Right track & female bar
                        val rightStart = halfWidth + gap
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(rightStart, 0f),
                            size = Size(halfWidth, barH),
                            cornerRadius = corner
                        )
                        val femaleW = halfWidth * (group.femaleCount.toFloat() / maxBucket) * progress.value
                        if (femaleW > 0f) {
                            drawRoundRect(
                                color = ChartCrimson,
                                topLeft = Offset(rightStart, 0f),
                                size = Size(femaleW, barH),
                                cornerRadius = corner
                            )
                        }
                        drawRoundRect(
                            color = outlineColor,
                            topLeft = Offset(rightStart, 0f),
                            size = Size(halfWidth, barH),
                            cornerRadius = corner,
                            style = borderStroke
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RankedBarChartCard(
    title: String,
    subtitle: String,
    items: List<CategoryStat>,
    maxItems: Int = 8,
    modifier: Modifier = Modifier
) {
    val visibleItems = remember(items, maxItems) { items.take(maxItems) }
    val maxCount = (visibleItems.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visibleItems) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
    }
    val outlineColor = MaterialTheme.colorScheme.outline

    PopArtCardBox(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        shadowOffset = 4.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            PopArtSectionHeader(
                title = title,
                accentColor = ChartGold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (visibleItems.isEmpty()) {
                Text(
                    text = "Belum ada data untuk ditampilkan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                visibleItems.forEachIndexed { idx, stat ->
                    val barColor = chartPalette[idx % chartPalette.size]
                    Column(modifier = Modifier.padding(vertical = 5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stat.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%d (%.1f%%)", stat.count, stat.percentage),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                        ) {
                            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = corner
                            )
                            val fillW = size.width * (stat.count.toFloat() / maxCount) * progress.value
                            if (fillW > 0f) {
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset.Zero,
                                    size = Size(fillW, size.height),
                                    cornerRadius = corner
                                )
                            }
                            drawRoundRect(
                                color = outlineColor,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = corner,
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DusunDistributionCard(
    dusunStats: List<CategoryStat>,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(dusunStats) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
    }
    val outlineColor = MaterialTheme.colorScheme.outline

    PopArtCardBox(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        shadowOffset = 4.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            PopArtSectionHeader(
                title = "Sebaran Wilayah Dusun",
                accentColor = ChartCyan
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Proporsi warga Gampong Lon Baroh per dusun",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            val total = dusunStats.sumOf { it.count }.coerceAtLeast(1)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(6.dp))
            ) {
                var currentX = 0f
                dusunStats.forEachIndexed { idx, stat ->
                    val segWidth = size.width * (stat.count.toFloat() / total) * progress.value
                    if (segWidth > 0f) {
                        drawRect(
                            color = chartPalette[idx % chartPalette.size],
                            topLeft = Offset(currentX, 0f),
                            size = Size(segWidth, size.height)
                        )
                        if (currentX > 0f) {
                            drawLine(
                                color = outlineColor,
                                start = Offset(currentX, 0f),
                                end = Offset(currentX, size.height),
                                strokeWidth = 1.5.dp.toPx()
                            )
                        }
                        currentX += segWidth
                    }
                }
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            dusunStats.forEachIndexed { idx, stat ->
                val color = chartPalette[idx % chartPalette.size]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stat.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%d jiwa • %.1f%%", stat.count, stat.percentage),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
