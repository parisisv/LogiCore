# LogiCore — Business Process Analysis and MVP Requirements_v2

*Version 2 · Revised 29 November 2026*

## 1. Executive Summary

The original case study identifies five principal business problems:

1. Orders are managed using disconnected files and legacy applications.
2. Employees update order information in different places, making it difficult to establish the current status.
3. Missing or duplicate entries compromise data consistency.
4. Retrieving historical information is time-consuming.
5. Management lacks timely operational reports on order volumes, processing times, and delays.

**Proposed MVP.** LogiCore operates one multi-client fulfilment centre as a third-party logistics provider (3PL). Each business client owns its inventory, authorizes supplier deliveries and instructs LogiCore to ship whole cartons to a recipient at a selected address. LogiCore receives, stores and prepares these goods as custodian. Its own trucks and vans can carry complete orders for several clients and destinations on one trip.

The core workflow covers expected deliveries, confirmed receipts, inventory by client and SKU, client-authorized partial fulfilment, preparation, vehicle capacity checks and shipment departure. The service charge calculation records each client’s fulfilment fee at departure and makes a shipment charge report available. System-wide audit logging (US-24) is a Must and starts with the first database-changing operation. Inbound dock-door allocation is a stretch goal. The wider backlog remains a working draft.

The application will use a shared relational database hosted on LogiCore's internal infrastructure, as specified by the case study.

Importantly, the case describes the operational problems but does not identify the actual legacy software or precise manual procedures. The AS-IS workflow below is therefore a **plausible reconstruction for requirements analysis**, not a verified description of LogiCore's existing systems.

---

## 2. AS-IS: How LogiCore currently processes orders

For this reconstruction, LogiCore receives outbound instructions from its business clients and prepares client-owned goods for delivery to designated recipients. The company operates one logistics centre and employs office staff, warehouse personnel, and managers.

### 2.1 Hypothetical current workflow

1. **Order receipt and registration** — Office employee • Email / telephone / Excel
2. **Order communication** — Office → Warehouse • Shared files / printed worklists
3. **Order preparation** — Warehouse • Paper checklist / separate spreadsheet
4. **Status communication** — Warehouse → Office • Phone calls / manual updates
5. **Dispatch handover** — Office / Dispatch • Manual confirmation and records
6. **Management reporting** — Manager • Consolidation of disconnected files

The dispatch handover in this reconstruction is the point at which staff record that goods have left the centre.

### 2.2 Operational activities and their inefficiencies

| Activity              | Hypothetical current practice                                                   | Business problem                                                 |
| --------------------- | ------------------------------------------------------------------------------- | ---------------------------------------------------------------- |
| Order registration    | Office employee manually records orders in a spreadsheet or legacy application. | Duplicate orders, missing information, inconsistent identifiers. |
| Order communication   | Office forwards instructions by email or printed documents.                     | Warehouse may work with outdated information.                    |
| Preparation           | Warehouse maintains a separate checklist of pending and completed work.         | No shared overview of preparation progress.                      |
| Exception handling    | Warehouse staff report work stoppages verbally or by email.                     | Problems may be forgotten or inadequately documented.            |
| Status updates        | Office manually updates order statuses after speaking with warehouse employees. | Delayed updates and conflicting records.                         |
| Information retrieval | Employees search multiple files and historical emails.                          | Time-consuming searches and poor traceability.                   |
| Reporting             | Managers collect and consolidate spreadsheet data.                              | Delayed reports and inconsistent calculations.                   |

### 2.3 Example of an operational problem

Consider a client submitting order `ORD-1042` for the delivery of 50 cartons of a product.

The office employee registers the order in Excel and sends a printed preparation instruction to the warehouse. All 50 cartons are present, but the picking aisle is temporarily inaccessible. The warehouse pauses preparation and informs the office by telephone.

However, the office spreadsheet is not immediately updated. Consequently:

- The warehouse considers preparation on hold.
- The office still sees it as awaiting preparation or ready.
- A manager cannot determine its actual status without contacting an employee.
- When the aisle reopens and picking resumes, the resolution may not be documented.

The underlying problem is not primarily a lack of automation. It is a lack of **shared, consistent operational information**.

This distinction is important: simply digitizing existing forms will not necessarily solve the problem. The new application must establish a common workflow and enforce basic business rules.

---

## 3. TO-BE: Proposed streamlined workflow

1. **Register expected replenishment.** Office staff record the client’s authorization, one supplier and the expected cartons of each SKU. The expected delivery gives receiving staff a list to check. It has no stock effect.
2. **Receive and store cartons.** Each truck visit brings every line of one expected delivery in full. Warehouse staff verify the client, supplier and quantities, then confirm one receipt for the visit. Only this confirmation increases the owning client’s on-hand stock. Staff store the cartons in the SKU’s shared home zone and keep the owner identifiable there.
3. **Register the outbound order.** Office staff select the instructing client, a recipient linked to that client, and one of the recipient’s addresses. They save the client reference, destination address and requested cartons by SKU once on the original request. Registration creates one linked operational order. Registration shows demand and any shortage against that client’s available stock. It reserves zero cartons.
4. **Reserve and pick.** An unheld order starts when all its lines can be reserved together from the owning client’s available stock. A short order waits in `Registered` unless the client authorizes a one-time split under US-28. The immediate portion starts preparation using the same reservation check, and the linked backorder remains uncommitted. The warehouse worklist shows both `Registered` and `In Preparation` portions, including holds. Warehouse staff pick and check each portion for the correct owner and confirm its positive shipping mass, including packaging, before marking it `Ready`.
5. **Consolidate, load and depart.** The dispatcher groups complete, ready orders on one vehicle within its carton-position and payload limits. Each order keeps its own client, recipient and address. Warehouse staff confirm loading. If the load must change, Warehouse physically unloads the vehicle and returns the shipment to `Planned` before Dispatch changes the assignment. At actual departure on the assigned working date, the dispatcher posts the shipment once (US-20), deducting each order line from its own client’s on-hand balance and consuming its reservation. That same departure records each client’s charge for the cartons shipped (US-32) and makes the report available (US-33).
6. **Confirm delivery.** Office staff record delivery confirmation against the relevant dispatched order (US-08). Orders on the same trip may be delivered at different addresses and completed at different times. Delivery confirmation has no further stock effect.

**Worked example.** For `KB-01`, staff accept three cartons from Supplier X and five from Supplier Y for Client A. They accept four more for Client B. Both owners’ cartons are identifiable in zone K. A’s available balance is eight and B’s is four. Without B’s authorization to split, its order for five remains `Registered`, one carton short. When preparation starts for A’s order for six, A has eight on hand, six committed and two available. Loading preserves those figures. At departure A has two on hand, zero committed and two available. B still has four available.

### 3.1 Simplified order lifecycle

The original client request holds its client, client reference, recipient, saved delivery address, registration time and requested quantities. It has one operational order, or two after an authorized split. An unsplit order, the immediate portion and the backorder all use the same operational order type and lifecycle.

| Order status     | Trigger                                                                                                                                                       | Inventory effect                                                                              |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------- |
| `Registered`     | Office registers the client’s order, or an authorized split creates the linked backorder.                                                                     | Demand is visible. Quantity committed is zero.                                                |
| `In Preparation` | Every line of the operational order passes the owning client’s availability check. US-28 performs this check for the immediate portion at split confirmation. | Reserve each line of that operational order in full against the client’s balance for the SKU. |
| `Ready`          | Warehouse confirms the correct owner’s cartons are picked and checked and records a positive shipping mass including packaging.                               | Retain the commitment through staging and loading.                                            |
| `Dispatched`     | Assigned shipment departs under US-20.                                                                                                                        | Deduct cartons and consume commitments for each order’s client and SKU.                       |
| `Completed`      | Office records delivery confirmation under US-08.                                                                                                             | No stock movement.                                                                            |
| `Cancelled` | Office records withdrawal of a `Registered`, `In Preparation` or `Ready` portion under US-03 after any required unloading, unassignment and return of picked cartons. | Release only that portion’s commitment. On hand is unaffected. |

