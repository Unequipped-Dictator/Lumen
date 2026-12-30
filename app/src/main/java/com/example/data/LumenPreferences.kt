package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EqPreset
import com.example.model.SpectrumSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lumenDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumen_prefs")

data class StoredPreferences(
    val spectrumSpacing: SpectrumSpacing = SpectrumSpacing.MEDIUM,
    val favoriteIds: Set<String> = emptySet(),
    val recentTrackIds: List<String> = emptyList(),
    val playCounts: Map<String, Int> = emptyMap(),
    val importedUris: List<String> = emptyList(),
    val eqBands: List<Float> = EqPreset.STUDIO.bands
)

class LumenPreferences(private val context: Context) {

    private val keySpectrum = stringPreferencesKey("spectrum_spacing")
    private val keyFavorites = stringSetPreferencesKey("favorite_ids")
    private val keyRecent = stringPreferencesKey("recent_track_ids")
    private val keyPlayCounts = stringPreferencesKey("play_counts")
    private val keyImportedUris = stringPreferencesKey("imported_uris")
    private val keyEqBands = stringPreferencesKey("eq_bands")

    val flow: Flow<StoredPreferences> = context.lumenDataStore.data.map { prefs ->
        val spectrum = prefs[keySpectrum]?.let { name ->
            SpectrumSpacing.entries.find { it.name == name }
        } ?: SpectrumSpacing.MEDIUM

        val favorites = prefs[keyFavorites] ?: emptySet()

        val recent = prefs[keyRecent]
            ?.split("|")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        val counts = prefs[keyPlayCounts]
            ?.split("|")
            ?.mapNotNull { entry ->
                val parts = entry.split("=")
                if (parts.size == 2) {
                    val count = parts[1].toIntOrNull()
                    if (count != null && count > 0) parts[0] to count else null
                } else null
            }
            ?.toMap()
            ?: emptyMap()

        val imported = prefs[keyImportedUris]
            ?.split("\n")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        val eq = prefs[keyEqBands]?.split(",")?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == 5 }
            ?: EqPreset.STUDIO.bands

        StoredPreferences(
            spectrumSpacing = spectrum,
            favoriteIds = favorites,
            recentTrackIds = recent,
            playCounts = counts,
            importedUris = imported,
            eqBands = eq
        )
    }

    suspend fun saveSpectrumSpacing(spacing: SpectrumSpacing) {
        context.lumenDataStore.edit { it[keySpectrum] = spacing.name }
    }

    suspend fun saveFavorites(ids: Set<String>) {
        context.lumenDataStore.edit { it[keyFavorites] = ids }
    }

    suspend fun saveHistory(recent: List<String>, counts: Map<String, Int>) {
        context.lumenDataStore.edit {
            it[keyRecent] = recent.take(20).joinToString("|")
            it[keyPlayCounts] = counts.entries.joinToString("|") { (k, v) -> "$k=$v" }
        }
    }

    suspend fun saveImportedUris(uris: List<String>) {
        context.lumenDataStore.edit {
            it[keyImportedUris] = uris.distinct().joinToString("\n")
        }
    }

    suspend fun saveEqBands(bands: List<Float>) {
        context.lumenDataStore.edit {
            it[keyEqBands] = bands.joinToString(",")
        }
    }
}
