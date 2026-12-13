-- LogiCore | Physical schema for the 29 November 2026 v2 backlog
-- MySQL Server 8.0.16+ / InnoDB, for a new schema in MySQL Workbench.
-- Schema definitions only. All *_at columns contain UTC instants (DATETIME(6)).
-- order_date and working_date are civil dates at the fulfilment centre.
-- The last section is optional and adds Epic I without changing the core.
-- Multi-row write protocols and the audit contract are in LogiCore_ERD.md.

CREATE DATABASE IF NOT EXISTS logicore
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE logicore;

-- Accounts, business partners, and catalogue ---------------------------------

CREATE TABLE employee_account (
    employee_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username VARCHAR(80) NOT NULL,
    employee_name VARCHAR(160) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role_code ENUM('OFFICE', 'WAREHOUSE', 'MANAGER', 'ADMIN') NOT NULL,
    can_dispatch BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (employee_id),
    UNIQUE KEY uq_employee_username (username),
    KEY ix_employee_admin (role_code, is_active, employee_id),
    CHECK (CHAR_LENGTH(TRIM(username)) > 0 AND CHAR_LENGTH(TRIM(employee_name)) > 0),
    CHECK (CHAR_LENGTH(TRIM(password_hash)) > 0),
    CHECK (is_active IN (0, 1) AND can_dispatch IN (0, 1)),
    CHECK (can_dispatch = 0 OR role_code = 'OFFICE')
) ENGINE=InnoDB;

CREATE TABLE client (
    client_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    client_name VARCHAR(180) NOT NULL,
    pricing_tier ENUM('STANDARD', 'PREMIUM') NOT NULL DEFAULT 'STANDARD',
    PRIMARY KEY (client_id),
    CHECK (CHAR_LENGTH(TRIM(client_name)) > 0)
) ENGINE=InnoDB;

CREATE TABLE supplier (
    supplier_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    supplier_name VARCHAR(180) NOT NULL,
    PRIMARY KEY (supplier_id),
    CHECK (CHAR_LENGTH(TRIM(supplier_name)) > 0)
) ENGINE=InnoDB;

CREATE TABLE recipient (
    recipient_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    recipient_name VARCHAR(180) NOT NULL,
    PRIMARY KEY (recipient_id),
    CHECK (CHAR_LENGTH(TRIM(recipient_name)) > 0)
) ENGINE=InnoDB;

CREATE TABLE client_supplier (
    client_id BIGINT UNSIGNED NOT NULL,
    supplier_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (client_id, supplier_id),
    FOREIGN KEY (client_id) REFERENCES client (client_id),
    FOREIGN KEY (supplier_id) REFERENCES supplier (supplier_id)
) ENGINE=InnoDB;

CREATE TABLE client_recipient (
    client_id BIGINT UNSIGNED NOT NULL,
    recipient_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (client_id, recipient_id),
    FOREIGN KEY (client_id) REFERENCES client (client_id),
    FOREIGN KEY (recipient_id) REFERENCES recipient (recipient_id)
) ENGINE=InnoDB;

CREATE TABLE recipient_address (
    address_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    recipient_id BIGINT UNSIGNED NOT NULL,
    address_label VARCHAR(120) NOT NULL,
    address_text VARCHAR(600) NOT NULL,
    PRIMARY KEY (address_id),
    UNIQUE KEY uq_address_recipient (address_id, recipient_id),
    FOREIGN KEY (recipient_id) REFERENCES recipient (recipient_id),
    CHECK (CHAR_LENGTH(TRIM(address_label)) > 0 AND CHAR_LENGTH(TRIM(address_text)) > 0)
) ENGINE=InnoDB;

CREATE TABLE warehouse_zone (
    zone_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    zone_code VARCHAR(40) NOT NULL,
    zone_name VARCHAR(120) NOT NULL,
    PRIMARY KEY (zone_id),
    UNIQUE KEY uq_zone_code (zone_code),
    CHECK (CHAR_LENGTH(TRIM(zone_code)) > 0 AND CHAR_LENGTH(TRIM(zone_name)) > 0)
) ENGINE=InnoDB;

CREATE TABLE sku (
    sku_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    sku_code VARCHAR(60) NOT NULL,
    product_description VARCHAR(255) NOT NULL,
    variant VARCHAR(160) NOT NULL,
    pack_description VARCHAR(255) NOT NULL,
    units_per_carton INT UNSIGNED NULL,
    zone_id BIGINT UNSIGNED NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    standard_rate_eur DECIMAL(10,2) NULL,
    PRIMARY KEY (sku_id),
    UNIQUE KEY uq_sku_code (sku_code),
    FOREIGN KEY (zone_id) REFERENCES warehouse_zone (zone_id),
    CHECK (CHAR_LENGTH(TRIM(sku_code)) > 0 AND CHAR_LENGTH(TRIM(product_description)) > 0),
    CHECK (CHAR_LENGTH(TRIM(variant)) > 0 AND CHAR_LENGTH(TRIM(pack_description)) > 0),
    CHECK (units_per_carton IS NULL OR units_per_carton > 0),
    CHECK (is_active IN (0, 1)),
    CHECK (standard_rate_eur IS NULL OR standard_rate_eur > 0)
) ENGINE=InnoDB;

