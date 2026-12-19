package com.commerce.controller;

import com.commerce.dto.ApiResponse;
import com.commerce.dto.ProfileDTO;
import com.commerce.dto.UpdateProfileRequestDTO;
import com.commerce.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
@Tag(name = "Profile", description = "Authenticated customer profile API")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    @Operation(summary = "Get current customer profile")
    public ResponseEntity<ApiResponse<ProfileDTO>> getProfile(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(profileService.getProfile(authentication.getName())));
    }

    @PutMapping
    @Operation(summary = "Update current customer profile")
    public ResponseEntity<ApiResponse<ProfileDTO>> updateProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequestDTO request) {
        ProfileDTO updated = profileService.updateProfile(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", updated));
    }
}
