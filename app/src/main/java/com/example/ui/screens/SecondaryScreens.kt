package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EQ_BAND_LABELS
import com.example.model.EqPreset
import com.example.model.ListSpacingTokens
import com.example.model.PlayerUiState
import com.example.model.SpectrumSpacing
import com.example.model.formatDuration
import com.example.ui.components.LedSpectrumVisualizer
import com.example.ui.components.LumenTrackRow
import com.example.ui.theme.LumenAmber
import com.example.ui.theme.LumenCobalt
import com.example.ui.theme.LumenCobaltBright
import com.example.ui.theme.LumenRose
import com.example.ui.theme.LumenTextPrimary
import com.example.ui.theme.LumenTextSecondary
import com.example.ui.theme.LumenWhite

@Composable
fun SearchScreen(
    state: PlayerUiState,
    onQueryChange: (String) -> Unit,
    onPlayTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Dynamic artist chips derived strictly from real device audio files
    val artistSuggestions = remember(state.tracks) {
        state.tracks
            .map { it.artist }
            .filter { it.isNotBlank() && it != "Unknown Artist" }
            .distinct()
            .take(8)
    }
    val filtered = remember(state.tracks, state.searchQuery) {
        val q = state.searchQuery.trim()
        if (q.isEmpty()) state.tracks
        else state.tracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 196.dp),
        verticalArrangement = Arrangement.spacedBy(ListSpacingTokens.ITEM_SPACING_DP.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_search),
                style = MaterialTheme.typography.headlineMedium,
                color = LumenWhite
            )
        }

        item {
            // Frosted glass search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(Color(0xB3161A28))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(27.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = LumenCobaltBright,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LumenTextSecondary
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = LumenTextPrimary),
                        cursorBrush = SolidColor(LumenCobaltBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input")
                    )
                }
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = LumenTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (artistSuggestions.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    artistSuggestions.forEach { artist ->
                        val selected = state.searchQuery.equals(artist, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) LumenCobalt.copy(alpha = 0.42f) else Color(0xFF151926))
                                .border(
                                    1.dp,
                                    if (selected) LumenCobaltBright.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(20.dp)
                                )
                                .testTag("search_chip_${artist.lowercase().replace(" ", "_")}")
                                .clickable { onQueryChange(if (selected) "" else artist) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = artist,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) LumenWhite else LumenTextSecondary
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SearchOff,
                        contentDescription = null,
                        tint = LumenTextSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (state.tracks.isEmpty()) {
                            stringResource(R.string.empty_library_title)
                        } else {
                            stringResource(R.string.search_empty_title)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = LumenWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.tracks.isEmpty()) {
                            stringResource(R.string.empty_library_body)
                        } else {
                            stringResource(R.string.search_empty_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LumenTextSecondary
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { track ->
                LumenTrackRow(
                    track = track,
                    isActive = track.id == state.currentTrackId,
                    isPlaying = state.isPlaying,
                    onClick = { onPlayTrack(track.id) }
                )
            }
        }
    }
}

@Composable
fun LibraryScreen(
    state: PlayerUiState,
    onPlayTrack: (String) -> Unit,
    onSetShowFavoritesOnly: (Boolean) -> Unit,
    onRequestScan: () -> Unit,
    onAddFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayed = if (state.showFavoritesOnly) {
        state.tracks.filter { state.favoriteIds.contains(it.id) }
    } else {
        state.tracks
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 196.dp),
        verticalArrangement = Arrangement.spacedBy(ListSpacingTokens.ITEM_SPACING_DP.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.nav_library),
                    style = MaterialTheme.typography.headlineMedium,
                    color = LumenWhite
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRequestScan,
                        modifier = Modifier.testTag("library_scan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_scan_audio),
                            tint = LumenTextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Surface(
                        onClick = onAddFiles,
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF191F30),
                        modifier = Modifier
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                            .testTag("library_import_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = LumenCobaltBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.import_audio_cta),
                                style = MaterialTheme.typography.labelMedium,
                                color = LumenWhite
                            )
                        }
                    }
                }
            }
        }

        // Filter chips (All vs Saved)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val allSelected = !state.showFavoritesOnly
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (allSelected) LumenWhite else Color(0xFF141824))
                        .border(
                            1.dp,
                            if (allSelected) LumenWhite else Color.White.copy(alpha = 0.14f),
                            RoundedCornerShape(20.dp)
                        )
                        .testTag("filter_all_tracks")
                        .clickable { onSetShowFavoritesOnly(false) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = if (allSelected) Color.Black else LumenTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "All (${state.tracks.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (allSelected) Color.Black else LumenTextSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (state.showFavoritesOnly) LumenRose.copy(alpha = 0.30f) else Color(0xFF141824))
                        .border(
                            1.dp,
                            if (state.showFavoritesOnly) LumenRose.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.14f),
                            RoundedCornerShape(20.dp)
                        )
                        .testTag("filter_saved_tracks")
                        .clickable { onSetShowFavoritesOnly(true) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = if (state.showFavoritesOnly) LumenRose else LumenTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Liked (${state.favoriteIds.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.showFavoritesOnly) LumenWhite else LumenTextSecondary
                        )
                    }
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                if (state.showFavoritesOnly) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No liked songs yet. Tap the heart in Now Playing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LumenTextSecondary
                        )
                    }
                } else {
                    DeviceLibraryPromptCard(
                        hasPermission = state.hasAudioPermission,
                        isScanning = state.isScanning,
                        onScanClick = onRequestScan,
                        onAddFilesClick = onAddFiles
                    )
                }
            }
        } else {
            items(displayed, key = { it.id }) { track ->
                LumenTrackRow(
                    track = track,
                    isActive = track.id == state.currentTrackId,
                    isPlaying = state.isPlaying,
                    onClick = { onPlayTrack(track.id) }
                )
            }
        }
    }
}

