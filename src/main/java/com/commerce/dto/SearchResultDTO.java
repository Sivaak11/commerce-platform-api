package com.commerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResultDTO {
    private List<ProductDTO> content;
    private int page;
    private int pageSize;
    private long totalElements;
    private int totalPages;
    private Map<String, List<FacetItemDTO>> facets;
    private String query;
    private String selectedCategory;
    private String selectedBrand;
    private String selectedColor;
    private String selectedSize;
    private String sort;
    private Double minPrice;
    private Double maxPrice;
    private List<BreadcrumbDTO> breadcrumbs;
}