**On Hold** is an independent flag. A hold blocks starting preparation, completing preparation, loading confirmation and departure. A held order already in preparation or ready retains its commitment. A hold on a loaded order blocks the whole shipment’s departure. US-20 allows Warehouse to unload and return the shipment to `Planned`. For a withdrawal, Dispatch removes the affected order from its planned shipment, Warehouse returns any picked cartons to the owner’s home zone, and Office records the cancellation reason under US-03. The cancelled portion and its history remain visible against the original request.

### 3.2 Operating assumptions and stock rules

| Decision | Release rule |
| --- | --- |
| Carton and product | A carton is the smallest handling unit. Each carton contains one non-perishable SKU in its standard pack. Receipts, orders and departures use positive whole-carton quantities. Contents per carton are descriptive. |
| Physical stock and inbound receipts | For the demonstration, all cartons are present and undamaged. Each inbound visit supplies all expected SKUs in full and has one confirmed receipt. Outbound demand can still exceed the owning client’s available cartons and qualify for US-28. |
| Ownership and pooling | Every stock movement identifies one client and SKU. Equivalent cartons from different suppliers for the same client are interchangeable. Each inbound receipt records its supplier. Picks identify the owner, SKU and quantity. |
| Warehouse | Each SKU has one fixed home zone shared across owners. Receiving and picking staff must be able to distinguish the owner of the physical cartons. The pick instruction identifies client, SKU, zone and quantity. The demonstration assumes sufficient space. |
| Stock measures | Derive each balance for a **client and SKU**. **On hand** is the sum of posted `IN` cartons less posted `OUT` cartons. **Committed** is the sum of that client’s operational order lines for the SKU in `In Preparation` or `Ready`, including held orders and orders on loaded shipments. **Available** equals on hand less committed. US-05 and US-28 use the same all-lines reservation check in a transaction. |
| Business partners and orders | A client can use several suppliers and serve several recipients. A supplier or recipient can serve several clients. Each expected delivery identifies one client and one of its suppliers. Each outbound order identifies one client, a recipient linked to that client and one of that recipient’s addresses. An order reference is unique within a client. For the first demonstration, each inbound truck visit corresponds to exactly one expected delivery. |
| Historical destination | Save the selected address on the original client request. Every operational order and its manifest read that saved address. Later address-book edits cannot change a prior request’s destination. |
| Fleet and shipment | A departing shipment carries one or more complete operational orders on one owned truck or van. Clients, recipients and destination addresses may differ by order. Each carton uses one standard vehicle floor position, with no stacking in transit. The dispatcher checks carton positions and maximum payload in kg. The demo assumes every operational order, including either portion of a split, fits at least one fleet vehicle in both carton positions and kilograms. The combined load must fit the vehicle selected for that trip. |
| BR-SH-01 | A vehicle performs at most one shipment per working day. Enforce a unique `(vehicle, working date)` pair. A `Planned` shipment emptied during editing can be reused for that vehicle and date. Actual departure must fall on its assigned working date. Vehicle scheduling, appointment generation, route planning and conflict resolution are outside scope. |
| Service charge | Charge the owning client once per dispatched carton. The SKU and client tier determine the bundled fulfilment rate. Epic J specifies the pricing and reporting conventions for the demonstration. |

---

## 4. Proposed MVP features

| Feature                              | Description                                                                                                                                            | Priority                                                                 | Relative effort                                                         |
| ------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------ | ----------------------------------------------------------------------- |
| Client and order management          | Maintain client links to suppliers and recipients, select a recipient address and validate each client’s order reference.                              | Must                                                                     | Medium                                                                  |
| SKU catalogue and receiving          | Maintain carton configurations and shared SKU home zones. Register expected deliveries and confirm one full receipt per visit.                         | Must                                                                     | Medium                                                                  |
| Inventory visibility and movements   | Show on hand, committed and available by client and SKU, with a history of accepted and dispatched cartons.                                            | Must                                                                     | Medium                                                                  |
| Preparation, holds and history       | Reserve all lines together, show queued and in-progress work, and confirm picking and shipping mass before marking a portion Ready.                    | Must                                                                     | Medium                                                                  |
| Linked backorder                     | With the ordering client’s authorization, release the available portion of a short order and track the balance against the original request (US-28).   | Must                                                                     | Medium                                                                  |
| Owned fleet and shipments            | Group complete ready orders across clients and destinations, assign one truck or van and enforce both capacity limits and BR-SH-01.                    | Must                                                                     | Medium                                                                  |
| Loading, departure and delivery      | Confirm loading or physical unloading, post departure once and record delivery confirmation per operational order.                                     | Must                                                                     | Medium                                                                  |
| Client tiers and SKU rates           | Assign STANDARD or PREMIUM to a client and display both rates per SKU (US-31).                                                                         | Proposed Must for demo                                                   | Team to estimate                                                        |
| Shipment charges and report          | Calculate charges at departure and generate an internal report grouped by client (US-32–33).                                                           | Proposed Must for demo                                                   | Team to estimate                                                        |
| Authentication and employee accounts | Enforce Office, Warehouse, Manager and Admin permissions (US-12). Admins manage employee accounts and access (US-13).                                  | Must                                                                     | Existing access controls: Medium. Account management: team to estimate. |
| Consolidation support and manifest   | Identify unassigned orders, adjust planned loads and check a printable list of cartons.                                                                | Must for the queue and unassignment. Should for assistance and manifest. | Low–Medium                                                              |
| Dashboard and reports                | Show demand, operational orders, departures, time to dispatch and outstanding backorder cartons.                                                       | Should                                                                   | Medium                                                                  |
| Data export and utilization          | Export order information to CSV and review vehicle weight and floor-position utilization.                                                              | Could                                                                    | Low–Medium                                                              |
| Centralized audit trail              | Log business-data changes in the same transaction from the first increment. Managers can search the system-wide audit trail.                           | Must                                                                     | Medium                                                                  |
| Inbound dock door recommendation     | Use expected deliveries to total each inbound truck’s cartons by shared SKU home zone and recommend a door for its agreed receiving window (US-29–30). | Stretch                                                                  | To be assessed separately                                               |

*Effort labels are indicative comparisons. The team will validate them against its capacity. Stock movement history (US-27), order history (US-09) and the system-wide audit trail (US-24) are core requirements.*

### Scope boundaries and delivery order

1. Establish authentication and the shared audit table and logging service (US-12 and US-24) with the first database-changing operation. Add Admin account management, shared client, supplier, recipient and address records, the carton SKU catalogue, expected deliveries, full receipts and client-specific stock lookup. Configure client tiers and SKU rates for the billing demonstration.
2. Register one original request with one operational order, reserve the owning client’s stock and demonstrate one authorized split. Show both portions on the warehouse worklist at their respective stages. Verify that each portion requires its own confirmed shipping mass before it becomes `Ready`.
3. Consolidate complete operational orders for different clients and addresses. Verify both vehicle limits, reuse of an emptied planned trip, unloading before reassignment and cancellation of one portion. Post one departure on the assigned working date and confirm delivery per portion. Check charge subtotals for a mixed-client trip and a later backorder departure.
4. For the stretch demonstration, link one expected delivery to each truck visit in one externally agreed window, recommend doors and compare the feasible assignments.

