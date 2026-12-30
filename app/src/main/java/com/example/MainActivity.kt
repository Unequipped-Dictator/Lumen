package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.LumenTab
import com.example.ui.LumenViewModel
import com.example.ui.components.AuroraBackground
import com.example.ui.components.GlassPillDock
import com.example.ui.components.MiniNowPlayingBar
import com.example.ui.components.NowPlayingOverlay
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlayerHomeScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.LumenCobaltBright
import com.example.ui.theme.LumenTheme
import com.example.ui.theme.LumenWhite

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            LumenTheme {
                LumenApp()
            }
        }
    }
}

@Composable
fun LumenApp(viewModel: LumenViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Audio-only permission launcher for scanning downloaded device music via MediaStore
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionResult(granted)
    }

    // Zero-permission document picker for adding individual/multiple downloaded audio files
    val multiAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                }
            }
            viewModel.importLocalAudioFiles(uris)
        }
    }

    val requestScan: () -> Unit = {
        if (viewModel.hasAudioReadPermission()) {
            viewModel.refreshLibrary(silent = false)
        } else {
            permissionLauncher.launch(audioPermission)
        }
    }

    val openAudioPicker: () -> Unit = {
        multiAudioPicker.launch(arrayOf("audio/*"))
    }

    // Back dismisses full-screen Now Playing first, then returns from secondary tabs to Home
    BackHandler(enabled = state.isNowPlayingOpen) {
        viewModel.closeNowPlaying()
    }
    BackHandler(enabled = !state.isNowPlayingOpen && state.activeTab != LumenTab.HOME) {
        viewModel.selectTab(LumenTab.HOME)
    }

    val currentAccent = state.currentTrack?.accent ?: LumenCobaltBright

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground(
            accentColor = currentAccent,
            isPlaying = state.isPlaying
        )

        // Adaptive centered main content container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = state.activeTab,
                transitionSpec = {
                    fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                label = "lumen_tab_content"
            ) { tab ->
                when (tab) {
                    LumenTab.HOME -> PlayerHomeScreen(
                        state = state,
                        onPlayTrack = { trackId -> viewModel.playTrack(trackId) },
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onQuickAction = viewModel::onQuickAction,
                        onRequestScan = requestScan,
                        onAddFiles = openAudioPicker
                    )

                    LumenTab.SEARCH -> SearchScreen(
                        state = state,
                        onQueryChange = viewModel::updateSearchQuery,
                        onPlayTrack = { trackId -> viewModel.playTrack(trackId) }
                    )

                    LumenTab.LIBRARY -> LibraryScreen(
                        state = state,
                        onPlayTrack = { trackId -> viewModel.playTrack(trackId) },
                        onSetShowFavoritesOnly = viewModel::setShowFavoritesOnly,
                        onRequestScan = requestScan,
                        onAddFiles = openAudioPicker
                    )

                    LumenTab.STUDIO -> StudioScreen(
                        state = state,
                        onSelectSpectrumSpacing = viewModel::setSpectrumSpacing,
                        onUpdateEqBand = viewModel::updateEqBand,
                        onApplyEqPreset = viewModel::applyEqPreset,
                        onCycleSleepTimer = viewModel::cycleSleepTimer
                    )
                }
            }
        }

        // Bottom floating stack: frosted Mini Now Playing bar directly above GlassPillDock
        AnimatedVisibility(
            visible = !state.isNowPlayingOpen,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                MiniNowPlayingBar(
                    track = state.currentTrack,
                    isPlaying = state.isPlaying,
                    progress = state.progress,
                    onOpenNowPlaying = viewModel::openNowPlaying,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onNext = viewModel::skipNext,
                    onAddFilesClick = requestScan
                )
                GlassPillDock(
                    activeTab = state.activeTab,
                    onSelectTab = viewModel::selectTab
                )
            }
        }

        // Full-screen Now Playing view opened by tapping MiniNowPlayingBar
        AnimatedVisibility(
            visible = state.isNowPlayingOpen && state.currentTrack != null,
            enter = fadeIn(tween(220)) + slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { it / 2 }
            ),
            exit = fadeOut(tween(180)) + slideOutVertically(
                animationSpec = tween(220),
                targetOffsetY = { it / 2 }
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            state.currentTrack?.let { track ->
                NowPlayingOverlay(
                    track = track,
                    isPlaying = state.isPlaying,
                    progress = state.progress,
                    positionSec = state.positionSec,
                    isFavorite = state.favoriteIds.contains(track.id),
                    isShuffle = state.isShuffle,
                    repeatMode = state.repeatMode,
                    playCount = state.playCounts[track.id] ?: 0,
                    onDismiss = viewModel::closeNowPlaying,
                    onOpenEqualizer = {
                        viewModel.closeNowPlaying()
                        viewModel.selectTab(LumenTab.STUDIO)
                    },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onPrevious = viewModel::skipPrevious,
                    onNext = viewModel::skipNext,
                    onSeek = viewModel::seekToFraction,
                    onToggleFavorite = { viewModel.toggleFavorite(track.id) },
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode
                )
            }
        }

        // Transient floating frosted toast banner
        AnimatedVisibility(
            visible = state.statusBanner != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 62.dp)
        ) {
            state.statusBanner?.let { text ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xD91A1F31))
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium,
                        color = LumenWhite
                    )
                }
            }
        }
    }
}
