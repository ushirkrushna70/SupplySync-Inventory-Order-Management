package com.supplysync.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
public class SalesOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String customer;
    @Enumerated(EnumType.STRING) public OrderStatus status = OrderStatus.PLACED;
    @Column(precision = 19, scale = 2) public BigDecimal total = BigDecimal.ZERO;
    public Instant createdAt = Instant.now();
    @ElementCollection(fetch = FetchType.EAGER) public List<OrderItem> items = new ArrayList<>();
}
