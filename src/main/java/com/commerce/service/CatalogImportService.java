package com.commerce.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogImportService {

    private static final int BATCH_SIZE = 1000;

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;
    private final ObjectMapper objectMapper;

    @Data
    @Builder
    public static class ImportSummary {
        private boolean skipped;
        private int categoriesImported;
        private int productsImported;
        private int variantsImported;
        private int categoryMembershipsImported;
        private int pricesImported;
        private int inventoryRowsImported;
        private long durationMs;
    }

    @Transactional
    public ImportSummary importIfNeeded(String configuredSeedPath, boolean forceReimport) {
        long start = System.currentTimeMillis();
        Integer existingProducts = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM catalog_schema.storefront_product", Integer.class);
        Integer existingCategories = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM catalog_schema.product_category", Integer.class);

        if (!forceReimport && existingProducts != null && existingProducts > 0
                && existingCategories != null && existingCategories > 0) {
            log.info("Curated catalog already present ({} products, {} categories). Skipping import.",
                    existingProducts, existingCategories);
            return ImportSummary.builder()
                    .skipped(true)
                    .categoriesImported(existingCategories)
                    .productsImported(existingProducts)
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        }

        Path resolved = resolveSeedFile(configuredSeedPath);
        if (resolved != null) {
            log.info("Starting repeatable catalog import from file: {}", resolved.toAbsolutePath());
            try (InputStream raw = Files.newInputStream(resolved)) {
                return importFromStream(raw, resolved.toString().endsWith(".gz"), start);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to import catalog seed from " + resolved, e);
            }
        }

        ClassPathResource cp = new ClassPathResource("catalog_seed_5000.json.gz");
        if (cp.exists()) {
            log.info("Starting repeatable catalog import from classpath resource catalog_seed_5000.json.gz");
            try (InputStream raw = cp.getInputStream()) {
                return importFromStream(raw, true, start);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to import catalog seed from classpath", e);
            }
        }

        log.warn("Catalog seed file not found at '{}' or classpath; skipping automatic catalog import.", configuredSeedPath);
        return ImportSummary.builder()
                .skipped(true)
                .durationMs(System.currentTimeMillis() - start)
                .build();
    }

    @Transactional
    public ImportSummary importFromStream(InputStream rawStream, boolean gzipped) {
        return importFromStream(rawStream, gzipped, System.currentTimeMillis());
    }

    private ImportSummary importFromStream(InputStream rawStream, boolean gzipped, long startMs) {
        try (InputStream buffered = new BufferedInputStream(rawStream);
             InputStream decoded = gzipped ? new GZIPInputStream(buffered) : buffered) {

            JsonNode root = objectMapper.readTree(decoded);
            JsonNode categoriesNode = root.path("categories");
            JsonNode productsNode = root.path("products");

            boolean postgres = detectPostgres();
            log.info("Importing catalog (db={}): {} categories, {} products...",
                    postgres ? "PostgreSQL" : "H2/ANSI", categoriesNode.size(), productsNode.size());

            List<JsonNode> categories = new ArrayList<>();
            categoriesNode.forEach(categories::add);
            categories.sort(Comparator.comparingInt(c -> c.path("level").asInt(1)));

            upsertCategories(categories, postgres);

            List<JsonNode> products = new ArrayList<>();
            productsNode.forEach(products::add);

            if (!postgres) {
                ensureH2FkProductsIfNeeded(products, false);
            }
            upsertStorefrontProducts(products, postgres);
            int memberships = upsertCategoryMemberships(products, postgres);
            int variants = upsertVariants(products, postgres);
            int prices = upsertPrices(products, postgres);
            int inventory = upsertInventory(products, postgres);

            recomputeCategoryCounts(postgres);
            validateIntegrity();

            long elapsed = System.currentTimeMillis() - startMs;
            log.info("Catalog import completed in {} ms: {} categories, {} products, {} variants, {} memberships",
                    elapsed, categories.size(), products.size(), variants, memberships);

            return ImportSummary.builder()
                    .skipped(false)
                    .categoriesImported(categories.size())
                    .productsImported(products.size())
                    .variantsImported(variants)
                    .categoryMembershipsImported(memberships)
                    .pricesImported(prices)
                    .inventoryRowsImported(inventory)
                    .durationMs(elapsed)
                    .build();
        } catch (Exception e) {
            throw new IllegalStateException("Catalog seed import failed", e);
        }
    }

    private void upsertCategories(List<JsonNode> categories, boolean postgres) {
        String sql = postgres
                ? "INSERT INTO catalog_schema.product_category "
                + "(category_id, parent_category_id, category_name, slug, description, image_url, category_level, "
                + "display_order, trail_ids, trail_names, direct_product_count, product_count, is_active, created_stamp, last_updated_stamp) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
                + "ON CONFLICT (category_id) DO UPDATE SET "
                + "parent_category_id = EXCLUDED.parent_category_id, "
                + "category_name = EXCLUDED.category_name, "
                + "slug = EXCLUDED.slug, "
                + "description = EXCLUDED.description, "
                + "image_url = EXCLUDED.image_url, "
                + "category_level = EXCLUDED.category_level, "
                + "display_order = EXCLUDED.display_order, "
                + "trail_ids = EXCLUDED.trail_ids, "
                + "trail_names = EXCLUDED.trail_names, "
                + "direct_product_count = EXCLUDED.direct_product_count, "
                + "product_count = EXCLUDED.product_count, "
                + "last_updated_stamp = CURRENT_TIMESTAMP"
                : "MERGE INTO catalog_schema.product_category "
                + "(category_id, parent_category_id, category_name, slug, description, image_url, category_level, "
                + "display_order, trail_ids, trail_names, direct_product_count, product_count, is_active, created_stamp, last_updated_stamp) "
                + "KEY (category_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)";

        jdbcTemplate.batchUpdate(sql, categories, BATCH_SIZE, (ps, c) -> {
            ps.setString(1, c.path("categoryId").asText());
            String parent = textOrNull(c, "parentCategoryId");
            ps.setString(2, parent);
            ps.setString(3, truncate(c.path("categoryName").asText(), 160));
            ps.setString(4, truncate(c.path("slug").asText(), 180));
            ps.setString(5, textOrNull(c, "description"));
            ps.setString(6, textOrNull(c, "imageUrl"));
            ps.setInt(7, c.path("level").asInt(1));
            ps.setInt(8, c.path("displayOrder").asInt(0));
            ps.setString(9, truncate(c.path("trailIds").asText(), 500));
            ps.setString(10, truncate(c.path("trailNames").asText(), 1000));
            ps.setInt(11, c.path("directProductCount").asInt(0));
            ps.setInt(12, c.path("productCount").asInt(0));
        });
    }

    private void ensureH2FkProductsIfNeeded(List<JsonNode> products, boolean postgres) {
        // Satisfy V2 inline FK on H2 in-memory test databases only; PostgreSQL uses standalone catalog tables.
        List<String[]> rows = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        for (JsonNode p : products) {
            String pid = p.path("productId").asText();
            if (seen.add(pid)) {
                rows.add(new String[]{
                        pid,
                        p.path("primaryCategoryId").asText(),
                        truncate(p.path("skuCode").asText(), 255),
                        truncate(p.path("brandId").asText(""), 100),
                        truncate(p.path("productName").asText(), 255),
                        truncate(p.path("description").asText(""), 255),
                        p.path("longDescription").asText(""),
                        truncate(p.path("thumbnailImageUrl").asText(""), 2000),
                        truncate(p.path("primaryImageUrl").asText(""), 2000),
                        "Y",
                        "N"
                });
            }
            for (JsonNode v : p.path("variants")) {
                String vpid = v.path("variantProductId").asText();
                if (seen.add(vpid)) {
                    rows.add(new String[]{
                            vpid,
                            p.path("primaryCategoryId").asText(),
                            truncate(v.path("skuCode").asText(), 255),
                            truncate(p.path("brandId").asText(""), 100),
                            truncate(v.path("variantName").asText(), 255),
                            truncate(p.path("description").asText(""), 255),
                            null,
                            truncate(v.path("smallImageUrl").asText(""), 2000),
                            truncate(v.path("mediumImageUrl").asText(""), 2000),
                            "N",
                            "Y"
                    });
                }
            }
        }

        String sql = postgres
                ? "INSERT INTO catalog_schema.product "
                + "(product_id, product_type_id, primary_product_category_id, internal_name, brand_name, "
                + "product_name, description, long_description, small_image_url, medium_image_url, large_image_url, "
                + "is_virtual, is_variant, created_stamp, last_updated_stamp) "
                + "VALUES (?, 'FINISHED_GOOD', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
                + "ON CONFLICT (product_id) DO NOTHING"
                : "MERGE INTO catalog_schema.product "
                + "(product_id, product_type_id, primary_product_category_id, internal_name, brand_name, "
                + "product_name, description, long_description, small_image_url, medium_image_url, large_image_url, "
                + "is_virtual, is_variant, created_stamp, last_updated_stamp) "
                + "KEY (product_id) VALUES (?, 'FINISHED_GOOD', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)";

        jdbcTemplate.batchUpdate(sql, rows, BATCH_SIZE, (ps, r) -> {
            ps.setString(1, r[0]);
            ps.setString(2, r[1]);
            ps.setString(3, r[2]);
            ps.setString(4, r[3]);
            ps.setString(5, r[4]);
            ps.setString(6, r[5]);
            ps.setString(7, r[6]);
            ps.setString(8, r[7]);
            ps.setString(9, r[8]);
            ps.setString(10, r[8]);
            ps.setString(11, r[9]);
            ps.setString(12, r[10]);
        });
    }

    private void upsertStorefrontProducts(List<JsonNode> products, boolean postgres) {
        // Load category trails lookup from DB
        var categoryTrails = jdbcTemplate.query(
                "SELECT category_id, trail_ids, trail_names FROM catalog_schema.product_category",
                (rs, rowNum) -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3)});
        java.util.Map<String, String[]> trailMap = new java.util.HashMap<>();
        for (String[] row : categoryTrails) {
            trailMap.put(row[0], row);
        }

        String sql = postgres
                ? "INSERT INTO catalog_schema.storefront_product "
                + "(product_id, sku_code, product_name, brand_id, brand_name, primary_category_id, "
                + "category_trail_ids, category_trail_names, description, long_description, primary_image_url, "
                + "thumbnail_image_url, base_price, min_price, max_price, currency, price_source, "
                + "variant_count, total_stock, featured_rank, is_active, created_stamp, last_updated_stamp) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
                + "ON CONFLICT (product_id) DO UPDATE SET "
                + "sku_code = EXCLUDED.sku_code, product_name = EXCLUDED.product_name, "
                + "brand_id = EXCLUDED.brand_id, brand_name = EXCLUDED.brand_name, "
                + "primary_category_id = EXCLUDED.primary_category_id, "
                + "category_trail_ids = EXCLUDED.category_trail_ids, "
                + "category_trail_names = EXCLUDED.category_trail_names, "
                + "description = EXCLUDED.description, long_description = EXCLUDED.long_description, "
                + "primary_image_url = EXCLUDED.primary_image_url, thumbnail_image_url = EXCLUDED.thumbnail_image_url, "
                + "base_price = EXCLUDED.base_price, min_price = EXCLUDED.min_price, max_price = EXCLUDED.max_price, "
                + "currency = EXCLUDED.currency, price_source = EXCLUDED.price_source, "
                + "variant_count = EXCLUDED.variant_count, total_stock = EXCLUDED.total_stock, "
                + "featured_rank = EXCLUDED.featured_rank, is_active = TRUE, last_updated_stamp = CURRENT_TIMESTAMP"
                : "MERGE INTO catalog_schema.storefront_product "
                + "(product_id, sku_code, product_name, brand_id, brand_name, primary_category_id, "
                + "category_trail_ids, category_trail_names, description, long_description, primary_image_url, "
                + "thumbnail_image_url, base_price, min_price, max_price, currency, price_source, "
                + "variant_count, total_stock, featured_rank, is_active, created_stamp, last_updated_stamp) "
                + "KEY (product_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)";

        jdbcTemplate.batchUpdate(sql, products, BATCH_SIZE, (ps, p) -> {
            String catId = p.path("primaryCategoryId").asText();
            String[] trail = trailMap.getOrDefault(catId, new String[]{catId, catId, catId});
            ps.setString(1, p.path("productId").asText());
            ps.setString(2, truncate(p.path("skuCode").asText(), 100));
            ps.setString(3, truncate(p.path("productName").asText(), 300));
            ps.setString(4, truncate(p.path("brandId").asText(""), 60));
            ps.setString(5, truncate(p.path("brandName").asText(), 160));
            ps.setString(6, catId);
            ps.setString(7, truncate(trail[1], 500));
            ps.setString(8, truncate(trail[2], 1000));
            ps.setString(9, p.path("description").asText(""));
            ps.setString(10, p.path("longDescription").asText(""));
            ps.setString(11, truncate(p.path("primaryImageUrl").asText(), 1000));
            ps.setString(12, truncate(p.path("thumbnailImageUrl").asText(), 1000));
            ps.setBigDecimal(13, BigDecimal.valueOf(p.path("basePrice").asDouble()));
            ps.setBigDecimal(14, BigDecimal.valueOf(p.path("minPrice").asDouble()));
            ps.setBigDecimal(15, BigDecimal.valueOf(p.path("maxPrice").asDouble()));
            ps.setString(16, p.path("currency").asText("INR"));
            ps.setString(17, p.path("priceSource").asText("OFBIZ_SOLR_USD_CONVERTED"));
            ps.setInt(18, p.path("variants").size());
            ps.setInt(19, p.path("totalStock").asInt(0));
            ps.setInt(20, p.path("featuredRank").asInt(0));
        });
    }

    private int upsertCategoryMemberships(List<JsonNode> products, boolean postgres) {
        List<Object[]> rows = new ArrayList<>();
        for (JsonNode p : products) {
            String pid = p.path("productId").asText();
            String primaryCat = p.path("primaryCategoryId").asText();
            int order = 0;
            for (JsonNode cidNode : p.path("categoryIds")) {
                String cid = cidNode.asText();
                rows.add(new Object[]{pid, cid, cid.equals(primaryCat), order++});
            }
        }

        String sql = postgres
                ? "INSERT INTO catalog_schema.product_category_member (product_id, product_category_id, is_primary, display_order) "
                + "VALUES (?, ?, ?, ?) ON CONFLICT (product_id, product_category_id) DO UPDATE SET "
                + "is_primary = EXCLUDED.is_primary, display_order = EXCLUDED.display_order"
                : "MERGE INTO catalog_schema.product_category_member (product_id, product_category_id, is_primary, display_order) "
                + "KEY (product_id, product_category_id) VALUES (?, ?, ?, ?)";

        jdbcTemplate.batchUpdate(sql, rows, BATCH_SIZE, (ps, r) -> {
            ps.setString(1, (String) r[0]);
            ps.setString(2, (String) r[1]);
            ps.setBoolean(3, (Boolean) r[2]);
            ps.setInt(4, (Integer) r[3]);
        });
        return rows.size();
    }

    private int upsertVariants(List<JsonNode> products, boolean postgres) {
        List<Object[]> rows = new ArrayList<>();
        for (JsonNode p : products) {
            String parentId = p.path("productId").asText();
            for (JsonNode v : p.path("variants")) {
                rows.add(new Object[]{
                        v.path("variantProductId").asText(),
                        parentId,
                        truncate(v.path("skuCode").asText(), 160),
                        truncate(v.path("variantName").asText(), 300),
                        truncate(textOrNull(v, "color"), 100),
                        truncate(textOrNull(v, "colorFamily"), 80),
                        truncate(textOrNull(v, "colorCodeId"), 40),
                        truncate(textOrNull(v, "swatchUrl"), 1000),
                        truncate(textOrNull(v, "size"), 60),
                        truncate(textOrNull(v, "sizeWidth"), 40),
                        truncate(textOrNull(v, "smallImageUrl"), 1000),
                        truncate(textOrNull(v, "mediumImageUrl"), 1000),
                        BigDecimal.valueOf(v.path("unitPrice").asDouble()),
                        v.path("currency").asText("INR"),
                        v.path("stockQty").asInt(10)
                });
            }
        }

        String sql = postgres
                ? "INSERT INTO catalog_schema.product_variant "
                + "(variant_product_id, parent_product_id, sku_code, variant_name, color, color_family, color_code_id, "
                + "swatch_url, size, size_width, small_image_url, medium_image_url, unit_price, currency, stock_qty, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE) "
                + "ON CONFLICT (variant_product_id) DO UPDATE SET "
                + "parent_product_id = EXCLUDED.parent_product_id, sku_code = EXCLUDED.sku_code, "
                + "variant_name = EXCLUDED.variant_name, color = EXCLUDED.color, color_family = EXCLUDED.color_family, "
                + "color_code_id = EXCLUDED.color_code_id, swatch_url = EXCLUDED.swatch_url, size = EXCLUDED.size, "
                + "size_width = EXCLUDED.size_width, small_image_url = EXCLUDED.small_image_url, "
                + "medium_image_url = EXCLUDED.medium_image_url, unit_price = EXCLUDED.unit_price, "
                + "currency = EXCLUDED.currency, stock_qty = EXCLUDED.stock_qty, is_active = TRUE"
                : "MERGE INTO catalog_schema.product_variant "
                + "(variant_product_id, parent_product_id, sku_code, variant_name, color, color_family, color_code_id, "
                + "swatch_url, size, size_width, small_image_url, medium_image_url, unit_price, currency, stock_qty, is_active) "
                + "KEY (variant_product_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE)";

        jdbcTemplate.batchUpdate(sql, rows, BATCH_SIZE, (ps, r) -> {
            ps.setString(1, (String) r[0]);
            ps.setString(2, (String) r[1]);
            ps.setString(3, (String) r[2]);
            ps.setString(4, (String) r[3]);
            ps.setString(5, (String) r[4]);
            ps.setString(6, (String) r[5]);
            ps.setString(7, (String) r[6]);
            ps.setString(8, (String) r[7]);
            ps.setString(9, (String) r[8]);
            ps.setString(10, (String) r[9]);
            ps.setString(11, (String) r[10]);
            ps.setString(12, (String) r[11]);
            ps.setBigDecimal(13, (BigDecimal) r[12]);
            ps.setString(14, (String) r[13]);
            ps.setInt(15, (Integer) r[14]);
        });
        return rows.size();
    }

    private int upsertPrices(List<JsonNode> products, boolean postgres) {
        List<Object[]> rows = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (JsonNode p : products) {
            String pid = p.path("productId").asText();
            String source = p.path("priceSource").asText("OFBIZ_SOLR_USD_CONVERTED");
            BigDecimal base = BigDecimal.valueOf(p.path("basePrice").asDouble());
            if (seen.add(pid)) {
                rows.add(new Object[]{pid, "INR", base, base, source});
            }
            for (JsonNode v : p.path("variants")) {
                String vpid = v.path("variantProductId").asText();
                if (seen.add(vpid)) {
                    BigDecimal up = BigDecimal.valueOf(v.path("unitPrice").asDouble());
                    rows.add(new Object[]{vpid, "INR", up, up, source});
                }
            }
        }

        String sql = postgres
                ? "INSERT INTO main_schema.product_price (product_id, currency, list_price, unit_price, price_source, created_stamp, last_updated_stamp) "
                + "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
                + "ON CONFLICT (product_id) DO UPDATE SET currency = EXCLUDED.currency, list_price = EXCLUDED.list_price, "
                + "unit_price = EXCLUDED.unit_price, price_source = EXCLUDED.price_source, last_updated_stamp = CURRENT_TIMESTAMP"
                : "MERGE INTO main_schema.product_price (product_id, currency, list_price, unit_price, price_source, created_stamp, last_updated_stamp) "
                + "KEY (product_id) VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)";

        jdbcTemplate.batchUpdate(sql, rows, BATCH_SIZE, (ps, r) -> {
            ps.setString(1, (String) r[0]);
            ps.setString(2, (String) r[1]);
            ps.setBigDecimal(3, (BigDecimal) r[2]);
            ps.setBigDecimal(4, (BigDecimal) r[3]);
            ps.setString(5, (String) r[4]);
        });
        return rows.size();
    }

    private int upsertInventory(List<JsonNode> products, boolean postgres) {
        List<Object[]> rows = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (JsonNode p : products) {
            String pid = p.path("productId").asText();
            if (seen.add(pid)) {
                rows.add(new Object[]{pid, p.path("totalStock").asInt(25)});
            }
            for (JsonNode v : p.path("variants")) {
                String vpid = v.path("variantProductId").asText();
                if (seen.add(vpid)) {
                    rows.add(new Object[]{vpid, v.path("stockQty").asInt(15)});
                }
            }
        }

        String sql = postgres
                ? "INSERT INTO main_schema.inventory_items (product_id, available_qty, reserved_qty, version, last_updated_stamp) "
                + "VALUES (?, ?, 0, 0, CURRENT_TIMESTAMP) "
                + "ON CONFLICT (product_id) DO UPDATE SET available_qty = EXCLUDED.available_qty, last_updated_stamp = CURRENT_TIMESTAMP"
                : "MERGE INTO main_schema.inventory_items (product_id, available_qty, reserved_qty, version, last_updated_stamp) "
                + "KEY (product_id) VALUES (?, ?, 0, 0, CURRENT_TIMESTAMP)";

        jdbcTemplate.batchUpdate(sql, rows, BATCH_SIZE, (ps, r) -> {
            ps.setString(1, (String) r[0]);
            ps.setInt(2, (Integer) r[1]);
        });
        return rows.size();
    }

    private void recomputeCategoryCounts(boolean postgres) {
        jdbcTemplate.update(
                "UPDATE catalog_schema.product_category c SET direct_product_count = ("
                        + "SELECT COUNT(DISTINCT pcm.product_id) FROM catalog_schema.product_category_member pcm "
                        + "JOIN catalog_schema.storefront_product sp ON sp.product_id = pcm.product_id "
                        + "WHERE pcm.product_category_id = c.category_id AND sp.is_active = TRUE)");

        // Roll up descendant membership counts cleanly via trail_ids
        jdbcTemplate.update(
                "UPDATE catalog_schema.product_category c SET product_count = ("
                        + "SELECT COUNT(DISTINCT pcm.product_id) FROM catalog_schema.product_category_member pcm "
                        + "JOIN catalog_schema.product_category child ON child.category_id = pcm.product_category_id "
                        + "JOIN catalog_schema.storefront_product sp ON sp.product_id = pcm.product_id "
                        + "WHERE sp.is_active = TRUE AND ("
                        + "child.category_id = c.category_id "
                        + "OR child.trail_ids LIKE CONCAT(c.trail_ids, '/%')))");
    }

    private void validateIntegrity() {
        Integer orphanMembers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM catalog_schema.storefront_product sp "
                        + "WHERE NOT EXISTS (SELECT 1 FROM catalog_schema.product_category_member pcm WHERE pcm.product_id = sp.product_id)",
                Integer.class);
        if (orphanMembers != null && orphanMembers > 0) {
            throw new IllegalStateException("Integrity error: " + orphanMembers + " storefront products lack category membership");
        }
        Integer noVariantProducts = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM catalog_schema.storefront_product sp "
                        + "WHERE NOT EXISTS (SELECT 1 FROM catalog_schema.product_variant pv WHERE pv.parent_product_id = sp.product_id)",
                Integer.class);
        if (noVariantProducts != null && noVariantProducts > 0) {
            throw new IllegalStateException("Integrity error: " + noVariantProducts + " storefront products lack variants");
        }
    }

    private boolean detectPostgres() {
        try (Connection conn = dataSource.getConnection()) {
            String name = conn.getMetaData().getDatabaseProductName();
            return name != null && name.toLowerCase().contains("postgres");
        } catch (SQLException e) {
            return false;
        }
    }

    private Path resolveSeedFile(String configuredSeedPath) {
        List<Path> candidates = new ArrayList<>();
        if (configuredSeedPath != null && !configuredSeedPath.isBlank()) {
            candidates.add(Paths.get(configuredSeedPath));
        }
        candidates.add(Paths.get("../database/catalog_seed/catalog_seed_5000.json.gz"));
        candidates.add(Paths.get("database/catalog_seed/catalog_seed_5000.json.gz"));
        candidates.add(Paths.get("/app/database/catalog_seed/catalog_seed_5000.json.gz"));
        for (Path p : candidates) {
            if (Files.isRegularFile(p)) {
                return p;
            }
        }
        return null;
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) {
            return null;
        }
        String val = child.asText();
        return (val == null || val.isBlank()) ? null : val;
    }

    private static String truncate(String val, int max) {
        if (val == null) return null;
        return val.length() <= max ? val : val.substring(0, max);
    }
}
