package com.example.qrmenu.controller;

import com.example.qrmenu.dto.CatalogDtos.MenuResponse;
import com.example.qrmenu.dto.OrderDtos.OrderRequest;
import com.example.qrmenu.dto.OrderDtos.PublicOrderResponse;
import com.example.qrmenu.service.MenuService;
import com.example.qrmenu.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Routes PUBLIQUES (sans jeton) : c'est ce qu'appelle la page client React après le scan du QR code. */
@RestController
@RequestMapping("/cafes/{slug}")
public class PublicController {

    private final MenuService menu;
    private final OrderService orders;

    public PublicController(MenuService menu, OrderService orders) {
        this.menu = menu;
        this.orders = orders;
    }

    @GetMapping("/menu")
    public MenuResponse menu(@PathVariable String slug) {
        return menu.menu(slug);
    }

    @GetMapping("/tables/{token}")
    public Map<String, String> table(@PathVariable String slug, @PathVariable String token) {
        return menu.tableInfo(slug, token);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public PublicOrderResponse createOrder(@PathVariable String slug, @Valid @RequestBody OrderRequest data) {
        return orders.create(slug, data);
    }

    @GetMapping("/orders/{id}")
    public PublicOrderResponse track(@PathVariable String slug, @PathVariable Long id, @RequestParam("table") String table) {
        return orders.track(slug, id, table);
    }
}
