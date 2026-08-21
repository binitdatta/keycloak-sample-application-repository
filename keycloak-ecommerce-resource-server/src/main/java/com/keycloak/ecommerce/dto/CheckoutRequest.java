package com.keycloak.ecommerce.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(
        @NotNull Long billingAddressId,
        @NotNull Long shippingAddressId,
        @NotBlank String paymentMethod,
        @NotBlank String idempotencyKey
) {}
