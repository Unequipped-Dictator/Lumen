package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Track
import com.example.ui.theme.LumenBlack
import com.example.ui.theme.LumenCobaltBright
import com.example.ui.theme.LumenTextPrimary
import com.example.ui.theme.LumenTextSecondary
import com.example.ui.theme.LumenWhite

/**
 * Floating frosted-glass Mini Now Playing bar docked right above GlassPillDock.
 * Matches the translucent specular glass aesthetic of the bottom navigation dock.
 * Clicking opens the full-screen Now Playing view.
 */
@Composable
fun MiniNowPlayingBar(
    track: Track?,
    isPlaying: Boolean,
    progress: Float,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onAddFilesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barShape = RoundedCornerShape(24.dp)
    val accent = track?.accent ?: LumenCobaltBright

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = barShape,
                    ambientColor = accent.copy(alpha = if (isPlaying) 0.45f else 0.2f),
                    spotColor = accent.copy(alpha = if (isPlaying) 0.45f else 0.2f)
                )
                .clip(barShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xCC212638),
                            Color(0xCC121521)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.30f),
                            accent.copy(alpha = if (track != null) 0.35f else 0.14f),
                            Color.White.copy(alpha = 0.12f)
                        )
                    ),
                    shape = barShape
                )
                .testTag("mini_now_playing_bar")
                .clickable {
                    if (track != null) onOpenNowPlaying() else onAddFilesClick()
                }
        ) {
            // Soft ambient accent wash behind thumbnail & bottom hairline progress
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isPlaying) 0.26f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.height * 0.6f, size.height * 0.5f),
                        radius = size.width * 0.48f
                    ),
                    radius = size.width * 0.48f,
                    center = Offset(size.height * 0.6f, size.height * 0.5f)
                )

                // Top specular highlight
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.32f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.12f, 1.5f),
                    end = Offset(size.width * 0.88f, 1.5f),
                    strokeWidth = 1.4f
                )

                // Slim luminous playback progress track at bottom edge
                if (track != null) {
                    val y = size.height - 2.dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = 0.12f),
                        start = Offset(18.dp.toPx(), y),
                        end = Offset(size.width - 18.dp.toPx(), y),
                        strokeWidth = 2.5.dp.toPx()
                    )
                    val endX = 18.dp.toPx() + (size.width - 36.dp.toPx()) * progress.coerceIn(0f, 1f)
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accent, LumenWhite)
                        ),
                        start = Offset(18.dp.toPx(), y),
                        end = Offset(endX, y),
                        strokeWidth = 2.5.dp.toPx()
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Album artwork or music placeholder
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1A1F30))
                        .border(
                            1.dp,
                            if (track != null) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (track != null) {
                        TrackArtwork(
                            track = track,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = LumenTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = track?.title ?: stringResource(R.string.mini_player_idle_title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = LumenTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track?.artist ?: stringResource(R.string.mini_player_idle_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (track != null) LumenTextSecondary else accent.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (track != null) {
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("mini_player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next),
                            tint = LumenTextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = LumenWhite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("mini_player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                                tint = LumenBlack,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
