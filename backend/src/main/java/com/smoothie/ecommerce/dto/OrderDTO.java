package com.smoothie.ecommerce.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.util.List;

@Data
public class OrderDTO {
    @NotEmpty
    @Valid
    private List<CartItemDTO> items;

    @NotBlank
    private String shippingAddress;

    private String billingAddress;

    private String notes;

    private String paymentTerms;
}
