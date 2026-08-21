-- ============================================================================
-- keycloak_ecommerce seed data
--   mysql -u root -p keycloak_ecommerce < seed-data.sql
-- ============================================================================
USE keycloak_ecommerce;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE checkouts;
TRUNCATE TABLE shipments;
TRUNCATE TABLE payments;
TRUNCATE TABLE order_items;
TRUNCATE TABLE orders;
TRUNCATE TABLE cart_items;
TRUNCATE TABLE carts;
TRUNCATE TABLE addresses;
TRUNCATE TABLE customer_profiles;
TRUNCATE TABLE customers;
TRUNCATE TABLE product_tags;
TRUNCATE TABLE tags;
TRUNCATE TABLE product_images;
TRUNCATE TABLE products;
TRUNCATE TABLE categories;
SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- CATEGORIES (hierarchy: top-level + sub-categories)
-- ----------------------------------------------------------------------------
INSERT INTO categories (id, parent_id, name, slug, description, is_active) VALUES
 (1, NULL, 'Electronics',       'electronics',        'Consumer electronics and gadgets', 1),
 (2, NULL, 'Home & Kitchen',    'home-kitchen',        'Household and kitchen goods', 1),
 (3, NULL, 'Sporting Goods',    'sporting-goods',       'Fitness and outdoor equipment', 1),
 (4, 1,    'Laptops',           'laptops',              'Notebooks and ultrabooks', 1),
 (5, 1,    'Audio',             'audio',                'Headphones and speakers', 1),
 (6, 2,    'Cookware',          'cookware',             'Pots, pans, and bakeware', 1),
 (7, 3,    'Cycling',           'cycling',              'Bikes and cycling accessories', 1);

-- ----------------------------------------------------------------------------
-- PRODUCTS
-- ----------------------------------------------------------------------------
INSERT INTO products (id, category_id, sku, name, description, price, currency_code, stock_quantity, reorder_level, status, weight_kg) VALUES
 (1, 4, 'LAP-NB14-BLK', 'NovaBook 14" Ultrabook',        '14-inch ultrabook, 16GB RAM, 512GB SSD, all-day battery.', 1299.00, 'USD', 42, 10, 'ACTIVE', 1.250),
 (2, 4, 'LAP-NB16-SLV', 'NovaBook 16" Pro',              '16-inch creator laptop, 32GB RAM, 1TB SSD, dedicated GPU.', 2199.00, 'USD', 18, 5, 'ACTIVE', 1.900),
 (3, 5, 'AUD-WH100-BLK', 'AeroSound WH-100 Headphones',   'Over-ear active noise-cancelling wireless headphones.', 249.99, 'USD', 120, 25, 'ACTIVE', 0.290),
 (4, 5, 'AUD-SPK50-WHT', 'AeroSound SPK-50 Smart Speaker','Wi-Fi + Bluetooth smart speaker with voice assistant.', 129.50, 'USD', 75, 20, 'ACTIVE', 1.100),
 (5, 6, 'CKW-PANSET-10', '10-Piece Non-Stick Cookware Set','Complete non-stick cookware set with tempered glass lids.', 189.99, 'USD', 60, 15, 'ACTIVE', 8.500),
 (6, 6, 'CKW-DUTCH-6Q', 'Enamel Dutch Oven 6-Quart',      'Cast-iron enamel dutch oven, oven-safe to 500F.', 89.00, 'USD', 55, 10, 'ACTIVE', 5.400),
 (7, 7, 'CYC-ROAD-56', 'Velocity Road Bike 56cm',         'Aluminum frame road bike with carbon fork, 21-speed.', 899.00, 'USD', 12, 3, 'ACTIVE', 9.800),
 (8, 7, 'CYC-HLMT-M',  'AeroShell Cycling Helmet (M)',    'Lightweight MIPS-certified cycling helmet, medium.', 74.99, 'USD', 200, 40, 'ACTIVE', 0.310),
 (9, 4, 'LAP-NB13-GLD', 'NovaBook 13" Air',               '13-inch fanless ultrabook, 8GB RAM, 256GB SSD.', 999.00, 'USD', 0, 10, 'OUT_OF_STOCK', 1.050),
 (10, 3, 'SPT-YOGA-MAT', 'FlexFit Premium Yoga Mat',      'Extra-thick eco-friendly yoga mat with carrying strap.', 39.99, 'USD', 300, 50, 'ACTIVE', 1.400);

