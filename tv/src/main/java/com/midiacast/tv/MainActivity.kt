package com.midiacast.tv

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.midiacast.tv.data.TvReceiverImpl
import com.midiacast.tv.ui.screen.ReceiverScreen
import com.midiacast.tv.ui.theme.MostraTvTheme
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    private val viewModel: TvViewModel by viewModels {
        viewModelFactory { initializer { TvViewModel(TvReceiverImpl(applicationContext)) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val staleCache = cacheDir.resolve("image_cache")
        thread { staleCache.deleteRecursively() }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MostraTvTheme {
                ReceiverScreen(viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.start()
    }

    override fun onStop() {
        viewModel.stop()
        super.onStop()
    }
}
