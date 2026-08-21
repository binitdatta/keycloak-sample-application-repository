package com.keycloak.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CartDto(
        Long id,
        Long customerId,
        String status,
        String currencyCode,
        List<CartItemDto> items,
        BigDecimal cartTotal,
        Integer version,
        LocalDateTime updatedAt
) {}
