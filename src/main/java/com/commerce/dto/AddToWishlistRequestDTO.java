package com.commerce.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class AddToWishlistRequestDTO {

    @NotBlank(message = "Product ID is required")
    private String productId;

    private String variantProductId;
}
