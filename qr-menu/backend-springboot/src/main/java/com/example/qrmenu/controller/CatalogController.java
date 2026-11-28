package com.example.qrmenu.controller;

import com.example.qrmenu.dto.AdminDtos.CafeInfoResponse;
import com.example.qrmenu.dto.CatalogDtos.*;
import com.example.qrmenu.model.User;
import com.example.qrmenu.security.JwtInterceptor;
import com.example.qrmenu.service.CatalogService;
import com.example.qrmenu.service.TableService;
import com.example.qrmenu.service.UploadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** Espace du gérant (rôle cafe_admin) : son café, ses catégories, ses produits, l'envoi d'images. */
@RestController
@RequestMapping("/admin")
public class CatalogController {

    private final CatalogService catalog;
    private final TableService tables;
    private final UploadService uploads;

    public CatalogController(CatalogService catalog, TableService tables, UploadService uploads) {
        this.catalog = catalog;
        this.tables = tables;
        this.uploads = uploads;
    }

    @GetMapping("/cafe")
    public CafeInfoResponse cafe(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user) {
        return tables.myCafe(user);
    }

    // ---------- Catégories
    @GetMapping("/categories")
    public List<CategoryAdminResponse> categories(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user) {
        return catalog.listCategories(user);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse createCategory(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @Valid @RequestBody CategoryRequest data) {
        return catalog.createCategory(user, data);
    }

    @PutMapping("/categories/{id}")
    public IdResponse updateCategory(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id,
                                     @Valid @RequestBody CategoryRequest data) {
        return catalog.updateCategory(user, id, data);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id) {
        catalog.deleteCategory(user, id);
    }

    // ---------- Produits
    @GetMapping("/products")
    public List<ProductAdminResponse> products(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user,
                                               @RequestParam(name = "category_id", required = false) Long categoryId) {
        return catalog.listProducts(user, categoryId);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse createProduct(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @Valid @RequestBody ProductRequest data) {
        return catalog.createProduct(user, data);
    }

    @PutMapping("/products/{id}")
    public ProductAdminResponse replaceProduct(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id,
                                               @Valid @RequestBody ProductRequest data) {
        return catalog.replaceProduct(user, id, data);
    }

    @PatchMapping("/products/{id}")
    public IdResponse patchProduct(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id,
                                   @RequestBody Map<String, Object> changes) {
        return catalog.patchProduct(user, id, changes);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id) {
        catalog.deleteProduct(user, id);
    }

    // ---------- Image
    @PostMapping("/upload")
    public UploadResponse upload(@RequestParam("file") MultipartFile file) {
        return uploads.save(file);
    }
}
