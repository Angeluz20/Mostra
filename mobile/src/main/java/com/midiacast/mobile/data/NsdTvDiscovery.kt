package com.midiacast.mobile.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import com.midiacast.protocol.SERVICE_TYPE
import kotlin.coroutines.resume
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class NsdTvDiscovery(context: Context) : TvDiscovery {
    private val nsd = context.getSystemService(NsdManager::class.java)
    private val resolving = Mutex()

    override fun tvs(): Flow<List<Tv>> = callbackFlow {
        val found = linkedSetOf<String>()
        fun publish() {
            trySend(synchronized(found) { found.map(::Tv) })
        }
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) = publish()
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                synchronized(found) { found += serviceInfo.serviceName }
                publish()
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                synchronized(found) { found -= serviceInfo.serviceName }
                publish()
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "Discovery failed: $errorCode")
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        awaitClose { runCatching { nsd.stopServiceDiscovery(listener) } }
    }

    @Suppress("DEPRECATION")
    override suspend fun resolve(tv: Tv): TvEndpoint? = resolving.withLock {
        withTimeoutOrNull(RESOLVE_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val info = NsdServiceInfo().apply {
                    serviceName = tv.name
                    serviceType = SERVICE_TYPE
                }
                nsd.resolveService(
                    info,
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                            if (continuation.isActive) continuation.resume(null)
                        }

                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            val host = serviceInfo.host?.hostAddress
                            if (continuation.isActive) {
                                continuation.resume(host?.let { TvEndpoint(it, serviceInfo.port) })
                            }
                        }
                    },
                )
            }
        }
    }

    private companion object {
        const val TAG = "TvDiscovery"
        const val RESOLVE_TIMEOUT_MS = 8_000L
    }
}
