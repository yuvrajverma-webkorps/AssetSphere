# AssetSphere: Application Structure, Data Flow, and Interview Guide

This guide explains the AssetSphere source code in plain language, but with enough detail to discuss it in an interview. It follows the files that are in this repository. If a feature or integration is not present in the code, this guide says so instead of assuming it exists.

> **One-sentence description:** AssetSphere is a Java 21 and Spring Boot web application. It is built as one deployable application, divided into business-focused Java packages, with a Thymeleaf and JavaScript interface, a MySQL database, JWT authentication, and Docker deployment files.

## 1. The big picture

The browser does not connect directly to Java classes or to MySQL. It sends an HTTP request to the Spring Boot application. Spring checks the request, runs the relevant Java code, and the repository layer reads or writes MySQL. The application then returns either an HTML page or JSON data.

```mermaid
flowchart LR
    Person[User in browser]
    Page[Thymeleaf HTML page]
    JS[Browser JavaScript]
    Security[JWT and Spring Security]
    Web[Spring MVC page controllers]
    API[REST API controllers]
    Service[Business services]
    Repo[Spring Data repositories]
    ORM[JPA and Hibernate]
    DB[(MySQL database)]
    Flyway[Flyway SQL migrations]

    Person --> Page
    Page --> JS
    Person --> Web
    JS -->|HTTP, usually JSON| Security
    Web --> Security
    Security --> API
    Security --> Web
    API --> Service
    API -. some simpler endpoints call directly .-> Repo
    Web --> Service
    Service --> Repo
    Repo --> ORM
    ORM --> DB
    Flyway --> DB
    API -->|JSON response| JS
    Web -->|HTML response or redirect| Person
    JS -->|updates page| Person
```

This picture describes the main route. One important detail: the code is **mostly layered**, but not every controller calls a service. Some read or simple endpoints use a repository directly. That is a real feature of this codebase, so it is better in an interview to describe it honestly than to claim every request follows a perfectly strict layer rule.

## 2. What each folder is for

### Top level of the project

| File or folder | What it does | Why it is here |
|---|---|---|
| `pom.xml` | Lists Java libraries, plugins, and build settings. | Maven uses it to compile, test, and package the application. |
| `src/main/java` | Main Java application source. | This is the code that runs in the application. |
| `src/main/resources` | Configuration, SQL migrations, web assets, and page templates. | These files are packaged alongside the Java application. |
| `src/test/java` | Automated tests. | Tests check selected business rules and API behavior. |
| `Dockerfile` | Instructions to build the application image. | It packages the compiled Java app into a container image. |
| `docker-compose.yml` | Describes the local app and MySQL containers, their network, ports, and persistent database volume. | One command can start the services together. |
| `Jenkinsfile` | Describes a Jenkins pipeline. | Jenkins can use it to automate build steps. A pipeline file alone does not mean Jenkins is currently running. |
| `.env.example` | Names and example shapes of environment settings. | It shows which settings are needed without being the private runtime settings file. |
| `.gitignore` | Tells Git which generated or private files to leave out. | Helps prevent build output and local secrets from being committed. |
| `README.md` | Project and setup notes. | It is the entry point for a developer opening the repository. |
| `*_EXPLAINED.md` and `PROJECT_STATUS.md` | Learning and project notes. | These are documentation; they do not run as part of the app. |
| `target/` | Maven build output, including the packaged JAR when built. | It is generated from source and is normally not committed. |

The actual `.env` file can contain credentials. Do not commit it or paste its contents into public chats. The application reads setting values from its environment; the source code does not need passwords written into Java files.

### Java source: `src/main/java/com/assetsphere`

`AssetSphereApplication.java` is the startup point. Spring Boot starts the embedded web server, discovers Spring-managed classes, creates their dependencies, configures database access, and enables the scheduled notification job. `@EnableScheduling` turns on scheduled methods such as the daily expiry check.

The code is grouped by business area (also called **package by feature**):

