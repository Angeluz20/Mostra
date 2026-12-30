package com.midiacast.tv.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.midiacast.tv.R
import com.midiacast.tv.data.ReceiverState
import com.midiacast.tv.ui.theme.Ink
import com.midiacast.tv.ui.theme.MostraTvTheme

@Composable
fun WaitingContent(state: ReceiverState, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Brand()
            Text(stringResource(R.string.waiting_title), style = MaterialTheme.typography.headlineLarge)
            Step(1, stringResource(R.string.step_open))
            Step(2, stringResource(R.string.step_scan))
            Step(3, stringResource(R.string.step_pin, state.name))
            Text(
                stringResource(R.string.privacy),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                state.address?.let { stringResource(R.string.address_label, it) }
                    ?: stringResource(R.string.no_network),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.pairingLink?.let { PairingCard(it, state.pin) }
    }
}

@Composable
fun ConnectedContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.ic_logo), contentDescription = null, modifier = Modifier.size(120.dp))
        Text(
            stringResource(R.string.connected_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(stringResource(R.string.connected), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Brand(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.ic_logo), contentDescription = null, modifier = Modifier.size(56.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun Step(number: Int, text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            number.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PairingCard(link: String, pin: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(MaterialTheme.shapes.medium).background(Color.White).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        QrCode(link, Modifier.size(240.dp))
        Text(stringResource(R.string.pin_label), style = MaterialTheme.typography.labelLarge, color = Ink)
        Text(
            pin,
            fontSize = 36.sp,
            letterSpacing = 6.sp,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineLarge,
            color = Ink,
        )
    }
}

@Composable
private fun QrCode(content: String, modifier: Modifier = Modifier) {
    val matrix = remember(content) {
        QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 1))
    }
    val description = stringResource(R.string.qr_description)
    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        val cell = size.minDimension / matrix.width
        for (x in 0 until matrix.width) {
            for (y in 0 until matrix.height) {
                if (matrix[x, y]) drawRect(Ink, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
            }
        }
    }
}

@Preview(widthDp = 960, heightDp = 540)
@Composable
private fun WaitingContentPreview() {
    MostraTvTheme {
        Surface { WaitingContent(ReceiverState("Sala", "123456", "192.168.0.10", 47800)) }
    }
}
