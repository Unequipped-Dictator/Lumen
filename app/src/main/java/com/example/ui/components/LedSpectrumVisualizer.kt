package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SpectrumSpacing
import com.example.ui.theme.LumenCobalt
import com.example.ui.theme.LumenCobaltBright
import com.example.ui.theme.LumenTextSecondary
import com.example.ui.theme.LumenWhite

/**
 * Symmetrical electric-cobalt segmented LED spectrum analyzer matching 00:09–00:11
 * in the video, including interactive bar spacing token switching ($spacing-03 / 05 / 06).
 */
@Composable
fun LedSpectrumVisualizer(
    levels: List<Float>,
    spacing: SpectrumSpacing,
    isPlaying: Boolean,
    onSelectSpacing: (SpectrumSpacing) -> Unit,
    modifier: Modifier = Modifier
) {
    val gapDp by animateFloatAsState(
        targetValue = spacing.gapDp,
        animationSpec = spring(stiffness = 380f),
        label = "led_gap"
    )
    val cardShape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1220), Color(0xFF080A12))
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.14f),
                shape = cardShape
            )
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.section_spectrum),
                style = MaterialTheme.typography.titleSmall,
                color = LumenWhite
            )
            Text(
                text = "${spacing.tokenLabel} / ${spacing.label}",
                style = MaterialTheme.typography.labelSmall,
                color = LumenCobaltBright
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // LED matrix canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .testTag("led_spectrum_canvas")
        ) {
            val cols = levels.size.coerceAtLeast(1)
            val gapPx = gapDp.dp.toPx()
            val totalGaps = gapPx * (cols - 1)
            val colWidth = ((size.width - totalGaps) / cols).coerceAtLeast(3.dp.toPx())
            val maxHalfSegments = 9
            val segGap = 2.6.dp.toPx()
            val halfHeight = size.height / 2f
            val segHeight = ((halfHeight - segGap * maxHalfSegments) / maxHalfSegments)
                .coerceAtLeast(2.dp.toPx())

            // Ambient cobalt backlight glow across matrix
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LumenCobalt.copy(alpha = if (isPlaying) 0.28f else 0.13f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, halfHeight),
                    radius = size.width * 0.52f
                ),
                topLeft = Offset(0f, -size.height * 0.1f),
                size = Size(size.width, size.height * 1.2f)
            )

            levels.forEachIndexed { colIdx, rawAmp ->
                val x = colIdx * (colWidth + gapPx)
                val amp = rawAmp.coerceIn(0.12f, 1.0f)
                val activeSegments = (amp * maxHalfSegments).toInt().coerceIn(1, maxHalfSegments)

                for (seg in 0 until activeSegments) {
                    val distFrac = seg.toFloat() / (maxHalfSegments - 1).coerceAtLeast(1)
                    val segColor = lerpColor(
                        start = Color(0xFFB7D3FF),
                        end = Color(0xFF2B67FF),
                        fraction = distFrac
                    ).copy(alpha = if (isPlaying) (1f - distFrac * 0.25f) else 0.62f)

                    val corner = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    val topY = halfHeight - (seg + 1) * (segHeight + segGap) + segGap * 0.5f
                    val botY = halfHeight + seg * (segHeight + segGap) + segGap * 0.5f

                    // Soft glow around outer tip segments
                    if (isPlaying && seg >= activeSegments - 2) {
                        val glowColor = LumenCobaltBright.copy(alpha = 0.24f)
                        drawRoundRect(
                            color = glowColor,
                            topLeft = Offset(x - 1.5f, topY - 1.5f),
                            size = Size(colWidth + 3f, segHeight + 3f),
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = glowColor,
                            topLeft = Offset(x - 1.5f, botY - 1.5f),
                            size = Size(colWidth + 3f, segHeight + 3f),
                            cornerRadius = corner
                        )
                    }

                    // Upper mirrored segment
                    drawRoundRect(
                        color = segColor,
                        topLeft = Offset(x, topY),
                        size = Size(colWidth, segHeight),
                        cornerRadius = corner
                    )
                    // Lower mirrored segment
                    drawRoundRect(
                        color = segColor,
                        topLeft = Offset(x, botY),
                        size = Size(colWidth, segHeight),
                        cornerRadius = corner
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Spacing scale selector pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF131827))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SpectrumSpacing.entries.forEach { option ->
                val isSelected = option == spacing
                val bg by animateColorAsState(
                    targetValue = if (isSelected) LumenCobalt.copy(alpha = 0.38f) else Color.Transparent,
                    label = "spacing_chip_bg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) LumenCobaltBright.copy(alpha = 0.55f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .testTag("spectrum_spacing_${option.name.lowercase()}")
                        .clickable { onSelectSpacing(option) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) LumenWhite else LumenTextSecondary
                    )
                }
            }
        }
    }
}

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * t,
        green = start.green + (end.green - start.green) * t,
        blue = start.blue + (end.blue - start.blue) * t,
        alpha = start.alpha + (end.alpha - start.alpha) * t
    )
}
