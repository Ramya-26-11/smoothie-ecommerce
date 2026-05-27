package com.smoothie.ecommerce.service;

import com.smoothie.ecommerce.dto.PricingDTO;
import com.smoothie.ecommerce.dto.TierPricingDTO;
import com.smoothie.ecommerce.exception.ResourceNotFoundException;
import com.smoothie.ecommerce.model.*;
import com.smoothie.ecommerce.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PricingService {

    private final UserPricingRepository userPricingRepo;
    private final TierPricingRepository tierPricingRepo;
    private final UserRepository userRepo;
    private final ProductRepository productRepo;

    /**
     * Resolves the effective price for a user/product/quantity combination.
     * Priority: 1. User-specific price  2. Tier/bulk price  3. B2B base price  4. Base price
     */
    public BigDecimal resolvePrice(User user, Product product, int quantity) {
        // 1. User-specific pricing
        Optional<UserPricing> userPricing = userPricingRepo
            .findByUserIdAndProductId(user.getId(), product.getId());
        if (userPricing.isPresent()) {
            UserPricing up = userPricing.get();
            LocalDate today = LocalDate.now();
            boolean validFrom = up.getValidFrom() == null || !today.isBefore(up.getValidFrom());
            boolean validTo   = up.getValidTo()   == null || !today.isAfter(up.getValidTo());
            if (validFrom && validTo) {
                return up.getCustomPrice();
            }
        }

        // 2. Tier pricing
        Optional<TierPricing> tier = tierPricingRepo
            .findMatchingTier(product.getId(), user.getUserType(), quantity);
        if (tier.isPresent()) {
            return tier.get().getPrice();
        }

        // 3. B2B base price
        if (user.getUserType() == User.UserType.B2B && product.getB2bPrice() != null) {
            return product.getB2bPrice();
        }

        // 4. Default base price
        return product.getBasePrice();
    }

    @Transactional
    public UserPricing setUserPrice(PricingDTO dto) {
        User user = userRepo.findById(dto.getUserId())
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Product product = productRepo.findById(dto.getProductId())
            .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        UserPricing pricing = userPricingRepo
            .findByUserIdAndProductId(dto.getUserId(), dto.getProductId())
            .orElse(UserPricing.builder().user(user).product(product).build());

        pricing.setCustomPrice(dto.getCustomPrice());
        pricing.setValidFrom(dto.getValidFrom());
        pricing.setValidTo(dto.getValidTo());
        return userPricingRepo.save(pricing);
    }

    @Transactional
    public TierPricing addTierPricing(TierPricingDTO dto) {
        Product product = productRepo.findById(dto.getProductId())
            .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        TierPricing tier = TierPricing.builder()
            .product(product)
            .userType(dto.getUserType())
            .minQuantity(dto.getMinQuantity())
            .maxQuantity(dto.getMaxQuantity())
            .price(dto.getPrice())
            .build();
        return tierPricingRepo.save(tier);
    }
}
