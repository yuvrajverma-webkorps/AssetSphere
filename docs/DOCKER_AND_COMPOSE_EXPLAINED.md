# AssetSphere Docker and Docker Compose — Beginner Guide and Advanced Interview Prep

**Company:** Webkorps  
**Application:** AssetSphere  
**Audience:** A beginner who also wants enough real understanding to explain Docker choices in a technical interview.

This guide explains the Docker files that are actually in the AssetSphere project. It explains containers, images, ports, networks, volumes, passwords, startup order, commands, Jenkins, common failures, and advanced scenario questions. It separates what is configured now from good improvements for a more secure production deployment.

**Important:** I inspected the project files but did not run Docker commands or inspect the live containers. I did not read the local .env values, and this guide never repeats passwords or secret values.

## 1. The simplest explanation

Docker packages a program and the software it needs into an **image**. Docker can start that image as a **container**.

An image is like a recipe or a boxed product. A container is one running copy made from that image.

Docker Compose is a tool for describing a group of containers in one file. AssetSphere's Compose file tells Docker to run:

1. a MySQL database container; and
2. the Webkorps AssetSphere Java application container.

Compose also creates a private network so those two containers can find each other, sets configuration values, publishes selected ports, gives MySQL a persistent data volume, and waits for MySQL's health check before starting the app.

The current Compose file does **not** start Redis, Kafka, or separate AssetSphere microservices. The README also says the current backend does not require Redis or Kafka.

## 2. Docker, Compose, and the application: who does what?

- **Dockerfile:** instructions for building the AssetSphere application image.
- **Image:** the packaged application or packaged MySQL server.
- **Container:** a running instance of an image.
- **Docker Engine:** the background program that builds images and starts/stops containers.
- **Docker CLI:** the docker command you type; it asks the Engine to do work.
- **Docker Compose:** a Docker CLI feature that reads docker-compose.yml and coordinates multiple related services on one Docker host.
- **MySQL:** the separate database program running in its own container.
- **Spring Boot:** the Java application running in its own container.
- **Jenkins:** the automation server that can build, check, and package a version of the application.

Docker containers are isolated processes, not full virtual machines. They have their own view of files and networking, while using the host machine's operating-system kernel. Docker Desktop on Windows supplies a Linux environment for Linux containers; EC2 Ubuntu can run the Linux containers directly.

## 3. The current AssetSphere setup

~~~mermaid
flowchart TB
    Dev[Developer or Jenkins] -->|build context: project folder| Builder[Docker build]
    Builder -->|build stage: Maven and Java 21| Jar[Packaged JAR]
    Jar -->|copied into runtime stage| AppImage[AssetSphere runtime image]
    Compose[Docker Compose] --> Net[Private Compose network]
    Compose --> Vol[Named volume: mysql_data]
    Compose --> MySQL[MySQL 8.4 container]
    Compose --> App[AssetSphere Java container]
    MySQL -->|database files| Vol
    App -->|mysql:3306 over private network| MySQL
    Browser[Browser] -->|host port 8084| App
    LocalTool[Database tool on same host] -->|127.0.0.1:3009| MySQL
    Flyway[Flyway SQL migrations in app] -->|creates or updates schema| MySQL
~~~

When Compose starts the application, the path is:

1. Compose reads the service definitions and variable values.
2. It pulls the MySQL image if it is not already available.
3. It builds the AssetSphere image from the Dockerfile.
4. It creates or reuses the private network and named database volume.
5. It starts MySQL and checks its health.
6. After MySQL reports healthy, it starts the Java application.
7. Spring Boot connects to MySQL, Flyway applies any pending database migrations, and the app begins serving requests.
8. The browser reaches the Java app through host port 8084.

