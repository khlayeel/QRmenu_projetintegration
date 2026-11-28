package com.example.qrmenu.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.List;
import java.util.Map;

/** Menu public (client) et catalogue (gérant : catégories et produits). */
public final class CatalogDtos {
    private CatalogDtos() {}

    public record IdResponse(Long id) {}

    // ---------- Menu public : GET /cafes/{slug}/menu
    public record CafeInfo(Long id, String slug, Map<String, String> name, Map<String, String> description,
                           String logo, String openingHours) {}

    public record CategoryInfo(Long id, Map<String, String> name, Map<String, String> subtitle) {}

    public record ProductInfo(Long id, Long categoryId, Map<String, String> name, Map<String, String> description,
                              double price, boolean available, String image) {}

    public record MenuResponse(CafeInfo cafe, List<CategoryInfo> categories, List<ProductInfo> products) {}

    // ---------- Gérant : catégories
    public record CategoryRequest(
            @NotNull(message = "Le nom est obligatoire (au moins une langue)") Map<String, String> name,
            Map<String, String> subtitle,
            Integer position) {}

    public record CategoryAdminResponse(Long id, Map<String, String> name, Map<String, String> subtitle,
                                        String label, int position, long productCount) {}

    // ---------- Gérant : produits
    public record ProductRequest(
            @JsonProperty("category_id") @NotNull(message = "La catégorie est obligatoire") Long categoryId,
            @NotNull(message = "Le nom est obligatoire (au moins une langue)") Map<String, String> name,
            Map<String, String> description,
            @NotNull(message = "Le prix est obligatoire")
            @PositiveOrZero(message = "Le prix doit être positif ou nul") Double price,
            String image,
            Boolean available) {}

    public record ProductAdminResponse(Long id, Long categoryId, Map<String, String> name, String label,
                                       Map<String, String> description, double price, String image, boolean available) {}

    public record UploadResponse(String url) {}
}