-- Product images (One product -> Many images)
INSERT INTO product_images (product_id, url, alt_text, sort_order, is_primary) VALUES
 (1, 'https://cdn.keycloak-ecommerce.example/products/lap-nb14-1.jpg', 'NovaBook 14 front view', 0, 1),
 (1, 'https://cdn.keycloak-ecommerce.example/products/lap-nb14-2.jpg', 'NovaBook 14 side view', 1, 0),
 (2, 'https://cdn.keycloak-ecommerce.example/products/lap-nb16-1.jpg', 'NovaBook 16 Pro open', 0, 1),
 (3, 'https://cdn.keycloak-ecommerce.example/products/aud-wh100-1.jpg', 'WH-100 headphones', 0, 1),
 (3, 'https://cdn.keycloak-ecommerce.example/products/aud-wh100-2.jpg', 'WH-100 case', 1, 0),
 (4, 'https://cdn.keycloak-ecommerce.example/products/aud-spk50-1.jpg', 'SPK-50 smart speaker', 0, 1),
 (5, 'https://cdn.keycloak-ecommerce.example/products/ckw-panset-1.jpg', 'Cookware set laid out', 0, 1),
 (6, 'https://cdn.keycloak-ecommerce.example/products/ckw-dutch-1.jpg', 'Dutch oven on stovetop', 0, 1),
 (7, 'https://cdn.keycloak-ecommerce.example/products/cyc-road-1.jpg', 'Velocity road bike', 0, 1),
 (8, 'https://cdn.keycloak-ecommerce.example/products/cyc-hlmt-1.jpg', 'AeroShell helmet', 0, 1),
 (10,'https://cdn.keycloak-ecommerce.example/products/spt-yoga-1.jpg', 'Yoga mat rolled up', 0, 1);

-- ----------------------------------------------------------------------------
-- TAGS + PRODUCT_TAGS (Many-to-Many)
-- ----------------------------------------------------------------------------
INSERT INTO tags (id, name, slug) VALUES
 (1, 'Best Seller',   'best-seller'),
 (2, 'New Arrival',   'new-arrival'),
 (3, 'Eco-Friendly',  'eco-friendly'),
 (4, 'Premium',       'premium'),
 (5, 'Clearance',     'clearance');

INSERT INTO product_tags (product_id, tag_id) VALUES
 (1, 1), (1, 2),
 (2, 4), (2, 2),
 (3, 1), (3, 4),
 (4, 2),
 (5, 3),
 (6, 4),
 (7, 4), (7, 1),
 (8, 1),
 (9, 5),
 (10, 3), (10, 1);

-- ----------------------------------------------------------------------------
-- CUSTOMERS (keycloak_subject matches "sub" claims of seeded Keycloak users)
-- ----------------------------------------------------------------------------
INSERT INTO customers (id, keycloak_subject, email, first_name, last_name, phone, status) VALUES
 (1, '11111111-1111-1111-1111-111111111111', 'alice.nguyen@example.com', 'Alice',  'Nguyen',  '+1-555-0101', 'ACTIVE'),
 (2, '22222222-2222-2222-2222-222222222222', 'brian.oconnor@example.com','Brian',  'O''Connor','+1-555-0102', 'ACTIVE'),
 (3, '33333333-3333-3333-3333-333333333333', 'carla.mendes@example.com', 'Carla',  'Mendes',  '+1-555-0103', 'ACTIVE'),
 (4, '44444444-4444-4444-4444-444444444444', 'devon.patel@example.com',  'Devon',  'Patel',   '+1-555-0104', 'SUSPENDED');

-- Customer profiles (One-to-One)
INSERT INTO customer_profiles (customer_id, date_of_birth, loyalty_points, marketing_opt_in, preferred_locale) VALUES
 (1, '1990-04-12', 1250, 1, 'en-US'),
 (2, '1985-11-03',  340, 0, 'en-US'),
 (3, '1993-07-22',  980, 1, 'pt-BR'),
 (4, '1978-02-18',    0, 0, 'en-US');

-- ----------------------------------------------------------------------------
-- ADDRESSES (One-to-Many: customer -> addresses)
-- ----------------------------------------------------------------------------
INSERT INTO addresses (id, customer_id, address_type, line1, line2, city, state_province, postal_code, country_code, is_default) VALUES
 (1, 1, 'SHIPPING', '221B Baker Street', NULL,        'Ashburn',  'VA', '20147', 'US', 1),
 (2, 1, 'BILLING',  '221B Baker Street', NULL,        'Ashburn',  'VA', '20147', 'US', 1),
 (3, 2, 'SHIPPING', '742 Evergreen Terrace', 'Apt 3',  'Chicago',  'IL', '60601', 'US', 1),
 (4, 2, 'BILLING',  '742 Evergreen Terrace', 'Apt 3',  'Chicago',  'IL', '60601', 'US', 1),
 (5, 3, 'SHIPPING', 'Rua das Flores 100',    NULL,     'Sao Paulo','SP', '01310-000', 'BR', 1),
 (6, 3, 'BILLING',  'Rua das Flores 100',    NULL,     'Sao Paulo','SP', '01310-000', 'BR', 1),
 (7, 4, 'SHIPPING', '10 Downing St',         NULL,     'Austin',   'TX', '73301', 'US', 1);

