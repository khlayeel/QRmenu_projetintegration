package com.example.qrmenuwaiter.data

import com.example.qrmenuwaiter.data.api.OrderDto
import com.example.qrmenuwaiter.data.api.StatusUpdateRequest
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

class OrderRepository(store: SessionStore) : BaseRepository(store) {

    suspend fun fetchOrders(): ApiResult<List<Order>> = safeCall { api.orders() }.map { list ->
        list.map { it.toOrder() }
            // Les commandes à traiter d'abord, les plus récentes en haut.
            .sortedWith(compareBy<Order> { !it.status.isActive }.thenByDescending { it.id })
    }

    suspend fun updateStatus(orderId: Int, target: Status): ApiResult<Unit> =
        safeUnit { api.updateStatus(orderId, StatusUpdateRequest(target.code)) }

    private fun OrderDto.toOrder() = Order(
        id = id,
        table = table ?: "?",
        status = Status.fromCode(status),
        time = formatTime(createdAt),
        note = note,
        items = items.orEmpty().map { OrderItem(it.name ?: "Article", it.quantity) },
        total = total
    )

    private companion object {
        val HOUR_MINUTE: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }

    // "2026-11-17T12:04:00+00:00" -> "12:04" (à l'heure du téléphone).
    private fun formatTime(iso: String?): String {
        if (iso.isNullOrBlank()) return "--:--"
        return try {
            OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault()).format(HOUR_MINUTE)
        } catch (e: DateTimeParseException) {
            try {
                LocalDateTime.parse(iso).format(HOUR_MINUTE)
            } catch (e2: DateTimeParseException) {
                "--:--"
            }
        }
    }
}
