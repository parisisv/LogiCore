# LogiCore — Increment 1

## Scope

Increment 1 implements US-01, order registration. An active Office employee enters a request for a client, selects a recipient and delivery address, and enters one or more SKU lines. LogiCore creates the original client request and its first operational order, assigns the order an internal ID, and displays the saved delivery address and stock availability.

The console uses seeded employees and previously confirmed inbound stock. Requests, orders, stock movements, and audit entries are held in memory. Restarting the process resets the demonstration. I2 F4 now provides a sequential in-memory preparation start rehearsal.

## Source layout and responsibilities

| File or files | Responsibility |
|---|---|
| `src/app/Main.java` | Seeds demo data, reads console input, calls the registration service, and prints results and counters. |
| `src/app/DesktopMain.java`, `src/app/gui/` | F3's separate Swing entry point and read-only sample-order view. The console remains available through `app.Main`. |
| `src/domain/PreparationService.java` | F4 checks active Warehouse permission and every line's current availability before starting an unheld registered order. It records a successful start in the in-memory audit log. |
| `OrderRegistrationService.java` | Checks permission, reference uniqueness, recipient and address ownership, and SKU eligibility. Creates the request and order and records their audit entries. Its nested `RegistrationResult` returns the order and available cartons by SKU as observed at registration. |
| `ClientRequest.java`, `RequestLine.java` | Preserve the client reference, order date, registration timestamp, recipient, delivery address text, and original SKU quantities. |
| `OperationalOrder.java`, `OrderLine.java`, `OrderStatus.java` | Represent the warehouse work created from the request. Each order line links to its original request line and carries the full requested quantity in this increment. |
| `Client.java`, `ClientTier.java`, `Recipient.java`, `Address.java` | Represent the client, its tier, authorized recipients, and each recipient's delivery addresses. |
| `Sku.java` | Holds the item code, home zone, active flag, and STANDARD carton rate. |
| `Employee.java`, `EmployeeRole.java` | Identify the acting employee and check that registration is performed by an active Office employee. |
| `Inventory.java`, `StockMovement.java` | Calculate stock for a client and SKU from seeded inbound movements, each linked to a confirmed receipt by reference. |
| `AuditLog.java`, `AuditEntry.java` | Keep an append-only record of the two successful creation actions, including actor, time, entity, record ID, and details. |

All source files in the table other than `Main.java` are under `src/logicore/domain/`.

## How registration works

1. `Main` reads the client reference, client ID, recipient ID, address ID, order date, and SKU quantities. A blank SKU finishes line entry.
2. `OrderRegistrationService.register(...)` verifies that the actor is an active Office employee. It requires a nonblank reference and at least one line. The selected recipient must be linked to the client, and the selected address must belong to that recipient.
3. Each SKU must appear once, be active, and have a positive STANDARD rate with at most two decimal places. Each line must specify a positive whole-carton quantity.
4. `Inventory.available(...)` looks up each SKU using the selected client's ID and the SKU code. With only inbound movements and zero commitments, available stock equals on-hand stock in this increment.
5. The service creates a `ClientRequest` with a copy of the selected address text and an `OperationalOrder` with status `REGISTERED`. The order references the original request. The service adds two audit entries, one for each creation. Validation failures occur before those records are added.
6. `Main` calculates shortage per line as `max(0, requested − available)` and includes it in the console output. A shortage still allows registration of the full quantity. Every registered line commits zero cartons.

The `clientReference` is the identifier the client uses for its original request. The service trims it and compares it case-sensitively within that client. Alpha and Beta can each have a request called `REF-001`. The generated order ID, such as `O-0001`, identifies the particular operational order LogiCore will track. A later backorder can use its own operational ID while linking to the same original request.

## Demo in VS Code

### Start the console

1. Open the project folder containing `src`. Use JDK 11 or later and the VS Code Java extensions.
2. Open `src/logicore/app/Main.java` and select **Run** above `main`. Enter input in the integrated terminal.
3. For a terminal launch from the project root on Windows PowerShell, use the commands below.

```powershell
$logicoreSources = Get-ChildItem -Path src/logicore -Recurse -Filter *.java |
    Select-Object -ExpandProperty FullName
javac -d out $logicoreSources
java -cp out logicore.app.Main
```

Run the cases below in **one fresh session**, in the listed order. At each prompt, enter the value and press Enter. Press Enter on an empty line at **SKU code (blank to finish)** to submit the order. The order date uses `YYYY-MM-DD`.

### Enter these cases

| Prompt | 1. Fully stocked | 2. Duplicate | 3. Shortage | 4. Wrong address | 5. Same reference, different client |
|---|---|---|---|---|---|
| Client reference | `REF-001` | `REF-001` | `REF-002` | `REF-003` | `REF-001` |
| Client ID | `C01` | `C01` | `C01` | `C01` | `C02` |
| Recipient ID | `R01` | `R01` | `R01` | `R01` | `R02` |
| Address ID | `A01` | `A01` | `A01` | `A02` | `A02` |
| Order date | `2026-12-01` | `2026-12-01` | `2026-12-01` | `2026-12-01` | `2026-12-01` |
| SKU code | `KB-01` | `KB-01` | `KB-01` | `KB-01` | `KB-01` |
| Cartons | `4` | `4` | `10` | `4` | `4` |
| Next SKU code | Empty | Empty | Empty | Empty | Empty |

### Check the output

| Case | Expected result | Requests / orders / audit entries |
|---|---|---|
| 1. Fully stocked | `O-0001` is `REGISTERED` at `10 Industrial Road, North Dock`. Four requested, eight available, zero short, zero committed. | 1 / 1 / 2 |
| 2. Duplicate | The service rejects `REF-001` for Alpha and names the existing `O-0001`. | 1 / 1 / 2 |
| 3. Shortage | `O-0002` is `REGISTERED` with all ten cartons. Eight available, two short, zero committed. Eight are still available because the first registration reserved zero. | 2 / 2 / 4 |
| 4. Wrong address | The service rejects `A02` because it belongs to `R02` and the selected recipient was `R01`. | 2 / 2 / 4 |
| 5. Same reference, different client | `O-0003` is `REGISTERED` for Beta. Four requested, twelve available, zero short, zero committed. Beta's availability comes from its own receipt. | 3 / 3 / 6 |

To demonstrate multiple lines, add `MS-01` and a quantity of `2` before the blank SKU in case 1. Alpha has three available mouse cartons, so that line shows zero shortage. The request, order, and audit counts are the same as in the table.

To end the demo, press Enter at an empty **Client reference (blank to exit)** prompt. The expected results above come from source review.
