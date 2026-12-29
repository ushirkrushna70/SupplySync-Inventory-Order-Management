package com.supplysync.repo;

import com.supplysync.model.Movement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovementRepo extends JpaRepository<Movement, Long> {
    List<Movement> findTop100ByOrderByIdDesc();
}
