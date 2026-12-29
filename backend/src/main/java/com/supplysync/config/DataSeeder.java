package com.supplysync.config;

import com.supplysync.model.*;
import com.supplysync.repo.*;
import com.supplysync.service.InventoryService;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Demo data for local use. Set app.seed=false in a real deployment. */
@Component
public class DataSeeder implements CommandLineRunner {
    private final UserRepo users;
    private final CategoryRepo categories;
    private final SupplierRepo suppliers;
    private final ProductRepo products;
    private final InventoryService inventory;
    private final PasswordEncoder encoder;
    private final boolean seed;

    public DataSeeder(UserRepo users, CategoryRepo categories, SupplierRepo suppliers, ProductRepo products,
                      InventoryService inventory, PasswordEncoder encoder, @Value("${app.seed}") boolean seed) {
        this.users = users; this.categories = categories; this.suppliers = suppliers; this.products = products;
        this.inventory = inventory; this.encoder = encoder; this.seed = seed;
    }

    @Override
    public void run(String... args) {
        if (!seed || users.count() > 0) return;
        user("Admin", "admin@supplysync.com", "Admin@123", Role.ADMIN);
        user("Manager", "manager@supplysync.com", "Manager@123", Role.MANAGER);
        user("Staff", "staff@supplysync.com", "Staff@123", Role.STAFF);
        Category electronics = category("Electronics"), grocery = category("Grocery"), stationery = category("Stationery");
        Supplier s = new Supplier();
        s.name = "Shree Traders"; s.email = "sales@example.com"; s.phone = "9800000000"; s.city = "Pune";
        suppliers.save(s);
        Product kb = product("EL-001", "Wireless Keyboard", electronics, s, "899", 40, 10);
        Product mouse = product("EL-002", "Optical Mouse", electronics, s, "349", 60, 15);
        product("EL-003", "USB-C Charger", electronics, s, "699", 8, 10);
        Product rice = product("GR-001", "Basmati Rice 5kg", grocery, s, "560", 30, 8);
        product("ST-001", "A4 Paper Ream", stationery, s, "280", 5, 20);
        inventory.placeOrder("Rahul Stores", Map.of(kb.id, 5, mouse.id, 10));
        inventory.placeOrder("Om Enterprises", Map.of(rice.id, 6));
        inventory.createPurchase(kb.id, 25);
    }

    private void user(String name, String email, String password, Role role) {
        User u = new User();
        u.name = name; u.email = email; u.password = encoder.encode(password); u.role = role;
        users.save(u);
    }

    private Category category(String name) {
        Category c = new Category();
        c.name = name;
        return categories.save(c);
    }

    private Product product(String sku, String name, Category c, Supplier s, String price, int stock, int reorder) {
        Product p = new Product();
        p.sku = sku; p.name = name; p.category = c; p.supplier = s; p.price = new BigDecimal(price); p.reorderLevel = reorder;
        p = products.save(p);
        inventory.move(p.id, stock, "Opening stock");
        return p;
    }
}
