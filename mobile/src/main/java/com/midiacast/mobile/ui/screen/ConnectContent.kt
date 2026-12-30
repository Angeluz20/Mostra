package com.midiacast.mobile.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.midiacast.mobile.CastViewModel
import com.midiacast.mobile.R
import com.midiacast.mobile.Target
import com.midiacast.mobile.data.CastError
import com.midiacast.mobile.data.Tv
import com.midiacast.mobile.ui.theme.MostraTheme
import com.midiacast.protocol.PIN_LENGTH
import kotlinx.coroutines.android.awaitFrame

@Composable
fun ConnectContent(
    viewModel: CastViewModel,
    connecting: Boolean,
    error: CastError?,
    modifier: Modifier = Modifier,
) {
    val tvs by viewModel.tvs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var target by remember { mutableStateOf<Target?>(null) }

    ConnectLayout(
        tvs = tvs,
        connecting = connecting,
        error = error,
        onScan = {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build()
            GmsBarcodeScanning.getClient(context, options)
                .startScan()
                .addOnSuccessListener { viewModel.connectScanned(it.rawValue.orEmpty()) }
                .addOnFailureListener { viewModel.reportScannerFailure() }
        },
        onSelect = { target = it },
        modifier = modifier,
    )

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
private fun ConnectLayout(
    tvs: List<Tv>,
    connecting: Boolean,
    error: CastError?,
    onScan: () -> Unit,
    onSelect: (Target) -> Unit,
    modifier: Modifier = Modifier,
) {
    var manual by rememberSaveable { mutableStateOf(false) }
    var address by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header()
        error?.let { ErrorText(it) }
        ScanSection(connecting, onScan)
        Text(
            stringResource(R.string.tvs_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
        if (tvs.isEmpty()) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.searching),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        tvs.forEach { tv -> TvRow(tv, enabled = !connecting) { onSelect(Target.Discovered(tv)) } }
        TextButton(
            onClick = { manual = !manual },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) { Text(stringResource(R.string.manual_title)) }
        Text(
            stringResource(R.string.privacy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (manual) {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                placeholder = { Text(stringResource(R.string.address_hint)) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                onClick = { onSelect(Target.Manual(address)) },
                enabled = address.isNotBlank() && !connecting,
                modifier = Modifier.align(Alignment.End),
            ) { Text(stringResource(R.string.connect)) }
        }
    }
}

@Composable
private fun Header(modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Image(painterResource(R.drawable.ic_logo), contentDescription = null, modifier = Modifier.size(48.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
        Text(stringResource(R.string.tagline), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ScanSection(connecting: Boolean, onScan: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PrimaryButton(
            text = stringResource(if (connecting) R.string.connecting else R.string.scan_button),
            icon = R.drawable.ic_qr,
            onClick = onScan,
            enabled = !connecting,
        )
        Text(
            stringResource(R.string.scan_subtitle),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun TvRow(tv: Tv, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier = modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick)) {
        Row(
            modifier = Modifier.padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_tv), contentDescription = null)
            Text(tv.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(painterResource(R.drawable.ic_chevron), contentDescription = null)
        }
        HorizontalDivider()
    }
}

@Composable
private fun PinDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    var pin by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(R.string.pin_title)) },
        text = {
            BasicTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit).take(PIN_LENGTH) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                decorationBox = { PinBoxes(pin) },
            )
            LaunchedEffect(Unit) {
                awaitFrame()
                focus.requestFocus()
            }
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

@Composable
private fun PinBoxes(pin: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(PIN_LENGTH) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(pin.getOrNull(index)?.toString() ?: "·", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113)
@Composable
private fun ConnectLayoutPreview() {
    MostraTheme {
        ConnectLayout(listOf(Tv("Smart TV")), connecting = false, error = null, onScan = {}, onSelect = {})
    }
}