-- ----------------------------------------------------------------------------
-- CARTS + CART_ITEMS
-- ----------------------------------------------------------------------------
INSERT INTO carts (id, customer_id, status, currency_code) VALUES
 (1, 1, 'ACTIVE', 'USD'),
 (2, 2, 'ACTIVE', 'USD'),
 (3, 3, 'CHECKED_OUT', 'USD');

INSERT INTO cart_items (cart_id, product_id, quantity, unit_price_snapshot) VALUES
 (1, 3, 1, 249.99),
 (1, 10, 2, 39.99),
 (2, 7, 1, 899.00),
 (2, 8, 1, 74.99);

-- ----------------------------------------------------------------------------
-- ORDERS + ORDER_ITEMS  (Carla's checked-out cart became this order)
-- ----------------------------------------------------------------------------
INSERT INTO orders (id, order_number, customer_id, billing_address_id, shipping_address_id, status,
                     subtotal, tax_amount, shipping_amount, total_amount, currency_code, placed_at) VALUES
 (1, 'ORD-2026-000001', 3, 6, 5, 'DELIVERED', 189.99, 15.20, 9.99, 215.18, 'USD', '2026-07-01 14:22:00'),
 (2, 'ORD-2026-000002', 1, 2, 1, 'SHIPPED',   1299.00, 103.92, 0.00, 1402.92, 'USD', '2026-08-05 09:10:00'),
 (3, 'ORD-2026-000003', 2, 4, 3, 'PENDING',   974.98, 78.00, 12.50, 1065.48, 'USD', '2026-08-15 18:45:00');

INSERT INTO order_items (order_id, product_id, product_name_snapshot, quantity, unit_price, line_total) VALUES
 (1, 5, '10-Piece Non-Stick Cookware Set', 1, 189.99, 189.99),
 (2, 1, 'NovaBook 14" Ultrabook', 1, 1299.00, 1299.00),
 (3, 8, 'AeroShell Cycling Helmet (M)', 1, 74.99, 74.99),
 (3, 10,'FlexFit Premium Yoga Mat', 2, 39.99, 79.98),
 (3, 3, 'AeroSound WH-100 Headphones', 3, 249.99, 749.97);

-- Wait: keep order 3 subtotal consistent with items -> recompute not needed for seed demo purposes,
-- values above are illustrative; adjust below to match line items exactly.
UPDATE orders SET subtotal = 904.94, total_amount = 995.44 WHERE id = 3;

-- ----------------------------------------------------------------------------
-- PAYMENTS (One-to-One: order <-> payment)
-- ----------------------------------------------------------------------------
INSERT INTO payments (order_id, provider, payment_method, status, amount, currency_code, transaction_ref, authorized_at, captured_at) VALUES
 (1, 'STRIPE', 'CARD', 'CAPTURED', 215.18, 'USD', 'ch_1PabcXYZ001', '2026-07-01 14:22:30', '2026-07-01 14:22:31'),
 (2, 'STRIPE', 'CARD', 'CAPTURED', 1402.92,'USD', 'ch_1PabcXYZ002', '2026-08-05 09:10:22', '2026-08-05 09:10:23');
-- Order 3 has no payment yet (still PENDING) -- demonstrates optional 1:1 (no row).

-- ----------------------------------------------------------------------------
-- SHIPMENTS (One-to-Many: order -> shipments)
-- ----------------------------------------------------------------------------
INSERT INTO shipments (order_id, address_id, carrier, tracking_number, status, shipped_at, delivered_at) VALUES
 (1, 5, 'FEDEX', '1Z9999FX00100', 'DELIVERED', '2026-07-02 08:00:00', '2026-07-05 16:32:00'),
 (2, 1, 'UPS',   '1Z9999UP00200', 'IN_TRANSIT', '2026-08-06 07:15:00', NULL);

-- ----------------------------------------------------------------------------
-- CHECKOUTS (One-to-One: cart <-> checkout, One-to-One: checkout <-> order)
-- ----------------------------------------------------------------------------
INSERT INTO checkouts (cart_id, customer_id, order_id, status, payment_method, idempotency_key, started_at, completed_at) VALUES
 (3, 3, 1, 'COMPLETED', 'CARD', 'idem-carla-0001-checkout', '2026-07-01 14:20:00', '2026-07-01 14:22:31');

SET FOREIGN_KEY_CHECKS = 1;
