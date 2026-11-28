package com.example.qrmenu.service;

import com.example.qrmenu.dto.AuthDtos.LoginResponse;
import com.example.qrmenu.dto.AuthDtos.MeResponse;
import com.example.qrmenu.dto.AuthDtos.RegisterRequest;
import com.example.qrmenu.exception.ApiException;
import com.example.qrmenu.model.Cafe;
import com.example.qrmenu.model.User;
import com.example.qrmenu.repository.CafeRepository;
import com.example.qrmenu.repository.UserRepository;
import com.example.qrmenu.security.JwtService;
import com.example.qrmenu.util.Texts;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class AuthService {

    private final UserRepository users;
    private final CafeRepository cafes;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, CafeRepository cafes, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.cafes = cafes;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    private LoginResponse toResponse(User u) {
        return new LoginResponse(jwt.createToken(u), "bearer", u.getRole(), u.getCafeId(), u.getEmail());
    }

    /** Connexion : email + mot de passe. Même message si l'email n'existe pas ou si le mot de passe est faux. */
    public LoginResponse login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Email et mot de passe obligatoires");
        }
        User user = users.findByEmail(email.toLowerCase().strip()).orElse(null);
        if (user == null || !user.isActive() || !encoder.matches(password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect");
        }
        return toResponse(user);
    }

    /** Inscription d'un gérant : crée un café vide et son compte, et connecte directement la personne. */
    @Transactional
    public LoginResponse register(RegisterRequest data) {
        String email = data.email().toLowerCase().strip();
        if (users.existsByEmail(email)) throw new ApiException(HttpStatus.CONFLICT, "Un compte existe déjà avec cet email");

        String base = Texts.slugify(data.cafeName());
        String slug = base;
        int n = 1;
        while (cafes.existsBySlug(slug)) {
            n++;
            slug = base + "-" + n;
        }
        Cafe cafe = new Cafe();
        cafe.setSlug(slug);
        cafe.setName(Map.of("fr", data.cafeName().strip()));
        cafes.save(cafe);

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(data.password()));
        user.setRole("cafe_admin");
        user.setCafeId(cafe.getId());
        users.save(user);
        return toResponse(user);
    }

    public MeResponse me(User user) {
        return new MeResponse(user.getId(), user.getEmail(), user.getRole(), user.getCafeId());
    }
}