| Package | Main responsibility | Examples of the kinds of files inside |
|---|---|---|
| `admin` | Employees, departments, categories, roles, and vendors. | Entity classes, Spring Data repositories, and administration/vendor services. |
| `asset` | Asset records, asset status, allocation, history, and lifecycle rules. | `Asset`, `Allocation`, `AssetHistory`, repositories, `AssetService`, `LifecycleService`, and `AssetStatus`. |
| `api` | JSON endpoints used by browser JavaScript and other HTTP clients. | API controllers, response/error DTOs, and the asset request/response classes. |
| `audit` | Records selected successful changes. | `AuditAspect`, `AuditLog`, repository, and the `@Audited` annotation. |
| `catalog` | Configurable lookup/catalogue values. | `CatalogValue` and its repository. |
| `config` | Shared Spring configuration and asset lifecycle events. | `SecurityConfig`, error handling, and event publisher/event type. |
| `disposal` | Disposal request and approval workflow. | Disposal entity, repository, and service. |
| `financial` | Depreciation calculations/configuration. | `DepreciationService`. |
| `license` | Software licenses and assignment of license seats. | License and license-allocation entities, repositories, and service. |
| `maintenance` | Maintenance records and their workflow. | Maintenance entity, repository, and service. |
| `notifications` | In-app notification records and scheduled checks. | Notification entity, repository, and `NotificationService`. |
| `procurement` | Purchase requests, approval decisions, purchase orders, and receiving. | Request/order entities, repositories, and `ProcurementService`. |
| `security` | User accounts, login, password handling, JWTs, refresh tokens, and password resets. | Authentication services, JWT filter/service, token entities and repositories, registration form, and bootstrap administrator. |
| `web` | Routes that return HTML pages, redirects, or downloads. | Page controllers for the workspace, administration, assets, authentication, vendors, operations, and exports. |

This arrangement keeps related code close. For example, when following a maintenance feature, start in `maintenance`, then find the API or page controller that calls it. It is easier to navigate than putting every controller in one giant package and every entity in another giant package.

### Resources: `src/main/resources`

| Path | Purpose |
|---|---|
| `application.yml` | Spring settings: database connection, application port, Flyway, Hibernate validation, JWT settings, and other configurable values. Environment variables can override many defaults. |
| `db/migration/V1__...sql` through `V7__...sql` | Ordered Flyway database changes. These SQL files create or alter tables and constraints. |
| `templates/*.html` | Thymeleaf server-rendered pages such as login, workspace, assets, maintenance, licenses, procurement, reports, and administration. |
| `templates/fragments/nav.html` | Shared navigation markup reused by pages. |
| `static/css/*.css` | Browser styling. |
| `static/js/api.js` | Shared browser helper for API requests, JSON, CSRF, session refresh, errors, and downloads. |
| `static/js/app.js`, `static/js/workspace.js` | Browser behavior for the app and workspace. These scripts connect buttons/forms to HTTP requests and update the page. |

There is no React, Angular, Vue, or separate Node frontend build in this source tree. The pages use Thymeleaf HTML, CSS, and browser JavaScript. Spring Boot serves those resources from the same application origin as the API.

## 3. How the application starts

When the application starts, the main class calls `SpringApplication.run(...)`. Spring Boot then:

1. Loads settings from `application.yml` and environment variables.
2. Finds classes marked with annotations such as `@Controller`, `@RestController`, `@Service`, `@Component`, and `@Configuration`.
3. Creates the objects and connects their constructor dependencies. This is Spring's **dependency injection**.
4. Configures Spring MVC, security, the database connection, JPA, and Flyway.
5. Applies database migrations and checks that the entity mapping agrees with the resulting schema (`ddl-auto: validate`).
6. Runs `BootstrapAdmin`, a `CommandLineRunner`, which creates the configured first administrator if that username does not already exist.
7. Starts accepting HTTP requests on the configured application port, 8084 in the supplied Compose setup.
8. Enables the scheduled notification expiry check because scheduling is enabled in the main class.

The application should not be treated as ready just because its container started. MySQL must be ready and the app must finish startup. Compose waits for the MySQL health check before starting the app, and the health endpoint can be used to check application/database health.

## 4. Two ways a browser talks to the application

### A. Request an HTML page

