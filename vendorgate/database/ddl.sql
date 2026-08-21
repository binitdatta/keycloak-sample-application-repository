-- =============================================================================
-- VendorGate - MySQL 8 Schema DDL
-- Owned by the DBA. The application connects with ddl-auto=validate-equivalent
-- semantics: SQLAlchemy models map to this schema but never create/alter it.
-- Run as a privileged migration user; the app's runtime user should only be
-- granted SELECT/INSERT/UPDATE/DELETE on these tables (see GRANTS section).
-- =============================================================================

CREATE DATABASE IF NOT EXISTS vendorgate
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE vendorgate;

-- -----------------------------------------------------------------------------
-- vendors: the external companies onboarded into the portal
-- -----------------------------------------------------------------------------
CREATE TABLE vendors (
    vendor_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    vendor_code    CHAR(10)        NOT NULL COMMENT 'Business-facing short code, e.g. VEND000042',
    legal_name     VARCHAR(200)    NOT NULL,
    status         VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE'
                       COMMENT 'ACTIVE, SUSPENDED, OFFBOARDED',
    created_at     DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
                       ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (vendor_id),
    UNIQUE KEY uq_vendors_vendor_code (vendor_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -----------------------------------------------------------------------------
-- vendor_contacts: individual portal users, one row per Keycloak identity.
-- keycloak_subject is the OIDC "sub" claim (UUID) — the durable identity key.
-- -----------------------------------------------------------------------------
CREATE TABLE vendor_contacts (
    contact_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    vendor_id          BIGINT UNSIGNED NOT NULL,
    keycloak_subject   CHAR(36)        NOT NULL COMMENT 'OIDC sub claim (UUID)',
    email              VARCHAR(255)    NOT NULL,
    full_name          VARCHAR(150)    NOT NULL,
    portal_role        VARCHAR(30)     NOT NULL DEFAULT 'vendor_user'
                            COMMENT 'vendor_admin, vendor_user, portal_viewer',
    is_active          TINYINT(1)      NOT NULL DEFAULT 1,
    created_at         DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    last_login_at      DATETIME(6)     NULL,
    PRIMARY KEY (contact_id),
    UNIQUE KEY uq_contacts_keycloak_subject (keycloak_subject),
    KEY idx_contacts_vendor_id (vendor_id),
    CONSTRAINT fk_contacts_vendor
        FOREIGN KEY (vendor_id) REFERENCES vendors (vendor_id)
        ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -----------------------------------------------------------------------------
-- purchase_orders: POs issued to a vendor
-- -----------------------------------------------------------------------------
CREATE TABLE purchase_orders (
    po_id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    po_number       CHAR(12)        NOT NULL,
    vendor_id       BIGINT UNSIGNED NOT NULL,
    description     VARCHAR(500)    NOT NULL,
    total_amount    DECIMAL(14,2)   NOT NULL,
    status          VARCHAR(20)     NOT NULL DEFAULT 'OPEN'
                        COMMENT 'OPEN, PARTIALLY_INVOICED, CLOSED, CANCELLED',
    issued_date     DATE            NOT NULL,
    created_at      DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (po_id),
    UNIQUE KEY uq_po_number (po_number),
    KEY idx_po_vendor_id (vendor_id),
    CONSTRAINT fk_po_vendor
        FOREIGN KEY (vendor_id) REFERENCES vendors (vendor_id)
        ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -----------------------------------------------------------------------------
-- invoices: vendor-submitted invoices against a PO
-- -----------------------------------------------------------------------------
CREATE TABLE invoices (
    invoice_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    invoice_number   CHAR(12)        NOT NULL,
    po_id            BIGINT UNSIGNED NOT NULL,
    vendor_id        BIGINT UNSIGNED NOT NULL,
    amount           DECIMAL(14,2)   NOT NULL,
    status           VARCHAR(20)     NOT NULL DEFAULT 'SUBMITTED'
                         COMMENT 'SUBMITTED, APPROVED, PAID, REJECTED',
    submitted_at     DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    paid_at          DATETIME(6)     NULL,
    PRIMARY KEY (invoice_id),
    UNIQUE KEY uq_invoice_number (invoice_number),
    KEY idx_invoices_po_id (po_id),
    KEY idx_invoices_vendor_id (vendor_id),
    CONSTRAINT fk_invoices_po
        FOREIGN KEY (po_id) REFERENCES purchase_orders (po_id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_invoices_vendor
        FOREIGN KEY (vendor_id) REFERENCES vendors (vendor_id)
        ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -----------------------------------------------------------------------------
-- audit_log: append-only record of authentication and access events
-- -----------------------------------------------------------------------------
CREATE TABLE audit_log (
    audit_id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    keycloak_subject   CHAR(36)        NULL,
    event_type         VARCHAR(40)     NOT NULL
                            COMMENT 'LOGIN_SUCCESS, LOGIN_FAILURE, LOGOUT, ACCESS_DENIED, ...',
    event_detail       VARCHAR(500)    NULL,
    ip_address         VARCHAR(45)     NULL,
    created_at         DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (audit_id),
    KEY idx_audit_subject (keycloak_subject),
    KEY idx_audit_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -----------------------------------------------------------------------------
-- GRANTS: least-privilege runtime user (create the login separately with a
-- strong, vaulted password; this only grants table privileges)
-- -----------------------------------------------------------------------------
-- CREATE USER 'vendorgate_app'@'%' IDENTIFIED BY '<vaulted-password>';
GRANT SELECT, INSERT, UPDATE, DELETE ON vendorgate.vendors          TO 'vendorgate_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON vendorgate.vendor_contacts  TO 'vendorgate_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON vendorgate.purchase_orders  TO 'vendorgate_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON vendorgate.invoices         TO 'vendorgate_app'@'%';
GRANT SELECT, INSERT             ON vendorgate.audit_log            TO 'vendorgate_app'@'%';
-- Explicitly no CREATE/ALTER/DROP for the app user (schema is DBA-owned).
FLUSH PRIVILEGES;