The handling unit is one whole carton. The current core excludes picking individual contents, mixed-SKU cartons, serial tracking, lot numbers, picking by inbound receipt, reverse logistics, procurement, external ERP/EDI integration, customer portals, automatic notifications and accounting. Epic J covers operational service charges and their report. Invoices, tax calculations, payments and accounting entries are outside the demonstration. Energy measurement and energy-savings estimates are outside the project.

---

## 5. Prioritized user stories with acceptance criteria

Stories are numbered in epic order. US-21 is a historical entry. US-24 is a Must and applies from the first implementation increment. US-13 is grouped with US-12 in Epic D for employee account management. Epic G covers receiving and inventory. Epic H (US-28) covers partial fulfilment. Epic I (US-29–30) covers dock-door allocation as a stretch goal. Epic J (US-31–33) covers client tiers, service charges and report. A **client request** is the original demand. An **operational order** is the full order or a portion created under US-28, prepared and dispatched as a whole.

### Epic A — Order registration and management

#### US-01 — Register a new order

**Priority: Must**

As an **Office Employee**, I want to register a new client order so that it is stored centrally and accessible to the warehouse.

**Acceptance criteria**

- Select one client, its order reference, a recipient linked to that client, exactly one address belonging to the recipient, the order date and at least one active SKU. Each SKU appears once with a positive whole-carton quantity. Reject an unrelated recipient or an address belonging to a different recipient.
- Show the available quantity and shortage for each line against the ordering client’s inventory. Registration stores the full request even when stock is short and commits zero cartons.
- Enforce one original request per `(client, client reference)`. Store its recipient, saved delivery address, registration timestamp and original SKU quantities once. Every operational order refers to that request. A linked backorder reuses the client reference through this link.
- Registration creates one operational order with a generated internal ID, its fulfilment lines and status `Registered`. The same operational order type represents both portions if US-28 later splits the request.
- Save the request, its lines, the first operational order and the corresponding US-24 audit entries in one database transaction.

#### US-02 — Search and review orders

**Priority: Must**

As an **Office Employee**, I want to search and filter orders so that I can quickly find their details and current status.

**Acceptance criteria**

- The user can search by order ID or client reference.
- Orders can be filtered by client, status, and date.
- Search results identify the client alongside its reference, recipient and selected address. Two clients may use the same reference.
- Opening a request by its owning client and client reference shows the original request, both portions if split, and their operational IDs, quantities, statuses, holds and shipment links. Either operational ID leads back to the same request. Show dispatched, outstanding and, where applicable, cancelled quantities by SKU.
- An empty search result is displayed clearly.

#### US-03 — Correct an order or record a pre-dispatch cancellation

**Priority: Must**

As an **Office Employee**, I want to correct a registered order or record the client’s withdrawal of an unshipped portion so that the warehouse works from current instructions and its stock commitments are accurate.

**Acceptance criteria**

- Authorized users can edit orders while their status is `Registered`.
- The same validation rules used during creation are enforced, including the selected client, recipient and address relationship.
- Editing an order does not create another order.
- The application records who made the change and when. Before a split, corrections update the unsplit request and its operational lines together. After a split, the owning client, recipient, saved delivery address, original line quantities, SKUs, portion quantities and links are protected from ordinary editing, including while the backorder is `Registered`.
- Orders in later stages cannot have their core details changed through ordinary editing.
- Office may cancel one operational order in `Registered`, `In Preparation` or `Ready`, including one on hold, when the client withdraws it. Dispatch must first remove any shipment assignment under US-14. For a `Loaded` shipment, Warehouse must physically unload and return it to `Planned` under US-20 before removal. Warehouse must return any picked cartons to the owning client’s SKU home zone before Office confirms cancellation.
- In one transaction, recheck the portion’s status and absence of a shipment assignment, record `Cancelled`, the withdrawal reason, Office user and time, and save the audit event. This releases only that portion’s commitment. A `Registered` portion releases zero cartons. Cancellation creates no stock movement or charge. Any sibling keeps its status and commitment. The original demand and prior history remain visible.
- Reject cancellation after dispatch. A repeated cancellation cannot release cartons twice. For a split request with four cartons dispatched and two on a registered backorder, withdrawing the backorder shows four dispatched, two cancelled and zero outstanding.

#### US-04 — Maintain clients, suppliers, recipients and addresses

**Priority: Must**

As an **Office Employee**, I want to reuse the suppliers and recipient addresses linked to each client so that staff can register expected deliveries and outbound orders against the correct parties.

**Acceptance criteria**

- Create, view and update clients, suppliers and recipients. Link a supplier or recipient to multiple clients and a client to multiple suppliers and recipients. Each relationship can be recorded only once. Each client’s record shows its current pricing tier under US-31.
- Maintain multiple addresses for a recipient. For example, two clients can ship to the same retail chain and select different branches for their orders.
- Referenced clients, partners and addresses remain identifiable in historical records. Editing a recipient’s address book leaves each original request’s saved delivery address intact. Its operational orders and manifests continue to show that address.

### Epic B — Warehouse preparation

#### US-05 — View pending and in-progress preparation work

**Priority: Must**

As a **Warehouse Employee**, I want one worklist for orders awaiting preparation and orders already started so that I can pick the next order or resume a portion in progress.

**Acceptance criteria**

- The warehouse worklist shows `Registered` and `In Preparation` operational orders, including held portions. An immediate portion started by Office under US-28 appears in `In Preparation` as soon as the split commits. Its backorder appears in `Registered`.
- For each portion, show its status, hold flag, owning client, SKU, cartons, home zone, recipient and saved delivery address. For `Registered` work, show the shortage against the client’s current available stock. For `In Preparation` work, show the cartons already committed to that portion.
- Starting an unheld `Registered` order rechecks every line against the owning client’s available balance. US-05 and US-28 use one reservation operation that checks every line of the operational portion being started and changes the operational order to `In Preparation` in the same transaction. Serialize competing reservations for each affected client and SKU. If any line is short, show its deficit and leave the entire order `Registered` and uncommitted.
- Two orders for the same client competing for its last carton may reserve it only once. A second client can reserve its own stock independently. Retrying a successful start cannot increase the commitment.
- A started portion stays visible to Warehouse until it is marked `Ready` or `Cancelled`. Clearing a hold makes the existing portion actionable at its current stage. Other users see the updated status.

#### US-06 — Complete order preparation

**Priority: Must**

As a **Warehouse Employee**, I want to confirm that an order is prepared so that the office knows it is ready for dispatch.

**Acceptance criteria**

- Only an order in `In Preparation` can be marked `Ready`.
- Warehouse confirms that every required carton has been picked from the correct client’s stock and checked. At the same confirmation the employee records the operational order’s actual shipping mass in kilograms, including packaging. Each split portion has its own mass.
- An unresolved hold, a missing mass or a mass of zero or less blocks `Ready`. The portion stays `In Preparation` with its commitment intact.
- Save the confirmed mass, `Ready` status, preparation completion time, responsible Warehouse user and audit event together. The portion remains committed and creates no stock movement. Its confirmed mass is available to Dispatch under US-15 and US-18.

#### US-07 — Report and resolve preparation issues

**Priority: Must**

As a **Warehouse Employee**, I want to flag an order with a preparation issue so that it is not dispatched before the issue is resolved.

**Acceptance criteria**

