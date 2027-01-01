# pg-cache

`pg-cache` is a PostgreSQL-backed cache for Spring Boot. It implements Spring's
`Cache` and `CacheManager` abstractions, so applications can use familiar
annotations such as `@Cacheable`, `@CachePut`, and `@CacheEvict`.

One local Docker benchmark sample showed about 10% higher throughput for
PostgreSQL than Redis; results depend on the environment.

The project targets Java 21 and Spring Boot 4.2.1. This repository currently
builds version `1.0.0-SNAPSHOT`.

## Features

- One PostgreSQL partition per enabled cache.
- Per-cache and default time-to-live (TTL).
- Asynchronous, batched reads, writes, and per-key evictions.
- Asynchronous whole-cache clear and expired-entry cleanup.
- JSON-based default key serialization and configurable typed value serializers.
- Optional per-cache Resilience4j circuit breakers.
- Optional Micrometer cache metrics.
- Separate read, write, and administrative PostgreSQL data sources.
- No-op behavior for disabled or unconfigured cache names.

## Build and install

To build and install the current snapshot in your local Maven repository:

```bash
mvn -DskipTests install
```

Then add the starter to a Spring Boot application:

```xml
<dependency>
    <groupId>io.github.mfaltan</groupId>
    <artifactId>pg-cache-starter</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

For a published release, use its released version instead.

## Enable and configure

Core auto-configuration is active when `pg-cache.enabled` is `true`. The
starter also enables Spring caching and scheduled cleanup. Define the cache
names your application will use under `pg-cache.caches`:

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
  default-get-timeout-ms: 1000
  cleanup-enabled: true
  cleanup-limit: 1000
  cleanup-cron: "0 */30 * * * *"
  caches:
    products:
      ttl-seconds: 300
      get-timeout-ms: 1500
    reports:
      disabled: true
```

The password is shown as an environment variable: do not commit production
credentials. The cache names under `pg-cache.caches` form an allowlist:

- Enabled caches are initialized at application startup. The configured
  database user must be able to create the parent table, expiration index, and
  cache partitions.
- A cache configured with `disabled: true` is a no-op cache.
- Asking the manager for a cache name absent from the map logs a warning and
  returns a temporary no-op cache.
- A configured cache that cannot be initialized fails application startup.

The default table name is `cache_data`. Each enabled cache receives a partition
named from the parent table and cache name.

### Data sources

By default, pg-cache creates a read data source using the application's
`spring.datasource` connection details and pg-cache's pool settings. The write
data source defaults to the read data source; the administrative data source
defaults to the write data source. Configure the roles separately when you
need distinct pools or database permissions:

```yaml
pg-cache:
  datasource:
    url: ${DATABASE_URL}
    username: ${CACHE_READ_USER}
    password: ${CACHE_READ_PASSWORD}
    maximum-pool-size: 30
    data-source-properties:
      "[prepareThreshold]": "1"
      "[preparedStatementCacheQueries]": "256"
  write-datasource:
    url: ${DATABASE_URL}
    username: ${CACHE_WRITE_USER}
    password: ${CACHE_WRITE_PASSWORD}
    maximum-pool-size: 10
    data-source-properties:
      "[reWriteBatchedInserts]": "true"
  admin-datasource:
    url: ${DATABASE_URL}
    username: ${CACHE_ADMIN_USER}
    password: ${CACHE_ADMIN_PASSWORD}
    maximum-pool-size: 2
    data-source-properties:
      "[preparedStatementCacheSizeMiB]": "5"
```

Reads use `datasource`; inserts, updates, per-key evictions, and expired-entry
cleanup use `write-datasource`; schema setup and whole-cache clears use
`admin-datasource`. The read configuration falls back to Spring's datasource
when `pg-cache.datasource.url` is not set. A custom write or administrative
datasource is selected when its username is configured; otherwise the preceding
role's datasource is reused.

