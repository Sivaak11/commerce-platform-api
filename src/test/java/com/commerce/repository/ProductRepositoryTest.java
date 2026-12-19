package com.commerce.repository;

import com.commerce.domain.entity.StorefrontProduct;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductRepositoryTest {

    @Autowired
    private StorefrontProductRepository storefrontProductRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void testStorefrontProductsCanBeSavedAndPaged() {
        jdbcTemplate.update(
                "INSERT INTO catalog_schema.product (product_id, product_type_id, internal_name, product_name) VALUES (?, ?, ?, ?)",
                "HF_TEST_001", "FINISHED_GOOD", "Test Medical Scrub Top", "Test Medical Scrub Top"
        );
        jdbcTemplate.update(
                "INSERT INTO catalog_schema.product_category (category_id, category_name, slug, category_level, display_order, trail_ids, trail_names) VALUES (?, ?, ?, ?, ?, ?, ?)",
                "cat_test", "Healthcare", "healthcare", 1, 1, "cat_test", "Healthcare"
        );

        StorefrontProduct p = new StorefrontProduct();
        p.setProductId("HF_TEST_001");
        p.setSkuCode("SKU-TEST-001");
        p.setProductName("Test Medical Scrub Top");
        p.setBrandName("ApexWear");
        p.setPrimaryCategoryId("cat_test");
        p.setCategoryTrailIds("cat_test");
        p.setCategoryTrailNames("Healthcare");
        p.setPrimaryImageUrl("/public/images/test.jpg");
        p.setBasePrice(new BigDecimal("1299.00"));
        p.setMinPrice(new BigDecimal("999.00"));
        p.setMaxPrice(new BigDecimal("1299.00"));
        p.setCurrency("INR");
        p.setPriceSource("CATALOG");
        p.setVariantCount(2);
        p.setTotalStock(25);
        p.setFeaturedRank(1);
        p.setIsActive(Boolean.TRUE);
        p.setCreatedStamp(OffsetDateTime.now());
        p.setLastUpdatedStamp(OffsetDateTime.now());
        storefrontProductRepository.saveAndFlush(p);

        Page<StorefrontProduct> productPage = storefrontProductRepository.findAll(PageRequest.of(0, 10));
        assertThat(productPage).isNotEmpty();
        assertThat(productPage.getContent())
                .anyMatch(prod -> "HF_TEST_001".equals(prod.getProductId()));
    }
}
