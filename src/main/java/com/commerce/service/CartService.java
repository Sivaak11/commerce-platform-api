package com.commerce.service;

import com.commerce.domain.entity.ProductVariant;
import com.commerce.domain.entity.ShoppingCart;
import com.commerce.domain.entity.ShoppingCartItem;
import com.commerce.domain.entity.StorefrontProduct;
import com.commerce.dto.AddToCartRequestDTO;
import com.commerce.dto.CartDetailsDTO;
import com.commerce.dto.CartItemDTO;
import com.commerce.exception.BadRequestException;
import com.commerce.exception.ConflictException;
import com.commerce.exception.ResourceNotFoundException;
import com.commerce.repository.InventoryItemRepository;
import com.commerce.repository.ProductPriceRepository;
import com.commerce.repository.ProductVariantRepository;
import com.commerce.repository.ShoppingCartRepository;
import com.commerce.repository.StorefrontProductRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class CartService {

    private static final int MAX_ITEM_QTY = 50;
    private static final long REDIS_CART_TTL_DAYS = 7;
    private static final String CURRENCY = "INR";

    private final ShoppingCartRepository shoppingCartRepository;
    private final StorefrontProductRepository storefrontProductRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductPriceRepository productPriceRepository;
    private final InventoryItemRepository inventoryItemRepository;

    @Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;

    public record CartItemKey(String productId, String variantProductId, String color, String size) {
        public static CartItemKey of(String productId, String variantProductId, String color, String size) {
            return new CartItemKey(
                    normalize(productId),
                    normalize(variantProductId),
                    normalize(color),
                    normalize(size));
        }

        private static String normalize(String v) {
            return v == null ? "" : v.trim().toUpperCase(Locale.ROOT);
        }
    }

    public record CartIdentity(String cartId, String ownerType, String username, String guestSessionId) {}

    public CartService(ShoppingCartRepository shoppingCartRepository,
                       StorefrontProductRepository storefrontProductRepository,
                       ProductVariantRepository productVariantRepository,
                       ProductPriceRepository productPriceRepository,
                       InventoryItemRepository inventoryItemRepository) {
        this.shoppingCartRepository = shoppingCartRepository;
        this.storefrontProductRepository = storefrontProductRepository;
        this.productVariantRepository = productVariantRepository;
        this.productPriceRepository = productPriceRepository;
        this.inventoryItemRepository = inventoryItemRepository;
    }

    public static CartIdentity resolveIdentity(String username, String guestSessionId) {
        if (StringUtils.hasText(username)) {
            return new CartIdentity("user:" + username.trim(), "USER", username.trim(), null);
        }
        String sid = StringUtils.hasText(guestSessionId) ? guestSessionId.trim() : "anonymous";
        return new CartIdentity("guest:" + sid, "GUEST", null, sid);
    }

    @Transactional
    public CartDetailsDTO addToCart(CartIdentity identity, AddToCartRequestDTO req) {
        if (req == null || !StringUtils.hasText(req.getProductId())) {
            throw new BadRequestException("Product ID is required");
        }
        int qtyToAdd = req.getQuantity();
        if (qtyToAdd <= 0 || qtyToAdd > MAX_ITEM_QTY) {
            throw new BadRequestException("Quantity must be between 1 and " + MAX_ITEM_QTY);
        }

        ResolvedProductVariant resolved = resolveAuthoritativeProduct(
                req.getProductId().trim(),
                req.getVariantProductId(),
                req.getColor(),
                req.getSize());

        ShoppingCart cart = getOrCreateCart(identity);
        CartItemKey targetKey = CartItemKey.of(
                resolved.parent.getProductId(),
                resolved.variant != null ? resolved.variant.getVariantProductId() : "",
                resolved.color,
                resolved.size);

        Optional<ShoppingCartItem> existingOpt = cart.getItems().stream()
                .filter(i -> CartItemKey.of(i.getProductId(), i.getVariantProductId(), i.getColor(), i.getSize()).equals(targetKey))
                .findFirst();

        OffsetDateTime now = OffsetDateTime.now();
        if (existingOpt.isPresent()) {
            ShoppingCartItem item = existingOpt.get();
            int nextQty = item.getQuantity() + qtyToAdd;
            if (nextQty > MAX_ITEM_QTY) {
                throw new BadRequestException("Cart quantity per variant cannot exceed " + MAX_ITEM_QTY);
            }
            if (resolved.availableStock < nextQty) {
                throw new ConflictException("Only " + resolved.availableStock + " unit(s) available in stock");
            }
            item.setQuantity(nextQty);
            item.setUnitPrice(resolved.unitPrice);
            item.setLastUpdatedStamp(now);
        } else {
            if (resolved.availableStock < qtyToAdd) {
                throw new ConflictException("Only " + resolved.availableStock + " unit(s) available in stock");
            }
            ShoppingCartItem newItem = new ShoppingCartItem();
            newItem.setCartItemId(UUID.randomUUID().toString());
            newItem.setCart(cart);
            newItem.setProductId(resolved.parent.getProductId());
            newItem.setVariantProductId(resolved.variant != null ? resolved.variant.getVariantProductId() : null);
            newItem.setColor(resolved.color);
            newItem.setSize(resolved.size);
            newItem.setQuantity(qtyToAdd);
            newItem.setUnitPrice(resolved.unitPrice);
            newItem.setCreatedStamp(now);
            newItem.setLastUpdatedStamp(now);
            cart.getItems().add(newItem);
        }

        cart.setLastUpdatedStamp(now);
        shoppingCartRepository.saveAndFlush(cart);
        CartDetailsDTO details = buildCartDetails(cart, "success", "Successfully added to the cart");
        cacheCart(identity.cartId(), details);
        return details;
    }

    @Transactional(readOnly = true)
    public CartDetailsDTO viewCart(CartIdentity identity) {
        Optional<ShoppingCart> cartOpt = shoppingCartRepository.findById(identity.cartId());
        if (cartOpt.isEmpty()) {
            return emptyCartDetails(identity);
        }
        CartDetailsDTO details = buildCartDetails(cartOpt.get(), "success", "Cart details retrieved successfully");
        cacheCart(identity.cartId(), details);
        return details;
    }

    @Transactional
    public CartDetailsDTO modifyCart(CartIdentity identity,
                                     String productId,
                                     String variantProductId,
                                     String color,
                                     String size,
                                     int newQuantity) {
        if (!StringUtils.hasText(productId)) {
            throw new BadRequestException("Product ID is required");
        }
        if (newQuantity > MAX_ITEM_QTY) {
            throw new BadRequestException("Quantity cannot exceed " + MAX_ITEM_QTY);
        }

        ShoppingCart cart = shoppingCartRepository.findById(identity.cartId()).orElse(null);
        if (cart == null || cart.getItems().isEmpty()) {
            return emptyCartDetails(identity);
        }

        ShoppingCartItem target = findMatchingItem(cart, productId, variantProductId, color, size);
        if (target == null) {
            throw new ResourceNotFoundException("Cart item not found for product: " + productId);
        }

        if (newQuantity <= 0) {
            cart.getItems().remove(target);
        } else {
            int stock = resolveStock(target.getVariantProductId(), target.getProductId());
            if (stock < newQuantity) {
                throw new ConflictException("Only " + stock + " unit(s) available in stock");
            }
            target.setQuantity(newQuantity);
            target.setLastUpdatedStamp(OffsetDateTime.now());
        }

        cart.setLastUpdatedStamp(OffsetDateTime.now());
        shoppingCartRepository.saveAndFlush(cart);
        CartDetailsDTO details = buildCartDetails(cart, "success", "Cart updated successfully");
        cacheCart(identity.cartId(), details);
        return details;
    }

    @Transactional
    public CartDetailsDTO removeCartItem(CartIdentity identity,
                                         String productId,
                                         String variantProductId,
                                         String color,
                                         String size) {
        if (!StringUtils.hasText(productId)) {
            throw new BadRequestException("Product ID is required");
        }
        ShoppingCart cart = shoppingCartRepository.findById(identity.cartId()).orElse(null);
        if (cart == null || cart.getItems().isEmpty()) {
            return emptyCartDetails(identity);
        }

        ShoppingCartItem target = findMatchingItem(cart, productId, variantProductId, color, size);
        if (target != null) {
            cart.getItems().remove(target);
            cart.setLastUpdatedStamp(OffsetDateTime.now());
            shoppingCartRepository.saveAndFlush(cart);
        }

        CartDetailsDTO details = buildCartDetails(cart, "success", "Item removed from cart");
        cacheCart(identity.cartId(), details);
        return details;
    }

    @Transactional
    public CartDetailsDTO clearCart(CartIdentity identity) {
        ShoppingCart cart = shoppingCartRepository.findById(identity.cartId()).orElse(null);
        if (cart != null) {
            cart.getItems().clear();
            cart.setLastUpdatedStamp(OffsetDateTime.now());
            shoppingCartRepository.saveAndFlush(cart);
        }
        evictCartCache(identity.cartId());
        return emptyCartDetails(identity);
    }

    @Transactional
    public CartDetailsDTO mergeGuestCartIntoUser(String guestSessionId, String username) {
        if (!StringUtils.hasText(guestSessionId) || !StringUtils.hasText(username)) {
            return viewCart(resolveIdentity(username, guestSessionId));
        }

        CartIdentity guestId = resolveIdentity(null, guestSessionId);
        CartIdentity userId = resolveIdentity(username, null);

        Optional<ShoppingCart> guestOpt = shoppingCartRepository.findById(guestId.cartId());
        if (guestOpt.isEmpty() || guestOpt.get().getItems().isEmpty()) {
            return viewCart(userId);
        }

        ShoppingCart guestCart = guestOpt.get();
        ShoppingCart userCart = getOrCreateCart(userId);
        OffsetDateTime now = OffsetDateTime.now();

        for (ShoppingCartItem gItem : new ArrayList<>(guestCart.getItems())) {
            CartItemKey key = CartItemKey.of(
                    gItem.getProductId(), gItem.getVariantProductId(), gItem.getColor(), gItem.getSize());
            Optional<ShoppingCartItem> existing = userCart.getItems().stream()
                    .filter(u -> CartItemKey.of(u.getProductId(), u.getVariantProductId(), u.getColor(), u.getSize()).equals(key))
                    .findFirst();

            int stock = resolveStock(gItem.getVariantProductId(), gItem.getProductId());
            if (existing.isPresent()) {
                ShoppingCartItem uItem = existing.get();
                int mergedQty = Math.min(MAX_ITEM_QTY, Math.min(stock, uItem.getQuantity() + gItem.getQuantity()));
                uItem.setQuantity(Math.max(1, mergedQty));
                uItem.setLastUpdatedStamp(now);
            } else {
                ShoppingCartItem copy = new ShoppingCartItem();
                copy.setCartItemId(UUID.randomUUID().toString());
                copy.setCart(userCart);
                copy.setProductId(gItem.getProductId());
                copy.setVariantProductId(gItem.getVariantProductId());
                copy.setColor(gItem.getColor());
                copy.setSize(gItem.getSize());
                copy.setQuantity(Math.min(MAX_ITEM_QTY, Math.max(1, Math.min(stock, gItem.getQuantity()))));
                copy.setUnitPrice(gItem.getUnitPrice());
                copy.setCreatedStamp(now);
                copy.setLastUpdatedStamp(now);
                userCart.getItems().add(copy);
            }
        }

        userCart.setLastUpdatedStamp(now);
        shoppingCartRepository.saveAndFlush(userCart);

        guestCart.getItems().clear();
        shoppingCartRepository.saveAndFlush(guestCart);
        shoppingCartRepository.delete(guestCart);
        evictCartCache(guestId.cartId());

        CartDetailsDTO merged = buildCartDetails(userCart, "success", "Guest cart merged into customer cart");
        cacheCart(userId.cartId(), merged);
        log.info("Merged guest cart {} into user cart {} ({} items)", guestId.cartId(), userId.cartId(), merged.getCartSize());
        return merged;
    }

    private ShoppingCart getOrCreateCart(CartIdentity identity) {
        return shoppingCartRepository.findById(identity.cartId()).orElseGet(() -> {
            ShoppingCart c = new ShoppingCart();
            c.setCartId(identity.cartId());
            c.setOwnerType(identity.ownerType());
            c.setUserLoginId(identity.username());
            c.setGuestSessionId(identity.guestSessionId());
            c.setCurrency(CURRENCY);
            c.setCreatedStamp(OffsetDateTime.now());
            c.setLastUpdatedStamp(OffsetDateTime.now());
            return shoppingCartRepository.save(c);
        });
    }

    private ShoppingCartItem findMatchingItem(ShoppingCart cart,
                                              String productId,
                                              String variantProductId,
                                              String color,
                                              String size) {
        if (StringUtils.hasText(variantProductId)) {
            Optional<ShoppingCartItem> byVariant = cart.getItems().stream()
                    .filter(i -> variantProductId.trim().equalsIgnoreCase(Objects.toString(i.getVariantProductId(), "")))
                    .findFirst();
            if (byVariant.isPresent()) {
                return byVariant.get();
            }
        }
        if (StringUtils.hasText(color) || StringUtils.hasText(size)) {
            String cNorm = color == null ? "" : color.trim();
            String sNorm = size == null ? "" : size.trim();
            Optional<ShoppingCartItem> byAttrs = cart.getItems().stream()
                    .filter(i -> (i.getProductId().equalsIgnoreCase(productId.trim())
                            || productId.trim().equalsIgnoreCase(Objects.toString(i.getVariantProductId(), "")))
                            && (!StringUtils.hasText(cNorm) || Objects.toString(i.getColor(), "").equalsIgnoreCase(cNorm))
                            && (!StringUtils.hasText(sNorm) || Objects.toString(i.getSize(), "").equalsIgnoreCase(sNorm)))
                    .findFirst();
            if (byAttrs.isPresent()) {
                return byAttrs.get();
            }
        }
        return cart.getItems().stream()
                .filter(i -> i.getProductId().equalsIgnoreCase(productId.trim())
                        || productId.trim().equalsIgnoreCase(Objects.toString(i.getVariantProductId(), "")))
                .findFirst()
                .orElse(null);
    }

    private ResolvedProductVariant resolveAuthoritativeProduct(String productIdOrVariantId,
                                                             String explicitVariantId,
                                                             String reqColor,
                                                             String reqSize) {
        ProductVariant variant = null;
        StorefrontProduct parent = storefrontProductRepository.findById(productIdOrVariantId).orElse(null);

        if (parent == null) {
            variant = productVariantRepository.findById(productIdOrVariantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productIdOrVariantId));
            final String parentProductId = variant.getParentProductId();
            parent = storefrontProductRepository.findById(parentProductId)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent product not found: " + parentProductId));
        }

        List<ProductVariant> variants = productVariantRepository
                .findByParentProductIdAndIsActiveTrueOrderByColorAscSizeAsc(parent.getProductId());

        if (StringUtils.hasText(explicitVariantId)) {
            variant = variants.stream()
                    .filter(v -> v.getVariantProductId().equalsIgnoreCase(explicitVariantId.trim()))
                    .findFirst()
                    .orElse(variant);
        }

        if (variant == null && !variants.isEmpty()) {
            String c = reqColor == null ? "" : reqColor.trim();
            String s = reqSize == null ? "" : reqSize.trim();
            variant = variants.stream()
                    .filter(v -> (!StringUtils.hasText(c) || c.equalsIgnoreCase(v.getColor()) || c.equalsIgnoreCase(v.getColorFamily()))
                            && (!StringUtils.hasText(s) || s.equalsIgnoreCase(v.getSize())))
                    .findFirst()
                    .orElseGet(() -> StringUtils.hasText(c)
                            ? variants.stream().filter(v -> c.equalsIgnoreCase(v.getColor())).findFirst().orElse(variants.get(0))
                            : variants.get(0));
        }

        String finalColor = StringUtils.hasText(reqColor)
                ? reqColor.trim()
                : (variant != null && StringUtils.hasText(variant.getColor()) ? variant.getColor() : "Standard");
        String finalSize = StringUtils.hasText(reqSize)
                ? reqSize.trim()
                : (variant != null && StringUtils.hasText(variant.getSize()) ? variant.getSize() : "OS");

        BigDecimal authoritativePrice = null;
        if (variant != null) {
            authoritativePrice = productPriceRepository.findById(variant.getVariantProductId())
                    .map(pp -> pp.getUnitPrice())
                    .orElse(variant.getUnitPrice());
        }
        if (authoritativePrice == null || authoritativePrice.compareTo(BigDecimal.ZERO) <= 0) {
            authoritativePrice = productPriceRepository.findById(parent.getProductId())
                    .map(pp -> pp.getUnitPrice())
                    .orElse(parent.getBasePrice());
        }
        authoritativePrice = authoritativePrice.setScale(2, RoundingMode.HALF_UP);

        int stock = resolveStock(variant != null ? variant.getVariantProductId() : null, parent.getProductId());
        return new ResolvedProductVariant(parent, variant, finalColor, finalSize, authoritativePrice, stock);
    }

    private int resolveStock(String variantProductId, String parentProductId) {
        if (StringUtils.hasText(variantProductId)) {
            var invOpt = inventoryItemRepository.findById(variantProductId);
            if (invOpt.isPresent()) {
                return Math.max(0, invOpt.get().getAvailableQty() - invOpt.get().getReservedQty());
            }
        }
        return inventoryItemRepository.findById(parentProductId)
                .map(inv -> Math.max(0, inv.getAvailableQty() - inv.getReservedQty()))
                .orElse(0);
    }

    private CartDetailsDTO buildCartDetails(ShoppingCart cart, String result, String message) {
        List<ShoppingCartItem> items = cart.getItems();
        Set<String> parentIds = new HashSet<>();
        Set<String> variantIds = new HashSet<>();
        for (ShoppingCartItem i : items) {
            parentIds.add(i.getProductId());
            if (StringUtils.hasText(i.getVariantProductId())) {
                variantIds.add(i.getVariantProductId());
            }
        }

        Map<String, StorefrontProduct> productMap = new HashMap<>();
        if (!parentIds.isEmpty()) {
            storefrontProductRepository.findAllById(parentIds).forEach(p -> productMap.put(p.getProductId(), p));
        }
        Map<String, ProductVariant> variantMap = new HashMap<>();
        if (!variantIds.isEmpty()) {
            productVariantRepository.findAllById(variantIds).forEach(v -> variantMap.put(v.getVariantProductId(), v));
        }

        BigDecimal totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        int totalQty = 0;
        List<CartItemDTO> dtoList = new ArrayList<>(items.size());

        for (ShoppingCartItem entity : items) {
            StorefrontProduct sp = productMap.get(entity.getProductId());
            ProductVariant pv = StringUtils.hasText(entity.getVariantProductId())
                    ? variantMap.get(entity.getVariantProductId()) : null;

            BigDecimal unitPrice = entity.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineSub = unitPrice.multiply(BigDecimal.valueOf(entity.getQuantity())).setScale(2, RoundingMode.HALF_UP);
            totalAmount = totalAmount.add(lineSub);
            totalQty += entity.getQuantity();

            String pName = sp != null ? sp.getProductName() : "Product #" + entity.getProductId();
            String brand = sp != null ? sp.getBrandName() : "ApexWear";
            String img = pv != null && StringUtils.hasText(pv.getMediumImageUrl())
                    ? pv.getMediumImageUrl()
                    : (sp != null ? sp.getPrimaryImageUrl() : "");

            String priceStr = formatInr(unitPrice);
            String subStr = formatInr(lineSub);

            dtoList.add(CartItemDTO.builder()
                    .productId(entity.getProductId())
                    .variantProductId(entity.getVariantProductId())
                    .productName(pName)
                    .name(pName)
                    .brandName(brand)
                    .imageUrl(img)
                    .color(entity.getColor())
                    .size(entity.getSize())
                    .quantity(entity.getQuantity())
                    .unitPrice(unitPrice.doubleValue())
                    .currency(CURRENCY)
                    .stockQty(resolveStock(entity.getVariantProductId(), entity.getProductId()))
                    .basePrice(priceStr)
                    .displayPrice(priceStr)
                    .itemSubTotal(subStr)
                    .itemDisplaySubTotal(subStr)
                    .build());
        }

        String formattedTotal = formatInr(totalAmount);
        return CartDetailsDTO.builder()
                .result(result)
                .responseMessage(message)
                .ownerType(cart.getOwnerType())
                .currency(CURRENCY)
                .cartSize(dtoList.size())
                .totalQuantity(totalQty)
                .numericTotal(totalAmount.doubleValue())
                .grandTotal(formattedTotal)
                .displayGrandTotal(formattedTotal)
                .subtotal(formattedTotal)
                .displaySubTotal(formattedTotal)
                .totalShipping(formatInr(BigDecimal.ZERO))
                .totalSalestax(formatInr(BigDecimal.ZERO))
                .cartItems(dtoList)
                .cartList(dtoList)
                .build();
    }

    private CartDetailsDTO emptyCartDetails(CartIdentity identity) {
        String zero = formatInr(BigDecimal.ZERO);
        return CartDetailsDTO.builder()
                .result("success")
                .responseMessage("Cart is empty")
                .ownerType(identity.ownerType())
                .currency(CURRENCY)
                .cartSize(0)
                .totalQuantity(0)
                .numericTotal(0.0)
                .grandTotal(zero)
                .displayGrandTotal(zero)
                .subtotal(zero)
                .displaySubTotal(zero)
                .totalShipping(zero)
                .totalSalestax(zero)
                .cartItems(new ArrayList<>())
                .cartList(new ArrayList<>())
                .build();
    }

    private static String formatInr(BigDecimal amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return "\u20B9" + nf.format(amount.setScale(2, RoundingMode.HALF_UP));
    }

    private void cacheCart(String cartKey, CartDetailsDTO details) {
        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set("cart:" + cartKey, details, REDIS_CART_TTL_DAYS, TimeUnit.DAYS);
            } catch (Exception ex) {
                log.debug("Redis cart cache skipped: {}", ex.getMessage());
            }
        }
    }

    private void evictCartCache(String cartKey) {
        if (redisTemplate != null) {
            try {
                redisTemplate.delete("cart:" + cartKey);
            } catch (Exception ex) {
                log.debug("Redis cart eviction skipped: {}", ex.getMessage());
            }
        }
    }

    private record ResolvedProductVariant(
            StorefrontProduct parent,
            ProductVariant variant,
            String color,
            String size,
            BigDecimal unitPrice,
            int availableStock) {}
}
