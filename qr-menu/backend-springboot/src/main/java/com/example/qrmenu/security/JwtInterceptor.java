package com.example.qrmenu.security;

import com.example.qrmenu.exception.ApiException;
import com.example.qrmenu.model.User;
import com.example.qrmenu.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * Le « vigile » de l'API : il s'exécute AVANT chaque controller protégé.
 *  1. lit l'en-tête  Authorization: Bearer <jeton>   (sinon 401)
 *  2. vérifie le jeton et charge l'utilisateur       (sinon 401)
 *  3. vérifie le rôle selon l'adresse demandée       (sinon 403)
 *  4. dépose l'utilisateur dans la requête : les controllers le lisent avec @RequestAttribute("currentUser")
 * Les routes publiques sont exclues dans WebConfig.
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    public static final String CURRENT_USER = "currentUser";

    private final JwtService jwtService;
    private final UserRepository users;

    public JwtInterceptor(JwtService jwtService, UserRepository users) {
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;   // pré-requête CORS du navigateur

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ") || header.length() < 8) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentification requise");
        }
        Long userId = jwtService.parseUserId(header.substring(7).trim());
        User user = users.findById(userId).filter(User::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Utilisateur inactif"));

        String path = request.getRequestURI();
        if (path.startsWith("/admin")) require(user, Set.of("cafe_admin"));
        else if (path.startsWith("/orders")) require(user, Set.of("cafe_admin", "waiter"));
        else if (path.startsWith("/superadmin")) require(user, Set.of("super_admin"));
        // /auth/me : tout utilisateur connecté

        request.setAttribute(CURRENT_USER, user);
        return true;
    }

    private void require(User user, Set<String> roles) {
        if (!roles.contains(user.getRole())) throw new ApiException(HttpStatus.FORBIDDEN, "Accès refusé");
    }
}