- Warehouse can place a `Registered`, `In Preparation` or `Ready` operational order on hold and record a reason, such as temporarily blocked access to its picking aisle.
- The reason and a timestamp are recorded.
- Held portions remain visible in the order list. Held `Registered` and `In Preparation` portions also remain visible on the US-05 worklist.
- A hold blocks preparation start, preparation completion, loading confirmation and dispatch. Existing commitments stay in place. Clearing the hold creates no stock movement. A hold on a `Ready` portion already on a loaded shipment blocks departure for the whole shipment. Warehouse may unload under US-20 while the hold is active.
- An authorized employee can resolve the hold, with a resolution note, while preserving its history.

### Epic C — Order tracking and traceability

#### US-08 — View departure and record delivery confirmation

**Priority: Must**

As an **Office Employee**, I want to see when an operational order left the centre and record the driver’s delivery confirmation so that I can tell the client when its order left the warehouse and when the recipient received it.

**Acceptance criteria**

- The order view reads the shipment ID, actual departure time and `Dispatched` status recorded by US-20. The order view offers no independent dispatch action.
- An authorized office user may mark a `Dispatched` order `Completed` after receiving confirmation. Record the delivery time, entry time and responsible user separately.
- Completing one portion changes only that portion. A linked backorder retains its own status, commitment and shipment.
- Reject completion before dispatch. Repeated confirmation leaves a single completion record. Completion creates no outbound movement and does not alter the shipment’s departure.

#### US-09 — View order history

**Priority: Must**

As a **Manager**, I want to review the history of an order so that I can understand when its status changed and who performed each action.

**Acceptance criteria**

- The order detail view shows chronological status changes and hold resolutions for that operational order using linked US-24 audit events. It includes the reason for a pre-dispatch cancellation.
- Each event records the responsible user and timestamp.
- Relevant notes and reasons are visible. A split records the client reference, original quantities, both operational IDs, actor and time. Each departure links to the responsible shipment and its recorded time.
- Ordinary users cannot edit or delete historical events.

### Epic D — Management oversight and access control

#### US-10 — View operational dashboard

**Priority: Should**

As a **Manager**, I want to see a summary of current operations so that I can identify pending work and potential bottlenecks.

**Acceptance criteria**

- The dashboard distinguishes original client requests, operational orders by status and open backorders. A split produces two operational orders for one client request.
- Orders on hold are shown separately.
- Summary counts correspond to actual records in the database.
- The dashboard refreshes when requested.

#### US-11 — Generate basic performance reports

**Priority: Should**

As a **Manager**, I want to review order demand, departures, time to dispatch and open backorders so that I can see how much work the centre handled and which cartons are still outstanding.

**Acceptance criteria**

- A manager can select a reporting period.
- Count registered demand by distinct client request and registration date. Count vehicle departures by distinct dispatched shipment and actual departure date. Label carton quantities and operational orders separately.
- For each operational order dispatched in the period, measure elapsed time from the original client request’s registration to that portion’s departure. Label the average as time to dispatch per operational order. Show outstanding cartons by client and SKU for open backorders.
- If two clients each register one order in the period and both orders depart together in that period, the report counts two client requests and one shipment.
- Cancelled orders and orders without a dispatch timestamp are not treated as completed processing-time observations.
- Results match a predefined reference dataset.

#### US-12 — Access the application according to role

**Priority: Must**

As a **Manager**, I want employees to have role-appropriate application permissions so that order information is modified only by authorized personnel.

**Acceptance criteria**

- Users authenticate with active individual accounts.
- The system supports Office, Warehouse, Manager and Admin roles. Admin permissions cover employee accounts under US-13. Operational and commercial actions require the relevant Office, Warehouse or Manager permissions.
- Office users maintain client–supplier and client–recipient links and recipient addresses, register expected deliveries and orders, correct registered orders, record pre-dispatch cancellations under US-03, review stock and record delivery confirmation. An Office user assigned dispatch responsibility can manage planned shipments, unassign orders and confirm departures under US-14 and US-20. Office records the client’s authorization and confirms a shortage split under US-28. Under Epic J, Office users can view and print shipment charge reports.
- Warehouse users confirm full receipts, start preparation, manage related holds, confirm picked cartons and shipping mass at `Ready`, and confirm physical loading and unloading. For a withdrawal, Warehouse returns any picked cartons before Office confirms cancellation. Stock lookup and picking instructions identify the owner and shared SKU home zone.
- Managers can view all orders and reports, search the system-wide audit trail and maintain SKU, zone and fleet reference data. For the stretch workflow, the inbound manager uses Manager permissions to review expected arrivals and confirm door assignments. Under Epic J, Managers maintain client tiers and STANDARD SKU rates and can view and print charge reports.
- Enforce these permissions for database-changing actions, including attempts made outside the normal screen workflow. Reject unauthorized actions without changing stock or order status.

#### US-13 — Manage employee accounts

**Proposed priority: Must**

As an **Admin**, I want to create employee accounts, update their details, assign roles and deactivate accounts when staff leave so that access reflects each employee’s current responsibilities.

**Acceptance criteria**

- Only an active Admin can manage employee accounts. The Admin can find an account by username and see the employee’s name, assigned role, dispatch responsibility and active status.
- Creating an account requires an employee name, a unique username and a supported role from US-12. A duplicate username, including one belonging to a deactivated account, is rejected. Updating an employee’s details preserves the same account ID.
- An Admin can change the assigned role and grant or revoke dispatch responsibility for an Office user. Changing an Office user to another role clears that responsibility. The next protected action uses the updated permissions, including in an open session.
- Deactivating an account blocks sign-in and further protected actions. The application retains the account and its links to earlier receipts, orders, shipments and audit entries. For example, after a Warehouse employee leaves, their previous loading confirmations still identify them.
- Reject a deactivation or role change that would leave the system without an active Admin. Reject account-management attempts by Office, Warehouse or Manager users without changing the target account.

### Epic E — Shipment creation, loading and vehicle capacity

#### US-14 — Create and manage shipments

**Priority: Must have**

As a **Dispatch Coordinator**, I want to create a shipment containing one or more orders so that I can organize which orders will be transported together.

**Acceptance criteria**

- A shipment has a unique identifier.
- The dispatcher can select one or more unheld `Ready` orders, including orders belonging to different clients or going to different addresses. Each operational order, including either portion of a split, is carried whole. The demo assumes at least one fleet vehicle can carry that operational order by itself within both limits. US-16 checks whether the combined orders fit the selected vehicle.
- Each operational order can belong to at most one shipment at a time. After departure its shipment link is permanent. The dispatcher can remove a complete order from a `Planned` shipment. An unheld `Ready` order returns to the US-18 queue. A held one keeps its hold.
- Each shipment is assigned to one vehicle from LogiCore’s owned fleet. A fleet record has a unique vehicle identifier, type (truck or van), positive carton-position limit and positive payload limit in kg. Referenced vehicles remain identifiable in historical shipments.
- The shipment lists each order’s client, recipient and selected address. A trip with two destinations retains both destinations on their respective orders.
- Removing the last order leaves the same shipment `Planned`. The dispatcher may add eligible orders to that shipment for its vehicle and working date. An empty shipment cannot be loaded or dispatched.

**Operational value:** Eliminates separate spreadsheets listing which orders are assigned to each vehicle and reduces the risk of orders being assigned twice.

**BR-SH-01.** Staff supply the working date. Enforce a unique `(vehicle, working date)` pair in the shared database, including concurrent assignments. If the pair is already assigned to another shipment, reject the assignment and identify the existing shipment. US-20 requires the actual departure to fall on that same working date.

