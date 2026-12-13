# LogiCore relational database and ER diagram

This schema targets **MySQL Server 8.0.16 or later with InnoDB** and is organized for MySQL Workbench. The standalone Mermaid file is `LogiCore_ERD.mmd`. The matching physical schema, constraints, triggers and views are in `LogiCore_Schema.sql`.

This design follows the working backlog revised on 29 November 2026. It includes the agreed demonstration pricing in Epic J and keeps the five optional Epic I tables at the end of the SQL file. [LogiCore — Business Process Analysis and MVP Requirements_v2.md](https://chatgpt.com/library?file_id=libfile_6e3822f37e008191aec478c1ce2c15fe&account_id=personal)

## From warehouse activity to database records

1. Office records what a client has authorized a supplier to deliver. Warehouse confirms the entire delivery. Each accepted SKU line then contributes cartons to that client’s on-hand stock.
2. Office registers the original demand and saves the destination. The request starts with one operational order. A one-time authorized shortage split keeps that order’s ID for the immediate portion and creates a backorder. Each portion reserves, ships, completes or cancels independently.
3. Dispatch groups whole, ready portions on a vehicle. One shipment can serve several clients and addresses. Loading preserves reservations. At departure, each shipped line deducts stock from its owner and records the charge to that client. Office later records delivery against the individual portion.

## Entity–relationship diagram

Read a crow’s foot as “many”, a circle as “optional” and a bar as “one”. A client request has one or two portions. A planned shipment can be empty. Receipt and departure headers must have at least one posted line when their transaction commits. PK and FK columns can form composite keys. For readability, employee links at individual milestones are shown by their FK attributes. Every `*_by` column, `actor_id` and `target_employee_id` references `employee_account.employee_id`.

```mermaid
erDiagram
    direction TB

    %% Partners, catalogue, and client-owned inventory
    client ||--o{ client_supplier : authorizes
    supplier ||--o{ client_supplier : supplies
    client ||--o{ client_recipient : serves
    recipient ||--o{ client_recipient : receives
    recipient ||..o{ recipient_address : maintains
    warehouse_zone ||..o{ sku : houses
    client ||--o{ inventory_key : owns
    sku ||--o{ inventory_key : identifies

    %% Receiving
    client_supplier ||..o{ expected_delivery : authorizes
    expected_delivery ||--|{ expected_delivery_line : expects
    inventory_key ||..o{ expected_delivery_line : "identifies owner and SKU"
    expected_delivery ||--o| inbound_receipt : "is received once"
    inbound_receipt ||--|{ receipt_line : posts
    expected_delivery_line ||--o| receipt_line : "is received in full"

    %% Demand, fulfilment, and transport
    client_recipient ||..o{ client_request : permits
    recipient_address ||..o{ client_request : "supplies saved destination"
    client_request ||--|{ request_line : requests
    inventory_key ||..o{ request_line : "identifies owner and SKU"
    client_request ||..|{ operational_order : "has one or two portions"
    operational_order ||--|{ order_line : fulfils
    request_line ||..|{ order_line : "allocates requested cartons"
    operational_order ||..o{ order_hold : "has hold history"
    vehicle ||..o{ shipment : carries
    shipment |o..o{ operational_order : "groups complete portions"
    shipment ||--o| shipment_departure : "departs once"
    shipment_departure ||..|{ dispatch_line : posts
    operational_order ||..o{ dispatch_line : "pins shipment membership"
    order_line ||--o| dispatch_line : "posts stock and charge"

    %% Employee milestone FKs are named in the boxes. Audit context is optional.
    employee_account ||..o{ audit_log : acts
    employee_account |o..o{ audit_log : "is account target"
    client_request |o..o{ audit_log : "gives request context"
    operational_order |o..o{ audit_log : "gives order context"
    shipment |o..o{ audit_log : "gives shipment context"

    %% Optional Epic I
    expected_delivery ||..o| inbound_visit : "travels on one visit"
    receiving_window ||..o{ inbound_visit : groups
    receiving_window ||--o{ window_door : offers
    dock_door ||--o{ window_door : "is available in"
    window_door |o..o| inbound_visit : "is confirmed for"
    dock_door ||--o{ door_zone_distance : "starts aisle route"
    warehouse_zone ||--o{ door_zone_distance : "ends aisle route"

    employee_account {
        bigint employee_id PK
        varchar username UK
        varchar employee_name
        varchar password_hash
        enum role_code
        boolean can_dispatch
        boolean is_active
    }
    client {
        bigint client_id PK
        varchar client_name
        enum pricing_tier
    }
    supplier {
        bigint supplier_id PK
        varchar supplier_name
    }
    recipient {
        bigint recipient_id PK
        varchar recipient_name
    }
    client_supplier {
        bigint client_id PK, FK
        bigint supplier_id PK, FK
    }
    client_recipient {
        bigint client_id PK, FK
        bigint recipient_id PK, FK
    }
    recipient_address {
        bigint address_id PK
        bigint recipient_id FK
        varchar address_label
        varchar address_text
    }
    warehouse_zone {
        bigint zone_id PK
        varchar zone_code UK
        varchar zone_name
    }
    sku {
        bigint sku_id PK
        varchar sku_code UK
        bigint zone_id FK
        varchar product_description
        varchar variant
        varchar pack_description
        int units_per_carton
        boolean is_active
        decimal standard_rate_eur
    }
    inventory_key {
        bigint client_id PK, FK
        bigint sku_id PK, FK
    }
    expected_delivery {
        bigint delivery_id PK
        bigint client_id FK
        bigint supplier_id FK
        varchar authorization_note
        datetime registered_at
        bigint registered_by FK
    }
    expected_delivery_line {
        bigint delivery_id PK, FK
        bigint sku_id PK, FK
        bigint client_id FK
        int expected_cartons
    }
    inbound_receipt {
        bigint delivery_id PK, FK
        bigint supplier_id FK
        varchar supplier_delivery_ref
        datetime received_at
        bigint received_by FK
    }
    receipt_line {
        bigint delivery_id PK, FK
        bigint sku_id PK, FK
        int accepted_cartons FK
    }
    client_request {
        bigint request_id PK
        bigint client_id FK
        varchar client_reference
        bigint recipient_id FK
        bigint address_id FK
        varchar saved_address_label
        varchar saved_address_text
        date order_date
        datetime registered_at
        bigint registered_by FK
        varchar split_authorization
        datetime split_at
        bigint split_by FK
    }
    request_line {
        bigint request_id PK, FK
        bigint sku_id PK, FK
        bigint client_id FK
        int requested_cartons
    }
    operational_order {
        bigint order_id PK
        bigint request_id FK
        enum portion_slot
        enum order_status
        bigint shipment_id FK
        decimal shipping_mass_kg
        datetime ready_at
        bigint ready_by FK
        datetime cartons_returned_at
        bigint cartons_returned_by FK
        varchar cancellation_reason
        datetime cancelled_at
        bigint cancelled_by FK
        datetime delivered_at
        datetime delivery_recorded_at
        bigint delivery_recorded_by FK
    }
    order_line {
        bigint order_id PK, FK
        bigint sku_id PK, FK
        bigint request_id FK
        int cartons
    }
    order_hold {
        bigint hold_id PK
        bigint order_id FK
        varchar hold_reason
        datetime opened_at
        bigint opened_by FK
        datetime resolved_at
        bigint resolved_by FK
        varchar resolution_note
        tinyint open_slot "generated"
    }
    vehicle {
        bigint vehicle_id PK
        varchar vehicle_code UK
        enum vehicle_type
        int carton_position_limit
        decimal payload_limit_kg
    }
    shipment {
        bigint shipment_id PK
        bigint vehicle_id FK
        date working_date
        datetime loaded_at
        bigint loaded_by FK
    }
    shipment_departure {
        bigint shipment_id PK, FK
        bigint vehicle_id FK
        date working_date FK
        datetime loaded_at FK
        datetime departed_at
        smallint utc_offset_minutes
        bigint dispatched_by FK
        int occupied_positions
        decimal cargo_mass_kg
        int position_limit_at_departure
        decimal payload_limit_kg_at_departure
    }
    dispatch_line {
        bigint order_id PK, FK
        bigint sku_id PK, FK
        bigint shipment_id FK
        int shipped_cartons FK
        enum applied_tier
        decimal standard_rate_eur
        decimal discount_pct
        decimal unit_rate_eur
        char currency_code
        decimal line_amount_eur "generated"
    }
    audit_log {
        bigint audit_id PK
        datetime occurred_at
        bigint actor_id FK
        varchar action_code
        varchar entity_type
        varchar entity_key
        text details
        bigint request_id FK
        bigint order_id FK
        bigint shipment_id FK
        bigint target_employee_id FK
    }
    receiving_window {
        bigint window_id PK
        datetime starts_at
        datetime ends_at
    }
    dock_door {
        bigint door_id PK
        varchar door_code UK
    }
    window_door {
        bigint window_id PK, FK
        bigint door_id PK, FK
    }
    door_zone_distance {
        bigint door_id PK, FK
        bigint zone_id PK, FK
        decimal distance_m
    }
    inbound_visit {
        bigint visit_id PK
        bigint delivery_id FK, UK
        bigint window_id FK
        varchar truck_reference
        bigint confirmed_door_id FK
        bigint assigned_by FK
        datetime assigned_at
        decimal confirmed_carton_metres
    }
```

## Design decisions and database guarantees

| Backlog area | How the schema represents it |
| --- | --- |
| Partners and addresses · US-01, US-04 | The client–supplier and client–recipient junctions prevent duplicate links. Composite FKs require an authorized pairing and an address belonging to the chosen recipient. Each request stores the branch label and full address as selected. Both portions and the manifest read that snapshot. Client references are unique within the instructing client. |
| Inbound stock · US-25–27 | `inventory_key` identifies a client’s stock of one SKU and provides a row to lock. The SKU determines the shared home zone. The receipt uses its expected delivery’s ID as its primary key. The supplier delivery reference is unique per supplier. Each posted receipt line must match an expected SKU and its exact quantity. Receipt presence marks the expected delivery as received. |
| Demand and fulfilment · US-01–03, US-28 | `request_line` stores original quantities. `order_line` stores the cartons assigned to each operational portion. Its two FKs require that the order and SKU belong to the same original request. The unique pair `(request_id, portion_slot)` allows one `PRIMARY` and one `BACKORDER`. `PRIMARY` identifies the original operational ID throughout. |
| Preparation and holds · US-03, US-05–09 | `order_status` carries the six lifecycle states. `order_hold` stores successive holds and resolutions, with at most one open hold per portion. Readiness requires a positive confirmed mass, user and timestamp. Cancellation retains its reason, actor and time. Delivery keeps the recipient’s delivery time separate from the Office entry time and actor. |
| Trips and capacity · US-14–20, US-22–23 | A nullable FK assigns a complete portion to one shipment. `UNIQUE (vehicle_id, working_date)` enforces BR-SH-01 even for simultaneous assignments. The loading user and time identify the active confirmation. A single `shipment_departure` pins the loaded vehicle, working date and loading time. It snapshots occupied positions, cargo mass and both limits for historical utilization. |
| Ledger and charges · US-20, US-26–27, US-31–33 | `receipt_line` is a posted IN. `dispatch_line` is a posted OUT with the monetary terms for those same cartons. `v_stock_movement` combines them into one ledger with owner, SKU, quantity, direction, business time, actor and source IDs. The dispatch line’s primary key permits one posting per operational order and SKU. Its FKs require the correct shipment and exact fulfilment quantity. Triggers protect posted headers and lines from updates and deletes. |
| Authentication and history · US-09, US-12–13, US-24 | Each employee has one role. Only Office accounts may hold dispatch responsibility. Deactivated usernames stay reserved. The append-only `audit_log` records the actor, business record, action and details. Nullable request, order, shipment and target-employee FKs support history and account audits. `entity_key` also accommodates composite business keys. |
| Inbound doors · US-29–30, stretch | One physical visit links to one expected delivery and one concrete window. `window_door` lists available doors. An assignment can use only a door offered in that window, and each door can be confirmed for at most one visit there. Receipts work independently of this extension. |

**Stock arithmetic.** On hand is posted IN cartons minus posted OUT cartons. Committed is the sum of operational lines in `IN_PREPARATION` or `READY`, including held and loaded portions. Available equals on hand minus committed. The inventory view returns zero for an owner/SKU pair with no activity. No separate reservation quantity needs to be synchronized.

**Pricing.** New clients default to STANDARD. A manager maintains the STANDARD EUR rate per carton. PREMIUM applies a 10% discount and rounds the unit rate to cents before multiplication. For example, €5.55 × 0.90 gives a €5.00 unit rate. Each dispatch line stores the applied tier, STANDARD rate, discount, final unit rate and currency. MySQL computes and stores the line amount from those posted values.

## Transaction rules for the Java/JDBC implementation

Keys and checks protect individual records. The following rules involve several rows or the previous workflow state. The application service must enforce them before committing. Use one JDBC connection for the business writes and their audit entries. Roll back the whole transaction on any failure.

| Action | Checks and writes in the same transaction |
| --- | --- |
| Authenticate and audit | Re-read the actor’s active account and current permissions at the protected action boundary. Only an active Admin manages accounts. Serialize changes that could remove the last active Admin, recount under lock, and clear dispatch responsibility when an Office role changes. Provision the first Admin and its audit event together. Ordinary employees must have no direct table-write access outside the authorized application path. Exclude password hashes from audit details. |
| Register or correct | Validate the client relationship and selected address. Copy the address into the request, require at least one active, priced SKU and create matching original and operational lines with positive whole-carton quantities. Register with zero commitment. For a correction, lock and recheck the unsplit, registered order, preserve its ID, and amend both sets of lines. Freeze the original instructions and portion allocations once split. Protect the identity, pack and fixed home zone of a used SKU. |
| Receive | Lock the expectation and affected inventory keys. Verify that every expected SKU appears exactly once with its full quantity. Insert the single receipt, all accepted lines and audit entries together, then freeze the expected contents. A retry finds the existing receipt. The supplier reference also guards against reusing a delivery note for another receipt. |
| Reserve or split | Use the same all-lines reservation operation for Warehouse starts and Office splits. Serialize on the owner/SKU keys and re-read available stock. For a split require an unheld, unsplit, short registered order, client authorization, and two nonempty portions. Per SKU, immediate plus backordered equals original and immediate ≤ both original and available. Omit zero lines. Keep the primary ID, move it to `IN_PREPARATION`, and leave the backorder `REGISTERED`. A failed line check leaves the entire request as it was. |
| Pick, hold or cancel | Warehouse confirms the owner, picked cartons and mass before `READY`. Holds on pre-dispatch portions block start, readiness, loading and departure. Opening or resolving a hold preserves existing commitments. A withdrawal from a loaded trip requires physical unload, then planned unassignment. Warehouse records the return of any picked cartons before Office cancels. Invalidate a return confirmation if cartons are picked again. Cancel only the affected pre-dispatch portion, record the reason and release its commitment without posting a stock movement. |
| Plan, load or unload | An authorized Office dispatcher assigns only unheld, ready, unassigned portions and edits only planned loads. Recalculate positions from line cartons and mass once per portion whenever the load or vehicle changes. Planned overloads may be reviewed and redistributed. Warehouse may confirm loading only for a nonempty, fully committed, unheld load with both limits satisfied and all prices configured. Physical unloading clears the active loading pair and records its actor and time in history. An emptied planned trip remains reusable. |
| Depart and complete | Lock the shipment, its full membership, holds, inventory keys, vehicle and applicable pricing records. Recheck loaded state, readiness, both capacities, commitments, pricing and local working date. Post the departure, one dispatch line per member line, all `DISPATCHED` transitions and the audit events atomically. Preserve membership thereafter. A retry returns the posted result. Office may complete only a dispatched portion, once, with delivery time at or after departure. |
| Confirm dock doors, if enabled | Lock the window and validate a complete set of visits, available doors, SKU zones and distances. For each visit–door pair, sum expected cartons × aisle distance in metres. Choose a feasible one-to-one assignment with minimum total carton-metres across the window, allowing ties. Confirm all its pairs, scores, Manager and time together. An empty candidate set, missing distance or too few doors blocks confirmation. |

**Concurrent stock changes.** Create each `inventory_key` when the pair first appears on an expectation or request. In every operation that changes stock or commitments, acquire those rows in the same `(client_id, sku_id)` order with `SELECT … FOR UPDATE`. Use `READ COMMITTED` and read balances after acquiring all affected locks. Coordinate shipment membership, holds, cancellation and departure using the same shipment/portion locks and a consistent acquisition order. A retry after a deadlock starts a fresh transaction and rechecks its preconditions.

**Audit scope.** Record successful business changes from the first increment, including master data, role changes, split authorization, reservation changes, stock postings and charges. Record both operational IDs and the original quantities on a split. Give shipment actions that affect individual portions an order-linked event at the time of the action. Their histories then survive unassignment. Failed operations and successful no-change retries add no business event.

## Reading the database

| Operational question | Record or view |
| --- | --- |
| What can this client ship, and what is already reserved? | `v_inventory_balance` gives the three balances. `v_committed_line` identifies the reserving orders. `v_stock_movement` traces accepted and departed cartons. |
| What work is waiting, in progress, held or ready for Dispatch? | `v_warehouse_worklist` shows registered and in-progress portions, shortage, commitment and hold reason. `v_dispatch_queue` contains unheld, unassigned ready portions. |
| Where did the originally requested cartons go? | `v_request_fulfilment` gives original, dispatched, outstanding and cancelled cartons per SKU. For open backorders, sum lines for `BACKORDER` portions in `REGISTERED`, `IN_PREPARATION` or `READY`, grouped by client and SKU. `v_order_history` supports sorting by `occurred_at, audit_id`. |
| What is on the vehicle, and does it fit? | `v_loading_manifest` lists each member’s destination and SKU lines. `v_shipment_summary` gives the stage, totals and remaining capacity. Order mass repeats on manifest lines. Read shipment totals from the summary. |
| How many requests and departures occurred in a period? | Count `client_request` by `registered_at` and `shipment_departure` by `departed_at`. Average `v_dispatch_observation.time_to_dispatch_seconds` for departures in the period, one observation per operational portion. Use `v_departure_utilization` for historical weight and floor-position percentages. |
| What did each client owe for this trip? | Filter `v_shipment_charge_report` by shipment ID. Display the client subtotal once per client and the shipment total once per trip. Both values repeat beside each detail line. |
| Which door should serve each incoming truck? | `v_door_candidate_cost` exposes each visit–door cost and flags incomplete distance data. The application compares complete assignments using those costs. |

**Worked check from the backlog.** A client requests six cartons and authorizes four now and two on backorder. Registration counts once. The split reserves four and moves zero cartons. If the four depart at €5.00 per carton, the ledger shows four OUT and the client owes €20.00 for that trip. If Office later cancels the two remaining cartons, the original request shows six requested, four dispatched, two cancelled and zero outstanding.

**Physical conventions.** The DDL assumes a new schema, enforced `CHECK` constraints and strict SQL mode. Reject fractional carton inputs and rates with more than two decimals before binding them to integer or decimal columns. Times ending in `_at` are UTC. Java obtains the offset for the actual departure instant from the centre’s configured time zone. MySQL uses that offset to check the local working date. Business codes, usernames and external references use the database’s case- and accent-insensitive collation.

US-21 remains superseded by the vehicle/day unique key. The later carton-size pricing proposal is outside this schema.
