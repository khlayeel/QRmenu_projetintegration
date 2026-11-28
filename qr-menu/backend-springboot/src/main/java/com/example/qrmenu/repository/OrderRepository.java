package com.example.qrmenu.repository;

import com.example.qrmenu.model.CustomerOrder;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    long countByTableIdAndStatusIn(Long tableId, Collection<String> statuses);

    Optional<CustomerOrder> findByIdAndCafeId(Long id, Long cafeId);

    // Le gérant voit toutes les commandes de son café (statut facultatif)
    @Query("select o from CustomerOrder o where o.cafeId = :cafeId "
            + "and (:status is null or o.status = :status) order by o.id desc")
    List<CustomerOrder> findForCafe(@Param("cafeId") Long cafeId, @Param("status") String status, Pageable page);

    // Un serveur ne voit que les commandes de SES tables
    @Query("select o from CustomerOrder o where o.cafeId = :cafeId and o.tableId in :tableIds "
            + "and (:status is null or o.status = :status) order by o.id desc")
    List<CustomerOrder> findForTables(@Param("cafeId") Long cafeId, @Param("tableIds") Collection<Long> tableIds,
                                      @Param("status") String status, Pageable page);

    // Table supprimée : on garde les commandes mais on les détache de la table (équivalent de ON DELETE SET NULL)
    @Modifying
    @Query("update CustomerOrder o set o.tableId = null where o.tableId = :tableId")
    void detachTable(@Param("tableId") Long tableId);
}
