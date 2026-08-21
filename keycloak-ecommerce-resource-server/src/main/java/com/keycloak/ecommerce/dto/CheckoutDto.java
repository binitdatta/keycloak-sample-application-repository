package com.keycloak.ecommerce.dto;

import java.time.LocalDateTime;

public record CheckoutDto(
        Long id,
        Long cartId,
        Long customerId,
        Long orderId,
        String status,
        String paymentMethod,
        String idempotencyKey,
        LocalDateTime startedAt,
        LocalDateTime completedAt
) {}