-- One lockable row per owner/SKU. Quantities are derived from business records.
CREATE TABLE inventory_key (
    client_id BIGINT UNSIGNED NOT NULL,
    sku_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (client_id, sku_id),
    FOREIGN KEY (client_id) REFERENCES client (client_id),
    FOREIGN KEY (sku_id) REFERENCES sku (sku_id)
) ENGINE=InnoDB;

-- Expected deliveries and posted receipts | US-25 to US-27 --------------------

CREATE TABLE expected_delivery (
    delivery_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    client_id BIGINT UNSIGNED NOT NULL,
    supplier_id BIGINT UNSIGNED NOT NULL,
    authorization_note VARCHAR(500) NOT NULL,
    registered_at DATETIME(6) NOT NULL,
    registered_by BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (delivery_id),
    UNIQUE KEY uq_delivery_owner (delivery_id, client_id),
    UNIQUE KEY uq_delivery_supplier (delivery_id, supplier_id),
    FOREIGN KEY (client_id, supplier_id) REFERENCES client_supplier (client_id, supplier_id),
    FOREIGN KEY (registered_by) REFERENCES employee_account (employee_id),
    CHECK (CHAR_LENGTH(TRIM(authorization_note)) > 0)
) ENGINE=InnoDB;

CREATE TABLE expected_delivery_line (
    delivery_id BIGINT UNSIGNED NOT NULL,
    client_id BIGINT UNSIGNED NOT NULL,
    sku_id BIGINT UNSIGNED NOT NULL,
    expected_cartons INT UNSIGNED NOT NULL,
    PRIMARY KEY (delivery_id, sku_id),
    UNIQUE KEY uq_expected_line_qty (delivery_id, sku_id, expected_cartons),
    FOREIGN KEY (delivery_id, client_id) REFERENCES expected_delivery (delivery_id, client_id),
    FOREIGN KEY (client_id, sku_id) REFERENCES inventory_key (client_id, sku_id),
    CHECK (expected_cartons > 0)
) ENGINE=InnoDB;

-- The single posted receipt uses its expected delivery ID as a shared primary key.
CREATE TABLE inbound_receipt (
    delivery_id BIGINT UNSIGNED NOT NULL,
    supplier_id BIGINT UNSIGNED NOT NULL,
    supplier_delivery_ref VARCHAR(100) NOT NULL,
    received_at DATETIME(6) NOT NULL,
    received_by BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (delivery_id),
    UNIQUE KEY uq_supplier_delivery_ref (supplier_id, supplier_delivery_ref),
    KEY ix_receipt_time (received_at),
    FOREIGN KEY (delivery_id, supplier_id) REFERENCES expected_delivery (delivery_id, supplier_id),
    FOREIGN KEY (received_by) REFERENCES employee_account (employee_id),
    CHECK (CHAR_LENGTH(TRIM(supplier_delivery_ref)) > 0)
) ENGINE=InnoDB;

-- Each row is one posted IN. The quantity-bearing FK enforces full-line receipt.
CREATE TABLE receipt_line (
    delivery_id BIGINT UNSIGNED NOT NULL,
    sku_id BIGINT UNSIGNED NOT NULL,
    accepted_cartons INT UNSIGNED NOT NULL,
    PRIMARY KEY (delivery_id, sku_id),
    FOREIGN KEY (delivery_id) REFERENCES inbound_receipt (delivery_id),
    FOREIGN KEY (delivery_id, sku_id, accepted_cartons)
        REFERENCES expected_delivery_line (delivery_id, sku_id, expected_cartons),
    CHECK (accepted_cartons > 0)
) ENGINE=InnoDB;

-- Original demand, fleet, and operational portions ----------------------------

CREATE TABLE client_request (
    request_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    client_id BIGINT UNSIGNED NOT NULL,
    client_reference VARCHAR(100) NOT NULL,
    recipient_id BIGINT UNSIGNED NOT NULL,
    address_id BIGINT UNSIGNED NOT NULL,
    saved_address_label VARCHAR(120) NOT NULL,
    saved_address_text VARCHAR(600) NOT NULL,
    order_date DATE NOT NULL,
    registered_at DATETIME(6) NOT NULL,
    registered_by BIGINT UNSIGNED NOT NULL,
    split_authorization VARCHAR(500) NULL,
    split_at DATETIME(6) NULL,
    split_by BIGINT UNSIGNED NULL,
    PRIMARY KEY (request_id),
    UNIQUE KEY uq_request_ref (client_id, client_reference),
    UNIQUE KEY uq_request_owner (request_id, client_id),
    KEY ix_request_registration (registered_at),
    KEY ix_request_order_date (order_date),
    KEY ix_request_ref_lookup (client_reference),
    FOREIGN KEY (client_id, recipient_id) REFERENCES client_recipient (client_id, recipient_id),
    FOREIGN KEY (address_id, recipient_id) REFERENCES recipient_address (address_id, recipient_id),
    FOREIGN KEY (registered_by) REFERENCES employee_account (employee_id),
    FOREIGN KEY (split_by) REFERENCES employee_account (employee_id),
    CHECK (CHAR_LENGTH(TRIM(client_reference)) > 0),
    CHECK (CHAR_LENGTH(TRIM(saved_address_text)) > 0 AND CHAR_LENGTH(TRIM(saved_address_label)) > 0),
    CHECK ((split_at IS NULL AND split_by IS NULL AND split_authorization IS NULL)
        OR (split_at IS NOT NULL AND split_at >= registered_at AND split_by IS NOT NULL
            AND split_authorization IS NOT NULL AND CHAR_LENGTH(TRIM(split_authorization)) > 0))
) ENGINE=InnoDB;

