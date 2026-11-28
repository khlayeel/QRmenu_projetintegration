package com.example.qrmenu.service;

import com.example.qrmenu.dto.OrderDtos.*;
import com.example.qrmenu.exception.ApiException;
import com.example.qrmenu.model.*;
import com.example.qrmenu.repository.CafeTableRepository;
import com.example.qrmenu.repository.OrderRepository;
import com.example.qrmenu.repository.ProductRepository;
import com.example.qrmenu.security.CafeScope;
import com.example.qrmenu.util.Texts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Les commandes : le client en crée une et suit son statut ; le serveur / gérant les fait avancer. */
@Service
public class OrderService {

    private final OrderRepository orders;
    private final ProductRepository products;
    private final CafeTableRepository tables;
    private final MenuService menu;
    private final int maxActivePerTable;

    public OrderService(OrderRepository orders, ProductRepository products, CafeTableRepository tables,
                        MenuService menu, @Value("${app.max-active-orders-per-table}") int maxActivePerTable) {
        this.orders = orders;
        this.products = products;
        this.tables = tables;
        this.menu = menu;
        this.maxActivePerTable = maxActivePerTable;
    }

    // ===================== Côté CLIENT (public, identifié par le jeton de la table) =====================

    @Transactional
    public PublicOrderResponse create(String slug, OrderRequest data) {
        Cafe cafe = menu.activeCafe(slug);
        CafeTable table = menu.findTable(cafe, data.tableToken());

        // Anti-abus : un QR code ne doit pas servir à inonder la salle de commandes
        if (orders.countByTableIdAndStatusIn(table.getId(), OrderStatus.ACTIVE) >= maxActivePerTable) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Trop de commandes en cours pour cette table : appelez un serveur.");
        }

        CustomerOrder order = new CustomerOrder();
        order.setCafeId(cafe.getId());
        order.setTableId(table.getId());
        order.setTableNumber(table.getNumber());
        String note = data.note() == null ? "" : data.note().strip();
        order.setNote(note.isEmpty() ? null : note);

        // Une même ligne envoyée deux fois est regroupée : une seule ligne de commande par produit
        Map<Long, Integer> wanted = new LinkedHashMap<>();
        for (OrderItemRequest it : data.items()) wanted.merge(it.productId(), it.quantity(), Integer::sum);

        double total = 0;
        for (Map.Entry<Long, Integer> e : wanted.entrySet()) {
            Product p = products.findById(e.getKey()).orElse(null);
            if (p == null || !p.getCafeId().equals(cafe.getId()) || !p.isAvailable()) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Produit indisponible : " + e.getKey());
            }
            if (e.getValue() > 50) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Quantité maximale : 50 par produit");
            total += p.getPrice() * e.getValue();
            OrderItem item = new OrderItem();
            item.setProductId(p.getId());
            item.setName(p.getName());              // copie du nom au moment de la commande
            item.setUnitPrice(p.getPrice());
            item.setQuantity(e.getValue());
            order.getItems().add(item);
        }
        order.setTotal(Math.round(total * 100.0) / 100.0);
        orders.save(order);
        return toPublic(order);
    }

    /** Suivi côté client : il faut le jeton de la table, donc on ne peut pas lire la commande d'une autre table. */
    @Transactional(readOnly = true)
    public PublicOrderResponse track(String slug, Long orderId, String tableToken) {
        Cafe cafe = menu.activeCafe(slug);
        CafeTable table = menu.findTable(cafe, tableToken);
        CustomerOrder o = orders.findById(orderId).orElse(null);
        if (o == null || !o.getCafeId().equals(cafe.getId()) || !table.getId().equals(o.getTableId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Commande introuvable");
        }
        return toPublic(o);
    }

    // ===================== Côté SERVEUR / GÉRANT (connecté) =====================

    /** Un serveur ne voit que les commandes des tables qui lui sont attribuées ; le gérant voit tout le café. */
    @Transactional(readOnly = true)
    public List<StaffOrderResponse> list(User user, String status) {
        Long cafeId = CafeScope.of(user);
        String filter = (status == null || status.isBlank()) ? null : status;
        List<CustomerOrder> rows;
        if ("waiter".equals(user.getRole())) {
            List<Long> tableIds = tables.findByWaiterId(user.getId()).stream().map(CafeTable::getId).toList();
            if (tableIds.isEmpty()) return List.of();
            rows = orders.findForTables(cafeId, tableIds, filter, PageRequest.of(0, 200));
        } else {
            rows = orders.findForCafe(cafeId, filter, PageRequest.of(0, 200));
        }
        return rows.stream().map(this::toStaff).toList();
    }

    @Transactional
    public StaffOrderResponse setStatus(User user, Long orderId, String status) {
        if (!OrderStatus.ALL.contains(status)) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Statut invalide");

        CustomerOrder o = orders.findByIdAndCafeId(orderId, CafeScope.of(user)).orElse(null);
        if (o != null && "waiter".equals(user.getRole())) {
            Long tableId = o.getTableId();
            boolean mine = tableId != null && tables.findByWaiterId(user.getId()).stream()
                    .anyMatch(t -> t.getId().equals(tableId));
            if (!mine) o = null;
        }
        if (o == null) throw new ApiException(HttpStatus.NOT_FOUND, "Commande introuvable");

        // Pas de saut d'étape : new -> accepted -> preparing -> ready -> done
        List<String> allowed = new ArrayList<>(OrderStatus.NEXT.getOrDefault(o.getStatus(), List.of()));
        if ("cafe_admin".equals(user.getRole()) && OrderStatus.ACTIVE.contains(o.getStatus()) && !allowed.contains("cancelled")) {
            allowed.add("cancelled");    // le gérant peut annuler tant que la commande n'est pas terminée
        }
        if (!allowed.contains(status)) {
            throw new ApiException(HttpStatus.CONFLICT, "Passage impossible : " + o.getStatus() + " -> " + status);
        }
        o.setStatus(status);
        orders.save(o);
        return toStaff(o);
    }

    // ===================== Conversions entité -> JSON =====================

    private PublicOrderResponse toPublic(CustomerOrder o) {
        List<PublicItem> items = o.getItems().stream()
                .map(i -> new PublicItem(i.getName(), i.getQuantity(), i.getUnitPrice())).toList();
        return new PublicOrderResponse(o.getId(), o.getStatus(), o.getTotal(), o.getTableNumber(), o.getNote(),
                Texts.iso(o.getCreatedAt()), items);
    }

    private StaffOrderResponse toStaff(CustomerOrder o) {
        List<StaffItem> items = o.getItems().stream().map(i -> {
            String label = Texts.label(i.getName());
            return new StaffItem(label.isEmpty() ? "Article" : label, i.getQuantity(), i.getUnitPrice());
        }).toList();
        return new StaffOrderResponse(o.getId(), o.getTableNumber(), o.getStatus(), o.getNote(), o.getTotal(),
                Texts.iso(o.getCreatedAt()), items);
    }
}
