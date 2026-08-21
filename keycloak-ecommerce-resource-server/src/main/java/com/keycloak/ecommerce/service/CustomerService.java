package com.keycloak.ecommerce.service;

import com.keycloak.ecommerce.dto.*;
import com.keycloak.ecommerce.entity.*;
import com.keycloak.ecommerce.exception.BusinessRuleViolationException;
import com.keycloak.ecommerce.exception.ResourceNotFoundException;
import com.keycloak.ecommerce.mapper.EntityMapper;
import com.keycloak.ecommerce.repository.AddressRepository;
import com.keycloak.ecommerce.repository.CartRepository;
import com.keycloak.ecommerce.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final EntityMapper mapper;

    public Page<CustomerDto> findAll(Pageable pageable) {
        return customerRepository.findAll(pageable).map(mapper::toDto);
    }

    public CustomerDto findById(Long id) {
        return mapper.toDto(getOrThrow(id));
    }

    /** Resolves the domain Customer for the currently authenticated Keycloak principal (JWT "sub" claim). */
    public CustomerDto findBySubject(String keycloakSubject) {
        Customer customer = customerRepository.findByKeycloakSubject(keycloakSubject)
                .orElseThrow(() -> new ResourceNotFoundException("No customer profile linked to this identity yet"));
        return mapper.toDto(customer);
    }

    @Transactional
    public CustomerDto create(CustomerCreateRequest req) {
        if (customerRepository.existsByEmail(req.email())) {
            throw new BusinessRuleViolationException("A customer with email '" + req.email() + "' already exists");
        }
        Customer customer = Customer.builder()
                .keycloakSubject(req.keycloakSubject())
                .email(req.email())
                .firstName(req.firstName())
                .lastName(req.lastName())
                .phone(req.phone())
                .status(CustomerStatus.ACTIVE)
                .build();

        CustomerProfile profile = CustomerProfile.builder()
                .customer(customer)
                .loyaltyPoints(0)
                .marketingOptIn(false)
                .preferredLocale("en-US")
                .build();
        customer.setProfile(profile);

        Customer saved = customerRepository.save(customer);

        // Every customer gets exactly one active cart (One-to-One).
        Cart cart = Cart.builder().customer(saved).status(CartStatus.ACTIVE).currencyCode("USD").build();
        cartRepository.save(cart);
        saved.setCart(cart);

        return mapper.toDto(saved);
    }

    @Transactional
    public AddressDto addAddress(Long customerId, AddressCreateRequest req) {
        Customer customer = getOrThrow(customerId);
        Address address = Address.builder()
                .customer(customer)
                .addressType(AddressType.valueOf(req.addressType().toUpperCase()))
                .line1(req.line1())
                .line2(req.line2())
                .city(req.city())
                .stateProvince(req.stateProvince())
                .postalCode(req.postalCode())
                .countryCode(req.countryCode().toUpperCase())
                .isDefault(req.isDefault())
                .build();
        Address saved = addressRepository.save(address);
        return mapper.toDto(saved);
    }

    private Customer getOrThrow(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Customer", id));
    }
}
