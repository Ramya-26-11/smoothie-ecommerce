package com.smoothie.ecommerce.service;

import com.smoothie.ecommerce.exception.ResourceNotFoundException;
import com.smoothie.ecommerce.model.Category;
import com.smoothie.ecommerce.model.Product;
import com.smoothie.ecommerce.model.User;
import com.smoothie.ecommerce.repository.CategoryRepository;
import com.smoothie.ecommerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepo;
    private final CategoryRepository categoryRepo;
    private final PricingService pricingService;

    public Page<Product> listActive(Pageable pageable) {
        return productRepo.findByActiveTrue(pageable);
    }

    public Page<Product> listByCategory(Long categoryId, Pageable pageable) {
        return productRepo.findByCategoryIdAndActiveTrue(categoryId, pageable);
    }

    public Page<Product> search(String query, Pageable pageable) {
        return productRepo.search(query, pageable);
    }

    public Product getById(Long id) {
        return productRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    public BigDecimal getPriceForUser(Long productId, User user, int quantity) {
        Product product = getById(productId);
        return pricingService.resolvePrice(user, product, quantity);
    }

    @Transactional
    public Product create(Product product) {
        if (product.getSku() == null || product.getSku().isBlank()) {
            product.setSku(generateSku(product.getName()));
        }
        if (productRepo.existsBySku(product.getSku())) {
            throw new IllegalStateException("SKU already exists: " + product.getSku());
        }
        return productRepo.save(product);
    }

    @Transactional
    public Product update(Long id, Product updates) {
        Product product = getById(id);
        if (updates.getName() != null) product.setName(updates.getName());
        if (updates.getDescription() != null) product.setDescription(updates.getDescription());
        if (updates.getBasePrice() != null) product.setBasePrice(updates.getBasePrice());
        if (updates.getB2bPrice() != null) product.setB2bPrice(updates.getB2bPrice());
        if (updates.getImageUrl() != null) product.setImageUrl(updates.getImageUrl());
        if (updates.getIngredients() != null) product.setIngredients(updates.getIngredients());
        product.setStockQuantity(updates.getStockQuantity());
        product.setBackOrderAllowed(updates.isBackOrderAllowed());
        product.setBackOrderLimit(updates.getBackOrderLimit());
        return productRepo.save(product);
    }

    @Transactional
    public void updateStock(Long id, int delta) {
        Product product = getById(id);
        int newQty = product.getStockQuantity() + delta;
        if (newQty < 0) newQty = 0;
        product.setStockQuantity(newQty);
        productRepo.save(product);
    }

    @Transactional
    public void deactivate(Long id) {
        Product product = getById(id);
        product.setActive(false);
        productRepo.save(product);
    }

    public List<Category> listCategories() {
        return categoryRepo.findByParentIsNullAndActiveTrue();
    }

    @Transactional
    public Category createCategory(Category category) {
        return categoryRepo.save(category);
    }

    private String generateSku(String name) {
        return "SK-" + name.replaceAll("[^a-zA-Z0-9]", "").toUpperCase().substring(0, Math.min(6, name.length()))
               + "-" + System.currentTimeMillis() % 10000;
    }
}