CREATE TABLE request_line (
    request_id BIGINT UNSIGNED NOT NULL,
    client_id BIGINT UNSIGNED NOT NULL,
    sku_id BIGINT UNSIGNED NOT NULL,
    requested_cartons INT UNSIGNED NOT NULL,
    PRIMARY KEY (request_id, sku_id),
    FOREIGN KEY (request_id, client_id) REFERENCES client_request (request_id, client_id),
    FOREIGN KEY (client_id, sku_id) REFERENCES inventory_key (client_id, sku_id),
    CHECK (requested_cartons > 0)
) ENGINE=InnoDB;

CREATE TABLE vehicle (
    vehicle_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    vehicle_code VARCHAR(50) NOT NULL,
    vehicle_type ENUM('TRUCK', 'VAN') NOT NULL,
    carton_position_limit INT UNSIGNED NOT NULL,
    payload_limit_kg DECIMAL(12,3) NOT NULL,
    PRIMARY KEY (vehicle_id),
    UNIQUE KEY uq_vehicle_code (vehicle_code),
    CHECK (CHAR_LENGTH(TRIM(vehicle_code)) > 0),
    CHECK (carton_position_limit > 0 AND payload_limit_kg > 0)
) ENGINE=InnoDB;

-- NULL loading pair = planned; a current pair = loaded until departure posts.
-- Unloading clears the pair; the audit rows retain each load/unload cycle.
CREATE TABLE shipment (
    shipment_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    vehicle_id BIGINT UNSIGNED NOT NULL,
    working_date DATE NOT NULL,
    loaded_at DATETIME(6) NULL,
    loaded_by BIGINT UNSIGNED NULL,
    PRIMARY KEY (shipment_id),
    UNIQUE KEY uq_vehicle_working_date (vehicle_id, working_date),
    UNIQUE KEY uq_shipment_loaded_version (shipment_id, vehicle_id, working_date, loaded_at),
    FOREIGN KEY (vehicle_id) REFERENCES vehicle (vehicle_id),
    FOREIGN KEY (loaded_by) REFERENCES employee_account (employee_id),
    CHECK ((loaded_at IS NULL AND loaded_by IS NULL)
        OR (loaded_at IS NOT NULL AND loaded_by IS NOT NULL))
) ENGINE=InnoDB;

CREATE TABLE operational_order (
    order_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    request_id BIGINT UNSIGNED NOT NULL,
    portion_slot ENUM('PRIMARY', 'BACKORDER') NOT NULL DEFAULT 'PRIMARY',
    order_status ENUM('REGISTERED', 'IN_PREPARATION', 'READY', 'DISPATCHED', 'COMPLETED', 'CANCELLED')
        NOT NULL DEFAULT 'REGISTERED',
    shipment_id BIGINT UNSIGNED NULL,
    shipping_mass_kg DECIMAL(12,3) NULL,
    ready_at DATETIME(6) NULL,
    ready_by BIGINT UNSIGNED NULL,
    cartons_returned_at DATETIME(6) NULL,
    cartons_returned_by BIGINT UNSIGNED NULL,
    cancelled_at DATETIME(6) NULL,
    cancelled_by BIGINT UNSIGNED NULL,
    cancellation_reason VARCHAR(500) NULL,
    delivered_at DATETIME(6) NULL,
    delivery_recorded_at DATETIME(6) NULL,
    delivery_recorded_by BIGINT UNSIGNED NULL,
    PRIMARY KEY (order_id),
    UNIQUE KEY uq_request_portion (request_id, portion_slot),
    UNIQUE KEY uq_order_request (order_id, request_id),
    UNIQUE KEY uq_order_shipment (order_id, shipment_id),
    KEY ix_order_work (order_status, shipment_id, ready_at),
    FOREIGN KEY (request_id) REFERENCES client_request (request_id),
    FOREIGN KEY (shipment_id) REFERENCES shipment (shipment_id),
    FOREIGN KEY (ready_by) REFERENCES employee_account (employee_id),
    FOREIGN KEY (cartons_returned_by) REFERENCES employee_account (employee_id),
    FOREIGN KEY (cancelled_by) REFERENCES employee_account (employee_id),
    FOREIGN KEY (delivery_recorded_by) REFERENCES employee_account (employee_id),
    CHECK (shipment_id IS NULL OR order_status IN ('READY', 'DISPATCHED', 'COMPLETED')),
    CHECK (order_status NOT IN ('DISPATCHED', 'COMPLETED') OR shipment_id IS NOT NULL),
    CHECK ((shipping_mass_kg IS NULL AND ready_at IS NULL AND ready_by IS NULL)
        OR (shipping_mass_kg IS NOT NULL AND shipping_mass_kg > 0 AND ready_at IS NOT NULL AND ready_by IS NOT NULL)),
    CHECK (order_status NOT IN ('READY', 'DISPATCHED', 'COMPLETED') OR ready_at IS NOT NULL),
    CHECK (order_status NOT IN ('REGISTERED', 'IN_PREPARATION') OR ready_at IS NULL),
    CHECK ((cartons_returned_at IS NULL AND cartons_returned_by IS NULL)
        OR (cartons_returned_at IS NOT NULL AND cartons_returned_by IS NOT NULL)),
    CHECK ((order_status <> 'CANCELLED' AND cancelled_at IS NULL AND cancelled_by IS NULL AND cancellation_reason IS NULL)
        OR (order_status = 'CANCELLED' AND cancelled_at IS NOT NULL AND cancelled_by IS NOT NULL
            AND cancellation_reason IS NOT NULL AND CHAR_LENGTH(TRIM(cancellation_reason)) > 0)),
    CHECK (order_status <> 'CANCELLED' OR ready_at IS NULL OR cartons_returned_at IS NOT NULL),
    CHECK (cartons_returned_at IS NULL OR cancelled_at IS NULL OR cartons_returned_at <= cancelled_at),
    CHECK ((order_status <> 'COMPLETED' AND delivered_at IS NULL AND delivery_recorded_at IS NULL AND delivery_recorded_by IS NULL)
        OR (order_status = 'COMPLETED' AND delivered_at IS NOT NULL AND delivery_recorded_at IS NOT NULL
            AND delivery_recorded_by IS NOT NULL AND delivery_recorded_at >= delivered_at))
) ENGINE=InnoDB;

