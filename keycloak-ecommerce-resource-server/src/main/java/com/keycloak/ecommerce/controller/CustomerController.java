package com.keycloak.ecommerce.controller;

import com.keycloak.ecommerce.dto.AddressCreateRequest;
import com.keycloak.ecommerce.dto.AddressDto;
import com.keycloak.ecommerce.dto.CustomerCreateRequest;
import com.keycloak.ecommerce.dto.CustomerDto;
import com.keycloak.ecommerce.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

/**
 * Every endpoint here requires a Bearer JWT (see SecurityConfig: /api/v1/** -> CUSTOMER or ADMIN).
 * The "me" endpoints resolve the domain Customer from the JWT "sub" claim, so a customer
 * can only ever act on their own record without an explicit id in the URL.
 */
@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Tag(name = "Customers")
@SecurityRequirement(name = "bearerAuth")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all customers (ADMIN only)")
    public Page<CustomerDto> findAll(@PageableDefault(size = 20) Pageable pageable) {
        return customerService.findAll(pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CustomerDto findById(@PathVariable Long id) {
        return customerService.findById(id);
    }

    @GetMapping("/me")
    @Operation(summary = "Resolve the current caller's own customer record from their Keycloak identity")
    public CustomerDto me(@AuthenticationPrincipal Jwt jwt) {
        return customerService.findBySubject(jwt.getSubject());
    }

    @PostMapping
    @Operation(summary = "Provision a domain Customer for a Keycloak-authenticated identity (first login / self-service signup)")
    public ResponseEntity<CustomerDto> create(@Valid @RequestBody CustomerCreateRequest request) {
        CustomerDto created = customerService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/customers/" + created.id())).body(created);
    }

    @PostMapping("/{id}/addresses")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AddressDto> addAddress(@PathVariable Long id, @Valid @RequestBody AddressCreateRequest request) {
        AddressDto created = customerService.addAddress(id, request);
        return ResponseEntity.created(URI.create("/api/v1/customers/" + id + "/addresses/" + created.id())).body(created);
    }
}
