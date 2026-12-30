package com.midiacast.mobile.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.midiacast.mobile.R
import com.midiacast.mobile.data.CastItem
import com.midiacast.mobile.ui.theme.MostraTheme

@Composable
fun ThrowPreview(item: CastItem, onSend: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val loader = rememberThumbnailLoader()
    var dragged by remember { mutableFloatStateOf(0f) }
    val send by rememberUpdatedState(onSend)
    val close by rememberUpdatedState(onClose)

    BackHandler(onBack = onClose)

    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(item.id) {
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        if (dragged < -SwipeDistance.toPx()) send()
                        if (dragged > SwipeDistance.toPx()) close()
                        dragged = 0f
                    },
                    onDragCancel = { dragged = 0f },
                ) { _, amount -> dragged += amount }
            }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.only_you), color = MaterialTheme.colorScheme.onSurfaceVariant)
        AsyncImage(
            model = item.uri,
            imageLoader = loader,
            contentDescription = stringResource(R.string.media_thumbnail),
            modifier = Modifier.weight(1f).fillMaxWidth().graphicsLayer { translationY = dragged },
        )
        Text(stringResource(R.string.swipe_up_hint), style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onClose) { Text(stringResource(R.string.close)) }
            Button(onClick = onSend) { Text(stringResource(R.string.send)) }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113)
@Composable
private fun ThrowPreviewPreview() {
    MostraTheme { ThrowPreview(CastItem("1", "", "video/mp4", 1), {}, {}) }
}
