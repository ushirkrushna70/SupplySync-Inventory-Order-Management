package com.supplysync.repo;

import com.supplysync.model.Purchase;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface PurchaseRepo extends JpaRepository<Purchase, Long> {
    List<Purchase> findAllByOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Purchase p where p.id = ?1")
    Optional<Purchase> lockById(Long id);
}
