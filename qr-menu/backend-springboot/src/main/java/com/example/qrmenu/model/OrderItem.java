package com.example.qrmenu.model;

import jakarta.persistence.*;
import java.util.*;

/** Une ligne de commande. Le nom du produit est COPIÉ au moment de la commande. */
@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Pas de clé étrangère : si le produit est supprimé, la ligne reste lisible (historique)
    private Long productId;

    @Convert(converter = TextMapConverter.class)
    @Column(length = 4000)
    private Map<String, String> name;

    private double unitPrice;

    private int quantity;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public Map<String, String> getName() { return name; }
    public void setName(Map<String, String> name) { this.name = name; }
    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
