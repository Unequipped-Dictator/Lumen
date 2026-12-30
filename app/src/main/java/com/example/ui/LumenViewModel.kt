package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.LumenAudioEngine
import com.example.data.DeviceMusicRepository
import com.example.data.LumenPreferences
import com.example.model.EqPreset
import com.example.model.LumenTab
import com.example.model.PlayerUiState
import com.example.model.QuickAction
import com.example.model.RepeatMode
import com.example.model.SpectrumSpacing
import com.example.model.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class LumenViewModel(application: Application) : AndroidViewModel(application) {

    private val audioEngine = LumenAudioEngine(application)
    private val preferences = LumenPreferences(application)
    private val repository = DeviceMusicRepository(application)

    private val _uiState = MutableStateFlow(
        PlayerUiState(
            hasAudioPermission = hasAudioReadPermission()
        )
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null
    private var bannerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var loadedMediaTrackId: String? = null
    private var storedImportedUris: List<String> = emptyList()

    init {
        viewModelScope.launch {
            val initial = preferences.flow.first()
            storedImportedUris = initial.importedUris
            _uiState.update { state ->
                val matchingPreset = EqPreset.entries.find { preset ->
                    preset.bands.zip(initial.eqBands).all { (a, b) -> abs(a - b) < 0.01f }
                }
                state.copy(
                    spectrumSpacing = initial.spectrumSpacing,
                    favoriteIds = initial.favoriteIds,
                    recentTrackIds = initial.recentTrackIds,
                    playCounts = initial.playCounts,
                    eqBands = initial.eqBands,
                    eqPreset = matchingPreset
                )
            }
            audioEngine.updateEq(initial.eqBands)
            refreshLibrary(silent = true)
        }

        viewModelScope.launch {
            audioEngine.spectrum.collect { levels ->
                _uiState.update { state ->
                    if (state.isPlaying) state.copy(spectrumLevels = levels) else state
                }
            }
        }
    }

    fun hasAudioReadPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(
            getApplication(),
            perm
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun onPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasAudioPermission = granted) }
        if (granted) {
            refreshLibrary(silent = false)
        } else {
            showBanner("Audio permission denied — use Add Files")
        }
    }

    fun refreshLibrary(silent: Boolean = false) {
        val granted = hasAudioReadPermission()
        _uiState.update { it.copy(hasAudioPermission = granted, isScanning = true) }

        viewModelScope.launch {
            val deviceTracks = if (granted) repository.scanDeviceAudio() else emptyList()
            val importedTracks = storedImportedUris.mapNotNull { uriStr ->
                repository.loadTrackFromUri(Uri.parse(uriStr))
            }

            // Merge deduplicated by contentUri so imported files stay available alongside MediaStore
            val merged = (importedTracks + deviceTracks).distinctBy { it.contentUri }

            _uiState.update { state ->
                val validCurrent = state.currentTrackId?.takeIf { id ->
                    merged.any { it.id == id }
                } ?: state.recentTrackIds.firstOrNull { id ->
                    merged.any { it.id == id }
                } ?: merged.firstOrNull()?.id

                state.copy(
                    tracks = merged,
                    currentTrackId = validCurrent,
                    isScanning = false
                )
            }

            if (!silent) {
                showBanner(
                    if (merged.isEmpty()) "No audio files found on device"
                    else "Loaded ${merged.size} ${if (merged.size == 1) "song" else "songs"}"
                )
            }
        }
    }

    fun importLocalAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val addedTracks = mutableListOf<Track>()
            val newUriStrings = mutableListOf<String>()
            uris.forEach { uri ->
                val track = repository.loadTrackFromUri(uri)
                if (track != null) {
                    addedTracks += track
                    newUriStrings += uri.toString()
                }
            }
            if (addedTracks.isEmpty()) {
                showBanner("Could not read selected audio files")
                return@launch
            }

            storedImportedUris = (newUriStrings + storedImportedUris).distinct()
            preferences.saveImportedUris(storedImportedUris)

            _uiState.update { state ->
                val merged = (addedTracks + state.tracks).distinctBy { it.contentUri }
                state.copy(tracks = merged)
            }

            val first = addedTracks.first()
            playTrack(first.id, openNowPlaying = false)
            showBanner(
                if (addedTracks.size == 1) "Added ${first.title}"
                else "Added ${addedTracks.size} songs"
            )
        }
    }

    fun selectTab(tab: LumenTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                isNowPlayingOpen = false
            )
        }
    }

    fun openNowPlaying() {
        if (_uiState.value.currentTrack != null) {
            _uiState.update { it.copy(isNowPlayingOpen = true) }
        }
    }

    fun closeNowPlaying() {
        _uiState.update { it.copy(isNowPlayingOpen = false) }
    }

    fun onQuickAction(action: QuickAction) {
        when (action) {
            QuickAction.SEARCH -> selectTab(LumenTab.SEARCH)
            QuickAction.LIBRARY -> {
                _uiState.update { it.copy(showFavoritesOnly = false) }
                selectTab(LumenTab.LIBRARY)
            }
            QuickAction.LIKED -> {
                _uiState.update { it.copy(showFavoritesOnly = true) }
                selectTab(LumenTab.LIBRARY)
            }
            QuickAction.TIMER -> cycleSleepTimer()
            QuickAction.EQ -> selectTab(LumenTab.STUDIO)
        }
    }

    fun playTrack(trackId: String, openNowPlaying: Boolean = false) {
        val state = _uiState.value
        val track = state.tracks.find { it.id == trackId } ?: return

        if (state.currentTrackId == trackId && state.isPlaying) {
            if (openNowPlaying) {
                _uiState.update { it.copy(isNowPlayingOpen = true) }
            } else {
                pausePlayback()
            }
            return
        }

        val resumeSame = state.currentTrackId == trackId && loadedMediaTrackId == trackId
        val startPos = if (resumeSame) state.positionSec else 0f

        recordTrackPlayed(track.id)

        _uiState.update {
            it.copy(
                currentTrackId = track.id,
                positionSec = startPos,
                isPlaying = true,
                isNowPlayingOpen = if (openNowPlaying) true else it.isNowPlayingOpen
            )
        }

        if (resumeSame) {
            audioEngine.resume()
            startTicker()
        } else {
            startPlayback(track, startPos)
        }
    }

    private fun recordTrackPlayed(trackId: String) {
        val state = _uiState.value
        val updatedRecent = (listOf(trackId) + state.recentTrackIds.filter { it != trackId }).take(20)
        val updatedCounts = state.playCounts.toMutableMap().apply {
            put(trackId, (get(trackId) ?: 0) + 1)
        }
        _uiState.update {
            it.copy(
                recentTrackIds = updatedRecent,
                playCounts = updatedCounts
            )
        }
        viewModelScope.launch {
            preferences.saveHistory(updatedRecent, updatedCounts)
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        val track = state.currentTrack ?: return
        if (state.isPlaying) {
            pausePlayback()
        } else if (loadedMediaTrackId == track.id) {
            _uiState.update { it.copy(isPlaying = true) }
            audioEngine.resume()
            startTicker()
        } else {
            recordTrackPlayed(track.id)
            _uiState.update { it.copy(isPlaying = true) }
            startPlayback(track, state.positionSec)
        }
    }

    private fun startPlayback(track: Track, startSec: Float) {
        loadedMediaTrackId = track.id
        audioEngine.updateEq(_uiState.value.eqBands)
        audioEngine.play(
            track = track,
            startSec = startSec,
            onCompletion = {
                viewModelScope.launch { onTrackCompleted() }
            },
            onError = { msg ->
                viewModelScope.launch {
                    loadedMediaTrackId = null
                    pausePlayback()
                    showBanner(msg)
                }
            }
        )
        startTicker()
    }

    private fun pausePlayback() {
        audioEngine.pause()
        tickerJob?.cancel()
        tickerJob = null
        _uiState.update { state ->
            state.copy(
                isPlaying = false,
                spectrumLevels = state.spectrumLevels.map { (it * 0.45f).coerceAtLeast(0.12f) }
            )
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive && _uiState.value.isPlaying) {
                delay(200L)
                val pos = audioEngine.getPositionSec()
                if (pos != null) {
                    _uiState.update { it.copy(positionSec = pos) }
                }
            }
        }
    }

    private fun onTrackCompleted() {
        val state = _uiState.value
        when (state.repeatMode) {
            RepeatMode.ONE -> {
                val track = state.currentTrack ?: return
                _uiState.update { it.copy(positionSec = 0f) }
                startPlayback(track, 0f)
            }
            RepeatMode.ALL -> skipNext()
            RepeatMode.OFF -> {
                val idx = state.tracks.indexOfFirst { it.id == state.currentTrackId }
                if (idx in 0 until state.tracks.lastIndex) {
                    skipNext()
                } else {
                    pausePlayback()
                    _uiState.update { it.copy(positionSec = 0f) }
                }
            }
        }
    }

    fun seekToFraction(fraction: Float) {
        val track = _uiState.value.currentTrack ?: return
        val targetSec = fraction.coerceIn(0f, 1f) * track.durationSec.toFloat()
        _uiState.update { it.copy(positionSec = targetSec) }
        audioEngine.seekTo(targetSec)
    }

    fun skipNext() {
        val state = _uiState.value
        if (state.tracks.isEmpty()) return
        val nextTrack = if (state.isShuffle && state.tracks.size > 1) {
            state.tracks.filter { it.id != state.currentTrackId }.random()
        } else {
            val idx = state.tracks.indexOfFirst { it.id == state.currentTrackId }
            state.tracks[(idx + 1) % state.tracks.size]
        }
        recordTrackPlayed(nextTrack.id)
        _uiState.update {
            it.copy(
                currentTrackId = nextTrack.id,
                positionSec = 0f,
                isPlaying = true
            )
        }
        startPlayback(nextTrack, 0f)
    }

    fun skipPrevious() {
        val state = _uiState.value
        if (state.tracks.isEmpty()) return
        if (state.positionSec > 4f) {
            seekToFraction(0f)
            return
        }
        val idx = state.tracks.indexOfFirst { it.id == state.currentTrackId }
        val prevIdx = if (idx <= 0) state.tracks.lastIndex else idx - 1
        val prevTrack = state.tracks[prevIdx]
        recordTrackPlayed(prevTrack.id)
        _uiState.update {
            it.copy(
                currentTrackId = prevTrack.id,
                positionSec = 0f,
                isPlaying = true
            )
        }
        startPlayback(prevTrack, 0f)
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(isShuffle = !it.isShuffle) }
    }

    fun cycleRepeatMode() {
        _uiState.update { state ->
            val next = when (state.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            state.copy(repeatMode = next)
        }
    }

    fun toggleFavorite(trackId: String) {
        val current = _uiState.value.favoriteIds
        val updated = if (current.contains(trackId)) current - trackId else current + trackId
        _uiState.update { it.copy(favoriteIds = updated) }
        viewModelScope.launch { preferences.saveFavorites(updated) }
    }

    fun setSpectrumSpacing(spacing: SpectrumSpacing) {
        _uiState.update { it.copy(spectrumSpacing = spacing) }
        viewModelScope.launch { preferences.saveSpectrumSpacing(spacing) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setShowFavoritesOnly(favoritesOnly: Boolean) {
        _uiState.update { it.copy(showFavoritesOnly = favoritesOnly) }
    }

    fun updateEqBand(index: Int, value: Float) {
        val current = _uiState.value.eqBands.toMutableList()
        if (index !in current.indices) return
        current[index] = value.coerceIn(-1f, 1f)
        _uiState.update { it.copy(eqBands = current, eqPreset = null) }
        audioEngine.updateEq(current)
        viewModelScope.launch { preferences.saveEqBands(current) }
    }

    fun applyEqPreset(preset: EqPreset) {
        _uiState.update { it.copy(eqBands = preset.bands, eqPreset = preset) }
        audioEngine.updateEq(preset.bands)
        viewModelScope.launch { preferences.saveEqBands(preset.bands) }
        showBanner("EQ · ${getApplication<Application>().getString(preset.labelRes)}")
    }

    fun cycleSleepTimer() {
        val next = when (_uiState.value.sleepTimerMinutes) {
            null -> 15
            15 -> 30
            30 -> 60
            else -> null
        }
        sleepTimerJob?.cancel()
        if (next == null) {
            _uiState.update { it.copy(sleepTimerMinutes = null, sleepTimerRemainingSec = 0) }
            showBanner("Sleep timer off")
            return
        }
        _uiState.update { it.copy(sleepTimerMinutes = next, sleepTimerRemainingSec = next * 60) }
        showBanner("Sleep timer · $next min")
        sleepTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val remaining = _uiState.value.sleepTimerRemainingSec - 1
                if (remaining <= 0) {
                    pausePlayback()
                    _uiState.update { it.copy(sleepTimerMinutes = null, sleepTimerRemainingSec = 0) }
                    showBanner("Playback paused by timer")
                    break
                } else {
                    _uiState.update { it.copy(sleepTimerRemainingSec = remaining) }
                }
            }
        }
    }

    private fun showBanner(text: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = text) }
        bannerJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        bannerJob?.cancel()
        sleepTimerJob?.cancel()
        audioEngine.release()
    }
}
