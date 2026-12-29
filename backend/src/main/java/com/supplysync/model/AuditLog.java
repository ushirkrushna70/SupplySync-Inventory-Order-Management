package com.supplysync.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public Long userId;
    public String action;
    public int status;
    public Instant createdAt = Instant.now();
}
