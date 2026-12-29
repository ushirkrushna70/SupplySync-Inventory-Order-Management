package com.supplysync.model;

import jakarta.persistence.*;

@Entity
public class Supplier implements java.io.Serializable {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String name;
    public String email;
    public String phone;
    public String city;
}
