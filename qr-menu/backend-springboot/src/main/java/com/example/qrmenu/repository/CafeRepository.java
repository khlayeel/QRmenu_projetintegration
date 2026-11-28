package com.example.qrmenu.repository;

import com.example.qrmenu.model.Cafe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CafeRepository extends JpaRepository<Cafe, Long> {
    Optional<Cafe> findBySlugAndActiveTrue(String slug);
    boolean existsBySlug(String slug);
}
