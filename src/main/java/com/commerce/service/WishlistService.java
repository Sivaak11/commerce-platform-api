package com.commerce.service;

import com.commerce.domain.entity.ProductVariant;
import com.commerce.domain.entity.UserLogin;
import com.commerce.domain.entity.WishlistItem;
import com.commerce.dto.AddToWishlistRequestDTO;
import com.commerce.dto.ProductDTO;
import com.commerce.dto.WishlistItemDTO;
import com.commerce.exception.ResourceNotFoundException;
import com.commerce.repository.ProductVariantRepository;
import com.commerce.repository.StorefrontProductRepository;
import com.commerce.repository.UserLoginRepository;
import com.commerce.repository.WishlistItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WishlistService {

    private final WishlistItemRepository wishlistItemRepository;
    private final UserLoginRepository userLoginRepository;
    private final StorefrontProductRepository storefrontProductRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductService productService;

    @Transactional(readOnly = true)
    public List<WishlistItemDTO> getWishlist(String username) {
        List<WishlistItem> items = wishlistItemRepository.findByUserLoginIdOrderByCreatedStampDesc(username);
        if (items.isEmpty()) {
            return List.of();
        }
        List<String> productIds = items.stream()
                .map(WishlistItem::getProductId)
                .distinct()
                .collect(Collectors.toList());
        Map<String, ProductDTO> productCards = productService.getProductCardsByIds(productIds);

        return items.stream()
                .filter(w -> productCards.containsKey(w.getProductId()))
                .map(w -> WishlistItemDTO.builder()
                        .wishlistItemId(w.getWishlistItemId())
                        .productId(w.getProductId())
                        .variantProductId(w.getVariantProductId())
                        .createdStamp(w.getCreatedStamp())
                        .product(productCards.get(w.getProductId()))
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public List<WishlistItemDTO> addToWishlist(String username, AddToWishlistRequestDTO request) {
        UserLogin user = userLoginRepository.findById(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        String rawId = request.getProductId().trim();
        String resolvedParentId = rawId;
        String resolvedVariantId = StringUtils.hasText(request.getVariantProductId())
                ? request.getVariantProductId().trim()
                : null;

        if (!storefrontProductRepository.existsById(rawId)) {
            ProductVariant variant = productVariantRepository.findById(rawId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + rawId));
            resolvedParentId = variant.getParentProductId();
            if (resolvedVariantId == null) {
                resolvedVariantId = variant.getVariantProductId();
            }
        }

        String partyId = StringUtils.hasText(user.getPartyId()) ? user.getPartyId() : user.getUserLoginId();
        WishlistItem item = wishlistItemRepository.findByUserLoginIdAndProductId(username, resolvedParentId)
                .orElse(null);

        if (item == null) {
            item = new WishlistItem();
            item.setWishlistItemId("WISH_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
            item.setUserLoginId(username);
            item.setPartyId(partyId);
            item.setProductId(resolvedParentId);
            item.setVariantProductId(resolvedVariantId);
            item.setCreatedStamp(OffsetDateTime.now());
            wishlistItemRepository.save(item);
        } else if (StringUtils.hasText(resolvedVariantId) && !resolvedVariantId.equals(item.getVariantProductId())) {
            item.setVariantProductId(resolvedVariantId);
            wishlistItemRepository.save(item);
        }

        return getWishlist(username);
    }

    @Transactional
    public List<WishlistItemDTO> removeFromWishlist(String username, String productIdOrVariantId) {
        String rawId = productIdOrVariantId.trim();
        Optional<WishlistItem> itemOpt = wishlistItemRepository.findByUserLoginIdAndProductId(username, rawId);
        if (itemOpt.isEmpty()) {
            Optional<ProductVariant> variantOpt = productVariantRepository.findById(rawId);
            if (variantOpt.isPresent()) {
                itemOpt = wishlistItemRepository.findByUserLoginIdAndProductId(
                        username, variantOpt.get().getParentProductId());
            }
        }
        itemOpt.ifPresent(wishlistItemRepository::delete);
        return getWishlist(username);
    }
}
