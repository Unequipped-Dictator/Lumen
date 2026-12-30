package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.Track

@Composable
fun TrackArtwork(
    track: Track,
    contentDescription: String? = stringResource(R.string.cd_album_art),
    modifier: Modifier = Modifier
) {
    val fallbackPainter = painterResource(track.fallbackArtworkRes)
    if (LocalInspectionMode.current || track.albumArtUri.isNullOrBlank()) {
        AsyncImage(
            model = track.fallbackArtworkRes,
            contentDescription = contentDescription,
            placeholder = fallbackPainter,
            error = fallbackPainter,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        val context = LocalContext.current
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(track.albumArtUri)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            placeholder = fallbackPainter,
            error = fallbackPainter,
            fallback = fallbackPainter,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}
