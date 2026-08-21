package com.keycloak.ecommerce.dto;

import jakarta.validation.constraints.*;

public record AddressCreateRequest(
        @NotBlank String addressType,   // BILLING | SHIPPING
        @NotBlank @Size(max = 200) String line1,
        @Size(max = 200) String line2,
        @NotBlank @Size(max = 120) String city,
        @Size(max = 120) String stateProvince,
        @NotBlank @Size(max = 20) String postalCode,
        @NotBlank @Size(min = 2, max = 2) String countryCode,
        boolean isDefault
) {}
