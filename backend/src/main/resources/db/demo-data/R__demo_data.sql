-- Demo data with fixed ids (handy for curl and demos). Only loaded with the `local` profile
-- (application-local.yml adds classpath:db/demo-data to spring.flyway.locations); never in production.
-- Repeatable: Flyway reapplies it after every change, so ON CONFLICT keeps reruns harmless and never
-- overwrites rows that were changed locally (for example lowered stock).
--
-- SQL inserts publish no events, so every module's tables are seeded here as the events would have left them:
-- five products (catalog), their stock (orders) and two placed orders, plus the storefront read models. Stock and
-- version agree between orders.product_stock and storefront.product, so later StockChanged events still apply on version.
-- This seed script is the only place that writes into more than one module schema.

-- catalog: product master data (no stock).
INSERT INTO catalog.product (id, name, description, price, version)
VALUES ('00000000-0000-0000-0000-000000000001', 'Mechanical keyboard', 'Tenkeyless keyboard with brown switches', 89.90, 0),
       ('00000000-0000-0000-0000-000000000002', 'Wireless mouse', 'Ergonomic mouse with USB-C charging', 39.95, 0),
       ('00000000-0000-0000-0000-000000000003', '27" monitor', 'QHD IPS monitor, 75 Hz', 249.00, 0),
       ('00000000-0000-0000-0000-000000000004', 'USB-C dock', 'Dock with HDMI, Ethernet and 3 USB-A ports', 129.50, 0),
       ('00000000-0000-0000-0000-000000000005', 'Noise-cancelling headset', 'Over-ear headset for open-plan offices', 179.00, 0)
ON CONFLICT (id) DO NOTHING;

-- orders: initial stock 25/50/10/15/5 (version 0, ProductCreated), minus the two orders below (version 1 each).
INSERT INTO orders.product_stock (id, name, price, stock, version)
VALUES ('00000000-0000-0000-0000-000000000001', 'Mechanical keyboard', 89.90, 23, 1),
       ('00000000-0000-0000-0000-000000000002', 'Wireless mouse', 39.95, 50, 0),
       ('00000000-0000-0000-0000-000000000003', '27" monitor', 249.00, 9, 1),
       ('00000000-0000-0000-0000-000000000004', 'USB-C dock', 129.50, 15, 0),
       ('00000000-0000-0000-0000-000000000005', 'Noise-cancelling headset', 179.00, 5, 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO orders.purchase_order (id, product_id, product_name, quantity, total, placed_at)
VALUES ('00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000001', 'Mechanical keyboard', 2, 179.80, '2026-01-05 09:30:00+00'),
       ('00000000-0000-0000-0000-000000000102', '00000000-0000-0000-0000-000000000003', '27" monitor', 1, 249.00, '2026-01-06 14:15:00+00')
ON CONFLICT (id) DO NOTHING;

-- storefront: the read models as ProductCreated, StockChanged and OrderPlaced would have left them.
INSERT INTO storefront.product (id, name, description, price, stock, version)
VALUES ('00000000-0000-0000-0000-000000000001', 'Mechanical keyboard', 'Tenkeyless keyboard with brown switches', 89.90, 23, 1),
       ('00000000-0000-0000-0000-000000000002', 'Wireless mouse', 'Ergonomic mouse with USB-C charging', 39.95, 50, 0),
       ('00000000-0000-0000-0000-000000000003', '27" monitor', 'QHD IPS monitor, 75 Hz', 249.00, 9, 1),
       ('00000000-0000-0000-0000-000000000004', 'USB-C dock', 'Dock with HDMI, Ethernet and 3 USB-A ports', 129.50, 15, 0),
       ('00000000-0000-0000-0000-000000000005', 'Noise-cancelling headset', 'Over-ear headset for open-plan offices', 179.00, 5, 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO storefront.purchase_order (id, product_id, product_name, quantity, total, placed_at)
VALUES ('00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000001', 'Mechanical keyboard', 2, 179.80, '2026-01-05 09:30:00+00'),
       ('00000000-0000-0000-0000-000000000102', '00000000-0000-0000-0000-000000000003', '27" monitor', 1, 249.00, '2026-01-06 14:15:00+00')
ON CONFLICT (id) DO NOTHING;
