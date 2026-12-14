# MediShare Final Phase v1.0

**Medicine Inventory & Inter-Facility Redistribution Management System**  
Console application | Java 17+ | JDBC | MySQL 8+

## Project overview

MediShare is a console-based academic project that helps multiple healthcare facilities monitor medicine inventory and redistribute eligible surplus stock to facilities that need it. It extends the successfully evaluated Phase 1 application without changing the core technology stack or replacing the existing inventory features.

The implementation intentionally uses plain Java, JDBC, MySQL and simple console menus so the complete workflow can be demonstrated and explained during evaluation.

## Final-phase features

1. **Surplus availability:** eligible stock at other facilities is listed automatically. Surplus is calculated as `max(0, usable stock - reorder level)`. Expired batches are excluded from usable stock. Only source batches expiring more than 60 days from today are offered for transfer.
2. **Transfer requests:** a facility manager can request a quantity from one source facility, one medicine and one source batch. One request represents one batch only.
3. **Approval / rejection:** the source facility manager reviews incoming pending requests. Approval does not reserve or move stock; rejection closes the request.
4. **Transfer completion:** the source manager completes an approved request. The system rechecks source stock and reorder level, deducts the units, adds the same batch and expiry details to the receiving facility, writes both movement records and marks the request completed in one JDBC transaction.
5. **Transfer and movement history:** each facility manager can view requests and stock movements related to their facility. The System Admin can view all transfer requests.
6. **Reports:** facility managers can view/export facility-related transfers; the System Admin can view/export the system-wide summary and transfer report. CSV files are saved to `reports/transfer_report.csv`.

## Existing Phase 1 features retained

- Admin and facility-manager login with facility-scoped access.
- Facility and medicine catalogue search / management.
- Inventory batch listing, search, addition, adjustment and deletion (subject to transfer-history references).
- Expiry and low-stock alerts.
- Inventory dashboard.
- `:cancel` / `:back` and `:logout` navigation commands.
- Input normalization and validation.

## Requirements

- JDK 17 or later
- MySQL Server 8.0.16 or later
- Maven 3.8+
- Internet access on the first Maven build to download MySQL Connector/J and Maven plugins

The project uses MySQL Connector/J 9.7.0 through Maven. The driver is downloaded as a dependency and is not copied into the source ZIP.

## Database setup

### New database installation

1. Start MySQL Server.
2. Execute `database/schema.sql` in MySQL Workbench. It creates the `medishare` database, the four original Phase 1 tables and the two final-phase tables.
3. Copy `config/db.properties.example` to `config/db.properties`.
4. Edit `config/db.properties` with your local MySQL username and password.

### Upgrade an existing Phase 1 database

1. Start MySQL Server and keep your existing `medishare` database and records.
2. Execute `database/migrations/V2__redistribution.sql` once in MySQL Workbench.
3. Do not delete or recreate the Phase 1 tables.
4. Check `config/db.properties` and then build/run the project.

The migration creates only `transfer_requests` and `stock_movements`. It does not drop, truncate or replace existing Phase 1 data. The application does not silently run the migration for you; run it before starting this version.

## Run the application

From the project root:

```bash
mvn clean compile exec:java
```

On Windows, `run.bat` runs the Maven command. On macOS/Linux, use `./run.sh`.

## Demo login credentials

| Role | Username | Password | Facility |
|---|---|---|---|
| System Admin | `admin` | `admin123` | System-wide |
| Facility Manager | `manager_citycare` | `demo123` | City Care Clinic |
| Facility Manager | `manager_greenlife` | `demo123` | GreenLife Pharmacy |
| Facility Manager | `manager_sunrise` | `demo123` | Sunrise Community Hospital |

The seeder inserts fictional sample records only when the corresponding records do not already exist. Passwords are stored as salted PBKDF2 hashes, not plain text. Change demo credentials before any real deployment.

## Suggested live demonstration

The demo seeder creates the following Cetirizine scenario relative to the date the database is first seeded:

