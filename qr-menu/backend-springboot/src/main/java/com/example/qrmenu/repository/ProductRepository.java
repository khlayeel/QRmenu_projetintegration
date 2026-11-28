package com.example.qrmenu.repository;

import com.example.qrmenu.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByCafeIdOrderByIdAsc(Long cafeId);
    List<Product> findByCafeIdAndCategoryIdOrderByIdAsc(Long cafeId, Long categoryId);
    List<Product> findByCafeIdAndAvailableTrueOrderByIdAsc(Long cafeId);
    List<Product> findByCategoryId(Long categoryId);
    long countByCategoryId(Long categoryId);
}
