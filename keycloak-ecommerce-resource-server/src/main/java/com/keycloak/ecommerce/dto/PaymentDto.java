package com.keycloak.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentDto(
        Long id,
        String provider,
        String paymentMethod,
        String status,
        BigDecimal amount,
        String currencyCode,
        String transactionRef,
        LocalDateTime authorizedAt,
        LocalDateTime capturedAt
) {}
