package com.example.qrmenu.service;

import com.example.qrmenu.dto.AdminDtos.CafeInfoResponse;
import com.example.qrmenu.dto.AdminDtos.TableRequest;
import com.example.qrmenu.dto.AdminDtos.TableResponse;
import com.example.qrmenu.exception.ApiException;
import com.example.qrmenu.model.Cafe;
import com.example.qrmenu.model.CafeTable;
import com.example.qrmenu.model.User;
import com.example.qrmenu.repository.CafeRepository;
import com.example.qrmenu.repository.CafeTableRepository;
import com.example.qrmenu.repository.OrderRepository;
import com.example.qrmenu.repository.UserRepository;
import com.example.qrmenu.security.CafeScope;
import com.example.qrmenu.util.Texts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/** Espace du gérant : son café, ses tables et les liens des QR codes. */
@Service
public class TableService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final CafeTableRepository tables;
    private final CafeRepository cafes;
    private final UserRepository users;
    private final OrderRepository orders;
    private final String clientUrl;

    public TableService(CafeTableRepository tables, CafeRepository cafes, UserRepository users, OrderRepository orders,
                        @Value("${app.client-url}") String clientUrl) {
        this.tables = tables;
        this.cafes = cafes;
        this.users = users;
        this.orders = orders;
        this.clientUrl = clientUrl.replaceAll("/+$", "");
    }

    @Transactional(readOnly = true)
    public CafeInfoResponse myCafe(User user) {
        Cafe c = cafes.findById(CafeScope.of(user)).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Café introuvable"));
        return new CafeInfoResponse(c.getId(), c.getSlug(), Texts.label(c.getName()), clientUrl);
    }

    private TableResponse toResponse(CafeTable t) {
        Cafe cafe = cafes.findById(t.getCafeId()).orElseThrow();
        String waiterEmail = t.getWaiterId() == null ? null : users.findById(t.getWaiterId()).map(User::getEmail).orElse(null);
        return new TableResponse(t.getId(), t.getNumber(), t.getQrToken(), t.getWaiterId(), waiterEmail,
                clientUrl + "/?cafe=" + cafe.getSlug() + "&table=" + t.getQrToken());
    }

    private CafeTable table(User user, Long id) {
        return tables.findByIdAndCafeId(id, CafeScope.of(user)).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Table introuvable"));
    }

    /** Le serveur choisi doit appartenir au même café (et avoir le rôle waiter). */
    private void checkWaiter(User user, Long waiterId) {
        if (waiterId == null) return;
        boolean ok = users.findById(waiterId)
                .filter(w -> CafeScope.of(user).equals(w.getCafeId()) && "waiter".equals(w.getRole())).isPresent();
        if (!ok) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Serveur introuvable dans ce café");
    }

    @Transactional(readOnly = true)
    public List<TableResponse> list(User user) {
        return tables.findByCafeIdOrderByIdAsc(CafeScope.of(user)).stream().map(this::toResponse).toList();
    }

    @Transactional
    public TableResponse create(User user, TableRequest data) {
        Long cafeId = CafeScope.of(user);
        checkWaiter(user, data.waiterId());
        if (tables.existsByCafeIdAndNumber(cafeId, data.number())) throw new ApiException(HttpStatus.CONFLICT, "Ce numéro de table existe déjà");
        CafeTable t = new CafeTable();
        t.setCafeId(cafeId);
        t.setNumber(data.number());
        t.setWaiterId(data.waiterId());
        t.setQrToken(newToken());
        tables.save(t);
        return toResponse(t);
    }

    /** PUT : remplace le numéro et le serveur. Le jeton du QR code ne change jamais (pas besoin de réimprimer). */
    @Transactional
    public TableResponse replace(User user, Long id, TableRequest data) {
        CafeTable t = table(user, id);
        checkWaiter(user, data.waiterId());
        if (tables.existsByCafeIdAndNumberAndIdNot(t.getCafeId(), data.number(), t.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "Ce numéro de table existe déjà");
        }
        t.setNumber(data.number());
        t.setWaiterId(data.waiterId());
        tables.save(t);
        return toResponse(t);
    }

    /** PATCH : seulement les champs présents. "waiter_id": null retire le serveur. */
    @Transactional
    public TableResponse patch(User user, Long id, Map<String, Object> changes) {
        CafeTable t = table(user, id);
        try {
            if (changes.containsKey("waiter_id")) {
                Object raw = changes.get("waiter_id");
                Long waiterId = raw == null ? null : ((Number) raw).longValue();
                checkWaiter(user, waiterId);
                t.setWaiterId(waiterId);
            }
            Object number = changes.get("number");
            if (number != null && !number.toString().isBlank()) {
                String n = number.toString();
                if (n.length() > 20) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Le numéro de table doit contenir entre 1 et 20 caractères");
                t.setNumber(n);
            }
        } catch (ClassCastException e) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Valeur invalide dans la requête");
        }
        tables.save(t);
        return toResponse(t);
    }

    @Transactional
    public void delete(User user, Long id) {
        CafeTable t = table(user, id);
        orders.detachTable(t.getId());      // les commandes restent, sans table
        tables.delete(t);
    }

    private static String newToken() {
        byte[] bytes = new byte[9];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
