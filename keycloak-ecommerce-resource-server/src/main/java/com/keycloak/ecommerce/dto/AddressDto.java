package com.keycloak.ecommerce.dto;

public record AddressDto(
        Long id,
        String addressType,
        String line1,
        String line2,
        String city,
        String stateProvince,
        String postalCode,
        String countryCode,
        boolean isDefault
) {}
