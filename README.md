# pg-cache

`pg-cache` is a high-performance PostgreSQL cache for Spring Boot. It implements
Spring's cache abstraction, so applications can use familiar annotations such
as `@Cacheable` and `@CacheEvict`.

> **Local comparison with Redis:** pg-cache delivered **more than 50% higher
> throughput**.
> [See the performance-test methodology and full results](#performance-test-details).

The project targets Java 21 and Spring Boot 4.2.1. The repository currently
builds as `1.0.0-SNAPSHOT`; use the version published to Maven Central when it
becomes available.

## Features

- Implements Spring's `Cache` and `CacheManager` APIs.
- Creates a PostgreSQL partition for each configured cache at startup and
  stores serialized keys, values, and expiration timestamps.
- Supports a default TTL and per-cache TTL overrides.
- Can disable individual caches or the integration as a whole.
- Uses a configured key serializer and a typed value serializer for each cache.
- Supports asynchronous cache writes and clears, plus scheduled expired-entry
  cleanup.
- Offers an optional Resilience4j circuit-breaker integration.
- Provides optional Micrometer metrics integration scaffolding.
- Supports separate PostgreSQL data sources for reads, writes, and
  administrative operations.

## Add the dependency

Add the pg-cache starter:

```xml
<properties>
    <pg-cache.version>1.0.0</pg-cache.version>
</properties>
```

Then add the starter dependency:

```xml
<dependency>
    <groupId>io.github.mfaltan</groupId>
    <artifactId>pg-cache-starter</artifactId>
    <version>${pg-cache.version}</version>
</dependency>
```

Replace `1.0.0` with a version actually available from Maven Central. The
repository currently builds as `1.0.0-SNAPSHOT`.

## Configure PostgreSQL

The cache uses the application's `spring.datasource` by default. Enable the
integration with `pg-cache.enabled`:

```yaml
spring:
  datasource:
    url: ${DATABASE_URL}
    username: ${DATABASE_USER}
    password: ${DATABASE_PASSWORD}

pg-cache:
  enabled: true
  table-name: cache_data
  default-ttl-seconds: 1800
  cleanup-enabled: true
  cleanup-limit: 1000
  cleanup-cron: "0 */30 * * * *"
  caches:
    products:
      ttl-seconds: 300
    reports:
      disabled: true
```

The `password` example uses an environment variable; do not put production
credentials in source control.

Entries under `pg-cache.caches` are the allowlist of cache names. Enabled
caches are initialized at application startup; entries with `disabled: true`
remain no-op caches. Requests for names not listed in `pg-cache.caches` log a
warning and use a no-op cache. A configured cache that cannot be initialized
causes application startup to fail. The database user must have the permissions
required to create the table, index, and configured cache partitions. The
default table name is `cache_data`; `pg-cache.table-name` changes it.

If you need separate database credentials or connection pools, configure
`pg-cache.datasource`, `pg-cache.write-datasource`, and
`pg-cache.admin-datasource`. The read data source defaults to the application's
Spring data source. The write data source defaults to the read data source, and
the administrative data source defaults to the write data source.

### Why three data sources?

The three roles let you size pools and grant permissions independently:

- **Read (`datasource`)** handles cache lookups. A larger read pool can help
  when the application has many concurrent cache reads.
- **Write (`write-datasource`)** handles inserts/updates, per-key removals, and
  expired-entry cleanup. Keeping this pool separate can prevent write work from
  consuming connections reserved for reads.
- **Administrative (`admin-datasource`)** handles table, index, and partition
  creation, as well as whole-cache clears (`TRUNCATE`). It can use credentials
  with schema-management privileges, while the regular read and write users
  avoid those privileges.

Separate accounts are optional. If you do not configure them, the library
reuses the read connection for writes and the write connection for
administrative operations. For least privilege, configure distinct users and
grant each only the operations needed for its role. Set each pool's
`maximum-pool-size` to suit its expected load and the database's connection
limit.

For example, the following gives reads a larger pool and reserves
administrative credentials for schema and cache-wide operations:

```yaml
pg-cache:
  datasource:
    url: ${DATABASE_URL}
    username: ${CACHE_READ_USER}
    password: ${CACHE_READ_PASSWORD}
    maximum-pool-size: 30
  write-datasource:
    url: ${DATABASE_URL}
    username: ${CACHE_WRITE_USER}
    password: ${CACHE_WRITE_PASSWORD}
    maximum-pool-size: 10
  admin-datasource:
    url: ${DATABASE_URL}
    username: ${CACHE_ADMIN_USER}
    password: ${CACHE_ADMIN_PASSWORD}
    maximum-pool-size: 2
```

## Use Spring's cache annotations

Once `pg-cache.enabled` is `true`, caching is enabled by the starter. Use the
`pgCacheManager` bean in Spring's cache annotations:

```java
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class ProductService {

    @Cacheable(cacheNames = "products", cacheManager = "pgCacheManager", key = "#id")
    public Product findById(long id) {
        return loadProduct(id);
    }

    @CacheEvict(cacheNames = "products", cacheManager = "pgCacheManager", key = "#id")
    public void invalidate(long id) {
        // The cache entry is evicted after this method runs.
    }
}
```

The cache name in `cacheNames` must be listed under `pg-cache.caches`; it
selects the PostgreSQL partition and its configuration.

## Serialization

Configure value serialization for every enabled cache by providing a
`PgCacheSerializerConfiguration` bean. The generic `PgCacheValueSerializer<T>`
owns the type information it needs to deserialize that cache's values; cache
keys are serialized separately by `PgCacheKeySerializer`. A cache can supply a
custom key serializer, or omit it to use the overridable Jackson-based
`PgCacheKeySerializerDefault` bean:

```java
@Bean
PgCacheSerializerConfiguration pgCacheSerializerConfiguration() {
    return PgCacheSerializerConfiguration.builder()
        .serializerConfiguration("products", productKeySerializer, productValueSerializer)
        .serializerConfiguration("reports", reportValueSerializer)
        .build();
}
```

Implement `PgCacheKeySerializer` only when the default key serialization is
not suitable, and implement `PgCacheValueSerializer<T>` for each cache's value
type. For example, a list-valued cache can use a
`PgCacheValueSerializer<List<Product>>` whose Jackson `TypeReference` retains
the full generic element type. Startup fails if an enabled cache has no pair
configured.

## TTL, cleanup, and asynchronous operations

The default entry lifetime is 30 minutes (`default-ttl-seconds`). Set
`ttl-seconds` under a cache's name to override it. Expired entries are ignored
when read. Cleanup is disabled by default; enable it with
`cleanup-enabled: true`. Cleanup runs on the configured cron schedule and
removes at most `cleanup-limit` expired entries per cache on each run.

Asynchronous writes and clears are disabled by default. Enable them and tune
their thread and queue sizes as needed:

```yaml
pg-cache:
  async:
    enabled: true
    write-threads: 4
    write-queue: 100
    clear-threads: 2
    clear-queue: 50
```

The write and clear executors have bounded queues: `write-queue` limits queued
writes and evictions, while `clear-queue` limits queued clears. When an
executor's worker threads and queue are full, its default rejection policy
rejects new tasks with a `TaskRejectedException` instead of allowing the queue
to grow without bound. The cache logs a warning and skips a rejected write,
eviction, expired-entry cleanup, or clear; the `TaskRejectedException` is not
propagated to the caller. Increasing a queue capacity only delays rejection if
work continues to arrive faster than it can be processed.

Asynchronous cache retrieval uses the `async-get-timeout` and
`async-get-with-loader-timeout` settings, in seconds.

## Resilience4j integration

The single `pg-cache-starter` includes the resilience auto-configuration, but
does not pull in Resilience4j. Add the Resilience4j Spring Boot integration to
your application to activate circuit breakers. Without Resilience4j on the
classpath, the core integration uses its no-op resilience implementation.

A breaker is created for each cache. Its name is `<prefix>-<cache-name>`; the
default prefix is `pg-cache`. Configure it using Resilience4j's normal Spring
Boot properties:

```yaml
pg-cache:
  resilience:
    prefix: pg-cache

resilience4j:
  circuitbreaker:
    instances:
      pg-cache-products:
        sliding-window-size: 10
        minimum-number-of-calls: 5
        failure-rate-threshold: 50
```

For example, add `resilience4j-spring-boot4` alongside the pg-cache starter.
The circuit-breaker dependencies are provided by the library modules rather
than transitively imposed, so the no-op implementation remains active when
Resilience4j is not on the application classpath.

## Metrics integration

The starter includes metrics auto-configuration and the Micrometer
implementation module, but does not impose a Micrometer registry dependency on
applications. Set `pg-cache.metrics.enabled` to `true` and add a Micrometer
registry implementation (for example, `micrometer-registry-prometheus`) to use
the Micrometer-backed factory when a `MeterRegistry` bean is available:

```yaml
pg-cache:
  metrics:
    enabled: true
```

Metrics are disabled by default. When disabled, pg-cache selects its no-op
factory. When enabled without Micrometer on the classpath or without a
`MeterRegistry` bean, it also falls back to the no-op factory. Applications can
provide their own `PgCacheMetricsFactory` bean to override the enabled-mode
default. The Micrometer implementation publishes the `pg.cache` counter with
`cachename` and `event` tags. Event values are `hit`, `miss`, `evict`,
`evictExpired`, `clear`, and `fail`.

Eviction counters add the number of rows removed; the other counters increment
once per event. Put operations are not currently instrumented.

## How storage works

The library creates a partitioned parent table named by `pg-cache.table-name`.
Each cache gets its own PostgreSQL **unlogged** partition. Cache keys are
serialized and hashed for the database key; the serialized key is also stored
to verify matches. Values are serialized bytes, with an expiration timestamp
used to enforce TTL.

Unlogged tables are intended for disposable cache data: PostgreSQL does not
preserve them across crash recovery, and they are not replicated to standby
servers. Do not use this cache as the authoritative store for application data.

### Why JDBC instead of JPA?

The cache store uses direct JDBC because its database operations are small and
specific to a high-volume cache: upserting serialized bytes, looking up entries,
deleting expired rows in limited batches, and managing PostgreSQL partitions.
These operations do not need entity relationships or a persistence context.
Using JDBC keeps the data path explicit and avoids introducing ORM mapping and
entity lifecycle overhead for data that is only a disposable cache entry.

Values in the cache data operations—such as keys, serialized bytes, TTL
timestamps, and cleanup limits—are bound through JDBC `PreparedStatement`
parameters rather than concatenated into SQL. This keeps those values as data,
not executable SQL. Prepared statements cannot bind SQL identifiers, and
partition creation also formats the cache name into its SQL statement. Cache
names are taken only from the trusted `pg-cache.caches` configuration and used
at startup; do not derive configured cache names from user-controlled input.

## Modules

| Artifact | Purpose |
| --- | --- |
| `pg-cache-starter` | Spring Boot starter including core, resilience, and metrics auto-configuration |
| `pg-cache-core` | Cache manager, cache implementation, serializers, and store |
| `pg-cache-core-autoconfigure` | Spring Boot core auto-configuration |
| `pg-cache-common` | Shared configuration and types |
| `pg-cache-resilience` | Resilience interfaces and no-op implementation |
| `pg-cache-resilience-4j` | Resilience4j-backed implementation |
| `pg-cache-resilience-autoconfigure` | Spring Boot Resilience4j auto-configuration |
| `pg-cache-metrics` | Metrics interfaces and no-op implementation |
| `pg-cache-metrics-micrometer` | Micrometer-backed metrics implementation |
| `pg-cache-metrics-autoconfigure` | Spring Boot metrics auto-configuration |

### Example and performance-test applications

These are runnable repository demos, not artifacts to add as dependencies:

- [`pg-cache-example-app`](pg-cache-example-app/) demonstrates using
  the starter in a Spring Boot application. It includes `@Cacheable` and
  `@CacheEvict` examples, per-cache settings, custom serializers, and use of
  more than one Spring `CacheManager`.
- [`pg-cache-performance-test`](pg-cache-performance-test/) compares
  PostgreSQL caching with Redis using the same workload. Its endpoints run a
  throughput benchmark and a concurrent-load (“chaos”) test.

#### Performance test details

Start the performance app's PostgreSQL instance with
`docker compose -f pg-cache-performance-test/docker-compose.yml up -d`.
It listens on host port `5433` to avoid conflicting with a locally installed
PostgreSQL server. The initialization script creates separate read, write, and
administrative users; activate the `local` Spring profile to load their
development passwords. The initialization script runs only when Docker creates
a fresh data volume. Run the app with
`mvn -pl pg-cache-performance-test -am -DskipTests package`, then run
`java -jar pg-cache-performance-test/target/pg-cache-performance-test-1.0.0-SNAPSHOT.jar --spring.profiles.active=local`.
Stop PostgreSQL with
`docker compose -f pg-cache-performance-test/docker-compose.yml down`; its data
volume is retained.

The performance-test app exposes two endpoints under `/perf-test`:

- `/chaos?usePgCache=true|false` runs concurrent cache requests using a
  parallel stream, without a separate warm-up phase.
- `/benchmark?usePgCache=true|false` warms the cache with 10% of the workload,
  then measures the full workload using 32 worker threads.

The parameter defaults to `true` for PostgreSQL; set it to `false` to use
Redis. Both modes start by clearing the selected cache. Each mode creates
200,000 distinct request keys and invokes the same `@Cacheable` service method
five times per key, for 1,000,000 calls. The service generates a random list of
UUIDs on cache misses. The returned `totalMillis` and `opsPerSeconds` cover the
timed phase; the benchmark's warm-up is excluded.

One local sample run produced these results, with PostgreSQL installed natively
and Redis running in Docker:

| Test | Backend | Total time (ms) | Throughput (ops/s) |
| --- | --- | ---: | ---: |
| Chaos | PostgreSQL | 64,350 | 15,540.02 |
| Chaos | Redis | 105,805 | 9,451.35 |
| Benchmark | PostgreSQL | 76,074 | 13,145.10 |
| Benchmark | Redis | 117,141 | 8,536.72 |

In this run, PostgreSQL delivered about 64% higher throughput than Redis in
chaos mode and 54% higher throughput in benchmark mode. Treat these numbers as
illustrative, not as a general performance guarantee: results depend on the
machine, database and Redis configuration, connection pools, deployment setup,
and runtime load.

## License

This project is licensed under the Apache License 2.0. See [LICENSE](LICENSE).