The browser requests a route such as `/workspace`. A class in `web` marked `@Controller` handles it and returns a template name such as `workspace`. Spring/Thymeleaf turns that template into HTML and sends it back. The browser displays it.

### B. Request or change data

JavaScript calls an API route such as `/api/v1/assets`. Controllers in `api` are generally `@RestController` classes. They return data as JSON. The shared `static/js/api.js` helper builds the URL, sends the request, attaches browser security information when needed, reads the response, and turns failed HTTP responses into messages the page can show.

The HTML and API are served by the same application. For example, if the browser opened `http://localhost:8084/workspace`, JavaScript calls `http://localhost:8084/api/v1/...`. This is called **same origin**: same host, scheme, and port. It avoids needing a separate frontend server or cross-origin setup for the normal UI.

## 5. Follow a form submission all the way to MySQL

This example follows the real asset-create API path. It shows the general shape of a data change.

```mermaid
sequenceDiagram
    actor User
    participant Browser as HTML form and JavaScript
    participant Helper as static/js/api.js
    participant Filter as JWT and CSRF security
    participant Controller as AssetApiController
    participant Service as AssetService
    participant Repo as AssetRepository
    participant ORM as Hibernate/JPA
    participant DB as MySQL
    User->>Browser: Fill asset fields and submit
    Browser->>Helper: POST /api/v1/assets with JSON
    Helper->>Filter: HTTP request + auth cookie + CSRF header
    Filter->>Filter: Verify JWT, account, role permissions, CSRF
    Filter->>Controller: Continue if allowed
    Controller->>Controller: Validate AssetRequest and permission
    Controller->>Service: Convert request DTO to Asset; call save()
    Service->>Service: Check price, useful life, residual value, and status rules
    Service->>Repo: Save asset and history entry
    Repo->>ORM: JPA operation
    ORM->>DB: SQL INSERT/UPDATE inside transaction
    DB-->>ORM: Saved row and generated values
    ORM-->>Repo: Managed/saved entity
    Service->>Service: Publish in-process lifecycle event
    Service-->>Controller: Saved Asset
    Controller-->>Helper: 201 JSON response with AssetResponse
    Helper-->>Browser: Parsed data or readable error
    Browser-->>User: Show success and update/reload the asset list
```

The Java types in this path have different jobs:

1. **Form fields** are values typed by the user in the browser.
2. **`AssetRequest`** is the API input shape. It has validation rules and a conversion method to an `Asset` entity. A request object is safer and clearer than asking the browser to choose arbitrary database fields.
3. **`AssetApiController`** is the HTTP boundary. It receives JSON, asks Spring to validate it, checks the required permission, calls Java business logic, and chooses the HTTP status/response format.
4. **`AssetService`** applies business rules. It rejects invalid purchase price, useful life, and residual value. On creation it sets the starting status to `AVAILABLE`. On updates it prevents changing the status by editing the ordinary form; status changes must use the lifecycle transition route.
5. **`AssetRepository`** asks Spring Data JPA to perform persistence. The source defines the repository interface; Spring provides the implementation at runtime.
6. **JPA/Hibernate** maps Java fields to SQL columns and executes the database work.
7. **MySQL** stores the durable rows. Once committed, the asset survives an app restart because the database uses a persistent volume in Compose.
8. **`AssetResponse`** maps the entity to the output shape. The API wraps it in a standard `ApiResponse` so the browser receives a predictable JSON response.

The browser should not directly manipulate the database. It sends a request to the app; the app owns validation, permissions, business rules, and persistence.

## 6. Example: assigning an asset to an employee

An allocation is more than changing a label on the asset. The lifecycle service checks that:

- the employee exists and is active;
- the asset exists and is currently available; and
- there is no active allocation that would conflict.

When the checks pass, the service creates an allocation record, updates the asset status, and records the lifecycle history. Those writes run within a transaction where the method is annotated `@Transactional`. A transaction makes the related database changes commit together. If a business check or database write fails before commit, Spring rolls back the transaction instead of intentionally leaving half of the workflow saved.