Compose startup order and health checks are separate ideas: Compose can wait for a dependency to be **healthy** when that dependency has a health check. [Docker's startup-order guide](https://docs.docker.com/compose/how-tos/startup-order/) explains this behavior.

## 4. What the Dockerfile does, line by line

The project Dockerfile is a **multi-stage build**:

~~~dockerfile
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/assetsphere-1.0.0.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java","-jar","/app/app.jar"]
~~~

### Build stage

- The first FROM starts the build stage with Maven and a Java 21 development kit.
- AS build gives that stage a name so a later stage can copy a file from it.
- WORKDIR sets the folder used by later Dockerfile steps.
- COPY pom.xml . copies the Maven project instructions first.
- COPY src ./src copies Java source and resources.
- RUN executes Maven inside the builder container to package a JAR. The -DskipTests option means this Docker build does not run the test suite.

### Runtime stage

- The second FROM starts a new, separate image stage with the Java 21 runtime, rather than Maven's full development tools.
- WORKDIR sets the app folder.
- COPY --from=build copies just the built JAR from the first stage into the runtime stage.
- EXPOSE 8084 documents that the app listens on container port 8084. EXPOSE alone does not publish a host port.
- ENTRYPOINT starts Java when a container is created from the image.

Because only the JAR is copied into the final stage, the final image does not need the Maven build tools or project source tree. Docker's [multi-stage build guide](https://docs.docker.com/build/building/multi-stage/) explains this pattern.

### Entry point and signals

ENTRYPOINT is written in Docker's JSON, or exec, form. This starts Java directly rather than asking a shell to start it. It is a good default for a Java container because Docker can send stop signals to the Java process more directly.

## 5. Build-time versus run-time

These are two different moments:

### Build time

Docker reads the Dockerfile, downloads base images if needed, copies the selected build-context files, runs Maven, and creates the app image.

The Dockerfile does not contain an ENV or ARG instruction for the database password or JWT secret. The Compose file supplies those when the container runs. That is good separation: database passwords should not be baked into an image layer.

### Run time

Compose creates containers from the images and supplies environment variables, port mappings, the network, and the volume.

Changing a run-time password in .env does not require rebuilding the Java image, but the affected container must be recreated to receive its new environment. Changing Java source code requires a new image build, for example with docker compose up -d --build app.

## 6. The build context and a missing safety file

In Compose, the app has build: ., which means the project folder is the Docker **build context**. The Dockerfile currently copies only pom.xml and src, so it does not copy .env into the final app image.

However, there is no .dockerignore file in the project. A .dockerignore file explicitly excludes files from the build context. The project has a .gitignore, but that file controls Git; it does **not** tell Docker to exclude files from its build context.

The root folder contains a local .env file, so it is a good safety improvement to add a .dockerignore before using remote or shared builders. Example contents:

~~~text
.git
.idea
.env
.env.*
!.env.example
target/
*.log
~~~

This is a recommendation, not a file I added. Docker's [build context guide](https://docs.docker.com/build/concepts/context/) describes .dockerignore.

The current Dockerfile is still selective because it copies only pom.xml and src. That reduces the chance that unrelated files become image layers, but an explicit ignore list is clearer defense in depth.

## 7. Docker images and containers

An image is mostly made of read-only layers. A container created from that image gets an extra writable layer for changes made while it runs.

If a container is deleted, its writable layer is deleted too. That is why the database must save its files in a volume, not only inside the MySQL container's writable layer.

### AssetSphere images in this project

- The app image is built locally from the Dockerfile.
- The MySQL image is pulled as mysql:8.4 from the image registry if needed.
- The base images use version tags, not pinned image digests. Tags are easier to read; digest pinning gives tighter reproducibility when a team needs to prove exactly which base image was used.
- The Compose file does not give the app a fixed image name. Compose derives a local project/service image name.
- The Jenkins pipeline builds an image tagged with the Jenkins build number, but it does not currently publish that image to a registry.

### Why not put Maven in the runtime image?

Maven is needed to build the application, but not to start the already-built JAR. The two-stage Dockerfile leaves Maven and its tools in the build stage and copies only the JAR to the runtime stage. This reduces the runtime image's contents and avoids installing development tools in the production container.

## 8. Ports: the most important Docker networking idea

A port is a numbered doorway through which a program accepts network traffic.

Docker uses two port numbers in a mapping:

~~~text
HOST_PORT : CONTAINER_PORT
~~~

The left side is a port on the Docker host computer. The right side is a port inside the container.

### AssetSphere's ports

| Use | Mapping in this project | Who should use it |
|---|---|---|
| MySQL from the host | 127.0.0.1:3009 to container port 3306 | A database tool running on the same computer or EC2 host |
| MySQL from AssetSphere container | No host port is needed; app uses mysql:3306 | The Java container, through the private Compose network |
| Website/API | Host port 8084 to app container port 8084 | Browser or API client reaching the Docker host |

The MySQL mapping starts with 127.0.0.1. This makes it available only through the Docker host's local loopback address, rather than all network interfaces. A remote computer should not connect directly to this MySQL host port.

The app mapping is simply 8084:8084 with no host IP. Docker publishes it on all host interfaces by default. Whether someone on the internet can reach it also depends on host and cloud firewall rules, including the EC2 security group. If the EC2 security group allows inbound 8084, the app's direct port can be public.

For a public production website, it is usually better to expose HTTPS through a reverse proxy or load balancer and keep the app port private. Nginx is not currently in this Compose file.

### EXPOSE is not the same as ports

- Dockerfile EXPOSE 8084 is documentation/metadata about the container port.
- Compose ports 8084:8084 actually publishes a host port and maps traffic into the container.
- MySQL containers can talk to one another over their Compose network without publishing MySQL to the host.

Docker's [port publishing documentation](https://docs.docker.com/engine/network/port-publishing/) explains the host/container mapping and its exposure.

### Why localhost sometimes causes a database error

Inside the Java container, localhost means **that Java container itself**. It does not mean the MySQL container and does not mean the Windows/EC2 host.

So AssetSphere uses:

~~~text
Java running directly on your computer: localhost:3009
Java running inside Compose:          mysql:3306
~~~

The word mysql is the Compose service name. Docker's private network has built-in name lookup so the app can find the database by this stable service name even if the database container's IP changes. [Compose networking](https://docs.docker.com/compose/how-tos/networking/) explains service-name lookup.

### Your earlier port conflict, in Docker terms

The MySQL container always listens on its own port 3306. To avoid a conflict with another MySQL installation, the project maps that to host port 3009. If host port 3009 is taken or reserved, only the host side needs to change, for example to another unused local port. The app container still uses mysql:3306.

If Java is run directly from Windows rather than in Docker, its JDBC URL uses the host-side port. If Java is in Compose, its JDBC URL uses mysql:3306. Do not change the internal port to fix a host port conflict.

## 9. Compose's private network and generated names

The Compose file does not declare a custom network. Compose therefore creates a default private bridge network for the project.

Containers on that network can use service names. The app's DB address is conceptually:

~~~text
jdbc:mysql://mysql:3306/<database-name>
~~~

They do not need to know a container's changing IP address.

Compose also creates names based on the project name, which defaults to the project folder's name after normalization. A container can therefore be named something like assetsphere-app-1, while its DNS service name inside the network remains app.

This project folder was renamed to AssetSphere. If Compose's project name is not explicitly set, folder renaming can change the project prefix. The same volume declaration, mysql_data, may then resolve to a new physical volume with a different prefix. The previous database volume may still exist under the old prefix, so the new app can appear to have an empty database even though old data is still on the machine.

To keep project resources named consistently in the future, use the same Compose project name on every command, with -p, or configure COMPOSE_PROJECT_NAME. Before switching names, list existing volumes and identify which one contains the database. Do not delete volumes as a guess.

Compose networking and directory-derived project naming are described in the [Docker Compose networking guide](https://docs.docker.com/compose/how-tos/networking/).

## 10. Volumes: how MySQL keeps its data

Compose declares:

~~~yaml
volumes:
  - mysql_data:/var/lib/mysql
~~~

The first name, mysql_data, is a Docker-managed named volume. The second path, /var/lib/mysql, is the folder inside the MySQL container where MySQL stores its database files.

The volume lives outside the MySQL container. Removing and recreating the container does not normally remove the named volume, so the database rows survive a container rebuild. Docker's [volume guide](https://docs.docker.com/engine/storage/volumes/) explains this lifecycle.

### These commands have different results

~~~bash
docker compose stop
docker compose down
docker compose down -v
~~~

- stop stops the containers but leaves them and their data in place.
- down removes the project containers and network but normally keeps named volumes.
- down -v also removes the named volumes. For AssetSphere that can permanently erase the MySQL files for that project. Only use it when you deliberately want to destroy that local database and have confirmed the data is disposable or backed up.

Removing an app container or rebuilding the app image should not erase the MySQL volume. Removing the volume, changing the Compose project prefix, or using a different Docker host can make the data disappear from the app's point of view.

A volume is **not a backup**. A separate backup must be made and tested. If the Docker host disk fails or somebody deletes the volume, the volume alone cannot recover the data.

## 11. Passwords and other configuration values

There are three places to understand:

1. **.env file:** local key/value configuration beside docker-compose.yml.
2. **docker-compose.yml interpolation:** Compose reads a value from the shell or .env and inserts it into the service configuration.
3. **container environment:** values listed under a service's environment are passed into that running container.

The .env file does not automatically get copied into every container. Each passed variable is listed in the Compose service definition.

Compose uses shell variables before values in its default .env file. A command-line --env-file can select a different file. The exact order is in [Docker's variable interpolation guide](https://docs.docker.com/compose/how-tos/environment-variables/variable-interpolation/).

### What the AssetSphere variables mean

| Variable or setting | Used by | Meaning |
|---|---|---|
| MYSQL_DATABASE | MySQL container | Database name initialized by the MySQL image when its data directory is new |
| MYSQL_USER | MySQL container | Application database account created during initial database setup |
| MYSQL_PASSWORD | MySQL container | Password initialized for that database account |
| MYSQL_ROOT_PASSWORD | MySQL container only | Initial administrative password for the MySQL root account |
| DB_URL | Java app | JDBC address for MySQL; inside Compose the host is mysql and the port is 3306 |
| DB_USER and DB_PASSWORD | Java app | Account and password that Java uses to connect to the database; these must match the MySQL account |
| PORT | Java app | Port on which Spring Boot listens inside its container |
| JWT_SECRET | Java app | Signing secret used by the app's login-token code; it is not a MySQL password |
| BOOTSTRAP_ADMIN_USERNAME, BOOTSTRAP_ADMIN_EMAIL, BOOTSTRAP_ADMIN_PASSWORD | Java app | Values used to create the first administrator account if the configured username is not already present |
| ASSETSPHERE_TIMEZONE | Java app | Time zone used by application behavior |

The required Compose expressions for database name, user, and passwords intentionally stop with an error if a required variable is missing or empty. The administrator name/email and time zone have defaults in the Compose file.

### The first-initialization trap with MySQL passwords

The official MySQL image uses MYSQL_DATABASE, MYSQL_USER, MYSQL_PASSWORD, and MYSQL_ROOT_PASSWORD to initialize a **new, empty** data directory. Once mysql_data already contains an initialized database, changing those values in .env does not automatically change existing MySQL users or passwords. The existing database and its users remain as they were.

This can cause a confusing mismatch:

- the app container receives the new DB_PASSWORD; but
- the existing MySQL account still has its old password;
- Java then logs a database access error.

Changing a password safely requires updating the account inside MySQL and setting the app's DB_PASSWORD to the same new value. Do not delete mysql_data just to make a password change work unless you intentionally want to erase the entire local database. The [official MySQL image documentation](https://hub.docker.com/_/mysql) describes initialization variables and existing data directories.

The bootstrap administrator behaves similarly in one important way: Java creates it only if that username does not already exist. Changing BOOTSTRAP_ADMIN_PASSWORD in .env is not a password-reset action for an account already in the database.

Changing JWT_SECRET is a different operation again. It affects validation of signed login tokens; it does not change MySQL credentials or the administrator's stored password.

## 12. Secret handling: what is safe and what is not

The project .gitignore excludes .env, so Git should not normally add the local environment file. That is helpful, but it does not encrypt the file on your computer.

There is no .dockerignore file. The local .env is therefore not explicitly excluded from the build context, even though the Dockerfile does not COPY it into the final image. Add the ignore rule described earlier to protect remote/shared builds.

Also be careful with commands that print resolved Compose configuration:

- docker compose config --quiet checks the Compose model without printing the resolved values.
- docker compose config prints the fully resolved configuration. Because secrets are substituted into that configuration, its output can show passwords and tokens. Do not post that output publicly or include it in a screenshot.
- docker inspect can show environment variables given to a container. People with Docker daemon access can often inspect container settings.
- Never put a real password into a Dockerfile, source code, image build argument, or shell command that gets saved in history.

The Jenkinsfile has hard-coded values explicitly marked for disposable CI testing. They are not a safe way to store production secrets. If the pipeline is used with real credentials, replace those values with Jenkins Credentials and avoid printing them.

Docker Compose supports file-mounted secrets for Linux containers. The secret is mounted under /run/secrets and can be granted to only selected services. AssetSphere's Java configuration currently expects environment variables, so using file-based app secrets would require configuration changes in Java. Docker's [Compose secrets guide](https://docs.docker.com/compose/how-tos/use-secrets/) describes the file-mount approach and its limits.

For a real public deployment, use a managed secrets store and tightly limit who can access the host, Docker daemon, CI logs, and deployment settings.

## 13. Health checks, startup, and restarts

The MySQL service has a health check:

- It runs mysqladmin ping inside the MySQL container.
- It repeats every 5 seconds.
- Each try has a 5-second timeout.
- It allows 20 retries.

The app depends on MySQL with the condition service_healthy. This is better than starting both at once and hoping MySQL is immediately ready.

The check confirms that MySQL responds to its ping command. It does not prove that AssetSphere's configured username/password work, that Flyway has succeeded, or that the web application can answer a page request.

The app service has no health check in the current Compose file. As a result, docker compose up -d --wait app can wait for the app container to reach the running state, but cannot report that the Java application is fully ready through an app-specific health check. The app does have an HTTP health endpoint, but Compose is not configured to poll it.

No explicit restart policy is configured either. If a container stops, Docker is not told by this Compose file to keep restarting it. For a production service, teams commonly decide and configure restart behavior deliberately, then monitor failed restarts.

The app also has no explicit CPU or memory limit in this Compose file. This may be fine for a small development host, but production resource sizing and alerting should be planned.

## 14. Common commands and what they do

Run these commands from the AssetSphere project directory, where docker-compose.yml and .env are located. They work similarly in PowerShell and Ubuntu unless noted.

### Check that Docker is available

~~~bash
docker version
docker compose version
~~~

The first checks the Docker client and Engine connection. The second checks the Compose plugin.

### Safely check the Compose file

~~~bash
docker compose config --quiet
~~~

This validates the Compose configuration and required variables. No output and exit code zero means validation succeeded. Avoid sharing the full output of docker compose config because it resolves environment variables.

### Start and build AssetSphere

~~~bash
docker compose up -d --build --wait app
~~~

- up creates or starts the declared services.
- -d leaves them running in the background.
- --build rebuilds the app image from the Dockerfile.
- --wait asks Compose to wait for services to be running or healthy. MySQL has a health check; the app does not yet have one.
- app names the service to start; Compose starts its MySQL dependency too.

For the first start, Compose downloads MySQL if needed and creates the mysql_data volume. On later starts, it reuses that volume.

### Check service state

~~~bash
docker compose ps -a
~~~

This lists containers, their state, and published ports. A container marked Running is not necessarily ready to serve requests; check the health column, app logs, and the HTTP health endpoint too.

### Read app or database logs

~~~bash
docker compose logs --tail=100 app
docker compose logs --tail=100 mysql
docker compose logs -f app
~~~

The first two show recent output. The last one follows the app log as new lines arrive; press Ctrl+C to stop following without stopping the container. Treat logs as potentially sensitive because errors can include user data or configuration details.

### Check the web health endpoint

PowerShell:

~~~powershell
Invoke-WebRequest -UseBasicParsing http://localhost:8084/api/v1/health
~~~

Ubuntu:

~~~bash
curl -fsS http://localhost:8084/api/v1/health
~~~

A healthy JSON response shows that the app is answering and reports its database status.

### Open a shell inside a running service

~~~bash
docker compose exec app sh
~~~

This opens a shell in the running app container if the image has sh available. Type exit to leave. It does not stop the container.

### Connect to MySQL interactively

~~~bash
docker compose exec mysql mysql -u assetsphere -p assetsphere
~~~

This example assumes the database user and database are still named as in the safe example configuration. The -p option asks for the password interactively; do not put the password after -p in the command. If you changed the username or database, use those configured names.

### Restart, rebuild, or stop

~~~bash
docker compose restart app
docker compose up -d --build app
docker compose stop
docker compose down
~~~

- restart app stops and starts the existing app container; it does not rebuild the image.
- up -d --build app rebuilds the app image when needed and replaces the app container while preserving mounted database volumes.
- stop stops containers but keeps them.
- down removes the Compose containers and network but leaves the named database volume by default.

### Inspect space and volumes

~~~bash
docker system df
docker volume ls
docker compose ls
~~~

These help check Docker disk usage, existing volumes, and Compose projects. Do not run volume-pruning commands until you know exactly which database volume they could remove.

## 15. Build speed and image improvements

### Current build caching

The Dockerfile copies pom.xml in one step, then src, then runs Maven. That layout is easy to understand and makes the dependency description its own layer. But Maven is not asked to download dependencies before the source is copied. A source change invalidates the Maven build layer, so Maven may do much of the dependency and packaging work again.

For faster repeated builds, teams often fetch Maven dependencies in a layer before copying frequently changing source, and/or use a BuildKit cache mount for Maven's local dependency directory. Measure build time and keep the Dockerfile understandable.

### Current security and reliability hardening gaps

The current Docker files are a practical learning/local setup. For a production interview answer, say clearly that these are improvements to consider, not settings already present:

- Add .dockerignore, especially for .env, .git, target, IDE files, and logs.
- Set a non-root runtime user in the final image, after making sure the app can read its JAR and write only where required. The Dockerfile has no USER instruction, so it inherits the base image's default user.
- Add an app health check that uses a probe actually installed in the image, or otherwise checks the health endpoint.
- Choose an intentional restart policy.
- Set memory/CPU limits and monitor resource use.
- Pin or control base image versions, scan the image for known vulnerabilities, and produce an inventory of included software.
- Use a TLS reverse proxy or load balancer rather than exposing the Java port directly to the public internet.
- Store real passwords outside source files and CI scripts; restrict access to Docker daemon and secrets.
- Test backup and restore procedures for the MySQL volume.

Docker's [Dockerfile reference](https://docs.docker.com/reference/dockerfile/) explains instructions such as USER, EXPOSE, and ENTRYPOINT. Security changes should be tested: running as a non-root user without checking file permissions can stop the app from starting.

## 16. How Jenkins fits in

The Jenkinsfile describes this pipeline:

1. It asks Jenkins for a Java 21 and Maven 3 installation with those tool names.
2. It starts the MySQL Compose service and waits for its health check.
3. It runs Maven clean verify, which runs the project's tests and verification.
4. It builds the AssetSphere Docker image and tags it with the Jenkins build number.
5. The Publish stage currently only prints a reminder. It does not push the image to Docker Hub, Amazon ECR, or another registry.
6. The post section publishes JUnit test reports and runs docker compose down --remove-orphans.

The Dockerfile skips tests while packaging. Jenkins runs the tests in its Verify stage before building the image.

The Jenkins agent needs a working Docker CLI/Engine and Compose plugin, plus the configured Java and Maven tools. Because the Jenkinsfile uses the Unix sh step, it is written for a Linux-like Jenkins agent unless extra Windows shell support is configured.

The cleanup command does not include -v, so the named mysql_data volume can remain on a persistent Jenkins worker. That can preserve test database contents between builds. CI teams should decide whether that is wanted and provide isolated test data/volumes when needed.

## 17. Docker interview questions with scenario answers

### Scenario 1: The app container is Running, but the website is unavailable. What do you check?

**Answer:** Running only means the container process exists. First check docker compose ps and app logs. Confirm Spring Boot finished starting and did not fail while connecting to MySQL or applying Flyway migrations. Check that the app is listening on container port 8084 and Compose maps host 8084 to it. Then request the health endpoint from the host. Also check the EC2 security group or Windows firewall if the request comes from another computer.

### Scenario 2: Java logs say it cannot connect to MySQL, but both containers are Running. Why?

**Answer:** Check the address from inside Java. localhost inside the app container means the app container itself. The database address should use the Compose service name mysql and container port 3306. The host-side port 3009 is only for tools running on the host. Also inspect logs for a password mismatch, because a healthy MySQL ping does not prove the app's database login is correct.

### Scenario 3: MySQL reports healthy, but Flyway or login to the database fails.

**Answer:** Health checks answer one narrow question. The current mysqladmin ping check means the MySQL server responds to the ping; it does not prove that the AssetSphere database exists, the application user/password match, or migrations completed. Read app logs, check the migration error, and check that DB_URL/DB_USER/DB_PASSWORD match the database initialized in mysql_data. Do not erase the volume to hide a migration error.

### Scenario 4: You changed MYSQL_PASSWORD in .env, but the app still gets “access denied.”

**Answer:** MySQL's official image uses initialization variables when the data directory is new. If mysql_data already contains MySQL, changing the Compose variable does not change the existing MySQL account. Update the MySQL account itself through a planned secure process and set the app password to match. Do not delete the volume unless the database contents can be destroyed.

### Scenario 5: The database looks empty after renaming the project folder. Did Docker delete it?

**Answer:** Maybe not. Compose derives the default project name from the folder. The named volume may therefore get a different generated prefix, and Compose may attach a new empty volume while the old volume still exists. List volumes and compare names before changing anything. Set a stable project name for future commands.

### Scenario 6: Host port 3009 is already allocated. Does the Java container need a different DB port?

**Answer:** No, if Java is running in Compose it continues to use mysql:3306. Choose another unused host port on the left side of the MySQL mapping. Only host-side tools and a Java app running directly on Windows need their connection port changed. If Docker says the port is allocated but no container is using it, Windows may have reserved the port range; check port listeners and excluded ranges.

PowerShell checks:

~~~powershell
docker ps --filter "publish=3009" --format "table {{.Names}}\t{{.Ports}}"
Get-NetTCPConnection -LocalPort 3009 -State Listen -ErrorAction SilentlyContinue
netsh interface ipv4 show excludedportrange protocol=tcp
~~~

### Scenario 7: A developer runs docker compose down, then brings the app back. Is database data lost?

**Answer:** Normally not. down removes containers and the network, but it leaves named volumes unless -v is added. Confirm that the same Compose project name is being used and that the app is attached to the same generated mysql_data volume. Do not run down -v unless intentionally deleting that database.

### Scenario 8: Why is the database not reachable from another laptop?

**Answer:** The MySQL port is mapped to 127.0.0.1 on the Docker host, so that binding intentionally limits it to the same machine. A remote laptop should normally connect through the application, not directly to production MySQL. If a remote admin connection is needed, use a controlled secure tunnel or approved network design rather than exposing the database port publicly.

### Scenario 9: Why does docker compose config show passwords?

**Answer:** Compose resolves variables before showing the final configuration. That output is useful for debugging but may contain secrets. Use docker compose config --quiet to validate without printing the resolved configuration. Rotate any real secret that was committed, logged, or posted where unauthorized people could see it.

### Scenario 10: Why is the Docker build slow after changing one Java file?

**Answer:** In this Dockerfile, Maven package runs after the source is copied. A source change invalidates the Maven layer and Maven packages again. Improve caching by resolving dependencies before copying frequently changed source and/or using a BuildKit cache mount. Do not sacrifice a clear reproducible build just to save a few seconds.

### Scenario 11: Can Compose scale the app to three containers using the current file?

**Answer:** Not cleanly with the current fixed host mapping 8084:8084: three containers cannot all claim the same host port. A reverse proxy or load balancer must accept external traffic and distribute requests to app instances. The application must be safe to run in more than one copy, and MySQL remains a shared dependency. Compose is a single-host tool; multi-host scheduling and automatic failover need a larger orchestration design.

### Scenario 12: The EC2 machine restarts. Will AssetSphere automatically come back?

**Answer:** This Compose file has no explicit container restart policy. Do not assume the app will recover in the way you want after a host reboot. Configure and test an intentional restart policy or a host-level service that runs Compose, and monitor health. Also ensure the database volume is attached and backups exist.

### Scenario 13: What happens if the app image is replaced while MySQL is running?

**Answer:** Compose can rebuild and recreate the app container while keeping its named MySQL volume. The new app image starts, connects to the same database, and Flyway applies pending migrations. A careful release uses backward-compatible schema changes, backups, health monitoring, and a rollback plan; rolling back only the image may not reverse an already-applied database migration.

### Scenario 14: Is Docker Compose the same as Kubernetes?

**Answer:** No. Compose describes and runs a group of containers, typically on one Docker host, which is useful for local development and a simple single-server deployment. Kubernetes is a larger orchestration platform for managing workloads across a cluster, with scheduling, scaling, and self-healing features. Do not claim that this project uses Kubernetes; it does not.

## 18. Practical troubleshooting guide

### Containers fail to start

1. Run docker compose ps -a to see which service stopped or never started.
2. Read docker compose logs --tail=100 mysql and docker compose logs --tail=100 app.
3. If MySQL is still starting for the first time, wait for its health check.
4. If the app stopped, look for database login, Flyway, configuration, or Java startup errors.
5. Fix the root cause and start the service again.

### Port conflict

1. Check whether a container is publishing that host port.
2. Check for a Windows or Linux process listening on the port.
3. On Windows, check excluded port ranges if no process is listening.
4. Pick a free host-side port and update host tools/local Java configuration accordingly.
5. Leave the container-to-container MySQL address as mysql:3306.

### Password mismatch after editing .env

1. Confirm the shell does not have an older environment variable overriding .env.
2. Remember that MYSQL_PASSWORD initializes an empty MySQL volume but does not reset an existing account.
3. Check DB_USER and DB_PASSWORD used by the app.
4. Check MySQL logs and app logs. Do not paste the full resolved Compose config publicly.
5. Change the database account and app setting together through an approved secure process.

### Database seems to have vanished

1. Do not run docker compose down -v or volume prune.
2. Check docker compose ls and docker volume ls.
3. Compare the generated project prefix before and after any project-folder rename.
4. Confirm the current MySQL container mounts the expected mysql_data volume.
5. Take a backup before any cleanup or migration.

## 19. What this project has now versus later improvements

| Area | Present in AssetSphere | Not configured in current Docker files |
|---|---|---|
| Application packaging | Two-stage Maven/Java 21 Dockerfile | Image scanning, digest pinning |
| Database | MySQL 8.4 container | Automated independent backup/restore |
| Database persistence | Named mysql_data volume | Volume encryption/backup policy |
| Private service communication | Default Compose network and mysql service DNS | Custom segmented networks |
| Startup order | MySQL health check and app depends_on service_healthy | App health check and restart policy |
| Public access | App host port 8084 is published | Nginx/TLS proxy/load balancer in this Compose file |
| Local database access | MySQL bound to 127.0.0.1 host port 3009 | Public DB access, intentionally |
| Configuration | .env interpolation into explicit environment values | Managed runtime secrets for app |
| Build context filtering | Dockerfile copies only pom.xml and src | .dockerignore file |
| CI | Jenkins verifies and builds an image | Image registry publication/deployment |
| Extra infrastructure | App and MySQL only | Redis, Kafka, Kubernetes, separate microservices |

## 20. A compact answer for a Docker interview

If someone asks, “Explain how you containerized AssetSphere,” a source-accurate answer is:

> AssetSphere uses a multi-stage Dockerfile. The build stage uses Maven and Java 21 to package the Spring Boot application. The runtime stage uses a Java 21 JRE image and copies only the packaged JAR. Docker Compose starts that app and a MySQL 8.4 service, creates a private network, and gives MySQL a named persistent volume. The app connects to MySQL at the Compose DNS name mysql on internal port 3306. Port 3009 is only mapped to the host loopback for local database tools; the web app is published on host port 8084. Compose waits for the MySQL health check before starting the app. Flyway handles database changes when Java starts. Before production, I would add .dockerignore, managed secrets, a non-root user, app health checks, restart/resource policy, backups, image scanning, and HTTPS proxying. The current Compose setup does not include Redis, Kafka, or a registry publish step in Jenkins.

## 21. A few terms to remember

- **Image:** the packaged template used to create a container.
- **Container:** a running instance of an image.
- **Dockerfile:** build instructions for one image.
- **Compose file:** instructions for a set of services and their network, volumes, ports, and settings.
- **Build context:** files made available to Docker while building an image.
- **Layer/cache:** saved build steps that Docker can reuse when their inputs do not change.
- **Port publishing:** mapping a host port to a container port.
- **Network:** private communication path between containers.
- **Volume:** Docker-managed storage that persists outside a container's writable layer.
- **Health check:** a repeated test that reports whether a service responds to a particular check.
- **Restart policy:** a rule for whether Docker should restart a stopped container.
- **Secret:** password, key, token, or certificate that should be tightly protected.
- **Orphan container:** a container left from a service that is no longer defined in the current Compose file.
- **Registry:** a service that stores and distributes built images.

## 22. Official learning references

- [Docker: Multi-stage builds](https://docs.docker.com/build/building/multi-stage/)
- [Docker: Build context and .dockerignore](https://docs.docker.com/build/concepts/context/)
- [Docker Compose: Environment variable interpolation](https://docs.docker.com/compose/how-tos/environment-variables/variable-interpolation/)
- [Docker Compose: Startup order and health checks](https://docs.docker.com/compose/how-tos/startup-order/)
- [Docker Compose: Networking](https://docs.docker.com/compose/how-tos/networking/)
- [Docker Compose: Secrets](https://docs.docker.com/compose/how-tos/use-secrets/)
- [Docker: Port publishing](https://docs.docker.com/engine/network/port-publishing/)
- [Docker: Volumes](https://docs.docker.com/engine/storage/volumes/)
- [Docker Hub: Official MySQL image](https://hub.docker.com/_/mysql)
