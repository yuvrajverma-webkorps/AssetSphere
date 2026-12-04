# Redis, explained for AssetSphere

## What this guide describes

This guide explains Redis in simple language and relates it to the AssetSphere source currently in:

    C:\Users\USER\Downloads\AssetSphere

The current AssetSphere project does not use Redis. Its current Docker Compose file starts the Java application and MySQL only. The Maven build and application settings do not configure a Redis connection. The project README says Redis is not required.

A Redis container running on your computer by itself does not make AssetSphere use Redis. Java code and configuration must also connect to it.

## The simple picture

Think of MySQL as AssetSphere's official record book. It contains the durable records: assets, employees, approvals, purchase orders, notifications, and audit entries.

Redis is like a fast working shelf beside that record book. The app can keep a temporary copy of information there so it can answer repeated questions quickly. Redis stores values in memory and offers data structures for different kinds of work. It can also be used for counters, temporary state, and messaging. [Redis overview](https://redis.io/about/) · [Redis data types](https://redis.io/docs/latest/develop/data-types/)

| MySQL | Redis |
| --- | --- |
| Main permanent record store in this project | Optional fast shared store |
| Uses tables and SQL | Uses keys and data structures |
| Good place for official asset and approval records | Good place for temporary copies, counters, and coordination |
| AssetSphere already uses it | AssetSphere source does not currently connect to it |

For this project, MySQL should stay the official source for business records. Redis would be an extra tool beside MySQL, not a replacement for it.

## What Redis could do for AssetSphere

### 1. Cache repeated reads

Caching means keeping a copy of a result that the application reads often.

Good first candidates could be:

- Active locations, brands, designations, and asset models from the catalog.
- Department and category lists that are read often and changed less often.
- A dashboard count that is requested frequently, if the database query becomes slow.

For example, the app could keep the active location list under a key such as:

    assetsphere:catalog:locations:active

The key is a name for the cached value. A prefix like assetsphere helps keep this app's data separate from other applications using the same Redis server.

### 2. Count and limit repeated actions

Redis can keep a short-lived counter. A future login protection feature could count failed attempts for an IP address or account and temporarily slow additional attempts.

This is not currently implemented in AssetSphere. It would require explicit rules for the limit, duration, reset behavior, and safe key design.

### 3. Share temporary state between app copies

If AssetSphere later ran as several application copies behind a load balancer, Redis could give those copies one shared place for temporary values. One app copy could store a value and another could read it.

MySQL already gives all app copies shared durable business data. Redis is useful for shared temporary or fast data, not as a new copy of all tables.

### 4. Pass work to separate workers

Today, AssetSphere publishes an asset event inside the Java process, and no event listener was found. Redis could be considered if the app later needed separate processes to handle events or background work.

Redis Pub/Sub broadcasts messages to connected listeners, but delivery is at-most-once: a listener that is disconnected can miss a message. Redis Streams keep an ordered log and support consumer groups, acknowledgements, and pending-message tracking. Streams are a better fit for work that needs to be retried, though the worker should still be safe if a message is processed more than once. [Redis Pub/Sub](https://redis.io/docs/latest/develop/pubsub/) · [Redis Streams](https://redis.io/docs/latest/develop/data-types/streams/)

Redis is not automatically an email or SMS service. A worker still needs a provider connection to deliver email or texts.

## How cache-aside works

A common Redis pattern is called cache-aside. In plain words, the application checks Redis first and asks MySQL when Redis has no answer.

    1. User requests a value.
    2. AssetSphere asks Redis for that value.
    3. If Redis has it, AssetSphere returns it. This is a cache hit.
    4. If Redis does not have it, AssetSphere reads MySQL. This is a cache miss.
    5. AssetSphere returns the MySQL result and stores a temporary copy in Redis.
    6. Later requests may use the copy instead of repeating the MySQL query.

Redis supports a TTL, meaning the cached copy automatically expires after a chosen amount of time. For example, a catalog list might be cached for five minutes. That duration is only an example; it must be chosen for the actual screen and how quickly changes need to appear. Redis documents cache-aside as caching reads with TTL-bounded staleness. [Redis cache-aside](https://redis.io/docs/latest/develop/use-cases/cache-aside/)

### What happens when information changes

Suppose an administrator renames a location.

1. AssetSphere validates the change.
2. AssetSphere saves the new name to MySQL.
3. AssetSphere removes the cached location list.
4. The next user request misses Redis, loads the new list from MySQL, and stores a fresh copy.

The removal in step 3 is called cache invalidation. If code forgets to remove a related cache entry, users can see the old value until its TTL expires. If too many cache keys are created for individual searches, Redis can also fill with copies that nobody uses again.

For this reason, caching needs a plan for both reading and invalidating data. Adding Redis without invalidation can make an application show stale data.

## Which Redis data types mean what

Redis has data structures built for different needs. These are examples, not a list of features currently used by AssetSphere. [Redis data types](https://redis.io/docs/latest/develop/data-types/)

| Redis type | Simple meaning | Possible example |
| --- | --- | --- |
| String | One value, such as text or a number | A cached dashboard JSON result or a short-lived attempt counter |
| Hash | A small record made of named fields | A cached summary with fields such as availableCount and assignedCount |
| Set | A collection where each member is unique | A temporary set of IDs already processed by a worker |
| Sorted set | Unique members arranged by a numeric score | Assets ranked by an expiry timestamp |
| List | An ordered sequence | A simple temporary work list |
| Stream | An append-only event log with consumer features | Work events processed by a separate notification worker |

The app should use only the Redis type that fits the job. For example, a cache does not need a stream, and a critical job queue should not be implemented as a disposable cache entry.

## How this would connect to the Java application

The current project has no Redis dependency or connection. If Redis were deliberately added, the Java side would need a Redis client library and configuration.

Spring Boot 3.5 provides a spring-boot-starter-data-redis starter. It auto-configures Spring Data Redis and, by default, uses the Lettuce client. Java services can receive helpers such as StringRedisTemplate or RedisTemplate through Spring dependency injection. [Spring Boot 3.5 Redis support](https://docs.spring.io/spring-boot/3.5/reference/data/nosql.html)

For simple method-result caching, Spring has:

- @Cacheable: check for a cached result; if missing, run the method and store its result.
- @CacheEvict: remove cached results after a successful change.
- @CachePut: always run the method and put its result into the cache.

Caching annotations must be enabled and configured; just placing an annotation on a method does not automatically create a Redis service. [Spring caching annotations](https://docs.spring.io/spring-framework/reference/integration/cache/annotations.html)

For counters, TTLs, or more specific Redis commands, Java code can use StringRedisTemplate or RedisTemplate directly.

## Docker ports in simple words

Redis normally listens on port 6379 inside its container.

There are two different ways AssetSphere might run:

- If both app and Redis run in the same Docker Compose project, the app should connect to the Redis service name and container port: redis:6379.
- If the Java app runs directly in IntelliJ on Windows and Docker maps the host port 6380 to the Redis container's port 6379, IntelliJ should connect to localhost:6380.

The host port is the door from Windows into Docker. The container port is the door used between containers. In an earlier local setup, Redis used host port 6380 because host port 6379 was already occupied. That port mapping alone does not wire the current AssetSphere app to Redis; the Compose service, app settings, and Java client must all be configured.

The current AssetSphere Compose file inspected for this guide does not define a Redis service.

## What to protect against

### Stale values

A cached copy can be old. Use a TTL and clear related keys when the underlying MySQL record changes. For data where even a short delay could cause a wrong decision, do not cache it unless the correctness rules are very clear.

### Redis being unavailable

If Redis is only a cache, AssetSphere should ideally continue by reading MySQL when Redis is unavailable. That fallback must be deliberately designed. Otherwise, a Redis connection error could turn a cache problem into a failed user request.

### Memory filling up

Redis stores its working data in memory. A cache should have a size limit and a policy for removing older or less-used keys. Redis supports policies such as removing keys used least recently. A cache can usually be rebuilt from MySQL after eviction. [Redis key eviction](https://redis.io/docs/latest/develop/reference/eviction/)

If the same Redis server also contains important non-cache values, an eviction policy intended for disposable cache data might remove data that was not intended to be disposable. Separate services or databases and clear key prefixes can help keep these purposes apart; persistence and recovery still need deliberate configuration.

### Persistence and recovery

If Redis only holds copies of MySQL data, it may be acceptable for the Redis contents to disappear and be rebuilt. If Redis stores work that must survive a restart, choose persistence and recovery settings intentionally.

Redis supports RDB snapshots and AOF write logs. An RDB file is a snapshot from a point in time. AOF records changes so Redis can replay them on restart. The recovery and data-loss trade-off depends on configuration. These options do not make Redis identical to MySQL or remove the need for backups and recovery planning. [Redis persistence](https://redis.io/docs/latest/operate/oss_and_stack/management/persistence/)

### Permissions and sensitive data

Redis should not be exposed publicly just to make it easy to connect. The app should use private networking, credentials, and encrypted connections where needed. Avoid putting passwords, raw access tokens, or unnecessary personal data in cache keys or values.

### Login and permission freshness

AssetSphere currently reloads active-user status, roles, and permissions from MySQL during JWT authentication. Caching those values could make a recent role removal or account deactivation take longer to affect access. If authentication data were cached, it would need short expiry or reliable invalidation. The current JWT flow does not require Redis.

### Duplicate background processing

A worker can sometimes receive or retry work after an interruption. For important jobs, make processing idempotent: doing the same work twice should not create two purchases or duplicate irreversible actions. Redis Streams provide message acknowledgements and pending-message tracking, but the application still needs safe retry logic.

## Redis compared with Kafka

They solve overlapping but different problems:

| Redis | Kafka |
| --- | --- |
| Often chosen for fast cache values, counters, and short-lived shared state | Often chosen for durable, replayable event logs and high-volume event distribution |
| Pub/Sub is simple, but a disconnected listener can miss messages | Designed around stored event logs and consumer offsets |
| Redis Streams add a log and consumer groups | Kafka is built primarily around event streaming |

AssetSphere currently uses neither. This comparison is only to explain that adding Redis does not automatically provide a full event platform or replace every use of Kafka.

## When AssetSphere should add Redis

Consider adding it if measurements show one of these problems:

- Repeated reads of the same data are making MySQL work too hard.
- The dashboard or catalog endpoints are measurably slow and suitable for bounded-staleness caching.
- Several app copies need shared rate-limit counters or short-lived state.
- Background events need a separate worker and need replay/acknowledgement behavior.

It may not be worth adding if the app has modest traffic and MySQL responds quickly. Redis adds another service to configure, secure, monitor, back up when needed, and troubleshoot.

A sensible first pilot—if a measured need appears—would be a low-risk, frequently read catalog list with a short TTL and a clear invalidation step. Keep all official records in MySQL and keep the application usable if the cache is empty.

## Bottom line

Redis is an optional fast helper. In AssetSphere it could cache repeated reads, hold temporary counters, or coordinate separate workers. The current application does none of those things with Redis: MySQL is the only configured database, and the Java code has no Redis connection.

