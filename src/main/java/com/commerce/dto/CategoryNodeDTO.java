package com.commerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryNodeDTO {
    private String categoryId;
    private String parentCategoryId;
    private String categoryName;
    private String slug;
    private String description;
    private String imageUrl;
    private int categoryLevel;
    private int displayOrder;
    private String trailIds;
    private String trailNames;
    private int directProductCount;
    private int productCount;

    @Builder.Default
    private List<CategoryNodeDTO> children = new ArrayList<>();

    @Builder.Default
    private List<BreadcrumbDTO> breadcrumbs = new ArrayList<>();
}