The data model has an explicit asset foreign key for allocation/history. The employee identifier is stored as a value in the allocation in the current model; do not describe it as a database-enforced employee foreign key unless the migration actually defines one.

## 7. Example: purchase request becomes received assets

The procurement workflow demonstrates why business logic belongs in services:

1. A user submits a purchase request.
2. The request is saved with a workflow state.
3. An authorized approver makes a decision; invalid states or decisions are rejected by the service.
4. An approved request can become a purchase order.
5. When the order is received, the service checks that it is in an allowed state.
6. It calculates per-item cost from the estimated total and requested quantity, using decimal arithmetic and a two-decimal rounding rule.
7. It creates an asset for each received quantity, assigns generated tags, records asset history, and marks the request/order received.

This is a multi-step database operation, so `ProcurementService.receive` is transactional. The goal is that the app does not record the order as fully received while only creating part of the expected asset set.

## 8. Where the data is stored

The source contains these migration-created tables (some are introduced or changed by later migrations):

| Area | Tables visible in migrations | What they hold |
|---|---|---|
| Assets | `assets`, `asset_allocations`, `asset_history` | Asset details, current/previous assignments, and changes over time. |
| People/admin | `departments`, `employees`, `asset_categories`, `vendors`, `catalog_values` | Organization records and lookup/configuration values. |
| Maintenance/licenses | `maintenance_records`, `software_licenses`, `license_allocations` | Work scheduled/performed, license products, and assigned seats. |
| Buying/disposal | `purchase_requests`, `purchase_orders`, `asset_disposals` | Purchase and disposal workflow records. |
| Accounts/access | `users`, `user_roles`, `roles`, `role_permissions` | User identity, role membership, and permission names. |
| Security sessions | `refresh_tokens`, `password_reset_tokens` | Refresh and reset-token records tied to users. |
| Operations | `notifications`, `audit_logs`, `system_settings` | In-app alerts, selected audit records, and settings. |

The migrations define the exact columns, constraints, and foreign keys. Do not assume that every relationship is a foreign key: for example, some business identifiers are stored as plain values. The MySQL learning guide in this project explains the table relationships in more detail.

### How schema setup works

Flyway applies SQL files in version order: `V1`, then `V2`, and so on through the migrations in this repository. It records applied migration versions in its own schema-history table. On later starts it normally applies only migrations that have not been applied yet.

Hibernate is configured to **validate** the schema, not automatically invent or modify the production schema. This is useful because schema changes are reviewable SQL changes in Git. Developers can see when a table or column changes and can discuss how existing data is affected.

## 9. Login, JWT, roles, and browser protection

1. Login and registration routes are made available without an existing login so a user can start a session.
2. The security code checks the submitted credentials. Passwords are stored as BCrypt hashes, not as readable passwords.
3. On successful authentication, the application issues JWT/session-related tokens using its configured signing secret and expiration settings.
4. For the browser UI, the access token is carried in the `ASSETSPHERE_TOKEN` cookie. JavaScript does not need to read that HttpOnly authentication cookie.
5. For API clients, the filter also accepts an `Authorization: Bearer ...` header.
6. On a protected request, `JwtAuthenticationFilter` validates the token, finds the account, rejects inactive accounts, loads assigned roles and their permissions, then places the authenticated user and authorities into Spring Security's request context.
7. URL security requires authentication. Method-level `@PreAuthorize` checks narrower permissions such as `PERM_ASSET_WRITE` or a super-admin role.
8. Browser state-changing requests also use a CSRF token. `api.js` obtains the `XSRF-TOKEN` cookie/token and sends it in `X-XSRF-TOKEN` for POST/PUT/PATCH/DELETE requests. This helps defend against a different site tricking the logged-in browser into submitting an unwanted change.

The app uses stateless Spring Security sessions: it does not rely on a normal server-side HTTP session as the login state. However, the filter still checks the user and roles in the database on protected requests. This lets the app notice an inactive account or changed roles rather than trusting only old role text in a long-lived token.

The client helper tries a refresh flow after a 401 response for ordinary API calls. If refresh fails, it notifies the page that the session expired and asks the user to sign in again.

## 10. How the app's major business services communicate

There are two meanings of “service” that are easy to confuse:

- A Spring `@Service` such as `AssetService` is a Java object inside the application process.
- A microservice is a separately deployed application that talks over a network.

AssetSphere uses the first meaning. Its business areas mostly communicate through direct Java method calls and repository calls **inside one Spring Boot process**. The current checked configuration is a **modular monolith**, not a set of deployed microservices. This keeps local deployment and database transactions straightforward for a project of this size.

| From | To | How they communicate in this project |
|---|---|---|
| Browser page | Spring Boot | HTTP, normally port 8084. |
| JavaScript | REST controller | Same-origin HTTP calls to `/api/v1/...`; JSON is the normal data format. |
| Page controller | Service | Direct method call through Spring-injected Java objects. |
| REST controller | Service | Direct method call through Spring-injected Java objects. |
| Service | Repository | Direct Java method call. |
| Repository/Hibernate | MySQL | JDBC over TCP. Inside Compose, the database host name is `mysql` and its container port is `3306`. |
| Asset code | Spring event publisher | In-process `ApplicationEventPublisher` event. It is not a network queue. |
| Scheduled notification method | MySQL repositories | A timed method checks expiry data and stores in-app notification rows. |

The code defines an asset lifecycle event and publishes it. A repository-wide search found no `@EventListener` or other event consumer for that event in the current Java source. Therefore it is accurate to say the event is published as an extension point, but not accurate to say it currently drives a listener, Kafka message, or external integration.

The notification job is real: the app enables scheduling and checks warranties, AMC dates, license expiries, and upcoming maintenance daily at the configured time. It saves notifications in MySQL, using a deduplication key check so repeated scheduled runs do not normally create another copy for the same item/date. The source does not show an email/SMS provider delivering these notifications outside the app.

## 11. Ports, containers, and network path

```mermaid
flowchart LR
    Browser[Browser] -->|localhost:8084| Host[Windows or EC2 host]
    Host -->|published 8084:8084| App[AssetSphere app container\nSpring Boot listens on 8084]
    App -->|mysql:3306 on private Compose network| DB[MySQL container\nlistens on 3306]
    Host -. local developer database tools only .->|127.0.0.1:3009 to container 3306| DB
```

| Address/port | Meaning |
|---|---|
| `8084` on the host | Where the browser reaches the web app, because Compose publishes host port 8084 to app-container port 8084. |
| `8084` inside the app container | The Spring Boot HTTP listening port, set by `PORT`. |
| `mysql:3306` from the app container | The MySQL address used by the app. `mysql` is the Compose service name, resolved on the Compose network. The app should use the container port, not the host's port. |
| `127.0.0.1:3009` on the host | A host-only route to MySQL's container port 3306 for a local database client. It is bound to loopback in this Compose file. |

The colon order in a port mapping is **host port : container port**. Thus `3009:3306` means “connect to host port 3009, and Docker forwards the connection to MySQL port 3306 in the container.” It does not change the port MySQL itself listens on inside its container.

On EC2, a browser outside the instance also needs an allowed inbound rule in the AWS security group for the app port, plus any operating-system firewall rules. Publishing a Docker port does not by itself make an AWS firewall rule. The MySQL mapping is bound to `127.0.0.1`, so it is intended to be reachable from the EC2 host, not the public internet.

## 12. Design patterns and engineering ideas used

### 12.1 Modular monolith / package by feature

**What:** One deployable application, divided into business packages.

**Why:** Asset, maintenance, license, procurement, and security code is easier to find and change as a group. Keeping it in one process makes calls simple and transactions between related records possible without a network saga.

**What not to claim:** This is not a microservice architecture just because business modules have separate packages. A package cannot scale, deploy, or fail independently like a separate service.

### 12.2 Model–View–Controller (MVC)

**What:** Spring MVC routes a request to a controller. A page controller returns a view; an API controller returns data.

**Why:** HTTP routing and request/response details stay at the web boundary. Business rules can be called in Java services.

### 12.3 Layered architecture and Service Layer

**What:** Controllers handle HTTP, services handle business rules/workflows, repositories handle persistence.

