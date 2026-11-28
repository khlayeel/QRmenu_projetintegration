package com.example.qrmenu.model;

import java.util.List;
import java.util.Map;

/**
 * Cycle de vie d'une commande : new -> accepted -> preparing -> ready -> done, ou new -> cancelled.
 * (Les valeurs sont celles utilisées par le client React et l'application Kotlin : ne pas les renommer.)
 */
public final class OrderStatus {
    private OrderStatus() {}

    public static final List<String> ALL = List.of("new", "accepted", "preparing", "ready", "done", "cancelled");
    public static final List<String> ACTIVE = List.of("new", "accepted", "preparing", "ready");
    public static final Map<String, List<String>> NEXT = Map.of(
            "new", List.of("accepted", "cancelled"),
            "accepted", List.of("preparing"),
            "preparing", List.of("ready"),
            "ready", List.of("done"));
}
