# Webkorps AssetSphere backend, explained simply

## What I inspected

This document describes the source currently in the main project folder:

    C:\Users\USER\Downloads\AssetSphere

The requested Assetsphere.zip file was not available in the folders I could inspect. I could not compare that ZIP with this project
folder. The findings below are based on the files in the AssetSphere folder. If the ZIP is a different version, this document may not
describe it.

I inspected the Maven build, Java source, templates and browser scripts, SQL migrations, Docker files, Jenkins pipeline, README, project
status notes, and test source files. I did not run the app or tests while preparing this document.

## The short version

AssetSphere is one Java web application. It contains the website and its JSON API in the same Spring Boot program. It stores business
data in MySQL.

- Java 21 and Spring Boot 3.5.7 run the application.
- Maven builds it and manages its libraries.
- Thymeleaf makes the HTML pages. Browser JavaScript and CSS are included.
- Spring Security checks sign-in and access.
- JWT tokens identify signed-in users.
- Spring Data JPA connects Java code to MySQL.
- Flyway SQL files create and update the database.
- OpenPDF creates PDF reports; Apache Commons CSV creates CSV files.
- Docker Compose starts the application and MySQL.
- Jenkins runs build and verification steps.

This is a modular monolith. In simple words, the code is split into subject areas, but it runs as one application. Docker Compose starts
the app and MySQL. It does not start Redis or Kafka, and the source does not show separate microservices.

## Architecture picture

The arrows show the usual direction of a request and its data. Some simple controller actions use a repository directly instead of a
service.

    Person using a browser
          |
          | 1. Requests a page
          v
    Spring MVC page controller
          |
          v
    Thymeleaf page + CSS + JavaScript
          |
          | 2. JavaScript calls the same application's API
          v
    Browser helper: static/js/api.js
          |
          | 3. JWT cookie or Authorization: Bearer token
          |    CSRF token for browser changes
          v
    Spring Security filter chain
          |-- checks JWT and user account
          |-- loads current roles and permissions from MySQL
          |-- blocks requests without the required access
          v
    REST API controller or web form controller
          |
          | validates input and applies access rules
          v
    Business service, when that operation has one
          |
          v
    Spring Data JPA repository
          |
          v
    Hibernate / JDBC
          |
          v
    MySQL database

    Background path:
    Daily scheduler -> NotificationService -> NotificationRepository -> MySQL

    Other paths:
    AuditAspect watches selected service calls and REST changes -> audit_logs
    AssetEventPublisher sends in-process Spring events -> no listener was found

This is based on the source. Not every request follows the exact same path. Some simple API actions use repositories directly.

## How the source is arranged

### Java code

Java source is under src/main/java/com/assetsphere.

| Folder | What it contains |
| --- | --- |
| api | JSON API controllers, API response/error formats, health and API information |
| api/asset | Asset API request/response records and asset controller |
| web | Website page controllers, login API, and exports |
| security | Users, login, JWT checks, refresh/reset tokens, bootstrap admin |
| admin | Employees, departments, categories, roles, vendors, admin service |
| asset | Assets, allocations, lifecycle rules, history, repositories, services |
| maintenance | Maintenance records, repository, service |
| license | Software licenses, seat assignments, repositories, service |
| procurement | Purchase requests, purchase orders, repositories, service |
| disposal | Disposal requests, repository, approval service |
| financial | Depreciation calculation |
| notifications | In-app notification data, repository, scheduled job |
| audit | Audit record, repository, audit interceptor |
| catalog | Designations, locations, brands, asset models |
| config | Security setup, asset events, general error handling |

There are 86 main Java source files.

### Website files

The website lives under src/main/resources:

- templates contains Thymeleaf pages for login, registration, workspace, admin, assets, allocations, licenses, maintenance, procurement,
purchase orders, disposals, depreciation, reports, providers, notifications, and employee assets.
- static/css contains app.css and workspace.css.
- static/js contains api.js, app.js, and workspace.js.
- db/migration contains numbered SQL files that create and update the database.

