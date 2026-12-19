package com.commerce.service;

import com.commerce.domain.entity.CustomerAddress;
import com.commerce.domain.entity.CustomerProfile;
import com.commerce.domain.entity.Order;
import com.commerce.domain.entity.OrderItem;
import com.commerce.domain.entity.OutboxEvent;
import com.commerce.domain.entity.ProductPrice;
import com.commerce.domain.entity.ProductVariant;
import com.commerce.domain.entity.ShoppingCart;
import com.commerce.domain.entity.ShoppingCartItem;
import com.commerce.domain.entity.StorefrontProduct;
import com.commerce.domain.entity.UserLogin;
import com.commerce.dto.CheckoutRequestDTO;
import com.commerce.dto.OrderDTO;
import com.commerce.dto.OrderItemDTO;
import com.commerce.exception.BadRequestException;
import com.commerce.exception.ConflictException;
import com.commerce.exception.ResourceNotFoundException;
import com.commerce.kafka.OrderPlacedEvent;
import com.commerce.redis.RedisLockService;
import com.commerce.repository.CustomerProfileRepository;
import com.commerce.repository.InventoryItemRepository;
import com.commerce.repository.OrderItemRepository;
import com.commerce.repository.OrderRepository;
import com.commerce.repository.OutboxEventRepository;
import com.commerce.repository.ProductPriceRepository;
import com.commerce.repository.ProductVariantRepository;
import com.commerce.repository.ShoppingCartRepository;
import com.commerce.repository.StorefrontProductRepository;
import com.commerce.repository.UserLoginRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OrderService {

    private static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("1999.00");
    private static final BigDecimal STANDARD_SHIPPING_FEE = new BigDecimal("99.00");
    private static final String CURRENCY = "INR";

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ShoppingCartRepository shoppingCartRepository;
    private final StorefrontProductRepository storefrontProductRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductPriceRepository productPriceRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final UserLoginRepository userLoginRepository;
    private final CustomerProfileRepository customerProfileRepository;
    private final ProfileService profileService;
    private final CartService cartService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    @Autowired(required = false)
    private RedisLockService redisLockService;

    public OrderService(OrderRepository orderRepository,
                        OrderItemRepository orderItemRepository,
                        ShoppingCartRepository shoppingCartRepository,
                        StorefrontProductRepository storefrontProductRepository,
                        ProductVariantRepository productVariantRepository,
                        ProductPriceRepository productPriceRepository,
                        InventoryItemRepository inventoryItemRepository,
                        OutboxEventRepository outboxEventRepository,
                        UserLoginRepository userLoginRepository,
                        CustomerProfileRepository customerProfileRepository,
                        ProfileService profileService,
                        CartService cartService,
                        ObjectMapper objectMapper,
                        PlatformTransactionManager transactionManager) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.shoppingCartRepository = shoppingCartRepository;
        this.storefrontProductRepository = storefrontProductRepository;
        this.productVariantRepository = productVariantRepository;
        this.productPriceRepository = productPriceRepository;
        this.inventoryItemRepository = inventoryItemRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.userLoginRepository = userLoginRepository;
        this.customerProfileRepository = customerProfileRepository;
        this.profileService = profileService;
        this.cartService = cartService;
        this.objectMapper = objectMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public OrderDTO placeOrder(String username, CheckoutRequestDTO request) {
        CheckoutRequestDTO safeReq = request != null ? request : new CheckoutRequestDTO();

        // Determine deterministic lock keys before entering transaction
        String lockKey = "checkout:" + username;
        ShoppingCart cartSnapshot = shoppingCartRepository.findWithItemsByCartId("user:" + username).orElse(null);
        if (cartSnapshot != null && !cartSnapshot.getItems().isEmpty()) {
            List<String> keys = cartSnapshot.getItems().stream()
                    .map(i -> StringUtils.hasText(i.getVariantProductId()) ? i.getVariantProductId() : i.getProductId())
                    .sorted()
                    .distinct()
                    .collect(Collectors.toList());
            lockKey = "inv:" + String.join(",", keys);
        }

        if (redisLockService != null) {
            AtomicReference<OrderDTO> ref = new AtomicReference<>();
            boolean acquired = redisLockService.executeWithLock(lockKey, 5, 15, () ->
                    ref.set(transactionTemplate.execute(status -> placeOrderInTransaction(username, safeReq))));
            if (!acquired) {
                throw new ConflictException("Could not acquire checkout lock; please retry shortly");
            }
            return ref.get();
        }
        return transactionTemplate.execute(status -> placeOrderInTransaction(username, safeReq));
    }

    protected OrderDTO placeOrderInTransaction(String username, CheckoutRequestDTO request) {
        UserLogin user = userLoginRepository.findById(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        String partyId = StringUtils.hasText(user.getPartyId()) ? user.getPartyId() : user.getUserLoginId();

        CartService.CartIdentity cartIdentity = CartService.resolveIdentity(username, null);
        ShoppingCart cart = shoppingCartRepository.findWithItemsByCartId(cartIdentity.cartId())
                .orElseThrow(() -> new BadRequestException("Cannot checkout with an empty cart"));
        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Cannot checkout with an empty cart");
        }

        String paymentMethod = StringUtils.hasText(request.getPaymentMethod())
                ? request.getPaymentMethod().trim().toUpperCase()
                : "RAZORPAY";
        if (!"RAZORPAY".equals(paymentMethod) && !"COD".equals(paymentMethod)) {
            throw new BadRequestException("Unsupported payment method: " + paymentMethod);
        }

        CustomerAddress savedAddr = StringUtils.hasText(request.getAddressId())
                ? profileService.getOwnedAddress(username, request.getAddressId().trim())
                : null;
        Optional<CustomerProfile> profileOpt = customerProfileRepository.findByUserLoginId(username);

        String shipName = firstNonBlank(request.getShippingName(), savedAddr != null ? savedAddr.getFullName() : null);
        String shipEmail = firstNonBlank(request.getShippingEmail(),
                profileOpt.map(CustomerProfile::getEmail).orElse(username.contains("@") ? username : username + "@example.local"));
        String shipPhone = firstNonBlank(request.getShippingPhone(),
                savedAddr != null ? savedAddr.getPhone() : profileOpt.map(CustomerProfile::getPhone).orElse(null));
        String shipLine1 = firstNonBlank(request.getShippingAddressLine1(), savedAddr != null ? savedAddr.getAddressLine1() : null);
        String shipLine2 = firstNonBlank(request.getShippingAddressLine2(), savedAddr != null ? savedAddr.getAddressLine2() : "");
        String shipCity = firstNonBlank(request.getShippingCity(), savedAddr != null ? savedAddr.getCity() : null);
        String shipState = firstNonBlank(request.getShippingState(), savedAddr != null ? savedAddr.getState() : null);
        String shipPostal = firstNonBlank(request.getShippingPostalCode(), savedAddr != null ? savedAddr.getPostalCode() : null);
        String shipCountry = firstNonBlank(request.getShippingCountry(), savedAddr != null ? savedAddr.getCountry() : "India");

        requireField(shipName, "Shipping recipient name is required");
        requireField(shipPhone, "Shipping phone number is required");
        requireField(shipLine1, "Shipping address line 1 is required");
        requireField(shipCity, "Shipping city is required");
        requireField(shipState, "Shipping state is required");
        requireField(shipPostal, "Shipping postal code is required");

        OffsetDateTime now = OffsetDateTime.now();
        String orderId = "ORD-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        List<OrderItem> builtItems = new ArrayList<>();

        // Deterministic SKU ordering minimizes DB row lock deadlocks under concurrent load
        List<ShoppingCartItem> sortedCartItems = new ArrayList<>(cart.getItems());
        sortedCartItems.sort((a, b) -> {
            String ka = StringUtils.hasText(a.getVariantProductId()) ? a.getVariantProductId() : a.getProductId();
            String kb = StringUtils.hasText(b.getVariantProductId()) ? b.getVariantProductId() : b.getProductId();
            return ka.compareTo(kb);
        });

        for (ShoppingCartItem ci : sortedCartItems) {
            StorefrontProduct parent = storefrontProductRepository.findById(ci.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product unavailable: " + ci.getProductId()));
            ProductVariant variant = StringUtils.hasText(ci.getVariantProductId())
                    ? productVariantRepository.findById(ci.getVariantProductId()).orElse(null)
                    : null;

            int qty = ci.getQuantity();
            if (qty <= 0) {
                throw new BadRequestException("Invalid item quantity");
            }

            decrementStockAtomically(parent, variant, qty, now);

            BigDecimal unitPrice = resolveAuthoritativeUnitPrice(parent, variant);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);

            OrderItem oi = new OrderItem();
            oi.setOrderItemId("OI-" + UUID.randomUUID().toString().replace("-", "").substring(0, 14).toUpperCase());
            oi.setProductId(parent.getProductId());
            oi.setVariantProductId(variant != null ? variant.getVariantProductId() : null);
            oi.setSkuCode(variant != null ? variant.getSkuCode() : parent.getSkuCode());
            oi.setProductName(parent.getProductName());
            oi.setBrandName(parent.getBrandName());
            oi.setColor(variant != null && StringUtils.hasText(variant.getColor()) ? variant.getColor() : ci.getColor());
            oi.setSize(variant != null && StringUtils.hasText(variant.getSize()) ? variant.getSize() : ci.getSize());
            String img = variant != null && StringUtils.hasText(variant.getMediumImageUrl())
                    ? variant.getMediumImageUrl()
                    : parent.getPrimaryImageUrl();
            oi.setImageUrl(img);
            oi.setQuantity(qty);
            oi.setUnitPrice(unitPrice);
            oi.setLineTotal(lineTotal);
            builtItems.add(oi);
        }

        BigDecimal shippingAmount = subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : STANDARD_SHIPPING_FEE;
        BigDecimal taxAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(shippingAmount).add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setUserLoginId(username);
        order.setPartyId(partyId);
        order.setPaymentMethod(paymentMethod);
        if ("COD".equals(paymentMethod)) {
            order.setStatus("CONFIRMED");
            order.setPaymentStatus("COD_PENDING");
        } else {
            order.setStatus("PENDING_PAYMENT");
            order.setPaymentStatus("PENDING");
        }
        order.setCurrency(CURRENCY);
        order.setSubtotal(subtotal);
        order.setTaxAmount(taxAmount);
        order.setShippingAmount(shippingAmount);
        order.setTotalAmount(totalAmount);
        order.setShippingName(shipName.trim());
        order.setShippingEmail(shipEmail.trim());
        order.setShippingPhone(shipPhone.trim());
        order.setShippingAddressLine1(shipLine1.trim());
        order.setShippingAddressLine2(shipLine2 != null ? shipLine2.trim() : "");
        order.setShippingCity(shipCity.trim());
        order.setShippingState(shipState.trim());
        order.setShippingPostalCode(shipPostal.trim());
        order.setShippingCountry(shipCountry.trim());
        order.setCreatedStamp(now);
        order.setLastUpdatedStamp(now);

        for (OrderItem oi : builtItems) {
            order.addItem(oi);
        }

        Order saved = orderRepository.saveAndFlush(order);

        if ("COD".equals(paymentMethod)) {
            writeOutboxEvent(saved, "ORDER_CREATED", "COD:" + saved.getOrderId());
        }

        cartService.clearCart(cartIdentity);
        log.info("Placed orderId={} user={} method={} total={} INR",
                saved.getOrderId(), username, paymentMethod, totalAmount);

        return toOrderDTO(saved, saved.getItems());
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> listOrders(String username, int page, int pageSize) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(pageSize, 1), 50);
        Pageable pageable = PageRequest.of(safePage, safeSize);

        Page<Order> ordersPage = orderRepository.findByUserLoginIdOrderByCreatedStampDesc(username, pageable);
        List<Order> orders = ordersPage.getContent();
        if (orders.isEmpty()) {
            return Page.empty(pageable);
        }

        List<String> orderIds = orders.stream().map(Order::getOrderId).collect(Collectors.toList());
        Map<String, List<OrderItem>> itemsByOrder = orderItemRepository.findByOrderOrderIdIn(orderIds).stream()
                .collect(Collectors.groupingBy(oi -> oi.getOrder().getOrderId()));

        return ordersPage.map(o -> toOrderDTO(o, itemsByOrder.getOrDefault(o.getOrderId(), Collections.emptyList())));
    }

    @Transactional(readOnly = true)
    public OrderDTO getOrderDetails(String username, String orderId) {
        Order order = orderRepository.findWithItemsByOrderIdAndUserLoginId(orderId, username)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        return toOrderDTO(order, order.getItems());
    }

    @Transactional
    public OrderDTO cancelOrder(String username, String orderId) {
        Order order = orderRepository.findWithItemsByOrderIdAndUserLoginId(orderId, username)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if ("CANCELLED".equalsIgnoreCase(order.getStatus())) {
            return toOrderDTO(order, order.getItems());
        }
        if (!"PENDING_PAYMENT".equalsIgnoreCase(order.getStatus())
                && !"CONFIRMED".equalsIgnoreCase(order.getStatus())) {
            throw new BadRequestException("Order cannot be cancelled in status: " + order.getStatus());
        }

        OffsetDateTime now = OffsetDateTime.now();
        for (OrderItem item : order.getItems()) {
            if (StringUtils.hasText(item.getVariantProductId())) {
                productVariantRepository.restoreVariantStock(item.getVariantProductId(), item.getQuantity());
                inventoryItemRepository.restoreAvailableStock(item.getVariantProductId(), item.getQuantity(), now);
            }
            inventoryItemRepository.restoreAvailableStock(item.getProductId(), item.getQuantity(), now);
            storefrontProductRepository.restoreTotalStock(item.getProductId(), item.getQuantity());
        }

        order.setStatus("CANCELLED");
        if ("PAID".equalsIgnoreCase(order.getPaymentStatus())) {
            order.setPaymentStatus("REFUND_PENDING");
        } else {
            order.setPaymentStatus("CANCELLED");
        }
        order.setLastUpdatedStamp(now);
        Order saved = orderRepository.save(order);
        return toOrderDTO(saved, saved.getItems());
    }

    public void writeOutboxEvent(Order order, String eventType, String paymentRef) {
        try {
            OrderPlacedEvent payloadObj = OrderPlacedEvent.builder()
                    .orderId(order.getOrderId())
                    .userId(order.getUserLoginId())
                    .totalAmount(order.getTotalAmount())
                    .paymentReference(paymentRef)
                    .currency(order.getCurrency())
                    .timestamp(Instant.now())
                    .build();

            OutboxEvent evt = new OutboxEvent();
            evt.setEventId("EVT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
            evt.setAggregateType("ORDER");
            evt.setAggregateId(order.getOrderId());
            evt.setEventType(eventType);
            evt.setPayload(objectMapper.writeValueAsString(payloadObj));
            evt.setPublished(false);
            evt.setCreatedAt(OffsetDateTime.now());
            outboxEventRepository.save(evt);
        } catch (Exception ex) {
            log.warn("Failed to serialize outbox event for orderId={}: {}", order.getOrderId(), ex.getMessage());
        }
    }

    private void decrementStockAtomically(StorefrontProduct parent, ProductVariant variant, int qty, OffsetDateTime now) {
        if (variant != null) {
            int pvRows = productVariantRepository.decrementVariantStock(variant.getVariantProductId(), qty);
            if (pvRows == 0) {
                throw new ConflictException("Insufficient stock for variant SKU " + variant.getSkuCode());
            }
            if (inventoryItemRepository.existsById(variant.getVariantProductId())) {
                int invRows = inventoryItemRepository.decrementAvailableStock(variant.getVariantProductId(), qty, now);
                if (invRows == 0) {
                    throw new ConflictException("Insufficient inventory for variant SKU " + variant.getSkuCode());
                }
            }
            inventoryItemRepository.decrementAvailableStock(parent.getProductId(), qty, now);
            storefrontProductRepository.decrementTotalStock(parent.getProductId(), qty);
        } else {
            if (inventoryItemRepository.existsById(parent.getProductId())) {
                int invRows = inventoryItemRepository.decrementAvailableStock(parent.getProductId(), qty, now);
                if (invRows == 0) {
                    throw new ConflictException("Insufficient inventory for product " + parent.getProductName());
                }
            } else if (parent.getTotalStock() < qty) {
                throw new ConflictException("Insufficient stock for product " + parent.getProductName());
            }
            storefrontProductRepository.decrementTotalStock(parent.getProductId(), qty);
        }
    }

    private BigDecimal resolveAuthoritativeUnitPrice(StorefrontProduct parent, ProductVariant variant) {
        if (variant != null) {
            Optional<ProductPrice> varPrice = productPriceRepository.findById(variant.getVariantProductId());
            if (varPrice.isPresent() && varPrice.get().getUnitPrice() != null) {
                return varPrice.get().getUnitPrice().setScale(2, RoundingMode.HALF_UP);
            }
            if (variant.getUnitPrice() != null) {
                return variant.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
            }
        }
        return productPriceRepository.findById(parent.getProductId())
                .map(ProductPrice::getUnitPrice)
                .orElse(parent.getBasePrice())
                .setScale(2, RoundingMode.HALF_UP);
    }

    private static String firstNonBlank(String primary, String fallback) {
        return StringUtils.hasText(primary) ? primary.trim() : fallback;
    }

    private static void requireField(String val, String message) {
        if (!StringUtils.hasText(val)) {
            throw new BadRequestException(message);
        }
    }

    public static OrderDTO toOrderDTO(Order order, List<OrderItem> items) {
        List<OrderItemDTO> itemDtos = items == null ? Collections.emptyList()
                : items.stream().map(oi -> OrderItemDTO.builder()
                        .orderItemId(oi.getOrderItemId())
                        .productId(oi.getProductId())
                        .variantProductId(oi.getVariantProductId())
                        .skuCode(oi.getSkuCode())
                        .productName(oi.getProductName())
                        .brandName(oi.getBrandName())
                        .color(oi.getColor())
                        .size(oi.getSize())
                        .imageUrl(oi.getImageUrl())
                        .quantity(oi.getQuantity())
                        .unitPrice(oi.getUnitPrice())
                        .lineTotal(oi.getLineTotal())
                        .build()).collect(Collectors.toList());

        return OrderDTO.builder()
                .orderId(order.getOrderId())
                .status(order.getStatus())
                .paymentMethod(order.getPaymentMethod())
                .paymentStatus(order.getPaymentStatus())
                .currency(order.getCurrency())
                .subtotal(order.getSubtotal())
                .taxAmount(order.getTaxAmount())
                .shippingAmount(order.getShippingAmount())
                .totalAmount(order.getTotalAmount())
                .shippingName(order.getShippingName())
                .shippingEmail(order.getShippingEmail())
                .shippingPhone(order.getShippingPhone())
                .shippingAddressLine1(order.getShippingAddressLine1())
                .shippingAddressLine2(order.getShippingAddressLine2())
                .shippingCity(order.getShippingCity())
                .shippingState(order.getShippingState())
                .shippingPostalCode(order.getShippingPostalCode())
                .shippingCountry(order.getShippingCountry())
                .razorpayOrderId(order.getRazorpayOrderId())
                .razorpayPaymentId(order.getRazorpayPaymentId())
                .createdStamp(order.getCreatedStamp())
                .items(itemDtos)
                .build();
    }
}