CREATE TABLE order_line (
    order_id BIGINT UNSIGNED NOT NULL,
    request_id BIGINT UNSIGNED NOT NULL,
    sku_id BIGINT UNSIGNED NOT NULL,
    cartons INT UNSIGNED NOT NULL,
    PRIMARY KEY (order_id, sku_id),
    UNIQUE KEY uq_order_line_qty (order_id, sku_id, cartons),
    FOREIGN KEY (order_id, request_id) REFERENCES operational_order (order_id, request_id),
    FOREIGN KEY (request_id, sku_id) REFERENCES request_line (request_id, sku_id),
    CHECK (cartons > 0)
) ENGINE=InnoDB;

CREATE TABLE order_hold (
    hold_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    order_id BIGINT UNSIGNED NOT NULL,
    hold_reason VARCHAR(500) NOT NULL,
    opened_at DATETIME(6) NOT NULL,
    opened_by BIGINT UNSIGNED NOT NULL,
    resolved_at DATETIME(6) NULL,
    resolved_by BIGINT UNSIGNED NULL,
    resolution_note VARCHAR(500) NULL,
    open_slot TINYINT GENERATED ALWAYS AS
        (CASE WHEN resolved_at IS NULL THEN 1 ELSE NULL END) STORED,
    PRIMARY KEY (hold_id),
    UNIQUE KEY uq_one_open_hold (order_id, open_slot),
    FOREIGN KEY (order_id) REFERENCES operational_order (order_id),
    FOREIGN KEY (opened_by) REFERENCES employee_account (employee_id),
    FOREIGN KEY (resolved_by) REFERENCES employee_account (employee_id),
    CHECK (CHAR_LENGTH(TRIM(hold_reason)) > 0),
    CHECK ((resolved_at IS NULL AND resolved_by IS NULL AND resolution_note IS NULL)
        OR (resolved_at IS NOT NULL AND resolved_at >= opened_at AND resolved_by IS NOT NULL
            AND resolution_note IS NOT NULL AND CHAR_LENGTH(TRIM(resolution_note)) > 0))
) ENGINE=InnoDB;

-- Departure is an irreversible business fact with one primary key per shipment.
-- Its FK pins the vehicle, planned date and successful loading confirmation.
CREATE TABLE shipment_departure (
    shipment_id BIGINT UNSIGNED NOT NULL,
    vehicle_id BIGINT UNSIGNED NOT NULL,
    working_date DATE NOT NULL,
    loaded_at DATETIME(6) NOT NULL,
    departed_at DATETIME(6) NOT NULL,
    utc_offset_minutes SMALLINT NOT NULL,
    dispatched_by BIGINT UNSIGNED NOT NULL,
    occupied_positions INT UNSIGNED NOT NULL,
    cargo_mass_kg DECIMAL(12,3) NOT NULL,
    position_limit_at_departure INT UNSIGNED NOT NULL,
    payload_limit_kg_at_departure DECIMAL(12,3) NOT NULL,
    PRIMARY KEY (shipment_id),
    KEY ix_departure_time (departed_at),
    FOREIGN KEY (shipment_id, vehicle_id, working_date, loaded_at)
        REFERENCES shipment (shipment_id, vehicle_id, working_date, loaded_at),
    FOREIGN KEY (dispatched_by) REFERENCES employee_account (employee_id),
    CHECK (departed_at >= loaded_at),
    CHECK (utc_offset_minutes BETWEEN -840 AND 840),
    CHECK (DATE(TIMESTAMPADD(MINUTE, utc_offset_minutes, departed_at)) = working_date),
    CHECK (occupied_positions > 0 AND occupied_positions <= position_limit_at_departure),
    CHECK (cargo_mass_kg > 0 AND cargo_mass_kg <= payload_limit_kg_at_departure)
) ENGINE=InnoDB;

