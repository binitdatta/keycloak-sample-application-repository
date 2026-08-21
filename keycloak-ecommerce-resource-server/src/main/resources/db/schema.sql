-- ============================================================================
-- keycloak_ecommerce : Production-grade MySQL 8 schema
-- Run manually by the DBA. Spring/Hibernate is configured with
-- ddl-auto=validate and spring.sql.init.mode=never — it will NEVER create,
-- alter, or drop these objects.
--
--   mysql -u root -p < schema.sql
--   mysql -u root -p keycloak_ecommerce < seed-data.sql
-- ============================================================================

CREATE DATABASE IF NOT EXISTS keycloak_ecommerce
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE keycloak_ecommerce;

-- Dedicated application user (least privilege — no DDL grants).
-- Adjust host/password per environment; this is a local-dev convenience.
CREATE USER IF NOT EXISTS 'keycloak_app'@'%' IDENTIFIED BY 'ChangeMe123!';
GRANT SELECT, INSERT, UPDATE, DELETE ON keycloak_ecommerce.* TO 'keycloak_app'@'%';
FLUSH PRIVILEGES;

SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================================
-- CATEGORIES  (self-referencing One-to-Many: parent -> children)
-- ============================================================================
DROP TABLE IF EXISTS categories;
CREATE TABLE categories (
    id              BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    parent_id       BIGINT UNSIGNED  NULL,
    name            VARCHAR(120)     NOT NULL,
    slug            VARCHAR(140)     NOT NULL,
    description     VARCHAR(1000)    NULL,
    is_active       TINYINT(1)       NOT NULL DEFAULT 1,
    created_at      DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version         INT UNSIGNED     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_categories_slug (slug),
    KEY idx_categories_parent (parent_id),
    CONSTRAINT fk_categories_parent
        FOREIGN KEY (parent_id) REFERENCES categories (id)
        ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- PRODUCTS  (Many-to-One -> categories)
-- ============================================================================
DROP TABLE IF EXISTS products;
CREATE TABLE products (
    id              BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    category_id     BIGINT UNSIGNED  NOT NULL,
    sku             VARCHAR(64)      NOT NULL,
    name            VARCHAR(200)     NOT NULL,
    description     TEXT             NULL,
    price           DECIMAL(12,2)    NOT NULL,
    currency_code   CHAR(3)          NOT NULL DEFAULT 'USD',
    stock_quantity  INT              NOT NULL DEFAULT 0,
    reorder_level   INT              NOT NULL DEFAULT 10,
    status          VARCHAR(20)      NOT NULL DEFAULT 'ACTIVE',
    weight_kg       DECIMAL(8,3)     NULL,
    created_at      DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version         INT UNSIGNED     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_products_sku (sku),
    KEY idx_products_category (category_id),
    KEY idx_products_status (status),
    KEY idx_products_name (name),
    CONSTRAINT fk_products_category
        FOREIGN KEY (category_id) REFERENCES categories (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_products_price_nonneg CHECK (price >= 0),
    CONSTRAINT chk_products_stock_nonneg CHECK (stock_quantity >= 0),
    CONSTRAINT chk_products_status
        CHECK (status IN ('ACTIVE','DISCONTINUED','OUT_OF_STOCK','DRAFT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- PRODUCT_IMAGES  (One-to-Many: product -> images)
-- ============================================================================
DROP TABLE IF EXISTS product_images;
CREATE TABLE product_images (
    id              BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    product_id      BIGINT UNSIGNED  NOT NULL,
    url             VARCHAR(500)     NOT NULL,
    alt_text        VARCHAR(200)     NULL,
    sort_order      INT              NOT NULL DEFAULT 0,
    is_primary      TINYINT(1)       NOT NULL DEFAULT 0,
    created_at      DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_product_images_product (product_id),
    CONSTRAINT fk_product_images_product
        FOREIGN KEY (product_id) REFERENCES products (id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- TAGS  +  PRODUCT_TAGS  (Many-to-Many: products <-> tags)
-- ============================================================================
DROP TABLE IF EXISTS tags;
CREATE TABLE tags (
    id              BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    name            VARCHAR(80)      NOT NULL,
    slug            VARCHAR(100)     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_tags_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS product_tags;
CREATE TABLE product_tags (
    product_id      BIGINT UNSIGNED  NOT NULL,
    tag_id          BIGINT UNSIGNED  NOT NULL,
    PRIMARY KEY (product_id, tag_id),
    KEY idx_product_tags_tag (tag_id),
    CONSTRAINT fk_product_tags_product
        FOREIGN KEY (product_id) REFERENCES products (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_product_tags_tag
        FOREIGN KEY (tag_id) REFERENCES tags (id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- CUSTOMERS  (identity bridged to Keycloak subject)
-- ============================================================================
DROP TABLE IF EXISTS customers;
CREATE TABLE customers (
    id                  BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    keycloak_subject    VARCHAR(36)      NOT NULL COMMENT 'Keycloak user "sub" claim (UUID)',
    email               VARCHAR(255)     NOT NULL,
    first_name          VARCHAR(100)     NOT NULL,
    last_name           VARCHAR(100)     NOT NULL,
    phone               VARCHAR(30)      NULL,
    status              VARCHAR(20)      NOT NULL DEFAULT 'ACTIVE',
    created_at          DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version             INT UNSIGNED     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_customers_keycloak_subject (keycloak_subject),
    UNIQUE KEY uk_customers_email (email),
    CONSTRAINT chk_customers_status CHECK (status IN ('ACTIVE','SUSPENDED','CLOSED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- CUSTOMER_PROFILES  (One-to-One: customer <-> profile)
-- ============================================================================
DROP TABLE IF EXISTS customer_profiles;
CREATE TABLE customer_profiles (
    id                  BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    customer_id         BIGINT UNSIGNED  NOT NULL,
    date_of_birth       DATE             NULL,
    loyalty_points      INT              NOT NULL DEFAULT 0,
    marketing_opt_in    TINYINT(1)       NOT NULL DEFAULT 0,
    preferred_locale    VARCHAR(10)      NOT NULL DEFAULT 'en-US',
    created_at          DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_customer_profiles_customer (customer_id),
    CONSTRAINT fk_customer_profiles_customer
        FOREIGN KEY (customer_id) REFERENCES customers (id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- ADDRESSES  (One-to-Many: customer -> addresses)
-- ============================================================================
DROP TABLE IF EXISTS addresses;
CREATE TABLE addresses (
    id              BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    customer_id     BIGINT UNSIGNED  NOT NULL,
    address_type    VARCHAR(20)      NOT NULL,
    line1           VARCHAR(200)     NOT NULL,
    line2           VARCHAR(200)     NULL,
    city            VARCHAR(120)     NOT NULL,
    state_province  VARCHAR(120)     NULL,
    postal_code     VARCHAR(20)      NOT NULL,
    country_code    CHAR(2)          NOT NULL,
    is_default      TINYINT(1)       NOT NULL DEFAULT 0,
    created_at      DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_addresses_customer (customer_id),
    CONSTRAINT fk_addresses_customer
        FOREIGN KEY (customer_id) REFERENCES customers (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_addresses_type CHECK (address_type IN ('BILLING','SHIPPING'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- CARTS  (One-to-One: customer <-> active cart)
-- ============================================================================
DROP TABLE IF EXISTS carts;
CREATE TABLE carts (
    id              BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    customer_id     BIGINT UNSIGNED  NOT NULL,
    status          VARCHAR(20)      NOT NULL DEFAULT 'ACTIVE',
    currency_code   CHAR(3)          NOT NULL DEFAULT 'USD',
    created_at      DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version         INT UNSIGNED     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_carts_customer (customer_id),
    CONSTRAINT fk_carts_customer
        FOREIGN KEY (customer_id) REFERENCES customers (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_carts_status CHECK (status IN ('ACTIVE','CHECKED_OUT','ABANDONED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- CART_ITEMS  (Many-to-One -> cart, Many-to-One -> product)
-- ============================================================================
DROP TABLE IF EXISTS cart_items;
CREATE TABLE cart_items (
    id                      BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    cart_id                 BIGINT UNSIGNED  NOT NULL,
    product_id              BIGINT UNSIGNED  NOT NULL,
    quantity                INT              NOT NULL,
    unit_price_snapshot     DECIMAL(12,2)    NOT NULL,
    created_at              DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_cart_items_cart_product (cart_id, product_id),
    KEY idx_cart_items_product (product_id),
    CONSTRAINT fk_cart_items_cart
        FOREIGN KEY (cart_id) REFERENCES carts (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_cart_items_product
        FOREIGN KEY (product_id) REFERENCES products (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_cart_items_qty_positive CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- ORDERS  (Many-to-One -> customer; One-to-Many -> order_items, shipments)
-- ============================================================================
DROP TABLE IF EXISTS orders;
CREATE TABLE orders (
    id                      BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    order_number            VARCHAR(40)      NOT NULL,
    customer_id             BIGINT UNSIGNED  NOT NULL,
    billing_address_id      BIGINT UNSIGNED  NOT NULL,
    shipping_address_id     BIGINT UNSIGNED  NOT NULL,
    status                  VARCHAR(20)      NOT NULL DEFAULT 'PENDING',
    subtotal                DECIMAL(12,2)    NOT NULL,
    tax_amount              DECIMAL(12,2)    NOT NULL DEFAULT 0,
    shipping_amount         DECIMAL(12,2)    NOT NULL DEFAULT 0,
    total_amount            DECIMAL(12,2)    NOT NULL,
    currency_code           CHAR(3)          NOT NULL DEFAULT 'USD',
    placed_at               DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version                 INT UNSIGNED     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_orders_order_number (order_number),
    KEY idx_orders_customer (customer_id),
    KEY idx_orders_status (status),
    KEY idx_orders_billing_address (billing_address_id),
    KEY idx_orders_shipping_address (shipping_address_id),
    CONSTRAINT fk_orders_customer
        FOREIGN KEY (customer_id) REFERENCES customers (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_orders_billing_address
        FOREIGN KEY (billing_address_id) REFERENCES addresses (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_orders_shipping_address
        FOREIGN KEY (shipping_address_id) REFERENCES addresses (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_orders_status CHECK (
        status IN ('PENDING','CONFIRMED','PAID','FULFILLING','SHIPPED','DELIVERED','CANCELLED','REFUNDED')
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- ORDER_ITEMS  (Many-to-One -> order, Many-to-One -> product)
-- ============================================================================
DROP TABLE IF EXISTS order_items;
CREATE TABLE order_items (
    id              BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    order_id        BIGINT UNSIGNED  NOT NULL,
    product_id      BIGINT UNSIGNED  NOT NULL,
    product_name_snapshot  VARCHAR(200) NOT NULL,
    quantity        INT              NOT NULL,
    unit_price      DECIMAL(12,2)    NOT NULL,
    line_total      DECIMAL(12,2)    NOT NULL,
    PRIMARY KEY (id),
    KEY idx_order_items_order (order_id),
    KEY idx_order_items_product (product_id),
    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id) REFERENCES orders (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_order_items_product
        FOREIGN KEY (product_id) REFERENCES products (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_order_items_qty_positive CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- PAYMENTS  (One-to-One: order <-> payment)
-- ============================================================================
DROP TABLE IF EXISTS payments;
CREATE TABLE payments (
    id                  BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    order_id            BIGINT UNSIGNED  NOT NULL,
    provider            VARCHAR(40)      NOT NULL,
    payment_method      VARCHAR(30)      NOT NULL,
    status              VARCHAR(20)      NOT NULL DEFAULT 'PENDING',
    amount              DECIMAL(12,2)    NOT NULL,
    currency_code       CHAR(3)          NOT NULL DEFAULT 'USD',
    transaction_ref     VARCHAR(100)     NULL,
    authorized_at       DATETIME(6)      NULL,
    captured_at         DATETIME(6)      NULL,
    created_at          DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_payments_order (order_id),
    CONSTRAINT fk_payments_order
        FOREIGN KEY (order_id) REFERENCES orders (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_payments_status
        CHECK (status IN ('PENDING','AUTHORIZED','CAPTURED','FAILED','REFUNDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SHIPMENTS  (One-to-Many: order -> shipments, supports partial shipment)
-- ============================================================================
DROP TABLE IF EXISTS shipments;
CREATE TABLE shipments (
    id                  BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    order_id            BIGINT UNSIGNED  NOT NULL,
    address_id          BIGINT UNSIGNED  NOT NULL,
    carrier             VARCHAR(60)      NOT NULL,
    tracking_number     VARCHAR(100)     NULL,
    status              VARCHAR(20)      NOT NULL DEFAULT 'PREPARING',
    shipped_at          DATETIME(6)      NULL,
    delivered_at        DATETIME(6)      NULL,
    created_at          DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_shipments_order (order_id),
    KEY idx_shipments_address (address_id),
    CONSTRAINT fk_shipments_order
        FOREIGN KEY (order_id) REFERENCES orders (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_shipments_address
        FOREIGN KEY (address_id) REFERENCES addresses (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_shipments_status
        CHECK (status IN ('PREPARING','SHIPPED','IN_TRANSIT','DELIVERED','RETURNED','LOST'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- CHECKOUTS  (One-to-One: cart <-> checkout, One-to-One: checkout <-> order)
-- ============================================================================
DROP TABLE IF EXISTS checkouts;
CREATE TABLE checkouts (
    id                  BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    cart_id             BIGINT UNSIGNED  NOT NULL,
    customer_id         BIGINT UNSIGNED  NOT NULL,
    order_id            BIGINT UNSIGNED  NULL,
    status              VARCHAR(20)      NOT NULL DEFAULT 'STARTED',
    payment_method      VARCHAR(30)      NULL,
    idempotency_key     VARCHAR(80)      NOT NULL,
    started_at          DATETIME(6)      NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    completed_at        DATETIME(6)      NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_checkouts_cart (cart_id),
    UNIQUE KEY uk_checkouts_order (order_id),
    UNIQUE KEY uk_checkouts_idempotency_key (idempotency_key),
    KEY idx_checkouts_customer (customer_id),
    CONSTRAINT fk_checkouts_cart
        FOREIGN KEY (cart_id) REFERENCES carts (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_checkouts_customer
        FOREIGN KEY (customer_id) REFERENCES customers (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_checkouts_order
        FOREIGN KEY (order_id) REFERENCES orders (id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_checkouts_status
        CHECK (status IN ('STARTED','ADDRESS_SELECTED','PAYMENT_PENDING','COMPLETED','FAILED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
