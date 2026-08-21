package com.keycloak.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderDto(
        Long id,
        String orderNumber,
        Long customerId,
        AddressDto billingAddress,
        AddressDto shippingAddress,
        String status,
        BigDecimal subtotal,
        BigDecimal taxAmount,
        BigDecimal shippingAmount,
        BigDecimal totalAmount,
        String currencyCode,
        List<OrderItemDto> items,
        List<ShipmentDto> shipments,
        PaymentDto payment,
        Integer version,
        LocalDateTime placedAt,
        LocalDateTime updatedAt
) {}
