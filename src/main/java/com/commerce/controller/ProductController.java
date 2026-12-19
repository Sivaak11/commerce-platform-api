package com.commerce.controller;

import com.commerce.dto.ApiResponse;
import com.commerce.dto.FacetItemDTO;
import com.commerce.dto.ProductDTO;
import com.commerce.dto.SearchResultDTO;
import com.commerce.service.ProductService;
import com.commerce.service.SolrSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Endpoints for catalog listing, faceted search, sorting, and product details")
public class ProductController {

    private final ProductService productService;
    private final SolrSearchService solrSearchService;
    private final boolean solrEnabled;

    public ProductController(ProductService productService,
                             SolrSearchService solrSearchService,
                             @Value("${solr.enabled:false}") boolean solrEnabled) {
        this.productService = productService;
        this.solrSearchService = solrSearchService;
        this.solrEnabled = solrEnabled;
    }

    @GetMapping
    @Operation(summary = "Search and filter curated products with server-side pagination, facets, and sorting")
    public ResponseEntity<ApiResponse<SearchResultDTO>> listProducts(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "brand", required = false) String brand,
            @RequestParam(value = "color", required = false) String color,
            @RequestParam(value = "size", required = false) String size,
            @RequestParam(value = "minPrice", required = false) Double minPrice,
            @RequestParam(value = "maxPrice", required = false) Double maxPrice,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "pageSize", defaultValue = "16") int pageSize) {

        String effectiveQuery = (search != null && !search.isBlank()) ? search : q;

        if (solrEnabled && brand == null && minPrice == null && maxPrice == null) {
            SearchResultDTO solrResult = solrSearchService.search(effectiveQuery, category, color, size, sort, page, pageSize);
            if (solrResult != null && solrResult.getTotalElements() > 0) {
                return ResponseEntity.ok(ApiResponse.ok(solrResult));
            }
        }

        SearchResultDTO catalogResult = productService.searchCatalog(
                effectiveQuery, category, brand, color, size, minPrice, maxPrice, sort, page, pageSize);
        return ResponseEntity.ok(ApiResponse.ok(catalogResult));
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get full product details, pricing, stock, and variants by product ID or variant SKU ID")
    public ResponseEntity<ApiResponse<ProductDTO>> getProductById(@PathVariable("productId") String productId) {
        java.util.Optional<ProductDTO> result = productService.getProductById(productId);
        if (result.isEmpty() && solrEnabled) {
            result = solrSearchService.getProductById(productId);
        }
        return result
                .map(dto -> ResponseEntity.ok(ApiResponse.ok(dto)))
                .orElseGet(() -> ResponseEntity.status(404)
                        .body(ApiResponse.error("Product not found with id: " + productId)));
    }

    @GetMapping("/categories")
    @Operation(summary = "Get catalog facet counts across categories, brands, colors, and sizes")
    public ResponseEntity<ApiResponse<Map<String, List<FacetItemDTO>>>> getCategories() {
        Map<String, List<FacetItemDTO>> facets = productService.getCatalogFacetsSummary();
        if (facets.isEmpty() && solrEnabled) {
            facets = solrSearchService.getCategories();
        }
        return ResponseEntity.ok(ApiResponse.ok(facets));
    }
}
