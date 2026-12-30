package com.midiacast.tv.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.midiacast.protocol.MediaKind
import com.midiacast.tv.R
import com.midiacast.tv.TvViewModel
import com.midiacast.tv.data.ReceiverState
import com.midiacast.tv.ui.theme.MidiaCastTvTheme

@Composable
fun ReceiverScreen(viewModel: TvViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val media = state.media

    BackHandler(enabled = media != null, onBack = viewModel::dismissMedia)

    Surface(modifier = modifier.fillMaxSize()) {
        when (media?.kind) {
            null -> WaitingContent(state)
            MediaKind.PHOTO -> AsyncImage(
                model = media.url,
                contentDescription = stringResource(R.string.photo_description),
                onError = { viewModel.reportFailure(media.id) },
                modifier = Modifier.fillMaxSize(),
            )

            MediaKind.VIDEO -> VideoContent(media, viewModel)
        }
    }
}

@Composable
private fun WaitingContent(state: ReceiverState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (state.connected) {
            Text(stringResource(R.string.connected), style = MaterialTheme.typography.headlineMedium)
            return@Column
        }
        Text(stringResource(R.string.waiting_title), style = MaterialTheme.typography.headlineLarge)
        Text(
            stringResource(R.string.waiting_instructions, state.name),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(stringResource(R.string.pin_label), style = MaterialTheme.typography.titleMedium)
        Text(state.pin, fontSize = 72.sp, letterSpacing = 12.sp, color = MaterialTheme.colorScheme.primary)
        Text(
            state.address?.let { stringResource(R.string.address_label, it) }
                ?: stringResource(R.string.no_network),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Preview(widthDp = 960, heightDp = 540)
@Composable
private fun WaitingContentPreview() {
    MidiaCastTvTheme {
        Surface { WaitingContent(ReceiverState("Sala", "123456", "192.168.0.10:47800")) }
    }
}
