# Understanding the AssetSphere Java code

## Why this guide exists

This guide explains the Java source in simple language: what starts the program, how a button click reaches the database, what the main classes do, and why the code is split into parts.

It describes the current source in:

    C:\Users\USER\Downloads\AssetSphere

I did not find the requested ZIP earlier, so this guide is based on the project folder. If a ZIP contains different code, its contents are not covered here. This is a code explanation, not a claim that every feature was tested again.

## First: how Java works in this application

Java is the language the application is written in. The Java compiler turns the source files into bytecode. The Java Virtual Machine (JVM) runs that bytecode.

For this project, the sequence is:

1. Docker or IntelliJ starts the Java runtime.
2. Java calls the main method in AssetSphereApplication.
3. Spring Boot starts the web server and prepares the application.
4. Spring finds classes marked as controllers, services, components, and entities. It creates and connects them.
5. Flyway runs database changes from the SQL migration files.
6. Hibernate checks that the MySQL tables match the Java entity classes.
7. BootstrapAdmin creates the first administrator if its configured username does not already exist.
8. The application waits for browser and API requests. The scheduler also runs its daily notification job.

A simple way to picture Spring is as a helper that creates the application's building blocks and wires them together. For example, it gives AssetService an AssetRepository so the service can load and save assets.

## The main idea: each part has a job

| Part | Simple meaning | Example from this project |
| --- | --- | --- |
| Controller | Receives a website or API request | AssetApiController |
| DTO | A clearly shaped request or response | AssetRequest |
| Service | Applies business rules and performs work | LifecycleService |
| Repository | Reads or writes database rows | AssetRepository |
| Entity | A Java object that represents a database row | Asset |
| Database migration | SQL instructions that change the schema | V3__business_modules.sql |
| Security filter | Checks who is making a request | JwtAuthenticationFilter |
| Template | HTML page returned to the browser | workspace.html |

Not every request uses every part. Some controllers call a repository directly for simple reads or writes. The important business operations, such as allocation and purchase receiving, use services.

## A browser button, from click to database

For a normal page action, this is the general route:

    Click or form submit
        -> browser JavaScript or HTML form
        -> HTTP request to AssetSphere
        -> Spring Security checks login and access
        -> controller receives the request
        -> input validation runs
        -> service applies business rules, if that action has a service
        -> repository sends a database operation through JPA/Hibernate
        -> MySQL saves or returns rows
        -> controller returns JSON or another page
        -> browser updates what the user sees

### What happens for API calls

The browser helper in static/js/api.js sends same-origin requests, includes cookies, and adds the CSRF token to changes. Spring Security's JWT filter checks the token. The controller returns JSON, often in the shared ApiResponse shape.

### What happens for HTML pages and forms

A Spring MVC controller can return a Thymeleaf page name, such as workspace or assets/list. Spring finds that HTML template and sends it to the browser. Form handlers can call the same business services, then return a success page or redirect.

This means the application has a traditional Java website and a JSON API in one program. It is not two separately deployed frontend and backend applications.

## Java and Spring words you will see

- Class: a definition for a kind of object. Asset is the definition; one particular laptop record is an object made from it.
- Method: an action inside a class. AssetService.save is one method.
- Field: a value stored on an object, such as assetTag or purchasePrice.
- Interface: a promise that a class supports certain operations. Repository interfaces describe data operations.
- Annotation: a note beginning with @ that tells Spring or Java how to treat code. @Service marks business code; @GetMapping connects a method to a URL.
- Dependency injection: Spring passes a class the other classes it needs. This avoids each class manually creating its own database tools.
- Transaction: a group of database changes treated as one operation. If part of a transactional operation fails, the database can roll back the related changes.
- Validation: checks that incoming data is acceptable before it is used.
- Exception: an error signal. The API exception handlers turn many exceptions into clear HTTP error responses.
- Entity: an object mapped to a database table.
- Repository: a data-access interface. Spring Data implements common database methods for it.
- Enum: a fixed list of allowed values. AssetStatus prevents arbitrary asset status words.
- Record: a short Java type used to carry data. Many API request DTOs are records.
- Optional: a Java type that means a value may or may not exist. Repository lookups use it when an ID might not be found.
- BigDecimal: a precise number type used for money, avoiding many rounding problems of floating-point numbers.
- LocalDate: a date without a time. Instant: a timestamp representing a specific moment.
- Stream: a Java way to filter or transform a list. Controllers use it for searches and response lists.

