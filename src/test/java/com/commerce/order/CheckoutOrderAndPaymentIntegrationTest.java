package com.commerce.order;

import com.commerce.payment.HmacSignatureVerifier;
import com.commerce.repository.InventoryItemRepository;
import com.commerce.repository.OutboxEventRepository;
import com.commerce.repository.ProductVariantRepository;
import com.commerce.repository.RazorPayPaymentDetailsRepository;
import com.commerce.service.CatalogImportService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.client.RestTemplate;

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
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CheckoutOrderAndPaymentIntegrationTest {

    private static final String TEST_RZP_KEY = "rzp_test_unit_key";
    private static final String TEST_RZP_SECRET = "unit_razorpay_secret_2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CatalogImportService catalogImportService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private InventoryItemRepository inventoryItemRepository;

    @Autowired
    private RazorPayPaymentDetailsRepository paymentDetailsRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    private static volatile boolean seeded = false;

    private static final String ORDER_TEST_SEED = """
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
                  "directProductCount": 2,
                  "productCount": 2
                }
              ],
              "products": [
                {
                  "productId": "11104",
                  "skuCode": "2880CHE",
                  "productName": "Cherokee Women's Pleated Scrub Top",
                  "brandId": "br1000008",
                  "brandName": "Cherokee",
                  "description": "Scrub top",
                  "longDescription": "<p>Scrub top</p>",
                  "primaryCategoryId": "cat2880067",
                  "categoryIds": ["cat2880067"],
                  "primaryImageUrl": "/public/images/products/HF_15970.jpg",
                  "thumbnailImageUrl": "/public/images/products/HF_15970.jpg",
                  "basePrice": 1200.0,
                  "minPrice": 1200.0,
                  "maxPrice": 2499.0,
                  "currency": "INR",
                  "totalStock": 30,
                  "variants": [
                    {
                      "variantProductId": "17989205",
                      "skuCode": "2880CHE - WHITE - M",
                      "variantName": "2880CHE - WHITE - M",
                      "color": "White",
                      "colorFamily": "White",
                      "size": "M",
                      "unitPrice": 1200.0,
                      "currency": "INR",
                      "stockQty": 10
                    },
                    {
                      "variantProductId": "17989221",
                      "skuCode": "2880CHE - NAVY - L",
                      "variantName": "2880CHE - NAVY - L",
                      "color": "Navy",
                      "colorFamily": "Blue",
                      "size": "L",
                      "unitPrice": 2499.0,
                      "currency": "INR",
                      "stockQty": 20
                    }
                  ]
                },
                {
                  "productId": "99901",
                  "skuCode": "CAP-99901",
                  "productName": "Surgical Cap Single Unit",
                  "brandId": "br1000008",
                  "brandName": "Cherokee",
                  "description": "Limited stock surgical cap",
                  "longDescription": "<p>Surgical cap</p>",
                  "primaryCategoryId": "cat2880067",
                  "categoryIds": ["cat2880067"],
                  "basePrice": 499.0,
                  "minPrice": 499.0,
                  "maxPrice": 499.0,
                  "currency": "INR",
                  "totalStock": 1,
                  "variants": [
                    {
                      "variantProductId": "99901-BLK-OS",
                      "skuCode": "CAP-99901-BLK-OS",
                      "variantName": "Surgical Cap - Black - OS",
                      "color": "Black",
                      "colorFamily": "Black",
                      "size": "OS",
                      "unitPrice": 499.0,
                      "currency": "INR",
                      "stockQty": 1
                    }
                  ]
                }
              ]
            }
            """;

    @BeforeEach
    void setupTestData() {
        if (!seeded) {
            catalogImportService.importFromStream(
                    new ByteArrayInputStream(ORDER_TEST_SEED.getBytes(StandardCharsets.UTF_8)), false);
            jdbcTemplate.update(
                    "MERGE INTO main_schema.payment_gateway_razor_pay "
                            + "(payment_gateway_config_id, api_environment, company_name, description, key_id, secret_key) "
                            + "KEY (payment_gateway_config_id, api_environment) "
                            + "VALUES (?, ?, ?, ?, ?, ?)",
                    "RAZORPAY_CONFIG", "SANDBOX", "NovaMart Commerce", "Fashion & Lifestyle Checkout",
                    TEST_RZP_KEY, TEST_RZP_SECRET);
            seeded = true;
        }
    }

    private String registerUser(String username, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "email": "%s",
                                  "password": "Password@123",
                                  "firstName": "Test",
                                  "lastName": "Buyer",
                                  "phone": "9876543210"
                                }
                                """.formatted(username, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("token").asText();
    }

    @Test
    void codOrderCancellationRazorpayHmacVerificationAndWebhookWorkEndToEnd() throws Exception {
        // Unauthenticated order & payment access denied
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());

        String tokenA = registerUser("ord_user_a", "ord_a@example.com");
        String tokenB = registerUser("ord_user_b", "ord_b@example.com");

        // Save an address for User A
        MvcResult addrRes = mockMvc.perform(post("/api/v1/addresses")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "Hospital",
                                  "fullName": "Dr. Priya Nair",
                                  "phone": "9811122233",
                                  "addressLine1": "101MG Road",
                                  "city": "Kochi",
                                  "state": "Kerala",
                                  "postalCode": "682016",
                                  "isDefault": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String addrId = objectMapper.readTree(addrRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("addressId").asText();

        // 1. COD order below ₹1,999 adds ₹99 shipping; decrements stock then cancel restores it
        mockMvc.perform(post("/api/v1/cart/add-to-cart")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"11104\",\"variantProductId\":\"17989205\",\"quantity\":1}"))
                .andExpect(status().isOk());

        MvcResult codOrderRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":\"" + addrId + "\",\"paymentMethod\":\"COD\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("COD_PENDING"))
                .andExpect(jsonPath("$.data.subtotal").value(1200.0))
                .andExpect(jsonPath("$.data.shippingAmount").value(99.0))
                .andExpect(jsonPath("$.data.totalAmount").value(1299.0))
                .andReturn();
        String codOrderId = objectMapper.readTree(codOrderRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("orderId").asText();

        assertThat(productVariantRepository.findById("17989205").orElseThrow().getStockQty()).isEqualTo(9);
        assertThat(inventoryItemRepository.findById("17989205").orElseThrow().getAvailableQty()).isEqualTo(9);

        // User B must NOT read or cancel User A's order
        mockMvc.perform(get("/api/v1/orders/" + codOrderId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Cancel COD order -> restores stock to 10
        mockMvc.perform(post("/api/v1/orders/" + codOrderId + "/cancel")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
        assertThat(productVariantRepository.findById("17989205").orElseThrow().getStockQty()).isEqualTo(10);
        assertThat(inventoryItemRepository.findById("17989205").orElseThrow().getAvailableQty()).isEqualTo(10);

        // 2. Razorpay order flow (>= ₹1,999 free shipping) + strict HMAC verification
        mockMvc.perform(post("/api/v1/cart/add-to-cart")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"11104\",\"variantProductId\":\"17989221\",\"quantity\":1}"))
                .andExpect(status().isOk());

        MvcResult rzpOrderCreated = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":\"" + addrId + "\",\"paymentMethod\":\"RAZORPAY\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.data.shippingAmount").value(0.0))
                .andExpect(jsonPath("$.data.totalAmount").value(2499.0))
                .andReturn();
        String orderId = objectMapper.readTree(rzpOrderCreated.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("orderId").asText();

        // Mock external Razorpay /v1/orders HTTP call cleanly
        MockRestServiceServer mockGateway = MockRestServiceServer.createServer(restTemplate);
        mockGateway.expect(once(), requestTo("https://api.razorpay.com/v1/orders"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", org.hamcrest.Matchers.startsWith("Basic ")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"amount\":249900")))
                .andRespond(withSuccess("{\"id\":\"order_RzpMock001\",\"amount\":249900,\"currency\":\"INR\"}",
                        MediaType.APPLICATION_JSON));

        MvcResult gatewayInitRes = mockMvc.perform(post("/api/v1/payment/razorpay/order")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":\"" + orderId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.razorpayOrderId").value("order_RzpMock001"))
                .andExpect(jsonPath("$.data.amountInPaisa").value(249900))
                .andExpect(jsonPath("$.data.keyId").value(TEST_RZP_KEY))
                .andReturn();
        mockGateway.verify();

        // Secret key MUST never leak in API response
        assertThat(gatewayInitRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .doesNotContain(TEST_RZP_SECRET);

        // Forged signature MUST be rejected with 400
        mockMvc.perform(post("/api/v1/payment/razorpay/verify")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderId": "%s",
                                  "razorpayOrderId": "order_RzpMock001",
                                  "razorpayPaymentId": "pay_Mock999",
                                  "razorpaySignature": "deadbeef_forged_signature"
                                }
                                """.formatted(orderId)))
                .andExpect(status().isBadRequest());

        // Order remains PENDING_PAYMENT after rejected signature
        mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentStatus").value("PENDING"));

        // Valid HmacSHA256 signature succeeds & captures payment
        String validSig = HmacSignatureVerifier.computeHmacSha256Hex(
                "order_RzpMock001|pay_Mock999".getBytes(StandardCharsets.UTF_8),
                TEST_RZP_SECRET);

        mockMvc.perform(post("/api/v1/payment/razorpay/verify")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderId": "%s",
                                  "razorpayOrderId": "order_RzpMock001",
                                  "razorpayPaymentId": "pay_Mock999",
                                  "razorpaySignature": "%s"
                                }
                                """.formatted(orderId, validSig)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.data.razorpayPaymentId").value("pay_Mock999"));

        assertThat(paymentDetailsRepository.findById(orderId).orElseThrow().getIsCaptured()).isEqualTo("Y");
        long outboxCountAfterVerify = outboxEventRepository.findAll().stream()
                .filter(e -> orderId.equals(e.getAggregateId()) && "ORDER_PAID".equals(e.getEventType()))
                .count();
        assertThat(outboxCountAfterVerify).isEqualTo(1);

        // Idempotent duplicate /verify returns 200 without duplicating outbox
        mockMvc.perform(post("/api/v1/payment/razorpay/verify")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderId": "%s",
                                  "razorpayOrderId": "order_RzpMock001",
                                  "razorpayPaymentId": "pay_Mock999",
                                  "razorpaySignature": "%s"
                                }
                                """.formatted(orderId, validSig)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"));
        assertThat(outboxEventRepository.findAll().stream()
                .filter(e -> orderId.equals(e.getAggregateId()) && "ORDER_PAID".equals(e.getEventType()))
                .count()).isEqualTo(1);

        // 3. Webhook signature verification & event deduplication
        String whPayload = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_Mock999",
                        "order_id": "order_RzpMock001",
                        "method": "upi"
                      }
                    }
                  }
                }
                """;
        mockMvc.perform(post("/api/v1/payment/razorpay/webhook")
                        .header("X-Razorpay-Signature", "bad_wh_sig")
                        .header("X-Razorpay-Event-Id", "evt_wh_001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(whPayload))
                .andExpect(status().isBadRequest());

        String validWhSig = HmacSignatureVerifier.computeHmacSha256Hex(
                whPayload.getBytes(StandardCharsets.UTF_8), TEST_RZP_SECRET);

        mockMvc.perform(post("/api/v1/payment/razorpay/webhook")
                        .header("X-Razorpay-Signature", validWhSig)
                        .header("X-Razorpay-Event-Id", "evt_wh_001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(whPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outcome").value("PROCESSED"));

        mockMvc.perform(post("/api/v1/payment/razorpay/webhook")
                        .header("X-Razorpay-Signature", validWhSig)
                        .header("X-Razorpay-Event-Id", "evt_wh_001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(whPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outcome").value("DUPLICATE_IGNORED"));

        // Order history shows User A's 2 orders (pageable)
        mockMvc.perform(get("/api/v1/orders")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));
    }

    @Test
    void concurrentLastUnitCheckoutPreventsOverselling() throws Exception {
        int threads = 5;
        List<String> tokens = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            String tok = registerUser("race_buyer_" + i, "race_" + i + "@example.com");
            tokens.add(tok);
            mockMvc.perform(post("/api/v1/cart/add-to-cart")
                            .header("Authorization", "Bearer " + tok)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"productId\":\"99901\",\"variantProductId\":\"99901-BLK-OS\",\"quantity\":1}"))
                    .andExpect(status().isOk());
        }

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Callable<Integer>> tasks = new ArrayList<>();

        String checkoutPayload = """
                {
                  "paymentMethod": "COD",
                  "shippingName": "Race Buyer",
                  "shippingPhone": "9999988888",
                  "shippingAddressLine1": "10 Race Track",
                  "shippingCity": "Pune",
                  "shippingState": "MH",
                  "shippingPostalCode": "411001"
                }
                """;

        for (int i = 0; i < threads; i++) {
            final String tok = tokens.get(i);
            tasks.add(() -> {
                ready.countDown();
                go.await();
                MvcResult r = mockMvc.perform(post("/api/v1/orders")
                                .header("Authorization", "Bearer " + tok)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(checkoutPayload))
                        .andReturn();
                return r.getResponse().getStatus();
            });
        }

        List<Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> t : tasks) {
            futures.add(pool.submit(t));
        }
        ready.await();
        go.countDown();

        int successCount = 0;
        int conflictCount = 0;
        for (Future<Integer> f : futures) {
            int status = f.get();
            if (status == 201) {
                successCount++;
            } else if (status == 409) {
                conflictCount++;
            }
        }
        pool.shutdownNow();

        assertThat(successCount).isEqualTo(1);
        assertThat(conflictCount).isEqualTo(threads - 1);
        assertThat(productVariantRepository.findById("99901-BLK-OS").orElseThrow().getStockQty()).isEqualTo(0);
        assertThat(inventoryItemRepository.findById("99901-BLK-OS").orElseThrow().getAvailableQty()).isEqualTo(0);
    }
}
