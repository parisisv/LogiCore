# LogiCore

LogiCore is an academic warehouse and logistics information system developed for the winter-semester capstone of the MSc in Enterprise Software Development at the University of Macedonia.

**Current milestone — Increment 1 is demonstrated; the F1 order trace slice is in review.** The current application is a Java console demonstration with data held in memory. The target system is a Java desktop application backed by a shared MySQL database.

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
| Current interface | Console input through `Scanner` |
| Planned desktop interface | Swing and AWT (`javax.swing`, `java.awt`) |
| Current storage | In-memory Java objects and collections |
| Planned database access | MySQL through JDBC and `PreparedStatement` |
| Database modelling | MySQL Workbench, ER diagram and SQL DDL |
| Version control | Git and GitHub |
| Build | Plain Java project compiled with `javac`; no Maven or Gradle required |

Increment 1 uses the Java standard library and requires no database connection or external JAR files. The current F1 trace work also remains in-memory and does not establish shared persistence or preparation reservations.

## Current implementation

Increment 1 implements the order registration workflow from US-01 and establishes its initial audit support. The F1 trace slice adds an in-memory order lookup and a Registered/In Preparation console worklist.

1. An active Office employee registers a request for a client.
2. The employee selects an authorized recipient, one of that recipient's addresses and an order date, then enters SKU lines with positive whole-carton quantities.
3. The application validates the inputs and prevents duplicate client references within the same client. Different clients may use the same reference.
4. It preserves the original request and delivery address text, creates an operational order in `REGISTERED` status and displays stock availability and shortage for each line.
5. It records two audit entries for a successful registration, covering creation of the request and operational order. Rejected registrations create neither record.

The F1 trace can also find a registered order by its I1 display ID and print its request reference, owner, recipient, saved address, SKU, zone and status. Its worklist screen read check is limited to active Warehouse or Manager employees. This is a trace/review slice, not MySQL persistence or a preparation start.

Stock is calculated separately for each client and SKU using seeded inbound movements. A shortage does not prevent registration of the full request. Registration reserves zero cartons and does not reduce on-hand stock.

The console uses predefined employees, clients, recipients, addresses, SKUs and stock. It does not provide login or master-data maintenance. All records disappear when the application exits, and generated order IDs restart with a fresh process.

Preparation, reservations, linked backorders, operational inbound receiving, shipments, billing, reporting, GUI and database persistence remain future work. The existing employee role check and registration audit records do not constitute complete application-wide authorization or auditing.

The F1 trace does not yet subtract in-preparation commitments from on-hand stock, compare database-style references, use MySQL-generated keys, authenticate accounts or write shared audit records.

## Compile and run

### Prerequisites

- A JDK 17 installation with `java` and `javac` available on `PATH`.
- For editor-based execution, VS Code with the Extension Pack for Java.

Open the project root containing `src` and this README.

### Run in VS Code

Open `src/app/Main.java` and select **Run** above `main`. Enter responses in the integrated terminal. The entry point is `app.Main`.

### Compile and run in Windows PowerShell

Run the following from the project root.

```powershell
$sources = (Get-ChildItem -Path src -Recurse -Filter *.java).FullName
javac -d out $sources
if ($LASTEXITCODE -eq 0) {
    java -cp out app.Main
}
```

These commands compile all Java sources into `out` and launch the console only if compilation succeeds. VS Code's Java project configuration uses `bin` for its own compiled output. Both folders contain generated files and should remain outside version control.

### Try the registration workflow

The console now offers three actions:

| Action | Result |
| --- | --- |
| `1` register | Run the existing registration workflow |
| `2` lookup | Find a registered order by I1 display ID and trace request, owner, SKU and status |
| `3` worklist | Display Registered/In Preparation in-memory work using the Warehouse employee view |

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

Press Enter at the next empty **Client reference** prompt to exit. See the Increment 1 guide for the full demonstration, including duplicate references, shortages, unrelated addresses and stock isolation between clients.

## Source layout

| Location | Responsibility |
| --- | --- |
| `src/app/Main.java` | Demo data, console input, service calls and output |
| `src/domain/` | Domain classes, registration validation, inventory calculations and audit records |
| `lib/` | External JAR dependencies, if introduced in a later increment |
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