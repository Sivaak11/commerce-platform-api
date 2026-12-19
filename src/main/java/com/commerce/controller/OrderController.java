package com.commerce.controller;

import com.commerce.dto.ApiResponse;
import com.commerce.dto.CheckoutRequestDTO;
import com.commerce.dto.OrderDTO;
import com.commerce.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Authenticated checkout, order history, and order lifecycle API")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "Place order from authenticated user's cart with atomic stock reservation")
    public ResponseEntity<ApiResponse<OrderDTO>> placeOrder(
            Authentication authentication,
            @RequestBody(required = false) CheckoutRequestDTO request) {
        OrderDTO order = orderService.placeOrder(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Order placed successfully", order));
    }

    @GetMapping
    @Operation(summary = "List paginated order history for authenticated customer")
    public ResponseEntity<ApiResponse<Page<OrderDTO>>> listOrders(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.listOrders(authentication.getName(), page, pageSize)));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get order details and payment status owned by authenticated customer")
    public ResponseEntity<ApiResponse<OrderDTO>> getOrderDetails(
            Authentication authentication,
            @PathVariable String orderId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getOrderDetails(authentication.getName(), orderId)));
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Cancel order and restore reserved inventory atomically")
    public ResponseEntity<ApiResponse<OrderDTO>> cancelOrder(
            Authentication authentication,
            @PathVariable String orderId) {
        OrderDTO cancelled = orderService.cancelOrder(authentication.getName(), orderId);
        return ResponseEntity.ok(ApiResponse.ok("Order cancelled", cancelled));
    }
}
