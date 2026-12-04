# AssetSphere MySQL Database — A Very Simple, Detailed Guide

**Company:** Webkorps  
**Application:** AssetSphere  
**Who this guide is for:** Someone who wants to understand the database and has not studied databases or migrations before.

This guide is based on the AssetSphere Java source code, SQL migration files, and Docker configuration. It explains what MySQL stores, what each table is for, how tables connect, and how the application changes its database safely as the project grows.

**Important limit:** I inspected the project files. I did not connect to or inspect the live MySQL database on your computer or EC2. This guide describes what the source code is set up to create, not the exact rows currently in your running database.

## 1. What is MySQL?

MySQL is a database program. AssetSphere uses it as a long-term filing system for records such as assets, employees, purchase requests, and user accounts.

The Java application asks MySQL to save or find records. MySQL keeps the records on disk, so they can still be there after the Java application is stopped and started again.

A database contains **tables**. A table is like a spreadsheet:

- a **row** is one record, such as one laptop or one employee;
- a **column** is one fact about that record, such as its name or purchase date;
- a **key** identifies a row or connects it to another row.

### Why AssetSphere uses MySQL

The project explicitly uses MySQL: the Java database address starts with the MySQL connection format, Maven includes the MySQL JDBC driver, the SQL migrations use MySQL-compatible syntax, and Docker Compose runs the MySQL 8.4 image.

That choice fits this app because asset records, employees, departments, assignments, purchase orders, and users are related records. MySQL can save them in tables, enforce the foreign-key links that the project declares, and group several related changes in a transaction. The Java team also gets a standard connector and a database container that is easy to run with the app.

This is the project's configured choice, not proof that MySQL is the only database that could work. Another database would need its own driver and likely adjustments to SQL syntax, column types, and migration files.

## 2. How the Java application reaches MySQL

The Java code does not normally send SQL from a screen directly. The request travels through layers:

~~~mermaid
flowchart LR
    U[Person using browser] --> F[AssetSphere page]
    F --> C[Java API controller]
    C --> S[Java service: business rules]
    S --> R[Spring Data repository]
    R --> J[Hibernate / JPA: Java objects to SQL]
    J --> M[(MySQL database)]
    M --> J --> R --> S --> C --> F --> U
    V[Flyway migration files] -->|create or update structure and selected seed records| M
    E[Java entity classes] -->|Hibernate validate checks mapping| J
~~~

In simple words:

1. A page asks Java to read or change something.
2. A controller receives the request.
3. A service applies the application's rules.
4. A repository asks the database to read or save a row.
5. Hibernate/JPA translates between Java objects and database rows.
6. MySQL returns the result.

An **entity** is a Java class that represents a saved record type. For example, the Java Asset class represents rows in the assets table. A **repository** is the Java helper used to find, save, or delete those records.

## 3. What is a database migration?

A **database migration** is a saved, numbered instruction for changing a database in a known order.

For example, an early version of an app may only store an asset's name and tag. Later, the app may need to store warranty and depreciation details. A migration can add those new columns while leaving existing asset rows in place.

Think of it like updating a building while people still use it:

- A **schema migration** changes the rooms, doors, or signs: tables, columns, indexes, or keys.
- A **data migration** changes the things inside: it inserts new reference records, corrects old values, or moves data into a new shape.

People also use the word “migration” to mean copying a database from one server to another. **That is not what these SQL files do.** They change the structure and some records inside whichever database the application connects to. They do not copy your local database contents to EC2.

### Why AssetSphere uses migrations

AssetSphere has more than one environment, such as a local computer and an EC2 server. If each database were changed manually, the environments could slowly become different. The same migration files give each database the same steps in the same order.

