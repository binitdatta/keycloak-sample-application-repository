package com.keycloak.ecommerce.service;

import com.keycloak.ecommerce.dto.ShipmentCreateRequest;
import com.keycloak.ecommerce.dto.ShipmentDto;
import com.keycloak.ecommerce.entity.Address;
import com.keycloak.ecommerce.entity.Order;
import com.keycloak.ecommerce.entity.Shipment;
import com.keycloak.ecommerce.entity.ShipmentStatus;
import com.keycloak.ecommerce.exception.BusinessRuleViolationException;
import com.keycloak.ecommerce.exception.ResourceNotFoundException;
import com.keycloak.ecommerce.mapper.EntityMapper;
import com.keycloak.ecommerce.repository.AddressRepository;
import com.keycloak.ecommerce.repository.OrderRepository;
import com.keycloak.ecommerce.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final OrderRepository orderRepository;
    private final AddressRepository addressRepository;
    private final EntityMapper mapper;

    public List<ShipmentDto> findByOrderId(Long orderId) {
        return shipmentRepository.findByOrderId(orderId).stream().map(mapper::toDto).toList();
    }

    @Transactional
    public ShipmentDto create(Long orderId, ShipmentCreateRequest req) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> ResourceNotFoundException.of("Order", orderId));
        Address address = addressRepository.findById(req.addressId())
                .orElseThrow(() -> ResourceNotFoundException.of("Address", req.addressId()));

        Shipment shipment = Shipment.builder()
                .order(order)
                .address(address)
                .carrier(req.carrier())
                .trackingNumber(req.trackingNumber())
                .status(ShipmentStatus.PREPARING)
                .build();
        order.addShipment(shipment);
        return mapper.toDto(shipment);
    }

    @Transactional
    public ShipmentDto markShipped(Long shipmentId) {
        Shipment shipment = getOrThrow(shipmentId);
        if (shipment.getStatus() != ShipmentStatus.PREPARING) {
            throw new BusinessRuleViolationException("Shipment must be PREPARING to be marked SHIPPED (current: " + shipment.getStatus() + ")");
        }
        shipment.setStatus(ShipmentStatus.SHIPPED);
        shipment.setShippedAt(LocalDateTime.now());
        return mapper.toDto(shipment);
    }

    @Transactional
    public ShipmentDto markDelivered(Long shipmentId) {
        Shipment shipment = getOrThrow(shipmentId);
        if (shipment.getStatus() != ShipmentStatus.SHIPPED && shipment.getStatus() != ShipmentStatus.IN_TRANSIT) {
            throw new BusinessRuleViolationException("Shipment must be SHIPPED/IN_TRANSIT to be marked DELIVERED (current: " + shipment.getStatus() + ")");
        }
        shipment.setStatus(ShipmentStatus.DELIVERED);
        shipment.setDeliveredAt(LocalDateTime.now());
        return mapper.toDto(shipment);
    }

    private Shipment getOrThrow(Long id) {
        return shipmentRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Shipment", id));
    }
}