-- One posted line is both a physical OUT and a commercial charge for that OUT.
-- The two composite FKs pin the whole line quantity and its shipment assignment.
CREATE TABLE dispatch_line (
    order_id BIGINT UNSIGNED NOT NULL,
    sku_id BIGINT UNSIGNED NOT NULL,
    shipment_id BIGINT UNSIGNED NOT NULL,
    shipped_cartons INT UNSIGNED NOT NULL,
    applied_tier ENUM('STANDARD', 'PREMIUM') NOT NULL,
    standard_rate_eur DECIMAL(10,2) NOT NULL,
    discount_pct DECIMAL(5,2) NOT NULL,
    unit_rate_eur DECIMAL(10,2) NOT NULL,
    currency_code CHAR(3) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'EUR',
    line_amount_eur DECIMAL(20,2) GENERATED ALWAYS AS (shipped_cartons * unit_rate_eur) STORED,
    PRIMARY KEY (order_id, sku_id),
    KEY ix_dispatch_shipment (shipment_id),
    FOREIGN KEY (order_id, sku_id, shipped_cartons) REFERENCES order_line (order_id, sku_id, cartons),
    FOREIGN KEY (order_id, shipment_id) REFERENCES operational_order (order_id, shipment_id),
    FOREIGN KEY (shipment_id) REFERENCES shipment_departure (shipment_id),
    CHECK (shipped_cartons > 0 AND currency_code = 'EUR'),
    CHECK (standard_rate_eur > 0 AND unit_rate_eur > 0),
    CHECK ((applied_tier = 'STANDARD' AND discount_pct = 0.00)
        OR (applied_tier = 'PREMIUM' AND discount_pct = 10.00)),
    CHECK (unit_rate_eur = ROUND(standard_rate_eur * (100.00 - discount_pct) / 100.00, 2))
) ENGINE=InnoDB;

-- Mandatory from the first business write. One actor per event. Context FKs
-- support order/shipment history; entity_key can also identify a composite PK.
CREATE TABLE audit_log (
    audit_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    occurred_at DATETIME(6) NOT NULL,
    actor_id BIGINT UNSIGNED NOT NULL,
    action_code VARCHAR(60) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_key VARCHAR(200) NOT NULL,
    details TEXT NOT NULL,
    request_id BIGINT UNSIGNED NULL,
    order_id BIGINT UNSIGNED NULL,
    shipment_id BIGINT UNSIGNED NULL,
    target_employee_id BIGINT UNSIGNED NULL,
    PRIMARY KEY (audit_id),
    KEY ix_audit_time (occurred_at, audit_id),
    KEY ix_audit_actor (actor_id, occurred_at),
    KEY ix_audit_action (action_code, occurred_at),
    KEY ix_audit_entity (entity_type, entity_key, occurred_at),
    KEY ix_audit_entity_time (entity_type, occurred_at),
    KEY ix_audit_request (request_id, occurred_at),
    KEY ix_audit_order (order_id, occurred_at),
    KEY ix_audit_shipment (shipment_id, occurred_at),
    FOREIGN KEY (actor_id) REFERENCES employee_account (employee_id),
    FOREIGN KEY (target_employee_id) REFERENCES employee_account (employee_id),
    FOREIGN KEY (request_id) REFERENCES client_request (request_id),
    FOREIGN KEY (order_id) REFERENCES operational_order (order_id),
    FOREIGN KEY (order_id, request_id) REFERENCES operational_order (order_id, request_id),
    FOREIGN KEY (shipment_id) REFERENCES shipment (shipment_id),
    CHECK (CHAR_LENGTH(TRIM(action_code)) > 0 AND CHAR_LENGTH(TRIM(entity_type)) > 0),
    CHECK (CHAR_LENGTH(TRIM(entity_key)) > 0 AND CHAR_LENGTH(TRIM(details)) > 0)
) ENGINE=InnoDB;

-- Posted facts and audit entries are append-only under ordinary DML.
CREATE TRIGGER audit_log_no_update BEFORE UPDATE ON audit_log
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Audit entries are immutable.';
CREATE TRIGGER audit_log_no_delete BEFORE DELETE ON audit_log
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Audit entries are immutable.';

CREATE TRIGGER receipt_no_update BEFORE UPDATE ON inbound_receipt
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Posted receipts are immutable.';
CREATE TRIGGER receipt_no_delete BEFORE DELETE ON inbound_receipt
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Posted receipts are immutable.';
CREATE TRIGGER receipt_line_no_update BEFORE UPDATE ON receipt_line
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Posted receipt lines are immutable.';
CREATE TRIGGER receipt_line_no_delete BEFORE DELETE ON receipt_line
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Posted receipt lines are immutable.';

CREATE TRIGGER departure_no_update BEFORE UPDATE ON shipment_departure
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Posted departures are immutable.';
CREATE TRIGGER departure_no_delete BEFORE DELETE ON shipment_departure
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Posted departures are immutable.';
CREATE TRIGGER dispatch_line_no_update BEFORE UPDATE ON dispatch_line
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Posted dispatch lines are immutable.';
CREATE TRIGGER dispatch_line_no_delete BEFORE DELETE ON dispatch_line
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Posted dispatch lines are immutable.';