## What the important annotations do here

- @SpringBootApplication starts Spring Boot's setup and scans this package for application classes.
- @EnableScheduling turns on scheduled jobs, including the daily expiry check.
- @RestController means a class receives web requests and returns data, usually JSON.
- @Controller means a class commonly returns an HTML page.
- @Service marks a class that contains business operations.
- @Component marks a general Spring-managed helper.
- @Entity connects a Java class to a database table.
- @Repository interfaces extend JpaRepository so Spring supplies common create, read, update, and delete operations.
- @GetMapping, @PostMapping, @PutMapping, @PatchMapping, and @DeleteMapping connect Java methods to HTTP routes and actions.
- @PreAuthorize checks a user's role or permission before a method runs.
- @Valid and constraints such as @NotBlank check input fields.
- @Transactional groups related database changes together.
- @Scheduled runs a method on a timer.
- @Around lets AuditAspect run extra code around selected service/controller methods.
- @Version on Asset and SoftwareLicense helps detect when two requests try to update the same record at the same time.

## How startup code works

AssetSphereApplication is the entry point. Its main method calls SpringApplication.run. The annotations enable Spring setup and the timer job. It excludes Spring's default username/password configuration because AssetSphere has its own JWT-based login.

BootstrapAdmin runs when the app starts. It checks whether the configured admin username exists. If it does not, it creates a user with administrator roles and a BCrypt password hash. It does not create a separate Employee row for that admin.

Flyway and Hibernate have different jobs:

- Flyway follows the project's SQL files and creates/changes tables in order.
- Hibernate maps Java entities to those tables and, in this configuration, checks that the schema matches. It is not configured to create tables automatically.

## The business logic, in simple words

### 1. Login and account creation

AuthController is the web doorway for authentication routes. AuthService checks the user and password. PasswordEncoder compares the password with its stored BCrypt hash. The original password is not stored as plain text.

After a successful login:

1. JwtService signs a short-lived access token.
2. AuthSessionService creates a random refresh token and stores its hash.
3. AuthController returns the tokens and sets HttpOnly cookies.
4. Later requests send the access token in a cookie or a Bearer header.

JwtAuthenticationFilter verifies the token and looks up the account. It loads the account's current roles and permissions from MySQL. This means the filter does not trust an old role list from the token alone.

Public registration creates both a UserAccount and an Employee record. They are linked in the application by email. Registration gives the account the EMPLOYEE role.

Refresh tokens are rotated: using one valid refresh token marks it revoked and creates a replacement. Password-reset tokens are random, stored as hashes, expire after 30 minutes, and are marked used after reset. There is no email sender in the inspected source, so the code can create a reset token but cannot email it.

### 2. Roles and permissions

Roles say what kind of user someone is, such as IT_ADMIN or EMPLOYEE. Permissions describe actions, such as ASSET_WRITE or FINANCE_APPROVE.

Role stores its permissions. UserAccount stores one or more role names. These lists are mapped to the user_roles and role_permissions database tables.

Controllers use @PreAuthorize to block actions. For example, role administration is limited to SUPER_ADMIN. Asset writing requires an asset permission or SUPER_ADMIN.

### 3. Employee and organization administration

AdminService handles departments, employees, categories, users, and roles. It checks some rules such as duplicate usernames/emails and existing role names, encodes new passwords, and toggles active flags.

Department, Employee, Category, Role, and UserAccount are entity classes. Their repositories read and save them. AdministrationApiController provides the JSON routes; AdministrationController provides HTML form routes.

Turning a record inactive is used instead of deleting some important records. That helps keep old references and history intact.

### 4. Asset inventory

Asset represents equipment such as a laptop. It stores tag, name, category, vendor, location, purchase date/cost, status, warranty and AMC dates, and depreciation fields.

AssetApiController receives create/search/update/status requests. AssetRequest converts incoming fields into an Asset object. AssetResponse shapes an asset response. AssetService applies asset rules and AssetRepository does the database work.

