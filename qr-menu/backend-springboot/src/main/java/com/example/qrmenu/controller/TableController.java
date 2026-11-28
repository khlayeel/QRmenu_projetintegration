package com.example.qrmenu.controller;

import com.example.qrmenu.dto.AdminDtos.*;
import com.example.qrmenu.model.User;
import com.example.qrmenu.security.JwtInterceptor;
import com.example.qrmenu.service.StaffService;
import com.example.qrmenu.service.TableService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Espace du gérant (rôle cafe_admin) : tables + QR codes, et serveurs. */
@RestController
@RequestMapping("/admin")
public class TableController {

    private final TableService tables;
    private final StaffService staff;

    public TableController(TableService tables, StaffService staff) {
        this.tables = tables;
        this.staff = staff;
    }

    // ---------- Tables
    @GetMapping("/tables")
    public List<TableResponse> tables(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user) {
        return tables.list(user);
    }

    @PostMapping("/tables")
    @ResponseStatus(HttpStatus.CREATED)
    public TableResponse createTable(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @Valid @RequestBody TableRequest data) {
        return tables.create(user, data);
    }

    @PutMapping("/tables/{id}")
    public TableResponse replaceTable(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id,
                                      @Valid @RequestBody TableRequest data) {
        return tables.replace(user, id, data);
    }

    @PatchMapping("/tables/{id}")
    public TableResponse patchTable(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id,
                                    @RequestBody Map<String, Object> changes) {
        return tables.patch(user, id, changes);
    }

    @DeleteMapping("/tables/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTable(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id) {
        tables.delete(user, id);
    }

    // ---------- Serveurs
    @GetMapping("/staff")
    public List<StaffResponse> staff(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user) {
        return staff.list(user);
    }

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse createStaff(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @Valid @RequestBody StaffCreateRequest data) {
        return staff.create(user, data);
    }

    @PutMapping("/staff/{id}")
    public StaffResponse replaceStaff(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id,
                                      @Valid @RequestBody StaffUpdateRequest data) {
        return staff.replace(user, id, data);
    }

    @DeleteMapping("/staff/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStaff(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id) {
        staff.delete(user, id);
    }
}