#### US-15 — Calculate shipment weight

**Priority: Must have**

As a **Dispatch Coordinator**, I want the application to calculate the total weight of a shipment so that I can determine whether the assigned vehicle can transport the goods.

**Acceptance criteria**

- US-06 captures a positive, confirmed shipping mass in kilograms, including packaging, as each operational order becomes `Ready`. Shipment planning uses that recorded mass.
- The application calculates shipment mass by summing the masses of its orders.
- Total mass is updated automatically whenever orders are added or removed.
- An operational order requires a positive, confirmed mass for dispatch. For a split request, sum only the masses of the portions actually assigned to this shipment.
- Sum carton quantities across the included operational order lines. Adding or removing an order recalculates the total carton count as well as mass.

For the MVP, entering one confirmed shipping mass per order is simpler than creating a product-weight catalogue. A later version could calculate order weight from product quantities and predefined unit masses.

#### US-16 — Validate vehicle loading capacity

**Priority: Must have**

As a **Dispatch Coordinator**, I want to see whether the shipment fits the selected vehicle in both kilograms and carton positions so that I can choose a suitable truck or van.

**Acceptance criteria**

- Compare total carton count with the vehicle’s floor positions and confirmed shipment mass with its cargo payload limit in kg. Each carton takes one position with no stacking.
- Show used and remaining capacity for both measures. Identify which limit is exceeded. A load exactly at either limit passes if it satisfies the other limit.
- Revalidate when the vehicle or load changes and before loading and dispatch. Block loading confirmation and departure when either limit is exceeded or required values are missing.
- For a vehicle configured for 4 cartons and 1,000 kg, a combined load of 5 cartons at 800 kg fails on positions, 4 cartons at 1,050 kg exceed payload, and 4 cartons at 1,000 kg pass.

#### US-17 — Assist with splitting overloaded shipments

**Priority: Should have**

As a **Dispatch Coordinator**, I want the application to help me redistribute orders from an overloaded shipment so that I can allocate loads across multiple shipments without manually recalculating their weights.

**Acceptance criteria**

- The application identifies when shipment capacity is exceeded.
- The dispatcher removes complete orders from the planned shipment using US-14.
- The application recalculates remaining carton positions and payload after every change to a planned shipment.
- The removed orders become available for assignment to another shipment.
- Optionally, the application suggests which complete orders could be moved to reduce the overload.

**Scope.** The dispatcher moves complete operational orders between planned shipments. A load-capacity issue never triggers the shortage split in US-28. US-14 owns unassignment and reuse of an empty planned shipment. US-20 owns physical unloading and reversal of loading confirmation.

#### US-18 — View unassigned orders

**Priority: Must have**

As a **Dispatch Coordinator**, I want to view all prepared orders that have not been assigned to a shipment so that I can identify orders awaiting dispatch.

**Acceptance criteria**

- The application displays a queue of unheld `Ready` orders without shipment assignments.
- The queue shows operational ID, client and client reference, recipient, destination address, carton count, shipping mass and readiness date.
- Orders disappear from the unassigned queue once assigned.
- Unheld orders removed from a planned shipment reappear in the queue.

**Operational value:** Reduces the risk of prepared orders being overlooked and remaining unnecessarily at the logistics centre.

#### US-19 — Generate a loading manifest

**Priority: Should have**

As a **Warehouse Employee**, I want to view or print a shipment loading manifest so that I can verify which orders must be loaded onto the assigned vehicle.

**Acceptance criteria**

- The manifest shows shipment ID, assigned vehicle, and list of orders.
- Each order on the manifest shows its owning client, client reference, recipient, delivery address saved on the original client request, SKU lines, carton quantities and confirmed shipping mass. Only the operational portions assigned to this shipment appear on its manifest.
- The manifest displays total carton positions and total shipment mass.
- Warehouse staff can print the manifest or export it as a simple PDF or CSV.

**Operational value:** Replaces handwritten loading lists and reduces the need for repeated communication between office and warehouse personnel.

For the initial release, a printable table is sufficient. Advanced document generation is unnecessary.

#### US-20 — Confirm shipment loading, unloading and dispatch

**Priority: Must have**

As a **Warehouse Employee**, I want to confirm when the vehicle is loaded or physically unloaded, and as a **Dispatch Coordinator**, I want to record actual departure so that the shipment, its orders, stock movements and charges agree with the cargo that left.

**Acceptance criteria**

- A warehouse user can move a nonempty shipment from `Planned` to `Loaded` after checking every included order is `Ready`, unheld and fully committed and that both vehicle limits pass. Record the loading user and time. Loading leaves stock on hand and all commitments unchanged. Check that each client has a tier and each included SKU has a valid rate before confirming loading. Identify any missing pricing setup for correction.
- Before departure, Warehouse may physically unload the entire vehicle and confirm `Loaded` to `Planned`, including when an order is held. Record the unloading user and time, invalidate the active loading confirmation and preserve both events in history. The orders remain `Ready` with their existing commitments and holds. Unloading alone creates no `IN`, `OUT` or charge.
- The load, vehicle or working date can be changed only while `Planned`. After unloading, Dispatch may unassign the affected portion under US-14. Recheck the revised load and obtain a fresh Warehouse loading confirmation before departure. A dispatched shipment cannot be returned to `Planned`.
- An authorized dispatcher confirms actual departure of a `Loaded` shipment through this action only. Recheck membership, readiness, holds, commitments, vehicle assignment, both capacity limits and the US-32 pricing terms. The actual departure timestamp must fall on the assigned working date. If any check fails, identify it and leave the whole shipment `Loaded`.
- In one transaction, mark the shipment and its operational orders `Dispatched`, save actual departure time and dispatcher, post one `OUT` movement and one US-32 charge per dispatched line, and record the US-24 audit entries. Each `OUT` reduces the correct client’s on-hand balance for that SKU. Each order’s transition out of `Ready` releases its matching commitment. The charge stores the tier and rate applied at that departure.
- If any write, including an audit entry, fails, the shipment stays `Loaded`, all orders retain their prior statuses and commitments, and no departure movements, charges or audit events persist. Repeated or concurrent confirmation posts one departure, one `OUT` and one charge per dispatched line, with no duplicate departure history.
- If one trip carries two cartons of `KB-01` for Client A and three for Client B, departure deducts two from A and three from B. US-08 then permits independent delivery confirmation for each order.
- If a held portion and an unheld portion share a loaded truck, departure is blocked. Warehouse unloads the truck and returns the shipment to `Planned`. Dispatch can remove the held portion, then Warehouse can confirm a fresh load for the remaining portion. The removed portion stays committed until Office records a valid cancellation under US-03 or it later departs.

**Operational value.** One recorded departure accounts for the cargo on the vehicle and provides a common answer to warehouse, office and client enquiries.

#### US-21 — Prevent conflicting shipment assignments

**Priority: Should have — superseded / removed from active backlog**

As a **Dispatch Coordinator**, I want the application to warn me when a vehicle has a conflicting shipment assignment so that I do not accidentally schedule the same vehicle for overlapping dispatch movements.

**Acceptance criteria**

- Each shipment has a planned dispatch date and time.
- The application identifies other shipments assigned to the selected vehicle.
- The dispatcher receives a warning when two planned movements conflict under a simple predefined scheduling rule.
- Vehicles can still be used for multiple non-conflicting shipments.

**Operational value:** Reduces double-booking errors and avoids the need to cross-check separate vehicle-assignment spreadsheets.

For the capstone, I would avoid complex scheduling calculations. A basic conflict rule using manually entered departure and expected availability times would be sufficient, provided those fields are maintained consistently.

