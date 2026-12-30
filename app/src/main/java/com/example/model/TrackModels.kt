package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.LumenAmber
import com.example.ui.theme.LumenCobalt
import com.example.ui.theme.LumenCobaltBright
import com.example.ui.theme.LumenCyan
import com.example.ui.theme.LumenEmerald
import com.example.ui.theme.LumenMagenta
import com.example.ui.theme.LumenRose
import com.example.ui.theme.LumenViolet

enum class LumenTab(val labelRes: Int) {
    HOME(R.string.nav_home),
    SEARCH(R.string.nav_search),
    LIBRARY(R.string.nav_library),
    STUDIO(R.string.nav_studio)
}

enum class QuickAction(
    val labelRes: Int,
    val accent: Color
) {
    SEARCH(R.string.mode_search, LumenCyan),
    LIBRARY(R.string.mode_library, LumenViolet),
    LIKED(R.string.mode_liked, LumenRose),
    TIMER(R.string.mode_timer, LumenAmber),
    EQ(R.string.mode_eq, LumenEmerald)
}

// Locked to generous space.200 layout metrics across the entire app
object ListSpacingTokens {
    const val ITEM_SPACING_DP = 16
    const val CARD_VERTICAL_PADDING_DP = 14
    const val THUMBNAIL_SIZE_DP = 52
}

enum class SpectrumSpacing(val label: String, val tokenLabel: String, val gapDp: Float) {
    TIGHT("8 px", "\$spacing-03", 2.5f),
    MEDIUM("16 px", "\$spacing-05", 5f),
    WIDE("24 px", "\$spacing-06", 8f)
}

enum class RepeatMode {
    OFF, ALL, ONE
}

enum class EqPreset(val labelRes: Int, val bands: List<Float>) {
    STUDIO(R.string.eq_preset_studio, listOf(0.15f, 0.05f, 0.1f, 0.25f, 0.2f)),
    WARM(R.string.eq_preset_warm, listOf(0.45f, 0.3f, 0.05f, -0.15f, -0.2f)),
    DEEP(R.string.eq_preset_bass, listOf(0.75f, 0.4f, -0.05f, 0.1f, 0.15f)),
    AIR(R.string.eq_preset_air, listOf(-0.1f, 0.0f, 0.2f, 0.55f, 0.7f)),
    FLAT(R.string.eq_reset, listOf(0f, 0f, 0f, 0f, 0f))
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int,
    @DrawableRes val fallbackArtworkRes: Int,
    val albumArtUri: String? = null,
    val contentUri: String,
    val accent: Color,
    val secondaryAccent: Color,
    val waveform: List<Float>,
    val dateAddedSec: Long = 0L,
    val isImported: Boolean = false
)

data class PlayerUiState(
    val activeTab: LumenTab = LumenTab.HOME,
    val isNowPlayingOpen: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val isScanning: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val currentTrackId: String? = null,
    val isPlaying: Boolean = false,
    val positionSec: Float = 0f,
    val spectrumSpacing: SpectrumSpacing = SpectrumSpacing.MEDIUM,
    val favoriteIds: Set<String> = emptySet(),
    val recentTrackIds: List<String> = emptyList(),
    val playCounts: Map<String, Int> = emptyMap(),
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val eqBands: List<Float> = EqPreset.STUDIO.bands,
    val eqPreset: EqPreset? = EqPreset.STUDIO,
    val searchQuery: String = "",
    val sleepTimerMinutes: Int? = null,
    val sleepTimerRemainingSec: Int = 0,
    val showFavoritesOnly: Boolean = false,
    val statusBanner: String? = null,
    val spectrumLevels: List<Float> = List(26) { 0.16f }
) {
    val currentTrack: Track?
        get() = currentTrackId?.let { id -> tracks.find { it.id == id } } ?: tracks.firstOrNull()

    val progress: Float
        get() {
            val dur = currentTrack?.durationSec?.coerceAtLeast(1) ?: 1
            return (positionSec / dur.toFloat()).coerceIn(0f, 1f)
        }

    val recentlyPlayedTracks: List<Track>
        get() = recentTrackIds.mapNotNull { id -> tracks.find { it.id == id } }

    val mostPlayedTracks: List<Track>
        get() = tracks
            .filter { (playCounts[it.id] ?: 0) > 0 }
            .sortedByDescending { playCounts[it.id] ?: 0 }

    val filteredTracks: List<Track>
        get() {
            val base = if (showFavoritesOnly) {
                tracks.filter { favoriteIds.contains(it.id) }
            } else {
                tracks
            }
            val q = searchQuery.trim()
            if (q.isEmpty()) return base
            return base.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.artist.contains(q, ignoreCase = true) ||
                    it.album.contains(q, ignoreCase = true)
            }
        }
}

val EQ_BAND_LABELS = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

val TRACK_VISUAL_STYLES: List<Triple<Int, Color, Color>> = listOf(
    Triple(R.drawable.img_art_ember, LumenAmber, Color(0xFFD97236)),
    Triple(R.drawable.img_art_tidal, LumenCobaltBright, LumenCobalt),
    Triple(R.drawable.img_art_jade, LumenEmerald, LumenCyan),
    Triple(R.drawable.img_art_ultraviolet, LumenViolet, LumenMagenta)
)

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}
