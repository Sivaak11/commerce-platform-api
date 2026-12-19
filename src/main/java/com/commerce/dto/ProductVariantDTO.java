package com.commerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductVariantDTO {
    private String productId;
    private String color;
    private String colorFamily;
    private String colorCodeId;
    private String swatchUrl;
    private String size;
    private String sizeWidth;
    private String skuCode;
    private String imageUrl;
    private String smallImageUrl;
    private Double price;
    private String currency;
    private Integer stockQty;
}
