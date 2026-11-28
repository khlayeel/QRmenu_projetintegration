package com.example.qrmenu.model;

import jakarta.persistence.*;
import java.util.*;

/** Un café (le tenant). Les textes sont multilingues : {"fr": ..., "en": ..., "ar": ...}. */
@Entity
@Table(name = "cafes")
public class Cafe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 80)
    private String slug;

    @Convert(converter = TextMapConverter.class)
    @Column(length = 4000)
    private Map<String, String> name;

    @Convert(converter = TextMapConverter.class)
    @Column(length = 4000)
    private Map<String, String> description;

    @Column(length = 500)
    private String logo;

    @Column(length = 80)
    private String openingHours;

    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public Map<String, String> getName() { return name; }
    public void setName(Map<String, String> name) { this.name = name; }
    public Map<String, String> getDescription() { return description; }
    public void setDescription(Map<String, String> description) { this.description = description; }
    public String getLogo() { return logo; }
    public void setLogo(String logo) { this.logo = logo; }
    public String getOpeningHours() { return openingHours; }
    public void setOpeningHours(String openingHours) { this.openingHours = openingHours; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
