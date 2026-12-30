package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ListSpacingTokens
import com.example.model.PlayerUiState
import com.example.model.QuickAction
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.ui.components.LumenTrackRow
import com.example.ui.components.QuickModeDock
import com.example.ui.components.TrackArtwork
import com.example.ui.theme.LumenAmber
import com.example.ui.theme.LumenBlack
import com.example.ui.theme.LumenCobalt
import com.example.ui.theme.LumenCobaltBright
import com.example.ui.theme.LumenCyan
import com.example.ui.theme.LumenMagenta
import com.example.ui.theme.LumenTextPrimary
import com.example.ui.theme.LumenTextSecondary
import com.example.ui.theme.LumenWhite

@Composable
fun PlayerHomeScreen(
    state: PlayerUiState,
    onPlayTrack: (String) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onQuickAction: (QuickAction) -> Unit,
    onRequestScan: () -> Unit,
    onAddFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recentTracks = state.recentlyPlayedTracks
    val mostPlayedTracks = state.mostPlayedTracks
    val newlyAddedTracks = if (recentTracks.isEmpty()) state.tracks.take(10) else emptyList()
    val accent = state.currentTrack?.accent ?: LumenCobaltBright

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 196.dp),
        verticalArrangement = Arrangement.spacedBy(ListSpacingTokens.ITEM_SPACING_DP.dp)
    ) {
        // Minimal studio top header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LumenMiniLogoMark(modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.brand_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            letterSpacing = 3.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = LumenWhite
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier.testTag("header_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.cd_shuffle),
                            tint = if (state.isShuffle) accent else LumenTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.testTag("header_repeat_button")
                    ) {
                        Icon(
                            imageVector = if (state.repeatMode == RepeatMode.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = stringResource(R.string.cd_repeat),
                            tint = if (state.repeatMode != RepeatMode.OFF) accent else LumenTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onRequestScan,
                        modifier = Modifier.testTag("header_scan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_scan_audio),
                            tint = LumenTextSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }

        // Device audio permission / empty prompt card when needed
        if (!state.hasAudioPermission || state.tracks.isEmpty()) {
            item {
                DeviceLibraryPromptCard(
                    hasPermission = state.hasAudioPermission,
                    isScanning = state.isScanning,
                    onScanClick = onRequestScan,
                    onAddFilesClick = onAddFiles
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x99131724))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.tracks.size} ${if (state.tracks.size == 1) "song" else "songs"} on device",
                        style = MaterialTheme.typography.labelLarge,
                        color = LumenTextPrimary
                    )
                    Surface(
                        onClick = onAddFiles,
                        shape = RoundedCornerShape(16.dp),
                        color = LumenCobalt.copy(alpha = 0.28f),
                        modifier = Modifier
                            .border(1.dp, LumenCobaltBright.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .testTag("home_add_files_pill")
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = LumenWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.import_audio_cta),
                                style = MaterialTheme.typography.labelSmall,
                                color = LumenWhite
                            )
                        }
                    }
                }
            }
        }

        // Glowing Squircle Quick Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.section_quick_actions),
                    style = MaterialTheme.typography.titleSmall,
                    color = LumenWhite.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                QuickModeDock(
                    sleepTimerMinutes = state.sleepTimerMinutes,
                    onActionClick = onQuickAction
                )
            }
        }

        // Just Played / Recently Played section
        item {
            Spacer(modifier = Modifier.height(2.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (recentTracks.isNotEmpty()) {
                        stringResource(R.string.section_recently_played)
                    } else if (newlyAddedTracks.isNotEmpty()) {
                        "On This Device"
                    } else {
                        stringResource(R.string.section_recently_played)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = LumenWhite.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                val carouselItems = if (recentTracks.isNotEmpty()) recentTracks else newlyAddedTracks
                if (carouselItems.isEmpty()) {
                    HomeHintRow(text = stringResource(R.string.recent_empty_hint))
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        carouselItems.forEach { track ->
                            RecentTrackCard(
                                track = track,
                                isActive = track.id == state.currentTrackId,
                                isPlaying = state.isPlaying && track.id == state.currentTrackId,
                                onClick = { onPlayTrack(track.id) }
                            )
                        }
                    }
                }
            }
        }

        // Most Played ranked section (space.200 spacing)
        item {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.section_most_played),
                style = MaterialTheme.typography.titleSmall,
                color = LumenWhite.copy(alpha = 0.9f),
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        if (mostPlayedTracks.isEmpty()) {
            item {
                HomeHintRow(text = stringResource(R.string.most_played_empty_hint))
            }
        } else {
            items(mostPlayedTracks.take(8), key = { "most_${it.id}" }) { track ->
                val plays = state.playCounts[track.id] ?: 0
                LumenTrackRow(
                    track = track,
                    isActive = track.id == state.currentTrackId,
                    isPlaying = state.isPlaying,
                    metaBadge = "$plays ${if (plays == 1) "play" else "plays"}",
                    onClick = { onPlayTrack(track.id) }
                )
            }
        }
    }
}

@Composable
private fun RecentTrackCard(
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .size(width = 152.dp, height = 166.dp)
            .clip(shape)
            .background(Color(0xFF141722))
            .border(
                width = if (isActive) 1.3.dp else 0.9.dp,
                color = if (isActive) track.accent.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.16f),
                shape = shape
            )
            .testTag("recent_card_${track.id}")
            .clickable { onClick() }
    ) {
        TrackArtwork(
            track = track,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.80f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = 12.dp, end = 48.dp)
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = LumenWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = LumenWhite.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (isPlaying) track.accent else LumenWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .minimumInteractiveComponentSize()
                .size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play),
                    tint = LumenBlack,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun DeviceLibraryPromptCard(
    hasPermission: Boolean,
    isScanning: Boolean,
    onScanClick: () -> Unit,
    onAddFilesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xD9161C2E), Color(0xD910131F))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(LumenCobalt.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = LumenCobaltBright,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (!hasPermission) R.string.device_access_title else R.string.empty_library_title
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumenWhite
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (!hasPermission) R.string.device_access_body else R.string.empty_library_body
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = LumenTextSecondary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onScanClick,
                shape = RoundedCornerShape(18.dp),
                color = LumenWhite,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("scan_device_button")
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isScanning) "Scanning…" else stringResource(
                            if (hasPermission) R.string.rescan_device_cta else R.string.scan_device_cta
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = LumenBlack
                    )
                }
            }

            Surface(
                onClick = onAddFilesClick,
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1E2438),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                    .testTag("add_files_button")
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.import_audio_cta),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = LumenWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHintRow(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x88131622))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = LumenTextSecondary
        )
    }
}

@Composable
fun LumenMiniLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val barHeights = listOf(0.46f, 0.78f, 1.0f, 0.74f, 0.42f)
        val barColors = listOf(LumenCyan, LumenCobaltBright, LumenWhite, LumenAmber, LumenMagenta)
        val gap = size.width * 0.08f
        val barW = (size.width - gap * (barHeights.size - 1)) / barHeights.size
        barHeights.forEachIndexed { idx, hFrac ->
            val h = size.height * hFrac
            val x = idx * (barW + gap)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(barColors[idx], barColors[idx].copy(alpha = 0.65f))
                ),
                topLeft = Offset(x, (size.height - h) / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW, barW)
            )
        }
    }
}
