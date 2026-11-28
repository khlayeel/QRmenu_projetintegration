package com.example.qrmenu.controller;

import com.example.qrmenu.dto.AdminDtos.*;
import com.example.qrmenu.service.SuperAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Espace du super administrateur de la plateforme (rôle super_admin). */
@RestController
@RequestMapping("/superadmin")
public class SuperAdminController {

    private final SuperAdminService service;

    public SuperAdminController(SuperAdminService service) {
        this.service = service;
    }

    @GetMapping("/cafes")
    public List<CafeResponse> cafes() {
        return service.list();
    }

    @PostMapping("/cafes")
    @ResponseStatus(HttpStatus.CREATED)
    public CafeResponse createCafe(@Valid @RequestBody CafeRequest data) {
        return service.create(data);
    }

    @PatchMapping("/cafes/{id}")
    public CafeResponse patchCafe(@PathVariable Long id, @RequestBody Map<String, Object> changes) {
        return service.patch(id, changes);
    }

    @PostMapping("/cafes/{id}/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@PathVariable Long id, @Valid @RequestBody UserRequest data) {
        return service.createUser(id, data);
    }
}
