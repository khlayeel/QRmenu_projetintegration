package com.example.qrmenu.model;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long cafeId;

    @Convert(converter = TextMapConverter.class)
    @Column(length = 4000)
    private Map<String, String> name;

    @Convert(converter = TextMapConverter.class)
    @Column(length = 4000)
    private Map<String, String> subtitle;

    @Column(name = "sort_position")
    private int position = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCafeId() { return cafeId; }
    public void setCafeId(Long cafeId) { this.cafeId = cafeId; }
    public Map<String, String> getName() { return name; }
    public void setName(Map<String, String> name) { this.name = name; }
    public Map<String, String> getSubtitle() { return subtitle; }
    public void setSubtitle(Map<String, String> subtitle) { this.subtitle = subtitle; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
}
