package com.supplysync.repo;

import com.supplysync.model.Product;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ProductRepo extends JpaRepository<Product, Long> {
    boolean existsBySku(String sku);

    @Query("select p from Product p where p.active = true and (lower(p.name) like concat('%', :q, '%') or lower(p.sku) like concat('%', :q, '%'))")
    Page<Product> search(@Param("q") String q, Pageable page);

    @Query("select p from Product p where p.active = true and p.stock <= p.reorderLevel order by p.stock")
    List<Product> lowStock();

    List<Product> findByActiveTrueOrderByName();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = ?1")
    Optional<Product> lockById(Long id);
}
