package com.keycloak.ecommerce.controller;

import com.keycloak.ecommerce.dto.ShipmentCreateRequest;
import com.keycloak.ecommerce.dto.ShipmentDto;
import com.keycloak.ecommerce.service.ShipmentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Shipments")
@SecurityRequirement(name = "bearerAuth")
public class ShipmentController {

    private final ShipmentService shipmentService;

    @GetMapping("/api/v1/orders/{orderId}/shipments")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ShipmentDto> byOrder(@PathVariable Long orderId) {
        return shipmentService.findByOrderId(orderId);
    }

    @PostMapping("/api/v1/orders/{orderId}/shipments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ShipmentDto> create(@PathVariable Long orderId, @Valid @RequestBody ShipmentCreateRequest request) {
        ShipmentDto created = shipmentService.create(orderId, request);
        return ResponseEntity.created(URI.create("/api/v1/shipments/" + created.id())).body(created);
    }

    @PatchMapping("/api/v1/shipments/{id}/ship")
    @PreAuthorize("hasRole('ADMIN')")
    public ShipmentDto markShipped(@PathVariable Long id) {
        return shipmentService.markShipped(id);
    }

    @PatchMapping("/api/v1/shipments/{id}/deliver")
    @PreAuthorize("hasRole('ADMIN')")
    public ShipmentDto markDelivered(@PathVariable Long id) {
        return shipmentService.markDelivered(id);
    }
}