-- Operational read models ----------------------------------------------------

CREATE VIEW v_sku_rate AS
SELECT sku_id, sku_code, standard_rate_eur,
       ROUND(standard_rate_eur * 0.90, 2) AS premium_rate_eur
FROM sku;

-- Direction + source record + SKU identifies a movement. Only posted rows enter
-- the ledger. Actor and business time come from the corresponding posting header.
CREATE VIEW v_stock_movement AS
SELECT 'IN' AS movement_direction, el.client_id, rl.sku_id, rl.accepted_cartons AS cartons,
       r.received_at AS occurred_at, r.received_by AS actor_id,
       r.delivery_id AS receipt_id, NULL AS order_id, NULL AS shipment_id
FROM receipt_line AS rl
JOIN inbound_receipt AS r ON r.delivery_id = rl.delivery_id
JOIN expected_delivery_line AS el ON el.delivery_id = rl.delivery_id AND el.sku_id = rl.sku_id
UNION ALL
SELECT 'OUT', cr.client_id, dl.sku_id, dl.shipped_cartons,
       d.departed_at, d.dispatched_by, NULL, dl.order_id, dl.shipment_id
FROM dispatch_line AS dl
JOIN shipment_departure AS d ON d.shipment_id = dl.shipment_id
JOIN operational_order AS o ON o.order_id = dl.order_id
JOIN client_request AS cr ON cr.request_id = o.request_id;

CREATE VIEW v_committed_line AS
SELECT cr.client_id, ol.sku_id, o.order_id, o.request_id, ol.cartons AS committed_cartons
FROM operational_order AS o
JOIN client_request AS cr ON cr.request_id = o.request_id
JOIN order_line AS ol ON ol.order_id = o.order_id
WHERE o.order_status IN ('IN_PREPARATION', 'READY');

-- Aggregate movements and commitments independently to avoid multiplying quantities.
-- The client/SKU grid also returns zero for a pair with no operational history.
CREATE VIEW v_inventory_balance AS
SELECT c.client_id, k.sku_id, k.zone_id,
       COALESCE(h.on_hand, 0) AS on_hand_cartons,
       COALESCE(b.committed, 0) AS committed_cartons,
       COALESCE(h.on_hand, 0) - COALESCE(b.committed, 0) AS available_cartons
FROM client AS c
CROSS JOIN sku AS k
LEFT JOIN (
    SELECT client_id, sku_id,
           SUM(CASE WHEN movement_direction = 'IN' THEN CAST(cartons AS SIGNED)
                    ELSE -CAST(cartons AS SIGNED) END) AS on_hand
    FROM v_stock_movement
    GROUP BY client_id, sku_id
) AS h ON h.client_id = c.client_id AND h.sku_id = k.sku_id
LEFT JOIN (
    SELECT client_id, sku_id, SUM(CAST(committed_cartons AS SIGNED)) AS committed
    FROM v_committed_line
    GROUP BY client_id, sku_id
) AS b ON b.client_id = c.client_id AND b.sku_id = k.sku_id;

CREATE VIEW v_warehouse_worklist AS
SELECT o.order_id, cr.request_id, cr.client_id, cr.client_reference, cr.recipient_id,
       cr.saved_address_label, cr.saved_address_text, o.portion_slot, o.order_status,
       (h.hold_id IS NOT NULL) AS is_on_hold, h.hold_reason,
       l.sku_id, k.sku_code, z.zone_code, l.cartons,
       CASE WHEN o.order_status = 'REGISTERED'
            THEN GREATEST(CAST(l.cartons AS SIGNED) - b.available_cartons, 0) ELSE NULL END AS shortage_cartons,
       CASE WHEN o.order_status = 'IN_PREPARATION' THEN l.cartons ELSE 0 END AS committed_to_order
FROM operational_order AS o
JOIN client_request AS cr ON cr.request_id = o.request_id
JOIN order_line AS l ON l.order_id = o.order_id
JOIN sku AS k ON k.sku_id = l.sku_id
JOIN warehouse_zone AS z ON z.zone_id = k.zone_id
JOIN v_inventory_balance AS b ON b.client_id = cr.client_id AND b.sku_id = l.sku_id
LEFT JOIN order_hold AS h ON h.order_id = o.order_id AND h.open_slot = 1
WHERE o.order_status IN ('REGISTERED', 'IN_PREPARATION');

CREATE VIEW v_request_fulfilment AS
SELECT r.request_id, r.client_id, r.sku_id, r.requested_cartons,
       COALESCE(SUM(d.shipped_cartons), 0) AS dispatched_cartons,
       SUM(CASE WHEN o.order_status IN ('REGISTERED', 'IN_PREPARATION', 'READY') THEN l.cartons ELSE 0 END)
           AS outstanding_cartons,
       SUM(CASE WHEN o.order_status = 'CANCELLED' THEN l.cartons ELSE 0 END) AS cancelled_cartons