**Subsequent decision:** **US-21 is removed from the active backlog.** Each vehicle performs at most one shipment (trip) per working day. Vehicle scheduling and conflict resolution are excluded; a simple same-day vehicle-assignment validation is incorporated into **US-14**. The original story is retained here as a record of the earlier proposal.

#### US-22 — View shipment progress and associated orders

**Priority: Should have**

As an **Office Employee**, I want to view a shipment and all its associated orders so that I can quickly respond to questions about dispatch progress.

**Acceptance criteria**

- A shipment detail screen lists its associated orders, each with its client, recipient and selected destination address.
- Shipment status is visible (`Planned`, `Loaded`, `Dispatched`).
- From an order detail screen, the user can navigate to its shipment.
- A shipment's recorded status changes appear in its history.
- Shipment information is searchable by shipment ID or vehicle.

**Operational value:** Reduces the time required to determine which vehicle carried an order and when it departed.

This also establishes a useful data structure for future delivery tracking without requiring a driver application.

#### US-23 — Monitor vehicle capacity utilization

**Priority: Could have**

As a **Manager**, I want to review payload utilization across shipments so that I can identify vehicles frequently operating with low or excessive planned loads.

**Acceptance criteria**

- For every dispatched shipment, snapshot total cargo mass, occupied carton positions and both vehicle limits. Report weight utilization and floor-position utilization separately.
- Utilization is calculated as:

$\text{Utilization} = \frac{\text{Shipment mass}}{\text{Vehicle payload capacity}}\ \cdot{100}$

- Floor-position utilization is occupied carton positions divided by configured carton positions, multiplied by 100. A vehicle can be full on the floor while below its payload limit.
- The manager can see average utilization for a selected period.
- Historical utilization remains consistent even when a vehicle's configured capacity is subsequently changed.

**Operational value:** Provides management with actionable operating data that was previously difficult to consolidate.

The application could, for example, reveal that a particular vehicle frequently departs at only 30% of its configured payload limit. This might indicate an opportunity to improve load consolidation.

However, low weight utilization does not necessarily mean inefficient transport; the vehicle might be constrained by cargo volume, delivery commitments, or other operational considerations.

### Epic F — Centralized audit trail

#### US-24 — System-wide audit trail

**Priority: Must**

As a **Manager**, I want to access a centralized log of all significant actions performed by application users so that I can monitor operational activities, identify errors, and establish accountability.

**Acceptance criteria**

1. The application automatically records every successful business-data modification, including:
   - Creation, modification, and cancellation of orders.
   - Changes to order preparation and dispatch statuses.
   - Creation and modification of shipments, including loading, physical unloading, invalidation of loading confirmation and departure.
   - Assignment of orders and vehicles to shipments.
   - Recording and resolution of operational exceptions.
   - Changes to clients, suppliers, recipients, their relationships and addresses, client pricing tiers, vehicles, SKUs, STANDARD carton rates and home zones.
   - Employee account creation, changes to employee details, role or dispatch responsibility changes, and deactivation under US-13. Identify the acting Admin and target account by account ID.
   - Expected deliveries, confirmed receipts, commitment changes and outbound postings, including charges recorded at departure. Link audit entries to the corresponding business records. Record authorized splits and, if the stretch feature is implemented, confirmed dock assignments.
2. Every audit entry contains:
   - Timestamp.
   - Username or user ID.
   - Action performed.
   - Affected entity (e.g., Order, Shipment, Vehicle).
   - Affected record ID.
   - Relevant details of the change.
3. Managers can view and filter audit logs by date, user, action, and entity.
4. Audit records cannot be edited or deleted through the application.
5. From the first database-changing operation, save the audit entry in the same transaction as the business change. A failed business write or audit write rolls back both. A retry that makes no further business change produces no duplicate event.
6. Authentication attempts may be recorded separately as security events.

**Technical implementation**

The initial database schema includes the `AuditLog` table. Each application service uses `AuditService` to record the signed-in actor and the affected business record in the same transaction.

| Field         | Description                                                         |
| ------------- | ------------------------------------------------------------------- |
| `audit_id`    | Unique log identifier (PK)                                          |
| `user_id`     | User responsible for the action (FK)                                |
| `timestamp`   | Time the action was recorded                                        |
| `action`      | CREATE, UPDATE, CANCEL, STATUS_CHANGE, etc.                         |
| `entity_type` | Order, Shipment, Vehicle, Client, SKU, Receipt, StockMovement, etc. |
| `entity_id`   | Identifier of the affected record                                   |
| `details`     | Human-readable description of the action                            |

For greater traceability, optional `old_value` and `new_value` fields can record changes to important attributes, such as an order status or a vehicle assignment.

The business service calls `AuditService` with the same JDBC connection used to write the business change.

For an order status change, the service performs the following work.

`OrderService.changeStatus()` → `Order Repository` + `AuditService` → **Single database transaction** (both records commit together or neither does).

Both writes share the same commit or rollback. The application service supplies the responsible user, the operational order ID and the reason where the workflow requires one.

**Implementation effort**

| Component                               | Estimated complexity |
| --------------------------------------- | -------------------- |
| AuditLog database table                 | Low                  |
| Central AuditService                    | Low–Medium           |
| Integration into existing services      | Medium               |
| Manager audit-log viewer with filtering | Low–Medium           |
| Recording detailed before/after changes | Medium               |

**Overall complexity: Medium.** The database and log viewer are simple. Ensuring that every relevant operation is logged consistently, atomically, and without exposing sensitive information requires more care.

The two views answer different operational questions.

- **US-09 — Order History:** Displays business events for one specific order, helping employees understand its operational progress.
- **US-24 — System-wide Audit Trail:** Records significant modifications across the application, helping management establish who changed what and when.

US-09 reads the relevant audit events linked to the operational order and, where applicable, its original request or shipment. US-27 continues to derive stock from the stock movements and operational order lines.

**Delivery decision.** Include the audit schema and `AuditService` in the first implementation increment alongside authentication. Exercise one successful write and one failed audit write in that increment. Before accepting each subsequent increment, verify that its new business-data changes are covered. The searchable Manager view is part of US-24’s Must acceptance criteria.

### Epic G — Carton inventory and stock movements

#### US-25 — Define carton SKUs and home zones

**Priority: Must**

As a **Manager**, I want a shared catalogue of products handled in cartons so that office staff, receivers and pickers identify each SKU and its home zone consistently.

**Acceptance criteria**

- A SKU has a unique code, product description and variant, a standard carton pack description and one home zone in the warehouse. A zone has a unique code and name. Several SKUs may share a zone.
- Equivalent cartons from different suppliers may use the same SKU. Only cartons of the same client and SKU can satisfy that client’s order line. Product variants or pack quantities that change what the recipient receives require distinct SKUs.
- Units per carton may be recorded as descriptive information. Cartons are counted in whole numbers. The core workflow requires the owner to be identifiable during storage and picking.
- A referenced SKU or zone cannot be deleted in a way that breaks history. Once a SKU has been used, changes that would redefine the ordered product or pack require a new SKU. The demonstration uses fixed home-zone assignments.

#### US-26 — Register an expected delivery and confirm an inbound carton receipt

**Priority: Must**

As an **Office Employee**, I want to record a client-authorized expected delivery, and as a **Warehouse Employee**, I want to confirm the full receipt for that truck visit so that stock increases once for the owning client.

**Acceptance criteria**