The project uses **Flyway** for this. Flyway finds numbered SQL files, checks which ones have already run, and applies the remaining ones. Its history table records migration versions and checksums; a checksum helps detect if an old migration file was unexpectedly edited. [Flyway's versioned migration guide](https://documentation.red-gate.com/fd/versioned-migrations-273973333.html) explains this process.

The project has Flyway enabled in **src/main/resources/application.yml**, and includes Flyway's core and MySQL dependencies in **pom.xml**. The SQL files are in **src/main/resources/db/migration/**.

### The migration files in this project

| File | What it does |
|---|---|
| V1__initial_schema.sql | Creates the first main tables: assets, employees, departments, user accounts, and initial operational records |
| V2__sample_data.sql | Inserts starter asset and department records |
| V3__business_modules.sql | Adds more fields, creates roles and permission records, and adds purchase order, asset category, and license assignment tables |
| V4__vendors.sql | Creates the vendor register |
| V5__catalog_values.sql | Creates a flexible catalog table for named lists such as brands, models, designations, and locations |
| V6__auth_sessions.sql | Creates refresh-session and password-reset token tables |
| V7__auth_token_string_types.sql | Changes token ID and user ID columns from fixed-width CHAR to VARCHAR, then restores the user foreign keys |

V2 and part of V3 are **data migrations** as well as schema history: they insert starter records and built-in role/permission records. V7 changes column types; it does not copy data between servers.

Flyway normally creates an additional internal table named **flyway_schema_history**. It records which migration versions ran. It is not an AssetSphere business table. [Flyway explains its schema history table here](https://documentation.red-gate.com/flyway/flyway-concepts/migrations/flyway-schema-history-table).

### Important rule for future changes

Once a numbered migration has run in an environment that matters, do not edit that old file to change what it says. Add the next file instead, for example V8__add_asset_owner.sql. Different databases may already have recorded different checksums for the old file. Flyway's versioned migration guidance recommends creating a new migration and moving forward.

## 4. Flyway and Hibernate have different jobs

The project uses both Flyway and Hibernate/JPA:

- **Flyway changes the database structure** by running the SQL files.
- **Hibernate/JPA maps Java entity classes to database tables** and performs normal reads and writes.
- The project sets Hibernate ddl-auto to **validate**. That tells Hibernate to check the expected entity-to-table mapping when the app starts. It is not set to automatically create or update the schema.

This means Flyway is the written change history, while Hibernate checks that the Java code can use the resulting tables. Spring Boot documents its SQL database and JPA configuration in the [Spring Boot SQL databases guide](https://docs.spring.io/spring-boot/3.5/reference/data/sql.html).

If a migration is missing or the Java mapping expects a required column that is not present, startup can fail when the database is checked. Do not “fix” such a problem by deleting database files or changing old migrations without understanding the data impact.

## 5. MySQL connection settings in AssetSphere

The Java code reads connection settings from configuration and environment variables so a password does not need to be written into Java source code.

- The default local JDBC address in application.yml uses database name **assetsphere** and port **3009**.
- In Docker Compose, the MySQL container listens on its internal port **3306**; the computer's port **3009** is mapped to it.
- The app container connects to the MySQL service by its Compose name, **mysql**, on port **3306**. Containers use the private Compose network, so the app does not use localhost:3009 to reach the database container.
- The database username and password come from environment settings. This guide intentionally does not repeat password values.
- The Compose file stores MySQL data in the named volume **mysql_data**. That volume keeps the database files outside the short-lived app container.

The app is configured for UTC timestamps. The Docker Compose database name and credentials are also provided through environment settings.

### Why these two port numbers?

3306 is the port MySQL listens on inside its container. 3009 is the host computer's chosen door to that container. This lets the project avoid a conflict if another MySQL server already uses host port 3306.

~~~text
Your computer, port 3009  ->  MySQL container, port 3306
AssetSphere container      ->  mysql service, port 3306
~~~

## 6. How to read the table descriptions

In the table lists below:

- **id** is the row's identity.
- **PK** means primary key: a value that identifies one row.
- **FK** means foreign key: a database-enforced pointer to a row in another table.
- **UNIQUE** means MySQL will reject a duplicate value, or duplicate combination where noted.
- **NULL** means a value may be left blank; **NOT NULL** means it must be supplied.
- **AUTO_INCREMENT** means MySQL chooses the next numeric ID automatically.

A foreign key helps MySQL prevent a child row from pointing to a parent row that does not exist. MySQL also requires indexes for foreign-key checks. [MySQL's foreign-key guide](https://dev.mysql.com/doc/refman/8.4/en/constraint-foreign-key.html) explains this protection.

## 7. All business tables created by the migrations

The numbered migrations create **23 AssetSphere tables**. Of these, 20 have Java entity classes. Two more are JPA collection/join tables used by user roles and role permissions. One, system_settings, is created by SQL but no Java entity or reader/writer for it was found in the source.

### Assets and the asset lifecycle

#### assets — the equipment register

One row is one physical asset.

Columns: id (PK); version; asset_tag (unique); name; category; brand; model; serial_number; vendor; location; purchase_date; purchase_price; status; warranty_end; created_at; useful_life_years; residual_value; amc_provider; amc_contract; amc_end.

The last five fields for depreciation and AMC coverage were added after the first schema. version supports optimistic locking: if two users edit the same asset at once, the application can detect that one copy may be out of date instead of silently overwriting a newer change.

The asset status values in Java are AVAILABLE, ALLOCATED, UNDER_MAINTENANCE, DAMAGED, LOST, RETIRED, and DISPOSED. Java stores the enum name as readable text in the status column. It is not a separate MySQL enum table.

#### asset_allocations — who has what asset

One row records an assignment and its return details.

Columns: id (PK); asset_id (FK to assets.id); employee_name; employee_id; allocation_date; expected_return_date; actual_return_date; return_condition; remarks; active; acknowledged; created_at.

This table keeps the assignment record after an item is returned. The employee_id and employee_name fields are text snapshots; they are **not** foreign keys to employees.

#### asset_history — important changes to an asset

Columns: id (PK); asset_id (FK to assets.id); action; details; actor; occurred_at.

This is a history trail such as asset created, edited, assigned, returned, or status changed. The actor is stored as text, not as a foreign key to users.

#### asset_categories — named asset categories

Columns: id (PK); name (unique); description; active.

This is a dedicated category list. However, assets.category is currently a text column without a foreign key to asset_categories. The Java code can use the category list, but MySQL itself does not force every asset's category text to match a category row.

#### maintenance_records — service work on equipment

Columns: id (PK); asset_id (FK to assets.id); maintenance_type; description; service_provider; cost; scheduled_date; completed_date; status.

The asset relationship is enforced by MySQL. The service provider is text; it is not a foreign key to vendors.

#### asset_disposals — disposal requests and decisions

Columns: id (PK); asset_id (FK to assets.id); reason; method; disposal_date; recovery_value; status; approved_by.

The asset link is enforced. The approver is recorded as text, rather than as a linked user row.

#### software_licenses — purchased software seats

Columns: id (PK); version; software_name; vendor; license_key_ref; total_seats; used_seats; expiry_date.

The version column supports optimistic locking. license_key_ref is a reference field; the schema does not call it a foreign key to a separate secrets table. vendor is text, not a foreign key to vendors.

#### license_allocations — who uses a license seat

Columns: id (PK); license_id (FK to software_licenses.id); employee_name; employee_id; assigned_on; released_on.

The database enforces that the license exists. It does not enforce that employee_id matches an employees row.

### People and access

#### departments — company departments

Columns: id (PK); name (unique); created_at; description; active.

The description and active flag were added in V3.

#### employees — employee profiles

Columns: id (PK); employee_number (unique); full_name; email (unique when present); department_id (FK to departments.id, may be empty); active; designation.

The employee's department is a real foreign-key relationship. Designation is text, not a separate designation ID.

#### users — sign-in accounts

Columns: id (UUID-style text, PK); username (unique); email (unique); password_hash; active; created_at.

The database stores a password hash, not the person's original password. User role names are stored separately in user_roles.

#### user_roles — roles granted to accounts

Columns: user_id (FK to users.id); role_name (FK to roles.name); composite primary key (user_id, role_name).

This join table allows a user to have more than one role and a role to be assigned to more than one user. In Java it is represented as the UserAccount.roles set, not as a direct ManyToMany class relationship.

#### roles — named access profiles

Columns: name (PK); description.

V3 seeds these built-in roles: SUPER_ADMIN, IT_ADMIN, ASSET_MANAGER, IT_SUPPORT, FINANCE_ADMIN, and EMPLOYEE.

#### role_permissions — what each role may do

Columns: role_name (FK to roles.name); permission_name; composite primary key (role_name, permission_name).

For example, V3 gives the super administrator * meaning broad access in application logic. It also seeds named permissions such as ASSET_READ, ASSET_WRITE, ALLOCATION_WRITE, EMPLOYEE_ADMIN, MAINTENANCE_WRITE, LICENSE_ADMIN, PROCUREMENT_REQUEST, FINANCE_APPROVE, REPORT_READ, and DEPRECIATION_ADMIN.

The permission names are strings, not separate rows in a permissions table.

### Buying and supplier records

#### purchase_requests — requests to buy things

Columns: id (PK); requested_by; vendor; description; quantity; estimated_cost; status; created_at; approved_by; approved_at.

The requester, vendor, and approver are text values. This table does not have foreign keys to users or vendors.

#### purchase_orders — approved orders

Columns: id (PK); request_id (unique FK to purchase_requests.id); order_number (unique); vendor; status; ordered_at; received_at.

The unique request_id means a purchase request can have at most one purchase order in this schema. When Java receives an approved order, it creates one asset row for each requested item and adds an asset-history row for each one. There is no purchase_order_id column in assets.

### What happens to a purchase when it is received

This is an example of why the Java service is needed as well as the tables:

1. Java confirms that the request was approved.
2. It divides the estimated total cost by the requested quantity to calculate a per-item price, rounding to two decimal places.
3. It creates one row in assets for each item. The generated tags are based on the purchase request ID and item number.
4. It adds a matching PURCHASE_RECEIVED row to asset_history for each new asset.
5. It marks the request and its purchase order as received.

The Java method wraps these database changes in a transaction. A transaction is an all-or-nothing group of changes: if an error happens before it completes, the database can roll the group's changes back so it does not keep only half of the receiving operation.

#### vendors — suppliers and service providers

Columns: id (PK); name (unique); contact_name; email; phone; address; active.

Vendor details are saved here, but other tables currently store a vendor name as text instead of pointing to this table with a foreign key.

### Notifications, audit, and settings

#### notifications — reminders shown to users

Columns: id (PK); recipient; message; read_flag; created_at; dedup_key (unique when supplied).

The dedup_key was added in V3 to help avoid inserting the same generated reminder more than once. The recipient is text, not a foreign key to users.

#### audit_logs — record of selected actions

Columns: id (PK); username; action; entity_type; entity_id; created_at.

Audit entries record names and IDs as text. The log is not connected by foreign keys to every table it describes. This lets the log keep a record even if an application record later changes.

#### system_settings — key/value settings table

Columns: setting_key (PK); setting_value.

The V1 migration creates this table. I did not find a Java entity, repository, or code reference that reads or writes it. It exists in the migration schema, but its active use is **not verifiable from the current Java source**.

### Flexible lists and login sessions

#### catalog_values — reusable named lists

Columns: id (PK); catalog_type; name; description; active; created_at; updated_at.

The pair (catalog_type, name) is unique. A type can distinguish lists such as brand, asset model, designation, or location. The type and name are plain text; other tables do not have foreign keys to this table.

There are two category/list ideas in the current schema: the dedicated asset_categories table and this general catalog_values table. Neither is connected to assets.category, assets.brand, assets.model, or assets.location with a database foreign key.

#### refresh_tokens — long-lived sign-in session records

Columns: id (PK); user_id (FK to users.id); token_hash (unique); expires_at; revoked_at; replaced_by_hash; created_at.

The table stores the hash of a refresh token, not the raw token. A row can be revoked or replaced when a session is refreshed or signed out.

#### password_reset_tokens — password reset requests

Columns: id (PK); user_id (FK to users.id); token_hash (unique); expires_at; used_at; created_at.

The reset token hash is stored rather than the raw reset token. Expiration and used time help prevent an old reset link from being reused.

## 8. The real table relationships

Here are the database-enforced relationships written in the migrations:

~~~mermaid
erDiagram
    DEPARTMENTS ||--o{ EMPLOYEES : department_id
    ASSETS ||--o{ ASSET_ALLOCATIONS : asset_id
    ASSETS ||--o{ ASSET_HISTORY : asset_id
    ASSETS ||--o{ MAINTENANCE_RECORDS : asset_id
    ASSETS ||--o{ ASSET_DISPOSALS : asset_id
    SOFTWARE_LICENSES ||--o{ LICENSE_ALLOCATIONS : license_id
    PURCHASE_REQUESTS ||--o| PURCHASE_ORDERS : request_id_is_unique
    USERS ||--o{ USER_ROLES : user_id
    ROLES ||--o{ USER_ROLES : role_name
    ROLES ||--o{ ROLE_PERMISSIONS : role_name
    USERS ||--o{ REFRESH_TOKENS : user_id
    USERS ||--o{ PASSWORD_RESET_TOKENS : user_id
~~~

The notation means “one parent row may have zero or many child rows.” For example, one asset can have multiple allocation and history records. MySQL rejects a child row whose foreign key points to a missing parent. Foreign keys are defined on the child table, and MySQL uses indexes to check them efficiently. [MySQL documents foreign keys here](https://dev.mysql.com/doc/refman/8.4/en/create-table-foreign-keys.html).

The purchase order edge is one-to-zero-or-one because purchase_orders.request_id is marked UNIQUE: an individual request cannot have two order rows.

## 9. Links that look like relationships but are not database foreign keys

This difference matters. A value can look like an ID or a name and still be only ordinary text.

| Values that appear related | What the schema actually enforces |
|---|---|
| assets.category and asset_categories.name | No foreign key; the asset stores category text |
| assets.brand, assets.model, assets.location and catalog_values | No foreign key |
| Asset, license, purchase request, and order vendor fields and vendors | Vendor values are text, not vendor IDs |
| asset_allocations.employee_id and license_allocations.employee_id and employees.employee_number | No foreign key |
| users.email and employees.email | Both can be unique, and Java looks up employee by email, but there is no database foreign key between them |
| requested_by, approved_by, actor, username, recipient text fields and users | No foreign key |
| maintenance_records.service_provider and vendors | Text only |

The application may check some of these values in Java before saving. That is different from a MySQL constraint: a direct SQL insert could still store a name or ID that has no matching row. MySQL foreign keys protect only the links actually listed in the previous section.

There are also relationship fields in Java such as assetId and departmentId, but many are plain numeric fields rather than Java object references like ManyToOne. The SQL foreign key still protects the relationship where one is declared; the Java code often passes IDs around explicitly.

## 10. Keys, uniqueness, and indexes in everyday language

### Primary keys

Every main record needs a reliable identity. Most business tables use an auto-numbering BIGINT ID. Users and login-token records use UUID-shaped string IDs. Role names are their own primary keys.

### Unique rules

The schema prevents duplicates for important values:

- asset tag;
- employee number;
- department name;
- category name;
- vendor name;
- username and user email;
- role name;
- purchase order number;
- a purchase request's order link;
- one catalog name per catalog type;
- a notification deduplication key when present;
- refresh-token and reset-token hashes.

Java may check a duplicate before saving to give the user a friendly message. The database's unique rule is the final protection if two requests arrive nearly at the same time.

### Indexes

An index is like the index at the back of a book: it helps MySQL find rows without examining every row. The migrations explicitly add indexes for asset status, active allocations by asset, asset history by asset and time, active catalog values by type, and token rows by user. Primary keys and unique fields also have indexes.

Indexes make some searches faster, but they use storage and must be updated when data changes. An index is not the same as a uniqueness rule unless it is specifically a unique index.

## 11. How common MySQL data types are used here

- **BIGINT:** large numeric row IDs and related numeric IDs.
- **VARCHAR:** text with a chosen maximum length, such as usernames, tags, statuses, and descriptions.
- **TEXT:** longer free-form notes.
- **DATE:** a calendar date, such as purchase date or warranty end.
- **TIMESTAMP(6):** a moment in time with fractional seconds, such as created or approved time.
- **DECIMAL(12,2):** exact money amounts with two digits after the decimal point. This is suitable for prices and costs because decimal money should not be stored as approximate floating-point math.
- **BOOLEAN:** true/false flags such as active, read, or acknowledged.
- **AUTO_INCREMENT:** MySQL chooses a new numeric ID when a record is inserted.

The code uses UTC for stored timestamps. Calendar dates such as a purchase date have no time-of-day component.

## 12. Statuses and other values that are stored as text

The asset status is a Java enum and is stored as its text name. That is why the database column is a VARCHAR, and asset records contain words like AVAILABLE rather than an internal number.

Other workflow states—such as maintenance, purchase, purchase order, and disposal status—are primarily Java strings with starting values such as SCHEDULED, PENDING, or ORDERED. There is no separate status lookup table for each workflow. This is simple to read, but the Java code must use consistent spelling and check allowed transitions.

When a stored enum name is changed in Java, existing rows may need a new migration or a compatibility plan. A database value is real saved data; changing the Java label does not automatically rename old rows.

## 13. How starter records and the administrator are created

These are two different processes:

### Flyway seed rows

- V2 inserts starter assets and departments.
- V3 inserts the built-in roles and their initial permission names.

These are migration records. A new database receives them when Flyway runs those versions. An already-migrated database does not re-run a successful version just because the application restarts.

### Bootstrap administrator

Separately, the Java BootstrapAdmin startup component checks whether the configured administrator username already exists. If not, it creates a user account with the configured administrator roles. The password is passed through the Java password encoder before being stored in users.password_hash; it is not inserted as plain text by a SQL seed migration.

The exact current user rows depend on the environment settings and database contents, which I did not inspect.

## 14. What happens when you start the application

Based on the project configuration, the intended database startup order is:

1. Spring Boot reads the MySQL address and credentials from configuration.
2. The app connects to the assetsphere MySQL database.
3. Flyway checks flyway_schema_history.
4. Flyway applies any pending versions from src/main/resources/db/migration, in version order.
5. Hibernate checks the Java entity mappings against the available tables because ddl-auto is set to validate.
6. Spring Data creates repository helpers for normal application requests.
7. The bootstrap-admin component creates the configured administrator only if that username is not already present.

The migration files are the source of the intended table structure. The flyway_schema_history table is the record of which migration steps this particular database has already received.

## 15. What the database does not do automatically

- Flyway does not copy all local database rows to EC2.
- ddl-auto: validate does not make missing application tables for you.
- A foreign key does not exist just because two columns have similar names. It must be declared in the migration.
- A database volume is not a backup. The Compose volume preserves data across ordinary container replacement, but it does not provide an independent backup if the disk is lost or the volume is deleted.
- Schema migrations do not automatically reverse themselves. The listed files do not include paired undo migrations.
- A successful source inspection cannot prove which migration versions have run in a real database. Only that database's Flyway history can confirm it.

## 16. Where to look in the project

| If you want to understand... | Open... |
|---|---|
| Database name, connection defaults, Flyway enabled, Hibernate validation | src/main/resources/application.yml |
| Tables and first version of columns | src/main/resources/db/migration/V1__initial_schema.sql |
| Starter records | src/main/resources/db/migration/V2__sample_data.sql |
| New fields, built-in roles, permission seed data, extra tables | src/main/resources/db/migration/V3__business_modules.sql |
| Later table changes | src/main/resources/db/migration/V4__vendors.sql through V7__auth_token_string_types.sql |
| Java representation for a table | The matching class, such as asset/Asset.java or admin/Employee.java |
| Queries and save operations | A matching repository, such as asset/AssetRepository.java |
| Business rules before save | A matching service, such as asset/LifecycleService.java |
| MySQL container and persistent volume | docker-compose.yml |
| Database driver and Flyway libraries | pom.xml |

## 17. What I verified and what I did not

Verified from source:

- The project uses MySQL Connector/J, Spring Data JPA, Hibernate/JPA, and Flyway.
- Flyway is enabled; migrations V1 through V7 are present.
- Hibernate is configured to validate schema mappings rather than create/update the schema.
- The migrations define 23 application tables, plus Flyway's own schema-history table at runtime.
- The foreign keys and intentional non-foreign-key links described in this guide are present in the SQL.
- Docker Compose stores MySQL data in the mysql_data named volume and maps host port 3009 to container port 3306.
- The Java sources include repositories/entities for the main business tables; system_settings is not referenced by a Java entity or repository in the checked source.

Not verified:

- The current contents or size of your local MySQL database or EC2 database.
- Whether all seven migrations have successfully run in each environment.
- Whether any production-only schema changes were made manually outside these source files.
- A backup and restore process; none is defined by the checked Compose or Java source.

## 18. Read-only examples for checking a database

These are examples of questions you could ask MySQL later. They are read-only and do not change records:

~~~sql
SHOW TABLES;
~~~

To see which Flyway versions this particular database says were applied:

~~~sql
SELECT installed_rank, version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;
~~~

To list real foreign keys in the currently selected database:

~~~sql
SELECT TABLE_NAME, COLUMN_NAME, CONSTRAINT_NAME,
       REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME
FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE
WHERE TABLE_SCHEMA = DATABASE()
  AND REFERENCED_TABLE_NAME IS NOT NULL
ORDER BY TABLE_NAME, COLUMN_NAME;
~~~

The results would tell you about a live database. The project files alone cannot tell us whether a particular local or EC2 database has completed every migration.

## 19. Small glossary

- **Database:** a saved collection of related tables.
- **Table:** a named collection of rows, like a spreadsheet for one type of record.
- **Row:** one saved record.
- **Column:** one fact saved for every record of that table.
- **Primary key:** the main ID for a row.
- **Foreign key:** a database-checked link from one table to another.
- **Unique:** a rule that stops a value or combination from being duplicated.
- **Index:** a lookup aid that can speed up searches.
- **Schema:** the design of a database: tables, columns, keys, and rules.
- **Migration:** a numbered instruction that changes a database in a repeatable way.
- **Seed data:** starter records inserted to give a new database initial values.
- **JPA/Hibernate:** Java tools that map Java classes to database rows and help read/write them.
- **Repository:** a Java interface that provides common database operations.
- **UTC:** a worldwide reference time used here to keep stored timestamps consistent.

## 20. Official learning references

- [Flyway: Versioned migrations](https://documentation.red-gate.com/fd/versioned-migrations-273973333.html)
- [Flyway: Schema history table](https://documentation.red-gate.com/flyway/flyway-concepts/migrations/flyway-schema-history-table)
- [MySQL 8.4: Foreign-key constraints](https://dev.mysql.com/doc/refman/8.4/en/constraint-foreign-key.html)
- [Spring Boot 3.5: SQL databases and JPA](https://docs.spring.io/spring-boot/3.5/reference/data/sql.html)
