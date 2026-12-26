# LogiCore

LogiCore is an academic warehouse and logistics information system developed for the winter-semester capstone of the MSc in Enterprise Software Development at the University of Macedonia.

**Current milestone — I1 registration, F3 read-only Swing sample-order review, and F4 in-memory preparation start are demonstrated.** F1 order tracing and the F2 read-only JDBC client query are implemented, while the F2 real-schema demonstration remains unverified. Console and desktop sample business data remain in memory.

## Business problem

LogiCore operates a logistics centre that prepares orders, organizes shipments and loads vehicles for delivery. Disconnected files and legacy applications lead to missing or duplicate entries, inconsistent statuses, delayed updates, difficult historical searches and limited management visibility.

The project addresses these problems through shared operational records, validated inputs, explicit workflows, traceable changes and useful reporting.

## Application purpose

The planned application supports a third-party logistics warehouse serving multiple business clients. Each client owns its inventory, and LogiCore registers and fulfils orders on that client's behalf.

The MVP backlog covers client requests and operational orders, inbound receipts, inventory, order preparation, shipments, vehicle capacity, audit history, reporting, employee administration, inbound dock allocation and billing. These capabilities are delivered incrementally. Their presence in the backlog or database schema does not mean they are implemented in Java.

## Technology stack

| Area | Technology and current use |
| --- | --- |
| Language | Java 17, with OpenJDK 17.0.21.1 as the team's reference environment |
| Development environment | Visual Studio Code with Java language and debugging support |
| Current interfaces | Console input through `Scanner`; F3 read-only Swing sample-order view |
| Preparation demo | F4 console start for an unheld registered order; shared database reservations remain future work |
| Desktop scope | F3 sample review only; login and shared database reads remain future work |
| Current storage | I1 business data uses in-memory Java objects; F2 adds a read-only MySQL client query |
| Database access | MySQL through JDBC and `PreparedStatement` |
| Database modelling | MySQL Workbench, ER diagram and SQL DDL |
| Version control | Git and GitHub |
| Build | Plain Java project compiled with `javac`; no Maven or Gradle required |

The I1 registration and F1 trace workflows use the Java standard library and do not require a database connection. F2's client lookup uses the MySQL Connector/J JAR in `lib/` and the local environment settings described below. It reads only and does not establish shared business persistence.

## Current implementation

Increment 1 implements the order registration workflow from US-01 and establishes its initial audit support. The F1 trace slice adds an in-memory order lookup and a Registered/In Preparation console worklist.

1. An active Office employee registers a request for a client.
2. The employee selects an authorized recipient, one of that recipient's addresses and an order date, then enters SKU lines with positive whole-carton quantities.
3. The application validates the inputs and prevents duplicate client references within the same client. Different clients may use the same reference.
4. It preserves the original request and delivery address text, creates an operational order in `REGISTERED` status and displays stock availability and shortage for each line.
5. It records two audit entries for a successful registration, covering creation of the request and operational order. Rejected registrations create neither record.

The F1 trace can also find a registered order by its I1 display ID and print its request reference, owner, recipient, saved address, SKU, zone and status. Its worklist screen read check is limited to active Warehouse or Manager employees. This is a trace/review slice, not MySQL persistence or a preparation start.

F3 provides a separate Swing entry point, `app.DesktopMain`, with a selectable, labelled sample order, read-only details and explicit refresh. The demonstrated sample shows its operational ID, owner, client reference, recipient, saved delivery address and status. Refreshing twice retained the single row and its details. Launching with `--empty-demo` displayed `No orders available`. The view calls the existing in-memory, role-checked order lookup. It does not provide sign-in, shared persistence, searching or filters.

F4 adds console action `5` for an active Warehouse employee to start an unheld `REGISTERED` order. The service rechecks every line against the owning client's available balance before changing status. A successful start derives commitments from all in-preparation lines and adds one in-memory audit entry. A repeat or any short line leaves the order and audit log unchanged. The demo showed four of Alpha's eight cartons committed, leaving four available. A separately stocked Beta order reserved from Beta's balance. This is a sequential, in-memory rehearsal, not shared or concurrent reservation.

Stock is calculated separately for each client and SKU using seeded inbound movements. A shortage does not prevent registration of the full request. Registration reserves zero cartons and does not reduce on-hand stock.

The console uses predefined employees, clients, recipients, addresses, SKUs and stock. It does not provide login or master-data maintenance. All records disappear when the application exits, and generated order IDs restart with a fresh process.

F2 provides a read-only client query, but a successful read against the intended schema remains unverified. Database-backed registration and preparation reservations, linked backorders, operational inbound receiving, shipments, billing, reporting, authenticated GUI access and durable audit remain future work. The existing employee role check and registration audit records do not constitute complete application-wide authorization or auditing.

The F1 trace does not yet subtract in-preparation commitments from on-hand stock, compare database-style references, use MySQL-generated keys, authenticate accounts or write shared audit records.

## Compile and run

### Prerequisites

- A JDK 17 installation with `java` and `javac` available on `PATH`.
- For editor-based execution, VS Code with the Extension Pack for Java.
- MySQL Connector/J in `lib/` for the optional F2 client lookup.
- A provisioned MySQL `logicore` schema and local connection settings to demonstrate the F2 query. This project does not execute the schema script automatically.

