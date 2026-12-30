package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ListSpacingTokens
import com.example.model.Track
import com.example.model.formatDuration
import com.example.ui.theme.LumenTextPrimary
import com.example.ui.theme.LumenTextSecondary
import com.example.ui.theme.LumenWhite
import kotlin.math.abs
import kotlin.math.sin

/**
 * Dark rounded track row locked to generous space.200 density tokens (no space.100/200 toggle).
 */
@Composable
fun LumenTrackRow(
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    metaBadge: String? = null
) {
    val rowShape = RoundedCornerShape(18.dp)

    val bgBrush = if (isActive) {
        Brush.horizontalGradient(
            colors = listOf(
                track.accent.copy(alpha = 0.22f),
                Color(0xFF141826),
                Color(0xFF121520)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF131620), Color(0xFF10131C))
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(bgBrush)
            .border(
                width = if (isActive) 1.1.dp else 0.8.dp,
                color = if (isActive) {
                    track.accent.copy(alpha = 0.56f)
                } else {
                    Color.White.copy(alpha = 0.09f)
                },
                shape = rowShape
            )
            .testTag("track_row_${track.id}")
            .clickable { onClick() }
            .padding(
                horizontal = 14.dp,
                vertical = ListSpacingTokens.CARD_VERTICAL_PADDING_DP.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(ListSpacingTokens.THUMBNAIL_SIZE_DP.dp)
                .clip(RoundedCornerShape(13.dp))
                .border(
                    width = 1.dp,
                    color = if (isActive) track.accent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(13.dp)
                )
        ) {
            TrackArtwork(
                track = track,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (isActive) LumenWhite else LumenTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (metaBadge != null) "${track.artist} · $metaBadge" else track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = if (isActive) track.accent.copy(alpha = 0.88f) else LumenTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = formatDuration(track.durationSec),
            style = MaterialTheme.typography.labelLarge,
            color = if (isActive) LumenWhite.copy(alpha = 0.85f) else LumenTextSecondary,
            modifier = Modifier.padding(end = 10.dp)
        )

        Box(
            modifier = Modifier.size(30.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isActive && isPlaying) {
                MiniEqualizerBars(color = track.accent)
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play),
                    tint = if (isActive) track.accent else LumenTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniEqualizerBars(color: Color) {
    val transition = rememberInfiniteTransition(label = "mini_eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_eq_phase"
    )
    Canvas(modifier = Modifier.size(18.dp, 16.dp)) {
        val barCount = 4
        val gap = 2.dp.toPx()
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        for (i in 0 until barCount) {
            val hFrac = (0.32f + 0.68f * abs(sin(phase + i * 1.15f))).coerceIn(0.25f, 1f)
            val barH = size.height * hFrac
            val x = i * (barW + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, (size.height - barH) / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW, barW)
            )
        }
    }
}
