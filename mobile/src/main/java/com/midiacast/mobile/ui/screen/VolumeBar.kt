package com.midiacast.mobile.ui.screen

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.midiacast.mobile.R
import com.midiacast.mobile.ui.theme.MostraTheme
import com.midiacast.protocol.Message
import kotlin.math.roundToInt

@Composable
fun VolumeBar(volume: Message.Volume, actions: MediaActions, modifier: Modifier = Modifier) {
    var dragged by remember { mutableStateOf<Float?>(null) }

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = actions.onMute) {
            Icon(
                painterResource(if (volume.muted) R.drawable.ic_volume_off else R.drawable.ic_volume),
                stringResource(if (volume.muted) R.string.unmute else R.string.mute),
            )
        }
        IconButton(onClick = { actions.onVolumeStep(-1) }) {
            Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.volume_down))
        }
        Slider(
            value = dragged ?: if (volume.muted) 0f else volume.percent.toFloat(),
            valueRange = 0f..100f,
            onValueChange = { dragged = it },
            onValueChangeFinished = {
                dragged?.let { actions.onVolumeSet(it.roundToInt()) }
                dragged = null
            },
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { actions.onVolumeStep(1) }) {
            Icon(painterResource(R.drawable.ic_add), stringResource(R.string.volume_up))
        }
    }
}

@Preview
@Composable
private fun VolumeBarPreview() {
    MostraTheme { VolumeBar(Message.Volume(40, false), MediaActions()) }
}
