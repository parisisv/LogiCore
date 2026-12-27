# LogiCore

LogiCore is an academic warehouse and logistics information system developed for the winter-semester capstone of the MSc in Enterprise Software Development at the University of Macedonia.

**Current milestone — I3 R2 receiving.** The team has confirmed the R2 manual demonstration following I1 registration, F3 sample-order review, F4 preparation, F5 audited setup, F6 shared desktop lookup and R1 reference data. The [R2 review checks](#r2-review-checks) cover the subsequent safeguards. F2's standalone live lookup remains unverified.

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
| Current storage | Orders use in-memory Java objects. F2 reads MySQL clients. F5 and R1 use MySQL for accounts, reference data and audit. R2 adds persisted expectations and receipts. R3 owns persisted order registration. |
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

F6 adds shared desktop access through `app.DesktopMain` --shared. Employees sign in with active individual MySQL accounts. Office employees can look up a client by database ID and see its name and pricing tier. Other roles see that the lookup is restricted to Office. Sign-in and lookup run off Swing's event dispatch thread. The lookup service rechecks the active Office role on the same connection used for the read. The shared window does not load the F3 sample order. The live Swing sign-in, lookup, empty result and role denial were manually demonstrated.

F4 adds console action `5` for an active Warehouse employee to start an unheld `REGISTERED` order. The service rechecks every line against the owning client's available balance before changing status. A successful start derives commitments from all in-preparation lines and adds one in-memory audit entry. A repeat or any short line leaves the order and audit log unchanged. The demo showed four of Alpha's eight cartons committed, leaving four available. A separately stocked Beta order reserved from Beta's balance. This is a sequential, in-memory rehearsal, not shared or concurrent reservation.

Stock is calculated separately for each client and SKU using seeded inbound movements. A shortage does not prevent registration of the full request. Registration reserves zero cartons and does not reduce on-hand stock.

The order console (`app.Main`) uses predefined employees, clients, recipients, addresses, SKUs and stock. Its in-memory records disappear when the application exits, and generated order IDs restart with a fresh process.

F5 uses a separate console entry point, `app.F5DemoMain`. A local operator can provision the first Admin and its audit event together in an empty employee table. Active employees can sign in. An Admin can provision demo Office, Warehouse and Manager accounts, and an Office employee can create a demo client. Each setup write shares a transaction with its audit entry. The first-Admin event uses the newly generated Admin ID as actor and target.

I3 R1 adds [linked reference data](#demonstrate-r1-reference-data) to this console. Its live disposable-MySQL walkthrough was confirmed on 27 December 2026. Office chooses a client and sees linked partners, address choices, the catalogue with owner-specific balances, and fleet records.

I3 R2 uses those links and inventory keys in [receiving](#demonstrate-r2-receiving). Office records expected cartons. Warehouse confirms the full delivery and each receipt line contributes one inbound movement to the owning client's stock. See [E05 and E06](docs/decisions.md#evidence--demonstrations-and-remaining-gaps) for demonstration evidence and outstanding checks.

The F1 trace does not yet subtract in-preparation commitments from on-hand stock, compare database-style references, use MySQL-generated keys, authenticate accounts or write shared audit records.

## Compile and run

### Prerequisites

- A JDK 17 installation with `java` and `javac` available on `PATH`.
- For editor-based execution, VS Code with the Extension Pack for Java.
- MySQL Connector/J in `lib/` for the F2 client lookup, F5 setup demo and F6 shared desktop.
- A provisioned disposable MySQL `logicore` schema and local connection settings for F2, F5, F6 and R1. Provision the schema separately.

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

### Demonstrate F5 sign-in and audited setup

Use MySQL Workbench to prepare a disposable schema and its setup login, then use an interactive PowerShell terminal to run the F5 demo. Keep these three accounts distinct.

| Account | Where it is used |
|---|---|
| Local MySQL administrator, often `root` | Workbench schema setup, MySQL logins and result inspection |
| `logicore_f5` | Java's local JDBC connection settings |
| `f5-admin` | LogiCore employee account created during bootstrap |

#### Connect to MySQL Workbench

1. Open MySQL Workbench. A MySQL Server must be running as well as Workbench. Use MySQL 8.0.22 or later for the grants below.
2. On the Workbench home screen, choose **+** beside **MySQL Connections**. If you already have a local administrator connection, open it.
3. For a new connection, enter a name such as `Local MySQL Admin`, choose **Standard (TCP/IP)**, use hostname `localhost`, port `3306` or your configured port, and your MySQL administrator username. Leave **Default Schema** empty.
4. Choose **Test Connection**, enter the administrator password from MySQL setup, then save and open the connection.
5. In a query tab, run:

```sql
SELECT VERSION() AS mysql_version, @@port AS mysql_port, CURRENT_USER() AS connected_as;
SHOW DATABASES LIKE 'logicore';
```

Confirm the server version and port. A fresh setup should return no row for `logicore`. If it already exists and contains data you need, use a separate schema name as described below. [Workbench connection setup](https://dev.mysql.com/doc/workbench/en/wb-manage-server-connections.html)

#### Create the disposable schema

1. In Workbench, choose **File → Open SQL Script** and open `database/LogiCore_Schema.sql` from this repository.
2. The script creates and uses the `logicore` schema. If that schema already exists, first check that `SHOW DATABASES LIKE 'logicore_f5_demo';` returns no rows. In the Workbench editor only, change the name in the first `CREATE DATABASE` and `USE` statements to `logicore_f5_demo`. Do not save this alternate name into the repository file. Use `logicore_f5_demo` in the later GRANT and JDBC URL examples.
3. Select from the first line through the line above `-- Optional Epic I`. Click the toolbar action that executes the selected portion. This provisions the core F5 tables and leaves optional Epic I out.
4. Check **Action Output** for errors. Then run the following in a new query tab, replacing the schema name if you used the alternate one:

```sql
SHOW TABLES FROM logicore;
SELECT COUNT(*) AS employee_count FROM logicore.employee_account;
SELECT COUNT(*) AS audit_count FROM logicore.audit_log;
```

Confirm that `employee_account`, `audit_log`, and `client` exist, and that both counts are zero. Bootstrap requires an empty employee table. [Workbench SQL toolbar](https://dev.mysql.com/doc/workbench/en/wb-sql-editor-toolbar.html)

#### Create the MySQL setup login

Run this by itself in the administrator connection:

```sql
CREATE USER 'logicore_f5'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
```

Workbench returns the generated password. Save it locally in a password manager or notepad or piece of paper. It is the MySQL password for `logicore_f5`, not the password you will later choose for the LogiCore Admin.

Run the grants next, changing `logicore` to `logicore_f5_demo` if you chose that schema:

```sql
GRANT SELECT, INSERT ON logicore.employee_account TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.client TO 'logicore_f5'@'localhost';
GRANT INSERT ON logicore.audit_log TO 'logicore_f5'@'localhost';
SHOW GRANTS FOR 'logicore_f5'@'localhost';
```

Confirm the three table grants appear. Use the administrator connection for result inspection because the application login has insert permission for audit events, not read permission. If the MySQL login already exists, inspect its grants before reuse. Choose a new local login name if you do not know its password. [MySQL account creation](https://dev.mysql.com/doc/refman/8.0/en/create-user.html) · [SHOW GRANTS](https://dev.mysql.com/doc/refman/8.0/en/show-grants.html)

#### Connect Java and bootstrap the first Admin

In VS Code, open a PowerShell terminal at the repository root. Compile the Java sources and set the JDBC environment values in that same terminal. Replace the schema in the URL with `logicore_f5_demo` if you created the alternate schema. When `Get-Credential` opens, enter the generated MySQL password for `logicore_f5` and confirm. Do not enter the future LogiCore employee password in this Windows prompt.

```powershell
$sources = (Get-ChildItem src -Recurse -Filter *.java).FullName
javac --release 17 -d out/f5 $sources
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }
$env:LOGICORE_DB_URL = 'jdbc:mysql://localhost:3306/logicore'
$env:LOGICORE_DB_USER = 'logicore_f5'
$f5Credential = Get-Credential -UserName $env:LOGICORE_DB_USER -Message 'Enter the local MySQL password'
$env:LOGICORE_DB_PASSWORD = $f5Credential.GetNetworkCredential().Password
Remove-Variable f5Credential
```

These settings are inherited by Java processes started from this terminal. Keep the terminal open while completing the walkthrough. To check the non-secret settings, run `$env:LOGICORE_DB_USER` and `$env:LOGICORE_DB_URL`. Do not print `$env:LOGICORE_DB_PASSWORD`.

Run the bootstrap command:

```powershell
java -cp "out/f5;lib/*" app.F5DemoMain bootstrap
```

At the prompts, enter `f5-admin` as the username, `Demo Admin` as the employee name, and choose a LogiCore employee password. The password prompt does not echo the password. A successful command prints the generated employee ID. Bootstrap works only while `employee_account` is empty. The Admin row and its `BOOTSTRAP_ADMIN` audit entry are saved together.

#### Verify the initial setup

In the MySQL Workbench administrator connection, run the queries below, replacing `logicore` with `logicore_f5_demo` if applicable. Confirm one Admin account exists and that the `BOOTSTRAP_ADMIN` event has the same employee ID as actor and target. The schema and table counts should show the initial Admin and its audit event.

```sql
SELECT employee_id, username, role_code, is_active
FROM logicore.employee_account;
SELECT audit_id, actor_id, action_code, entity_type, entity_key, target_employee_id, occurred_at, details
FROM logicore.audit_log ORDER BY audit_id;
```

After this check, continue with the sign-in and demo-account steps below. Java prompts for employee passwords privately. Use the LogiCore employee password for `f5-admin` when the application asks you to sign in.

1. **Bootstrap and sign in.** Run `java -cp "out/f5;lib/*" app.F5DemoMain bootstrap`. Enter username `f5-admin`, name `Demo Admin`, and a local employee password. Verify the console prints a generated ID. As the database operator, confirm one Admin row and one `BOOTSTRAP_ADMIN` event with that ID as actor and target. Run `java -cp "out/f5;lib/*" app.F5DemoMain add-demo-account` twice, signing in as `f5-admin` each time. Create `f5-office` / `Demo Office` / `OFFICE` and `f5-warehouse` / `Demo Warehouse` / `WAREHOUSE`, each with a local employee password. Run `java -cp "out/f5;lib/*" app.F5DemoMain sign-in` and confirm sign-in as `f5-office` displays `OFFICE`. Repeat with an incorrect password and expect `Sign-in denied.`
2. **Allow and deny the same write.** Run `java -cp "out/f5;lib/*" app.F5DemoMain add-demo-client`. Sign in as `f5-office` and enter `F5 Allowed Client`. Verify a generated client ID and one `CREATE_DEMO_CLIENT` event with the Office employee ID and that client ID in `entity_key`. Repeat as `f5-warehouse` with `F5 Denied Client`. Expect the Office requirement message, no denied client row, and an unchanged audit count.
3. **Force an audit failure.** This uses a second MySQL login for Java. Workbench stays connected as your administrator so you can inspect the database.
   1. In Workbench, create the restricted login once. Run this statement by itself:

      ```sql
      CREATE USER 'logicore_f5_rollback'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
      ```

      Save the generated password in your password manager. It is the MySQL password for `logicore_f5_rollback`.
   2. Grant it permission to read employee accounts and insert client rows. Do not grant it `INSERT` on `audit_log`. Change `logicore` to `logicore_f5_demo` if you chose the alternate schema.

      ```sql
      GRANT SELECT ON logicore.employee_account TO 'logicore_f5_rollback'@'localhost';
      GRANT SELECT, INSERT ON logicore.client TO 'logicore_f5_rollback'@'localhost';
      SHOW GRANTS FOR 'logicore_f5_rollback'@'localhost';
      ```

      Confirm the results show no `audit_log` grant.
   3. In the Workbench administrator connection, record the current audit count and check that the rollback test name is unused:

      ```sql
      SELECT COUNT(*) AS audit_count_before FROM logicore.audit_log;
      SELECT client_id, client_name FROM logicore.client
      WHERE client_name = 'F5 Rolled Back Client';
      ```

      The client query should return zero rows. Write down the audit count.
   4. In the same VS Code PowerShell terminal used for the earlier F5 demo, switch Java to the restricted MySQL account. Paste and run:

      ```powershell
      $env:LOGICORE_DB_USER = 'logicore_f5_rollback'
      $f5RollbackCredential = Get-Credential `
          -UserName $env:LOGICORE_DB_USER `
          -Message 'Enter the rollback MySQL login password'
      $env:LOGICORE_DB_PASSWORD = $f5RollbackCredential.GetNetworkCredential().Password
      Remove-Variable f5RollbackCredential
      ```

      In the Windows credential prompt, enter the generated MySQL password for `logicore_f5_rollback`, then click **OK**. These environment values affect Java commands started from this PowerShell terminal. They do not change the Workbench administrator connection.
   5. From that PowerShell terminal, run:

      ```powershell
      java -cp "out/f5;lib/*" app.F5DemoMain add-demo-client
      ```

      Enter `f5-office` as the employee username and the LogiCore employee password you set for `f5-office`. At the client name prompt, enter `F5 Rolled Back Client`. The app should sign in, insert the client within a transaction, then fail when it tries to insert the audit row. It should report `Audit write failed. The business change was rolled back.`
   6. Return to the Workbench administrator connection and run the two verification queries again. The client query should still return zero rows and the audit count should equal the number you wrote down. This demonstrates that the failed audit insert rolled back the client insert too.

   To switch Java back to the setup MySQL login later, run the following in PowerShell, enter the saved `logicore_f5` MySQL password in the Windows credential prompt, then click **OK**:

   ```powershell
   $env:LOGICORE_DB_USER = 'logicore_f5'
   $f5SetupCredential = Get-Credential `
       -UserName $env:LOGICORE_DB_USER `
       -Message 'Enter the MySQL setup login password'
   $env:LOGICORE_DB_PASSWORD = $f5SetupCredential.GetNetworkCredential().Password
   Remove-Variable f5SetupCredential
   ```

   Verify the username setting, without displaying the password, by running `$env:LOGICORE_DB_USER`. It should print `logicore_f5`. The next Java command uses the setup login. It still prompts separately for a LogiCore employee username and password.

The F5 walkthrough was manually demonstrated. Bootstrap and account provisioning produced their expected rows and audit events. Office sign-in succeeded, a wrong password was rejected, Office client creation succeeded with an attributed audit event, and the same write was denied for Warehouse without changing rows. With the restricted rollback login, the app reported the audit-write failure and rolled back the client row. The operator verified audit timestamps and details, confirmed failed business insertion left the audit count unchanged, and confirmed audit rows cannot be updated or deleted. Inactive-account sign-in, permission changes during an existing session, non-Admin account creation, and no-change retries remain unverified and are deferred due to time capacity. Repeating the optional manual checks is also deferred.

Use these queries from the operator connection to inspect outcomes before and after each write. The account query deliberately selects only the fields needed for the demo.

```sql
SELECT employee_id, username, role_code, is_active FROM logicore.employee_account;
SELECT client_id, client_name FROM logicore.client
WHERE client_name IN ('F5 Allowed Client', 'F5 Denied Client', 'F5 Rolled Back Client');
SELECT audit_id, actor_id, action_code, entity_type, entity_key, target_employee_id
FROM logicore.audit_log ORDER BY audit_id;
```

### Demonstrate R1 reference data

Use the disposable F5 schema with its core views, Connector/J in `lib/`, and the F5 Admin, Office and Warehouse accounts. For a fresh setup, follow [F5](#demonstrate-f5-sign-in-and-audited-setup) through bootstrap and account provisioning. Use the regular setup login. Replace `logicore` with your disposable schema name throughout. These steps assume unused demo names and codes and no concurrent demo writes.

In the Workbench administrator connection, add these permissions to the existing F5 grants. The key operation uses a no-change update on a duplicate pair.

```sql
GRANT SELECT, INSERT ON logicore.supplier TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.recipient TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.client_supplier TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.client_recipient TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.recipient_address TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.warehouse_zone TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.sku TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.vehicle TO 'logicore_f5'@'localhost';
GRANT SELECT ON logicore.v_sku_rate TO 'logicore_f5'@'localhost';
GRANT SELECT ON logicore.v_inventory_balance TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT, UPDATE (sku_id) ON logicore.inventory_key TO 'logicore_f5'@'localhost';
```

In the interactive PowerShell terminal with the [F5 JDBC settings](#connect-java-and-bootstrap-the-first-admin), compile from the project root.

```powershell
$sources = (Get-ChildItem src -Recurse -Filter *.java).FullName
javac --release 17 -d out/r1 $sources
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }
java -cp "out/r1;lib/*" app.F5DemoMain add-demo-account
```

Sign in as `f5-admin`, then enter `r1-manager`, `Demo Manager`, `MANAGER` and a private employee password. Expect one generated ID and one `CREATE_DEMO_ACCOUNT` event with the Admin actor and that target ID. Reuse an existing Manager if already provisioned.

#### 1. Check permissions, setup and retries

Run each command separately. Each opens a fresh employee sign-in prompt.

```powershell
java -cp "out/r1;lib/*" app.F5DemoMain seed-partners
java -cp "out/r1;lib/*" app.F5DemoMain seed-catalogue
```

- First try `seed-partners` as `f5-warehouse` and `seed-catalogue` as `f5-office`. Expect an Office or Manager requirement respectively and no changes.
- Before creating Alpha, optionally repeat `seed-partners` as `f5-office` using the restricted `logicore_f5_rollback` MySQL login from the F5 audit-failure walkthrough. It can insert Alpha but cannot write the first audit event. Expect `Audit write failed. The business change was rolled back.` Verify Alpha is absent and the audit count is unchanged. Restore the regular F5 JDBC settings before continuing.
- Run `seed-partners` as `f5-office`. Record Alpha and Beta's generated client IDs. Both start as STANDARD. Expect 14 audit rows for two clients, two suppliers, two recipients, five links and three addresses.
- Run `seed-catalogue` as `r1-manager`. Record the generated zone, SKU and vehicle IDs. Expect three audit rows, including the STANDARD rate in the SKU creation event.
- Repeat each successful command with the same role. Expect a name or code collision and no extra data or audit rows. Each command commits independently. A collision or failed audit write rolls back that command's entire transaction.

Use the operator connection to compare these results before and after the commands.

```sql
SELECT COUNT(*) AS events FROM logicore.audit_log;
SELECT audit_id, actor_id, action_code, entity_type, entity_key, target_employee_id, details
FROM logicore.audit_log ORDER BY audit_id DESC LIMIT 18;
SELECT client_id, client_name, pricing_tier FROM logicore.client ORDER BY client_id;
SELECT sku_id, sku_code, standard_rate_eur, premium_rate_eur FROM logicore.v_sku_rate;
```

#### 2. Compare the two clients

```powershell
java -cp "out/r1;lib/*" app.F5DemoMain show-references
```

Sign in as `f5-office` and enter Alpha's numeric ID from the printed list. Repeat for Beta. Alpha sees North Supply, Central Retail and North Distribution. Beta sees South Supply and Central Retail. Both see the same Central Retail ID and its East and West branch addresses. Only Alpha sees the North dock.

Verify both owners see KB-01, Keyboard Black, 10 keyboards per carton, home zone Z01 Electronics, STANDARD EUR 5.55 and PREMIUM EUR 5.00. With no receipts or commitments the three balances are zero for each owner. T01 is a truck with 20 positions and a 1,000 kg payload.

#### 3. Check inventory key creation and rollback

Run the following operator queries before and after the console check.

```sql
SELECT client_id, sku_id FROM logicore.inventory_key;
SELECT client_id, sku_id, on_hand_cartons, committed_cartons, available_cartons
FROM logicore.v_inventory_balance ORDER BY client_id, sku_id;
```

```powershell
java -cp "out/r1;lib/*" app.F5DemoMain check-key
```

Sign in as `f5-office`, then enter Alpha's numeric client ID and the numeric SKU ID for KB-01. The command calls `ensureInventoryKey` twice on one connection, checks that the unique pair exists and rolls back. Expect one key during the check and identical rows, balances and audit counts before and after. The production handoff is for R2/R3 to call this helper inside their own transactions, before inserting expectation or request lines. They own the commit and the business audit.

### Demonstrate R2 receiving

Start with the [R1 disposable schema and reference data](#demonstrate-r1-reference-data), its JDBC settings and its Office and Warehouse accounts. In Workbench, use the operator connection and substitute your disposable schema name for `logicore`. Add these table grants to the regular R1 setup login. The service uses locking reads on the expectation and the existing inventory key.

```sql
GRANT SELECT, INSERT, UPDATE (delivery_id) ON logicore.expected_delivery TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.expected_delivery_line TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.inbound_receipt TO 'logicore_f5'@'localhost';
GRANT SELECT, INSERT ON logicore.receipt_line TO 'logicore_f5'@'localhost';
```

In the configured PowerShell terminal at the project root, compile and set the runtime classpath. Each command below prompts privately for the LogiCore employee login.

```powershell
$sources = (Get-ChildItem src -Recurse -Filter *.java).FullName
javac --release 17 -d out/r2 $sources
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }
$r2Classpath = 'out/r2;lib/*'
```

**1. Expect eight, then receive eight.** Start with the R1 fixture before any receipts. In Workbench, select the disposable schema and run the inspection queries below before and after each action. Verify the Alpha/KB-01 key is initially absent and both Alpha and Beta have zero balances.

```sql
SELECT client_id, sku_id FROM inventory_key;
SELECT client_id, sku_id, on_hand_cartons, committed_cartons, available_cartons
FROM v_inventory_balance ORDER BY client_id, sku_id;
SELECT delivery_id, client_id, supplier_id, authorization_note, registered_by FROM expected_delivery;
SELECT delivery_id, sku_id, expected_cartons FROM expected_delivery_line;
SELECT delivery_id, supplier_id, supplier_delivery_ref, received_at, received_by FROM inbound_receipt;
SELECT receipt_id, client_id, sku_id, cartons, occurred_at, actor_id
FROM v_stock_movement WHERE movement_direction = 'IN' ORDER BY receipt_id, sku_id;
SELECT actor_id, action_code, entity_key, details FROM audit_log
WHERE action_code IN ('REGISTER_EXPECTATION', 'CONFIRM_RECEIPT') ORDER BY audit_id;
```

1. Run `java -cp $r2Classpath app.R2DemoMain expect` as `f5-office`. Choose Alpha's printed numeric ID, North Supply's numeric ID, and enter `Alpha authorized eight keyboards`. Enter KB-01's numeric SKU ID, then `8`, then press Enter at the next SKU prompt. Save the generated delivery ID. Expect the new inventory key, one expectation with one line, one Office audit event and zero stock movement.
2. Run `java -cp $r2Classpath app.R2DemoMain pending` as `f5-warehouse`. Find that ID. Run `java -cp $r2Classpath app.R2DemoMain confirm` as the same employee, enter the ID, inspect the owner, supplier, expected eight and zone Z01. Enter supplier reference `R2-N-001`, the KB-01 ID, `8`, then a blank SKU. Expect one receipt, one eight-carton IN movement, and one Warehouse audit event. Alpha should have 8 on hand, 0 committed and 8 available. Beta stays at zero.
3. Run `pending` again, then `java -cp $r2Classpath app.R2DemoMain show` as Warehouse with the delivery ID. It has left the pending list. Its detail shows the supplier reference and expected/accepted counts of 8/8. Office can also rerun the R1 `show-references` command for each owner.

**2. Verify rejection and audit rollback.** Record the inspection results first. Try `expect` as Warehouse or try Office with Alpha and South Supply's ID (available by selecting Beta in the R1 lookup). Neither attempt should create an expectation. As Office, repeat the valid eight-carton expectation to get a new pending ID. Try `confirm` as Office. As Warehouse, try a blank SKU list, seven cartons, and the same SKU twice. Then try the correct eight with the already posted reference `R2-N-001`. After each rejection, expect the new delivery to stay pending with no additional receipt, movement or successful confirmation audit.

To exercise an audit failure on that same pending delivery, use the existing F5 restricted rollback login. The following grants let it reach the receipt write. Its audit permissions must still exclude INSERT. Apply them only to the disposable schema using the operator account.

```sql
GRANT SELECT, UPDATE (delivery_id) ON logicore.expected_delivery TO 'logicore_f5_rollback'@'localhost';
GRANT SELECT ON logicore.expected_delivery_line TO 'logicore_f5_rollback'@'localhost';
GRANT SELECT, INSERT ON logicore.inbound_receipt TO 'logicore_f5_rollback'@'localhost';
GRANT SELECT, INSERT ON logicore.receipt_line TO 'logicore_f5_rollback'@'localhost';
GRANT SELECT, UPDATE (sku_id) ON logicore.inventory_key TO 'logicore_f5_rollback'@'localhost';
GRANT SELECT ON logicore.supplier TO 'logicore_f5_rollback'@'localhost';
GRANT SELECT ON logicore.sku TO 'logicore_f5_rollback'@'localhost';
GRANT SELECT ON logicore.warehouse_zone TO 'logicore_f5_rollback'@'localhost';
```

Switch the terminal's JDBC credentials using the F5 rollback walkthrough above. Run `confirm` as Warehouse with the pending ID, a fresh `R2-AUDIT-FAIL` reference and the full eight. Expect a database failure. Verify the pending delivery, balances and audit rows against the values before the attempt. Restore the regular F5 JDBC login.

**3. Recheck a stale selection.** Open two configured interactive terminals with the same classpath. In both, run `java -cp $r2Classpath app.R2DemoMain confirm` as Warehouse for the same pending ID. In one use `R2-RACE-A`, in the other `R2-RACE-B`. Enter the KB-01 ID and eight cartons in each. Wait at the final SKU prompt in both terminals, then submit the blank lines as close together as possible. Expect one success, one rejection, one additional receipt, one additional IN line and one additional confirmation audit. Reopen either command and retry the same delivery. Alpha should still have 16 cartons and Beta zero. Actual lock contention requires overlapping transactions.

#### R2 review checks

Recompile using the R2 commands above. Both checks can use the existing disposable data after the walkthrough.

1. **Unknown SKU.** In Workbench, run `SELECT MAX(sku_id) + 1 AS unused_id FROM sku;` on the R1 fixture. Record the inspection results above. Run `java -cp $r2Classpath app.R2DemoMain expect` as Office. Choose Alpha and North Supply, enter an authorization note, then enter the KB-01 ID with quantity 1 and the unused ID with quantity 1. Submit a blank SKU. Expect `Unknown SKU ID <unused_id>.` and identical expectation, key, stock and audit results before and after.
2. **Transaction guard.** From the same configured PowerShell terminal run `jshell --class-path $r2Classpath`. Enter the following block with an existing delivery ID in place of `1`. The repository must reject the lock before issuing SQL. Expect `Receiving locks and writes require the caller's transaction.`

```java
try (java.sql.Connection connection = data.ConnectionFactory.open()) {
    connection.setAutoCommit(true);
    new data.ReceivingRepository().lockDelivery(connection, java.math.BigInteger.valueOf(1));
} catch (java.sql.SQLException failure) {
    System.out.println(failure.getMessage());
}
/exit
```

### Try the registration workflow

The order console offers five actions:

| Action | Result |
| --- | --- |
| `1` register | Run the existing registration workflow |
| `2` lookup | Find a registered order by I1 display ID and trace request, owner, SKU and status |
| `3` worklist | Display Registered/In Preparation in-memory work using the Warehouse employee view |
| `4` MySQL client lookup | Read a client by its generated database ID, or report that no matching client exists |
| `5` start preparation | Start an eligible order as the Warehouse demo employee and show its stock balances |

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
| `src/app/DesktopMain.java` | F3 in-memory sample and F6 shared Swing launches |
| `src/app/gui/` | F3 sample order and F6 shared sign-in and client lookup |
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
