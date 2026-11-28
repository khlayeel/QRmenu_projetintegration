package com.example.qrmenu.security;

import com.example.qrmenu.exception.ApiException;
import com.example.qrmenu.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/** Crée et vérifie les jetons JWT (HS256). Le jeton contient l'id de l'utilisateur (sub), son rôle et une date d'expiration. */
@Service
public class JwtService {

    private final SecretKey key;
    private final long hours;

    public JwtService(@Value("${app.secret-key}") String secret, @Value("${app.token-hours}") long hours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.hours = hours;
        if (secret.startsWith("dev-secret-change-me")) {
            System.out.println("ATTENTION : SECRET_KEY par défaut. Définissez-la avant toute mise en ligne.");
        }
    }

    public String createToken(User user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("role", user.getRole())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + hours * 3600_000L))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** Renvoie l'id de l'utilisateur, ou lève une erreur 401 si le jeton est faux ou expiré. */
    public Long parseUserId(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            return Long.valueOf(claims.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Jeton invalide ou expiré");
        }
    }
}