This is not a separate React, Angular, or Vue project. Spring and Thymeleaf serve the HTML. Browser JavaScript calls the API on the same
application.

### Tests

There are 9 Java test files under src/test/java. Their current source contains 26 test methods. Details are below.

## Controllers and API areas

Controllers receive requests, validate input, apply access rules, and call services or repositories. Most REST routes begin with /api/v1.


| Controller                  | Main work                                                                                         |
| --------------------------- | ------------------------------------------------------------------------------------------------- |
| AuthController              | Login, registration, refresh, logout, password reset/change, current-user details at /api/v1/auth |
| AssetApiController          | Search, create, read, update, status changes at /api/v1/assets                                    |
| AdministrationApiController | Departments, employees, categories, roles, permissions, users, employee self-service              |
| OperationsApiController     | Allocations, returns, maintenance, licenses, purchase requests, receiving, disposals, depreciation settings,<br/> dashboard, notifications, audit logs |
| CatalogApiController        | Designations, locations, brands, and asset models                                                 |
| VendorApiController         | Vendor create, read, update, and active/inactive status                                           |
| AssetInsightsApiController  | Asset history, warranty alerts, license assignments, purchase orders, depreciation report data    |
| ApiInfoController           | Health check and generated OpenAPI route list                                                     |
| CsrfApiController           | Gives the browser a CSRF token                                                                    |

ExportController returns CSV and PDF files under /export. The source has asset inventory CSV, inventory PDF, and depreciation PDF
exports.

ApiInfoController builds an OpenAPI route list from the routes registered at startup. Its request-body descriptions are generic objects;
it is useful for finding routes, but it is not a full field-by-field API contract.

Other Spring MVC controllers return web pages or process HTML forms. They cover home/dashboard, asset, admin, operations, provider,
registration, and workspace pages.

## Services: where business rules live

A service performs a business operation and applies its rules. There are 13 classes marked with @Service:

- AuthService checks passwords, creates employee accounts during public registration, and creates access tokens.
- AuthSessionService creates, rotates, revokes, and expires refresh and reset tokens.
- JwtService creates and verifies JWTs.
- AdminService handles department, employee, category, user, role, and permission operations.
- VendorService handles vendor records.
- AssetService validates/searches assets, changes status, records history, and creates summaries.
- LifecycleService allocates assets and handles returns.
- MaintenanceService schedules, completes, or cancels maintenance.
- LicenseService checks software seat limits and handles assignment/release.
- ProcurementService handles purchase requests, decisions, purchase orders, and receiving.
- DisposalService handles disposal requests and approval.
- DepreciationService calculates book value.
- NotificationService creates in-app alerts and marks them read.

BootstrapAdmin is another startup component, but it is not marked @Service. It creates the configured first administrator if the
username does not already exist.

Some controller methods use repositories directly for simple database actions. So not every route passes through a service.

## DTOs and request data

A DTO is a small object that carries request or response data. It defines which fields a request can send or an API returns.

Examples found in the source:

- AssetRequest and AssetResponse carry asset data.
- Operations API records carry allocation, return, maintenance, license, approval, receiving, and depreciation inputs.
- Administration API records carry department, employee, category, status, user, role, permission, and password inputs.
- AuthController records carry login, refresh, forgot/reset password, and change-password inputs.
- ApiResponse wraps many responses with success, message, data, and timestamp.
- ApiErrorResponse carries an error message and optional field errors.

Not every API method has a separate response DTO. Some return JPA entities or entity lists directly. Inputs use validation rules such
as required text, email format, minimum password length, and positive counts.

API exceptions become HTTP errors: bad input is usually 400, missing records 404, insufficient access 403, conflicts with business rules
409, and unexpected errors 500. Login has its own response handling.

## Database and schema

MySQL stores application data. Spring Data JPA repositories read and write it. Hibernate maps Java entity classes to database tables.

Hibernate is set to validate the schema, not create it. Flyway applies these migrations in order:

