package com.example.qrmenu.service;

import com.example.qrmenu.dto.CatalogDtos.*;
import com.example.qrmenu.exception.ApiException;
import com.example.qrmenu.model.Cafe;
import com.example.qrmenu.model.CafeTable;
import com.example.qrmenu.model.Category;
import com.example.qrmenu.model.Product;
import com.example.qrmenu.repository.CafeRepository;
import com.example.qrmenu.repository.CafeTableRepository;
import com.example.qrmenu.repository.CategoryRepository;
import com.example.qrmenu.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Partie PUBLIQUE (sans connexion) : le menu d'un café et la table lue dans le QR code. */
@Service
public class MenuService {

    private final CafeRepository cafes;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final CafeTableRepository tables;

    public MenuService(CafeRepository cafes, CategoryRepository categories, ProductRepository products, CafeTableRepository tables) {
        this.cafes = cafes;
        this.categories = categories;
        this.products = products;
        this.tables = tables;
    }

    public Cafe activeCafe(String slug) {
        return cafes.findBySlugAndActiveTrue(slug).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Café introuvable"));
    }

    /** Retrouve la table à partir du jeton du QR code. Jeton inconnu (ou d'un autre café) = 404. */
    public CafeTable findTable(Cafe cafe, String token) {
        return tables.findByQrTokenAndCafeId(token == null ? "" : token, cafe.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Table introuvable : scannez à nouveau le QR code de votre table."));
    }

    public MenuResponse menu(String slug) {
        Cafe cafe = activeCafe(slug);
        List<Category> cats = categories.findByCafeIdOrderByPositionAscIdAsc(cafe.getId());

        Map<Long, List<Product>> byCategory = new HashMap<>();
        for (Product p : products.findByCafeIdAndAvailableTrueOrderByIdAsc(cafe.getId())) {
            byCategory.computeIfAbsent(p.getCategoryId(), k -> new ArrayList<>()).add(p);
        }

        List<CategoryInfo> categoryList = new ArrayList<>();
        List<ProductInfo> productList = new ArrayList<>();
        for (Category c : cats) {
            categoryList.add(new CategoryInfo(c.getId(), c.getName(), c.getSubtitle()));
            for (Product p : byCategory.getOrDefault(c.getId(), List.of())) {
                productList.add(new ProductInfo(p.getId(), c.getId(), p.getName(),
                        p.getDescription() == null ? Map.of() : p.getDescription(), p.getPrice(), p.isAvailable(), p.getImage()));
            }
        }
        CafeInfo info = new CafeInfo(cafe.getId(), cafe.getSlug(), cafe.getName(),
                cafe.getDescription() == null ? Map.of() : cafe.getDescription(), cafe.getLogo(), cafe.getOpeningHours());
        return new MenuResponse(info, categoryList, productList);
    }

    public Map<String, String> tableInfo(String slug, String token) {
        return Map.of("number", findTable(activeCafe(slug), token).getNumber());
    }
}