- Office records the authorization for one client, one supplier linked to that client and the expected carton quantities by SKU. An unlinked supplier cannot be selected. Recording the expectation creates zero stock. In the demonstration, one truck visit corresponds to one expected delivery and supplies every expected SKU in full.
- Warehouse opens that expected delivery, verifies the full quantities and confirms one receipt for the visit. Record the supplier delivery reference, receipt time, receiving user and accepted cartons by SKU. The receipt inherits the client and supplier. Show expected and accepted quantities alongside the shared SKU home zone.
- The demonstration uses matching expected and accepted counts on every listed SKU. Warehouse confirms the quantities as positive whole cartons. An incomplete line list or a quantity entered below expectation leaves the receipt unposted. A supplier delivery reference may be used once per supplier.
- In one transaction, close the expected delivery as received, save its single confirmed receipt, post one `IN` movement per accepted line and record the audit entries. Each movement identifies the client, SKU and receipt. Expected deliveries and unconfirmed receipts contribute zero stock.
- If six cartons are expected and six are confirmed, the ledger records six. A failed check or write posts nothing. Duplicate, concurrent or retried confirmation cannot add stock twice or create a second receipt for the same expected delivery, even under a different supplier delivery reference.
- Supplier X delivers three cartons and Supplier Y delivers five of the same SKU for Client A. A has eight cartons from two identifiable receipts. A third receipt for four cartons for B gives B four and leaves A at eight.

#### US-27 — Check a client’s SKU balance and trace its movements

**Priority: Must**

As an **Office Employee**, I want to see what is on hand, what has been committed and what remains available so that I can explain a shortage before an order reaches picking.

**Acceptance criteria**

- Authorized Office, Warehouse and Manager users select a client and SKU to see the home zone and all three balances in cartons. A client with no receipts for that SKU shows zero even if another client owns cartons in the zone.
- Each movement records the owning client, direction, SKU, whole-carton quantity, business timestamp, responsible user and source. An inbound entry opens its supplier receipt and expected delivery. An outbound entry opens its order and shipment. Filter by client, SKU, date and direction.
- US-26 receipt confirmation and US-20 departure are the only events that post stock movements. Starting preparation or confirming a split changes committed and available quantities. Picking, holding, loading, unloading, pre-dispatch cancellation and delivery confirmation create no stock movements.
- For each client and SKU, derive on hand from posted `IN` less posted `OUT`. Derive committed from the sum of its operational lines in `In Preparation` or `Ready`, including held portions and portions on `Loaded` shipments. Available equals on hand less committed. Users can open the orders contributing to committed. Balances and posted movements are read-only in routine screens.
- With eight cartons on hand and three committed for Client A, A has five available. An order for six shows a shortage of one even if Client B has the same SKU available. Concurrent updates cannot make either owner’s available or on-hand balance negative.

### Epic H — Partial fulfilment and linked backorders

#### US-28 — Split a short client request once and retain the outstanding demand

**Priority: Must**

As an **Office Employee**, I want to record the ordering client’s instructions about what to ship now and what to backorder so that the warehouse can prepare the agreed cartons and the client can track the balance.

**Acceptance criteria**

- Offer a one-time split for an unheld, unsplit `Registered` order with a shortage and at least one deliverable carton. For each SKU, show the request, the ordering client’s available cartons (on hand less committed), the agreed ship-now quantity and the balance. Without the ordering client’s authorization, leave the order registered and uncommitted.
- Record the ordering client’s agreement, the employee who recorded it and the time. For each SKU, ship-now plus backordered must equal the original request. Ship-now cannot exceed the lesser of the requested quantity and the client’s available quantity. Use whole cartons, omit zero-quantity lines and require at least one carton in each portion.
- Keep the original operational ID for the immediate portion and give the backorder a new operational ID. Both are the same operational order type and link to the one original request. They read its shared client, client reference, recipient, original quantities and saved delivery address, even if the address book later changes. Each portion keeps its own fulfilment lines, status, history and shipment assignment.
- At confirmation use the same transactional, all-lines reservation operation as US-05 for that client and the agreed immediate quantities. In one transaction retain the original request and its quantities, save the two portions, start the immediate portion in `In Preparation`, register the backorder with zero commitment, and write the split and reservation audit events. If a line can no longer be reserved, identify it and save none of the changes. Splitting has zero effect on on-hand stock.
- Allow one split per original request. Repeated or concurrent confirmation cannot create another backorder or duplicate a reservation. The backorder can start only when US-05 can reserve all its remaining lines for the same client. An expected delivery or a receipt for another client cannot cover the shortage. A confirmed receipt for the correct client increases its available stock, and preparation still requires a separate start.
- Find both portions through the original request. For each SKU, original cartons equal dispatched plus outstanding plus explicitly cancelled. US-20 deducts only the cartons on the departing shipment. US-08 completes only the delivered portion. Count the request once regardless of the number of departures.

**Acceptance example.** Client A orders six cartons of `KB-01` for the recipient’s North branch. A has four available and Client B has ten of the same SKU in the same zone. With A’s authorization, reserve four for immediate preparation and register a backorder for two. Both portions keep the North branch address even if the recipient later edits it. The first departure deducts four from A. An expected delivery of two for A leaves the backorder short. Once two are accepted for A, staff can start the backorder, reserve both and dispatch it on a later trip. A’s request then shows six dispatched and zero outstanding. B still has ten.

### Epic I — Inbound dock door allocation (stretch goal)

#### US-29 — Review the expected inbound workload for a receiving window

**Priority: Stretch**

As an **Inbound Manager**, I want to see which supplier trucks and carton loads are expected in a given receiving window so that I can compare the doors they could use.

**Acceptance criteria**

- Select the externally agreed date and receiving window, the expected physical truck visits and the available doors. For the first demonstration, link each visit to exactly one expected delivery under US-26, and count that delivery on one visit only. Read its client, supplier and expected SKU quantities and total its cartons by the SKUs’ shared home zones.
- Use one preconfigured travel distance in metres per inbound door and storage zone, measured along a traversable aisle route from the receiving point to the zone access point. The warehouse drawing can include section dimensions and rack rows as context.
- Flag missing or duplicate delivery-to-visit links, expected quantities, zone mappings or required distances before allocation. A recurring pattern may be entered as a concrete receiving window. Appointment generation and rescheduling are outside scope.
- Recording expected loads and confirming a door have zero stock effect. Under US-26, receiving staff confirm one full receipt against the expected delivery for each truck visit. Receiving can proceed independently of the recommendation.

#### US-30 — Recommend and confirm inbound doors

**Priority: Stretch**

As an **Inbound Manager**, I want a door recommendation for all trucks in one receiving window so that I can reduce the distance over which their cartons must be moved to storage.

**Acceptance criteria**

- For each physical truck visit and candidate door, sum **expected cartons for each zone × door-to-zone distance** across the shared SKU home zones. Minimize total carton-metres across all visits in the window. The cost uses physical destinations. Inventory ownership and outbound backorders do not change the zone or its distance.
- Assign exactly one available door to each physical truck visit and at most one visit to each door in the window. With incomplete inputs or more visits than available doors, explain why a recommendation cannot be produced. No truck is automatically moved to another window.
- Show the recommended truck–door pairs, their scores and the total. Any assignment tied for the minimum is valid. A manager can confirm the assignment for that window. Confirmation has no stock effect. The result is expressed in carton-metres.
- **Verification example.** For doors D1 and D2, distances to zones A and B are respectively (10 m, 30 m) and (30 m, 10 m). T1 brings three cartons for zone A and one for zone B. T2 brings two for zone B. The result is the same if different clients own the cartons. The recommendation assigns T1 to D1 and T2 to D2 for a total of 80 carton-metres. Swapping the doors costs 160 carton-metres.

