package com.midiacast.tv.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.midiacast.protocol.Message
import com.midiacast.protocol.volumeIndex
import com.midiacast.protocol.volumePercent
import com.midiacast.protocol.volumeStepped

class TvVolume(private val context: Context, private val onChanged: () -> Unit) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private var receiver: BroadcastReceiver? = null

    fun start() {
        if (receiver != null) return
        val changes = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = onChanged()
        }
        val filter = IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction("android.media.STREAM_MUTE_CHANGED_ACTION")
        }
        ContextCompat.registerReceiver(context, changes, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiver = changes
    }

    fun stop() {
        receiver?.let(context::unregisterReceiver)
        receiver = null
    }

    fun current(): Message.Volume? {
        if (audio.isVolumeFixed) return null
        return Message.Volume(volumePercent(index(), max()), audio.isStreamMute(STREAM))
    }

    fun step(direction: Int) = change { volumeStepped(index(), direction, max()) }

    fun set(percent: Int) = change { volumeIndex(percent, max()) }

    fun toggleMute() = adjust { audio.adjustStreamVolume(STREAM, AudioManager.ADJUST_TOGGLE_MUTE, FLAGS) }

    private fun change(target: () -> Int) = adjust {
        if (audio.isStreamMute(STREAM)) audio.adjustStreamVolume(STREAM, AudioManager.ADJUST_UNMUTE, 0)
        audio.setStreamVolume(STREAM, target(), FLAGS)
    }

    private fun adjust(action: () -> Unit) {
        if (audio.isVolumeFixed) return
        try {
            action()
        } catch (e: SecurityException) {
            Log.w(TAG, "Volume change refused", e)
        }
    }

    private fun index() = audio.getStreamVolume(STREAM)

    private fun max() = audio.getStreamMaxVolume(STREAM)

    private companion object {
        const val TAG = "TvVolume"
        const val STREAM = AudioManager.STREAM_MUSIC
        const val FLAGS = AudioManager.FLAG_SHOW_UI
    }
}
