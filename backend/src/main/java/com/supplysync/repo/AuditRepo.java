package com.supplysync.repo;

import com.supplysync.model.AuditLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditRepo extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop200ByOrderByIdDesc();
}
