package com.example.qrmenu.repository;

import com.example.qrmenu.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);
    boolean existsByRole(String role);
    List<User> findByCafeIdAndRoleOrderByIdAsc(Long cafeId, String role);
}