FROM request_line AS r
LEFT JOIN order_line AS l ON l.request_id = r.request_id AND l.sku_id = r.sku_id
LEFT JOIN operational_order AS o ON o.order_id = l.order_id
LEFT JOIN dispatch_line AS d ON d.order_id = l.order_id AND d.sku_id = l.sku_id
GROUP BY r.request_id, r.client_id, r.sku_id, r.requested_cartons;

CREATE VIEW v_order_cartons AS
SELECT order_id, SUM(cartons) AS carton_count
FROM order_line
GROUP BY order_id;

CREATE VIEW v_dispatch_queue AS
SELECT o.order_id, cr.client_id, cr.client_reference, cr.recipient_id,
       cr.saved_address_label, cr.saved_address_text, q.carton_count, o.shipping_mass_kg, o.ready_at
FROM operational_order AS o
JOIN client_request AS cr ON cr.request_id = o.request_id
JOIN v_order_cartons AS q ON q.order_id = o.order_id
LEFT JOIN order_hold AS h ON h.order_id = o.order_id AND h.open_slot = 1
WHERE o.order_status = 'READY' AND o.shipment_id IS NULL AND h.hold_id IS NULL;

-- Sum mass once per operational order, including when two orders weigh the same.
CREATE VIEW v_shipment_summary AS
SELECT t.shipment_id, t.vehicle_id, t.working_date, t.shipment_status, t.order_count,
       t.used_positions, t.position_limit, CAST(t.position_limit AS SIGNED) - CAST(t.used_positions AS SIGNED)
           AS remaining_positions,
       t.used_kg, t.payload_limit_kg, t.payload_limit_kg - t.used_kg AS remaining_kg,
       t.departed_at
FROM (
    SELECT s.shipment_id, s.vehicle_id, s.working_date,
           CASE WHEN d.shipment_id IS NOT NULL THEN 'DISPATCHED'
                WHEN s.loaded_at IS NOT NULL THEN 'LOADED' ELSE 'PLANNED' END AS shipment_status,
           COALESCE(p.order_count, 0) AS order_count,
           COALESCE(d.occupied_positions, p.carton_count, 0) AS used_positions,
           COALESCE(d.position_limit_at_departure, v.carton_position_limit) AS position_limit,
           COALESCE(d.cargo_mass_kg, p.mass_kg, 0.000) AS used_kg,
           COALESCE(d.payload_limit_kg_at_departure, v.payload_limit_kg) AS payload_limit_kg,
           d.departed_at
    FROM shipment AS s
    JOIN vehicle AS v ON v.vehicle_id = s.vehicle_id
    LEFT JOIN shipment_departure AS d ON d.shipment_id = s.shipment_id
    LEFT JOIN (
        SELECT o.shipment_id, COUNT(*) AS order_count,
               SUM(q.carton_count) AS carton_count, SUM(o.shipping_mass_kg) AS mass_kg
        FROM operational_order AS o
        JOIN v_order_cartons AS q ON q.order_id = o.order_id
        WHERE o.shipment_id IS NOT NULL
        GROUP BY o.shipment_id
    ) AS p ON p.shipment_id = s.shipment_id
) AS t;

CREATE VIEW v_loading_manifest AS
SELECT s.shipment_id, s.vehicle_id, v.vehicle_code, o.order_id, cr.client_id, cr.client_reference,
       cr.recipient_id, cr.saved_address_label, cr.saved_address_text, l.sku_id, k.sku_code,
       l.cartons, o.shipping_mass_kg
FROM shipment AS s
JOIN vehicle AS v ON v.vehicle_id = s.vehicle_id
JOIN operational_order AS o ON o.shipment_id = s.shipment_id
JOIN client_request AS cr ON cr.request_id = o.request_id
JOIN order_line AS l ON l.order_id = o.order_id
JOIN sku AS k ON k.sku_id = l.sku_id;

CREATE VIEW v_departure_utilization AS
SELECT shipment_id, vehicle_id, working_date, departed_at,
       occupied_positions, position_limit_at_departure, cargo_mass_kg, payload_limit_kg_at_departure,
       100.00 * occupied_positions / position_limit_at_departure AS position_utilization_pct,
       100.00 * cargo_mass_kg / payload_limit_kg_at_departure AS payload_utilization_pct
FROM shipment_departure;

CREATE VIEW v_dispatch_observation AS
SELECT o.order_id, cr.request_id, cr.client_id, d.shipment_id, cr.registered_at, d.departed_at,
       TIMESTAMPDIFF(MICROSECOND, cr.registered_at, d.departed_at) / 1000000.0 AS time_to_dispatch_seconds
FROM operational_order AS o
JOIN client_request AS cr ON cr.request_id = o.request_id
JOIN shipment_departure AS d ON d.shipment_id = o.shipment_id
WHERE o.order_status IN ('DISPATCHED', 'COMPLETED');

CREATE VIEW v_shipment_charge_report AS
SELECT dl.shipment_id, d.departed_at, cr.client_id, c.client_name, cr.client_reference,
       o.request_id, dl.order_id, dl.sku_id, k.sku_code, dl.shipped_cartons, dl.applied_tier,
       dl.standard_rate_eur, dl.discount_pct, dl.unit_rate_eur, dl.currency_code, dl.line_amount_eur,
       SUM(dl.line_amount_eur) OVER (PARTITION BY dl.shipment_id, cr.client_id) AS client_subtotal_eur,
       SUM(dl.line_amount_eur) OVER (PARTITION BY dl.shipment_id) AS shipment_total_eur
