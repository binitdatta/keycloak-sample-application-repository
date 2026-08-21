package com.keycloak.ecommerce.exception;

/** Thrown for domain-rule failures that map to HTTP 409 Conflict (e.g. insufficient stock, duplicate SKU). */
public class BusinessRuleViolationException extends RuntimeException {
    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
