package com.commerce.controller;

import com.commerce.dto.AddToWishlistRequestDTO;
import com.commerce.dto.ApiResponse;
import com.commerce.dto.WishlistItemDTO;
import com.commerce.service.WishlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/wishlist")
@RequiredArgsConstructor
@Tag(name = "Wishlist", description = "Authenticated customer wishlist API")
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping
    @Operation(summary = "Get authenticated customer's wishlist items")
    public ResponseEntity<ApiResponse<List<WishlistItemDTO>>> getWishlist(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(wishlistService.getWishlist(authentication.getName())));
    }

    @PostMapping("/items")
    @Operation(summary = "Add product to authenticated customer's wishlist (idempotent)")
    public ResponseEntity<ApiResponse<List<WishlistItemDTO>>> addToWishlist(
            Authentication authentication,
            @Valid @RequestBody AddToWishlistRequestDTO request) {
        List<WishlistItemDTO> items = wishlistService.addToWishlist(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.ok("Added to wishlist", items));
    }

    @DeleteMapping("/items/{productId}")
    @Operation(summary = "Remove product from authenticated customer's wishlist")
    public ResponseEntity<ApiResponse<List<WishlistItemDTO>>> removeFromWishlist(
            Authentication authentication,
            @PathVariable String productId) {
        List<WishlistItemDTO> items = wishlistService.removeFromWishlist(authentication.getName(), productId);
        return ResponseEntity.ok(ApiResponse.ok("Removed from wishlist", items));
    }
}
