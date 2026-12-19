package com.commerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemDTO {
    private String productId;
    private String variantProductId;
    private String productName;
    private String name;
    private String brandName;
    private String imageUrl;
    private String color;
    private String size;
    private int quantity;
    private double unitPrice;
    private String currency;
    private Integer stockQty;
    private String basePrice;
    private String displayPrice;
    private String itemSubTotal;
    private String itemDisplaySubTotal;
}
