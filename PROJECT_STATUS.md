# AssetSphere backend status

The requested Java 21 / Spring Boot backend is implemented in `C:\Users\USER\Downloads\New folder`. It retains the Webkorps Thymeleaf application and provides a JWT-protected REST API, MySQL persistence, Flyway schema upgrades, validated DTOs and role/permission checks.

## Implemented modules

- JWT login, browser registration, access and refresh tokens, refresh rotation, logout, current-user, password change and reset-token APIs.
- Employee, department, category, vendor, user, role and permission administration, plus designations, locations, brands and asset models.
- Paginated asset search and update, validated status transitions, allocation, return, warranty/AMC maintenance, history and depreciation.
- Maintenance scheduling, completion and cancellation, with rules that restore asset availability appropriately.
- Software-license management, seat assignment and release with capacity checks.
- Purchase requests, approval/rejection, purchase orders and receipt into inventory assets.
- Disposal requests and approvals, scheduled warranty/AMC/license alerts, dashboard summaries, notifications and audit logs.
- CSV/PDF exports, public health endpoint and a dynamic OpenAPI 3 document covering the registered REST routes and exports.
- Docker and Jenkins build files, MySQL port 3009, app port 8084 and forward-only Flyway migrations through V7.

## Verification

On 2026-12-03, `mvn -o verify` completed successfully: 18 tests passed, zero failed, and the executable Spring Boot JAR was packaged. The app then started against the configured MySQL database on a temporary test port. JWT login, current-user, refresh rotation, logout, health, all major authenticated read routes, the maintenance browser submission and the generated OpenAPI route index were exercised successfully. The rejected maintenance test request created no record.

The old IntelliJ-launched instance was replaced with the freshly built executable JAR. The updated app is currently running on port 8084; its health endpoint reports application and database status UP. The final build also includes direct schedule, completion and cancellation regression tests.

## Configuration notes

See [README.md](README.md) for Docker Compose and IntelliJ instructions. Flyway migrations V5–V7 add catalog values, persisted auth sessions and the corrected token-column types. The database used for this project has been migrated through V7.

Password-reset tokens are hashed and expire after 30 minutes. No email/SMS provider is configured. For local password-reset testing only, set `PASSWORD_RESET_EXPOSE_TOKEN=true`; never enable that on a shared or deployed instance.


