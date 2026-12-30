package com.midiacast.mobile.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midiacast.mobile.CastViewModel
import com.midiacast.mobile.R
import com.midiacast.mobile.Target
import com.midiacast.mobile.data.CastError
import com.midiacast.protocol.PIN_LENGTH

@Composable
fun ConnectContent(
    viewModel: CastViewModel,
    connecting: Boolean,
    error: CastError?,
    modifier: Modifier = Modifier,
) {
    val tvs by viewModel.tvs.collectAsStateWithLifecycle()
    var address by rememberSaveable { mutableStateOf("") }
    var target by remember { mutableStateOf<Target?>(null) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.tvs_title), style = MaterialTheme.typography.headlineSmall)
        if (connecting) {
            CircularProgressIndicator()
            Text(stringResource(R.string.connecting))
        }
        error?.let { ErrorText(it) }
        if (tvs.isEmpty()) Text(stringResource(R.string.searching))
        tvs.forEach { tv ->
            Button(
                onClick = { target = Target.Discovered(tv) },
                enabled = !connecting,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(tv.name) }
        }
        Text(stringResource(R.string.manual_title), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            placeholder = { Text(stringResource(R.string.address_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = { target = Target.Manual(address) },
            enabled = address.isNotBlank() && !connecting,
        ) { Text(stringResource(R.string.connect)) }
    }

    target?.let { selected ->
        PinDialog(
            onConfirm = {
                viewModel.connect(selected, it)
                target = null
            },
            onDismiss = { target = null },
        )
    }
}

@Composable
private fun PinDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    var pin by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(R.string.pin_title)) },
        text = {
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit).take(PIN_LENGTH) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pin) }, enabled = pin.length == PIN_LENGTH) {
                Text(stringResource(R.string.connect))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