| Migration | What it adds or changes |
| --------- | ----------------------- |
| V1        | First asset, employee, operations, audit, settings, and user tables |
| V2        | A small starting set of sample assets and departments |
| V3        | More business fields, roles/permissions, purchase orders, categories, license assignments, and notification de-duplication |
| V4        | Vendors                                               |
| V5        | Reusable catalog values                               |
| V6        | Refresh-token and password-reset-token tables         |
| V7        | Adjusts token ID columns to match Java string IDs     |

The SQL creates 23 tables. Java has 20 JPA entity classes. user_roles and role_permissions are mapped as collections, not separate
entity classes. system_settings is created by SQL, but I found no Java entity or code using it.

### Table groups

- Assets and history: assets, asset_allocations, asset_history.
- People: employees, departments.
- Software and maintenance: software_licenses, license_allocations, maintenance_records.
- Buying and retirement: purchase_requests, purchase_orders, asset_disposals.
- Access: users, user_roles, roles, role_permissions, refresh_tokens, password_reset_tokens.
- Lists and suppliers: asset_categories, vendors, catalog_values.
- Support records: notifications, audit_logs, system_settings.

The SQL defines important links: allocations and history point to assets; employees can point to departments; maintenance and disposal
rows point to assets; license assignments point to licenses; purchase orders point to requests; refresh/reset tokens point to users.

Some Java classes hold a plain ID where a database relationship exists. The SQL foreign key still protects the link where one is defined.
User roles and role permissions are mapped as collections.

Docker exposes MySQL to the host at 127.0.0.1:3009. Inside Docker, the app connects to MySQL on port 3306. The application listens on
port 8084.

## Sign-in and permissions

1. The browser sends username and password to POST /api/v1/auth/login.
2. AuthService finds an active user and checks the password using BCrypt.
3. It loads the user's roles and the permissions attached to those roles.
4. JwtService signs an access token. It contains the user ID, email, primary role, role list, permission list, issue time, and expiry
   time.
5. AuthSessionService creates a random refresh token. MySQL stores only its SHA-256 hash.
6. AuthController returns the tokens and sets HttpOnly cookies. The access cookie is for the app; the refresh cookie is limited to the
   authentication URL path.
7. Later, JwtAuthenticationFilter reads an Authorization: Bearer token first, or the ASSETSPHERE_TOKEN cookie if no Bearer token is sent.
8. The filter checks signature and expiry, looks up the account again, confirms it is active, and loads current roles/permissions from
   MySQL.
9. Spring Security and PreAuthorize checks decide if the user can perform the action.

API clients can use Bearer tokens. The browser uses JWT cookies and a CSRF token. The JavaScript helper fetches the CSRF token and adds
it to POST, PUT, PATCH, and DELETE requests. Security skips CSRF checks when a Bearer authorization header is present.

The V3 migration seeds SUPER_ADMIN, IT_ADMIN, ASSET_MANAGER, IT_SUPPORT, FINANCE_ADMIN, and EMPLOYEE roles. Role and permission records
in MySQL are used for access checks.

Refresh tokens rotate: using one valid refresh token revokes it and creates a replacement. Password-reset tokens expire after 30 minutes
and are stored as hashes. The reset response is generic, so it does not reveal whether an email exists. I found no email sender, so reset
instructions cannot be delivered by email. A development-only setting can return the reset token for local testing.

## Real request and data flows

### Browser loads the workspace

1. Browser requests /workspace.
2. Spring Security checks the JWT cookie.
3. WorkspaceController returns a Thymeleaf page.
4. Browser loads CSS and JavaScript.
5. workspace.js asks api.js for data. api.js sends same-origin JSON requests and cookies to /api/v1.
6. API controllers check access and read data from services or repositories.
7. The page shows the result.

### Administrator assigns an asset

