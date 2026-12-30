package com.midiacast.mobile.ui.screen

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.midiacast.mobile.R
import com.midiacast.mobile.ui.theme.MostraTheme
import com.midiacast.protocol.Message
import java.util.Locale

val SwipeDistance = 96.dp

@Composable
fun NowPlaying(
    index: Int,
    total: Int,
    status: Message.Status?,
    actions: MediaActions,
    modifier: Modifier = Modifier,
) {
    val onStop by rememberUpdatedState(actions.onStop)
    Card(
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth().pointerInput(Unit) {
            var dragged = 0f
            detectVerticalDragGestures(
                onDragStart = { dragged = 0f },
                onDragEnd = { if (dragged > SwipeDistance.toPx()) onStop() },
            ) { _, amount -> dragged += amount }
        },
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(R.string.now_on_tv),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(R.string.now_video, index + 1, total),
                style = MaterialTheme.typography.titleMedium,
            )
            if (status != null) SeekBar(status, actions.onSeek)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = actions.onStop) {
                    Icon(painterResource(R.drawable.ic_stop), stringResource(R.string.stop))
                }
                IconButton(onClick = { actions.onStep(-1) }) {
                    Icon(painterResource(R.drawable.ic_previous), stringResource(R.string.previous))
                }
                val playing = status?.playing == true
                CircleButton(
                    icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                    description = stringResource(if (playing) R.string.pause else R.string.play),
                    onClick = actions.onToggle,
                )
                IconButton(onClick = { actions.onStep(1) }) {
                    Icon(painterResource(R.drawable.ic_next), stringResource(R.string.next))
                }
            }
            Text(
                stringResource(R.string.swipe_down_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SeekBar(status: Message.Status, onSeek: (Long) -> Unit, modifier: Modifier = Modifier) {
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(status.positionMs), style = MaterialTheme.typography.labelMedium)
            Text(formatTime(status.durationMs), style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun formatTime(millis: Long): String {
    val seconds = millis / 1000
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
}

@Preview
@Composable
private fun NowPlayingPreview() {
    MostraTheme {
        NowPlaying(0, 3, null, MediaActions())
    }
}