@Composable
fun StudioScreen(
    state: PlayerUiState,
    onSelectSpectrumSpacing: (SpectrumSpacing) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onCycleSleepTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(24.dp)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 196.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_studio),
                style = MaterialTheme.typography.headlineMedium,
                color = LumenWhite
            )
        }

        // Electric cobalt LED spectrum analyzer lives here in Equalizer tab
        item {
            LedSpectrumVisualizer(
                levels = state.spectrumLevels,
                spacing = state.spectrumSpacing,
                isPlaying = state.isPlaying,
                onSelectSpacing = onSelectSpectrumSpacing
            )
        }

        // 5-band tactile Equalizer card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF141825), Color(0xFF0E111B)))
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.14f), cardShape)
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.section_eq),
                    style = MaterialTheme.typography.titleSmall,
                    color = LumenWhite
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EqPreset.entries.forEach { preset ->
                        val isSelected = state.eqPreset == preset
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isSelected) LumenCobalt.copy(alpha = 0.45f) else Color(0xFF1B2030)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) LumenCobaltBright.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.1f),
                                    RoundedCornerShape(18.dp)
                                )
                                .testTag("eq_preset_${preset.name.lowercase()}")
                                .clickable { onApplyEqPreset(preset) }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(preset.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) LumenWhite else LumenTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                EQ_BAND_LABELS.forEachIndexed { idx, label ->
                    val value = state.eqBands.getOrElse(idx) { 0f }
                    val dbValue = (value * 12f).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = LumenTextSecondary,
                            modifier = Modifier.width(50.dp)
                        )
                        Slider(
                            value = value,
                            onValueChange = { onUpdateEqBand(idx, it) },
                            valueRange = -1f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = LumenWhite,
                                activeTrackColor = LumenCobaltBright,
                                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("eq_slider_$idx")
                        )
                        Text(
                            text = "${if (dbValue > 0) "+" else ""}${dbValue}dB",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dbValue != 0) LumenCobaltBright else LumenTextSecondary,
                            modifier = Modifier.width(42.dp)
                        )
                    }
                }
            }
        }

        // Sleep Timer card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Color(0xFF121622))
                    .border(
                        1.dp,
                        if (state.sleepTimerMinutes != null) LumenAmber.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                        cardShape
                    )
                    .testTag("studio_sleep_timer_card")
                    .clickable { onCycleSleepTimer() }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(LumenAmber.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = stringResource(R.string.cd_sleep_timer),
                            tint = LumenAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.cd_sleep_timer),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = LumenWhite
                        )
                        Text(
                            text = if (state.sleepTimerMinutes != null) {
                                "Stops in ${formatDuration(state.sleepTimerRemainingSec)}"
                            } else {
                                "Tap to set 15, 30, or 60 min"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.sleepTimerMinutes != null) LumenAmber else LumenTextSecondary
                        )
                    }
                }

                Text(
                    text = if (state.sleepTimerMinutes != null) {
                        stringResource(R.string.sleep_timer_minutes, state.sleepTimerMinutes)
                    } else {
                        stringResource(R.string.sleep_timer_off)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (state.sleepTimerMinutes != null) LumenAmber else LumenTextSecondary
                )
            }
        }
    }
}
