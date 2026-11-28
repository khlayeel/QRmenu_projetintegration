package com.example.qrmenu.service;

import com.example.qrmenu.dto.AdminDtos.StaffCreateRequest;
import com.example.qrmenu.dto.AdminDtos.StaffResponse;
import com.example.qrmenu.dto.AdminDtos.StaffUpdateRequest;
import com.example.qrmenu.exception.ApiException;
import com.example.qrmenu.model.CafeTable;
import com.example.qrmenu.model.User;
import com.example.qrmenu.repository.CafeTableRepository;
import com.example.qrmenu.repository.UserRepository;
import com.example.qrmenu.security.CafeScope;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Espace du gérant : les serveurs de SON café. */
@Service
public class StaffService {

    private final UserRepository users;
    private final CafeTableRepository tables;
    private final PasswordEncoder encoder;

    public StaffService(UserRepository users, CafeTableRepository tables, PasswordEncoder encoder) {
        this.users = users;
        this.tables = tables;
        this.encoder = encoder;
    }

    private StaffResponse toResponse(User u) {
        return new StaffResponse(u.getId(), u.getEmail(), u.isActive(), tables.countByWaiterId(u.getId()));
    }

    private User waiter(User admin, Long id) {
        return users.findById(id)
                .filter(w -> CafeScope.of(admin).equals(w.getCafeId()) && "waiter".equals(w.getRole()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Serveur introuvable"));
    }

    @Transactional(readOnly = true)
    public List<StaffResponse> list(User admin) {
        return users.findByCafeIdAndRoleOrderByIdAsc(CafeScope.of(admin), "waiter").stream().map(this::toResponse).toList();
    }

    @Transactional
    public StaffResponse create(User admin, StaffCreateRequest data) {
        String email = data.email().toLowerCase().strip();
        if (users.existsByEmail(email)) throw new ApiException(HttpStatus.CONFLICT, "Un compte existe déjà avec cet email");
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(data.password()));
        u.setRole("waiter");
        u.setCafeId(CafeScope.of(admin));
        users.save(u);
        return toResponse(u);
    }

    /** PUT : email, activation, et mot de passe seulement s'il est fourni (vide = inchangé). */
    @Transactional
    public StaffResponse replace(User admin, Long id, StaffUpdateRequest data) {
        User w = waiter(admin, id);
        String email = data.email().toLowerCase().strip();
        if (users.existsByEmailAndIdNot(email, w.getId())) throw new ApiException(HttpStatus.CONFLICT, "Un compte existe déjà avec cet email");
        w.setEmail(email);
        w.setActive(data.isActive() == null || data.isActive());
        if (data.password() != null && !data.password().isEmpty()) w.setPasswordHash(encoder.encode(data.password()));
        users.save(w);
        return toResponse(w);
    }

    /** Supprimer un serveur laisse ses tables sans serveur. */
    @Transactional
    public void delete(User admin, Long id) {
        User w = waiter(admin, id);
        for (CafeTable t : tables.findByWaiterId(w.getId())) t.setWaiterId(null);
        tables.flush();
        users.delete(w);
    }
}
