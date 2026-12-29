package com.supplysync.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Embeddable
public class OrderItem {
    public Long productId;
    public String name;
    public int quantity;
    @Column(precision = 19, scale = 2) public BigDecimal price;
}