The datasource settings include `driver-class-name`,
`maximum-pool-size`, `minimum-idle`, `connection-timeout-ms`,
`idle-timeout-ms`, and `max-lifetime-ms`. The default JDBC driver is
`org.postgresql.Driver`. Use `data-source-properties` under each datasource
role to pass any JDBC-driver-specific properties to HikariCP. The map keys are
the exact driver property names and the values are strings. Bracket and quote
case-sensitive or special-character keys (as in the example) to preserve their
exact names during Spring Boot configuration binding. Configure the maps
independently to use different driver properties for read, write, and admin
connections. No driver-specific properties are added by default. If the read
datasource inherits its connection details from `spring.datasource`, its
`pg-cache.datasource.data-source-properties` are still applied.

## Use Spring cache annotations

Use the `pgCacheManager` bean and a cache name declared in
`pg-cache.caches`:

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
        // The entry is evicted asynchronously.
    }
}
```

Spring's `@CachePut` and other operations supported by the Spring `Cache`
contract can also use this manager. `put`, `evict`, and `clear` enqueue work;
they do not wait for the database operation to finish.

## Serialization

Every enabled cache needs a configured value serializer. Provide a
`PgCacheSerializerConfiguration` bean. If a cache does not specify a key
serializer, the default Jackson-based `PgCacheKeySerializerDefault` is used:

```java
@Bean
PgCacheSerializerConfiguration pgCacheSerializerConfiguration() {
    return PgCacheSerializerConfiguration.builder()
        .serializerConfiguration("products", productKeySerializer, productValueSerializer)
        .serializerConfiguration("reports", reportValueSerializer)
        .build();
}
```

Implement `PgCacheKeySerializer` when the default key encoding is unsuitable.
Implement `PgCacheValueSerializer<T>` for each cache's value type; the
serializer is responsible for retaining any type information needed during
deserialization, including generic element types such as `List<Product>`.
Missing value-serializer configuration for an enabled cache prevents that
cache from being initialized.

## Reads, batching, and asynchronous behavior

Cache operations use separate queues and batch services for reads, stores, and
per-key evictions. Each batch service has a queue worker. When an entry arrives,
the worker takes it and drains up to the configured number of additional
entries, then submits that batch to its operation executor. This combines
nearby requests into fewer JDBC operations; it does not wait for a batching
window or timer.

`Cache.get(key)` performs its database read through this asynchronous pipeline,
but waits for that read before returning to its caller. The global
`default-get-timeout-ms` setting is in milliseconds and defaults to 1,000 ms;
set `get-timeout-ms` under `pg-cache.caches.<name>` to override it for one cache.
On timeout, `get` records a failed operation and returns no value.
`Cache.retrieve(key)` and
`Cache.retrieve(key, valueLoader)` expose Spring's future-based retrieval API:
the first completes with a `ValueWrapper` or `null`, and the loader overload
completes with the value. Their timeouts are configurable in seconds. The
default timeouts are five seconds for retrieval without a loader and 30 seconds
with a loader. A future timing out does not guarantee that already-submitted
database or loader work is cancelled.

`put` and per-key `evict` return after adding an entry to their batch queue.
`clear` and `evictExpired` submit asynchronous work to their respective
executors. Database failures are reflected in metrics and, for reads, as no
value; applications should not treat an asynchronous write or eviction call
returning as confirmation that its SQL operation has completed.

The asynchronous settings live under `pg-cache.async`:

| Property | Default | Purpose |
| --- | ---: | --- |
| `read-threads` | `2` | Maximum read-operation executor threads |
| `store-threads` | `2` | Maximum store-operation executor threads |
| `evict-threads` | `1` | Maximum per-key eviction executor threads |
| `clear-threads` | `1` | Maximum whole-cache clear executor threads |
| `evict-expired-threads` | `1` | Maximum expired-entry cleanup executor threads |
| `read-drain-size` | `20` | Additional read entries drained into a batch |
| `store-drain-size` | `20` | Additional store entries drained into a batch |
| `evict-drain-size` | `20` | Additional eviction entries drained into a batch |
| `clear-queue-size` | `2147483647` | Clear executor queue capacity |
| `evict-expired-queue-size` | `2147483647` | Expired-entry executor queue capacity |

Each batch worker first takes one entry, then drains up to the configured
`*-drain-size` more entries. Read, store, and eviction batches use separate
operation executors. The clear and expired-entry executor queue capacities can
be configured; the executor rejection handler applies backpressure by waiting
to enqueue work. If that wait is interrupted, submission is rejected. Configure
thread and queue values according to database capacity and acceptable
backpressure.

The future-retrieval timeouts are top-level pg-cache settings, not members of
`async`:

```yaml
pg-cache:
  async-get-timeout: 5
  async-get-with-loader-timeout: 30
