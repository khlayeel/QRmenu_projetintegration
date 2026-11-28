package com.example.qrmenu.service;

import com.example.qrmenu.dto.AdminDtos.*;
import com.example.qrmenu.exception.ApiException;
import com.example.qrmenu.model.Cafe;
import com.example.qrmenu.model.User;
import com.example.qrmenu.repository.CafeRepository;
import com.example.qrmenu.repository.UserRepository;
import com.example.qrmenu.util.Texts;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** Espace du super administrateur de la plateforme : les cafés et leurs comptes. */
@Service
public class SuperAdminService {

    private final CafeRepository cafes;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final ObjectMapper mapper;

    public SuperAdminService(CafeRepository cafes, UserRepository users, PasswordEncoder encoder, ObjectMapper mapper) {
        this.cafes = cafes;
        this.users = users;
        this.encoder = encoder;
        this.mapper = mapper;
    }

    private CafeResponse toResponse(Cafe c) {
        return new CafeResponse(c.getId(), c.getSlug(), c.getName(), c.isActive());
    }

    @Transactional(readOnly = true)
    public List<CafeResponse> list() {
        return cafes.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public CafeResponse create(CafeRequest data) {
        if (cafes.existsBySlug(data.slug())) throw new ApiException(HttpStatus.CONFLICT, "Ce slug existe déjà");
        Cafe c = new Cafe();
        c.setSlug(data.slug());
        c.setName(data.name());
        c.setDescription(data.description());
        c.setLogo(data.logo());
        c.setOpeningHours(data.openingHours());
        c.setActive(data.isActive() == null || data.isActive());
        cafes.save(c);
        return toResponse(c);
    }

    @Transactional
    public CafeResponse patch(Long id, Map<String, Object> changes) {
        Cafe c = cafes.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Café introuvable"));
        try {
            if (changes.containsKey("name")) c.setName(mapper.convertValue(changes.get("name"), new TypeReference<Map<String, String>>() {}));
            if (changes.containsKey("description")) c.setDescription(mapper.convertValue(changes.get("description"), new TypeReference<Map<String, String>>() {}));
            if (changes.containsKey("logo")) c.setLogo(mapper.convertValue(changes.get("logo"), String.class));
            if (changes.containsKey("opening_hours")) c.setOpeningHours(mapper.convertValue(changes.get("opening_hours"), String.class));
            if (changes.containsKey("is_active")) {
                Boolean active = mapper.convertValue(changes.get("is_active"), Boolean.class);
                if (active != null) c.setActive(active);
            }
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Valeur invalide dans la requête");
        }
        cafes.save(c);
        return toResponse(c);
    }

    @Transactional
    public UserResponse createUser(Long cafeId, UserRequest data) {
        if (!cafes.existsById(cafeId)) throw new ApiException(HttpStatus.NOT_FOUND, "Café introuvable");
        String email = data.email().toLowerCase().strip();
        if (users.existsByEmail(email)) throw new ApiException(HttpStatus.CONFLICT, "Cet email existe déjà");
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(data.password()));
        u.setRole(data.role());
        u.setCafeId(cafeId);
        users.save(u);
        return new UserResponse(u.getId(), u.getEmail(), u.getRole());
    }
}
