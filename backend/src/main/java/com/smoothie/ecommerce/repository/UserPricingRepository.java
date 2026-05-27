package com.smoothie.ecommerce.repository;

import com.smoothie.ecommerce.model.UserPricing;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface UserPricingRepository extends JpaRepository<UserPricing, Long> {
    Optional<UserPricing> findByUserIdAndProductId(Long userId, Long productId);

    List<UserPricing> findByUserIdAndValidToAfterOrValidToIsNull(Long userId, LocalDate date);
}
