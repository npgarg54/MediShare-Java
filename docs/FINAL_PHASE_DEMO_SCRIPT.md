# Final Phase Live Demonstration Script

## Preparation

1. Start MySQL Server.
2. If this is the existing Phase 1 database, apply `database/migrations/V2__redistribution.sql` once. For a new database, execute `database/schema.sql` instead.
3. Confirm `config/db.properties` points to the `medishare` database.
4. Run `mvn clean compile exec:java`.
5. Confirm that sample demo records exist before starting the presentation.

## Demonstration workflow

### 1. Show stock shortage at City Care

- Log in: `manager_citycare` / `demo123`.
- Open the inventory dashboard or inventory list.
- Show Cetirizine with 12 units against the catalogue reorder level of 25.
- Choose **View available surplus at other facilities**.
- Show Sunrise Community Hospital's Cetirizine batch and 35 units of calculated surplus.

### 2. Create an outgoing request from City Care

- Choose **Create transfer request**.
- Select Sunrise's Cetirizine batch.
- Request 15 units.
- Show the generated request ID and PENDING status in outgoing requests.
- Emphasize that quantities have not changed at this point.

### 3. Review the request at Sunrise

- Log out and log in: `manager_sunrise` / `demo123`.
- Open incoming requests.
- Select the City Care request and approve it.
- Show that status is APPROVED and stock still has not moved.

### 4. Complete the approved transfer

- Choose **Complete approved transfer**.
- Select the request and confirm completion.
- Explain that the DAO performs a single database transaction with row locks and rechecks current stock / reorder level.

### 5. Verify the result

- On Sunrise, show Cetirizine reduced from 60 to 45.
- Log in as City Care and show Cetirizine increased from 12 to 27.
- Show transfer history and stock movement history.
- Explain that two movement rows are recorded: TRANSFER_OUT and TRANSFER_IN.

### 6. Demonstrate reporting

- Export a facility report as a manager, or log in as `admin` / `admin123` and export the system-wide report.
- Open `reports/transfer_report.csv` in Excel.
- Show request status, source / destination, medicine, batch, quantity and timestamps.

## Viva explanation in simple terms

- **Surplus:** total non-expired stock minus the reorder level, with a minimum of zero.
- **Transfer request:** one medicine and one source batch per request.
- **Approval:** confirms the source manager accepts the request; it does not move or reserve stock.
- **Completion:** checks stock again, transfers the same batch and expiry information, records both movements and changes request status.
- **Transaction:** if any database step fails, the system rolls all related changes back so the source and destination cannot get out of sync.
- **CSV:** a plain text report that opens in spreadsheet software.

## Repeat demonstration note

The sample seeder does not reset existing inventory. To repeat the scenario, use a fresh demo database or manually restore the sample quantities after checking whether you need to preserve the earlier transfer history.
