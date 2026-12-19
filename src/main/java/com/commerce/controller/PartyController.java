package com.commerce.controller;

import com.commerce.dto.ApiResponse;
import com.commerce.dto.PartyDTO;
import com.commerce.exception.ResourceNotFoundException;
import com.commerce.repository.UserLoginRepository;
import com.commerce.service.PartyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/parties")
@RequiredArgsConstructor
@Tag(name = "Parties", description = "Endpoints for managing party and customer entities")
public class PartyController {

    private final PartyService partyService;
    private final UserLoginRepository userLoginRepository;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get list of parties with pagination and optional status filter (Admin only)")
    public ResponseEntity<ApiResponse<Page<PartyDTO>>> listParties(
            @RequestParam(required = false) String statusId,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<PartyDTO> page = partyService.getAllParties(statusId, pageable);
        return ResponseEntity.ok(ApiResponse.ok(page));
    }

    @GetMapping("/{partyId}")
    @Operation(summary = "Get party details by party ID (owner or Admin)")
    public ResponseEntity<ApiResponse<PartyDTO>> getPartyById(
            @PathVariable String partyId,
            Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!isAdmin) {
            String userPartyId = userLoginRepository.findById(authentication.getName())
                    .map(u -> u.getPartyId())
                    .orElse("");
            if (!partyId.equals(userPartyId)) {
                throw new AccessDeniedException("Cannot access another customer's party record");
            }
        }
        PartyDTO dto = partyService.getPartyById(partyId)
                .orElseThrow(() -> new ResourceNotFoundException("Party not found with id: " + partyId));
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }
}
