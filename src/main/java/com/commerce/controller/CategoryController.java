package com.commerce.controller;

import com.commerce.dto.ApiResponse;
import com.commerce.dto.CategoryNodeDTO;
import com.commerce.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@Tag(name = "Categories", description = "Multi-level category hierarchy for mega menu, breadcrumbs, and catalog navigation")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping({"/tree", ""})
    @Operation(summary = "Get hierarchical category tree with rollup product counts")
    public ResponseEntity<ApiResponse<List<CategoryNodeDTO>>> getCategoryTree() {
        return ResponseEntity.ok(ApiResponse.ok(categoryService.getCategoryTree()));
    }

    @GetMapping("/flat")
    @Operation(summary = "Get flat ordered list of active categories with breadcrumb trails")
    public ResponseEntity<ApiResponse<List<CategoryNodeDTO>>> getFlatCategories() {
        return ResponseEntity.ok(ApiResponse.ok(categoryService.getFlatCategories()));
    }

    @GetMapping("/{categoryIdOrSlug}")
    @Operation(summary = "Get single category node, direct children, and breadcrumb trail by ID or slug")
    public ResponseEntity<ApiResponse<CategoryNodeDTO>> getCategory(@PathVariable String categoryIdOrSlug) {
        return categoryService.getCategoryByIdOrSlug(categoryIdOrSlug)
                .map(node -> ResponseEntity.ok(ApiResponse.ok(node)))
                .orElseGet(() -> ResponseEntity.status(404)
                        .body(ApiResponse.error("Category not found: " + categoryIdOrSlug)));
    }
}
