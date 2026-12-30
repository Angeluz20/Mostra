package com.midiacast.mobile

import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.midiacast.mobile.data.NsdTvDiscovery
import com.midiacast.mobile.ui.screen.CastScreen
import com.midiacast.mobile.ui.theme.MostraTheme

class MainActivity : ComponentActivity() {
    private val viewModel: CastViewModel by viewModels {
        viewModelFactory {
            initializer {
                CastViewModel((application as MidiaCastApp).session, NsdTvDiscovery(applicationContext))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            MostraTheme {
                CastScreen(viewModel)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val direction = volumeDirection(keyCode) ?: return super.onKeyDown(keyCode, event)
        viewModel.stepVolume(direction)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        volumeDirection(keyCode) != null || super.onKeyUp(keyCode, event)

    private fun volumeDirection(keyCode: Int): Int? {
        if (viewModel.state.value.volume == null) return null
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> 1
            KeyEvent.KEYCODE_VOLUME_DOWN -> -1
            else -> null
        }
    }
}
