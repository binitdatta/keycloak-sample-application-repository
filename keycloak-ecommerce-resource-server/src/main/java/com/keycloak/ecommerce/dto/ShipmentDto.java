package com.keycloak.ecommerce.dto;

import java.time.LocalDateTime;

public record ShipmentDto(
        Long id,
        Long orderId,
        Long addressId,
        String carrier,
        String trackingNumber,
        String status,
        LocalDateTime shippedAt,
        LocalDateTime deliveredAt
) {}