- City Care Clinic has 12 units.
- Sunrise Community Hospital has 60 units.
- Cetirizine's reorder level is 25, so Sunrise has 35 units of calculated surplus.
- The Sunrise batch expires more than 60 days after seeding, so it is initially transfer eligible.

Demonstrate the full workflow:

1. Log in as `manager_citycare` and view surplus at other facilities.
2. Create a request for 15 Cetirizine units from Sunrise Community Hospital.
3. Log out and log in as `manager_sunrise`.
4. View incoming requests and approve the request.
5. Complete the approved request.
6. Show Sunrise's reduced stock and City Care's received batch.
7. Show the transfer history and the `TRANSFER_OUT` / `TRANSFER_IN` movement rows.
8. Export the facility report or log in as `admin` and export the system-wide report.
9. Open `reports/transfer_report.csv` in Excel.

The seeder does not reset existing quantities. For a repeat demonstration, use a fresh academic database or manually restore the sample quantities after verifying that no transfer records need to be retained.

## Important business rules

- A facility manager may create requests only for their own destination facility.
- A source facility manager may review and complete requests for their own source facility only.
- A facility cannot request from itself.
- Only active facilities, active medicines and active facility managers participate in new requests / review / completion.
- A request quantity must be positive and cannot exceed the selected batch quantity or currently calculated facility surplus.
- Expired stock is excluded from usable stock. A transfer source batch must expire more than 60 days after the current date; day 60 is excluded.
- Pending and approved requests do not reserve inventory. The available quantity and reorder-level rule are checked again at completion. Multiple requests can therefore compete for the same surplus; a stale request remains open but cannot complete unless the stock checks pass.
- Completion preserves the original batch number and expiry date. If the receiving facility already has that medicine and batch number, its quantity is increased only when the expiry date matches.
- The supplying facility must retain at least the medicine's reorder level in non-expired stock after transfer.
- Source deduction, destination receipt, both movement rows and request completion use one transaction. A failure rolls back all of those changes.
- A batch referenced by any transfer request cannot be physically deleted; set its quantity to zero instead so the request history remains valid.
- Facility managers see only requests / movements involving their own facility. Admin reporting is system-wide.
- CSV export overwrites the previous `reports/transfer_report.csv` file.

## Database tables

- `facilities`
- `users`
- `medicines`
- `inventory_batches`
- `transfer_requests` (final phase)
- `stock_movements` (final phase)

No additional framework, service, patient or prescription tables are part of this scope.

## Build and self-test

The dependency-free checks do not require MySQL:

```bash
mvn clean test-compile
java -cp target/classes:target/test-classes com.medishare.AppSelfTest
```

On Windows Command Prompt use `;` as the classpath separator:

```bat
java -cp target\classes;target\test-classes com.medishare.AppSelfTest
```

The self-test covers password hashing, expiry boundaries, inventory validation, medicine input rules, navigation, surplus calculation, 60-day transfer eligibility, request quantity limits and preservation of reorder-level stock. It does not replace end-to-end JDBC checks on a configured MySQL Server.

Before evaluation, run the MySQL scenarios in `docs/TEST_CASES.md` and follow `docs/FINAL_PHASE_DEMO_SCRIPT.md`.

## Project architecture

`Main -> ConsoleMenu -> Menu -> Service -> DAO -> JDBC -> MySQL`

- UI classes collect inputs and print results.
- Service classes expose simple operations and business rules.
- DAO classes contain JDBC statements and database transactions.
- Model classes represent facilities, inventory, transfer requests and movements.
- `TransferDAO.completeTransfer()` performs the atomic stock transfer and audit writes.

See `docs/PROJECT_STRUCTURE.md` and `docs/TEAM_ALLOCATION.md` for details.

## Notes and limitations

- This is an academic prototype, not a clinical or pharmacy dispensing system.
- Real medicine redistribution requires verification of authorization, product integrity, storage conditions, batch/expiry compliance and applicable laws. Those real-world checks are not fully automated here.
- MySQL credentials belong in local `config/db.properties`; that file is ignored by Git and must not be committed.
- Maven must be available on the machine used to build / run the application.
