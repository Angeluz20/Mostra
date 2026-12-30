package com.midiacast.mobile.ui.screen

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.midiacast.mobile.R
import com.midiacast.mobile.data.CastError

@Composable
fun ErrorText(error: CastError, modifier: Modifier = Modifier) {
    val message = when (error) {
        CastError.WRONG_PIN -> R.string.error_wrong_pin
        CastError.LOCKED -> R.string.error_locked
        CastError.INCOMPATIBLE -> R.string.error_incompatible
        CastError.UNREACHABLE -> R.string.error_unreachable
        CastError.LOST -> R.string.error_lost
        CastError.PLAYBACK -> R.string.error_playback
    }
    Text(stringResource(message), color = MaterialTheme.colorScheme.error, modifier = modifier)
}
