package com.commerce.cart;

import com.commerce.service.CatalogImportService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartAndMergeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CatalogImportService catalogImportService;

    private static final String CART_TEST_SEED = """
            {
              "categories": [
                {
                  "categoryId": "cat2880067",
                  "parentCategoryId": null,
                  "categoryName": "Healthcare & Medical",
                  "slug": "healthcare-and-medical",
                  "description": "Medical scrubs",
                  "imageUrl": "/public/images/products/HF_15970.jpg",
                  "level": 1,
                  "displayOrder": 1,
                  "trailIds": "cat2880067",
                  "trailNames": "Healthcare & Medical",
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
                  "primaryCategoryId": "cat2880067",
                  "categoryIds": ["cat2880067"],
                  "description": "Scrub top",
                  "longDescription": "<p>Scrub top</p>",
                  "primaryImageUrl": "/public/images/products/HF_15970.jpg",
                  "thumbnailImageUrl": "/public/images/products/HF_15970.jpg",
                  "basePrice": 2199.0,
                  "minPrice": 2199.0,
                  "maxPrice": 2499.0,
                  "currency": "INR",
                  "priceSource": "OFBIZ_SOLR_USD_CONVERTED",
                  "totalStock": 60,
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
                      "stockQty": 30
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
                      "stockQty": 30
                    }
                  ]
                }
              ]
            }
            """;

    @BeforeEach
    void seedCatalog() {
        catalogImportService.importFromStream(
                new ByteArrayInputStream(CART_TEST_SEED.getBytes(StandardCharsets.UTF_8)), false);
    }

    @Test
    void serverPriceAuthorityVariantKeysAndGuestToUserMergeWork() throws Exception {
        String guestSession = "guest-session-merge-1";

        // 1. Client tries to spoof price = 1.00; server MUST charge authoritative 2199.00 INR
        mockMvc.perform(post("/api/v1/cart/add-to-cart")
                        .header("X-Session-Id", guestSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"11104\",\"color\":\"White\",\"size\":\"M\",\"quantity\":2,\"price\":1.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currency").value("INR"))
                .andExpect(jsonPath("$.data.numericTotal").value(4398.0))
                .andExpect(jsonPath("$.data.cartItems[0].unitPrice").value(2199.0));

        // 2. Add second variant of same parent product (Navy / L -> 2499.00)
        mockMvc.perform(post("/api/v1/cart/add-to-cart")
                        .header("X-Session-Id", guestSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"11104\",\"color\":\"Navy\",\"size\":\"L\",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cartSize").value(2))
                .andExpect(jsonPath("$.data.totalQuantity").value(3))
                .andExpect(jsonPath("$.data.numericTotal").value(6897.0));

        // 3. Modify ONLY the White / M variant quantity to 1
        mockMvc.perform(post("/api/v1/cart/modify-cart")
                        .header("X-Session-Id", guestSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"11104\",\"color\":\"White\",\"size\":\"M\",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cartSize").value(2))
                .andExpect(jsonPath("$.data.numericTotal").value(4698.0));

        // 4. Register new customer passing X-Session-Id -> guest cart automatically merges into user cart!
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .header("X-Session-Id", guestSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "cart_merge_user",
                                  "password": "Password123!",
                                  "firstName": "Cart",
                                  "lastName": "Buyer",
                                  "email": "cart.buyer@example.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String jwt = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // User cart now holds merged items (2 items, total 4698.0) and guest cart was cleared
        mockMvc.perform(get("/api/v1/cart/view-cart")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ownerType").value("USER"))
                .andExpect(jsonPath("$.data.cartSize").value(2))
                .andExpect(jsonPath("$.data.numericTotal").value(4698.0));

        mockMvc.perform(get("/api/v1/cart/view-cart")
                        .header("X-Session-Id", guestSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cartSize").value(0));

        // 5. Invalid quantity triggers 400 validation error
        mockMvc.perform(post("/api/v1/cart/add-to-cart")
                        .header("X-Session-Id", "bad-qty-sess")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"11104\",\"quantity\":-5}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void concurrentCartFormattingAcrossThreadsHasNoDecimalFormatCorruption() throws Exception {
        int threads = 12;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Callable<MvcResult>> tasks = new ArrayList<>();

        for (int t = 0; t < threads; t++) {
            final String session = "conc-sess-" + t;
            tasks.add(() -> {
                ready.countDown();
                go.await();
                return mockMvc.perform(post("/api/v1/cart/add-to-cart")
                                .header("X-Session-Id", session)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"productId\":\"11104\",\"color\":\"White\",\"size\":\"M\",\"quantity\":2}"))
                        .andReturn();
            });
        }

        List<Future<MvcResult>> futures = new ArrayList<>();
        for (Callable<MvcResult> task : tasks) {
            futures.add(pool.submit(task));
        }
        ready.await();
        go.countDown();

        for (Future<MvcResult> f : futures) {
            MvcResult res = f.get();
            assertThat(res.getResponse().getStatus()).isEqualTo(200);
            JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
            assertThat(json.path("data").path("grandTotal").asText()).isEqualTo("\u20B94,398.00");
        }
        pool.shutdownNow();
    }
}
