package com.smoothie.ecommerce.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "products")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String sku;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "base_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "b2b_price", precision = 10, scale = 2)
    private BigDecimal b2bPrice;

    @Column(name = "stock_quantity")
    private int stockQuantity = 0;

    @Column(name = "back_order_allowed")
    private boolean backOrderAllowed = false;

    @Column(name = "back_order_limit")
    private int backOrderLimit = 0;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "weight_ml")
    private Integer weightMl;

    @Column(name = "ingredients", columnDefinition = "TEXT")
    private String ingredients;

    @Column(name = "calories_per_serving")
    private Integer caloriesPerServing;

    @Column(name = "is_active")
    private boolean active = true;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<TierPricing> tierPricingList;
}
