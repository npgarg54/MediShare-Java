# Three-Member Team Allocation

The split is by module ownership. All members should understand the full workflow and review the database schema, package names and public service methods before merging changes.

## Member 1 - Foundation, Database and Access Control

**Phase 1 ownership**
- `Main.java`, `dao/DatabaseConnection.java`.
- User / facility models, role enums, `UserDAO.java`, `FacilityDAO.java`.
- `AuthService.java`, `FacilityService.java`, `DataSeeder.java`.

**Final-phase ownership**
- `database/schema.sql` and `database/migrations/V2__redistribution.sql` coordination.
- Review foreign keys, status constraints and indexes for the two new tables.
- Verify facility-level access rules: destination manager creates a request; source manager reviews and completes it.
- Integration support and database setup / migration validation.

## Member 2 - Medicine Inventory and Monitoring

**Phase 1 ownership**
- `Medicine.java`, `InventoryBatch.java`, `StockSummary.java`, `DashboardSummary.java`.
- `MedicineDAO.java`, `InventoryDAO.java`, `InventoryRepository.java`.
- `MedicineService.java`, `InventoryService.java`, `InventoryRules.java`, `AlertService.java`, `DashboardService.java`.

**Final-phase ownership**
- `TransferRules.java` review and surplus / expiry business-rule validation.
- Review eligible stock calculation, reorder-level preservation, source deduction and destination batch receipt.
- Confirm that inventory changes remain correct after a completed transfer.

## Member 3 - Redistribution Workflow, Console UI, Testing and Documentation

**Phase 1 ownership**
- Console menus, input helpers, table printer, exceptions and test harness.
- README, setup documentation, demo script and team contribution records.

**Final-phase ownership**
- Transfer models: `SurplusOffer`, `TransferRequest`, `StockMovement`, `TransferSummary`.
- `TransferDAO.java`, `TransferService.java`, `CsvReportService.java`.
- `TransferTablePrinter.java`, menu integration, CSV export and self-tests.
- Final-phase test cases, demo guide and final integration evidence.

## Shared integration rules

1. Keep the database column names and service method signatures aligned with the current source.
2. Use pull requests to merge member changes into the integration branch.
3. Do not commit `config/db.properties`, `target/`, compiled `.class` files or local database dumps.
4. Run the Java 17 compile and self-test after each merge.
5. Run the MySQL migration, transfer workflow and rollback checks before final evaluation.
6. Keep `main` stable; merge only after review and successful testing.

The allocation identifies primary ownership, not exclusive knowledge. Every member should be able to explain the source / destination, status and inventory transaction flow during viva.