1. Browser sends POST /api/v1/allocations with an asset ID and employee number.
2. Security checks the user's role or allocation permission.
3. OperationsApiController creates an Allocation object and calls LifecycleService.
4. LifecycleService finds the employee and asset. It rejects an unknown/inactive employee or an asset that is not available.
5. It saves the allocation, changes the asset status to ALLOCATED, writes asset_history, and publishes an in-process Spring event.
6. The API returns the allocation in an ApiResponse.

The source publishes the event, but I found no event listener that handles it.

### Purchase becomes assets

1. An employee sends POST /api/v1/purchase-requests.
2. The controller fills requested_by from the signed-in user ID. ProcurementService saves the request as PENDING.
3. An allowed finance user reviews it with POST /api/v1/purchase-requests/{id}/decision.
4. Only PENDING requests can be reviewed. Approval creates a purchase order; rejection does not.
5. An allowed user receives an approved request with POST /api/v1/purchase-requests/{id}/receive and supplies category and location.
6. ProcurementService creates one asset row per item, splits the estimated total cost between them, records asset history, then marks
   the request and order RECEIVED.

### Daily expiry alert

1. Spring scheduling runs NotificationService.checkExpiries at 8 AM in the configured time zone.
2. It checks asset warranty and AMC dates, license expiries within 30 days, and scheduled maintenance within 7 days.
3. It stores an in-app notification for IT_ADMIN.
4. A database de-duplication key helps prevent the same item/date alert from being inserted twice.
5. Users with notification access can list alerts and mark them read.

There is no email or SMS delivery code in the inspected source.

### PDF download

1. Browser requests a protected /export PDF URL.
2. Spring Security and the controller's permission check run.
3. ExportController reads assets and, for depreciation, calls DepreciationService.
4. OpenPDF creates the file contents for download.

CSV uses Apache Commons CSV. No outside reporting service is shown.

## Business rules visible in the source

- New assets start as AVAILABLE. Normal edits cannot directly change lifecycle status; a separate status operation checks allowed
  transitions.
- The status rules allow: AVAILABLE to ALLOCATED, UNDER_MAINTENANCE, RETIRED, DAMAGED, or LOST; ALLOCATED to AVAILABLE, UNDER_MAINTENANCE,
  DAMAGED, or LOST; UNDER_MAINTENANCE to AVAILABLE, DAMAGED, or RETIRED; and RETIRED to DISPOSED. Other changes are rejected.
- An asset with an active allocation cannot be assigned again. Only available assets can be assigned, and the employee must be active. A
  return can make the asset available, put it into maintenance, or mark it lost, depending on its condition.
- Maintenance can be scheduled for available or damaged assets. Scheduling sets UNDER_MAINTENANCE. Completing or cancelling scheduled
  work returns it to AVAILABLE.
- Expired licenses cannot receive new assignments. Used seats cannot exceed total seats. Releasing an assignment frees a seat.
- Only pending purchase requests can be reviewed. Only approved purchases can be received.
- Only retired assets can enter disposal approval. Approval changes the asset to DISPOSED.
- Depreciation is straight-line: a full-year amount is used for each complete year elapsed, with no monthly proration, and the result
  stops at the residual value. Useful life and residual value can be set per asset.

These describe rules visible in source. They do not prove every business case is covered.

## Audit and asset history

These are two different records:

- asset_history records asset changes such as assignment, return, maintenance, purchase receipt, and disposal.
- audit_logs stores a short actor/action/type/ID entry.

AuditAspect uses a list of known service method names. It also watches REST methods using POST, PUT, PATCH, and DELETE. It skips selected
authentication routes and writes an audit record after a successful method call. It does not save a full before/after copy or the
complete request body.

AssetService has an @Audited annotation, but the aspect does not use that annotation in its matching rule. The current audit behavior
covers selected methods and requests; it does not guarantee every database change is recorded.

## Docker and Jenkins

Dockerfile uses Maven and Java 21 to build the app, then puts the JAR into a smaller Java 21 runtime image.

docker-compose.yml starts two services:

- mysql: MySQL 8.4, a persistent mysql_data volume, and a health check.
- app: AssetSphere, started after MySQL reports healthy.

Jenkinsfile has a Verify stage that starts MySQL and runs Maven verification, a Docker image build stage, and a Publish stage that
currently only prints a reminder to configure publishing. It does not publish an image to a registry.

Compose does not include Redis or Kafka. README.md says the current app does not need them. I found no Redis/Kafka client dependency or
connection in the inspected source/build.

## Tests and what they prove

There are 9 current Java test files:

- AssetServiceTest and LifecycleServiceTest: asset status and allocation rules.
- DepreciationServiceTest: straight-line calculations and invalid inputs.
- LicenseServiceTest: seat limits and seat count changes.
- MaintenanceServiceTest: schedule, complete, cancel, and invalid completion.
- ProcurementServiceTest: approval creates an order; receipt creates assets.
- AuthSessionServiceTest: refresh-token rotation and expired-token rejection.
- JwtServiceTest: expected subject, email, role, and expiry claims.
- AssetSphereApiIntegrationTest: grouped API scenarios for discovery, access, assets, admin, operations, authentication, and employee
- self-service.

The files have 26 test methods at the time of inspection. PROJECT_STATUS.md reports an earlier run with 18 passing tests. That note does
not match the test-method count in the current source. I did not rerun tests, so I cannot confirm whether the current 26 methods pass.

The source shows tests for important rules and some API workflows. It does not prove that every route, permission combination, or
failure case has a test. README.md says every REST route is covered, but the test source groups work into a small number of broad
scenarios; I cannot confirm exhaustive per-route coverage from that statement alone.

## Present, absent, or not verified

| Area | What the inspected source shows |
| --- | --- |
| One Spring Boot application | Present |
| Thymeleaf pages and browser JavaScript | Present |
| JSON API at /api/v1 | Present |
| MySQL and Flyway migrations | Present |
| JWT login and role/permission checks | Present |
| RideNow connection or external sign-in provider | Not found. JWT is implemented inside AssetSphere. A test name says “RideNow compatible” claims; that does not show a RideNow connection. |
| Separate microservices | Not present in this project tree; one deployable application |
| Kafka | Not found in dependencies or Compose |
| Redis | Not found in dependencies or Compose |
| Email or SMS delivery | Not found in inspected source |
| External payment, cloud storage, or other API client | Not found in inspected source |
| Asset event consumers | Publisher is present; no listener was found |
| Global settings service | SQL creates system_settings; no Java entity/use was found |
| Configurable depreciation | Useful life and residual value exist per asset. A global settings service/screen was not found. |
| Exhaustive API test coverage | Not verified |
| Contents of Assetsphere.zip | Not verified because the ZIP was unavailable |

## Key source files

- Build and dependencies: pom.xml
- Runtime/database settings: src/main/resources/application.yml
- Schema changes: src/main/resources/db/migration/V1__initial_schema.sql through V7__auth_token_string_types.sql
- Browser API calls: src/main/resources/static/js/api.js and workspace.js
- REST controllers: src/main/java/com/assetsphere/api
- Authentication: src/main/java/com/assetsphere/security and src/main/java/com/assetsphere/web/AuthController.java
- Asset rules: src/main/java/com/assetsphere/asset
- Operations: src/main/java/com/assetsphere/maintenance, license, procurement, disposal, financial, and notifications
- Audit: src/main/java/com/assetsphere/audit/AuditAspect.java
- Docker: Dockerfile and docker-compose.yml
- CI pipeline: Jenkinsfile
- Tests: src/test/java/com/assetsphere

## Bottom line in simple words

A person opens a page served by the Java application. The page's JavaScript asks that same application for data. Security checks the
person's token and permissions. A controller receives the request, business code checks the rules, and repositories read or save
information in MySQL. The app also creates scheduled in-app alerts and can make CSV/PDF reports.

That is the design shown by the source folder I inspected. The ZIP was missing, so I cannot promise it is identical to that archive.

