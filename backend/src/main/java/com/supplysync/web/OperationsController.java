package com.supplysync.web;

import com.supplysync.exception.ApiException;
import com.supplysync.model.*;
import com.supplysync.repo.*;
import com.supplysync.service.InventoryService;
import com.supplysync.web.Dto.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class OperationsController {
    private final InventoryService inventory;
    private final ProductRepo products;
    private final OrderRepo orders;
    private final PurchaseRepo purchases;
    private final MovementRepo movements;

    public OperationsController(InventoryService inventory, ProductRepo products, OrderRepo orders,
                                PurchaseRepo purchases, MovementRepo movements) {
        this.inventory = inventory; this.products = products; this.orders = orders;
        this.purchases = purchases; this.movements = movements;
    }

    @PostMapping("/stock/adjust")
    void adjust(@Valid @RequestBody Adjust a) {
        if (a.change() == 0) throw ApiException.bad("Change cannot be zero");
        inventory.move(a.productId(), a.change(), a.reason());
    }

    @GetMapping("/stock/movements") List<Movement> movements() { return movements.findTop100ByOrderByIdDesc(); }

    @GetMapping("/orders") List<SalesOrder> orders() { return orders.findAllByOrderByIdDesc(); }

    @PostMapping("/orders")
    Map<String, Long> place(@Valid @RequestBody OrderIn in) {
        Map<Long, Integer> lines = in.items().stream()
            .collect(Collectors.toMap(Line::productId, Line::quantity, Integer::sum));
        return Map.of("id", inventory.placeOrder(in.customer(), lines).id);
    }

    @PostMapping("/orders/{id}/status/{status}")
    void status(@PathVariable Long id, @PathVariable OrderStatus status) { inventory.advance(id, status); }

    @GetMapping("/purchases") @Transactional(readOnly = true)
    public List<PurchaseView> purchases() {
        return purchases.findAllByOrderByIdDesc().stream().map(p -> new PurchaseView(p.id, p.product.name,
            p.product.supplier.name, p.quantity, p.status, p.createdAt)).toList();
    }

    @PostMapping("/purchases")
    void buy(@Valid @RequestBody PurchaseIn in) { inventory.createPurchase(in.productId(), in.quantity()); }

    @PostMapping("/purchases/{id}/receive")
    void receive(@PathVariable Long id) { inventory.closePurchase(id, true); }

    @PostMapping("/purchases/{id}/cancel")
    void cancel(@PathVariable Long id) { inventory.closePurchase(id, false); }

    @GetMapping("/dashboard") @Transactional(readOnly = true)
    public Map<String, Object> dashboard() {
        List<Product> all = products.findByActiveTrueOrderByName();
        List<SalesOrder> sales = orders.findAllByOrderByIdDesc().stream()
            .filter(o -> o.status != OrderStatus.CANCELLED).toList();
        BigDecimal revenue = sales.stream().map(o -> o.total).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal value = all.stream().map(p -> p.price.multiply(BigDecimal.valueOf(p.stock))).reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Integer> byCategory = all.stream().collect(Collectors.groupingBy(p -> p.category.name, Collectors.summingInt(p -> p.stock)));
        Map<String, Integer> top = sales.stream().flatMap(o -> o.items.stream())
            .collect(Collectors.groupingBy(i -> i.name, Collectors.summingInt(i -> i.quantity)));
        return Map.of("products", all.size(), "orders", sales.size(), "revenue", revenue, "stockValue", value,
            "byCategory", byCategory, "topProducts", top,
            "lowStock", products.lowStock().stream().map(ProductView::of).toList());
    }
}
