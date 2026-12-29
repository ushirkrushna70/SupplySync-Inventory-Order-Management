package com.supplysync.web;

import com.supplysync.model.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class Dto {
    private Dto() {}

    public record Register(@NotBlank String name, @Email @NotBlank String email, @Size(min = 8, max = 60) String password) {}
    public record Login(@NotBlank String email, @NotBlank String password) {}
    public record UserView(Long id, String name, String email, Role role, boolean enabled) {
        static UserView of(User u) { return new UserView(u.id, u.name, u.email, u.role, u.enabled); }
    }
    public record Session(String token, String refreshToken, UserView user) {}
    public record Name(@NotBlank String name) {}
    public record SupplierIn(@NotBlank String name, @Email String email, String phone, String city) {}
    public record ProductIn(@NotBlank String sku, @NotBlank String name, @NotNull Long categoryId, @NotNull Long supplierId,
                            @NotNull @DecimalMin("0.01") BigDecimal price, @Min(0) int stock, @Min(0) int reorderLevel) {}
    public record ProductView(Long id, String sku, String name, String category, Long categoryId, String supplier,
                              Long supplierId, BigDecimal price, int stock, int reorderLevel) {
        static ProductView of(Product p) {
            return new ProductView(p.id, p.sku, p.name, p.category.name, p.category.id, p.supplier.name, p.supplier.id,
                p.price, p.stock, p.reorderLevel);
        }
    }
    public record Adjust(@NotNull Long productId, int change, @NotBlank String reason) {}
    public record Line(@NotNull Long productId, @Min(1) @Max(100000) int quantity) {}
    public record OrderIn(@NotBlank String customer, @NotEmpty List<@Valid Line> items) {}
    public record PurchaseIn(@NotNull Long productId, @Min(1) @Max(100000) int quantity) {}
    public record PurchaseView(Long id, String product, String supplier, int quantity, PurchaseStatus status, Instant createdAt) {}
}