AssetService checks that price is not negative, useful life is positive, and residual value is not above purchase cost. A new asset starts as AVAILABLE. An edit cannot secretly change status; a separate status operation must be used. Successful changes create asset_history rows and publish an in-process asset event.

AssetRepository supports paged searching by text and status and counts assets by status. Page results let the application request one page at a time instead of loading an unlimited asset list.

### 5. Asset status and assignments

AssetStatus is the fixed list: AVAILABLE, ALLOCATED, UNDER_MAINTENANCE, DAMAGED, LOST, RETIRED, and DISPOSED.

AssetService.transition checks whether a change between statuses is allowed. This prevents impossible jumps such as moving a disposed asset back to available.

LifecycleService handles assignments and returns. For assignment, it checks there is no other active assignment for the asset, the employee exists and is active, and the asset is AVAILABLE. It updates the asset, saves an allocation, adds history, and publishes an event.

On return, it checks the allocation is still active. GOOD makes the asset AVAILABLE; DAMAGED puts it UNDER_MAINTENANCE; LOST marks it LOST. It closes the allocation and records history.

### 6. Maintenance

MaintenanceRecord stores the planned work, asset ID, type, schedule date, cost, provider, and status. MaintenanceService checks that only an AVAILABLE or DAMAGED asset can be scheduled. It changes the asset to UNDER_MAINTENANCE. Completing or cancelling scheduled work updates the record and returns the asset to AVAILABLE.

MaintenanceRepository also has a query used by the scheduled alert job to find work due soon.

### 7. Software licenses and seats

SoftwareLicense stores the software, vendor, expiry date, total seats, and used seats. LicenseAllocation represents a seat assigned to an employee.

LicenseService refuses to assign an expired license or one with no free seat. It increments usedSeats when assigning and reduces it when the assignment is released. The entity version field helps detect competing updates.

### 8. Purchase requests and received equipment

ProcurementService has three main operations:

1. submit changes a new request to PENDING.
2. decide accepts only a PENDING request. Approval creates a purchase order; rejection does not.
3. receive accepts only an APPROVED request. It creates one Asset for each requested item, splits the estimated cost across those assets, writes history, and marks both request and order RECEIVED.

PurchaseRequestRepository finds the signed-in user's requests. PurchaseOrderRepository finds the order belonging to a request.

### 9. Disposal approval

DisposalService only accepts a disposal request if the asset is RETIRED. The request starts PENDING. A reviewer can decide it once. Approval changes the asset to DISPOSED and adds history. Rejection records a rejected disposal request but does not mark the asset disposed.

### 10. Depreciation

DepreciationService uses straight-line depreciation. In simple words, it subtracts the same amount for each full year the asset has been owned. It does not subtract a partial-year amount. It never goes below residual value.

The formula is:

    annual decrease = (purchase price - residual value) / useful life in years
    book value = purchase price - annual decrease for each complete year
    final book value cannot be lower than residual value

Useful life and residual value are stored per asset. A global depreciation settings service was not found.

### 11. Notifications

NotificationService checks warranty and AMC expiration dates, software license expiration dates, and maintenance due soon. The scheduled job runs at 8 AM in its configured time zone. It stores in-app messages in MySQL for IT_ADMIN.

A de-duplication key prevents the same alert for the same item and date from being saved repeatedly. Users can mark notifications read. There is no email or SMS delivery code.

### 12. History, audit, and events

AssetHistory is the asset's timeline: creation, changes, assignment, return, maintenance, receipt, or disposal.

AuditAspect is a separate interceptor. It watches a list of selected service method names and successful REST POST/PUT/PATCH/DELETE calls. It saves a brief audit_logs entry with actor/action/type/ID. It does not capture a full before/after record. The @Audited annotation exists, but the aspect does not use that annotation to decide what to intercept.

AssetEventPublisher asks Spring to publish an AssetLifecycleEvent inside this application. The publisher exists, but no event listener was found. So the event has no follow-up consumer in the inspected source. It is not Kafka.

### 13. Reports and exports

AssetInsightsApiController creates report-style API data such as warranty alerts, depreciation values, license assignments, and purchase orders.

