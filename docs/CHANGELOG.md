# MediShare Changelog

## Final Phase v1.0

- Added automatic inter-facility surplus availability based on non-expired stock and medicine reorder levels.
- Excluded transfer batches expiring within the next 60 days.
- Added one-batch transfer request creation, source-manager approval / rejection and separate transfer completion.
- Added source / destination stock updates with batch number and expiry preservation.
- Added JDBC transaction handling, row locking, stock revalidation and rollback for transfer completion.
- Added paired TRANSFER_OUT / TRANSFER_IN stock movement history.
- Added facility-scoped transfer history, movement history and summary information.
- Added System Admin system-wide request listing, summary and CSV export.
- Added facility-scoped CSV export for Facility Managers.
- Added `transfer_requests` and `stock_movements` tables plus a data-preserving V2 migration.
- Added final-phase business-rule checks to `AppSelfTest`.
- Updated setup, architecture, team allocation, test cases and live demonstration documentation.

## Beta v0.2 (Phase 1 baseline)

- Added `:cancel` / `:back` and `:logout` navigation commands.
- Added partial, case-insensitive search across medicine catalogue, facilities and facility inventory.
- Added immediate duplicate medicine-code checking and normalized text inputs.
- Added medicine strength-unit validation and numbered dosage-form selection.
- Added facility-scoped inventory batch deletion with confirmation.
- Added medicine deactivation / restoration while preserving existing inventory.
- Added dashboard, expiry and low-stock monitoring.
