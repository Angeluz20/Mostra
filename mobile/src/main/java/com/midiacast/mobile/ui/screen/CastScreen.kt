package com.midiacast.mobile.ui.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midiacast.mobile.CastViewModel
import com.midiacast.mobile.data.Link

@Composable
fun CastScreen(viewModel: CastViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        val content = Modifier.padding(innerPadding)
        when (val link = state.link) {
            is Link.Connected -> MediaContent(link.tvName, state, viewModel, content)
            else -> ConnectContent(viewModel, link == Link.Connecting, state.error, content)
        }
    }
}
