package com.example.qrmenu.repository;

import com.example.qrmenu.model.CafeTable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CafeTableRepository extends JpaRepository<CafeTable, Long> {
    List<CafeTable> findByCafeIdOrderByIdAsc(Long cafeId);
    Optional<CafeTable> findByIdAndCafeId(Long id, Long cafeId);
    Optional<CafeTable> findByQrTokenAndCafeId(String qrToken, Long cafeId);
    boolean existsByCafeIdAndNumber(Long cafeId, String number);
    boolean existsByCafeIdAndNumberAndIdNot(Long cafeId, String number, Long id);
    List<CafeTable> findByWaiterId(Long waiterId);
    long countByWaiterId(Long waiterId);
}