```

## TTL and expired-entry cleanup

The default entry TTL is 1,800 seconds (30 minutes). Set `ttl-seconds` on a
cache to override it. Expired entries are treated as absent during reads.

Expired-entry cleanup is disabled by default. When enabled, the scheduled job
uses `cleanup-cron`, whose default is every 30 minutes, and asks each configured
cache to remove up to `cleanup-limit` expired rows per run. The default limit is
1,000. This cleanup is separate from read-time expiration checks.

The generated cleanup-job trace identifier is stored in the MDC under
`pg-cache.trace-id-key`, which defaults to `traceId`.

## Metrics

Metrics are disabled by default. Set `pg-cache.metrics.enabled: true` and
provide a Micrometer `MeterRegistry` bean to enable the built-in Micrometer
factory. For example, add a registry implementation such as
`micrometer-registry-prometheus`. If metrics are disabled, Micrometer is absent,
or there is no registry bean, pg-cache uses its no-op metrics factory. An
application-provided `PgCacheMetricsFactory` can replace the default.

The Micrometer implementation registers counters named `pg.cache`, tagged
with `cache` (the cache name) and `event`. Positive counts are added; zero and
negative counts are ignored.

| Event | Meaning |
| --- | --- |
| `hit` | A read found an unexpired row whose stored serialized key matches the requested key. |
| `miss` | A read found no row or no value. |
| `upsert` | Number of rows inserted or updated by store batches. |
| `collision` | A hash mapped to a different serialized key on read, or store entries sharing a cache/hash key were deduplicated within a batch. |
| `evict` | Number of rows removed by per-key evictions. |
| `evictExpired` | Number of expired rows removed by cleanup. |
| `clear` | Successful whole-cache clear operations. |
| `fail` | Failed cache operations, including read timeouts, loader/serialization failures, and store or eviction failures. |

A failed read can contribute to both `fail` and `miss`: a read failure is
returned to the cache lookup as no value. A hash collision is counted as
`collision` and treated as absent. Clear metrics count operations; eviction and
cleanup metrics count rows removed.

## Resilience4j

Resilience is disabled by default. Set
`pg-cache.resilience.enabled: true` and provide Resilience4j on the application
classpath, including a `CircuitBreakerRegistry`, to enable the integration.
Without the property or required Resilience4j classes, pg-cache uses its no-op
resilience implementation. A breaker is created per cache and named
`<prefix>-<cache-name>`; `pg-cache.resilience.prefix` defaults to `pg-cache`.

Configure the breaker through Resilience4j's Spring properties, for example:

```yaml
pg-cache:
  resilience:
    enabled: true
    prefix: pg-cache

resilience4j:
  circuitbreaker:
    instances:
      pg-cache-products:
        sliding-window-size: 10
        minimum-number-of-calls: 5
        failure-rate-threshold: 50
