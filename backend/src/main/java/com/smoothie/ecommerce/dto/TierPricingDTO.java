package com.smoothie.ecommerce.dto;

import com.smoothie.ecommerce.model.User;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class TierPricingDTO {
    @NotNull private Long productId;
    @NotNull private User.UserType userType;
    @Min(1) private int minQuantity;
    private Integer maxQuantity;
    @NotNull @DecimalMin("0.01") private BigDecimal price;
}
