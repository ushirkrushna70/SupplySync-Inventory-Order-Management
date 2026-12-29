package com.supplysync.service;

import com.supplysync.exception.ApiException;
import com.supplysync.model.*;
import com.supplysync.repo.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Every stock change goes through move(), with the product row locked. */
@Service
@Transactional
public class InventoryService {
    private final ProductRepo products;
    private final OrderRepo orders;
    private final PurchaseRepo purchases;
    private final MovementRepo movements;
    private final EntityManager em;
    private final ApplicationEventPublisher events;

    public InventoryService(ProductRepo products, OrderRepo orders, PurchaseRepo purchases, MovementRepo movements, EntityManager em, ApplicationEventPublisher events) {
        this.events = events;
        this.em = em;
        this.products = products; this.orders = orders; this.purchases = purchases; this.movements = movements;
    }

    public void move(Long productId, int change, String reason) {
        Product p = products.lockById(productId).orElseThrow(() -> ApiException.notFound("Product not found"));
        em.refresh(p, LockModeType.PESSIMISTIC_WRITE); // never work on cached, stale stock
        long next = (long) p.stock + change;
        if (next < 0) throw ApiException.bad("Not enough stock for " + p.name + " (available " + p.stock + ")");
        if (next > 1_000_000_000L) throw ApiException.bad("Stock value too large");
        p.stock = (int) next;
        Movement m = new Movement();
        m.productId = p.id; m.productName = p.name; m.change = change; m.stockAfter = p.stock; m.reason = reason;
        movements.save(m);
    }

    /** All lines succeed or the whole order rolls back. */
    public SalesOrder placeOrder(String customer, Map<Long, Integer> lines) {
        if (lines.isEmpty()) throw ApiException.bad("Add at least one item");
        SalesOrder o = new SalesOrder();
        o.customer = customer;
        // Sorted ids give a fixed lock order, which avoids deadlocks.
        for (var e : new TreeMap<>(lines).entrySet()) {
            int qty = e.getValue();
            if (qty <= 0) throw ApiException.bad("Quantity must be positive");
            move(e.getKey(), -qty, "Sale to " + customer);
            Product p = products.findById(e.getKey()).orElseThrow();
            if (!p.active) throw ApiException.bad(p.name + " is no longer sold");
            OrderItem item = new OrderItem();
            item.productId = p.id; item.name = p.name; item.quantity = qty; item.price = p.price;
            o.items.add(item);
            o.total = o.total.add(p.price.multiply(BigDecimal.valueOf(qty)));
        }
        orders.save(o);
        publish(o);
        return o;
    }

    public void advance(Long orderId, OrderStatus next) {
        SalesOrder o = orders.lockById(orderId).orElseThrow(() -> ApiException.notFound("Order not found"));
        boolean allowed = switch (next) {
            case SHIPPED -> o.status == OrderStatus.PLACED;
            case DELIVERED -> o.status == OrderStatus.SHIPPED;
            case CANCELLED -> o.status == OrderStatus.PLACED;
            default -> false;
        };
        if (!allowed) throw ApiException.bad("Cannot change " + o.status + " to " + next);
        if (next == OrderStatus.CANCELLED)
            o.items.stream().sorted(Comparator.comparing((OrderItem i) -> i.productId))
                .forEach(i -> move(i.productId, i.quantity, "Order #" + o.id + " cancelled"));
        o.status = next;
        publish(o);
    }

    private void publish(SalesOrder o) {
        events.publishEvent(new OrderEvent(o.id, o.customer, o.status.name(), o.total.toPlainString()));
    }

    public void createPurchase(Long productId, int quantity) {
        Purchase p = new Purchase();
        p.product = products.findById(productId).orElseThrow(() -> ApiException.notFound("Product not found"));
        p.quantity = quantity;
        purchases.save(p);
    }

    public void closePurchase(Long id, boolean receive) {
        Purchase p = purchases.lockById(id).orElseThrow(() -> ApiException.notFound("Purchase not found"));
        if (p.status != PurchaseStatus.ORDERED) throw ApiException.bad("Purchase already closed");
        if (receive) move(p.product.id, p.quantity, "Purchase #" + p.id + " received");
        p.status = receive ? PurchaseStatus.RECEIVED : PurchaseStatus.CANCELLED;
    }
}
