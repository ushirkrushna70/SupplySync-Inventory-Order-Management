package com.supplysync.repo;

import com.supplysync.model.Otp;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtpRepo extends JpaRepository<Otp, String> {}