**Demonstration rule.** One inbound truck visit carries one expected delivery, for one client from one supplier. That delivery may contain several SKUs destined for different shared home zones. The truck receives one door assignment for the visit.

The formulation follows section 2.2 of [Saving Energy by Optimizing Warehouse Dock Door Allocation](https://doi.org/10.3390/en15165862). LogiCore uses the assignment objective only. Energy modelling and savings estimates are outside the project.

### Epic J — Client tiers and shipment service charges

LogiCore charges the business client that owns each dispatched order. One fulfilment fee per shipped carton covers storage, handling and shipping. Time spent in storage does not affect the fee. A carton still in the warehouse earns no charge under this model.

**Agreed pricing rules for the first demonstration.** Use EUR, a 10% PREMIUM discount, unit prices rounded to cents and the tier and rates in force when the dispatcher confirms departure. New clients start as STANDARD. Managers maintain commercial terms. Office and Manager users can view the internal report.

#### US-31 — Maintain client tiers and carton rates

**Proposed priority: Must for the first demonstration**

As a **Manager**, I want to assign a service tier to each business client and maintain carton rates for each SKU so that staff can see the price that applies to a shipment.

**Acceptance criteria**

- Each business client has exactly one tier, `STANDARD` or `PREMIUM`. New clients start as `STANDARD`. A Manager can change the tier. Tier affects pricing only. Stock availability, shortage splits and dock-door assignments follow their existing rules.
- A Manager enters one positive STANDARD rate in EUR per carton for each dispatchable SKU, with at most two decimal places. The application displays the STANDARD rate and the PREMIUM rate side by side. It derives PREMIUM as STANDARD × 0.90, rounded to the nearest cent with half-cents rounded up. The displayed PREMIUM rate is the final unit price.
- A new SKU requires a valid rate before it can be used on an outbound order. Reject a missing or invalid rate and identify the affected SKU. For example, a STANDARD rate of €5.55 yields a PREMIUM rate of €5.00. Changes to a rate or tier apply to subsequent departure confirmations. An already posted charge keeps the terms used at its departure.

#### US-32 — Calculate charges when a shipment departs

**Proposed priority: Must for the first demonstration**

As a **Dispatch Coordinator**, I want departure confirmation to record the service charge for each dispatched order line so that every client is charged for the cartons that left on its behalf.

**Acceptance criteria**

- For each dispatched operational order line, select the owning client’s tier and the SKU’s applicable carton rate at departure confirmation. Multiply the dispatched whole-carton quantity by that final unit rate. Use decimal currency arithmetic. Sum line amounts per client within the shipment.
- Save the shipment, departure time, client, original client request reference, operational order and line, SKU, dispatched quantity, applied tier, STANDARD rate, discount percentage, final unit rate, currency and line amount, directly or through stable links. Store the monetary terms as applied. Both the report and any later reprint use these posted values.
- Create one charge per dispatched order line in the US-20 departure transaction. Loading creates zero charges. If confirmation fails, both stock and charges remain unposted. Repeated or concurrent confirmation produces one departure and one charge per line. Opening a report or confirming delivery under US-08 cannot create another charge.
- For a split request, charge only the portion on the departing vehicle. Registered, reserved, held and cancelled cartons generate no charge while unshipped. If the remaining portion departs after a tier or rate change, its charge uses the terms at its own departure. The two charges retain the same original client request reference.

#### US-33 — View the service charge report for a shipment

**Proposed priority: Must for the first demonstration**

As an **Office Employee**, I want a charge report available as soon as a shipment departs so that I can explain each client’s amount and trace it to the cartons dispatched.

**Acceptance criteria**

- A successful US-20 departure makes an internal report available from the shipment record. The report reads the US-32 charge lines posted in that transaction. Office and Manager users can open or print it by shipment ID. The report shows the shipment ID, actual departure time and currency. A planned or loaded shipment has no posted report.
- Group lines by the billed client. Show its tier as applied and each line’s client reference, operational order ID, SKU, dispatched cartons, STANDARD rate, discount, applied unit rate and amount. Show the subtotal for each client and the overall shipment total. The overall total must equal the sum of the client subtotals.
- Reopening the report after a tier or rate change reproduces the original amounts. For a split request, each departure’s report shows only the portion carried on that trip.

**Acceptance example.** Two clients each order six `KB-01` cartons for a recipient’s North branch. The STANDARD rate is €5.00 and the PREMIUM rate is €4.50. The first trip carries four cartons for the STANDARD client and all six for the PREMIUM client. The remaining two STANDARD cartons are on an authorized backorder.

| Departure | Billed client   | Cartons shipped | Applied rate per carton | Client subtotal |
| --------- | --------------- | --------------: | ----------------------: | --------------: |
| Trip 1    | STANDARD client |               4 |                   €5.00 |          €20.00 |
| Trip 1    | PREMIUM client  |               6 |                   €4.50 |          €27.00 |
| Trip 2    | STANDARD client |               2 |                   €5.00 |          €10.00 |

Trip 1’s internal report totals €47.00. Trip 2 posts €10.00 when the backorder leaves, assuming the terms still apply. The STANDARD client’s six cartons account for €30.00 across the two departures. If that client upgrades to PREMIUM before Trip 2, the two remaining cartons instead cost €9.00. Trip 1 still shows €20.00 for that client. The recipient’s branch identifies the destination. Each order’s client owes its own subtotal.

**Later extension — carton size.** When SMALL, MEDIUM and LARGE packs are introduced, the dispatched line must identify its actual size or size-specific pack SKU. Use a STANDARD rate by carton size across SKUs. For example, all MEDIUM cartons share the same STANDARD rate, whether they contain keyboards or monitors. Apply the 10% PREMIUM discount to that size rate using the same rounding rule as in US-31. If pack contents change, US-25 already calls for distinct SKUs. If physical footprints also change, revisit the one-floor-position-per-carton assumption in US-16. The first demonstration uses today’s single pack per SKU.

---

## 8. How the MVP addresses the original business problems

| Original problem              | MVP solution                                                                                                    | Expected improvement                                                                                                                                                        |
| ----------------------------- | --------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Disconnected files            | Shared client, order, expected delivery, receipt and shipment records (US-01, US-04, US-14, US-26–27)           | Office and warehouse see the same stock by client and SKU.                                                                                                                  |
| Duplicate and missing orders  | Client-scoped order references and single receipt and departure postings (US-01, US-20, US-26)                  | Two clients can use the same reference. Retrying a transaction cannot duplicate an order or movement.                                                                       |
| Unclear order status | Shared warehouse worklist, operational order history, shipment departure and delivery confirmation (US-03, US-05–09, US-20) | Staff can establish whether a portion is waiting, being prepared, held, ready, dispatched, delivered or cancelled. |
| Delayed communication | Shared worklist for registered and in-progress portions, stock checks and holds (US-05–07, US-27–28) | Warehouse can see a portion started by Office immediately. Staff can explain a shortage against the ordering client’s available stock. |
| Difficult historical searches | Search by client reference, operational order, supplier receipt or movement, and across the system-wide audit trail (US-02, US-09, US-22, US-24, US-26–27) | Staff can trace a receipt or departure. Managers can identify who changed a business record, what changed and when. |
| Limited management visibility | Demand, departures, elapsed time to dispatch, open backorders and capacity reports (US-10–11, US-23), plus client charges by shipment (US-32–33) | Managers can distinguish requests, operational portions and vehicle departures. The charge report shows each client’s share of a trip. |