Open the project root containing `src` and this README.

### Run in VS Code

Open `src/app/Main.java` and select **Run** above `main`. Enter responses in the integrated terminal. The entry point is `app.Main`.

### Compile and run in Windows PowerShell

Run the following from the project root.

```powershell
$sources = (Get-ChildItem -Path src\app,src\domain,src\data -Recurse -Filter *.java).FullName
javac -d out $sources
if ($LASTEXITCODE -eq 0) {
    java -cp "out;lib/*" app.Main
}
```

These commands compile the named application packages into `out` and launch the console only if compilation succeeds. The runtime classpath includes Connector/J from `lib/`. VS Code's Java project configuration uses `bin` for its own compiled output. Both folders contain generated files and should remain outside version control.

### Configure the read-only MySQL lookup

The F2 console action is a read-only connection demonstration, not an authenticated production workflow. It reads `client_id`, `client_name` and `pricing_tier` from the `client` table. Use a local database account with only the required `SELECT` permission for this slice. Configure these environment variables in the local process environment before launching:

| Variable | Example shape |
| --- | --- |
| `LOGICORE_DB_URL` | `jdbc:mysql://127.0.0.1:3306/logicore` |
| `LOGICORE_DB_USER` | Local MySQL account name |
| `LOGICORE_DB_PASSWORD` | Local MySQL account password |

Keep actual values outside source files, Git and shared setup documentation. Do not embed credentials in the JDBC URL. Missing settings or a connection/query error are reported by the console. The application does not create or modify the schema.

### Try the registration workflow

The console now offers four actions:

| Action | Result |
| --- | --- |
| `1` register | Run the existing registration workflow |
| `2` lookup | Find a registered order by I1 display ID and trace request, owner, SKU and status |
| `3` worklist | Display Registered/In Preparation in-memory work using the Warehouse employee view |
| `4` MySQL client lookup | Read a client by its generated database ID, or report that no matching client exists |

Enter the following values at the console prompts.

| Prompt | Value |
| --- | --- |
| Client reference | `REF-001` |
| Client ID | `C01` |
| Recipient ID | `R01` |
| Address ID | `A01` |
| Order date | `2026-12-01` |
| SKU code | `KB-01` |
| Cartons | `4` |
| Next SKU code | Press Enter without entering a value |

In a fresh session, the result should be order `O-0001` in `REGISTERED` status, with four cartons requested, eight available, zero shortage and zero committed. The counters should show one request, one order and two audit entries.

For action `4`, enter a `client_id` that exists in the provisioned `logicore` database. The result displays the database ID, client name and pricing tier. An unknown positive ID returns a clear empty result. If the schema or connection settings are unavailable, the console reports the lookup failure; it does not substitute the in-memory Alpha/Beta examples. Press Enter at the action prompt to exit. See the Increment 1 guide for the full registration demonstration, including duplicate references, shortages, unrelated addresses and stock isolation between clients.

## Source layout

| Location | Responsibility |
| --- | --- |
| `src/app/Main.java` | Demo data, console input, service calls and output |
| `src/app/DesktopMain.java` | F3 in-memory sample setup and Swing launch |
| `src/app/gui/` | F3 read-only order selection, details and refresh |
| `src/domain/` | Domain classes, registration validation, inventory calculations and audit records |
| `src/data/` | JDBC connection and read-query code, separate from the domain and console |
| `lib/` | MySQL Connector/J dependency |
| `.vscode/settings.json` | Shared Java source, output and dependency configuration |

Keep GUI handlers, business logic and database access separate as the application grows.

## Requirements and technical documentation

The following paths are relative to the repository root.

| Document | Purpose |
| --- | --- |
| [MVP requirements and user stories](docs/requirements/LogiCore__Business_Process_Analysis_and_MVP_Requirements_v2.md) | Approved business workflows, rules, priorities and acceptance criteria |
| [Increment 1 guide](docs/increments/LogiCore_Increment_1.md) | Class responsibilities, registration workflow and demonstration scenarios |
| [ER diagram and database design](docs/architecture/LogiCore_ERD.md) | Target entities, relationships and database write protocols |
| [MySQL schema](database/LogiCore_Schema.sql) | Target relational schema, constraints and views |
| [Shared agent instructions](AGENTS.md) | Scope boundaries, course conventions, verification and team language policy |

Consult the requirements for intended behavior and the source code for implemented behavior. Database design files describe the target system and are not needed to run Increment 1. Review schema scripts before executing them against any database.

## Development practices

- Deliver small changes tied to explicit acceptance criteria and an agreed increment scope.
- Preserve the existing registration scenarios when changing related behavior. A successful demonstration covers those scenarios and does not establish full MVP acceptance or multi-user safety.
- Review AI-generated code and verify relevant success, rejection and edge cases before committing it.
- Follow `AGENTS.md`. Repository code and context files use English. Teammates may interact with agents in Greek and request Greek explanations while retaining technical terms in English.

## Dependency Management

The `JAVA PROJECTS` view in VS Code (bottom left corner) allows you to manage your dependencies. More details can be found [here](https://github.com/microsoft/vscode-java-dependency#manage-dependencies).
