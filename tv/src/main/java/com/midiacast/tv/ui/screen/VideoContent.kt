package com.midiacast.tv.ui.screen

import androidx.annotation.OptIn
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.midiacast.tv.TvViewModel
import com.midiacast.tv.data.PlayerCommand
import com.midiacast.tv.data.RemoteMedia
import kotlinx.coroutines.delay

private const val SEEK_STEP_MS = 10_000L
private const val STATUS_INTERVAL_MS = 500L

@OptIn(UnstableApi::class)
@Composable
fun VideoContent(media: RemoteMedia, viewModel: TvViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }
    val focus = remember { FocusRequester() }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { player.pause() }

    DisposableEffect(media.sequence) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) = viewModel.reportFailure(media.id)
        }
        player.addListener(listener)
        player.setMediaItem(MediaItem.fromUri(media.url))
        player.prepare()
        player.playWhenReady = true
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player) {
        viewModel.commands.collect { player.apply(it) }
    }

    LaunchedEffect(media.sequence) {
        focus.requestFocus()
        while (true) {
            val duration = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
            viewModel.reportStatus(media.id, player.currentPosition, duration, player.isPlaying)
            delay(STATUS_INTERVAL_MS)
        }
    }

    AndroidView(
        factory = {
            PlayerView(it).apply {
                useController = false
                isFocusable = false
                this.player = player
            }
        },
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focus)
            .onKeyEvent { event ->
                val command = when (event.key) {
                    Key.DirectionCenter, Key.Enter, Key.MediaPlayPause -> PlayerCommand.Toggle
                    Key.DirectionLeft, Key.MediaRewind -> PlayerCommand.SeekBy(-SEEK_STEP_MS)
                    Key.DirectionRight, Key.MediaFastForward -> PlayerCommand.SeekBy(SEEK_STEP_MS)
                    else -> return@onKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) player.apply(command)
                true
            }
            .focusable(),
    )
}

private fun Player.apply(command: PlayerCommand) {
    when (command) {
        PlayerCommand.Play -> play()
        PlayerCommand.Pause -> pause()
        PlayerCommand.Toggle -> if (isPlaying) pause() else play()
        is PlayerCommand.SeekTo -> seekTo(command.positionMs.coerceAtLeast(0))
        is PlayerCommand.SeekBy -> seekTo((currentPosition + command.deltaMs).coerceAtLeast(0))
    }
}
