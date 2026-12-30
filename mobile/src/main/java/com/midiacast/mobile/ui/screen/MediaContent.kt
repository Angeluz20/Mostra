package com.midiacast.mobile.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import com.midiacast.mobile.CastViewModel
import com.midiacast.mobile.R
import com.midiacast.mobile.data.CastItem
import com.midiacast.mobile.data.CastState
import com.midiacast.mobile.ui.theme.MostraTheme
import com.midiacast.protocol.Message

data class MediaActions(
    val onDisconnect: () -> Unit = {},
    val onPick: () -> Unit = {},
    val onShow: (CastItem) -> Unit = {},
    val onPreview: (CastItem) -> Unit = {},
    val onStep: (Int) -> Unit = {},
    val onStop: () -> Unit = {},
    val onToggle: () -> Unit = {},
    val onSeek: (Long) -> Unit = {},
    val onVolumeStep: (Int) -> Unit = {},
    val onVolumeSet: (Int) -> Unit = {},
    val onMute: () -> Unit = {},
)

@Composable
fun rememberMediaPicker(onPicked: (List<String>) -> Unit): () -> Unit {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        onPicked(uris.map { it.toString() })
    }
    return { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }
}

@Composable
fun rememberThumbnailLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) {
        ImageLoader.Builder(context).components { add(VideoFrameDecoder.Factory()) }.build()
    }
}

@Composable
fun MediaContent(
    tvName: String,
    state: CastState,
    viewModel: CastViewModel,
    modifier: Modifier = Modifier,
) {
    var previewId by rememberSaveable { mutableStateOf<String?>(null) }
    val pickMedia = rememberMediaPicker(viewModel::addMedia)
    val preview = state.items.firstOrNull { it.id == previewId }

    if (preview != null) {
        ThrowPreview(
            item = preview,
            onSend = {
                viewModel.show(preview)
                previewId = null
            },
            onClose = { previewId = null },
            modifier = modifier,
        )
    } else {
        val actions = MediaActions(
            onDisconnect = viewModel::disconnect,
            onPick = pickMedia,
            onShow = viewModel::show,
            onPreview = { previewId = it.id },
            onStep = viewModel::step,
            onStop = viewModel::stopMedia,
            onToggle = viewModel::togglePlayback,
            onSeek = viewModel::seek,
            onVolumeStep = viewModel::stepVolume,
            onVolumeSet = viewModel::setVolume,
            onMute = viewModel::toggleMute,
        )
        MediaLayout(tvName, state, actions, modifier)
    }
}

@Composable
private fun MediaLayout(tvName: String, state: CastState, actions: MediaActions, modifier: Modifier = Modifier) {
    val loader = rememberThumbnailLoader()
    val index = state.items.indexOfFirst { it.id == state.currentId }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ConnectionBar(tvName, actions.onDisconnect)
        state.error?.let { ErrorText(it) }

        if (state.items.isEmpty()) {
            EmptyGallery(actions.onPick, Modifier.weight(1f))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(104.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                item { AddTile(actions.onPick) }
                items(state.items, key = { it.id }) { item ->
                    MediaTile(
                        item = item,
                        loader = loader,
                        selected = item.id == state.currentId,
                        onLongClick = { actions.onPreview(item) },
                    ) { actions.onShow(item) }
                }
            }
            if (index < 0) {
                Text(
                    stringResource(R.string.hold_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (index >= 0) NowPlaying(index, state.items.size, state.status, actions)
        state.volume?.let { VolumeBar(it, actions) }
    }
}

@Composable
fun ConnectionBar(tvName: String, onDisconnect: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Row(
            modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.connected_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(tvName, style = MaterialTheme.typography.titleMedium)
            }
            IconButton(onClick = onDisconnect) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.disconnect))
            }
        }
    }
}

@Composable
private fun EmptyGallery(onPick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painterResource(R.drawable.ic_tv),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(96.dp),
        )
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.empty_media),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PrimaryButton(stringResource(R.string.pick_media), R.drawable.ic_add, onPick)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113)
@Composable
private fun MediaLayoutPreview() {
    val item = CastItem("1", "", "video/mp4", 1)
    MostraTheme {
        MediaLayout("Smart TV", CastState(items = listOf(item), currentId = "1", volume = Message.Volume(40, false)), MediaActions())
    }
}
