package com.example.qrmenuwaiter.data

import com.example.qrmenuwaiter.data.api.StaffCreateRequest
import com.example.qrmenuwaiter.data.api.StaffUpdateRequest

class StaffRepository(store: SessionStore) : ListRepository<Waiter>(store) {

    override suspend fun fetch() = safeCall { api.staff() }.map { list -> list.map { it.toModel() } }

    suspend fun create(email: String, password: String): ApiResult<Unit> = mutate {
        safeUnit { api.createStaff(StaffCreateRequest(email.trim(), password)) }
    }

    // password vide = mot de passe inchangé.
    suspend fun update(id: Int, email: String, password: String, isActive: Boolean): ApiResult<Unit> = mutate {
        safeUnit { api.updateStaff(id, StaffUpdateRequest(email.trim(), password.ifEmpty { null }, isActive)) }
    }

    suspend fun delete(id: Int): ApiResult<Unit> = mutate { safeUnit { api.deleteStaff(id) } }
}
