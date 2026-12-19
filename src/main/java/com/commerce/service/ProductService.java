package com.commerce.service;

import com.commerce.domain.entity.InventoryItem;
import com.commerce.domain.entity.Product;
import com.commerce.domain.entity.ProductCategory;
import com.commerce.domain.entity.ProductCategoryMember;
import com.commerce.domain.entity.ProductPrice;
import com.commerce.domain.entity.ProductVariant;
import com.commerce.domain.entity.StorefrontProduct;
import com.commerce.dto.ColorSwatchDTO;
import com.commerce.dto.FacetItemDTO;
import com.commerce.dto.ProductDTO;
import com.commerce.dto.ProductVariantDTO;
import com.commerce.dto.SearchResultDTO;
import com.commerce.repository.InventoryItemRepository;
import com.commerce.repository.ProductCategoryRepository;
import com.commerce.repository.ProductPriceRepository;
import com.commerce.repository.ProductRepository;
import com.commerce.repository.ProductVariantRepository;
import com.commerce.repository.StorefrontProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private static final List<String> SIZE_ORDER = List.of(
            "2XS", "XS", "S", "M", "L", "XL", "2XL", "3XL", "4XL", "5XL", "6XL", "OS", "Standard"
    );

    private final ProductRepository productRepository;
    private final StorefrontProductRepository storefrontProductRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductCategoryRepository productCategoryRepository;
    private final ProductPriceRepository productPriceRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final CategoryService categoryService;
    private final JdbcTemplate jdbcTemplate;

    public SearchResultDTO searchCatalog(String search,
                                       String category,
                                       String brand,
                                       String color,
                                       String size,
                                       Double minPrice,
                                       Double maxPrice,
                                       String sortParam,
                                       int page,
                                       int pageSize) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, pageSize));

        // If curated storefront catalog isn't seeded (e.g., isolated repository tests), fall back to legacy Product table
        if (storefrontProductRepository.count() == 0) {
            return legacyFallbackSearch(category, search, PageRequest.of(safePage, safeSize));
        }

        List<String> subtreeCategoryIds = Collections.emptyList();
        if (StringUtils.hasText(category)) {
            subtreeCategoryIds = categoryService.resolveSubtreeCategoryIds(category);
            if (subtreeCategoryIds.isEmpty()) {
                return SearchResultDTO.builder()
                        .content(Collections.emptyList())
                        .page(safePage)
                        .pageSize(safeSize)
                        .totalElements(0)
                        .totalPages(0)
                        .facets(Collections.emptyMap())
                        .query(search)
                        .selectedCategory(category)
                        .selectedBrand(brand)
                        .selectedColor(color)
                        .selectedSize(size)
                        .sort(sortParam)
                        .minPrice(minPrice)
                        .maxPrice(maxPrice)
                        .build();
            }
        }

        Specification<StorefrontProduct> spec = buildSpec(
                search, subtreeCategoryIds, brand, color, size, minPrice, maxPrice);

        Pageable pageable = PageRequest.of(safePage, safeSize, resolveSort(sortParam));
        Page<StorefrontProduct> resultPage = storefrontProductRepository.findAll(spec, pageable);

        List<StorefrontProduct> pageItems = resultPage.getContent();
        List<String> pageIds = pageItems.stream().map(StorefrontProduct::getProductId).collect(Collectors.toList());

        Map<String, List<ProductVariant>> variantsByParent = pageIds.isEmpty()
                ? Collections.emptyMap()
                : productVariantRepository.findByParentProductIdInAndIsActiveTrue(pageIds).stream()
                .collect(Collectors.groupingBy(ProductVariant::getParentProductId));

        List<ProductDTO> dtoList = pageItems.stream()
                .map(sp -> toStorefrontDTO(sp, variantsByParent.getOrDefault(sp.getProductId(), Collections.emptyList()), false))
                .collect(Collectors.toList());

        Map<String, List<FacetItemDTO>> facets = computeFacets(subtreeCategoryIds, search, brand, color, size, minPrice, maxPrice);

        List<com.commerce.dto.BreadcrumbDTO> breadcrumbs = Collections.emptyList();
        if (StringUtils.hasText(category)) {
            Optional<com.commerce.dto.CategoryNodeDTO> catNode = categoryService.getCategoryByIdOrSlug(category);
            if (catNode.isPresent()) {
                breadcrumbs = catNode.get().getBreadcrumbs();
            }
        }

        return SearchResultDTO.builder()
                .content(dtoList)
                .page(resultPage.getNumber())
                .pageSize(resultPage.getSize())
                .totalElements(resultPage.getTotalElements())
                .totalPages(resultPage.getTotalPages())
                .facets(facets)
                .query(search)
                .selectedCategory(category)
                .selectedBrand(brand)
                .selectedColor(color)
                .selectedSize(size)
                .sort(sortParam)
                .minPrice(minPrice)
                .maxPrice(maxPrice)
                .breadcrumbs(breadcrumbs)
                .build();
    }

    public Page<ProductDTO> getProducts(String categoryId, String search, Pageable pageable) {
        SearchResultDTO res = searchCatalog(search, categoryId, null, null, null, null, null, null,
                pageable.getPageNumber(), pageable.getPageSize());
        return new org.springframework.data.domain.PageImpl<>(res.getContent(), pageable, res.getTotalElements());
    }

    public Optional<ProductDTO> getProductById(String productId) {
        if (!StringUtils.hasText(productId)) {
            return Optional.empty();
        }
        String trimmed = productId.trim();

        Optional<StorefrontProduct> sfOpt = storefrontProductRepository.findById(trimmed);
        if (sfOpt.isEmpty()) {
            // Check if caller requested a variant SKU ID directly
            Optional<ProductVariant> varOpt = productVariantRepository.findById(trimmed);
            if (varOpt.isPresent()) {
                sfOpt = storefrontProductRepository.findById(varOpt.get().getParentProductId());
            }
        }

        if (sfOpt.isPresent()) {
            StorefrontProduct sp = sfOpt.get();
            List<ProductVariant> variants = productVariantRepository
                    .findByParentProductIdAndIsActiveTrueOrderByColorAscSizeAsc(sp.getProductId());
            ProductDTO dto = toStorefrontDTO(sp, variants, true);
            dto.setBreadcrumbs(categoryService.buildBreadcrumbsForTrail(sp.getCategoryTrailIds()));

            // Overlay authoritative price and inventory if updated post-import
            productPriceRepository.findById(sp.getProductId()).ifPresent(pp -> {
                dto.setPrice(pp.getUnitPrice().doubleValue());
                dto.setCurrency(pp.getCurrency());
            });
            inventoryItemRepository.findById(sp.getProductId()).ifPresent(inv -> {
                dto.setStockQty(inv.getAvailableQty());
                dto.setInStock(inv.getAvailableQty() > 0);
            });
            return Optional.of(dto);
        }

        return productRepository.findById(trimmed).map(this::toDTO);
    }

    public Map<String, List<FacetItemDTO>> getCatalogFacetsSummary() {
        return computeFacets(Collections.emptyList(), null, null, null, null, null, null);
    }

    public Map<String, ProductDTO> getProductCardsByIds(Collection<String> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<String> distinctIds = productIds.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
        if (distinctIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<StorefrontProduct> products = storefrontProductRepository.findAllById(distinctIds);
        List<String> foundIds = products.stream().map(StorefrontProduct::getProductId).collect(Collectors.toList());
        Map<String, List<ProductVariant>> variantsByParent = foundIds.isEmpty()
                ? Collections.emptyMap()
                : productVariantRepository.findByParentProductIdInAndIsActiveTrue(foundIds).stream()
                .collect(Collectors.groupingBy(ProductVariant::getParentProductId));
        Map<String, ProductDTO> cardMap = new LinkedHashMap<>();
        for (StorefrontProduct sp : products) {
            cardMap.put(sp.getProductId(), toStorefrontDTO(
                    sp, variantsByParent.getOrDefault(sp.getProductId(), Collections.emptyList()), false));
        }
        return cardMap;
    }

    private Specification<StorefrontProduct> buildSpec(String search,
                                                       List<String> categoryIds,
                                                       String brand,
                                                       String color,
                                                       String size,
                                                       Double minPrice,
                                                       Double maxPrice) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("isActive")));

            if (categoryIds != null && !categoryIds.isEmpty()) {
                Subquery<String> sub = query.subquery(String.class);
                Root<ProductCategoryMember> pcm = sub.from(ProductCategoryMember.class);
                sub.select(pcm.get("productId"))
                        .where(cb.and(
                                cb.equal(pcm.get("productId"), root.get("productId")),
                                pcm.get("productCategoryId").in(categoryIds)
                        ));
                predicates.add(cb.exists(sub));
            }

            if (StringUtils.hasText(brand)) {
                List<String> brands = Arrays.stream(brand.split(","))
                        .map(String::trim)
                        .filter(StringUtils::hasText)
                        .map(s -> s.toLowerCase(Locale.ROOT))
                        .collect(Collectors.toList());
                if (brands.size() == 1) {
                    predicates.add(cb.equal(cb.lower(root.get("brandName")), brands.get(0)));
                } else if (!brands.isEmpty()) {
                    predicates.add(cb.lower(root.get("brandName")).in(brands));
                }
            }

            if (StringUtils.hasText(color)) {
                List<String> colors = Arrays.stream(color.split(","))
                        .map(String::trim)
                        .filter(StringUtils::hasText)
                        .map(s -> s.toLowerCase(Locale.ROOT))
                        .collect(Collectors.toList());
                Subquery<String> sub = query.subquery(String.class);
                Root<ProductVariant> pv = sub.from(ProductVariant.class);
                sub.select(pv.get("parentProductId"))
                        .where(cb.and(
                                cb.equal(pv.get("parentProductId"), root.get("productId")),
                                cb.isTrue(pv.get("isActive")),
                                cb.or(
                                        cb.lower(pv.get("colorFamily")).in(colors),
                                        cb.lower(pv.get("color")).in(colors)
                                )
                        ));
                predicates.add(cb.exists(sub));
            }

            if (StringUtils.hasText(size)) {
                List<String> sizes = Arrays.stream(size.split(","))
                        .map(String::trim)
                        .filter(StringUtils::hasText)
                        .map(s -> s.toLowerCase(Locale.ROOT))
                        .collect(Collectors.toList());
                Subquery<String> sub = query.subquery(String.class);
                Root<ProductVariant> pv = sub.from(ProductVariant.class);
                sub.select(pv.get("parentProductId"))
                        .where(cb.and(
                                cb.equal(pv.get("parentProductId"), root.get("productId")),
                                cb.isTrue(pv.get("isActive")),
                                cb.lower(pv.get("size")).in(sizes)
                        ));
                predicates.add(cb.exists(sub));
            }

            if (minPrice != null && minPrice > 0) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("basePrice"), BigDecimal.valueOf(minPrice)));
            }
            if (maxPrice != null && maxPrice > 0) {
                predicates.add(cb.lessThanOrEqualTo(root.get("basePrice"), BigDecimal.valueOf(maxPrice)));
            }

            if (StringUtils.hasText(search)) {
                String[] tokens = search.trim().toLowerCase(Locale.ROOT).split("\\s+");
                for (String token : tokens) {
                    String pattern = "%" + token + "%";
                    predicates.add(cb.or(
                            cb.like(cb.lower(root.get("productName")), pattern),
                            cb.like(cb.lower(root.get("brandName")), pattern),
                            cb.like(cb.lower(root.get("skuCode")), pattern),
                            cb.like(cb.lower(root.get("categoryTrailNames")), pattern),
                            cb.like(cb.lower(root.get("description")), pattern)
                    ));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Sort resolveSort(String sortParam) {
        if (!StringUtils.hasText(sortParam)) {
            return Sort.by(Sort.Order.desc("featuredRank"), Sort.Order.asc("productId"));
        }
        switch (sortParam.trim().toLowerCase(Locale.ROOT)) {
            case "price_asc":
                return Sort.by(Sort.Order.asc("basePrice"), Sort.Order.asc("productId"));
            case "price_desc":
                return Sort.by(Sort.Order.desc("basePrice"), Sort.Order.asc("productId"));
            case "name_asc":
                return Sort.by(Sort.Order.asc("productName"), Sort.Order.asc("productId"));
            case "name_desc":
                return Sort.by(Sort.Order.desc("productName"), Sort.Order.asc("productId"));
            case "newest":
                return Sort.by(Sort.Order.desc("createdStamp"), Sort.Order.desc("productId"));
            default:
                return Sort.by(Sort.Order.desc("featuredRank"), Sort.Order.asc("productId"));
        }
    }

    private Map<String, List<FacetItemDTO>> computeFacets(List<String> categoryIds,
                                                          String search,
                                                          String brand,
                                                          String color,
                                                          String size,
                                                          Double minPrice,
                                                          Double maxPrice) {
        Map<String, List<FacetItemDTO>> facets = new LinkedHashMap<>();

        // Category facets (Level 1 + Level 2 or children of selected category)
        List<ProductCategory> allCats = productCategoryRepository
                .findByIsActiveTrueOrderByCategoryLevelAscDisplayOrderAscCategoryNameAsc();
        List<FacetItemDTO> catFacets = new ArrayList<>();
        for (ProductCategory cat : allCats) {
            if (cat.getProductCount() > 0 && cat.getCategoryLevel() <= 2) {
                catFacets.add(new FacetItemDTO(cat.getCategoryName(), cat.getProductCount()));
            }
        }
        facets.put("categories", catFacets);

        // Build filtered WHERE clause for brand, color, size facets
        StringBuilder where = new StringBuilder(" WHERE sp.is_active = TRUE ");
        List<Object> params = new ArrayList<>();

        if (categoryIds != null && !categoryIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(categoryIds.size(), "?"));
            where.append(" AND EXISTS (SELECT 1 FROM catalog_schema.product_category_member pcm "
                    + "WHERE pcm.product_id = sp.product_id AND pcm.product_category_id IN (" + placeholders + ")) ");
            params.addAll(categoryIds);
        }
        if (StringUtils.hasText(search)) {
            for (String token : search.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
                where.append(" AND (LOWER(sp.product_name) LIKE ? OR LOWER(sp.brand_name) LIKE ? OR LOWER(sp.sku_code) LIKE ?) ");
                String pat = "%" + token + "%";
                params.add(pat);
                params.add(pat);
                params.add(pat);
            }
        }
        if (minPrice != null && minPrice > 0) {
            where.append(" AND sp.base_price >= ? ");
            params.add(BigDecimal.valueOf(minPrice));
        }
        if (maxPrice != null && maxPrice > 0) {
            where.append(" AND sp.base_price <= ? ");
            params.add(BigDecimal.valueOf(maxPrice));
        }

        // Brand facets
        String brandSql = "SELECT sp.brand_name, COUNT(*) AS cnt FROM catalog_schema.storefront_product sp "
                + where + " GROUP BY sp.brand_name ORDER BY cnt DESC, sp.brand_name ASC LIMIT 20";
        List<FacetItemDTO> brandFacets = jdbcTemplate.query(brandSql, params.toArray(),
                (rs, rowNum) -> new FacetItemDTO(rs.getString(1), rs.getLong(2)));
        facets.put("brands", brandFacets);

        // Color family facets
        String colorSql = "SELECT pv.color_family, COUNT(DISTINCT pv.parent_product_id) AS cnt "
                + "FROM catalog_schema.product_variant pv "
                + "JOIN catalog_schema.storefront_product sp ON sp.product_id = pv.parent_product_id "
                + where + " AND pv.is_active = TRUE AND pv.color_family IS NOT NULL "
                + "GROUP BY pv.color_family ORDER BY cnt DESC, pv.color_family ASC LIMIT 16";
        List<FacetItemDTO> colorFacets = jdbcTemplate.query(colorSql, params.toArray(),
                (rs, rowNum) -> new FacetItemDTO(rs.getString(1), rs.getLong(2)));
        facets.put("colors", colorFacets);

        // Size facets
        String sizeSql = "SELECT pv.size, COUNT(DISTINCT pv.parent_product_id) AS cnt "
                + "FROM catalog_schema.product_variant pv "
                + "JOIN catalog_schema.storefront_product sp ON sp.product_id = pv.parent_product_id "
                + where + " AND pv.is_active = TRUE AND pv.size IS NOT NULL "
                + "GROUP BY pv.size ORDER BY cnt DESC LIMIT 20";
        List<FacetItemDTO> sizeFacets = jdbcTemplate.query(sizeSql, params.toArray(),
                (rs, rowNum) -> new FacetItemDTO(rs.getString(1), rs.getLong(2)));
        facets.put("sizes", sizeFacets);

        return facets;
    }

    private ProductDTO toStorefrontDTO(StorefrontProduct sp, List<ProductVariant> variants, boolean includeAllVariants) {
        List<ColorSwatchDTO> swatches = new ArrayList<>();
        Set<String> seenColors = new LinkedHashSet<>();
        Set<String> seenSizes = new LinkedHashSet<>();

        for (ProductVariant pv : variants) {
            if (StringUtils.hasText(pv.getColor())) {
                String cKey = pv.getColor().trim().toUpperCase(Locale.ROOT);
                if (seenColors.add(cKey)) {
                    swatches.add(ColorSwatchDTO.builder()
                            .color(pv.getColor())
                            .colorFamily(pv.getColorFamily())
                            .colorCodeId(pv.getColorCodeId())
                            .swatchUrl(pv.getSwatchUrl())
                            .imageUrl(pv.getMediumImageUrl() != null ? pv.getMediumImageUrl() : pv.getSmallImageUrl())
                            .productId(pv.getVariantProductId())
                            .build());
                }
            }
            if (StringUtils.hasText(pv.getSize())) {
                seenSizes.add(pv.getSize().trim());
            }
        }

        List<String> sortedSizes = new ArrayList<>(seenSizes);
        sortedSizes.sort((a, b) -> {
            int ia = SIZE_ORDER.indexOf(a);
            int ib = SIZE_ORDER.indexOf(b);
            if (ia != -1 && ib != -1) return Integer.compare(ia, ib);
            if (ia != -1) return -1;
            if (ib != -1) return 1;
            return a.compareToIgnoreCase(b);
        });

        List<ProductVariantDTO> variantDTOs = null;
        if (includeAllVariants) {
            variantDTOs = variants.stream().map(pv -> ProductVariantDTO.builder()
                    .productId(pv.getVariantProductId())
                    .color(pv.getColor())
                    .colorFamily(pv.getColorFamily())
                    .colorCodeId(pv.getColorCodeId())
                    .swatchUrl(pv.getSwatchUrl())
                    .size(pv.getSize())
                    .sizeWidth(pv.getSizeWidth())
                    .skuCode(pv.getSkuCode())
                    .imageUrl(pv.getMediumImageUrl() != null ? pv.getMediumImageUrl() : pv.getSmallImageUrl())
                    .smallImageUrl(pv.getSmallImageUrl())
                    .price(pv.getUnitPrice().doubleValue())
                    .currency(pv.getCurrency())
                    .stockQty(pv.getStockQty())
                    .build()).collect(Collectors.toList());
        }

        String primaryCategoryName = sp.getCategoryTrailNames();
        if (StringUtils.hasText(primaryCategoryName) && primaryCategoryName.contains(" > ")) {
            String[] parts = primaryCategoryName.split(" > ");
            primaryCategoryName = parts[parts.length - 1];
        }

        return ProductDTO.builder()
                .productId(sp.getProductId())
                .parentProductId(sp.getProductId())
                .productTypeId("FINISHED_GOOD")
                .primaryProductCategoryId(sp.getPrimaryCategoryId())
                .internalName(sp.getSkuCode())
                .brandName(sp.getBrandName())
                .productName(sp.getProductName())
                .description(sp.getDescription())
                .longDescription(sp.getLongDescription())
                .smallImageUrl(sp.getThumbnailImageUrl() != null ? sp.getThumbnailImageUrl() : sp.getPrimaryImageUrl())
                .mediumImageUrl(sp.getPrimaryImageUrl())
                .largeImageUrl(sp.getPrimaryImageUrl())
                .isVirtual("Y")
                .isVariant("N")
                .price(sp.getBasePrice().doubleValue())
                .minPrice(sp.getMinPrice().doubleValue())
                .maxPrice(sp.getMaxPrice().doubleValue())
                .currency(sp.getCurrency())
                .stockQty(sp.getTotalStock())
                .inStock(sp.getTotalStock() > 0)
                .category(primaryCategoryName)
                .productType(sp.getCategoryTrailNames())
                .categoryTrailIds(sp.getCategoryTrailIds())
                .categoryTrailNames(sp.getCategoryTrailNames())
                .colorSwatches(swatches)
                .availableSizes(sortedSizes)
                .variants(variantDTOs)
                .build();
    }

    private SearchResultDTO legacyFallbackSearch(String categoryId, String search, Pageable pageable) {
        Page<Product> products;
        if (StringUtils.hasText(categoryId)) {
            products = productRepository.findByPrimaryProductCategoryId(categoryId, pageable);
        } else if (StringUtils.hasText(search)) {
            products = productRepository.findByProductNameContainingIgnoreCaseOrInternalNameContainingIgnoreCase(
                    search, search, pageable);
        } else {
            products = productRepository.findAll(pageable);
        }
        Page<ProductDTO> dtoPage = products.map(this::toDTO);
        return SearchResultDTO.builder()
                .content(dtoPage.getContent())
                .page(dtoPage.getNumber())
                .pageSize(dtoPage.getSize())
                .totalElements(dtoPage.getTotalElements())
                .totalPages(dtoPage.getTotalPages())
                .query(search)
                .selectedCategory(categoryId)
                .build();
    }

    public ProductDTO toDTO(Product entity) {
        if (entity == null) return null;
        return ProductDTO.builder()
                .productId(entity.getProductId())
                .productTypeId(entity.getProductTypeId())
                .primaryProductCategoryId(entity.getPrimaryProductCategoryId())
                .internalName(entity.getInternalName())
                .brandName(entity.getBrandName())
                .productName(entity.getProductName())
                .description(entity.getDescription())
                .longDescription(entity.getLongDescription())
                .smallImageUrl(entity.getSmallImageUrl())
                .mediumImageUrl(entity.getMediumImageUrl())
                .largeImageUrl(entity.getLargeImageUrl())
                .isVirtual(entity.getIsVirtual())
                .isVariant(entity.getIsVariant())
                .currency("INR")
                .build();
    }
}