```

The starter includes the pg-cache resilience adapter and auto-configuration,
but Resilience4j dependencies are provided rather than imposed transitively.
Add the Resilience4j Spring Boot integration appropriate for your application
when using circuit breakers.

## Storage details

The library creates a partitioned parent table and an expiration index during
initialization. Each enabled cache is stored in its own PostgreSQL unlogged
partition. Cache keys are serialized and hashed for the database key; the
serialized key is also stored and checked on reads to detect hash collisions.
The database key is a 64-bit value derived from a Murmur3 128-bit hash of the
serialized key. Values are stored as serialized bytes with an expiration
timestamp.

Store batches use PostgreSQL upserts. If multiple entries for the same cache
and hash key occur in one batch, the last entry is retained for the database
operation and the skipped entries contribute to the collision metric. Reads
are issued as a batch query; per-key evictions are issued as a batch delete.
Whole-cache clear uses `TRUNCATE`; expired cleanup deletes a limited number of
rows using `FOR UPDATE SKIP LOCKED`.

Unlogged partitions are intended for disposable cache data: PostgreSQL does
not preserve them across crash recovery and does not replicate them to standby
servers. Do not use pg-cache as the authoritative store for application data.

Cache values are bound as JDBC parameters. PostgreSQL identifiers cannot be
bound as parameters, so configured cache names and the table name are used to
construct schema statements. Keep these settings trusted and do not derive
cache names from user-controlled input.

## Run the example applications

The repository includes two runnable applications:

- [`pg-cache-example-app`](pg-cache-example-app/) demonstrates cache annotations,
  multiple cache managers, per-cache settings, and custom serializers.
- [`pg-cache-performance-test`](pg-cache-performance-test/) compares
  PostgreSQL-backed caching with Redis and provides benchmark and chaos-test
  endpoints.

Build the performance application and its dependencies:

```bash
mvn -pl pg-cache-performance-test -am -DskipTests package
```

The performance application expects PostgreSQL on `localhost:5433` and Redis
on `localhost:6379`. Start PostgreSQL from the repository root:

```bash
docker compose -f pg-cache-performance-test/docker-compose.yml up -d
```

The compose file starts PostgreSQL 17 and creates separate read, write, and
administrative users on first initialization. The `local` Spring profile
provides their development passwords. Initialization scripts run only when
the data volume is first created.

Start Redis on the expected port:

```bash
docker run --name pg-cache-redis -p 6379:6379 -d redis
```

Run the app with the local profile:

```bash
java -jar pg-cache-performance-test/target/pg-cache-performance-test-1.0.0-SNAPSHOT.jar --spring.profiles.active=local
```

The endpoints are `/perf-test/benchmark?usePgCache=true|false` and
`/perf-test/chaos?usePgCache=true|false`. `true` (the default) selects
PostgreSQL; `false` selects Redis. Each test clears its selected cache before
running.

The benchmark generates one million requests from 20,000 keys, shuffles them,
warms a subset using 10 worker threads, waits five seconds for asynchronous
cache work, and measures the full shuffled workload using 32 worker threads.
The warm-up submits 10,000 requests (1% of the measured workload), covering
the first 10,000 of the 20,000 keys. The returned `totalMillis` and
`opsPerSeconds` describe only the measurement phase. The chaos test runs one
million requests (200,000 keys repeated five times) in parallel without a
separate warm-up phase.

One local benchmark sample, with both PostgreSQL and Redis running in Docker,
produced:

| Backend | Total time (ms) | Throughput (ops/s) |
| --- | ---: | ---: |
| PostgreSQL | 65,064 | 15,369.48 |
| Redis | 71,797 | 13,928.16 |

PostgreSQL delivered about 10.3% higher throughput in this run. These numbers
are illustrative, not a general performance guarantee; results depend on the
machine, container resources, database and Redis settings, connection pools,
and runtime load.

Stop PostgreSQL with:

```bash
docker compose -f pg-cache-performance-test/docker-compose.yml down
```

The PostgreSQL data volume is retained. Stop and remove the Redis container
with `docker stop pg-cache-redis` and `docker rm pg-cache-redis`.

## Modules

| Artifact | Purpose |
| --- | --- |
| `pg-cache-starter` | Spring Boot starter assembling core, resilience, and metrics modules |
| `pg-cache-core` | Cache manager, cache implementation, batching, serializers, and storage |
| `pg-cache-core-autoconfigure` | Core Spring Boot auto-configuration |
| `pg-cache-common` | Shared configuration properties and types |
| `pg-cache-resilience` | Resilience interfaces and no-op implementation |
| `pg-cache-resilience-4j` | Resilience4j-backed implementation |
| `pg-cache-resilience-autoconfigure` | Resilience Spring Boot auto-configuration |
| `pg-cache-metrics` | Metrics interfaces and no-op implementation |
| `pg-cache-metrics-micrometer` | Micrometer-backed implementation |
| `pg-cache-metrics-autoconfigure` | Metrics Spring Boot auto-configuration |

## License

This project is licensed under the Apache License 2.0. See [LICENSE](LICENSE).
