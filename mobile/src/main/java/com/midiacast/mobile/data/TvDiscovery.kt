package com.midiacast.mobile.data

import kotlinx.coroutines.flow.Flow

interface TvDiscovery {
    fun tvs(): Flow<List<Tv>>
    suspend fun resolve(tv: Tv): TvEndpoint?
}
