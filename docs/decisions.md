# LogiCore decision log

**Revision 2 · 13 December 2026**  
Companion to the [development roadmap](roadmap.md). This register distinguishes explicit decisions, planning recommendations and unresolved questions. The recording date is not a claim that every rule was approved on that day.

**Remaining capacity decision** — team capacity is extremely limited. Continue pushing work toward the 21 January 2027 deadline.

## How to read an entry

| Status | Effect |
|---|---|
| `ACCEPTED` | Apply the recorded project decision within its stated scope. For a rule from the adopted backlog, this means the current design baseline. It does not imply implementation, verified client practice or individual instructor sign-off. |
| `PROPOSED` | A recommendation or priority awaiting a team decision. Use it for planning. Do not silently convert it into a requirement. |
| `OPEN` | A question with no confirmed answer. The row identifies when it matters and who could resolve it. |
| `SUPERSEDED` | A previous approach has a replacement. Preserve the old row and follow the replacement. |
| `REJECTED` | A considered option explicitly declined. Record the reason and any conditions under which it could be reconsidered. |

IDs are permanent. A status heading applies to all rows in its section. A source reference identifies the basis, not an invented vote or approval date. Roadmap task IDs are stable references to the [work packages](roadmap.md#work-packages).

## Evidence and authority

| Key | Basis | How to use it |
|---|---|---|
| CASE | Original winter-semester LogiCore case study | Shared internal relational database, order and shipment traceability, management visibility and incremental Agile delivery. The case does not specify the detailed 3PL operating model. |
| COURSE | OOP and Databases course outlines, project management deliverables brief | Ground the technology and learning outcomes. Keep planning artefacts aligned with the WBS, RACI, Gantt, estimates and risk register. |
| V2 | [Business Process Analysis and MVP Requirements](requirements/LogiCore__Business_Process_Analysis_and_MVP_Requirements_v2.md), 29 November 2026, especially §§3–5 | Current business baseline selected by the user. Some priorities remain expressly proposed. Preserve US numbers and read the complete criteria. |
| DESIGN | [ER model](architecture/LogiCore_ERD.md) and [MySQL DDL](../database/LogiCore_Schema.sql) | Existing technical design. Resolve differences with intended behavior before changing either layer. |
| I1 | [Increment 1 guide](increments/LogiCore_Increment_1.md), [Java](../src/) and the reported demonstration | Evidence of current behavior. A prototype limitation is not a permanent business rule. |
| TEAM | Project-owner directions on stack, language, scope and collaboration, including the 13 December revision requiring US-28 in Minimum and sub-team ownership. [Repository guidance](../AGENTS.md) | Explicit decisions take precedence over earlier proposals. Each sub-team organizes its own assignments. |
| PLAN | [Roadmap revision 2](roadmap.md) | Implementation sequence, dependencies and delivery targets. Separate the accepted scope in A11–A12 from the proposed handoffs and timing in P01–P02. |

For a conflict, identify whether it concerns academic deliverables, business intent, an implementation choice or observed behavior. Cite both sources and the affected stories. Only the decision owner can change a requirement. Continue unaffected work while waiting for a material clarification.

## ACCEPTED · Project and delivery decisions

| ID | Decision and basis | Rationale and consequence |
|---|---|---|
| A01 | Build a Java desktop system on internal infrastructure with a shared relational database. CASE, TEAM. | Different employees need the same current order. A successful single-process demonstration alone cannot satisfy shared persistence. F2–D5. |
| A02 | Use OpenJDK 17, plain Java, named packages, Swing/AWT, MySQL and JDBC. Use MySQL Workbench for modelling. TEAM, COURSE. | Keep code explainable in the courses. The working reference JDK is 17.0.21.1. The supplied DDL specifies MySQL 8.0.16+ and InnoDB. The JDBC driver is a necessary integration dependency. F2–F6. |
| A03 | Separate GUI/event handling, domain behavior and data access. Prefer encapsulation and composition. Use inheritance and interfaces when substitutability or shared behavior justifies them. TEAM, COURSE. | A disabled button cannot enforce permissions. Services check permissions and domain methods govern transitions. Avoid adding frameworks or GUI dependencies to the domain. |
| A04 | Use a hybrid sequence with incremental demonstrations. Cover the entire application, showing dependencies from increment through feature, class, collaboration and observable outcome. TEAM. | Start critical domain work, then integrate SQL/JDBC and GUI in parallel. Keep the system runnable at each handoff. P01 proposes the actual boundaries. |
| A05 | Use Minimum, Target and Extended delivery targets and account for every story. TEAM. | Target includes all active Must criteria and selected Should items. Minimum includes US-28 under A11. Preserve the remaining backlog priorities and disclose gaps. |
| A07 | Formal testing is outside capstone scope. Use minimal demonstrations, compilation and targeted validation. TEAM, COURSE. | No automated suite, mocks, testing library or separate testing phase. Show the changed outcome and the most consequential failure where practical. For the first shared write, retain the specific US-24 rollback demonstration. Never claim unobserved behavior. |
| A08 | Use Git and the public LogiCore repository. Keep source, shared instructions and portable configuration under version control. TEAM. | Keep generated files, personal IDE data and credentials out. Review AI-generated diffs. The owner chooses when to commit or publish. |
| A09 | Respond in Greek to Greek prompts and respect explicit language preferences. Keep shared code, documentation and context files in English. TEAM. | Preserve English technical terms when explaining in Greek. Use one set of decision IDs. Avoid claims of a fixed token multiplier across languages. |
| A10 | Only human decision makers can approve, reject or supersede an entry. TEAM. | Agents can propose changes, identify conflicts and record explicit approvals. A generated plan or implementation alone cannot authorize a scope change. |
| A11 | **US-28 is required in the Minimum viable submission (I1–I6).** TEAM, 13 December 2026. | A short request must retain its outstanding demand through later fulfilment. Demonstrate one authorized split, the original ID and one linked backorder, independent shipments and delivery, and zero remaining demand for the fulfilled example. This replaces the earlier placement in I8. See B09 and P01. |
| A12 | **Organize responsibilities by three sub-teams** — Java domain model programmers, SQL specialists and GUI developers. TEAM, 13 December 2026. Supersedes A06. | Use Java, SQL and GUI as ownership labels across tasks and reviews. Each sub-team reports available capacity. Count shared effort once. See P02 and O06. |

## ACCEPTED · Resolved implementation decisions

| ID | Decision and source | Operational reason and implementation consequence |
|---|---|---|
| O01 | Use MySQL-generated database keys for identity and foreign keys. Keep friendly I1 labels in the UI, with an explicit mapping for sample records. Suggested resolution accepted 20 December 2026. | Do not infer database identity by stripping letters or using list size. If stable external codes are required, add and agree schema columns before implementing that behavior. F1; R1/R3. |
| O02 | Use documented trimming and MySQL `utf8mb4_0900_ai_ci` comparison semantics for the shared client-reference path. Suggested resolution accepted 20 December 2026. | Apply the same comparison for Java lookups and database uniqueness checks. `REF-001` and `ref-001` denote the same reference for the same client. If exact distinctions are later required, align the schema and lookup rules before implementation. F1/R3. |
| O03 | Use a disposable demo MySQL schema, an agreed JDBC driver and runtime classpath, and a repeatable sample-data procedure. Suggested resolution accepted 20 December 2026. | Keep secrets and personal connection settings outside Git. Document initial Admin setup together with its audit event. F2/F5; O03 is now the setup method rather than an unresolved database choice. |
| O09 | Use explicit refresh for the multi-user demonstration. Suggested resolution accepted 20 December 2026. | Refresh affected views after committed actions and when opening or refreshing a worklist. Demonstrate visibility between two sessions; do not add polling unless automatic refresh is separately approved. F6/W3. |

## ACCEPTED · Business and data rules

These are the rules to preserve when implementing the corresponding stories. The detailed case assumptions come from V2 and explicit user choices. Priority questions for the Admin and billing demonstrations remain separate.

| ID | Decision and source | Operational reason and implementation consequence |
|---|---|---|
| B01 | One multi-client fulfilment centre. Each client owns stock, authorizes supply and selects a linked recipient and address. V2 §§3–4, US-01, US-04. | A recipient or supplier may serve several clients. Use distinct many-to-many links. Save the selected destination on the request. Later address edits must not rewrite history. R1, R3, M2. |
| B02 | Use whole, positive, single-SKU cartons with one standard pack per SKU and one fixed home zone. US-25, US-27. | Share zones while keeping ownership visible. Preserve used SKU identity. Changes to variant or pack that alter contents require a new SKU. M3, W3. |
| B03 | Pool interchangeable cartons within a client and SKU. Preserve supplier history on receipt. US-26–27. | No cross-client substitution, lots or receipt-level picking. A supplier's stock for a second owner cannot cover the first owner's shortage. R2, W1. |
| B04 | One visit has one expectation for one client and linked supplier, followed by one complete receipt. No missing, damaged or short receipts in the demonstration. US-26. | An expectation creates zero stock. Incomplete confirmation stays unposted. Use one posted receipt per expectation and one delivery reference per supplier. R2, R5. |
| B05 | The unique demand key is client plus client reference. One original request starts with one PRIMARY operational order. US-01–03. | Keep the external reference and generated order ID distinct. Preserve all requested quantities on shortage. Registration commits zero. Before split only a registered instruction can be corrected without creating a second order. R3, X1. |
| B06 | Compute balances per owner and SKU. V2 §3.2, US-05, US-27, DESIGN. | On hand equals receipts less departures. Committed equals lines in preparation or ready, including held and loaded portions. Available equals on hand less committed. Only receipt and departure are physical postings. W1, D2. |
| B07 | Starting an unheld registered portion reserves all its lines or none. Warehouse confirms owner, pick and positive packed kg to make it ready. US-05–06. | Lock, reread and reserve in a single transaction. Record readiness user and time. Each portion has its own mass. W1, W2, X2. |
| B08 | A hold is independent of order status. US-07, US-20. | Preserve commitment and visibility. Block start, finish, loading and the entire departure. A physical unload remains available. Record reason, resolution, user and times. W2, L3. |
| B09 | Allow a single client-authorized shortage split into immediate and backordered portions. US-28, A11. | Keep one original request, its destination and the primary ID. Require two nonempty portions and positive lines. Reuse W1 for the primary and leave the backorder registered. X2 and W4 implement the split. L4 and D2–D5 trace both trips, completion and per-SKU reconciliation. X1, X3, X4 and X5 extend the workflow with US-03 safeguards and withdrawal where applicable. |
| B10 | Office may withdraw an eligible portion before dispatch, including one on hold. US-03, US-14, US-20. | Physically unload first if loaded, unassign and return picked goods before cancellation. Record the reason, actor and time. Release only this commitment, with no stock movement or charge. X3, O05. |
| B11 | One vehicle may perform at most one shipment per working date. BR-SH-01, US-14, US-20. | Enforce vehicle/date uniqueness. Reuse an emptied planned trip. Departure must match the centre's local working date. Scheduling and conflict resolution are excluded. L2, D2. |
| B12 | Assign whole unheld ready portions to one planned trip at a time. Multiple owners and destinations may share a trip. US-14–18. | Use one floor position per carton without stacking. Sum mass once per portion. Exact limits pass. Demonstration data assumes each portion fits at least one vehicle. Redistribute complete portions on overload. L1, L2, T2. |
| B13 | Warehouse owns physical load and unload. Only an Office user with dispatch responsibility confirms departure. US-12, US-20. | Only planned loads are editable. A valid load is nonempty, fully committed and within both limits. Unload clears the loading confirmation while preserving history. Reconfirm after changes. L3, D2. |
| B14 | A shipment departs once. Office records delivery separately per dispatched portion. US-08, US-20. | Recheck the entire load and post all members, quantities and history together. Freeze membership. Distinguish delivery and recording times. Completion changes no stock and creates no second departure. D2, D3. |
| B15 | Office, Warehouse, Manager and Admin are the four roles. Dispatch is an Office permission. US-12–13. | Use individual active accounts and recheck current rights on protected actions. Deactivation retains history. Protect the last active Admin. The scope of the Admin editor is P04. F5, M1. |
| B16 | US-24 applies from the first shared write. US-09 provides the order timeline and US-27 the movement trail. | Use one connection and one commit for the business action and linked audit entries. No extra event on a no-change retry. Manager filters are required for full coverage. Never reconstruct stock from audit prose. F5, D4, X5. |
| B17 | The current demonstration uses a STANDARD rate per SKU and PREMIUM at 90%, rounded half up to cents per unit. V2 Epic J, DESIGN. | New clients default to STANDARD. A new outbound SKU needs a valid price. Snapshot applied terms at each departure. Historical reprints retain those terms. The proposed priority is separate from the pricing rule. R1, D1–D2, M3, T3. |
| B18 | Count original demand, operational portions, departures and cartons separately. US-10–11, US-23. | Include only dispatched observations in time to dispatch, measured per portion from original registration. Report open backorders separately. Exclude overdue calculations. Snapshot capacity for later utilization. D4, T1, E1. |
| B19 | Inbound door allocation is stretch work. US-29–30. | Minimize total carton-metres across one-to-one assignments in an external window. Confirmation has no stock effect. Receipt proceeds independently. No scheduling or energy model. E3, E4. |

## PROPOSED · Implementation and scope choices

| ID | Recommendation | Reason, consequence and decision point |
|---|---|---|
| P01 | Place X2 and W4 in I4, integrate independent shipment assignment in I5 and demonstrate both departures in I6. Keep I7–I9 for Target additions and I10 for Extended work. | X2 depends on W1 and persisted receipt and request data. It can proceed before X1 corrections. The US-03 cancellation path remains in I8. A11 fixes US-28 in Minimum even if the internal sequence changes. See O07. |
| P02 | Java leads order and reservation rules, SQL leads schema and transaction work, and GUI leads screens and demonstrations. | For US-28, Java defines the split contract, SQL coordinates locks and audit writes, and GUI shows both portions and remaining demand. Confirm the handoffs and review contacts within each sub-team. See A12. |
| P03 | Keep I1 runnable. Add one desktop launch path, small services and JDBC query/write helpers. Prefer one shared implementation of each business rule. | Avoid maintaining two complete systems. Keep in-memory exercises limited to the agreed learning slice. Reuse Swing layouts. Avoid a framework migration. Confirm the F1 contract before parallel edits. |
| P04 | Plan US-13 and US-31–33 in Target at the backlog's proposed Must level. Select US-10, US-11, US-17 and US-19 as Target Should stories. | The feature table and individual priorities differ on account management. US-20 already depends on the US-32 calculation. Keep account bootstrap, rates, departure amounts and audit in Minimum. Confirm the need for the full editors and printable report at O07. |
| P05 | Use the supplied schema's stock views, generated keys, price snapshots and transaction protocols with Java services. | Reuse existing integrity constraints. Review the core DDL on an isolated database, then document any adjustments. Avoid duplicate charge and stock writes. Confirm locking conventions in F5 and W1. |
| P06 | For a small optional window, compare all feasible distinct truck–door pairings in Java and choose a minimum. | This implements the assignment objective without an extra solver for a tiny demo. Work grows rapidly with window size. If a formal LP solver or larger cases are required, resolve O08 before choosing the method. |
| P07 | Use a task ID, short review and observed outcome for each handoff. | Keep one authoritative plan. The issue or pull request can carry the evidence. Update the roadmap only for scope, sequencing or milestone changes. Ratify this lightweight procedure at the next review. |

## OPEN · Decision queue

The suggested lead sub-team or coordinator gathers information and recommends an answer. The team or the instructor, where relevant, decides. An open item blocks only the affected work. Suggested defaults remain proposals until adopted.

| ID | Question and evidence | Suggested resolution | Lead and latest useful point |
|---|---|---|---|
| O04 | Which local time zone defines the centre's working date, including daylight-saving changes? | Configure one centre zone, keep UTC event times and save the offset at actual departure. Use Europe/Athens only if confirmed for the centre. | SQL before D1. Java uses the same policy for reporting periods. |
| O05 | How should a Warehouse employee distinguish an in-progress portion with nothing picked from one requiring return? The schema records returns and readiness, without a separate partial-pick ledger. | Require an explicit Warehouse clearance for started work, recording either no goods picked or actual return with details. Require actual return for ready work. Make the evidence auditable and invalidate it after re-picking. Agree the representation before coding. | Java and Warehouse workflow reviewer before X3. |
| O08 | Is a formal optimization method required if the team selects US-30? | Agree a maximum example size and permitted approach. Keep the 80 versus 160 carton-metre example. Leave E3–E4 outside the main dependency chain. | Java and supervisor only if the extension is selected. |
| O10 | Do all tracked agent and project documents reflect the current repository paths and minimal verification policy? The reviewed working tree contains a local change to AGENTS.md. | Review that diff before publishing it. Reconcile root README and agent links with `docs/requirements/`, `docs/increments/`, `docs/architecture/`, `database/`, `docs/roadmap.md` and `docs/decisions.md`. Verify I1 references to `src/app/Main.java` and `app.Main`. | Documentation owner before onboarding another contributor. No functional dependency. |

## RESOLVED · Decision outcomes

| ID | Outcome | Consequence |
|---|---|---|
| O06 | Team capacity is extremely limited. Continue pushing work toward the 21 January 2027 deadline. | Treat 21 January 2027 as the working deadline and plan delivery against available team capacity. |
| O07 | The instructor requires no additional Must criteria. | No instructor-driven Must scope is added to the minimum demonstration. |

## SUPERSEDED · Retained history

| ID | Earlier idea | Replacement and consequence |
|---|---|---|
| A06 | Earlier allocation of responsibility by individual profile | A12 replaces this planning convention. Use sub-team ownership and confirmed availability under O06. |
| S01 | US-21 planned time-conflict checks for multiple daily trips | B11 and US-14 enforce one vehicle/day. No scheduler, estimated vehicle availability or separate US-21 implementation. |
| S02 | A roadmap limited to the Java domain model | A01–A04 cover the complete capstone lifecycle through Swing and shared MySQL. Keep the console as a learning baseline. |
| S03 | Inventory pooled across business clients | B01–B03 restrict pooling to a single owner and SKU. The shared storage zone does not change ownership. |
| S04 | Earlier pallet-based vehicle capacity | B02 and B12 use whole cartons and one position per carton for the current model. Apply the mass constraint independently. |
| S05 | Earlier discussion of a common rate by carton size | B17 follows the more specific current V2 first-demonstration rule and DDL. Size-based pricing remains a later extension. Revisit vehicle positions if footprints change. |

## REJECTED · Declined for this release

| ID | Option | Evidence and consequence |
|---|---|---|
| J01 | SQLite as the project database | Explicit user selection of MySQL and MySQL Workbench. Use A02 for shared development. |
| J02 | An overdue-order KPI in the current report | Explicit decision to remove overdue calculations. There is no agreed promise-date rule. Use B18 and revisit only if a measurable due-date definition is approved. |

## EVIDENCE · Demonstrations and remaining gaps

These records track observed implementation evidence. They do not approve scope changes or convert unverified acceptance criteria into accepted behavior.

| ID | Status and evidence | Remaining gap and affected scope |
|---|---|---|
| E01 | F3 demonstrated selecting the labelled in-memory order, refreshing twice with one row and unchanged details, and displaying an empty-state message. | US-02 search by ID/reference, client/status/date filters, cross-client reference distinction and split-request history are not demonstrated by F3. US-12 login, role-specific UI and denied-access demonstration remain F5/F6 work. The active Office actor is a fixed demo identity. F3 does not read shared database rows. |
| E02 | F2 has a parameterized read-only client lookup and documented local connection settings. | A live read against the intended provisioned schema remains unverified. Schema provisioning and repeatable sample-data setup are O03 handoff evidence. No schema script was run as part of the F3 demonstration. |
| E03 | F4 console demonstration confirmed successful all-lines start, derived commitments, repeat rejection with no extra audit event, short-order rejection without partial commitment, Office denial, Beta stock isolation, and unchanged I1 registration counts. | In-memory sequential behavior only. Hold rejection and inactive Warehouse denial were not demonstrated. No concurrent safety, JDBC persistence, transaction rollback, durable audit, US-27 arbitrary balance lookup, or movement-history filtering is established. W1 supplies database locks and persisted balances; later US-27 UI work supplies selection and movement history. |
| E04 | F5 disposable MySQL walkthrough confirmed bootstrap and audited demo account provisioning, active sign-in and wrong-password rejection, successful Office client creation, Warehouse denial without data changes, and restricted-login audit failure rolling back the client. Operator inspection confirmed audit timestamps/details, no audit event after failed business insertion, and database rejection of audit update/delete. | US-12 inactive-account sign-in, permission changes during an open session and non-Admin account creation remain unverified and are deferred due to limited time. US-24 no-change retries remain unverified and are deferred. Additional recommended manual checks were skipped due to limited time. Full account management, Manager audit search and complete audit coverage remain later work. |
| E05 | **R1 · Confirmed 27 December 2026.** The user confirmed live database verification of the R1 implementation in the disposable schema. The R1 walkthrough records the setup and read paths for two owners, linked suppliers and recipients, multiple addresses, SKU pack/zone, rates, vehicle limits, owner-specific zero balances, Manager account provisioning, role checks and audited writes. | This confirms the R1 handoff demonstration only. It does not complete US-04 maintenance and historical-address criteria, US-14 shipment behavior, US-25 referenced-record protection, or US-31 Manager editing and departure snapshots. R1’s disposable fixture uses STANDARD clients, so a PREMIUM-client read remains unverified. The first-use inventory-key helper needs proof from an initially absent pair, and R2/R3 must integrate key creation with their business transactions. Nonzero cross-client stock isolation is deferred to R2 receipt verification. Full US-12 lifecycle behavior and US-24 audit viewing/filtering remain later work. |
| E06 | **I3 R2 · Manual demonstration confirmed 27 December 2026.** The project owner confirmed the [receiving walkthrough](../README.md#demonstrate-r2-receiving). Office registered eight KB-01 cartons for Alpha with zero stock effect. Warehouse confirmed the full receipt once, saw the received quantities on reopening and rejected a repeat. Alpha had eight available and Beta zero. This covers the receiving side of E05's inventory-key and ownership checks. | The later [SKU and transaction safeguards](../README.md#r2-review-checks) compiled on Java 17 and await live verification. See the [R2 follow-up checks](roadmap.md#r2-follow-up-checks) for outstanding US-26, US-27, US-12 and US-24 scenarios. R3 still needs to demonstrate first-use inventory keys during order registration. |

## Maintaining the record

1. **Raise the change.** Identify the trigger, business outcome, source, story and task IDs, affected roles and existing decision. State whether the current behavior, requested behavior or both would change.
2. **Compare options.** Describe the impact on stored data, Java methods, UI actions, demonstrations, available effort and work that would move out of scope. Identify the smallest decision needed to unblock work.
3. **Record the human outcome.** Keep the ID of an open question as it moves to a decision. Add the date, person or team who confirmed it and a meeting note, issue or PR link. When replacing an already accepted rule, give its replacement a fresh ID and cross-link the old row as superseded. Preserve rejected alternatives.
4. **Synchronize the affected sources.** Update the backlog for changed business intent, this log for rationale, the roadmap for sequence or ownership, and ERD, SQL, Java, README or agent guidance as applicable. A change to a task owner alone does not rewrite a business rule.
5. **Close the handoff.** Tell affected sub-teams which task is unblocked. Link the implementation and observed result when available. Keep decision acceptance and implementation completion as separate facts.

### Entry template

```text
ID and status
Recorded on / decided on / confirmed by / evidence
Question and trigger
Decision or recommendation
Reason and alternatives considered
Affected stories, task IDs and source files
Operational and data consequences
Owner, next action and review point
Supersedes / superseded by
Implementation reference and observed outcome, if available
```
