# MediShare Final Phase Test Cases

Use fictional demo data only. First run `mvn clean test-compile`, then `java -cp target/classes:target/test-classes com.medishare.AppSelfTest` (use `;` instead of `:` in the Windows Command Prompt classpath).

## Automated checks

The dependency-free `AppSelfTest` currently contains 40 checks covering password hashing, inventory / expiry rules, input validation, navigation commands, surplus calculation, requestable quantity, the 60-day expiry cutoff, request quantity validation and reorder-level preservation. These checks do not connect to MySQL.

## MySQL integration and manual demonstration cases

Run these cases against a configured MySQL 8 database after applying the schema or migration.

| ID | Area | Test | Expected result |
|---|---|---|---|
| DB-01 | Migration | Upgrade an existing Phase 1 database with V2 migration | Existing four tables and their rows remain unchanged; two final-phase tables are created |
| DB-02 | Migration | Run V2 migration again | No duplicate-table failure; existing transfer data remains |
| TR-01 | Surplus | Source usable stock 60, reorder level 25 | Calculated surplus is 35 |
| TR-02 | Surplus | Source usable stock is below reorder level | No surplus offer appears |
| TR-03 | Surplus | Source stock contains expired units | Expired units are excluded from the usable-stock calculation |
| TR-04 | Expiry | Eligible batch expires today + 60 days | Batch is excluded from transfer offers |
| TR-05 | Expiry | Eligible batch expires today + 61 days | Batch can appear in transfer offers when the facility has surplus |
| TR-06 | Access | A facility manager views available surplus | Their own facility is not shown as a source |
| TR-07 | Request | Manager requests from their own facility | Request is rejected |
| TR-08 | Request | Manager enters zero or negative quantity | Input / service validation rejects it |
| TR-09 | Request | Manager requests more than batch quantity or current surplus | Request is rejected with the available maximum |
| TR-10 | Request | Valid quantity is requested from another facility | A PENDING request is saved; inventory quantities do not change |
| TR-11 | Access | Request is created using a user from a different destination facility | DAO rejects the user / facility mismatch |
| TR-12 | Review | Source manager approves a pending incoming request | Status becomes APPROVED; stock does not move |
| TR-13 | Review | Source manager rejects a pending incoming request | Status becomes REJECTED; it cannot be completed |
| TR-14 | Access | A manager from another facility tries to review the request | Database operation rejects it; status remains unchanged |
| TR-15 | Completion | Try to complete a PENDING or REJECTED request | Completion is rejected; inventory is unchanged |
| TR-16 | Stale approval | Reduce source stock after approval, then complete | Completion is rejected if batch quantity / surplus / reorder rule no longer passes |
| TR-17 | Completion | Complete an eligible approved request | Source quantity decreases; destination quantity increases by the same amount |
| TR-18 | Batch | Destination already has same medicine and batch with same expiry | Existing destination batch quantity increases |
| TR-19 | Batch | Destination has same medicine and batch number but a different expiry | Transfer is rejected and all transaction changes roll back |
| TR-20 | History | Complete one transfer | Exactly two movement rows exist: TRANSFER_OUT and TRANSFER_IN |
| TR-21 | Transaction | Force a destination insert or movement insert failure | Source deduction, destination receipt, movement rows and status update all roll back |
| TR-22 | Concurrency | Two approved transfers attempt to use the same limited source stock | Row locks / rechecks prevent over-allocation; one may be rejected or asked to retry |
| TR-23 | Facility scope | Manager views incoming / outgoing requests | Only requests involving their facility in the relevant direction are shown |
| TR-24 | Facility scope | Manager views movement history | Only that facility's movement rows are shown |
| TR-25 | Admin | Admin views all transfers and summary | System-wide records and totals are shown |
| TR-26 | CSV | Manager exports report | CSV contains transfers involving that manager's facility only |
| TR-27 | CSV | Admin exports report | CSV contains all transfer requests and statuses |
| TR-28 | CSV | Export when there are no requests | Header-only CSV is created without an error |

## Suggested scenario using seeded records

- City Care Clinic: 12 Cetirizine units.
- Sunrise Community Hospital: 60 Cetirizine units.
- Cetirizine reorder level: 25.
- Sunrise calculated surplus: 35 units.

Create a request for 15 units from City Care, approve and complete as Sunrise, then confirm the new balances (City Care 27 and Sunrise 45), request history and two movement rows. If the demo database has already been used, first check and restore its inventory quantities or use a fresh academic database.

## Test evidence checklist for the team

- [ ] Java 17 compilation completed.
- [ ] Dependency-free self-test passed.
- [ ] V2 migration applied to a copy of the Phase 1 database.
- [ ] Existing Phase 1 records preserved.
- [ ] Full request -> approve -> complete workflow demonstrated.
- [ ] Source and destination quantities verified in MySQL.
- [ ] Both movement rows verified in MySQL.
- [ ] Facility-level visibility checked with different demo accounts.
- [ ] CSV opened successfully in Excel.
- [ ] Failure / rollback scenario tested.
