-- =============================================================================
-- VendorGate - Seed data for local / dev environments
-- keycloak_subject values below MUST match the "sub" claim of the matching
-- users provisioned in keycloak/vendorgate-realm.json.
-- =============================================================================
USE vendorgate;

INSERT INTO vendors (vendor_id, vendor_code, legal_name, status) VALUES
    (1, 'VEND000001', 'Nimbus Industrial Supply LLC', 'ACTIVE'),
    (2, 'VEND000002', 'BlueRiver Logistics Inc.',     'ACTIVE'),
    (3, 'VEND000003', 'Alcove Packaging Corp.',        'SUSPENDED');

INSERT INTO vendor_contacts
    (contact_id, vendor_id, keycloak_subject, email, full_name, portal_role, is_active) VALUES
    (1, 1, '11111111-1111-1111-1111-111111111111', 'ana.reyes@nimbusindustrial.example',   'Ana Reyes',     'vendor_admin', 1),
    (2, 1, '22222222-2222-2222-2222-222222222222', 'sam.tucker@nimbusindustrial.example',  'Sam Tucker',    'vendor_user',  1),
    (3, 2, '33333333-3333-3333-3333-333333333333', 'lena.ortiz@blueriverlogistics.example','Lena Ortiz',    'vendor_admin', 1),
    (4, 3, '44444444-4444-4444-4444-444444444444', 'raj.patel@alcovepkg.example',          'Raj Patel',     'portal_viewer',1);

INSERT INTO purchase_orders
    (po_id, po_number, vendor_id, description, total_amount, status, issued_date) VALUES
    (1, 'PO-0001', 1, 'Q3 warehouse racking components',        84500.00, 'OPEN',               '2026-06-01'),
    (2, 'PO-0002', 1, 'Conveyor belt replacement parts',        12750.50, 'PARTIALLY_INVOICED', '2026-06-15'),
    (3, 'PO-0003', 2, 'Regional freight services, July',        45900.00, 'OPEN',               '2026-07-01'),
    (4, 'PO-0004', 3, 'Corrugated packaging - annual contract', 152300.00,'CLOSED',              '2026-01-10');

INSERT INTO invoices
    (invoice_id, invoice_number, po_id, vendor_id, amount, status, submitted_at, paid_at) VALUES
    (1, 'INV-00001', 2, 1, 6200.00, 'PAID',      '2026-06-20 09:15:00.000000', '2026-06-28 14:02:00.000000'),
    (2, 'INV-00002', 2, 1, 6550.50, 'SUBMITTED', '2026-07-10 11:40:00.000000', NULL),
    (3, 'INV-00003', 3, 2, 45900.00,'APPROVED',  '2026-07-30 16:05:00.000000', NULL),
    (4, 'INV-00004', 4, 3, 152300.00,'PAID',     '2026-01-25 10:00:00.000000', '2026-02-01 08:30:00.000000');
