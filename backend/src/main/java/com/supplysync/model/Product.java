package com.supplysync.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(unique = true, nullable = false) public String sku;
    public String name;
    @ManyToOne public Category category;
    @ManyToOne public Supplier supplier;
    @Column(precision = 19, scale = 2) public BigDecimal price;
    public int stock;
    public int reorderLevel;
    public boolean active = true;
}
