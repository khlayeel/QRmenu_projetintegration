package com.example.qrmenu.config;

import com.example.qrmenu.model.*;
import com.example.qrmenu.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Exécuté au démarrage (comme seed.py dans l'ancienne API) :
 *  1. crée le super administrateur s'il n'existe pas ;
 *  2. crée le café de démonstration « bahri » (menu, gérant, 2 serveurs, 8 tables avec QR code) au premier lancement.
 * Relancer l'application n'ajoute rien : les données existantes sont conservées.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final CafeRepository cafes;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final CafeTableRepository tables;
    private final PasswordEncoder encoder;
    private final ObjectMapper mapper;
    private final String superEmail;
    private final String superPassword;
    private final boolean seedDemo;
    private final String clientUrl;

    public DataInitializer(UserRepository users, CafeRepository cafes, CategoryRepository categories, ProductRepository products,
                           CafeTableRepository tables, PasswordEncoder encoder, ObjectMapper mapper,
                           @Value("${app.super-admin-email}") String superEmail,
                           @Value("${app.super-admin-password}") String superPassword,
                           @Value("${app.seed-demo}") boolean seedDemo,
                           @Value("${app.client-url}") String clientUrl) {
        this.users = users;
        this.cafes = cafes;
        this.categories = categories;
        this.products = products;
        this.tables = tables;
        this.encoder = encoder;
        this.mapper = mapper;
        this.superEmail = superEmail;
        this.superPassword = superPassword;
        this.seedDemo = seedDemo;
        this.clientUrl = clientUrl.replaceAll("/+$", "");
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (!users.existsByRole("super_admin")) {
            users.save(newUser(superEmail.toLowerCase(), superPassword, "super_admin", null));
        }
        if (seedDemo && cafes.findBySlugAndActiveTrue("bahri").isEmpty() && !cafes.existsBySlug("bahri")) {
            seedDemoCafe();
        }
    }

    private User newUser(String email, String password, String role, Long cafeId) {
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        u.setCafeId(cafeId);
        return u;
    }

    private void seedDemoCafe() throws Exception {
        JsonNode data;
        try (InputStream in = new ClassPathResource("seed_data.json").getInputStream()) {
            data = mapper.readTree(in);
        }
        TypeReference<Map<String, String>> textMap = new TypeReference<>() {};

        JsonNode c = data.get("cafe");
        Cafe cafe = new Cafe();
        cafe.setSlug("bahri");
        cafe.setName(mapper.convertValue(c.get("name"), textMap));
        cafe.setDescription(mapper.convertValue(c.get("description"), textMap));
        cafe.setLogo(c.get("logo").asText());
        cafe.setOpeningHours(c.get("openingHours").asText());
        cafes.save(cafe);

        Map<Long, Long> categoryIds = new HashMap<>();
        int position = 0;
        for (JsonNode k : data.get("categories")) {
            Category cat = new Category();
            cat.setCafeId(cafe.getId());
            cat.setName(mapper.convertValue(k.get("name"), textMap));
            cat.setPosition(position++);
            categories.save(cat);
            categoryIds.put(k.get("id").asLong(), cat.getId());
        }
        for (JsonNode p : data.get("products")) {
            Product prod = new Product();
            prod.setCafeId(cafe.getId());
            prod.setCategoryId(categoryIds.get(p.get("categoryId").asLong()));
            prod.setName(mapper.convertValue(p.get("name"), textMap));
            prod.setDescription(mapper.convertValue(p.get("description"), textMap));
            prod.setPrice(p.get("price").asDouble());
            prod.setImage(p.hasNonNull("image") ? p.get("image").asText() : null);
            prod.setAvailable(p.get("available").asBoolean(true));
            products.save(prod);
        }

        users.save(newUser("admin@bahri.local", "Admin1234!", "cafe_admin", cafe.getId()));
        User w1 = users.save(newUser("serveur@bahri.local", "Serveur1234!", "waiter", cafe.getId()));
        User w2 = users.save(newUser("sana@bahri.local", "Serveur1234!", "waiter", cafe.getId()));

        log.info("OK : café 'bahri' créé");
        log.info("  gérant   : admin@bahri.local / Admin1234!");
        log.info("  serveurs : serveur@bahri.local (tables 1-4) et sana@bahri.local (tables 5-8) / Serveur1234!");
        log.info("Liens à mettre dans les QR codes (un par table) :");
        for (int n = 1; n <= 8; n++) {
            CafeTable t = new CafeTable();
            t.setCafeId(cafe.getId());
            t.setNumber(String.valueOf(n));
            t.setQrToken(newToken());
            t.setWaiterId((n <= 4 ? w1 : w2).getId());
            tables.save(t);
            log.info("  Table {}  {}/?cafe=bahri&table={}", n, clientUrl, t.getQrToken());
        }
    }

    private static String newToken() {
        byte[] bytes = new byte[9];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