**Why:** It keeps business decisions reusable and easier to test than putting every rule in a button handler or SQL method.

**Honest limit:** Some controller methods call repositories directly for simple reads or updates. The pattern is used, but it is not enforced for every endpoint.

### 12.4 Repository pattern

**What:** Interfaces such as `AssetRepository` extend Spring Data JPA. Spring creates the implementation at runtime.

**Why:** Feature code can call operations such as `findById`, `save`, or a declared search method without writing repetitive JDBC code in every service.

### 12.5 Dependency Injection / Inversion of Control

**What:** Spring creates controllers, services, repositories, and other beans, then supplies dependencies through constructors.

**Why:** Classes can depend on an abstraction/object supplied by Spring instead of manually constructing the whole object graph. Constructor injection also makes required dependencies visible.

### 12.6 DTOs and mapping

**What:** API input/output classes such as `AssetRequest` and `AssetResponse` separate the JSON contract from the internal entity.

**Why:** The browser should not be able to set every internal database field simply by sending JSON. Validation and mapping make allowed fields explicit.

**Honest limit:** This style is used in the asset API, while other endpoints use records, maps, or entities. It is not a single universal mapping framework.

### 12.7 Transaction / Unit of Work

**What:** Spring `@Transactional` groups a service method's database operations into a transaction.

**Why:** Allocation, procurement receive, and other multi-row workflows should succeed together or roll back together.

**Interview nuance:** Transactions protect database operations participating in that transaction. They do not automatically undo email or other external side effects. There is no verified external email/Kafka side effect in the current flows described here.

### 12.8 AOP audit interception

**What:** `AuditAspect` wraps selected service methods and REST controller methods. After a successful invocation, it records actor, action, resource type, and an identifier in `audit_logs`.

**Why:** Audit recording can be added without repeating the same logging code in each controller.

**Honest limit:** The aspect uses a list of method names for service mutations and HTTP verbs for API mutations. It records after the method succeeds, so failed requests are not automatically captured by this success-path logic. Authentication endpoints are intentionally excluded in some cases. Although an `@Audited` annotation exists, the aspect's visible pointcuts are based on `@Service`/`@RestController`, not on `@Audited`; do not say the annotation alone controls the audit behavior.

### 12.9 State-transition logic

**What:** `AssetService.transition` uses a `switch` over the old status and explicitly lists allowed next statuses.

**Why:** A status change must follow a legal lifecycle. For example, a normal asset edit cannot silently turn an allocated asset into disposed; a specific workflow action must be used.

**Honest limit:** This is state-machine-like business logic, but the project does not use a separate state-machine framework.

### 12.10 Optimistic concurrency control

**What:** `Asset` and `SoftwareLicense` have JPA `@Version` fields.

**Why:** If two requests read the same row and one saves an update first, the version lets persistence detect that another update happened. This can prevent a later stale write from silently replacing newer data.

### 12.11 Scheduled job and idempotent-ish notification check

**What:** A Spring scheduled method checks expiry windows daily. It derives a deduplication key from record ID and due date before saving an in-app notification.

**Why:** Alerts can be generated without a user opening a page, and the same daily scan should normally not create the same alert repeatedly.

**Honest limit:** The source shows an application-level “does this key exist?” check. Whether simultaneous app instances are protected from duplicates also depends on a database uniqueness constraint, which should be confirmed in the migration/entity before claiming a concurrency-proof guarantee. This is not a distributed scheduler or message queue.

## 13. Error handling: what the browser receives

When a request fails, the API error-handling classes translate common exceptions into HTTP responses. In broad terms:

- `400 Bad Request`: invalid or missing field/value, or other bad input.
- `401 Unauthorized`: no valid login/token.
- `403 Forbidden`: the user is signed in but does not have the required permission.
- `404 Not Found`: the requested record does not exist.
- `409 Conflict`: a workflow rule or database constraint prevents the change.
- `500 Internal Server Error`: an unexpected problem the application could not handle as a normal input/workflow error.

`api.js` reads JSON error messages when available and shows a plain message for the user. This is why a page can report “your account does not have permission” for a 403 instead of showing raw server stack details.

