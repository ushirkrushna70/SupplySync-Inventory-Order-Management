package com.supplysync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@org.springframework.cache.annotation.EnableCaching
public class SupplySyncApplication {
    public static void main(String[] args) { SpringApplication.run(SupplySyncApplication.class, args); }
}