ExportController generates asset inventory CSV and inventory/depreciation PDF files. Apache Commons CSV creates CSV output. OpenPDF creates PDF output. These are generated in the Java process, not by another reporting service.

## Class-by-class map of the 86 Java files

### Application and startup

| Class | What it does |
| --- | --- |
| AssetSphereApplication | Java entry point; starts Spring and turns on scheduled jobs |

### API request handlers and response records

| Class | What it does |
| --- | --- |
| AdministrationApiController | JSON routes for employees, departments, categories, roles, permissions, and users |
| ApiExceptionHandler | Turns API exceptions into standard error responses |
| ApiInfoController | Health check and generated list of API routes |
| AssetInsightsApiController | Read-only history and report data |
| AuthApiExceptionHandler | Error responses for authentication routes |
| CatalogApiController | CRUD for shared list values such as locations and brands |
| CsrfApiController | Returns the browser's CSRF token |
| OperationsApiController | JSON routes for allocations and business operations |
| VendorApiController | JSON routes for suppliers/vendors |
| AssetApiController | JSON routes for asset create/search/edit/status |
| AssetRequest | Validated asset input data and conversion into Asset |
| AssetResponse | Output shape for an asset |
| ApiErrorResponse | Standard error body and field-error details |
| ApiResponse | Standard success body with data and timestamp |

### Website controllers

| Class | What it does |
| --- | --- |
| AdministrationController | Returns admin page and handles admin HTML forms |
| AuthController | JSON login/session/password endpoints and cookie handling |
| ExportController | Creates CSV and PDF downloads |
| OperationsController | Returns operations pages and handles operations forms |
| RegistrationController | Registration page and form processing |
| VendorController | Provider page and vendor forms |
| WebController | Login, home, assets, allocations, employee assets, and report pages |
| WorkspaceController | Returns the signed-in workspace page |

### Login and identity classes

| Class | What it does |
| --- | --- |
| AuthService | Checks login and creates user plus employee on registration |
| AuthSessionService | Issues/rotates/revokes refresh tokens and handles password resets |
| BootstrapAdmin | Adds the configured first admin on application startup if absent |
| JwtAuthenticationFilter | Reads and verifies access token on each protected request |
| JwtService | Creates and validates signed JWTs |
| PasswordResetToken | Database record for a hashed, expiring reset token |
| PasswordResetTokenRepository | Reads and saves reset-token records |
| RefreshToken | Database record for a hashed, revocable refresh token |
| RefreshTokenRepository | Reads/locks refresh tokens and finds active tokens |
| RegistrationForm | Registration form fields and validation |
| UserAccount | User entity with account name, email, password hash, roles, active flag |
| UserRepository | Finds users by ID, username, or email |

### Admin and organization classes

| Class | What it does |
| --- | --- |
| AdminService | Admin business operations and basic checks |
| Category | Entity for an asset category |
| CategoryRepository | Database operations for categories |
| Department | Entity for an organization department |
| DepartmentRepository | Database operations for departments |
| Employee | Entity for an employee |
| EmployeeRepository | Employee lookups by number, email, and active status |
| Role | Role entity plus its permission names |
| RoleRepository | Database operations for roles |
| Vendor | Vendor/supplier entity |
| VendorRepository | Database operations for vendors |
| VendorService | Vendor create, update, list, and status operations |

### Asset and lifecycle classes

| Class | What it does |
| --- | --- |
| Allocation | Entity for assigning an asset to an employee |
| AllocationRepository | Finds active assignments and employee assignment history |
| Asset | Main asset entity and its fields |
| AssetHistory | One item in an asset's timeline |
| AssetHistoryRepository | Reads history for a particular asset |
| AssetRepository | Asset search, paging, and status counts |
| AssetService | Asset validation, saving, transitions, depreciation settings, summaries |
| AssetStatus | Fixed set of lifecycle states |
| LifecycleService | Assigns assets and records returns |

### Audit and shared support classes