FROM dispatch_line AS dl
JOIN shipment_departure AS d ON d.shipment_id = dl.shipment_id
JOIN operational_order AS o ON o.order_id = dl.order_id
JOIN client_request AS cr ON cr.request_id = o.request_id
JOIN client AS c ON c.client_id = cr.client_id
JOIN sku AS k ON k.sku_id = dl.sku_id;

-- A request-wide event is visible on both portions. Shipment actions affecting
-- a member receive an order-scoped event so removal never erases its history.
CREATE VIEW v_order_history AS
SELECT o.order_id, a.audit_id, a.occurred_at, a.actor_id, a.action_code, a.entity_type,
       a.entity_key, a.details, a.request_id, a.shipment_id
FROM operational_order AS o
JOIN audit_log AS a ON a.order_id = o.order_id
    OR (a.order_id IS NULL AND a.request_id = o.request_id);

-- Optional Epic I | US-29 and US-30 ------------------------------------------
-- The core schema ends above. These tables do not gate registration or receipt.

CREATE TABLE receiving_window (
    window_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    starts_at DATETIME(6) NOT NULL,
    ends_at DATETIME(6) NOT NULL,
    PRIMARY KEY (window_id),
    UNIQUE KEY uq_concrete_window (starts_at, ends_at),
    CHECK (ends_at > starts_at)
) ENGINE=InnoDB;

CREATE TABLE dock_door (
    door_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    door_code VARCHAR(40) NOT NULL,
    PRIMARY KEY (door_id),
    UNIQUE KEY uq_door_code (door_code),
    CHECK (CHAR_LENGTH(TRIM(door_code)) > 0)
) ENGINE=InnoDB;

CREATE TABLE door_zone_distance (
    door_id BIGINT UNSIGNED NOT NULL,
    zone_id BIGINT UNSIGNED NOT NULL,
    distance_m DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (door_id, zone_id),
    FOREIGN KEY (door_id) REFERENCES dock_door (door_id),
    FOREIGN KEY (zone_id) REFERENCES warehouse_zone (zone_id),
    CHECK (distance_m >= 0)
) ENGINE=InnoDB;

CREATE TABLE window_door (
    window_id BIGINT UNSIGNED NOT NULL,
    door_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (window_id, door_id),
    FOREIGN KEY (window_id) REFERENCES receiving_window (window_id),
    FOREIGN KEY (door_id) REFERENCES dock_door (door_id)
) ENGINE=InnoDB;

CREATE TABLE inbound_visit (
    visit_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    delivery_id BIGINT UNSIGNED NOT NULL,
    window_id BIGINT UNSIGNED NOT NULL,
    truck_reference VARCHAR(100) NOT NULL,
    confirmed_door_id BIGINT UNSIGNED NULL,
    assigned_by BIGINT UNSIGNED NULL,
    assigned_at DATETIME(6) NULL,
    confirmed_carton_metres DECIMAL(28,2) NULL,
    PRIMARY KEY (visit_id),
    UNIQUE KEY uq_visit_expected_delivery (delivery_id),
    UNIQUE KEY uq_door_once_in_window (window_id, confirmed_door_id),
    FOREIGN KEY (delivery_id) REFERENCES expected_delivery (delivery_id),
    FOREIGN KEY (window_id) REFERENCES receiving_window (window_id),
    FOREIGN KEY (window_id, confirmed_door_id) REFERENCES window_door (window_id, door_id),
    FOREIGN KEY (assigned_by) REFERENCES employee_account (employee_id),
    CHECK (CHAR_LENGTH(TRIM(truck_reference)) > 0),
    CHECK ((confirmed_door_id IS NULL AND assigned_by IS NULL AND assigned_at IS NULL AND confirmed_carton_metres IS NULL)
        OR (confirmed_door_id IS NOT NULL AND assigned_by IS NOT NULL AND assigned_at IS NOT NULL
            AND confirmed_carton_metres IS NOT NULL AND confirmed_carton_metres >= 0))
) ENGINE=InnoDB;

-- One candidate cost per physical visit and available door. An incomplete
-- distance matrix or an empty expected delivery produces a NULL cost.
CREATE VIEW v_door_candidate_cost AS
SELECT iv.window_id, iv.visit_id, wd.door_id,
       COUNT(el.sku_id) AS expected_line_count,
       COUNT(el.sku_id) - COUNT(dz.distance_m) AS missing_distance_lines,
       CASE WHEN COUNT(el.sku_id) > 0 AND COUNT(el.sku_id) = COUNT(dz.distance_m)
            THEN SUM(el.expected_cartons * dz.distance_m) ELSE NULL END AS carton_metres
FROM inbound_visit AS iv
JOIN window_door AS wd ON wd.window_id = iv.window_id
LEFT JOIN expected_delivery_line AS el ON el.delivery_id = iv.delivery_id
LEFT JOIN sku AS k ON k.sku_id = el.sku_id
LEFT JOIN door_zone_distance AS dz ON dz.door_id = wd.door_id AND dz.zone_id = k.zone_id
GROUP BY iv.window_id, iv.visit_id, wd.door_id;
