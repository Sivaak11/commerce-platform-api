package com.commerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ColorSwatchDTO {
    private String color;
    private String colorFamily;
    private String colorCodeId;
    private String swatchUrl;
    private String imageUrl;
    private String productId;
}
