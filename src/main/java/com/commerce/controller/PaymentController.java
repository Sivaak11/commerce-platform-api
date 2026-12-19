package com.commerce.controller;

import com.commerce.dto.ApiResponse;
import com.commerce.dto.OrderDTO;
import com.commerce.dto.RazorpayOrderCreateRequestDTO;
import com.commerce.dto.RazorpayOrderResponseDTO;
import com.commerce.dto.VerifyPaymentRequestDTO;
import com.commerce.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payment/razorpay")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Verified Razorpay order creation, HMAC verification, and webhook API")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/order")
    @Operation(summary = "Create Razorpay gateway order from server-computed order total (authenticated)")
    public ResponseEntity<ApiResponse<RazorpayOrderResponseDTO>> createOrder(
            Authentication authentication,
            @Valid @RequestBody RazorpayOrderCreateRequestDTO request) {
        RazorpayOrderResponseDTO payload = paymentService.createRazorpayOrder(
                authentication.getName(), request.getOrderId().trim());
        return ResponseEntity.ok(ApiResponse.ok("Razorpay order created", payload));
    }

    @PostMapping("/verify")
    @Operation(summary = "Verify Razorpay HmacSHA256 payment signature and capture order idempotently")
    public ResponseEntity<ApiResponse<OrderDTO>> verifyPayment(
            Authentication authentication,
            @Valid @RequestBody VerifyPaymentRequestDTO request) {
        OrderDTO order = paymentService.verifyPayment(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.ok("Payment verified and captured", order));
    }

    @PostMapping("/webhook")
    @Operation(summary = "Handle signed Razorpay webhook callbacks idempotently")
    public ResponseEntity<ApiResponse<Map<String, String>>> handleWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) {
        String outcome = paymentService.handleWebhook(rawPayload, signature, eventId);
        return ResponseEntity.ok(ApiResponse.ok("Webhook acknowledged", Map.of("outcome", outcome)));
    }
}
