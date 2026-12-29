package com.supplysync.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Movement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public Long productId;
    public String productName;
    @Column(name = "qty_change") public int change;
    public int stockAfter;
    public String reason;
    public Instant createdAt = Instant.now();
}
