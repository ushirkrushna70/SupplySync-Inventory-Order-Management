package com.supplysync.model;

import jakarta.persistence.*;

@Entity @Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String name;
    @Column(unique = true, nullable = false) public String email;
    public String password;
    @Enumerated(EnumType.STRING) public Role role = Role.STAFF;
    public boolean enabled = true;
}