| Class | What it does |
| --- | --- |
| AuditAspect | Intercepts selected successful changes and writes audit records |
| Audited | Marker annotation present on AssetService methods; not used by the aspect matching rule |
| AuditLog | Entity for a short audit entry |
| AuditLogRepository | Database operations for audit entries |
| CatalogValue | Entity for a typed shared list value |
| CatalogValueRepository | Finds active values by list type |
| AssetEventPublisher | Sends asset events through Spring inside this running application |
| AssetLifecycleEvent | Small record describing an asset event |
| GlobalErrors | Turns website errors into the error Thymeleaf page |
| SecurityConfig | Sets stateless security, JWT filter, CSRF, and public routes |

### Operations and finance classes

| Class | What it does |
| --- | --- |
| AssetDisposal | Entity for a disposal request |
| DisposalRepository | Database operations for disposal requests |
| DisposalService | Requires retired assets and records approval/rejection |
| DepreciationService | Calculates straight-line book value |
| LicenseAllocation | Entity for a license seat assigned to an employee |
| LicenseAllocationRepository | Database operations and ordering for seat assignments |
| LicenseRepository | Database operations for software licenses |
| LicenseService | Checks expiry/seat limits and changes used seat counts |
| SoftwareLicense | Entity for a software license and its seat counts |
| MaintenanceRecord | Entity for a maintenance job |
| MaintenanceRepository | Finds maintenance records and items due in a date range |
| MaintenanceService | Schedules, completes, and cancels maintenance |
| Notification | Entity for an in-app notification |
| NotificationRepository | Saves and finds notifications, including duplicate keys |
| NotificationService | Scheduled expiry checks and mark-as-read action |
| ProcurementService | Purchase request, approval, order, and receiving logic |
| PurchaseOrder | Entity for an approved purchase order |
| PurchaseOrderRepository | Finds purchase orders, including by request |
| PurchaseRequest | Entity for a requested purchase |
| PurchaseRequestRepository | Finds requests created by a user |

## All database entities and the one enum

An entity is a Java class that Hibernate stores as a database row. The project has 20 entity classes. These are all of them, with the table each one maps to and the kind of information it represents.

| Entity class | Database table | What its rows represent |
| --- | --- | --- |
| Asset | assets | Equipment details, tag, price, status, warranty, AMC, and depreciation values |
| Allocation | asset_allocations | Which employee has an asset, when it was assigned/returned, and its return condition |
| AssetHistory | asset_history | A dated action or note in one asset's timeline |
| Department | departments | Department name, description, and active/inactive state |
| Employee | employees | Employee number, name, email, department, designation, and active state |
| Category | asset_categories | Asset category name, description, and active state |
| Vendor | vendors | Supplier name and contact details |
| Role | roles | Role name/description and the permission names attached to it |
| UserAccount | users | Login name, email, password hash, role names, and active state |
| SoftwareLicense | software_licenses | Software name/vendor, expiry, total seats, and used seats |
| LicenseAllocation | license_allocations | A license seat assigned to an employee and its release date |
| MaintenanceRecord | maintenance_records | Asset maintenance type, provider, cost, dates, and status |
| PurchaseRequest | purchase_requests | Requester, item description, quantity, estimated cost, and approval state |
| PurchaseOrder | purchase_orders | Order number, related request, vendor, and order/receipt state |
| AssetDisposal | asset_disposals | Disposal reason/method/value and approval state for an asset |
| Notification | notifications | In-app message, recipient, read state, and duplicate-prevention key |
| AuditLog | audit_logs | Short record of who performed an action and which record it touched |
| CatalogValue | catalog_values | A reusable typed value such as a location, brand, designation, or model |
| RefreshToken | refresh_tokens | Hashed refresh token, owner, expiry, revocation, and replacement details |
| PasswordResetToken | password_reset_tokens | Hashed password-reset token, owner, expiry, and whether it was used |

Two extra tables store collections rather than separate entities: user_roles stores role names for users, and role_permissions stores permission names for roles. A SQL table named system_settings also exists, but the Java source has no corresponding entity or use for it.

### The Java enum

An enum is a list of allowed words. The only enum declaration found in the Java source is AssetStatus:

| AssetStatus value | Simple meaning |
| --- | --- |
| AVAILABLE | Ready to be assigned or used |
| ALLOCATED | Assigned to an employee |
| UNDER_MAINTENANCE | Being serviced |
| DAMAGED | Known to be damaged |
| LOST | Missing or reported lost |
| RETIRED | No longer in normal use and awaiting disposal |
| DISPOSED | Disposal was approved and completed in the system |

