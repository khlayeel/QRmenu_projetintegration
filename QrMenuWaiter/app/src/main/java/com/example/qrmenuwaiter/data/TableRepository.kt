package com.example.qrmenuwaiter.data

import com.example.qrmenuwaiter.data.api.TableRequest

class TableRepository(store: SessionStore) : ListRepository<TableItem>(store) {

    override suspend fun fetch() = safeCall { api.tables() }.map { list -> list.map { it.toModel() } }

    suspend fun create(number: String, waiterId: Int?): ApiResult<Unit> = mutate {
        safeUnit { api.createTable(TableRequest(number.trim(), waiterId)) }
    }

    // Le jeton du QR code ne change jamais : on peut renuméroter ou réaffecter sans réimprimer.
    suspend fun update(id: Int, number: String, waiterId: Int?): ApiResult<Unit> = mutate {
        safeUnit { api.updateTable(id, TableRequest(number.trim(), waiterId)) }
    }

    suspend fun delete(id: Int): ApiResult<Unit> = mutate { safeUnit { api.deleteTable(id) } }
}
