package com.commerce.controller;

import com.commerce.dto.ApiResponse;
import com.commerce.dto.LoginRequestDTO;
import com.commerce.dto.LoginResponseDTO;
import com.commerce.dto.RegisterRequestDTO;
import com.commerce.service.AuthService;
import com.commerce.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Customer & admin authentication, registration, and JWT profile endpoints")
public class AuthController {

    private final AuthService authService;
    private final CartService cartService;

    @PostMapping("/login")
    @Operation(summary = "Verify credentials, issue signed JWT, and merge guest cart if X-Session-Id header is present")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> login(
            @RequestHeader(value = "X-Session-Id", required = false) String guestSessionId,
            @Valid @RequestBody LoginRequestDTO request) {
        LoginResponseDTO response = authService.authenticate(request);
        if (StringUtils.hasText(guestSessionId)) {
            cartService.mergeGuestCartIntoUser(guestSessionId, response.getUsername());
        }
        return ResponseEntity.ok(ApiResponse.ok(response.getMessage(), response));
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new customer account, issue signed JWT, and merge guest cart if present")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> register(
            @RequestHeader(value = "X-Session-Id", required = false) String guestSessionId,
            @Valid @RequestBody RegisterRequestDTO request) {
        LoginResponseDTO response = authService.register(request);
        if (StringUtils.hasText(guestSessionId)) {
            cartService.mergeGuestCartIntoUser(guestSessionId, response.getUsername());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response.getMessage(), response));
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user identity and roles")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> me(Authentication authentication) {
        LoginResponseDTO response = authService.getCurrentUser(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
