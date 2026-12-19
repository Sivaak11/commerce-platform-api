package com.commerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDTO {
    private String productId;
    private String productTypeId;
    private String primaryProductCategoryId;
    private String internalName;
    private String brandName;
    private String productName;
    private String description;
    private String longDescription;
    private String smallImageUrl;
    private String mediumImageUrl;
    private String largeImageUrl;
    private String isVirtual;
    private String isVariant;
    private Double price;
    private Double minPrice;
    private Double maxPrice;
    private String currency;
    private Integer stockQty;
    private Boolean inStock;
    private String color;
    private String colorFamily;
    private String size;
    private String productType;
    private String category;
    private String categoryTrailIds;
    private String categoryTrailNames;
    private List<BreadcrumbDTO> breadcrumbs;

    private String parentProductId;
    private List<ColorSwatchDTO> colorSwatches;
    private List<String> availableSizes;
    private List<ProductVariantDTO> variants;
}