Other workflow states, such as PENDING, APPROVED, REJECTED, RECEIVED, SCHEDULED, and COMPLETED, are stored as strings in their entities. They are not Java enums in this source.

## Algorithms and important logic used

There is no machine-learning or AI algorithm in this Java source. The application uses ordinary business rules and a few small calculations to decide what should happen.

### 1. Asset status state machine

AssetService.transition works like a traffic light. It checks the current status and allows only listed next statuses. This prevents a request from skipping required steps.

| Current status | Allowed next statuses in the transition method |
| --- | --- |
| AVAILABLE | ALLOCATED, UNDER_MAINTENANCE, RETIRED, DAMAGED, LOST |
| ALLOCATED | AVAILABLE, UNDER_MAINTENANCE, DAMAGED, LOST |
| UNDER_MAINTENANCE | AVAILABLE, DAMAGED, RETIRED |
| RETIRED | DISPOSED |
| DAMAGED, LOST, DISPOSED | No next status is allowed by this method |

The service also writes an asset_history row and publishes an in-process event after an allowed change.

### 2. Preventing a duplicate asset assignment

Before assigning an asset, LifecycleService checks whether an active allocation already exists for that asset. It also checks that the employee exists and is active, and that the asset status is AVAILABLE. If any check fails, the assignment is rejected. This prevents the same asset from being issued to two people at once through the normal service flow.

### 3. Straight-line depreciation formula

DepreciationService spreads the cost over the asset's useful life. It counts only complete years between the purchase date and the requested date.

    yearly decrease = (purchase cost - residual value) / useful life years
    value = purchase cost - yearly decrease * complete years owned

The code rounds the yearly amount to two decimal places using HALF_UP rounding, stops counting at the useful-life limit, and never lets the result go below the residual value. If the purchase date is in the future, elapsed years are treated as zero. The code does not prorate part of a year by month.

### 4. License-seat limit

When assigning a license, LicenseService checks two things: the license has not expired and usedSeats is lower than totalSeats. If both pass, it adds one to usedSeats and saves the assignment. Releasing a seat sets the release date and subtracts one, never going below zero. SoftwareLicense has a version field so competing updates can be detected.

### 5. Purchase approval and asset creation

ProcurementService permits decisions only for PENDING requests and receiving only for APPROVED requests. Approval creates an order number in the form PO- followed by the request ID padded to eight digits. Receiving creates one asset per requested unit, with tags based on the request ID and item number, such as PR12-1. It divides the estimated total by quantity and rounds each unit amount to two decimal places using HALF_UP. It then records asset history and marks the request and purchase order RECEIVED.

### 6. Expiry and maintenance alert windows

The scheduled notification job compares dates against today. Warranty, AMC, and license dates from today through 30 days ahead qualify. Scheduled maintenance from today through 7 days ahead qualifies. The code creates a key from alert type, record ID, and date. The database's unique key and the repository existence check prevent a repeated run from adding the same alert twice.

### 7. JWT role selection and access checks

When one user has multiple roles, JwtService sorts them using a fixed priority to choose the token's primary role: SUPER_ADMIN, IT_ADMIN, ASSET_MANAGER, FINANCE_ADMIN, IT_SUPPORT, then other roles. The token also includes all roles and permissions. During a protected request, JwtAuthenticationFilter verifies the token and reloads roles/permissions from MySQL. Controllers then compare those authorities with their @PreAuthorize rule.

The JWT is signed so the server can detect changes. A signed JWT is not the same as encrypted text; its claims should not be treated as secret. Passwords use BCrypt hashes. Refresh/reset tokens are generated from secure random bytes and only their SHA-256 hashes are saved in the database.

### 8. Safe refresh-token rotation

When a refresh token is used, AuthSessionService hashes the supplied value and looks up its database row. RefreshTokenRepository locks that row for the transaction. The service checks expiry and revocation, revokes the old value, creates a replacement, and signs a new access token. The row lock helps stop two simultaneous refresh requests from successfully reusing the same old token.

