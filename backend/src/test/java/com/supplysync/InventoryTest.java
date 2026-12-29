package com.supplysync;

import static org.junit.jupiter.api.Assertions.*;

import com.supplysync.exception.ApiException;
import com.supplysync.model.*;
import com.supplysync.repo.*;
import com.supplysync.service.InventoryService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1")
class InventoryTest {
    @Autowired InventoryService inventory;
    @Autowired ProductRepo products;

    private int stock(Product p) { return products.findById(p.id).orElseThrow().stock; }

    @Test
    void orderReducesStockAndCancelRestoresIt() {
        Product p = products.findByActiveTrueOrderByName().get(0);
        int before = stock(p);
        SalesOrder o = inventory.placeOrder("Test", Map.of(p.id, 2));
        assertEquals(before - 2, stock(p));
        inventory.advance(o.id, OrderStatus.CANCELLED);
        assertEquals(before, stock(p));
        assertThrows(ApiException.class, () -> inventory.advance(o.id, OrderStatus.SHIPPED));
    }

    @Test
    void failedOrderRollsBackEveryLine() {
        var list = products.findByActiveTrueOrderByName();
        Product a = list.get(0), b = list.get(1);
        int beforeA = stock(a), beforeB = stock(b);
        assertThrows(ApiException.class, () -> inventory.placeOrder("Test", Map.of(a.id, 1, b.id, 999999)));
        assertEquals(beforeA, stock(a));
        assertEquals(beforeB, stock(b));
    }
}
