package com.commerce.account;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileAddressWishlistIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CatalogImportService catalogImportService;

    private static volatile boolean seeded = false;

    private static final String MINI_CATALOG_JSON = """
            {
              "categories": [
                {
                  "categoryId": "cat2880067",
                  "parentCategoryId": null,
                  "categoryName": "Healthcare & Medical",
                  "slug": "healthcare-and-medical",
                  "description": "Medical scrubs",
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
                  "description": "Flexible medical scrub top",
                  "longDescription": "<p>Two patch pockets and side vents.</p>",
                  "primaryCategoryId": "cat2880067",
                  "categoryIds": ["cat2880067"],
                  "currency": "INR",
                  "basePrice": 2199.00,
                  "minPrice": 2199.00,
                  "maxPrice": 2199.00,
                  "totalStock": 20,
                  "primaryImageUrl": "/public/images/products/HF_15970.jpg",
                  "thumbnailImageUrl": "/public/images/products/HF_15970.jpg",
                  "variants": [
                    {
                      "variantProductId": "17989205",
                      "skuCode": "2880CHE - WHITE - M",
                      "variantName": "2880CHE - WHITE - M",
                      "color": "White",
                      "colorFamily": "White",
                      "size": "M",
                      "unitPrice": 2199.00,
                      "currency": "INR",
                      "stockQty": 20,
                      "mediumImageUrl": "/public/images/products/HF_15970.jpg",
                      "smallImageUrl": "/public/images/products/HF_15970.jpg"
                    }
                  ]
                }
              ]
            }
            """;

    @BeforeEach
    void ensureMiniCatalog() {
        if (!seeded) {
            catalogImportService.importFromStream(
                    new ByteArrayInputStream(MINI_CATALOG_JSON.getBytes(StandardCharsets.UTF_8)), false);
            seeded = true;
        }
    }

    private String registerUserAndGetToken(String username, String email, String firstName) throws Exception {
        String body = """
                {
                  "username": "%s",
                  "email": "%s",
                  "password": "Password@123",
                  "firstName": "%s",
                  "lastName": "Tester",
                  "phone": "+919876543210"
                }
                """.formatted(username, email, firstName);
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("token").asText();
    }

    @Test
    void profileAddressBookAndWishlistEnforceAuthOwnershipAndSingleDefault() throws Exception {
        // 1. Unauthenticated access must return 401
        mockMvc.perform(get("/api/v1/profile")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/addresses")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/wishlist")).andExpect(status().isUnauthorized());

        String tokenA = registerUserAndGetToken("acct_user_a", "acct_a@example.com", "Asha");
        String tokenB = registerUserAndGetToken("acct_user_b", "acct_b@example.com", "Vikram");

        // 2. Profile GET & PUT + email conflict against User B
        mockMvc.perform(get("/api/v1/profile")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.firstName").value("Asha"))
                .andExpect(jsonPath("$.data.email").value("acct_a@example.com"));

        mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Asha Rani",
                                  "lastName": "Menon",
                                  "email": "asha.updated@example.com",
                                  "phone": "+919800011223"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.firstName").value("Asha Rani"))
                .andExpect(jsonPath("$.data.email").value("asha.updated@example.com"));

        mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Asha",
                                  "lastName": "Menon",
                                  "email": "acct_b@example.com",
                                  "phone": "+919800011223"
                                }
                                """))
                .andExpect(status().isConflict());

        // 3. Address CRUD & single-default guarantee
        MvcResult addr1Res = mockMvc.perform(post("/api/v1/addresses")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "Home",
                                  "fullName": "Asha Menon",
                                  "phone": "9800011223",
                                  "addressLine1": "14 Indiranagar 100ft Rd",
                                  "city": "Bengaluru",
                                  "state": "Karnataka",
                                  "postalCode": "560038",
                                  "country": "India",
                                  "isDefault": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.isDefault").value(true))
                .andReturn();
        String addr1Id = objectMapper.readTree(addr1Res.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("addressId").asText();

        MvcResult addr2Res = mockMvc.perform(post("/api/v1/addresses")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "Clinic",
                                  "fullName": "Dr. Asha Menon",
                                  "phone": "9800011224",
                                  "addressLine1": "22 Residency Road",
                                  "city": "Bengaluru",
                                  "state": "Karnataka",
                                  "postalCode": "560025",
                                  "country": "India",
                                  "isDefault": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.isDefault").value(true))
                .andReturn();
        String addr2Id = objectMapper.readTree(addr2Res.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("addressId").asText();

        // Only addr2 should be default now
        MvcResult listRes = mockMvc.perform(get("/api/v1/addresses")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode listData = objectMapper.readTree(listRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        assertThat(listData.size()).isEqualTo(2);
        long defaultCount = 0;
        for (JsonNode n : listData) {
            if (n.path("isDefault").asBoolean()) {
                defaultCount++;
                assertThat(n.path("addressId").asText()).isEqualTo(addr2Id);
            }
        }
        assertThat(defaultCount).isEqualTo(1);

        // User B must NOT modify or delete User A's address
        mockMvc.perform(patch("/api/v1/addresses/" + addr1Id + "/default")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/addresses/" + addr2Id)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Deleting default addr2 automatically promotes addr1 to default
        mockMvc.perform(delete("/api/v1/addresses/" + addr2Id)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].addressId").value(addr1Id))
                .andExpect(jsonPath("$.data[0].isDefault").value(true));

        // 4. Wishlist add (idempotent), verify User B isolation, delete
        mockMvc.perform(post("/api/v1/wishlist/items")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": "11104", "variantProductId": "17989205"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].product.productName").value("Cherokee Women's Pleated Scrub Top"));

        // Second identical add stays 1 item cleanly
        mockMvc.perform(post("/api/v1/wishlist/items")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": "11104"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        // User B's wishlist is isolated and empty
        mockMvc.perform(get("/api/v1/wishlist")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Remove from User A's wishlist
        mockMvc.perform(delete("/api/v1/wishlist/items/11104")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }
}
