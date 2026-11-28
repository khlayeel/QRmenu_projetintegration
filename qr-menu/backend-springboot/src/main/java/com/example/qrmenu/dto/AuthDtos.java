package com.example.qrmenu.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Formes JSON de l'authentification. Les noms (access_token, cafe_name...) sont ceux attendus par l'app Kotlin. */
public final class AuthDtos {
    private AuthDtos() {}

    public static final String EMAIL = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    public record LoginResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("token_type") String tokenType,
            String role,
            @JsonProperty("cafe_id") Long cafeId,
            String email) {}

    public record RegisterRequest(
            @JsonProperty("cafe_name")
            @NotNull(message = "Le nom du café est obligatoire")
            @Size(min = 2, max = 80, message = "Le nom du café doit contenir entre 2 et 80 caractères") String cafeName,
            @NotNull(message = "L'email est obligatoire")
            @Pattern(regexp = EMAIL, message = "Email invalide") String email,
            @NotNull(message = "Le mot de passe est obligatoire")
            @Size(min = 8, max = 100, message = "Le mot de passe doit contenir au moins 8 caractères") String password) {}

    public record MeResponse(Long id, String email, String role, @JsonProperty("cafe_id") Long cafeId) {}
}
