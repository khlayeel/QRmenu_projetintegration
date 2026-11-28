package com.example.qrmenu.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

/** Gestion du café (tables, serveurs) et espace super administrateur. */
public final class AdminDtos {
    private AdminDtos() {}

    public record CafeInfoResponse(Long id, String slug, String name, String clientUrl) {}

    // ---------- Tables et QR codes
    public record TableRequest(
            @NotNull(message = "Le numéro de table est obligatoire")
            @Size(min = 1, max = 20, message = "Le numéro de table doit contenir entre 1 et 20 caractères") String number,
            @JsonProperty("waiter_id") Long waiterId) {}

    public record TableResponse(Long id, String number, String token, Long waiterId, String waiterEmail, String qrUrl) {}

    // ---------- Serveurs
    public record StaffCreateRequest(
            @NotNull(message = "L'email est obligatoire")
            @Pattern(regexp = AuthDtos.EMAIL, message = "Email invalide") String email,
            @NotNull(message = "Le mot de passe est obligatoire")
            @Size(min = 8, max = 100, message = "Le mot de passe doit contenir au moins 8 caractères") String password) {}

    public record StaffUpdateRequest(
            @NotNull(message = "L'email est obligatoire")
            @Pattern(regexp = AuthDtos.EMAIL, message = "Email invalide") String email,
            @Size(min = 8, max = 100, message = "Le mot de passe doit contenir au moins 8 caractères") String password,
            @JsonProperty("is_active") Boolean isActive) {}

    public record StaffResponse(Long id, String email, @JsonProperty("isActive") boolean isActive, long tableCount) {}

    // ---------- Super administrateur
    public record CafeRequest(
            @NotNull(message = "Le slug est obligatoire")
            @Pattern(regexp = "^[a-z0-9-]{2,80}$", message = "Slug invalide (lettres minuscules, chiffres et tirets)") String slug,
            @NotNull(message = "Le nom est obligatoire") Map<String, String> name,
            Map<String, String> description,
            String logo,
            @JsonProperty("opening_hours") String openingHours,
            @JsonProperty("is_active") Boolean isActive) {}

    public record CafeResponse(Long id, String slug, Map<String, String> name, @JsonProperty("isActive") boolean isActive) {}

    public record UserRequest(
            @NotNull(message = "L'email est obligatoire")
            @Pattern(regexp = AuthDtos.EMAIL, message = "Email invalide") String email,
            @NotNull(message = "Le mot de passe est obligatoire")
            @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères") String password,
            @NotNull(message = "Le rôle est obligatoire")
            @Pattern(regexp = "^(cafe_admin|waiter)$", message = "Rôle invalide (cafe_admin ou waiter)") String role) {}

    public record UserResponse(Long id, String email, String role) {}
}
