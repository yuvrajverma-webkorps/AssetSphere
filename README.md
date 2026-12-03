# Webkorps AssetSphere

AssetSphere is Webkorps' asset and equipment management application. It uses Java 21, Spring Boot, Thymeleaf, Spring Security with JWT, MySQL, Flyway and a modular monolith. Database business rules run through Spring services; the JSON API is under `/api/v1` and returns a consistent success/error shape. Browser users authenticate with a same-site HttpOnly JWT cookie; API clients can use `Authorization: Bearer <access-token>`.

## What the backend supports

- Login, employee registration, JWT access and refresh tokens, logout, password change and reset-token flows.
- User, role, permission, department, employee, category, vendor, designation, location, brand and asset-model administration.
- Asset inventory search and paging, updates, lifecycle status transitions, maintenance history and warranty/AMC fields.
- Employee assignments, returns and employee self-service views.
- Maintenance scheduling, completion and cancellation.
- Software licenses, capacity-safe seat allocation and release.
- Purchase requests, approval/rejection, generated purchase orders and receipt into serialized asset records.
- Configurable straight-line depreciation, summary reports, CSV/PDF exports and disposal approval.
- Scheduled warranty, AMC, license and maintenance alerts; in-app notifications and audit logs.
- API health and an OpenAPI document at `/api/v1/health` and `/api/openapi.json`.

## Run with Docker Compose

Install Docker Desktop with Compose. From this project folder run:

```powershell
docker compose up --build
```

Open `http://localhost:8084`. The bootstrap administrator defaults to `admin` / `ChangeMe123!`; change `BOOTSTRAP_ADMIN_PASSWORD` before any shared use. MySQL is exposed at `localhost:3009` and uses database/user/password `assetsphere` / `assetsphere` / `assetsphere`. The app talks to MySQL inside the Compose network on port 3306. Compose starts only the application and MySQL; the backend does not require Redis or Kafka.

To stop the app and database while keeping the database files:

```powershell
docker compose down
```

The database is stored in the `mysql_data` volume. To erase it as well, use `docker compose down -v` (this deletes local database data).

## Run from IntelliJ IDEA

1. Open this folder as a Maven project and set the project SDK and language level to Java 21.
2. Start the MySQL container with `docker compose up -d mysql`.
3. In **Run → Edit Configurations**, create a Spring Boot configuration for `com.assetsphere.AssetSphereApplication` and set the working directory to this project folder.
4. Set these environment variables in the run configuration:

```text
DB_URL=jdbc:mysql://localhost:3009/assetsphere?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USER=assetsphere
DB_PASSWORD=assetsphere
PORT=8084
BOOTSTRAP_ADMIN_USERNAME=admin
BOOTSTRAP_ADMIN_PASSWORD=ChangeMe123!
BOOTSTRAP_ADMIN_EMAIL=admin@assetsphere.local
JWT_SECRET=QXNzZXRTcGhlcmUtZGV2ZWxvcG1lbnQtc2VjcmV0LXNpZ25pbmcta2V5LTEyMzQ1Njc4OTA=
ASSETSPHERE_TIMEZONE=America/New_York
```

5. Run the configuration and open `http://localhost:8084`.

Flyway creates and upgrades tables automatically. Hibernate validates the resulting schema. The `JWT_SECRET` above is for local development only; use a private Base64 secret decoding to at least 32 bytes outside local development.

Password reset tokens are stored hashed and expire in 30 minutes. This project does not have an email provider configured. To test reset locally, set `PASSWORD_RESET_EXPOSE_TOKEN=true` in the run configuration; the endpoint then returns a clearly marked development-only token. Keep this setting off in any shared or deployed environment.

## API use

- `POST /api/v1/auth/login` returns an access token and refresh token and sets HttpOnly cookies.
- `POST /api/v1/auth/refresh` rotates a refresh token; send it in the JSON body or use the refresh cookie.
- `POST /api/v1/auth/logout` revokes the supplied refresh token and clears cookies.
- `POST /api/v1/auth/register` registers an employee account with the `EMPLOYEE` role.
- `GET /api/v1/auth/me` returns the signed-in account.
- Send `Authorization: Bearer <access-token>` for API requests. Browser cookie requests must include the CSRF token from the `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN` header for state-changing calls.
- Role and permission checks are enforced on the server. A forbidden response means the signed-in account does not have the required role or permission.
- The generated OpenAPI 3 contract lists registered REST routes and is available at `http://localhost:8084/api/openapi.json`.

## Build and tests

The test suite includes service-level unit tests and Spring MVC API integration tests. The API tests exercise every `/api/v1` REST route, including successful operations and validation, authentication, authorization, not-found, conflict, lifecycle, and capacity-limit cases. They use the configured MySQL database and roll back test data after each scenario.

Start the MySQL container first, then run the full unit and API test suite plus the package check:

```powershell
docker compose up -d mysql
mvn verify
```

Stop the test database when finished with `docker compose stop mysql`.

The Jenkins pipeline starts MySQL, runs `clean verify` (including all API tests), builds the Docker image, and stops its Compose services after the run. Registry publication remains disabled until deployment credentials and release policy are configured.

## Architecture notes

The application intentionally stays a single Spring Boot service with MySQL persistence. Application events handle in-process asset lifecycle notifications. Redis, Kafka and separate microservices are not required by the current backend specification. Notifications are in-app and stored in MySQL; email and SMS delivery require a provider integration.


