package com.supplysync.web;

import com.supplysync.exception.ApiException;
import com.supplysync.model.*;
import com.supplysync.repo.*;
import com.supplysync.service.InventoryService;
import com.supplysync.web.Dto.*;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.cache.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class CatalogController {
    private final ProductRepo products;
    private final CategoryRepo categories;
    private final SupplierRepo suppliers;
    private final InventoryService inventory;

    public CatalogController(ProductRepo products, CategoryRepo categories, SupplierRepo suppliers, InventoryService inventory) {
        this.products = products; this.categories = categories; this.suppliers = suppliers; this.inventory = inventory;
    }

    @GetMapping("/categories") @Cacheable("categories") public List<Category> categories() { return categories.findAll(); }

    @PostMapping("/categories") @CacheEvict(value = "categories", allEntries = true)
    public void addCategory(@Valid @RequestBody Name n) {
        Category c = new Category();
        c.name = n.name().trim();
        categories.save(c);
    }

    @GetMapping("/suppliers") @Cacheable("suppliers") public List<Supplier> suppliers() { return suppliers.findAll(); }

    @PostMapping("/suppliers") @CacheEvict(value = "suppliers", allEntries = true)
    public void addSupplier(@Valid @RequestBody SupplierIn in) {
        Supplier s = new Supplier();
        s.name = in.name(); s.email = in.email(); s.phone = in.phone(); s.city = in.city();
        suppliers.save(s);
    }

    @GetMapping("/products") @Transactional(readOnly = true)
    public Map<String, Object> list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        Page<Product> r = products.search(q.trim().toLowerCase(),
            PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 500), Sort.by("name")));
        return Map.of("items", r.getContent().stream().map(ProductView::of).toList(),
            "pages", r.getTotalPages(), "total", r.getTotalElements());
    }

    @PostMapping("/products") @Transactional
    public void add(@Valid @RequestBody ProductIn in) {
        if (products.existsBySku(in.sku().trim())) throw ApiException.bad("SKU already exists");
        Product p = new Product();
        p.sku = in.sku().trim();
        apply(p, in);
        p = products.save(p);
        if (in.stock() > 0) inventory.move(p.id, in.stock(), "Opening stock");
    }

    /** Stock is changed only through stock adjustments, orders and purchases. */
    @PutMapping("/products/{id}") @Transactional
    public void edit(@PathVariable Long id, @Valid @RequestBody ProductIn in) {
        apply(products.lockById(id).orElseThrow(() -> ApiException.notFound("Product not found")), in);
    }

    @DeleteMapping("/products/{id}") @Transactional
    public void remove(@PathVariable Long id) {
        products.lockById(id).orElseThrow(() -> ApiException.notFound("Product not found")).active = false;
    }

    private void apply(Product p, ProductIn in) {
        p.name = in.name(); p.price = in.price(); p.reorderLevel = in.reorderLevel();
        p.category = categories.findById(in.categoryId()).orElseThrow(() -> ApiException.bad("Choose a category"));
        p.supplier = suppliers.findById(in.supplierId()).orElseThrow(() -> ApiException.bad("Choose a supplier"));
    }
}