## 14. Testing: what exists and what that means

The repository includes unit tests for JWT/session behavior, asset services and lifecycle, maintenance, procurement, licenses, and depreciation, plus an API integration test. That gives coverage for important paths, but the presence of tests does **not** prove every button, every role, every edge case, or every production deployment scenario has been tested.

This guide was prepared by reading the source. No test suite or Docker command was run as part of writing it. To make a broad “all scenarios are covered” claim, the team would need to review the test cases and run the suite in the target environment.

## 15. What is not present or not verified

These points are important to explain accurately in an interview:

- **No separate microservices:** the current app is one Spring Boot process/JAR with feature packages.
- **No Kafka connection is configured in this project:** the asset event publisher is an in-process Spring event publisher, and no event listener was found in the Java source checked here.
- **No Redis service is configured in this project’s Compose file:** current persistence/session flows should not be described as Redis-backed.
- **No Nginx service is configured in this Compose file:** Spring Boot serves pages and API directly on port 8084.
- **No external notification delivery is demonstrated:** the scheduled checker saves in-app notifications to MySQL; the source reviewed does not show SMTP, SMS, or push-provider sending.
- **Not every controller uses a service layer or DTO:** some routes access repositories directly, and API shapes are not uniform across every module.
- **No claim that all UI buttons have been exhaustively tested:** source files and available tests are not equivalent to a full browser end-to-end test of every role and action.

These are not reasons the application cannot work. They are boundaries of what the checked source actually contains.

## 16. Interview questions and simple, accurate answers

### “Explain the architecture in one minute.”

> “AssetSphere is a Java 21 Spring Boot modular monolith. The browser gets Thymeleaf pages from Spring MVC, and browser JavaScript calls same-origin REST APIs for data. Security is handled by Spring Security with JWT authentication, role/permission checks, and CSRF protection for browser changes. Controllers handle HTTP, business services enforce workflows, and Spring Data JPA repositories persist to MySQL. Flyway applies ordered SQL migrations, while Hibernate validates that the Java mappings match the schema. Docker Compose runs the app and MySQL; the app is published on 8084, and inside the Compose network it reaches MySQL at `mysql:3306`.”

### “Why did you use a monolith instead of microservices?”

> “The business modules need to work together, and one deployable application keeps development, transactions, and operations simpler. The code is still organized by feature, so a module can be separated later if scale or team boundaries justify it. I would not call the current packages independent microservices because they do not deploy or communicate independently.”

### “What happens when I submit the asset form?”

> “The browser JavaScript sends JSON to the asset API. The security filter checks the login token and browser CSRF token. The controller validates the request and permission, then calls the asset service. The service applies business rules and saves the asset and history through a repository. JPA turns that into SQL for MySQL. The controller maps the saved entity into a response DTO, returns JSON, and the browser updates the page.”

### “Why not let JavaScript save directly to MySQL?”

> “A browser should never have database credentials. The backend must enforce permissions and business rules so a user cannot bypass the UI and submit an invalid or unauthorized change. Keeping database access on the server also protects the schema and credentials.”

### “What does each layer do?”

> “The controller speaks HTTP, the service owns business rules and multi-step workflows, the repository provides data access, and JPA/Hibernate maps Java objects to database rows. Some simple endpoints in this code call repositories directly, so the layering is mostly used rather than absolute.”

### “What is dependency injection?”

> “Spring creates the services, controllers, and repositories and gives each class the dependencies it needs through its constructor. That avoids manually building the whole object graph and makes required dependencies easy to see.”

### “How do you stop an invalid status change?”

> “Ordinary asset editing does not allow the status to be changed. The lifecycle service checks the current status and explicitly allows or rejects the requested next status. It writes the history entry in the same transactional workflow.”

### “How do you prevent half-finished allocations or purchase receiving?”

> “The multi-record service methods use Spring transactions. The related database writes commit together; if one operation fails before commit, the transaction is rolled back. This protects the database workflow, though it cannot roll back a separate external service call.”

### “How are user roles checked?”

> “The JWT filter identifies the account, confirms it is active, loads the user's roles and permissions, and puts them into Spring Security's context. The URL must be authenticated, and method-level `@PreAuthorize` checks the permission for the specific operation.”

