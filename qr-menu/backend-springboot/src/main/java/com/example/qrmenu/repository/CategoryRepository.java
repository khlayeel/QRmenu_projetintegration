package com.example.qrmenu.repository;

import com.example.qrmenu.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByCafeIdOrderByPositionAscIdAsc(Long cafeId);
    long countByCafeId(Long cafeId);
}
