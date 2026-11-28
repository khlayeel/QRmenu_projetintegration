package com.example.qrmenu.controller;

import com.example.qrmenu.dto.OrderDtos.StaffOrderResponse;
import com.example.qrmenu.dto.OrderDtos.StatusRequest;
import com.example.qrmenu.model.User;
import com.example.qrmenu.security.JwtInterceptor;
import com.example.qrmenu.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Commandes vues par le serveur (ses tables) ou le gérant (tout le café). Rôles : waiter, cafe_admin. */
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping
    public List<StaffOrderResponse> list(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user,
                                         @RequestParam(required = false) String status) {
        return orders.list(user, status);
    }

    @PatchMapping("/{id}/status")
    public StaffOrderResponse setStatus(@RequestAttribute(JwtInterceptor.CURRENT_USER) User user, @PathVariable Long id,
                                        @Valid @RequestBody StatusRequest data) {
        return orders.setStatus(user, id, data.status());
    }
}
