package com.smoothie.ecommerce.dto;

import com.smoothie.ecommerce.model.User;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class PricingDTO {
    @NotNull private Long userId;
    @NotNull private Long productId;

    @NotNull @DecimalMin("0.01")
    private BigDecimal customPrice;

    private LocalDate validFrom;
    private LocalDate validTo;
}
