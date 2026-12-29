package com.supplysync.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Purchase {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne public Product product;
    public int quantity;
    @Enumerated(EnumType.STRING) public PurchaseStatus status = PurchaseStatus.ORDERED;
    public Instant createdAt = Instant.now();
}
