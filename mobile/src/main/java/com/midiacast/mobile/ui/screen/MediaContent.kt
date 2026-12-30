package com.midiacast.mobile.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import com.midiacast.mobile.CastViewModel
import com.midiacast.mobile.R
import com.midiacast.mobile.data.CastState
import com.midiacast.protocol.MediaKind
import com.midiacast.protocol.Message
import java.util.Locale

@Composable
fun MediaContent(
    tvName: String,
    state: CastState,
    viewModel: CastViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val loader = remember(context) {
        ImageLoader.Builder(context).components { add(VideoFrameDecoder.Factory()) }.build()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        viewModel.addMedia(uris.map { it.toString() })
    }
    val current = state.items.firstOrNull { it.id == state.currentId }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.connected_to, tvName), modifier = Modifier.weight(1f))
            TextButton(onClick = viewModel::disconnect) { Text(stringResource(R.string.disconnect)) }
        }
        Button(
            onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.pick_media)) }
        state.error?.let { ErrorText(it) }
        if (state.items.isEmpty()) Text(stringResource(R.string.empty_media))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(104.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(state.items, key = { it.id }) { item ->
                val selected = item.id == state.currentId
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .border(
                            width = if (selected) 4.dp else 0.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                        )
                        .clickable { viewModel.show(item) },
                ) {
                    AsyncImage(
                        model = item.uri,
                        imageLoader = loader,
                        contentDescription = stringResource(R.string.media_thumbnail),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (item.kind == MediaKind.VIDEO) {
                        Surface(modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)) {
                            Text(stringResource(R.string.video_badge), modifier = Modifier.padding(4.dp))
                        }
                    }
                }
            }
        }

        if (current != null) {
            if (current.kind == MediaKind.VIDEO) {
                state.status?.let { PlaybackBar(it, viewModel::togglePlayback, viewModel::seek) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { viewModel.step(-1) }) { Text(stringResource(R.string.previous)) }
                TextButton(onClick = viewModel::stopMedia) { Text(stringResource(R.string.stop)) }
                TextButton(onClick = { viewModel.step(1) }) { Text(stringResource(R.string.next)) }
            }
        }
    }
}

@Composable
private fun PlaybackBar(
    status: Message.Status,
    onToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragged by remember { mutableStateOf<Float?>(null) }
    val duration = status.durationMs.coerceAtLeast(1).toFloat()

    Column(modifier = modifier) {
        Slider(
            value = dragged ?: status.positionMs.toFloat().coerceIn(0f, duration),
            valueRange = 0f..duration,
            onValueChange = { dragged = it },
            onValueChangeFinished = {
                dragged?.let { onSeek(it.toLong()) }
                dragged = null
            },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${formatTime(status.positionMs)} / ${formatTime(status.durationMs)}",
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onToggle) {
                Text(stringResource(if (status.playing) R.string.pause else R.string.play))
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    val seconds = millis / 1000
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
}
