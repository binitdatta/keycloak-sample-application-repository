package com.keycloak.ecommerce.mapper;

import com.keycloak.ecommerce.dto.*;
import com.keycloak.ecommerce.entity.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Hand-written entity <-> DTO mapping. Kept as plain, dependency-free Java
 * (no annotation-processing mapper framework) so the build has fewer moving
 * parts and every mapping decision is explicit and reviewable.
 */
@Component
public class EntityMapper {

    // ---- Category ---------------------------------------------------------
    public CategoryDto toDto(Category c) {
        return new CategoryDto(
                c.getId(),
                c.getParent() != null ? c.getParent().getId() : null,
                c.getName(),
                c.getSlug(),
                c.getDescription(),
                Boolean.TRUE.equals(c.getActive())
        );
    }

    // ---- Tag ----------------------------------------------------------------
    public TagDto toDto(Tag t) {
        return new TagDto(t.getId(), t.getName(), t.getSlug());
    }

    // ---- ProductImage ---------------------------------------------------
    public ProductImageDto toDto(ProductImage img) {
        return new ProductImageDto(
                img.getId(), img.getUrl(), img.getAltText(),
                img.getSortOrder(), Boolean.TRUE.equals(img.getPrimary())
        );
    }

    // ---- Product ----------------------------------------------------------
    public ProductDto toDto(Product p) {
        List<ProductImageDto> images = p.getImages().stream().map(this::toDto).collect(Collectors.toList());
        Set<TagDto> tags = p.getTags().stream().map(this::toDto).collect(Collectors.toSet());
        return new ProductDto(
                p.getId(),
                p.getCategory().getId(),
                p.getCategory().getName(),
                p.getSku(),
                p.getName(),
                p.getDescription(),
                p.getPrice(),
                p.getCurrencyCode(),
                p.getStockQuantity(),
                p.getReorderLevel(),
                p.getStatus().name(),
                p.getWeightKg(),
                images,
                tags,
                p.getVersion(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }

    // ---- Address ------------------------------------------------------------
    public AddressDto toDto(Address a) {
        return new AddressDto(
                a.getId(), a.getAddressType().name(), a.getLine1(), a.getLine2(),
                a.getCity(), a.getStateProvince(), a.getPostalCode(), a.getCountryCode(),
                Boolean.TRUE.equals(a.getIsDefault())
        );
    }

    // ---- CustomerProfile ------------------------------------------------
    public CustomerProfileDto toDto(CustomerProfile p) {
        if (p == null) return null;
        return new CustomerProfileDto(
                p.getDateOfBirth(), p.getLoyaltyPoints(),
                Boolean.TRUE.equals(p.getMarketingOptIn()), p.getPreferredLocale()
        );
    }

    // ---- Customer -----------------------------------------------------------
    public CustomerDto toDto(Customer c) {
        List<AddressDto> addresses = c.getAddresses().stream().map(this::toDto).collect(Collectors.toList());
        return new CustomerDto(
                c.getId(), c.getKeycloakSubject(), c.getEmail(), c.getFirstName(), c.getLastName(),
                c.getPhone(), c.getStatus().name(), toDto(c.getProfile()), addresses, c.getCreatedAt()
        );
    }

    // ---- CartItem / Cart ------------------------------------------------
    public CartItemDto toDto(CartItem ci) {
        return new CartItemDto(
                ci.getId(), ci.getProduct().getId(), ci.getProduct().getName(), ci.getProduct().getSku(),
                ci.getQuantity(), ci.getUnitPriceSnapshot(), ci.lineTotal()
        );
    }

    public CartDto toDto(Cart cart) {
        List<CartItemDto> items = cart.getItems().stream().map(this::toDto).collect(Collectors.toList());
        BigDecimal total = items.stream()
                .map(CartItemDto::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartDto(
                cart.getId(), cart.getCustomer().getId(), cart.getStatus().name(), cart.getCurrencyCode(),
                items, total, cart.getVersion(), cart.getUpdatedAt()
        );
    }

    // ---- OrderItem / Payment / Shipment / Order --------------------------
    public OrderItemDto toDto(OrderItem oi) {
        return new OrderItemDto(
                oi.getId(), oi.getProduct().getId(), oi.getProductNameSnapshot(),
                oi.getQuantity(), oi.getUnitPrice(), oi.getLineTotal()
        );
    }

    public PaymentDto toDto(Payment p) {
        if (p == null) return null;
        return new PaymentDto(
                p.getId(), p.getProvider(), p.getPaymentMethod(), p.getStatus().name(),
                p.getAmount(), p.getCurrencyCode(), p.getTransactionRef(), p.getAuthorizedAt(), p.getCapturedAt()
        );
    }

    public ShipmentDto toDto(Shipment s) {
        return new ShipmentDto(
                s.getId(), s.getOrder().getId(), s.getAddress().getId(), s.getCarrier(),
                s.getTrackingNumber(), s.getStatus().name(), s.getShippedAt(), s.getDeliveredAt()
        );
    }

    public OrderDto toDto(Order o) {
        List<OrderItemDto> items = o.getItems().stream().map(this::toDto).collect(Collectors.toList());
        List<ShipmentDto> shipments = o.getShipments().stream().map(this::toDto).collect(Collectors.toList());
        return new OrderDto(
                o.getId(), o.getOrderNumber(), o.getCustomer().getId(),
                toDto(o.getBillingAddress()), toDto(o.getShippingAddress()),
                o.getStatus().name(), o.getSubtotal(), o.getTaxAmount(), o.getShippingAmount(), o.getTotalAmount(),
                o.getCurrencyCode(), items, shipments, toDto(o.getPayment()),
                o.getVersion(), o.getPlacedAt(), o.getUpdatedAt()
        );
    }

    // ---- Checkout -----------------------------------------------------------
    public CheckoutDto toDto(Checkout c) {
        return new CheckoutDto(
                c.getId(), c.getCart().getId(), c.getCustomer().getId(),
                c.getOrder() != null ? c.getOrder().getId() : null,
                c.getStatus().name(), c.getPaymentMethod(), c.getIdempotencyKey(),
                c.getStartedAt(), c.getCompletedAt()
        );
    }
}