### “Why do you need CSRF if you use JWT?”

> “The browser sends the JWT in a cookie automatically. A malicious site can sometimes cause a browser to send cookies with a request, so state-changing browser requests also need a CSRF token. The JavaScript helper sends the matching token in a header. Bearer-token clients use a different transport and the security configuration treats them separately.”

### “What is the difference between port 3009 and 3306?”

> “3306 is MySQL's port inside the database container. 3009 is the host-side port forwarded to it for local tools. The application container connects to the Compose service name `mysql` on 3306. The browser reaches the app on host port 8084.”

### “How does Flyway relate to Hibernate?”

> “Flyway changes the schema using versioned SQL files. Hibernate maps Java entities to that schema and is set to validate the mapping. Flyway is responsible for applying the changes; Hibernate checks that the expected schema is there.”

### “What happens if MySQL is down?”

> “The app cannot complete operations that need persistence. Compose waits for the MySQL health check before starting the app, and the health endpoint reports application/database health. The right recovery is to inspect the database container and its logs/health, not to assume the web page itself proves the database is ready.”

### “What does the audit aspect do?”

> “It intercepts selected successful service mutations and API writes, then saves an audit row with the actor, action, resource type, and identifier. It avoids duplicating service audit for API requests. It is not a complete record of every failed request or every read.”

### “Does the app use Kafka or Redis?”

> “The checked project configuration does not show Kafka or Redis services or clients. Asset lifecycle events use Spring's in-process event publisher, and there was no event listener found in the Java source. MySQL stores the persistent app data and notifications.”

### “How would you scale this later?”

> “First I would measure the bottleneck. I could add app instances behind a load balancer, tune database indexes and queries, and separate slow background work. If a module needed independent deployment or scaling, I could extract it behind a stable API or message contract. For multiple app instances, I would also revisit scheduled-job coordination and notification deduplication so each instance does not run the same job independently.”

### “What is one honest limitation you would mention?”

> “The application is a modular monolith with some direct repository access in controllers. I would gradually move business operations behind services and standardize API DTOs where that improves testability. I would also add browser end-to-end coverage for critical role-specific flows before claiming every UI action is verified.”

## 17. A way to remember the whole flow

Remember this sentence:

> **Page → JavaScript → security → controller → service → repository → JPA → MySQL → response back to the page.**

For an HTML navigation, the controller can return a Thymeleaf page directly. For a form/data operation, JavaScript calls the REST API and receives JSON. Authentication and permission checks happen before protected business actions. Migrations define the database structure; transactions protect multi-row workflows; history and audit records help explain important changes later.

## 18. Source files and official learning references

The main source files used for this explanation include:

- `src/main/java/com/assetsphere/AssetSphereApplication.java`
- `src/main/java/com/assetsphere/config/SecurityConfig.java`
- `src/main/java/com/assetsphere/security/JwtAuthenticationFilter.java`
- `src/main/java/com/assetsphere/api/asset/AssetApiController.java`
- `src/main/java/com/assetsphere/api/asset/AssetRequest.java` and `AssetResponse.java`
- `src/main/java/com/assetsphere/asset/AssetService.java` and `LifecycleService.java`
- `src/main/java/com/assetsphere/audit/AuditAspect.java`
- `src/main/java/com/assetsphere/notifications/NotificationService.java`
- `src/main/resources/application.yml`
- `src/main/resources/db/migration/`
- `src/main/resources/static/js/api.js`
- `docker-compose.yml` and `Dockerfile`

Official references for the framework ideas:

- [Spring MVC request mapping](https://docs.spring.io/spring/reference/7.0/web/webmvc/mvc-controller/ann-requestmapping.html)
- [Spring Data repository concepts](https://docs.spring.io/spring-data/jpa/reference/repositories/core-concepts.html)
- [Spring transaction management](https://docs.spring.io/spring-framework/reference/data-access/transaction.html)
- [Spring application events](https://docs.spring.io/spring-framework/reference/core/beans/context-introduction.html#context-functionality-events)

