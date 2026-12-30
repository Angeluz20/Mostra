package com.midiacast.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.midiacast.mobile.data.NsdTvDiscovery
import com.midiacast.mobile.ui.screen.CastScreen
import com.midiacast.mobile.ui.theme.MidiaCastTheme

class MainActivity : ComponentActivity() {
    private val viewModel: CastViewModel by viewModels {
        viewModelFactory {
            initializer {
                CastViewModel((application as MidiaCastApp).session, NsdTvDiscovery(applicationContext))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MidiaCastTheme {
                CastScreen(viewModel)
            }
        }
    }
}
