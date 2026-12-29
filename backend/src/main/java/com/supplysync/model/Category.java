package com.supplysync.model;

import jakarta.persistence.*;

@Entity
public class Category implements java.io.Serializable {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(unique = true, nullable = false) public String name;
}
