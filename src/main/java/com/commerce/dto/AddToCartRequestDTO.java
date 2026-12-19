package com.commerce.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddToCartRequestDTO {
    @NotBlank(message = "Product ID is required")
    @JsonAlias({"add_product_id", "ADD_PRODUCT_ID", "product_id"})
    private String productId;

    private String variantProductId;

    @Builder.Default
    @Min(value = 1, message = "Quantity must be at least 1")
    @Max(value = 50, message = "Quantity cannot exceed 50 per item")
    private int quantity = 1;

    private String color;
    private String size;
    // Ignored by CartService for pricing authority; kept only for legacy client DTO compatibility
    private Double price;
    private String productName;
    private String imageUrl;
}
