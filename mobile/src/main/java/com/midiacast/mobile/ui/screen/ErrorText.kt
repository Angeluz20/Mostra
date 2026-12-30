package com.midiacast.mobile.ui.screen

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.midiacast.mobile.R
import com.midiacast.mobile.data.CastError
import com.midiacast.mobile.ui.theme.MostraTheme

@Composable
fun ErrorText(error: CastError, modifier: Modifier = Modifier) {
    val message = when (error) {
        CastError.WRONG_PIN -> R.string.error_wrong_pin
        CastError.LOCKED -> R.string.error_locked
        CastError.INCOMPATIBLE -> R.string.error_incompatible
        CastError.UNREACHABLE -> R.string.error_unreachable
        CastError.LOST -> R.string.error_lost
        CastError.PLAYBACK -> R.string.error_playback
        CastError.INVALID_CODE -> R.string.error_invalid_code
        CastError.SCANNER -> R.string.error_scanner
    }
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(stringResource(message), modifier = Modifier.padding(16.dp))
    }
}

@Preview
@Composable
private fun ErrorTextPreview() {
    MostraTheme { ErrorText(CastError.WRONG_PIN) }
}
