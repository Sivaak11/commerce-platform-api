package com.commerce.service;

import com.commerce.domain.entity.Order;
import com.commerce.domain.entity.ProcessedEvent;
import com.commerce.domain.entity.RazorPayPaymentDetails;
import com.commerce.dto.OrderDTO;
import com.commerce.dto.RazorpayOrderResponseDTO;
import com.commerce.dto.VerifyPaymentRequestDTO;
import com.commerce.exception.BadRequestException;
import com.commerce.exception.PaymentVerificationException;
import com.commerce.exception.ResourceNotFoundException;
import com.commerce.payment.HmacSignatureVerifier;
import com.commerce.repository.OrderRepository;
import com.commerce.repository.ProcessedEventRepository;
import com.commerce.repository.RazorPayPaymentDetailsRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final OrderRepository orderRepository;
    private final RazorPayPaymentDetailsRepository paymentDetailsRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final OrderService orderService;
    private final JdbcTemplate jdbcTemplate;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.razorpay.api-url:https://api.razorpay.com/v1/orders}")
    private String razorpayApiUrl;

    @Value("${app.razorpay.webhook-secret:}")
    private String configuredWebhookSecret;

    private record GatewayConfig(String keyId, String secretKey, String companyName, String description) {}

    /**
     * Split Transaction Pattern:
     * Reads order & gateway keys outside a long transaction, calls Razorpay REST API,
     * then persists razorpay_order_id cleanly.
     */
    public RazorpayOrderResponseDTO createRazorpayOrder(String username, String orderId) {
        Order order = orderRepository.findWithItemsByOrderIdAndUserLoginId(orderId, username)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if ("CANCELLED".equalsIgnoreCase(order.getStatus())) {
            throw new BadRequestException("Cannot initiate payment for a cancelled order");
        }
        if ("COD".equalsIgnoreCase(order.getPaymentMethod())) {
            throw new BadRequestException("Order was placed with Cash on Delivery");
        }
        if ("PAID".equalsIgnoreCase(order.getPaymentStatus())) {
            throw new BadRequestException("Order has already been paid");
        }

        GatewayConfig cfg = loadGatewayConfig();
        long amountInPaisa = order.getTotalAmount()
                .multiply(BigDecimal.valueOf(100))
                .longValueExact();

        if (StringUtils.hasText(order.getRazorpayOrderId())) {
            return buildCheckoutPayload(order, order.getRazorpayOrderId(), cfg, amountInPaisa);
        }

        String razorpayOrderId = callRazorpayCreateOrderApi(cfg, order.getOrderId(), amountInPaisa, order.getCurrency());
        persistCreatedRazorpayOrder(order.getOrderId(), razorpayOrderId, order.getTotalAmount(),
                order.getCurrency(), order.getShippingEmail(), order.getShippingPhone());

        return buildCheckoutPayload(order, razorpayOrderId, cfg, amountInPaisa);
    }

    @Transactional
    public void persistCreatedRazorpayOrder(String orderId,
                                            String razorpayOrderId,
                                            BigDecimal amount,
                                            String currency,
                                            String email,
                                            String phone) {
        OffsetDateTime now = OffsetDateTime.now();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        order.setRazorpayOrderId(razorpayOrderId);
        order.setLastUpdatedStamp(now);
        orderRepository.save(order);

        RazorPayPaymentDetails details = paymentDetailsRepository.findById(orderId)
                .orElseGet(RazorPayPaymentDetails::new);
        details.setOrderId(orderId);
        details.setRazorPayOrderId(razorpayOrderId);
        details.setOrderAmount(amount);
        details.setCurrency(currency);
        details.setStatus("CREATED");
        details.setPaymentMethod("RAZORPAY");
        details.setIsCaptured("N");
        details.setEmailId(email);
        details.setContactNumber(phone);
        if (details.getCreatedStamp() == null) {
            details.setCreatedStamp(now);
        }
        details.setLastUpdatedStamp(now);
        paymentDetailsRepository.save(details);
    }

    @Transactional
    public OrderDTO verifyPayment(String username, VerifyPaymentRequestDTO request) {
        Order order = orderRepository.findWithItemsByOrderIdAndUserLoginId(request.getOrderId().trim(), username)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + request.getOrderId()));

        if ("CANCELLED".equalsIgnoreCase(order.getStatus())) {
            throw new BadRequestException("Order is cancelled");
        }
        if (StringUtils.hasText(order.getRazorpayOrderId())
                && !order.getRazorpayOrderId().equals(request.getRazorpayOrderId().trim())) {
            throw new PaymentVerificationException("Razorpay order ID mismatch for order " + order.getOrderId());
        }

        if ("PAID".equalsIgnoreCase(order.getPaymentStatus())
                && request.getRazorpayPaymentId().trim().equals(order.getRazorpayPaymentId())) {
            return OrderService.toOrderDTO(order, order.getItems());
        }

        GatewayConfig cfg = loadGatewayConfig();
        boolean valid = HmacSignatureVerifier.verifyPaymentSignature(
                request.getRazorpayOrderId().trim(),
                request.getRazorpayPaymentId().trim(),
                request.getRazorpaySignature(),
                cfg.secretKey());

        if (!valid) {
            log.warn("Invalid Razorpay HMAC signature rejected for orderId={}", order.getOrderId());
            throw new PaymentVerificationException("Razorpay payment signature verification failed");
        }

        markOrderPaid(order, request.getRazorpayOrderId().trim(), request.getRazorpayPaymentId().trim(), "CARD/RAZORPAY");
        return OrderService.toOrderDTO(order, order.getItems());
    }

    @Transactional
    public String handleWebhook(String rawPayload, String signatureHeader, String eventIdHeader) {
        GatewayConfig cfg = loadGatewayConfig();
        String webhookSecret = StringUtils.hasText(configuredWebhookSecret) ? configuredWebhookSecret : cfg.secretKey();

        byte[] payloadBytes = rawPayload != null ? rawPayload.getBytes(StandardCharsets.UTF_8) : new byte[0];
        if (!HmacSignatureVerifier.verifyWebhookSignature(payloadBytes, signatureHeader, webhookSecret)) {
            throw new PaymentVerificationException("Invalid Razorpay webhook signature");
        }

        String dedupKey = "RZP_WH:" + (StringUtils.hasText(eventIdHeader)
                ? eventIdHeader.trim()
                : sha256Hex(payloadBytes));

        if (processedEventRepository.existsById(dedupKey)) {
            return "DUPLICATE_IGNORED";
        }

        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            String eventType = root.path("event").asText("");
            JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
            String rzpOrderId = paymentEntity.path("order_id").asText("");
            String rzpPaymentId = paymentEntity.path("id").asText("");
            String method = paymentEntity.path("method").asText("RAZORPAY");

            if (StringUtils.hasText(rzpOrderId)) {
                orderRepository.findByRazorpayOrderId(rzpOrderId).ifPresent(order -> {
                    if ("payment.captured".equals(eventType) || "order.paid".equals(eventType)) {
                        if (!"PAID".equalsIgnoreCase(order.getPaymentStatus())) {
                            markOrderPaid(order, rzpOrderId, rzpPaymentId, method);
                        }
                    } else if ("payment.failed".equals(eventType)
                            && !"PAID".equalsIgnoreCase(order.getPaymentStatus())) {
                        order.setPaymentStatus("FAILED");
                        order.setLastUpdatedStamp(OffsetDateTime.now());
                        orderRepository.save(order);
                    }
                });
            }

            ProcessedEvent processed = new ProcessedEvent();
            processed.setEventId(dedupKey);
            processed.setEventType("RAZORPAY_WEBHOOK:" + eventType);
            processed.setProcessedAt(OffsetDateTime.now());
            processedEventRepository.save(processed);
            return "PROCESSED";
        } catch (PaymentVerificationException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException("Malformed webhook payload: " + ex.getMessage());
        }
    }

    private void markOrderPaid(Order order, String rzpOrderId, String rzpPaymentId, String method) {
        OffsetDateTime now = OffsetDateTime.now();
        order.setStatus("CONFIRMED");
        order.setPaymentStatus("PAID");
        order.setRazorpayOrderId(rzpOrderId);
        order.setRazorpayPaymentId(rzpPaymentId);
        order.setLastUpdatedStamp(now);
        orderRepository.save(order);

        RazorPayPaymentDetails details = paymentDetailsRepository.findById(order.getOrderId())
                .orElseGet(RazorPayPaymentDetails::new);
        details.setOrderId(order.getOrderId());
        details.setRazorPayOrderId(rzpOrderId);
        details.setRazorPayPaymentId(rzpPaymentId);
        details.setOrderAmount(order.getTotalAmount());
        details.setCurrency(order.getCurrency());
        details.setStatus("CAPTURED");
        details.setPaymentMethod(method);
        details.setIsCaptured("Y");
        details.setEmailId(order.getShippingEmail());
        details.setContactNumber(order.getShippingPhone());
        details.setPaymentTime(now);
        if (details.getCreatedStamp() == null) {
            details.setCreatedStamp(now);
        }
        details.setLastUpdatedStamp(now);
        paymentDetailsRepository.save(details);

        orderService.writeOutboxEvent(order, "ORDER_PAID", rzpPaymentId);
        log.info("Verified Razorpay payment for orderId={} rzpOrderId={} rzpPaymentId={}",
                order.getOrderId(), rzpOrderId, rzpPaymentId);
    }

    private String callRazorpayCreateOrderApi(GatewayConfig cfg, String receiptId, long amountInPaisa, String currency) {
        try {
            String auth = cfg.keyId() + ":" + cfg.secretKey();
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Basic " + encodedAuth);

            Map<String, Object> body = new HashMap<>();
            body.put("amount", amountInPaisa);
            body.put("currency", currency);
            body.put("receipt", receiptId);

            ResponseEntity<String> response = restTemplate.exchange(
                    razorpayApiUrl, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);

            JsonNode json = objectMapper.readTree(response.getBody());
            String rzpOrderId = json.path("id").asText("");
            if (!StringUtils.hasText(rzpOrderId)) {
                throw new PaymentVerificationException("Razorpay did not return an order id");
            }
            return rzpOrderId;
        } catch (RestClientException ex) {
            log.error("Razorpay order creation call failed for receipt={}: {}", receiptId, ex.getMessage());
            throw new PaymentVerificationException("Payment gateway request failed: " + ex.getMessage());
        } catch (PaymentVerificationException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new PaymentVerificationException("Failed to parse Razorpay response: " + ex.getMessage());
        }
    }

    private GatewayConfig loadGatewayConfig() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT key_id, secret_key, company_name, description FROM main_schema.payment_gateway_razor_pay LIMIT 1");
        if (rows.isEmpty()) {
            throw new BadRequestException("Razorpay gateway is not configured in main_schema.payment_gateway_razor_pay");
        }
        Map<String, Object> row = rows.get(0);
        String keyId = str(row.get("key_id"));
        String secretKey = str(row.get("secret_key"));
        if (!StringUtils.hasText(keyId) || !StringUtils.hasText(secretKey)) {
            throw new BadRequestException("Razorpay credentials are incomplete");
        }
        return new GatewayConfig(
                keyId,
                secretKey,
                strOrDefault(row.get("company_name"), "NovaMart Commerce"),
                strOrDefault(row.get("description"), "Fashion & Lifestyle Order"));
    }

    private static RazorpayOrderResponseDTO buildCheckoutPayload(Order order,
                                                                String razorpayOrderId,
                                                                GatewayConfig cfg,
                                                                long amountInPaisa) {
        return RazorpayOrderResponseDTO.builder()
                .orderId(order.getOrderId())
                .razorpayOrderId(razorpayOrderId)
                .keyId(cfg.keyId())
                .amountInPaisa(amountInPaisa)
                .amount(order.getTotalAmount())
                .currency(order.getCurrency())
                .companyName(cfg.companyName())
                .description(cfg.description())
                .customerName(order.getShippingName())
                .customerEmail(order.getShippingEmail())
                .customerPhone(order.getShippingPhone())
                .build();
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o).trim();
    }

    private static String strOrDefault(Object o, String def) {
        String s = str(o);
        return StringUtils.hasText(s) ? s : def;
    }

    private static String sha256Hex(byte[] data) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(data.length);
        }
    }
}
