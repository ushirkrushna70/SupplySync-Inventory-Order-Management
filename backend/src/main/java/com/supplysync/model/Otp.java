package com.supplysync.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Otp {
    @Id public String email;
    public String codeHash;
    public int attempts;
    public Instant expiresAt;
    public Instant sentAt;
}
