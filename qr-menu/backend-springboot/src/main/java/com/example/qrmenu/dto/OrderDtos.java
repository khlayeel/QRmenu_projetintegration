package com.example.qrmenu.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/** Commandes : côté client (public) et côté serveur / gérant. */
public final class OrderDtos {
    private OrderDtos() {}

    public record OrderItemRequest(
            @JsonProperty("product_id") @NotNull(message = "Produit manquant") Long productId,
            @NotNull(message = "Quantité manquante")
            @Min(value = 1, message = "Quantité minimale : 1")
            @Max(value = 50, message = "Quantité maximale : 50 par produit") Integer quantity) {}

    public record OrderRequest(
            @JsonProperty("table_token")
            @NotNull(message = "Jeton de table manquant")
            @Size(min = 8, max = 64, message = "Jeton de table invalide") String tableToken,
            @Size(max = 500, message = "Note trop longue (500 caractères max)") String note,
            @NotNull(message = "La commande est vide")
            @Size(min = 1, max = 60, message = "Une commande contient entre 1 et 60 lignes") @Valid List<OrderItemRequest> items) {}

    public record StatusRequest(@NotNull(message = "Statut manquant") String status) {}

    // ---------- Réponse côté client : le nom du produit reste multilingue (le client choisit la langue)
    public record PublicItem(Map<String, String> name, int quantity, double unitPrice) {}

    public record PublicOrderResponse(Long id, String status, double total, String table, String note,
                                      String createdAt, List<PublicItem> items) {}

    // ---------- Réponse côté serveur / gérant : le nom est déjà un texte (français en priorité)
    public record StaffItem(String name, int quantity, double unitPrice) {}

    public record StaffOrderResponse(Long id, String table, String status, String note, double total,
                                     String createdAt, List<StaffItem> items) {}
}
