package com.supplysync.repo;

import com.supplysync.model.SalesOrder;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface OrderRepo extends JpaRepository<SalesOrder, Long> {
    List<SalesOrder> findAllByOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from SalesOrder o where o.id = ?1")
    Optional<SalesOrder> lockById(Long id);
}
