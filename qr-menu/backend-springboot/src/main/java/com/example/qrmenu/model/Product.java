package com.example.qrmenu.model;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long cafeId;

    @Column(nullable = false)
    private Long categoryId;

    @Convert(converter = TextMapConverter.class)
    @Column(length = 4000)
    private Map<String, String> name;

    @Convert(converter = TextMapConverter.class)
    @Column(length = 4000)
    private Map<String, String> description;

    private double price;

    @Column(length = 500)
    private String image;

    private boolean available = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCafeId() { return cafeId; }
    public void setCafeId(Long cafeId) { this.cafeId = cafeId; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Map<String, String> getName() { return name; }
    public void setName(Map<String, String> name) { this.name = name; }
    public Map<String, String> getDescription() { return description; }
    public void setDescription(Map<String, String> description) { this.description = description; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}