### 9. Detecting simultaneous edits

Asset and SoftwareLicense have a JPA @Version field. If two requests read the same version and both try to save changes, the version check can reject one update instead of silently overwriting the other. Refresh tokens use a database row lock for their rotation flow; this is a different concurrency technique.

### 10. Searching, filtering, and paging

AssetRepository searches case-insensitively for a piece of text in the asset name or tag, optionally filters by exact status, and returns a Page. A page is a limited slice of results. The website requests 20 assets at a time, so it does not need to load every asset to show one page.

### 11. Notification and API error handling

NotificationService uses date-range checks and a duplicate key; it is a small scheduled rule, not a separate notification platform. ApiExceptionHandler maps known problem types to HTTP statuses: invalid input, forbidden access, missing record, conflict, or server error. That gives the browser a predictable way to show the user what went wrong.

### 12. Audit interception and its limit

AuditAspect wraps selected service method names and successful REST changes. After the action succeeds, it tries to find the actor and record ID and saves a short audit row. It does not store a complete copy of the changed data. The @Audited marker exists, but it is not what currently decides whether the aspect runs.

### 13. CSV and PDF output

ExportController reads asset records, then formats them for download. Its CSV helper wraps text in quotes and doubles quote characters inside the text. OpenPDF creates PDF tables. These are formatting steps, not analytics or predictions.

These algorithms are all directly visible in the code. Their corresponding services and tests are listed elsewhere in this guide. The tests were not rerun for this edit.

## Why the code is designed this way

- Controllers separate HTTP details from business rules. A screen can change without needing to put all rules inside the HTML handler.
- Services give complicated work one place to check rules. Allocation, purchase receipt, and disposal each update several records and therefore benefit from one service method.
- Repositories keep database access in reusable interfaces. Spring Data supplies ordinary CRUD operations and understands query names such as findByEmployeeNumber.
- Entities are the Java view of database rows. Changing and saving the entity changes the database record.
- DTOs give the browser a known input shape and let validation reject bad fields early.
- Transactions group related writes so a purchase receipt does not intentionally save just half its asset records if an error occurs.
- JWT access tokens let the server identify users without storing a web login session. Refresh tokens are stored as hashes so the raw refresh value is not in the database.
- Roles and permissions prevent every signed-in user from performing every action.
- Flyway keeps schema changes in numbered history. It helps a new copy of the app build the database in a repeatable order.
- Asset history explains what happened to equipment over time. Audit logs provide a shorter record of some administrative changes.
- Scheduling runs alerts without requiring a user to open the notifications page first.

These are the reasons reflected by the code structure. The implementation is still one application and one MySQL database.

## What is not in the Java code

- Separate microservices are not present; the code is one Spring Boot application.
- Kafka and Redis connections were not found.
- No email or SMS sender was found.
- AssetLifecycleEvent is published inside Spring, but no event listener was found.
- A SQL table named system_settings exists, but no Java entity or code use was found.
- Depreciation settings are stored per asset; a global depreciation configuration was not found.
- The JWT is built by AssetSphere. No RideNow authentication server/client integration was found. The JWT test says its claim shape is RideNow-compatible; that is not proof of a RideNow connection.
- Tests are present, but I did not run them for this guide. Current source has 9 test files and 26 test methods. PROJECT_STATUS.md reports a previous 18-test run, which appears to refer to an older source state.

## A good order to learn the code

1. Read AssetSphereApplication to see where Java starts.
2. Read SecurityConfig and JwtAuthenticationFilter to understand who can enter.
3. Read one controller, such as AssetApiController, to see how a URL reaches Java.
4. Read AssetRequest and Asset to understand incoming fields and stored fields.
5. Read AssetService to understand asset rules.
6. Read AssetRepository to see how Java queries MySQL.
7. Read V1 and V3 migration files to see the SQL tables.
8. Read LifecycleService and its tests to follow an asset assignment.
9. Read ProcurementService and its tests to follow approval and receiving.
10. Read api.js and workspace.js to see how the browser calls the Java API.

## One sentence to remember

Java contains the instructions; Spring starts and connects the classes; controllers receive requests; services apply rules; repositories talk to MySQL; and the browser shows the result.

