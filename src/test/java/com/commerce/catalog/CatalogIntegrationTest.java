package com.commerce.catalog;

import com.commerce.service.CatalogImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogIntegrationTest {

    @Autowired
    private CatalogImportService catalogImportService;

    @Autowired
    private MockMvc mockMvc;

    private static final String SAMPLE_SEED_JSON = """
            {
              "categories": [
                {
                  "categoryId": "cat2880067",
                  "parentCategoryId": null,
                  "categoryName": "Healthcare & Medical",
                  "slug": "healthcare-and-medical",
                  "description": "Medical scrubs and clinical apparel",
                  "imageUrl": "/public/images/products/HF_15970.jpg",
                  "level": 1,
                  "displayOrder": 1,
                  "trailIds": "cat2880067",
                  "trailNames": "Healthcare & Medical",
                  "directProductCount": 0,
                  "productCount": 2
                },
                {
                  "categoryId": "cat2940067",
                  "parentCategoryId": "cat2880067",
                  "categoryName": "Scrub Tops",
                  "slug": "scrub-tops",
                  "description": "Solid and print scrub tops",
                  "imageUrl": "/public/images/products/HF_15970.jpg",
                  "level": 2,
                  "displayOrder": 1,
                  "trailIds": "cat2880067/cat2940067",
                  "trailNames": "Healthcare & Medical > Scrub Tops",
                  "directProductCount": 1,
                  "productCount": 1
                },
                {
                  "categoryId": "cat2910082",
                  "parentCategoryId": null,
                  "categoryName": "Footwear & Boots",
                  "slug": "footwear-and-boots",
                  "description": "Safety toe and work boots",
                  "imageUrl": "/public/images/products/HF_15970.jpg",
                  "level": 1,
                  "displayOrder": 2,
                  "trailIds": "cat2910082",
                  "trailNames": "Footwear & Boots",
                  "directProductCount": 1,
                  "productCount": 1
                }
              ],
              "products": [
                {
                  "productId": "11104",
                  "skuCode": "2880CHE",
                  "productName": "Cherokee Women's Pleated Scrub Top",
                  "brandId": "br1000008",
                  "brandName": "Cherokee",
                  "primaryCategoryId": "cat2940067",
                  "categoryIds": ["cat2940067"],
                  "description": "Classic pleated V-neck scrub top",
                  "longDescription": "<p>Classic pleated V-neck scrub top</p>",
                  "primaryImageUrl": "/public/images/products/HF_15970.jpg",
                  "thumbnailImageUrl": "/public/images/products/HF_15970.jpg",
                  "basePrice": 2199.0,
                  "minPrice": 2199.0,
                  "maxPrice": 2499.0,
                  "currency": "INR",
                  "priceSource": "OFBIZ_SOLR_USD_CONVERTED",
                  "totalStock": 35,
                  "featuredRank": 900,
                  "variants": [
                    {
                      "variantProductId": "17989205",
                      "skuCode": "2880CHE - WHITE - M",
                      "variantName": "2880CHE - WHITE - M",
                      "color": "White",
                      "colorFamily": "White",
                      "colorCodeId": "2WHT",
                      "swatchUrl": null,
                      "size": "M",
                      "sizeWidth": null,
                      "smallImageUrl": "/public/images/products/HF_15970.jpg",
                      "mediumImageUrl": "/public/images/products/HF_15970.jpg",
                      "unitPrice": 2199.0,
                      "currency": "INR",
                      "stockQty": 20
                    },
                    {
                      "variantProductId": "17989221",
                      "skuCode": "2880CHE - NAVY - L",
                      "variantName": "2880CHE - NAVY - L",
                      "color": "Navy",
                      "colorFamily": "Blue",
                      "colorCodeId": "0NVY",
                      "swatchUrl": null,
                      "size": "L",
                      "sizeWidth": null,
                      "smallImageUrl": "/public/images/products/HF_15970.jpg",
                      "mediumImageUrl": "/public/images/products/HF_15970.jpg",
                      "unitPrice": 2499.0,
                      "currency": "INR",
                      "stockQty": 15
                    }
                  ]
                },
                {
                  "productId": "17223",
                  "skuCode": "35610DNR",
                  "productName": "Danner Men's Mountain 503 Athletic Shoe",
                  "brandId": "br189",
                  "brandName": "Danner",
                  "primaryCategoryId": "cat2910082",
                  "categoryIds": ["cat2910082"],
                  "description": "Durable outdoor & industrial work shoe",
                  "longDescription": "<p>Durable work shoe</p>",
                  "primaryImageUrl": "/public/images/products/HF_15970.jpg",
                  "thumbnailImageUrl": "/public/images/products/HF_15970.jpg",
                  "basePrice": 7499.0,
                  "minPrice": 7499.0,
                  "maxPrice": 7499.0,
                  "currency": "INR",
                  "priceSource": "CATEGORY_MEDIAN_INR",
                  "totalStock": 25,
                  "featuredRank": 850,
                  "variants": [
                    {
                      "variantProductId": "42449977",
                      "skuCode": "35610DNR - BARLEY - 8-D",
                      "variantName": "35610DNR - BARLEY - 8-D",
                      "color": "Barley",
                      "colorFamily": "Brown / Tan",
                      "colorCodeId": "4BLY",
                      "swatchUrl": null,
                      "size": "8-D",
                      "sizeWidth": "D",
                      "smallImageUrl": "/public/images/products/HF_15970.jpg",
                      "mediumImageUrl": "/public/images/products/HF_15970.jpg",
                      "unitPrice": 7499.0,
                      "currency": "INR",
                      "stockQty": 25
                    }
                  ]
                }
              ]
            }
            """;

    @Test
    void repeatableCatalogImportAndNavigationApisWorkEndToEnd() throws Exception {
        // Run import twice to prove idempotency
        CatalogImportService.ImportSummary first = catalogImportService.importFromStream(
                new ByteArrayInputStream(SAMPLE_SEED_JSON.getBytes(StandardCharsets.UTF_8)), false);
        assertThat(first.isSkipped()).isFalse();
        assertThat(first.getCategoriesImported()).isEqualTo(3);
        assertThat(first.getProductsImported()).isEqualTo(2);
        assertThat(first.getVariantsImported()).isEqualTo(3);

        CatalogImportService.ImportSummary second = catalogImportService.importFromStream(
                new ByteArrayInputStream(SAMPLE_SEED_JSON.getBytes(StandardCharsets.UTF_8)), false);
        assertThat(second.getProductsImported()).isEqualTo(2);

        // Verify category tree navigation & rollup count
        mockMvc.perform(get("/api/v1/categories/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].categoryId").value("cat2880067"))
                .andExpect(jsonPath("$.data[0].productCount").value(1))
                .andExpect(jsonPath("$.data[0].children[0].categoryId").value("cat2940067"));

        // Verify category detail by slug
        mockMvc.perform(get("/api/v1/categories/scrub-tops"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoryName").value("Scrub Tops"))
                .andExpect(jsonPath("$.data.breadcrumbs", hasSize(2)));

        // Verify subtree filtering: filtering by parent category Healthcare returns child Scrub Top
        mockMvc.perform(get("/api/v1/products")
                        .param("category", "healthcare-and-medical")
                        .param("color", "Blue")
                        .param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].productId").value("11104"))
                .andExpect(jsonPath("$.data.content[0].currency").value("INR"))
                .andExpect(jsonPath("$.data.facets.brands", hasSize(greaterThan(0))));

        // Verify PDP lookup by parent productId AND by variant SKU ID
        mockMvc.perform(get("/api/v1/products/11104"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productName").value("Cherokee Women's Pleated Scrub Top"))
                .andExpect(jsonPath("$.data.variants", hasSize(2)))
                .andExpect(jsonPath("$.data.breadcrumbs", hasSize(2)));

        mockMvc.perform(get("/api/v1/products/17989205"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productId").value("11104"));

        // Verify real health endpoint is publicly accessible and checks live DB
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dbConnected").value(true));
    }
}
