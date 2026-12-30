package com.midiacast.mobile

import android.app.Application
import com.midiacast.mobile.data.CastSession
import com.midiacast.mobile.data.CastSessionImpl

class MidiaCastApp : Application() {
    val session: CastSession by lazy { CastSessionImpl(this) }
}
