package com.commerce.controller;

import com.commerce.dto.AddressDTO;
import com.commerce.dto.AddressRequestDTO;
import com.commerce.dto.ApiResponse;
import com.commerce.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/addresses")
@RequiredArgsConstructor
@Tag(name = "Addresses", description = "Authenticated customer address book API")
public class AddressController {

    private final ProfileService profileService;

    @GetMapping
    @Operation(summary = "List saved addresses for current customer")
    public ResponseEntity<ApiResponse<List<AddressDTO>>> listAddresses(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(profileService.listAddresses(authentication.getName())));
    }

    @PostMapping
    @Operation(summary = "Add a new shipping address")
    public ResponseEntity<ApiResponse<AddressDTO>> addAddress(
            Authentication authentication,
            @Valid @RequestBody AddressRequestDTO request) {
        AddressDTO created = profileService.addAddress(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Address saved", created));
    }

    @PutMapping("/{addressId}")
    @Operation(summary = "Update an existing shipping address owned by current customer")
    public ResponseEntity<ApiResponse<AddressDTO>> updateAddress(
            Authentication authentication,
            @PathVariable String addressId,
            @Valid @RequestBody AddressRequestDTO request) {
        AddressDTO updated = profileService.updateAddress(authentication.getName(), addressId, request);
        return ResponseEntity.ok(ApiResponse.ok("Address updated", updated));
    }

    @PatchMapping("/{addressId}/default")
    @PostMapping("/{addressId}/default")
    @Operation(summary = "Set an address as default")
    public ResponseEntity<ApiResponse<List<AddressDTO>>> setDefaultAddress(
            Authentication authentication,
            @PathVariable String addressId) {
        List<AddressDTO> addresses = profileService.setDefaultAddress(authentication.getName(), addressId);
        return ResponseEntity.ok(ApiResponse.ok("Default address updated", addresses));
    }

    @DeleteMapping("/{addressId}")
    @Operation(summary = "Delete an address owned by current customer")
    public ResponseEntity<ApiResponse<List<AddressDTO>>> deleteAddress(
            Authentication authentication,
            @PathVariable String addressId) {
        List<AddressDTO> remaining = profileService.deleteAddress(authentication.getName(), addressId);
        return ResponseEntity.ok(ApiResponse.ok("Address deleted", remaining));
    }
}
