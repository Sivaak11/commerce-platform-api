package com.commerce.service;

import com.commerce.domain.entity.ProductCategory;
import com.commerce.dto.BreadcrumbDTO;
import com.commerce.dto.CategoryNodeDTO;
import com.commerce.repository.ProductCategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final ProductCategoryRepository categoryRepository;

    public List<CategoryNodeDTO> getCategoryTree() {
        List<ProductCategory> all = categoryRepository.findByIsActiveTrueOrderByCategoryLevelAscDisplayOrderAscCategoryNameAsc();
        Map<String, ProductCategory> byId = new LinkedHashMap<>();
        for (ProductCategory cat : all) {
            byId.put(cat.getCategoryId(), cat);
        }

        Map<String, CategoryNodeDTO> dtoMap = new LinkedHashMap<>();
        for (ProductCategory cat : all) {
            dtoMap.put(cat.getCategoryId(), toNodeDTO(cat, byId));
        }

        List<CategoryNodeDTO> roots = new ArrayList<>();
        for (ProductCategory cat : all) {
            CategoryNodeDTO node = dtoMap.get(cat.getCategoryId());
            if (!StringUtils.hasText(cat.getParentCategoryId())) {
                roots.add(node);
            } else {
                CategoryNodeDTO parent = dtoMap.get(cat.getParentCategoryId());
                if (parent != null) {
                    parent.getChildren().add(node);
                } else {
                    roots.add(node);
                }
            }
        }
        return roots;
    }

    public List<CategoryNodeDTO> getFlatCategories() {
        List<ProductCategory> all = categoryRepository.findByIsActiveTrueOrderByCategoryLevelAscDisplayOrderAscCategoryNameAsc();
        Map<String, ProductCategory> byId = new LinkedHashMap<>();
        for (ProductCategory cat : all) {
            byId.put(cat.getCategoryId(), cat);
        }
        List<CategoryNodeDTO> result = new ArrayList<>(all.size());
        for (ProductCategory cat : all) {
            result.add(toNodeDTO(cat, byId));
        }
        return result;
    }

    public Optional<CategoryNodeDTO> getCategoryByIdOrSlug(String idOrSlug) {
        if (!StringUtils.hasText(idOrSlug)) {
            return Optional.empty();
        }
        List<CategoryNodeDTO> roots = getCategoryTree();
        return findInTree(roots, idOrSlug.trim());
    }

    public List<String> resolveSubtreeCategoryIds(String categoryQuery) {
        if (!StringUtils.hasText(categoryQuery)) {
            return Collections.emptyList();
        }
        String needle = categoryQuery.trim().toLowerCase(Locale.ROOT);
        List<ProductCategory> all = categoryRepository.findByIsActiveTrueOrderByCategoryLevelAscDisplayOrderAscCategoryNameAsc();

        // 1. Exact ID or slug match
        Optional<ProductCategory> exact = all.stream()
                .filter(c -> c.getCategoryId().equalsIgnoreCase(needle)
                        || c.getSlug().equalsIgnoreCase(needle)
                        || c.getCategoryName().equalsIgnoreCase(needle))
                .findFirst();

        // 2. Fallback partial match for legacy frontend terms like "Scrubs", "Pants", "White Coats"
        if (exact.isEmpty()) {
            String mappedNeedle = mapLegacyCategoryAlias(needle);
            exact = all.stream()
                    .filter(c -> c.getCategoryName().toLowerCase(Locale.ROOT).contains(mappedNeedle)
                            || c.getSlug().contains(mappedNeedle))
                    .findFirst();
        }

        if (exact.isEmpty()) {
            return Collections.emptyList();
        }

        ProductCategory target = exact.get();
        String prefix = target.getTrailIds() + "/";
        List<String> ids = new ArrayList<>();
        for (ProductCategory c : all) {
            if (c.getCategoryId().equals(target.getCategoryId()) || c.getTrailIds().startsWith(prefix)) {
                ids.add(c.getCategoryId());
            }
        }
        return ids;
    }

    public List<BreadcrumbDTO> buildBreadcrumbsForTrail(String trailIds) {
        if (!StringUtils.hasText(trailIds)) {
            return Collections.emptyList();
        }
        List<ProductCategory> all = categoryRepository.findByIsActiveTrueOrderByCategoryLevelAscDisplayOrderAscCategoryNameAsc();
        Map<String, ProductCategory> byId = new HashMap<>();
        for (ProductCategory cat : all) {
            byId.put(cat.getCategoryId(), cat);
        }
        return buildBreadcrumbs(trailIds, byId);
    }

    private Optional<CategoryNodeDTO> findInTree(List<CategoryNodeDTO> nodes, String needle) {
        for (CategoryNodeDTO node : nodes) {
            if (node.getCategoryId().equalsIgnoreCase(needle)
                    || node.getSlug().equalsIgnoreCase(needle)
                    || node.getCategoryName().equalsIgnoreCase(needle)) {
                return Optional.of(node);
            }
            Optional<CategoryNodeDTO> childMatch = findInTree(node.getChildren(), needle);
            if (childMatch.isPresent()) {
                return childMatch;
            }
        }
        return Optional.empty();
    }

    private CategoryNodeDTO toNodeDTO(ProductCategory cat, Map<String, ProductCategory> byId) {
        return CategoryNodeDTO.builder()
                .categoryId(cat.getCategoryId())
                .parentCategoryId(cat.getParentCategoryId())
                .categoryName(cat.getCategoryName())
                .slug(cat.getSlug())
                .description(cat.getDescription())
                .imageUrl(cat.getImageUrl())
                .categoryLevel(cat.getCategoryLevel())
                .displayOrder(cat.getDisplayOrder())
                .trailIds(cat.getTrailIds())
                .trailNames(cat.getTrailNames())
                .directProductCount(cat.getDirectProductCount())
                .productCount(cat.getProductCount())
                .breadcrumbs(buildBreadcrumbs(cat.getTrailIds(), byId))
                .build();
    }

    private List<BreadcrumbDTO> buildBreadcrumbs(String trailIds, Map<String, ProductCategory> byId) {
        if (!StringUtils.hasText(trailIds)) {
            return Collections.emptyList();
        }
        List<BreadcrumbDTO> crumbs = new ArrayList<>();
        for (String id : trailIds.split("/")) {
            ProductCategory cat = byId.get(id);
            if (cat != null) {
                crumbs.add(BreadcrumbDTO.builder()
                        .categoryId(cat.getCategoryId())
                        .categoryName(cat.getCategoryName())
                        .slug(cat.getSlug())
                        .build());
            }
        }
        return crumbs;
    }

    private String mapLegacyCategoryAlias(String needle) {
        if (needle.contains("white coat")) return "lab coats";
        if (needle.contains("scrub")) return "scrub";
        if (needle.contains("chef")) return "restaurant";
        if (needle.contains("top") || needle.contains("shirt")) return "shirts";
        if (needle.contains("pant")) return "pants";
        return needle;
    }
}
