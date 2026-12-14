# Project Structure and Architecture

```text
MediShare-Final-Phase-v1.0/
├── src/main/java/com/medishare/
│   ├── Main.java
│   ├── dao/          # JDBC queries, repositories and transfer transactions
│   ├── enums/        # UserRole, FacilityType
│   ├── exception/    # Application and validation exceptions
│   ├── model/        # User, Facility, Medicine, InventoryBatch, transfer models
│   ├── service/      # Business rules, use-case orchestration and CSV export
│   ├── ui/           # Console menus, tables and safe input handling
│   └── util/         # Password, date and medicine input helpers
├── src/test/java/com/medishare/AppSelfTest.java
├── database/schema.sql
├── database/migrations/V2__redistribution.sql
├── config/db.properties.example
├── docs/
├── reports/          # Created automatically when CSV is exported
├── pom.xml
├── run.bat
└── run.sh
```

## Request flow

`Main -> ConsoleMenu -> Role Menu -> Service -> DAO -> JDBC -> MySQL`

- UI classes collect and display information only.
- Service classes expose application operations and small business rules.
- DAO classes contain SQL and map `ResultSet` rows into model objects.
- `TransferDAO.completeTransfer()` performs source deduction, destination receipt, two movement inserts and request completion in one transaction.
- Model classes represent application data.
- `CsvReportService` writes transfer data using the Java standard library.

## Main classes

| Class | Responsibility |
|---|---|
| `Main` | Startup, database connection and idempotent demo-data seeding |
| `AuthService` / `UserDAO` | Login and role resolution |
| `FacilityDAO` / `FacilityService` | Facility lookup and search |
| `MedicineDAO` / `MedicineService` | Medicine catalogue operations |
| `InventoryDAO` / `InventoryService` | Facility-scoped inventory operations |
| `AlertService` / `DashboardService` | Expiry, low-stock and dashboard information |
| `TransferDAO` | Surplus queries, transfer persistence, review and atomic completion |
| `TransferService` | Simple application methods for redistribution |
| `TransferRules` | Surplus, expiry and request quantity rules |
| `CsvReportService` | Facility-scoped or system-wide CSV file writing |
| `ConsoleMenu` | Login and role-based menu routing |
| `AdminMenu` | Catalogue administration and system-wide reports |
| `FacilityManagerMenu` | Inventory and redistribution operations for one facility |
| `TransferTablePrinter` | Console tables for transfer and movement data |

## Database changes

The four Phase 1 tables are retained. The final phase adds only:

- `transfer_requests`: one row per medicine / source batch request.
- `stock_movements`: two rows per completed transfer, one `TRANSFER_OUT` and one `TRANSFER_IN`.

Use `database/migrations/V2__redistribution.sql` to upgrade an existing Phase 1 database. Use `database/schema.sql` for a new installation.

## Important transaction sequence

1. Lock the approved request row.
2. Confirm that the signed-in user manages the source facility.
3. Lock and recheck the source inventory batch / medicine stock.
4. Confirm batch expiry, available quantity and remaining reorder-level stock.
5. Deduct from the source batch.
6. Add the same medicine, batch number and expiry to the destination.
7. Insert the outgoing and incoming movement rows.
8. Mark the request completed.
9. Commit. Any failure before commit rolls back all writes.

## Viva explanation

- **DAO:** handles SQL and database communication.
- **Service:** checks the business rules before/around DAO calls.
- **Model:** stores values returned from the database.
- **JDBC transaction:** groups several related database updates so they either all succeed or all roll back.
- **CSV:** a plain text file containing comma-separated report fields, created with Java's built-in file APIs.
