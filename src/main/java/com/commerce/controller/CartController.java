package com.commerce.controller;

import com.commerce.dto.AddToCartRequestDTO;
import com.commerce.dto.ApiResponse;
import com.commerce.dto.CartDetailsDTO;
import com.commerce.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/cart", "/api/rest/storefront/v1/cart"})
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Persistent guest & authenticated shopping cart API")
public class CartController {

    private final CartService cartService;

    private CartService.CartIdentity resolveIdentity(Authentication authentication,
                                                     HttpServletRequest request,
                                                     String headerSessionId) {
        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            return CartService.resolveIdentity(authentication.getName(), null);
        }
        if (StringUtils.hasText(headerSessionId)) {
            return CartService.resolveIdentity(null, headerSessionId.trim());
        }
        HttpSession session = request.getSession(true);
        return CartService.resolveIdentity(null, session.getId());
    }

    @PostMapping(value = {"/add-to-cart", "/add-to-cart-by-product-id"},
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_FORM_URLENCODED_VALUE, MediaType.ALL_VALUE})
    @Operation(summary = "Add an item to guest or authenticated cart (server-authoritative INR pricing)")
    public ResponseEntity<ApiResponse<CartDetailsDTO>> addToCart(
            Authentication authentication,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            @Valid @RequestBody(required = false) AddToCartRequestDTO jsonBody,
            @RequestParam(required = false) Map<String, String> formParams,
            HttpServletRequest request) {

        CartService.CartIdentity identity = resolveIdentity(authentication, request, sessionId);

        AddToCartRequestDTO req = jsonBody != null ? jsonBody : new AddToCartRequestDTO();
        if (formParams != null && !formParams.isEmpty()) {
            if (formParams.containsKey("productId") && !StringUtils.hasText(req.getProductId())) {
                req.setProductId(formParams.get("productId"));
            } else if (formParams.containsKey("add_product_id") && !StringUtils.hasText(req.getProductId())) {
                req.setProductId(formParams.get("add_product_id"));
            }
            if (formParams.containsKey("variantProductId") && !StringUtils.hasText(req.getVariantProductId())) {
                req.setVariantProductId(formParams.get("variantProductId"));
            }
            if (formParams.containsKey("quantity")) {
                req.setQuantity(Integer.parseInt(formParams.get("quantity")));
            }
            if (formParams.containsKey("color") && !StringUtils.hasText(req.getColor())) {
                req.setColor(formParams.get("color"));
            }
            if (formParams.containsKey("size") && !StringUtils.hasText(req.getSize())) {
                req.setSize(formParams.get("size"));
            }
        }

        CartDetailsDTO details = cartService.addToCart(identity, req);
        return ResponseEntity.ok(ApiResponse.ok("Successfully added to the cart", details));
    }

    @GetMapping(value = {"/view-cart", "/get-cart"})
    @Operation(summary = "View current guest or authenticated cart details")
    public ResponseEntity<ApiResponse<CartDetailsDTO>> viewCart(
            Authentication authentication,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            HttpServletRequest request) {

        CartService.CartIdentity identity = resolveIdentity(authentication, request, sessionId);
        return ResponseEntity.ok(ApiResponse.ok(cartService.viewCart(identity)));
    }

    @PostMapping(value = "/modify-cart",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_FORM_URLENCODED_VALUE, MediaType.ALL_VALUE})
    @Operation(summary = "Modify the quantity of a specific cart variant")
    public ResponseEntity<ApiResponse<CartDetailsDTO>> modifyCart(
            Authentication authentication,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestParam(required = false) Map<String, String> formParams,
            HttpServletRequest request) {

        CartService.CartIdentity identity = resolveIdentity(authentication, request, sessionId);
        String productId = strField(body, formParams, "productId");
        String variantProductId = strField(body, formParams, "variantProductId");
        String color = strField(body, formParams, "color");
        String size = strField(body, formParams, "size");
        int qty = intField(body, formParams, "quantity", 1);

        CartDetailsDTO details = cartService.modifyCart(identity, productId, variantProductId, color, size, qty);
        return ResponseEntity.ok(ApiResponse.ok("Cart modified successfully", details));
    }

    @PostMapping(value = "/remove-cart",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_FORM_URLENCODED_VALUE, MediaType.ALL_VALUE})
    @Operation(summary = "Remove an item/variant from the cart")
    public ResponseEntity<ApiResponse<CartDetailsDTO>> removeCart(
            Authentication authentication,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestParam(required = false) Map<String, String> formParams,
            HttpServletRequest request) {

        CartService.CartIdentity identity = resolveIdentity(authentication, request, sessionId);
        String productId = strField(body, formParams, "productId");
        String variantProductId = strField(body, formParams, "variantProductId");
        String color = strField(body, formParams, "color");
        String size = strField(body, formParams, "size");

        CartDetailsDTO details = cartService.removeCartItem(identity, productId, variantProductId, color, size);
        return ResponseEntity.ok(ApiResponse.ok("Item removed from cart", details));
    }

    @PostMapping("/clear")
    @Operation(summary = "Clear all items from the cart")
    public ResponseEntity<ApiResponse<CartDetailsDTO>> clearCart(
            Authentication authentication,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            HttpServletRequest request) {

        CartService.CartIdentity identity = resolveIdentity(authentication, request, sessionId);
        return ResponseEntity.ok(ApiResponse.ok("Cart cleared", cartService.clearCart(identity)));
    }

    @PostMapping("/merge")
    @Operation(summary = "Merge a guest session cart into the authenticated customer's persistent cart")
    public ResponseEntity<ApiResponse<CartDetailsDTO>> mergeGuestCart(
            Authentication authentication,
            @RequestHeader(value = "X-Session-Id", required = false) String headerSessionId,
            @RequestBody(required = false) Map<String, String> body) {

        String guestSessionId = StringUtils.hasText(headerSessionId)
                ? headerSessionId.trim()
                : (body != null ? body.get("guestSessionId") : null);

        CartDetailsDTO merged = cartService.mergeGuestCartIntoUser(guestSessionId, authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Guest cart merged", merged));
    }

    private String strField(Map<String, Object> body, Map<String, String> formParams, String key) {
        if (body != null && body.get(key) != null) {
            return body.get(key).toString();
        }
        if (formParams != null && formParams.get(key) != null) {
            return formParams.get(key);
        }
        return null;
    }

    private int intField(Map<String, Object> body, Map<String, String> formParams, String key, int def) {
        Object val = body != null ? body.get(key) : null;
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        if (val instanceof String) {
            return Integer.parseInt((String) val);
        }
        if (formParams != null && formParams.containsKey(key)) {
            return Integer.parseInt(formParams.get(key));
        }
        return def;
    }
}
