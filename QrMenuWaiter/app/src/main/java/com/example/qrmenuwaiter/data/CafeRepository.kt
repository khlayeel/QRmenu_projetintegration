package com.example.qrmenuwaiter.data

class CafeRepository(store: SessionStore) : BaseRepository(store) {
    suspend fun load(): ApiResult<Cafe> = safeCall { api.cafe() }.map { it.toModel() }
}
