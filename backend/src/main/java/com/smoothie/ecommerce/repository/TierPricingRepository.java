package com.smoothie.ecommerce.repository;

import com.smoothie.ecommerce.model.TierPricing;
import com.smoothie.ecommerce.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface TierPricingRepository extends JpaRepository<TierPricing, Long> {
    List<TierPricing> findByProductIdAndUserTypeOrderByMinQuantityAsc(Long productId, User.UserType userType);

    @Query("SELECT t FROM TierPricing t WHERE t.product.id = :productId AND t.userType = :userType " +
           "AND t.minQuantity <= :qty AND (t.maxQuantity IS NULL OR t.maxQuantity >= :qty) " +
           "ORDER BY t.minQuantity DESC")
    Optional<TierPricing> findMatchingTier(@Param("productId") Long productId,
                                           @Param("userType") User.UserType userType,
                                           @Param("qty") int qty);
}
