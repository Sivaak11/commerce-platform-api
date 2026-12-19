package com.commerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WishlistItemDTO {
    private String wishlistItemId;
    private String productId;
    private String variantProductId;
    private OffsetDateTime createdStamp;
    private ProductDTO product;
}
