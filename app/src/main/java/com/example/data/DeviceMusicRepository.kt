package com.example.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.R
import com.example.model.TRACK_VISUAL_STYLES
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class DeviceMusicRepository(private val context: Context) {

    suspend fun scanDeviceAudio(): List<Track> = withContext(Dispatchers.IO) {
        val result = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 3000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        val albumArtBase = Uri.parse("content://media/external/audio/albumart")

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Track"
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") {
                        "Unknown Artist"
                    } else {
                        rawArtist
                    }
                    val rawAlbum = cursor.getString(albumCol)
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") {
                        context.getString(R.string.local_file_label)
                    } else {
                        rawAlbum
                    }
                    val albumId = cursor.getLong(albumIdCol)
                    val durationSec = (cursor.getLong(durCol) / 1000L).toInt().coerceAtLeast(1)
                    val dateAdded = cursor.getLong(dateCol)

                    val contentUri = ContentUris.withAppendedId(collection, mediaId).toString()
                    val albumArtUri = ContentUris.withAppendedId(albumArtBase, albumId).toString()
                    val styleIdx = abs(mediaId.hashCode()) % TRACK_VISUAL_STYLES.size
                    val style = TRACK_VISUAL_STYLES[styleIdx]

                    result += Track(
                        id = "media_$mediaId",
                        title = title,
                        artist = artist,
                        album = album,
                        durationSec = durationSec,
                        fallbackArtworkRes = style.first,
                        albumArtUri = albumArtUri,
                        contentUri = contentUri,
                        accent = style.second,
                        secondaryAccent = style.third,
                        waveform = buildWaveform(seed = mediaId.hashCode()),
                        dateAddedSec = dateAdded,
                        isImported = false
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        } catch (_: Exception) {
            return@withContext emptyList()
        }

        result
    }

    suspend fun loadTrackFromUri(uri: Uri): Track? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "Audio File"
        try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            displayName = cursor.getString(idx)
                                ?.substringBeforeLast('.')
                                ?.ifBlank { displayName }
                                ?: displayName
                        }
                    }
                }
        } catch (_: Exception) {
            return@withContext null
        }

        var artist = "Unknown Artist"
        var album = context.getString(R.string.local_file_label)
        var durationSec = 180
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }?.let { displayName = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.let { ms ->
                    durationSec = (ms / 1000L).toInt().coerceAtLeast(1)
                }
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        val uriStr = uri.toString()
        val id = "uri_${uriStr.hashCode().toUInt()}"
        val style = TRACK_VISUAL_STYLES[abs(uriStr.hashCode()) % TRACK_VISUAL_STYLES.size]

        Track(
            id = id,
            title = displayName,
            artist = artist,
            album = album,
            durationSec = durationSec,
            fallbackArtworkRes = style.first,
            albumArtUri = null,
            contentUri = uriStr,
            accent = style.second,
            secondaryAccent = style.third,
            waveform = buildWaveform(seed = uriStr.hashCode()),
            dateAddedSec = System.currentTimeMillis() / 1000L,
            isImported = true
        )
    }

    private fun buildWaveform(seed: Int, count: Int = 44): List<Float> {
        val s = abs(seed % 1000)
        return List(count) { i ->
            val t = i.toFloat() / (count - 1).coerceAtLeast(1)
            val env = 0.28f + 0.72f * sin(t * PI).toFloat()
            val detail = abs(sin((i * 0.73f + s * 1.9f).toDouble())).toFloat()
            val micro = abs(sin((i * 1.65f + s * 0.6f).toDouble())).toFloat()
            (env * (0.38f + 0.42f * detail + 0.20f * micro)).coerceIn(0.14f, 1.0f)
        }
    }
}
