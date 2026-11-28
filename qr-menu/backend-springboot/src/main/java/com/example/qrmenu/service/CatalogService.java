package com.example.qrmenu.service;

import com.example.qrmenu.dto.CatalogDtos.*;
import com.example.qrmenu.exception.ApiException;
import com.example.qrmenu.model.Category;
import com.example.qrmenu.model.Product;
import com.example.qrmenu.model.User;
import com.example.qrmenu.repository.CategoryRepository;
import com.example.qrmenu.repository.ProductRepository;
import com.example.qrmenu.security.CafeScope;
import com.example.qrmenu.util.Texts;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Espace du gérant : catégories et produits de SON café. */
@Service
public class CatalogService {

    private static final String NAME_REQUIRED = "Le nom est obligatoire (au moins une langue)";

    private final CategoryRepository categories;
    private final ProductRepository products;
    private final ObjectMapper mapper;

    public CatalogService(CategoryRepository categories, ProductRepository products, ObjectMapper mapper) {
        this.categories = categories;
        this.products = products;
        this.mapper = mapper;
    }

    // Une catégorie ou un produit d'un autre café = 404 (on ne révèle même pas qu'il existe)
    private Category category(User user, Long id) {
        return categories.findById(id).filter(c -> c.getCafeId().equals(CafeScope.of(user)))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Catégorie introuvable"));
    }

    private Product product(User user, Long id) {
        return products.findById(id).filter(p -> p.getCafeId().equals(CafeScope.of(user)))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Produit introuvable"));
    }

    // ===================== Catégories =====================

    @Transactional(readOnly = true)
    public List<CategoryAdminResponse> listCategories(User user) {
        Long cafeId = CafeScope.of(user);
        Map<Long, Long> counts = new HashMap<>();
        for (Product p : products.findByCafeIdOrderByIdAsc(cafeId)) counts.merge(p.getCategoryId(), 1L, Long::sum);
        return categories.findByCafeIdOrderByPositionAscIdAsc(cafeId).stream()
                .map(c -> new CategoryAdminResponse(c.getId(), c.getName(), c.getSubtitle(), Texts.label(c.getName()),
                        c.getPosition(), counts.getOrDefault(c.getId(), 0L))).toList();
    }

    @Transactional
    public IdResponse createCategory(User user, CategoryRequest data) {
        Long cafeId = CafeScope.of(user);
        Map<String, String> name = Texts.clean(data.name());
        if (name == null) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, NAME_REQUIRED);
        Category c = new Category();
        c.setCafeId(cafeId);
        c.setName(name);
        c.setSubtitle(Texts.clean(data.subtitle()));
        c.setPosition(data.position() != null ? data.position() : (int) categories.countByCafeId(cafeId));
        categories.save(c);
        return new IdResponse(c.getId());
    }

    @Transactional
    public IdResponse updateCategory(User user, Long id, CategoryRequest data) {
        Category c = category(user, id);
        Map<String, String> name = Texts.clean(data.name());
        if (name == null) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, NAME_REQUIRED);
        c.setName(name);
        c.setSubtitle(Texts.clean(data.subtitle()));
        if (data.position() != null) c.setPosition(data.position());
        categories.save(c);
        return new IdResponse(c.getId());
    }

    /** Supprimer une catégorie supprime aussi ses produits (les anciennes commandes gardent leurs lignes). */
    @Transactional
    public void deleteCategory(User user, Long id) {
        Category c = category(user, id);
        products.deleteAll(products.findByCategoryId(c.getId()));
        categories.delete(c);
    }

    // ===================== Produits =====================

    private ProductAdminResponse toResponse(Product p) {
        return new ProductAdminResponse(p.getId(), p.getCategoryId(), p.getName(), Texts.label(p.getName()),
                p.getDescription(), p.getPrice(), p.getImage(), p.isAvailable());
    }

    @Transactional(readOnly = true)
    public List<ProductAdminResponse> listProducts(User user, Long categoryId) {
        Long cafeId = CafeScope.of(user);
        List<Product> rows = categoryId == null ? products.findByCafeIdOrderByIdAsc(cafeId)
                : products.findByCafeIdAndCategoryIdOrderByIdAsc(cafeId, categoryId);
        return rows.stream().map(this::toResponse).toList();
    }

    @Transactional
    public IdResponse createProduct(User user, ProductRequest data) {
        category(user, data.categoryId());
        Product p = new Product();
        p.setCafeId(CafeScope.of(user));
        fill(p, data);
        products.save(p);
        return new IdResponse(p.getId());
    }

    /** PUT : remplace tous les champs du produit. */
    @Transactional
    public ProductAdminResponse replaceProduct(User user, Long id, ProductRequest data) {
        Product p = product(user, id);
        category(user, data.categoryId());
        fill(p, data);
        products.save(p);
        return toResponse(p);
    }

    private void fill(Product p, ProductRequest data) {
        Map<String, String> name = Texts.clean(data.name());
        if (name == null) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, NAME_REQUIRED);
        p.setCategoryId(data.categoryId());
        p.setName(name);
        p.setDescription(Texts.clean(data.description()));
        p.setPrice(data.price());
        p.setImage(data.image());
        p.setAvailable(data.available() == null || data.available());
    }

    /** PATCH : ne change que les champs présents dans le JSON (un champ à null explicite est bien pris en compte). */
    @Transactional
    public IdResponse patchProduct(User user, Long id, Map<String, Object> changes) {
        Product p = product(user, id);
        try {
            if (changes.containsKey("category_id")) {
                Long categoryId = mapper.convertValue(changes.get("category_id"), Long.class);
                if (categoryId == null) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "La catégorie est obligatoire");
                category(user, categoryId);
                p.setCategoryId(categoryId);
            }
            if (changes.containsKey("name")) {
                Map<String, String> name = Texts.clean(mapper.convertValue(changes.get("name"), new TypeReference<Map<String, String>>() {}));
                if (name == null) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Le nom est obligatoire");
                p.setName(name);
            }
            if (changes.containsKey("description")) {
                p.setDescription(Texts.clean(mapper.convertValue(changes.get("description"), new TypeReference<Map<String, String>>() {})));
            }
            if (changes.containsKey("price")) {
                Double price = mapper.convertValue(changes.get("price"), Double.class);
                if (price == null || price < 0) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Le prix doit être positif ou nul");
                p.setPrice(price);
            }
            if (changes.containsKey("image")) p.setImage(mapper.convertValue(changes.get("image"), String.class));
            if (changes.containsKey("available")) {
                Boolean available = mapper.convertValue(changes.get("available"), Boolean.class);
                if (available == null) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Disponibilité invalide");
                p.setAvailable(available);
            }
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Valeur invalide dans la requête");
        }
        products.save(p);
        return new IdResponse(p.getId());
    }

    @Transactional
    public void deleteProduct(User user, Long id) {
        products.delete(product(user, id));
    }
}
