package com.smoothie.ecommerce.controller;

import com.smoothie.ecommerce.exception.ResourceNotFoundException;
import com.smoothie.ecommerce.model.Category;
import com.smoothie.ecommerce.model.Product;
import com.smoothie.ecommerce.model.User;
import com.smoothie.ecommerce.repository.UserRepository;
import com.smoothie.ecommerce.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final UserRepository userRepo;

    @GetMapping("/products")
    public Page<Product> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String q) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        if (q != null && !q.isBlank()) return productService.search(q, pageable);
        if (categoryId != null) return productService.listByCategory(categoryId, pageable);
        return productService.listActive(pageable);
    }

    @GetMapping("/products/{id}")
    public Product getOne(@PathVariable Long id) {
        return productService.getById(id);
    }

    @GetMapping("/products/{id}/price")
    public ResponseEntity<Map<String, Object>> getPrice(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int quantity,
            @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepo.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        BigDecimal price = productService.getPriceForUser(id, user, quantity);
        return ResponseEntity.ok(Map.of("productId", id, "quantity", quantity, "price", price));
    }

    @GetMapping("/categories")
    public List<Category> categories() {
        return productService.listCategories();
    }

    // Admin endpoints
    @PostMapping("/admin/products")
    @PreAuthorize("hasRole('ADMIN')")
    public Product create(@RequestBody Product product) {
        return productService.create(product);
    }

    @PutMapping("/admin/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Product update(@PathVariable Long id, @RequestBody Product product) {
        return productService.update(id, product);
    }

    @PatchMapping("/admin/products/{id}/stock")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> updateStock(@PathVariable Long id, @RequestParam int delta) {
        productService.updateStock(id, delta);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/admin/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        productService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/admin/categories")
    @PreAuthorize("hasRole('ADMIN')")
    public Category createCategory(@RequestBody Category category) {
        return productService.createCategory(category);
    }
}
