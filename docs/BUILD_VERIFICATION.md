# Build and Verification Record

The final source package was checked in the available build environment before packaging.

| Check | Result |
|---|---|
| Java main source files | 46 |
| Test source files | 1 |
| Java compilation target | `--release 17` |
| Compiler warnings | None with `-Xlint:all` |
| Dependency-free self-test | 40 / 40 passed |
| `pom.xml` XML parsing | Passed |
| `run.sh` shell syntax | Passed |
| Full SQL schema table declaration check | Passed: six tables |
| V2 migration additive check | Passed: only creates the two final-phase tables; no DROP / TRUNCATE |

## MySQL CHECK / foreign-key compatibility note

The `transfer_requests` table intentionally does not define a CHECK constraint comparing `source_facility_id` and `destination_facility_id`. MySQL rejects CHECK constraints that reference columns participating in foreign-key referential actions (Error 3823). The application enforces that the source and destination facilities differ in `TransferDAO.createRequest` before inserting a request.

## Environment limitation

The available environment has a Java 21 runtime, but Maven and MySQL Server / client are not installed. Java compilation was therefore performed directly with `javac --release 17`, and the self-test was run without MySQL. A Maven dependency-resolution / packaging run and live MySQL migration, transaction, rollback and concurrent-request tests could not be executed here.

Before evaluation, install Maven and MySQL 8.0.16+, execute the applicable schema or migration, and complete the integration checklist in `TEST_CASES.md`. Do not treat the dependency-free test as a substitute for a live database test.
