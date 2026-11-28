package com.example.qrmenu.controller;

import com.example.qrmenu.dto.AuthDtos.LoginResponse;
import com.example.qrmenu.dto.AuthDtos.MeResponse;
import com.example.qrmenu.dto.AuthDtos.RegisterRequest;
import com.example.qrmenu.model.User;
import com.example.qrmenu.security.JwtInterceptor;
import com.example.qrmenu.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    /** Connexion en FORMULAIRE (username = l'email) : c'est ce qu'envoie l'application Kotlin (norme OAuth2 de FastAPI). */
    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public LoginResponse loginForm(@RequestParam(required = false) String username, @RequestParam(required = false) String password) {
        return auth.login(username, password);
    }

    /** Même connexion en JSON ({"email": "...", "password": "..."}) : pratique pour Postman. */
    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public LoginResponse loginJson(@RequestBody Map<String, String> body) {
        String email = body.getOrDefault("email", body.get("username"));
        return auth.login(email, body.get("password"));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse register(@Valid @RequestBody RegisterRequest data) {
        return auth.register(data);
    }

    @GetMapping("/me")
    public MeResponse me(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user) {
        return auth.me(user);
    }
}
