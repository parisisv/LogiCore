# LogiCore development roadmap

**Planning baseline · 13 December 2026 · Revision 2**  
**Last demonstrated** — I3 R2 receiving on disposable MySQL, following R1 reference data and the I1–I2 demonstrations. **Current F1 evidence** — in-memory order lookup and Registered/In Preparation worklist trace. **Current F2 slice** — standalone live JDBC client lookup remains unverified. **Next** — R3 persisted registration depends on F1 and R1. R5 receiving screens depend on F6 and R2. **Minimum submission** — I1–I6, including US-28.

LogiCore needs one reliable answer to “What happened to this client’s order?” The first submission should let an Office employee register demand, Warehouse prepare it, Dispatch put it on a vehicle, and Office confirm delivery. When stock is short, Office can record the client’s authorization, ship the available portion and keep the outstanding demand visible until a later receipt and departure. A Manager should be able to trace the result after the application restarts. Every proposed cut below preserves that chain.

[Start here](#first-working-session) · [Sub-teams](#proposed-division-of-responsibilities) · [Delivery targets](#delivery-targets) · [Work packages](#work-packages) · [All 33 stories](#story-map) · [Capacity](#capacity-and-checkpoints) · [Decisions](decisions.md)

## How to use this plan

The agreed approach uses three cumulative delivery targets, hybrid development and short manual demonstrations. **US-28 is required for Minimum.** The proposed sequence places the split in I4, integrates it with shipping in I5 and demonstrates later fulfilment in I6. Detailed task allocations, dates and method names remain planning recommendations. I1 has complete registration demonstration evidence. The F1 slice has in-memory lookup/worklist evidence only. F5 setup, R1 reference data and R2 receiving use MySQL. Persisted registration remains I3 work.

| Question | Authority |
|---|---|
| What must the business workflow do? | [Version 2 requirements](requirements/LogiCore__Business_Process_Analysis_and_MVP_Requirements_v2.md), especially §§3.1–3.2 and 5, plus explicit subsequent decisions. The backlog describes a working draft. Keep its proposed priorities visible. |
| What did the team decide, and what remains open? | [Decision log](decisions.md). Check the status and evidence before treating a proposal as binding. |
| What can we work on next? | The predecessor column below, the agreed delivery target and actual integrated work. Review the [story map](#story-map) for criteria deferred to a later increment. |
| What works today? | [Java sources](../src/), [I1 demonstration](increments/LogiCore_Increment_1.md) and observed console and Swing runs. F1 demonstrates in-memory order lookup/worklist, F3 sample selection/refresh/empty state, and F4 start/recheck/commitment behavior. These slices do not establish shared persistence. |
| How do we store it? | [ER model and transaction rules](architecture/LogiCore_ERD.md) and [MySQL DDL](../database/LogiCore_Schema.sql). The presence of tables and views establishes a design, not an installed database. |

Use this file and `decisions.md` together in `docs/`. If a root document still links to older file locations, use the paths above. For conflicts, record the affected decision and story, continue independent tasks, and resolve the conflict before merging the affected behavior.

## First working session

1. **Agree on one example.** Use Alpha, SKU `KB-01`, eight in stock and a request for four. Registration leaves eight available. Starting preparation leaves four available. Nobody posts an outbound movement during F4.
2. **Open F1, F2 and F3 together.** The Java sub-team defines order identity and a successful start. The SQL sub-team checks keys, views and JDBC setup. The GUI sub-team sketches a read-only panel from the [I1 console](../src/app/Main.java).
3. **Agree on the handoff before adding writes.** Settle reference comparison, how demo codes map to keys, the first account and local connection setup. Record the choices against O01–O03 in the [decision log](decisions.md). SQL provides one real row, Java exposes a callable operation and GUI displays the result.
4. **Review one integrated change at a time.** Record the commit and observed outcome against the task. Replan dates after seeing how much of I2 the sub-teams can finish together.

### Proposed division of responsibilities

| Sub-team and task label | Primary responsibility | First independent output | Handoff and collaboration |
|---|---|---|---|
| **Java domain model programmers** · Java | Domain classes, business rules, service methods, status changes and integration. | A controlled preparation start and a stable method contract. | Agree transaction boundaries with SQL and event-handler inputs with GUI. Reuse the same reservation logic for ordinary starts and authorized splits. |
| **SQL specialists** · SQL | Schema, keys, JDBC, queries, transaction boundaries and database consistency. | Disposable database setup notes and a query returning demo data. | Provide sample columns and rows to GUI. Agree with Java how to lock stock and save both portions atomically. |
| **GUI developers** · GUI | Swing panels, input handling, role-specific actions, refresh and demonstration flows. | A running frame with a selectable order row and detail fields. | Bind controls to Java services and verify that SQL results display accurately. Show both portions and any outstanding demand. |

Each sub-team distributes work internally and names a contact for shared tasks. Sub-team labels describe responsibilities. Members may contribute across areas. Agree on the handoff and review owner before starting a shared change.

## Delivery targets

| Cumulative target | Deliverable | What can still be missing |
|---|---|---|
| **Minimum viable submission · I1–I6** | Use Swing and shared MySQL to receive, register and reserve. **US-28 is required.** Authorize a shortage split, track both portions, prepare and ship each on its own trip, and complete each delivery. Trace the stock, charges, audit and remaining demand after restart. Include a small management summary. | Full maintenance screens, ordinary corrections and withdrawals under US-03, advanced filters, printable reports and other criteria identified below. Disclose remaining gaps. |
| **Target submission · add I7–I9** | Finish every active Must, cover US-13 and US-31–33 at their proposed priority, and add selected Should stories US-10, US-11, US-17 and US-19. Extend the split workflow with withdrawal of one portion, protected editing, richer history and printable reports. | US-22, US-23, optional automatic redistribution suggestions and dock allocation. |
| **Extended submission · add I10** | Shipment search and history, utilization and optional redistribution advice. Consider the independent dock assignment extension last. | The excluded features in the backlog stay outside all three targets. US-21 remains retired. |

**Minimum acceptance boundary.** A short order may wait when the client declines a split. The application must also support an authorized split and subsequent fulfilment. Missing that second path leaves Minimum incomplete. Other backlog priorities remain unchanged. The instructor’s assessment criteria are tracked separately under O07.

**Why pricing starts early.** The schema combines physical outbound posting and charge data in `dispatch_line`. US-20 explicitly requires pricing at load and departure. Keep valid seeded rates and the posting calculation in I6. Defer the full rate editor and printable report. Removing the calculation would also change US-20 and the DDL.

### What changes from Increment 1

| Current evidence | Next change | Risk if carried forward |
|---|---|---|
| `OrderRegistrationService` owns a private order list, uses its size for IDs and returns that size for both counts. | Use separate request and operational identities. Let MySQL generate persistent keys. Count distinct requests and orders separately. | Restart collisions, two counts for one split request, and orders invisible to other sessions. |
| `ClientRequest` saves address text, and `OrderLine` copies the entire requested quantity. | Capture address ID, saved label and text. Support a positive portion quantity independent of the original request. | An address edit can change history during reconstruction or a split can double demand. |
| `OperationalOrder.status` is final and `OrderStatus` contains only `REGISTERED`. | Add allowed transitions as each workflow arrives. Use controlled methods and a way to restore persisted state without re-registering. | A public status setter could bypass readiness, shipment and audit rules. |
| `Inventory.available()` returns on-hand. `StockMovement` describes inbound receipts only. | Keep I1 intact as a console example. On the shared path read posted movements and active commitments from existing views. | Duplicate reservations or an incorrect stock deduction at preparation. |
| `Employee` checks active Office registration. `AuditLog` stores events in memory. | Resolve the active account and dispatch permission on protected actions. Save audit events in the same transaction from the first persistent write. | A stale session can act after deactivation or the audit trail can diverge from the order. |
| `Main` seeds all examples. Use the current package names wherever older instructions differ. | The reviewed entry point is `src/app/Main.java` (`app.Main`). Use a distinct desktop entry point if keeping both launch modes. | Misleading setup instructions or a demo that silently resets shared data. |

## Dependency graph

Arrows show required capabilities. The package tables give the exact integration prerequisites. A sub-team can prepare a layout, SQL query or pure calculation from an agreed example while an upstream task is in progress.

```mermaid
flowchart TD
    I1["I1 · Registration demo"] --> A["I2 · Order and reservation rules"]
    I1 --> B["I2 · Accounts, JDBC and audit"]
    I1 --> C["I2 · Swing shell"]
    B --> R["I3 · Receipt and stock"]
    B --> O["I3 · Persisted registration"]
    C --> O
    R --> W["I4 · Reserve, hold and prepare"]
    O --> W
    A --> W
    W --> S["I4 · Split and retain demand"]
    S --> L["I5 · Load whole portions"]
    W --> L
    R --> P["Rates and owner balances"]
    L --> D["I6 · Atomic departure"]
    P --> D
    D --> M["I6 · Deliver and reconcile"]
    S --> M
```

```mermaid
flowchart TD
    Base["Shared accounts and catalogue"] --> Edit["I7 · Maintenance"]
    Split["I4–I6 · Linked portions"] --> Join["Review remaining demand"]
    Trip["Unload and unassign"] --> Cancel["I8 · Withdrawal"]
    EditOrder["I8 · Correct unsplit orders"] --> T
    Cancel --> Join
    Edit --> T["I9 · Target demonstration"]
    Join --> T
    Post["Posted departures"] --> Reports["History and reports"]
    Reports --> T
    T --> Fleet["I10 · Shipment insights"]
    T --> Dock["I10 · Optional doors"]
```

The main dependency chain runs through access, stock, reservation, authorized split, readiness, shipment and delivery. A capacity overload only permits moving whole portions. It never authorizes a shortage split. A duration-based critical path requires actual estimates.

### Which work can overlap?

| Once this is available | Open this work in parallel | What must come together |
|---|---|---|
| I1 demo | F1, F2 and F3 | F1 feeds F4. F1 and F2 enable F5. F3 and F5 meet in F6. |
| F5 accounts and audit | R1, the final F6 binding and, if there is capacity, the M1 account editor | Avoid sub-teams editing the access service at the same time. |
| R1 linked reference data | R2 receiving and R3 registration | GUI can bind R4 and R5 as each service lands. R2 and R3 feed W1. |
| W1 shared reservation | W2 readiness rules and X2 authorized split | W3 supplies the worklist. W4 joins X2 and W3 so both portions are visible. |
| W2 ready rules | W3 worklist and L1 capacity calculation | L4 needs the W4 portion selection and L3 loading service. |
| L2 trip membership | L3 loading and D1 departure storage | D2 needs both. Do not wire departure to a placeholder write. |
| D2 posted departure | D3 delivery and D4 linked history | D5 integrates L4, D3 and D4. It covers the 25 new Minimum packages plus I1, including X2 and W4. |
| Minimum stable | I7 maintenance, X1 corrections and X3 withdrawal | X4 and X5 add editing safeguards, cancellation and deeper search. T4 covers all 38 rows through Target, including I1. |

## Work packages

**Reading the tables.** The first sub-team listed leads the task. The other sub-teams provide the specified integration work. Prerequisites must be integrated before the task counts as complete. Each increment retains earlier submission gates. Names in backticks are proposed contracts unless identified as existing code. Reuse classes that already own the behavior.

Each row connects a feature to its class or method, data and an observable result. Treat that result as a short manual demonstration. No unit-test project, fixtures framework, test dependencies or separate testing phase are planned.

### I1 · Demonstrated registration

Office can record demand, preserve its address and see availability. The console runs in one process.

| ID and sub-teams | Requires | Stories | Implementation and collaboration | Show at handoff |
|---|---|---|---|---|
| **I1** · — | — | US-01, US-12, US-24 | `Main` calls `OrderRegistrationService.register(...)`, creates a `ClientRequest` and an `OperationalOrder` and records two `AuditEntry` objects. | The five I1 examples end at three requests, three operational orders and six audit entries. Sign-in, shared persistence and durable audit remain open. |

The team demonstrated I1. Keep the existing five cases as a reference when changing registration. Distinguish that evidence from future shared-database behavior.

### I2 · Start preparation and establish shared access

Warehouse needs to start a complete order without taking cartons from another client. Establish the connection and desktop login in parallel with that domain behavior.

| ID and sub-teams | Requires | Stories | Implementation and collaboration | Show at handoff |
|---|---|---|---|---|
| **F1** · Java + SQL | I1 | US-01, US-05, US-12 | Agree on key types, address snapshot, roles and display fields. Specify `OperationalOrder.startPreparation(...)`, lookup by ID and `Inventory.available(...)`. Keep the console runnable. | Trace one order from displayed code to request, owner, SKU and status. Resolve O01–O02 before storing new records. |
| **F2** · SQL | I1 | US-12, US-24, US-25, US-31 | Review the core DDL in an isolated MySQL schema. Document driver placement, local settings, bootstrap and synthetic IDs. Build `ConnectionFactory.open()` and a read-only query. Omit optional Epic I. | Java reads a real client or an empty result from the intended schema. Record setup without credentials. |
| **F3** · GUI | I1 | US-02, US-12 | Build `DesktopMain`, `MainFrame` and a read-only `OrderPanel`. Use a labelled sample from I1. Provide selection, empty state and refresh. | Select a row to display owner, reference, saved destination and status. No handler changes domain state. |
| **F4** · Java | F1 | US-05, US-27 | Give the demo one shared order collection. Add `IN_PREPARATION` and derive commitments from eligible lines. Implement `PreparationService.start(...)` using `checkAllLines(...)`. Check actor, hold and status before transition. Preserve audit events. | Start four of eight. Four remain available. A repeat changes nothing. If one SKU is short, every line stays uncommitted. This is the in-memory rehearsal. |
| **F5** · SQL + Java | F1 F2 | US-12, US-24 | Resolve O03. Provision the first Admin and its audit event together. Build `AuthService.signIn(...)`, `requirePermission(...)` and `AuditService.record(connection, ...)`. Establish the service transaction and an audited setup for demo accounts and reference data. | Active accounts can sign in. Show a denied action, a successful audited write and one failed audit write rolling back its business change in the disposable schema. |
| **F6** · GUI + Java | F3 F5 | US-12, US-24 | Connect `LoginPanel`, show permitted actions and bind one real read. Pass the session identity through service calls. Keep blocking JDBC work off Swing's event thread. | Two roles see different actions. An empty lookup displays a useful message. The sample row is absent from shared mode. |

Show F4 and F6 as two demonstrations. I2 does not establish shared reservations. Freeze the key and transaction conventions before connecting registration and receiving.

**F1 partial implementation status.** The current in-memory slice adds order-ID lookup, a Registered/In Preparation worklist and active-role read checks. It displays owner, request reference, recipient, saved address, SKU, zone and status in the console. It does not add MySQL key mapping, persisted records, shared inventory commitments, sign-in, durable audit, or a preparation start operation. Treat this evidence as F1 trace support only, not as completion of F1's shared database contract or of US-05/US-12.

**F2 partial implementation status.** The console implements a parameterized JDBC client read by generated database ID and an explicit empty-result path. A live read has not been demonstrated because no local connection settings were available and the schema script was not executed. The current slice does not provision the schema, seed client data, authenticate application users, audit writes, or persist operational orders. Keep the schema setup and credentials outside the code change.

**F3 demonstration status.** The Swing sample-order view has been demonstrated. Selecting the row shows the owner, reference, recipient, saved destination and status. Two refreshes retained one row and the same details. The empty demonstration displayed a clear no-orders message. The view uses in-memory sample data and an active Office demo actor through the existing role-checked lookup. It does not demonstrate sign-in, authorization denial, shared reads, search by ID or reference, or client/status/date filters. These remain outside F3's read-only sample slice or unverified in this demonstration. F6 owns authenticated role-specific UI and a real read.

**F4 demonstration status.** The console starts an unheld registered order for an active Warehouse actor after checking all lines against current availability. The confirmed run showed four of Alpha's eight `KB-01` cartons committed and four available. A repeat was rejected without an additional audit event. A second Alpha order became short after the first start and remained registered with all lines uncommitted. Office was denied, and a Beta order reserved Beta's stock independently. The five I1 registration cases retained their expected request/order/audit counts. Hold rejection, inactive actors, concurrent attempts, and arbitrary US-27 balance lookup were not demonstrated. Database locking, persistent audit, movement history, and shared visibility belong to later packages.

### I3 · Receive stock and persist the original request

Office records an expectation, Warehouse confirms it and Office sees the balance when registering. Registration still works for a client with zero stock. Receiving and registration are independent transactions.

| ID and sub-teams | Requires | Stories | Implementation and collaboration | Show at handoff |
|---|---|---|---|---|
| **R1** · SQL | F5 | US-04, US-14, US-25, US-31 | Provide `ReferenceQueries` for supplier and recipient links, addresses, SKU packs, zones, rates and vehicles. Use setup data for two owners, two suppliers and at least one priced SKU. Ensure `inventory_key` exists at first expectation or request. | Both owners see their own links. One recipient can have two addresses. The stock view returns zero for a pair without receipts. |
| **R2** · SQL + Java | R1 | US-26, US-27 | Implement `ReceivingService.expect(...)` and `confirmReceipt(...)`. Record authorization and expected lines. Lock the expectation and sorted owner/SKU keys, compare exact line sets, insert `inbound_receipt` and `receipt_line` rows and audit. Receipt presence closes the expectation. | Expecting eight adds zero. Confirming all eight posts eight once. A missing line, short count, duplicate supplier reference or repeat confirmation cannot add more stock. |
| **R3** · Java + SQL | F1 R1 | US-01, US-04, US-24 | Adapt `OrderRegistrationService.register(...)` to use database lookups and generated keys. Store `client_request`, `request_line`, the `PRIMARY` `operational_order`, `order_line` and audit rows together. Preserve saved label and text. Handle `uq_request_ref` at the write boundary. | A new request survives restart. The same client cannot register a reference twice. Another client can reuse it. Shortage still records full demand with zero commitment. |
| **R4** · GUI + Java | F6 R3 | US-01, US-02 | Connect `RegistrationPanel` and `OrderPanel` to dependent client, recipient and address selections. Add a line table. Show ID, available quantity and shortage. Allow lookup by ID or reference. | Reopen an order with its original address. Reject an unrelated address. Distinguish two clients using the same reference. |
| **R5** · GUI + SQL | F6 R2 | US-26, US-27 | Build two role-specific actions on `ReceivingPanel`. Display expected lines, home zones, accepted counts and supplier reference. Refresh `StockPanel` from `v_inventory_balance` and `v_stock_movement`. | Warehouse sees the expectation after refresh. Only the full confirmation changes the owning client's stock. |

Demonstrate the two paths together. Receive eight for Alpha, register four and still see eight available after reopening the order. The shared desktop now uses database rows throughout.

**R1 handoff record.** The live disposable-MySQL walkthrough was confirmed on 27 December 2026. It covers Office partner and address lookups, Manager catalogue and fleet setup, tier and rate reads, zero balances for pairs without receipts, role rejection and audited writes. Partner and catalogue maintenance, shipment behavior, existing PREMIUM-client reads and historical protection remain later US-04, US-14, US-25 and US-31 work. See [E05](decisions.md#evidence--demonstrations-and-remaining-gaps) and the [R1 walkthrough](../README.md#demonstrate-r1-reference-data).

**R2 handoff record.** The confirmed manual demonstration covered expectation entry, full receipt, repeat rejection and positive stock for Alpha while Beta stayed at zero. R2 creates inventory keys inside the expectation transaction. R3 must do the same for the first request. R4/R5 desktop integration remains pending. See [E06](decisions.md#evidence--demonstrations-and-remaining-gaps) and the [R2 walkthrough](../README.md#demonstrate-r2-receiving).

#### R2 follow-up checks

| Scope | Evidence still needed for the final walkthrough |
|---|---|
| R2 review fixes | Run the [unknown SKU and auto-commit checks](../README.md#r2-review-checks). Recheck a valid expectation and receipt after the changes. |
| US-26 · Line matching | Receive two SKUs in reverse input order and verify one IN movement per SKU. Try missing, extra, duplicate, short and excess lines against a pending expectation. Each failure must leave the entire receipt unposted. |
| US-26 / US-27 · Ownership | With authorized links to both suppliers and fresh balances, receive 3 and 5 of one SKU for Alpha from different suppliers, then 4 for Beta. Verify three traceable receipts and balances of 8 and 4. Reject a reused reference for the same supplier and allow it for a different supplier. |
| US-12 / US-24 · Permissions and atomicity | Verify wrong-role and unlinked-supplier rejection, then force an audit failure and check rollback of all business rows and stock effects. Overlap two Warehouse confirmations using different references for one delivery. Verify one receipt, one set of movements and one confirmation event. |
| US-27 · Later integration | R5 covers role-based balance and movement displays. W1 and X2 cover commitments and splits, D2 outbound posting and X5 filters and source navigation. Verify 8 on hand minus 3 committed leaves 5 available, so demand for 6 is short by 1 regardless of Beta's stock. Check held and loaded commitments and concurrent operations for negative balances. |

### I4 · Reserve, split a short request and prepare each portion

Warehouse sees both waiting and active work. A hold blocks progress without releasing an existing commitment. Confirming packed mass makes the portion eligible for a trip. For US-28, Office records the client’s authorization before starting a partial quantity. X2 uses the reservation service and confirmed receipt data. Ordinary corrections in X1 can follow later.

| ID and sub-teams | Requires | Stories | Implementation and collaboration | Show at handoff |
|---|---|---|---|---|
| **W1** · SQL + Java | F4 R2 R3 | US-05, US-27 | Bind `PreparationService.start(...)` to JDBC. Lock the order and sorted `inventory_key` rows, reread `v_inventory_balance` and reuse `checkAllLines(...)`. Update `order_status` and write audit entries. Read `v_committed_line` for drill-down. | After starting four, show 8 on hand, 4 committed, 4 available. A competing order for five stays registered. Only this client's stock counts. |
| **W2** · Java | W1 | US-05, US-06, US-07 | Implement `hold(reason)`, `resolveHold(note)` and `markReady(pickConfirmed, massKg)` through services. Persist `order_hold`, actor and time, and positive packed mass. Recheck open holds on protected transitions. | Held work stays visible. A hold or zero mass prevents readiness. Resolving and confirming the correct owner's pick with positive mass retains the commitment and posts no movement. |
| **W3** · GUI + SQL | R4 R5 W2 | US-05, US-06, US-07, US-18 | Use `v_warehouse_worklist` for `WorklistPanel`. Group lines under operational ID. Show zone, saved destination, owner, quantity, shortage or commitment and hold reason. Add start, resolve and ready controls. Allow holds on ready orders through detail. | Refresh from another role. Started work stays visible. Ready unheld portions move to v_dispatch_queue. Held ready portions stay out of that queue. |
| **X2** · Java + SQL | W1 R2 R3 | US-01, US-05, US-24, US-27, US-28 | Call `SplitService.preview(...)` and `confirmAuthorized(...)`. For an unheld, unsplit, short PRIMARY in REGISTERED, require the client’s authorization. Lock request, order and owner/SKU keys. Recheck availability. Save positive lines for two nonempty portions, start the original ID through W1 and create one registered BACKORDER. Audit the agreement, actor, time, both IDs and original quantities in the same transaction. | Of six requested, four are committed and two are on backorder. On-hand stock stays four. A stale allocation or repeated confirmation cannot create another portion or duplicate a commitment. |
| **W4** · GUI + Java + SQL | W3 X2 | US-02, US-05, US-06, US-09, US-28 | Add Office split preview, authorization and confirmation. Show requested, available, agreed now and balance per SKU. Refresh both worklist rows. Open either ID to see the same saved destination and original request, both statuses, and quantities from `v_request_fulfilment`. | Without authorization all six remain registered. After confirmation the primary is in preparation and the backorder is registered. A new receipt does not start it automatically. Each portion requires its own pick and positive mass. |

**I4 handoff.** Demonstrate both ordinary reservation and the authorized split. If W1 is blocked, continue independent screen and query work. Keep I4 open until both portions can be retrieved and prepared independently.

### I5 · Plan trips and confirm physical loading

Dispatch groups whole ready portions, possibly for different clients and addresses. Warehouse loads or unloads a vehicle. Both actions preserve on-hand stock and commitments.

| ID and sub-teams | Requires | Stories | Implementation and collaboration | Show at handoff |
|---|---|---|---|---|
| **L1** · Java | W2 R1 | US-14, US-15, US-16 | Model `Vehicle`, `Shipment` and `capacityFor(...)`. Sum cartons from lines and mass once per portion. Use positive limits. Compute used and remaining positions and kg separately. Show excess while planning. | With 4 positions and 1,000 kg, block loading 5 at 800 or 4 at 1,050. Exactly 4 at 1,000 fits. Two equal order masses both count. |
| **L2** · SQL + Java | L1 | US-14, US-18 | Implement `planTrip(...)`, `assign(...)`, `remove(...)` and `changeVehicleOrDate(...)` for planned trips. Lock trip and portions. Recheck queue eligibility, the single assignment FK and `uq_vehicle_working_date`. Return the conflicting trip ID if occupied. | Two clients share a trip. A removed unheld portion returns to the queue. An emptied planned trip is reusable. Reject a second trip for that vehicle and date. |
| **L3** · Java + SQL | L2 | US-07, US-16, US-20, US-31 | Implement `LoadingService.confirmLoad(...)` and `unload(...)`. Require Warehouse, a nonempty ready load, full commitments, no holds, valid rates and both limits for loading. Set or clear loading user and time together. Record both events and order links. | Loading freezes trip edits. A new hold blocks departure but allows full unloading. Unload restores Planned, keeps holds and commitments and permits unassignment. Require fresh loading. |
| **L4** · GUI + Java | W4 L3 | US-14, US-15, US-16, US-18, US-20, US-28 | Select each eligible portion by its own ID. Bind `TripPanel` to the queue, `v_shipment_summary` and destinations. Show order ID, client/reference, recipient, address, cartons, mass and readiness date. Separate dispatch edits from Warehouse loading actions. | Recalculate both remaining limits after an edit. Show the overloaded measure, remove an order and load. Unload leaves the ledger unchanged. |

Show a load, a hold, physical unload, removal and fresh load. Show that assigning the primary leaves its registered backorder outside the load. Keep the vehicle/day uniqueness rule. Do not schedule work for US-21.

### I6 · Post departure, confirm delivery and trace the result

One authorized departure updates all included portions and each owner's inventory. Office subsequently completes individual portions. Managers can trace the result.

| ID and sub-teams | Requires | Stories | Implementation and collaboration | Show at handoff |
|---|---|---|---|---|
| **D1** · SQL | R1 L2 | US-20, US-23, US-31, US-32 | Prepare parameterized departure and line writes, including the loaded version, UTC offset, cargo and both limit snapshots. Map tier, rate, discount, EUR and unit rate into `dispatch_line`. Use the generated amount. Supply charge, balance and history reads. | Review a multi-line load and show one row per order/SKU. Verify keys and values against the DDL before exposing departure. Resolve O04 on local time. |
| **D2** · Java + SQL | D1 L3 | US-07, US-20, US-24, US-27, US-28, US-32 | Implement `DepartureService.depart(...)` as the sole departure command. Recheck the locked load, recalculate terms with `Pricing.unitRate(...)`, post all lines and status transitions and append all audit events together. | One departure, one OUT and one charge per shipped line. A blocked or failed attempt leaves the complete load in place. A retry yields the existing result. |
| **D3** · Java | D2 | US-08, US-09, US-28 | Implement `DeliveryService.confirmDelivery(...)` for Office. Read the actual departure. Save delivery time, recording time and actor separately. Reject early delivery and prevent repeated completion. | Only the selected dispatched order becomes completed. Shipment, sibling portions, charges and stock are unaffected. |
| **D4** · SQL | D2 X2 | US-02, US-09, US-10, US-11, US-24, US-28 | Provide `HistoryQueries.forOrder(...)` from `v_order_history`, a Manager audit list and distinct request and departure counts. Link the split to both portions. Refresh dispatched, outstanding and cancelled quantities by SKU. Sort events by business time then audit ID. Keep history read-only. | A split counts once as demand. Trace each portion to its own trip. A Manager can trace an actor and departure. |
| **D5** · GUI + Java | L4 D3 D4 | US-08, US-09, US-20, US-24, US-28, US-32 | Connect the dispatch action to the trip screen, show departure on the order screen, add Office completion and Manager history with counts. Show a posted charge subtotal from the database. | Run both Minimum walkthroughs. Trace the balance from the first trip to zero after the second. Reopen the desktop application. Previously completed orders remain discoverable with the correct timeline. |

**Minimum submission review.** Confirm the integrated I2–I6 chain, including the US-28 example under [Minimum and target walkthroughs](#minimum-and-target-walkthroughs). Require a trace from original demand to both departures, independent delivery confirmations and zero outstanding cartons. Record remaining omissions by story ID.

### I7 · Replace prepared data with controlled maintenance

The target gives staff the ability to maintain accounts, partners, products and vehicles. These tasks can start as soon as their contracted reads and permissions exist. Use one reusable list/detail layout.

| ID and sub-teams | Requires | Stories | Implementation and collaboration | Show at handoff |
|---|---|---|---|---|
| **M1** · SQL + Java | F5 | US-12, US-13, US-24 | Build `AccountService.findByUsername(...)`, `create(...)`, `changeRole(...)` and `deactivate(...)`. Preserve IDs and retired usernames, clear dispatch rights on a role change and serialize the last-Admin check. Audit both actor and target IDs. | Deactivation blocks the next protected action in an open session. Past events retain the employee. A last-Admin change is refused. |
| **M2** · Java + SQL | R1 R3 | US-04, US-25, US-31 | Use `PartnerService.save(...)`, `linkSupplier(...)`, `linkRecipient(...)` and `saveAddress(...)`. Enforce unique many-to-many links, multiple addresses and protected references. New clients default to `STANDARD`. Only Manager changes tiers. | An address edit affects new selections only. Old orders and manifests retain their saved destinations. A supplier can serve two clients. |
| **M3** · SQL + Java | R1 L1 | US-12, US-14, US-25, US-31 | Support `CatalogueService.saveSku(...)`, `setRate(...)`, `changeTier(...)` and `saveVehicle(...)`. Preserve used packs and zones. Read `v_sku_rate`. Protect vehicle history and validate positive limits. Keep tier and SKU rate updates Manager-only. | A changed pack gets a new SKU. Reject missing or invalid outbound pricing. EUR 5.55 displays PREMIUM EUR 5.00. A vehicle edit does not alter a posted snapshot. |
| **M4** · GUI + Java | M1 M2 M3 F6 | US-04, US-12, US-13, US-14, US-25, US-31 | Bind role-specific list and edit panels to the three services. Reuse the same linked lookups for order and receipt entry. Supply search, save and refresh with readable validation messages. | Create a new linked partner, priced SKU and authorized employee through the UI. Use the new records for a subsequent operation. Office cannot edit Manager rates. |

Replace hardcoded choices in shared mode. Check one account change and one catalogue edit. Keep a documented bootstrap path for the first Admin.

### I8 · Correct an unsplit request or withdraw a portion

Build on the two-portion workflow delivered in I4–I6. Add ordinary correction for eligible unsplit orders, protect split instructions and support the client’s withdrawal of an unshipped portion.

| ID and sub-teams | Requires | Stories | Implementation and collaboration | Show at handoff |
|---|---|---|---|---|
| **X1** · Java + SQL | R3 W1 X2 | US-01, US-03, US-24 | Implement `OrderService.correctRegistered(...)`. Lock and validate an unsplit Registered request using registration rules. Preserve identity, update the request and its original and operational lines in one transaction. Reject protected changes after split or progression. | A valid correction keeps the same IDs and adds an event. Neither a ready order nor a registered backorder permits a rewrite of protected details. |
| **X3** · SQL + Java | W2 L3 D2 | US-03, US-07, US-14, US-20 | Implement `confirmReturn(...)` for Warehouse and `cancelPortion(reason)` for Office. Recheck pre-dispatch status, no assignment and return of picked goods. Record actor, time and reason. Invalidate a return if re-picked. A hold permits withdrawal. Resolve O05. | From Loaded, unload all, unassign one, confirm any return, cancel that portion only. Release its commitment once, post no movement or fee and preserve its sibling. Reject a dispatched portion. |
| **X4** · GUI + Java | X1 X3 W4 L4 | US-02, US-03, US-07, US-28 | Add correction, return and cancellation controls to the existing detail panel. Protect the original request and allocations after a split. Refresh both portions and show the withdrawal reason. | Cancelling the unshipped balance preserves the primary’s delivery, charges and history. No extra shipment or movement is created. |
| **X5** · SQL + GUI | W4 X3 D4 R4 R5 | US-02, US-09, US-24, US-27, US-28 | Complete search by ID, reference, client, status and date, plus empty results. Extend the existing portion view with withdrawal details. Add linked order history, Manager audit filters and movement drill-down by owner, SKU, date, direction and source. Bind results to the existing panels. | From either order see four dispatched, two cancelled and zero outstanding. Find a hold resolution and a prior assignment after removal. Open a movement's receipt or shipment and the orders behind a commitment. |

Compare the I6 fulfilled example with a separate request whose waiting balance is withdrawn. Validate both outcomes against the same reconciliation rule.

### I9 · Close the target and explain the operation

A dispatcher can rebalance trips. Warehouse can print a manifest. Office and management can explain demand, completed movements and charges from posted facts.

| ID and sub-teams | Requires | Stories | Implementation and collaboration | Show at handoff |
|---|---|---|---|---|
| **T1** · SQL + GUI | D4 X5 | US-10, US-11 | Build `ReportingQueries.dashboard()` and `periodSummary(...)`. Count original requests by registration date, operational portions by status, holds separately, open backorders and distinct trips by actual departure. Use `v_dispatch_observation` for elapsed time. Show outstanding backorder cartons by owner and SKU. | Refresh a split request. Two portions still count as one request. A cancelled or undeparted portion contributes no time observation. Display cartons and orders as distinct measures. |
| **T2** · GUI + Java | L4 X4 | US-14, US-16, US-17, US-19 | Add clear overload feedback, move complete portions by planned removal and reassignment and recompute after each change. Print a Warehouse table using `v_loading_manifest` and `v_shipment_summary`. Keep owner, reference, recipient, snapshot address and SKU lines. | Moving a whole order relieves overload without splitting demand. Print only current members and count each order's mass once. |
| **T3** · GUI + SQL | D2 M3 X4 | US-31, US-32, US-33 | Use `ChargeReport.byShipment(...)` and `v_shipment_charge_report`. Bind an Office/Manager print action. Include departure, currency, original references, IDs, SKUs, cartons, applied terms, line amounts and subtotals. Display repeated aggregate values once. | No report for a planned or loaded trip. After a rate edit the first report reproduces the original sum. Only the later dispatch uses changed terms. |
| **T4** · Java + SQL + GUI | D5 M4 X4 X5 T1 T2 T3 | US-02, US-03, US-05, US-08, US-09, US-12, US-20, US-24, US-27, US-28, US-32 | Walk through the target example. Check the role and audit coverage of each implemented write. Refresh setup instructions, application status, screenshots or demo notes and outstanding criteria. Reconcile all active Must rows against the backlog. | Demonstrate Office, Warehouse, Manager and Admin permissions, including Office dispatch responsibility. Record any unmet criteria explicitly before describing the target as reached. |

**Target submission review.** Each Must criterion has an implemented path or a declared gap. A remaining Must gap prevents a claim of full Target coverage. Review the proposed Must items separately if their priority changes.

### I10 · Extended capabilities

Choose independent enhancements in the available time. Begin with existing reads. Dock recommendations remain optional and never obstruct receiving.

| ID and sub-teams | Requires | Stories | Implementation and collaboration | Show at handoff |
|---|---|---|---|---|
| **E1** · GUI + SQL | T4 | US-22, US-23 | Add `ShipmentPanel.findByIdOrVehicle(...)`, order-to-trip navigation and status history. Use `v_departure_utilization` to report mean per-trip payload and position percentages for a selected period. | Find a departed trip from its order. A later fleet capacity change leaves both historical percentages unchanged. |
| **E2** · Java | T4 | US-17 | Optionally add `suggestMoves(...)` for whole orders. Recalculate both limits and let Dispatch confirm through the existing planned-edit actions. Do not promise an optimal route or trigger US-28. | A suggestion changes nothing until confirmed. The dispatcher can still redistribute manually. |
| **E3** · SQL + GUI | T4 | US-29 | Enable the optional tables. Link one expected delivery per `inbound_visit`, list `window_door` choices and aggregate expected cartons by home zone. Read `v_door_candidate_cost` and identify missing inputs, including a window with no available doors. | A missing distance or reused delivery prevents allocation. Ordinary receiving remains available. |
| **E4** · Java + SQL + GUI | E3 | US-30 | Build `DoorAllocationService.recommend(...)` and `confirm(...)`. Minimize total carton-metres across all feasible distinct door assignments. Recheck the window and persist all pairs, scores, Manager and time together with audit. See P06. | The two-visit example costs 80 carton-metres versus 160 swapped. Too few doors yields an explanation. Confirmation posts no inventory. |

**Extended review.** E1, E2 and the E3–E4 path are independent options after the target. No appointment generation, rescheduling, energy estimate, client portal or invoicing is included.

## Story map

The 33 entries comprise **20 active Must, 4 proposed Must, 5 active Should, 1 Could, 2 Stretch and 1 retired**. The first column preserves the source wording. The other columns describe planned coverage. All partial rows retain their remaining acceptance criteria. Task references identify the primary implementation or follow-up demonstration. The full criteria remain in §5 of the backlog.

| Story | Backlog priority | Minimum coverage through I6 | Target additions or extended work |
|---|---|---|---|
| **US-01** Register a new order | Must | I1 R3 R4 X2 · Register once and retain the original request through the split. | X1 · Reuse the registration rules for unsplit corrections. |
| **US-02** Search and review orders | Must | R4 W4 D4 · Open either ID or reference to see original demand, both portions, saved destination, progress and remaining quantities. | X4 X5 · Full filters, empty results and withdrawal details. |
| **US-03** Correct an order or record a pre-dispatch cancellation | Must | Deferred. Registration is available, corrections and withdrawal are not. | X1 X3 X4 X5 · Unsplit edits, return and cancellation with history. |
| **US-04** Maintain clients, suppliers, recipients and addresses | Must | R1 R3 · Use prepared links and preserve the selected address. | M2 M4 · Maintain partners and relationships without changing historical destinations. |
| **US-05** View pending and in-progress preparation work | Must | F4 W1 W2 W3 X2 W4 · Reserve all eligible lines. Show both an Office-started primary and queued backorder with owner, zone, status and shortages. | X4 · Refresh the worklist after withdrawal. |
| **US-06** Complete order preparation | Must | W2 W3 W4 · Confirm each portion’s pick and positive packed mass separately. Retain its commitment. | X4 · Protect readiness history during withdrawal. |
| **US-07** Report and resolve preparation issues | Must | W2 W3 L3 D2 · Preserve holds and block starts, readiness, loading and departure. | X3 X5 · Confirm withdrawal and trace resolution history. |
| **US-08** View departure and record delivery confirmation | Must | D2 D3 D5 · Confirm each delivery once without changing its sibling’s status, stock or charges. | T4 · Recheck alongside withdrawal. |
| **US-09** View order history | Must | W4 D4 D5 · Show the original instruction, split, both operational IDs and their separate timelines. | X5 · Extend search and expose cancellation and resolution details. |
| **US-10** View operational dashboard | Should | D4 D5 · Basic counts only. | T1 · Refresh distinct demand, portion statuses, holds and open backorders. |
| **US-11** Generate basic performance reports | Should | D4 D5 · Total requests and departures only. | T1 · Period filters, elapsed time per dispatched portion and outstanding backorders. |
| **US-12** Access the application according to role | Must | F5 F6 · Authenticate, then recheck permissions across I3–I6. | M1 M4 T4 · Enforce active-user changes on all new actions. |
| **US-13** Manage employee accounts | Proposed Must | F5 · Bootstrap accounts only. | M1 M4 · Admin actions, role updates, deactivation and last-Admin guard. |
| **US-14** Create and manage shipments | Must | R1 L2 L4 · Plan, assign, remove and reuse. Ship whole portions independently and enforce one vehicle trip per day. | M3 M4 · Fleet editing. |
| **US-15** Calculate shipment weight | Must | L1 L4 · Recalculate cartons and mass on every edit. | T2 · Check totals against a multi-line manifest. |
| **US-16** Validate vehicle loading capacity | Must | L1 L3 L4 D2 · Show both limits and revalidate at loading and departure. | T2 · Review after redistribution. |
| **US-17** Assist with splitting overloaded shipments | Should | L2 L4 · Manual removal and recalculation underpin assistance. | T2 · Guided redistribution. E2 · Optional suggestions. |
| **US-18** View unassigned orders | Must | W3 W4 L2 L4 · Show each unassigned, unheld ready portion separately. Remove it on assignment and restore on removal. | X4 · Review queue after withdrawal. |
| **US-19** Generate a loading manifest | Should | Deferred. Planning uses on-screen load details. | T2 · Printable manifest with saved destinations. |
| **US-20** Confirm shipment loading, unloading and dispatch | Must | L3 L4 D1 D2 D5 · Load, unload and post each trip atomically. Deduct and charge only the portions on that trip. | X3 T4 · Unload and remove a portion before withdrawal. |
| **US-21** Prevent conflicting shipment assignments | Retired | Retired. BR-SH-01 is enforced by L2 and D2. | No implementation or scheduling tasks. |
| **US-22** View shipment progress and associated orders | Should | L4 D5 · Trip membership and current status only. | E1 · Search, navigation and shipment-specific history. |
| **US-23** Monitor vehicle capacity utilization | Could | D1 D2 · Record both numerator and limit snapshots. | E1 · Display both percentages and period averages. |
| **US-24** System-wide audit trail | Must | I1 F5 D4 D5 · Local creation events in I1. All shared writes audited, Manager list. | M1 X5 T4 · All role, filter, entity and history obligations. Apply to future writes too. |
| **US-25** Define carton SKUs and home zones | Must | R1 · Seeded, uniquely identified packs and home zones. | M3 M4 · Protect referenced products, packs and zones. |
| **US-26** Register an expected delivery and confirm an inbound carton receipt | Must | R2 R5 · Expectation and full receipt with supplier trace and retry protection. | M2 X5 · User-maintained links and source navigation. |
| **US-27** Check a client’s SKU balance and trace its movements | Must | R5 W1 X2 D2 · Show balances and movement sources. Split changes commitment only. A confirmed receipt can enable the backorder. | X5 · Full filter set and commitment drill-down. |
| **US-28** Split a short client request once and retain the outstanding demand | Must | **Required by I6.** W1 X2 W4 · Authorize once and retain the balance. R2 R5 L4 D2–D5 · Receive, prepare, dispatch and complete the remainder separately. Reconcile all quantities by SKU. | X3 X4 X5 · Add the US-03 withdrawal alternative and its history. |
| **US-29** Review the expected inbound workload for a receiving window | Stretch | Deferred. | E3 · Window, visits, distances and workload. |
| **US-30** Recommend and confirm inbound doors | Stretch | Deferred. | E4 · Minimize and confirm door assignments. |
| **US-31** Maintain client tiers and carton rates | Proposed Must | R1 L3 D1 · Read seeded tiers and valid SKU rates. | M2 M3 M4 · Defaults, Manager editing and displayed premium price. |
| **US-32** Calculate charges when a shipment departs | Proposed Must | D1 D2 D5 · Apply each departure’s own rates once per shipped line, including the later backorder. | T3 T4 · Reprint after a change of terms. |
| **US-33** View the service charge report for a shipment | Proposed Must | D5 · Show a posted subtotal only. | T3 · Group, total and print from historical terms. |

## Integration contracts

### From the screen to the database

A user action has one owner. A Swing listener reads the form, calls a service and displays its result. The service owns the business action and transaction. A JDBC helper reads or writes on that same connection. The domain objects enforce allowed changes. The UI refreshes committed state. Keep queries and forms small, and introduce an interface only when two interchangeable implementations justify it.

| Handoff | Caller supplies | Service and database return | UI behavior |
|---|---|---|---|
| Login and session | Username and credentials through the login form | Active employee ID, current role and Office dispatch flag. Re-read active rights before protected actions. | Display permitted actions. A stale selection or deactivated account cannot authorize a write. |
| Register | Session identity, selected client, reference, recipient, address, order date, unique SKU/quantity lines | Request ID, primary order ID, saved destination, requested, available and short per SKU | Show full demand even on shortage. On duplicate identify the existing order within that client. |
| Confirm receipt | Expected delivery ID, supplier reference and all accepted counts | One posted receipt keyed by delivery, accepted lines and refreshed balances | Lock the selected expectation against a second confirmation. Show accepted quantities beside expected and zone. |
| Start / split | Session identity, operational ID, plus authorized quantities and evidence for a split | Either updated portion IDs, statuses and commitments, or per-line deficits with no partial changes | Warehouse sees waiting and started work together. Office can open the same request by either portion. |
| Ready / hold | Portion ID, pick confirmation, packed kg or hold reason/resolution | Status, open hold if any, actor, time, mass and retained commitment | Ready is a status. A hold is an independent flag. Show both. |
| Plan / load | Vehicle, working date, portion IDs and physical loading or unloading confirmation | Trip ID, stage, remaining kg and positions, current members and any blockers | Only planned loads are editable. A held ready portion stays visible in order detail. |
| Depart / deliver | Dispatch submits the loaded shipment ID. Office later submits one order ID with actual delivery time. | One departure with posted lines and snapshots. Each completion has its own actor and recording time. | The order view reads departure and offers eligible delivery only. The charge report reads the posted monetary terms. |

### Rules shared by all sub-teams

- **One authoritative value.** The desktop reads persisted identifiers and balances. Keep console data isolated. For the shared implementation use `receipt_line` for IN, `dispatch_line` for OUT and `v_committed_line` for quantities in preparation or ready. No extra stock counter, mutable movement table or reservation ledger is needed.
- **Transaction boundary.** Use prepared statements and try-with-resources. The service starts one transaction with auto-commit disabled, rechecks permission, obtains the necessary locks, re-reads current state, validates, writes records and linked audit entries, and commits once. Roll back the entire action on failure. Helpers never commit individually. Use the ERD's READ COMMITTED protocol and lock all affected `inventory_key` rows in ascending client/SKU order. Coordinate trip, portion, hold and price locks consistently. A retry starts afresh and checks for an existing result first.
- **Request identity.** Before a split, an allowed correction updates both sets of lines. After a split, both portions share one saved instruction. For each SKU, original = dispatched + outstanding + cancelled. A completed portion is already dispatched. Count its cartons exactly once.
- **Commitments.** On hand = posted IN − posted OUT. Available = on hand − committed. A hold, readiness, loading or unloading preserves any existing commitment. Cancellation releases only the withdrawn portion. Departure decreases on hand and removes the corresponding commitment simultaneously.
- **Ready to shipped.** The order states proceed from `REGISTERED` through `IN_PREPARATION`, `READY`, `DISPATCHED` and `COMPLETED`. Only the first three permit withdrawal to `CANCELLED`. Shipment status is derived from its current loading pair and departure record. Do not invent a separate order status for loading, a hold or a backorder.
- **Authoritative time and quantities.** Enter positive whole cartons. Store confirmed mass in kg, once per portion. Use decimal money, calculate the PREMIUM unit rate at 90% of STANDARD and round half up to two decimals before multiplying. Store UTC event times and use the centre's configured local date for dispatch. Read the DDL's actual column names and enforce its precision.
- **Explainability.** Keep `src/domain/` independent of Swing, `src/app/` for launch and wiring, and consider `src/ui/`, `src/service/` and `src/data/` as new code is needed. Avoid a bulk move of I1. Use explicit Java 17 types. One small form and a table can cover several actions.

### Three operations to integrate together

| Operation | Exact sequence | If the action cannot finish |
|---|---|---|
| **W1 and X2 · Reserve** | Check the actor, lock the current portion and request as needed, then lock all owner keys. Read availability again. On a split, confirm authorization, real shortage and a positive allocation to each portion. For each SKU allow zero through the lesser of requested and available now. Omit zero lines. Validate every selected line with the same reservation logic. Start only the immediate portion and retain the original instruction. | Leave all portions unchanged if any line fails. The split path must not call a second independently committing start transaction. |
| **L3, L2 and X3 · Withdraw after loading** | Warehouse physically unloads the full vehicle. Dispatch removes the affected portion from the planned shipment. Warehouse confirms return of picked goods. Office rechecks withdrawal and cancels that portion with reason. Revalidate and reload the remaining trip separately. | Each real-world step is its own audited action. On a later failure preserve earlier confirmations, show the next valid step and never fabricate a physical reversal. |
| **D2 · Depart** | Lock the loaded trip, complete membership, relevant holds, inventory, vehicle and pricing. Recheck all portions, ownership, loading, working date, capacity and prices. Insert one `shipment_departure`, all priced `dispatch_line` rows, change each member to dispatched and append linked events. Commit once. | If any write fails, retain Loaded and all commitments. If already posted, return the existing result. Never append a replacement charge when reading a report. |

### Permissions to implement at the service boundary

| Actor | Writes and visibility |
|---|---|
| Office | Partners, addresses, expected deliveries, registration, eligible corrections and cancellation, split authorization, delivery confirmation. Read orders, stock and posted charge reports. |
| Office with dispatch responsibility | All applicable Office actions plus trip planning, assignment, unassignment and actual departure. No fifth Dispatch role. |
| Warehouse | Confirm full receipts, start work, manage holds, mark ready, confirm physical return, load and unload. Read picking detail, stock and manifest. |
| Manager | Maintain SKU, zone, price, tier and fleet data. Review orders, stock, operational reports, charges and filtered system audit. Confirm optional door allocation. |
| Admin | Manage accounts and rights. Preserve inactive identities and prevent removal of the last active Admin. No implicit warehouse or dispatch rights. |

## Minimum and target walkthroughs

These are short, repeatable demonstrations using synthetic records. Use a fresh reference or isolated example for each run. Demonstrating a sequential path leaves multi-user behavior unverified unless separately observed. Do not claim a formal test suite or reserve a testing sprint.

### Minimum · one mixed trip

Use two accounts for Office and Warehouse, Office dispatch permission and a Manager. Prepare one SKU at EUR 5.55 STANDARD, Alpha STANDARD with eight cartons and Beta PREMIUM with twelve through confirmed receipts. Use a vehicle with enough positions and kg. Choose the current working date at the centre.

| Action | Alpha on hand / committed / available | What to see |
|---|---|---|
| Confirm eight for Alpha and twelve for Beta | 8 / 0 / 8 | Two independent balances. Repeating Alpha's receipt leaves eight. |
| Register four for Alpha and two for Beta | 8 / 0 / 8 | Same client reference is permitted across owners. Both requests have a saved destination. |
| Start both. Confirm each pick and a positive mass. | 8 / 4 / 4 | Beta has 12 / 2 / 10. Only unheld ready portions enter the queue. |
| Assign both and load | 8 / 4 / 4 | Six positions used. No new OUT or charge. |
| Confirm departure once | 4 / 0 / 4 | Beta has 10 / 0 / 10. Alpha owes EUR 22.20, Beta EUR 10.00. The trip totals EUR 32.20. |
| Complete Alpha and reopen the desktop | 4 / 0 / 4 | Alpha is completed and Beta is still dispatched. Two requests, one departure, no duplicate postings. Check the Manager history. |

### Minimum · US-28 from shortage to final delivery

Use a separate request for six cartons of `KB-01`. Alpha has four available. Beta has ten in the same zone. Use an unchanged STANDARD price of EUR 5.00 for Alpha. Each row describes the required result for Alpha's request. Outstanding includes **all** unshipped, uncancelled cartons, even those already reserved.

| Step | On hand / committed / available | Dispatched / outstanding / cancelled | Evidence |
|---|---|---|---|
| I4 · Register six and decline the split | 4 / 0 / 4 | 0 / 6 / 0 | One registered order, two short. Beta's stock cannot cover the deficit. |
| I4 · Record client authorization for four now and two later | 4 / 4 / 0 | 0 / 6 / 0 | Original ID in preparation, second ID registered for two. A repeat creates no extra portion. |
| I5 · Confirm mass, assign and load only the primary | 4 / 4 / 0 | 0 / 6 / 0 | The waiting remainder has no shipment or charge. |
| I6 · Depart and complete the primary | 0 / 0 / 0 | 4 / 2 / 0 | Trip 1 posts EUR 20. The sibling remains registered. Reopen either ID after restart. |
| I6 · Expect two more cartons | 0 / 0 / 0 | 4 / 2 / 0 | The expectation alone cannot release the remainder. |
| I6 · Confirm Alpha's full receipt | 2 / 0 / 2 | 4 / 2 / 0 | The backorder still needs its own start. |
| I6 · Start the backorder, confirm its mass and load it | 2 / 2 / 0 | 4 / 2 / 0 | Use a second trip with a valid vehicle and working date. |
| I6 · Depart and complete the remainder | 0 / 0 / 0 | 6 / 0 / 0 | Trip 2 posts EUR 10. One request, two completed portions, two departures. Beta still has ten. |

### Target · historical pricing and withdrawal

To extend the Minimum example, start a separate mixed-client dataset at EUR 5.00 STANDARD. Alpha requests six with four available. Beta PREMIUM requests six with sufficient stock. Record Alpha's authorization for four now and two later. The primary starts immediately and the backorder waits. Prepare and ship four for Alpha and six for Beta. The first charge report shows EUR 20 + EUR 27 = **EUR 47**. It still shows EUR 47 after a tier change.

- Change Alpha to PREMIUM before the second departure. The two remaining cartons now cost EUR 9. The original trip’s printable report still shows EUR 47.
- For a separate withdrawal example, cancel the waiting balance instead. The request should show four dispatched, two cancelled and zero outstanding. Keep the two branches separate. A cancelled backorder cannot be shipped.
- Keep all examples separate. Never change a posted monetary term to make the walkthrough match.

### Extended · dock allocation

Use doors D1 and D2 with zone A/B distances of 10/30 m and 30/10 m. Truck T1 brings three cartons for A and one for B. T2 brings two for B. T1 at D1 costs 60 and T2 at D2 costs 20. The total is **80 carton-metres**, against 160 if swapped. Missing distances or more visits than doors must prevent a recommendation while full receipt remains possible.

## Capacity and checkpoints

**Plan capacity by sub-team.** Each sub-team confirms its available hours, handoffs and review slots. The following scenario uses the earlier Thursday review rhythm and provisional 21 January 2027 hand-in. Replace these dates after O06. Allow for holiday availability.

| Proposed window | Java domain model programmers | SQL specialists | GUI developers | Review outcome to aim for |
|---|---|---|---|---|
| 14–20 Dec | F1, F4 and pair on F5 | F2, F5 | F3, then F6 | Review 17 Dec if available. Confirm that shared access works before promising more scope. |
| 21–27 Dec | R3 after R1 | R1, R2 | R4 or R5 as each service lands | Protect time off. Use an asynchronous handoff for 24 Dec if needed. Aim for persisted receipt and order. |
| 28 Dec–3 Jan | W2 and X2 using W1 | W1, then X2 locks, portion rows and audit | W3 and W4 split preview | Demonstrate four now and two later. Use an asynchronous review for 31 Dec if needed. |
| 4–10 Jan | Finish X2 integration, then L1 and L3 | W4 reconciliation, L2 and D1 | Finish W4 and bind L4 | Review 7 Jan if available. Show both portions and load only the ready one. |
| 11–17 Jan | D2 and D3 | D2 and D4, check both departures | D5 with Java support | Review 14 Jan if available. Aim for both Minimum examples by 17 Jan. Show outstanding demand falling from six to two to zero. |
| 18–21 Jan | Resolve integration blockers | Confirm shareable setup and demo data | Rehearse the demonstrated path and align README | Provisional hand-in buffer. Freeze new features and report actual coverage. |

**Capacity calculation.** Sum the hours confirmed by each sub-team after deducting meetings, other coursework, absences and project management. Count the time of anyone working across sub-teams only once. Compare planned effort with available hours in each sub-team. Record a shortfall against the action it blocks. Hold the final four days for hand-in preparation.

The calendar allocates I2–I6, including US-28. Target and Extended have a dependency order but no promised dates. Protect the two-trip demonstration before starting maintenance screens, X1 and X3–X5, T1–T4 or optional extensions. If the date is at risk, report the gap and seek a scope decision. Keep US-28 in Minimum unless the agreed scope changes.

### How to replan at each review

1. Ask each sub-team for net capacity through the next review. Estimate remaining person-hours by sub-team, including handoffs. Record elapsed days separately.
2. Select work whose predecessors are integrated. For joint tasks, reserve time for each participating sub-team. Identify bottlenecks before committing to the next demonstration.
3. If persistence is behind after I3, keep reference data prepared, consolidate screens and pair Java with SQL. If the UI is behind, Java can help GUI bind the service actions. Record blocked tasks and agree on any reassignment.
4. If I5 is incomplete in the final working week, stop all optional work. Agree a narrower presentation with the supervisor. Demonstrate the **last integrated state** and identify missing steps by ID. Never simulate a committed departure, omit required audit writes or bypass stock checks to meet a date.
5. Update [decisions.md](decisions.md), the affected task IDs and the README together when a decision changes scope. Feed this plan's tasks into the WBS. Maintain actual people, effort, RACI, Gantt, risks and charter commitments in the separate management deliverables.

### Working agreement for people and agents

Open a small issue or use the following block for each selected row. Use the same ID in a branch or pull request so the handoff is traceable. A parent issue can contain several small commits. No extra planning file is needed to start.

```text
Task / Lead / Reviewer         W1 / SQL / Java
Target / Increment             Minimum / I4
Status                         Planned
Depends on                     F4, R2, R3
Story scope                    US-05 start and US-27 balances
Inputs                         Session, order ID, current owner/SKU rows
Change                         Recheck all lines and commit one start with audit
Excluded                       Split authorization, load, departure, new GUI
Handoff                        GUI receives the refreshed worklist and reason on shortage
Evidence                       Commit or PR, observed balances, unverified criteria
```

Use **Planned → Ready → In progress → Integrated → Demonstrated**. Record **Blocked** with a missing predecessor or decision ID. A successful demonstration covers the behavior observed. Close a user story only after its full criteria are accounted for. Each new database-changing task inherits F5's permissions and audit obligations even when US-12 and US-24 are omitted from its row.

For Codex or Copilot, supply the task row, the cited acceptance criteria, relevant decisions and the affected files. Request a plan first for a change spanning layers. Limit edits to the agreed slice. One writer owns a shared file at a time, especially the schema, entry point and order service. The handoff should state what changed, what ran, what was observed and what remains open. Follow the [shared instructions](../AGENTS.md) on language, Java 17 and minimal verification.
