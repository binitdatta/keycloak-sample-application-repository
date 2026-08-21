package com.keycloak.ecommerce.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ShipmentCreateRequest(
        @NotNull Long addressId,
        @NotBlank String carrier,
        String trackingNumber
) {}
