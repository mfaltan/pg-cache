package io.github.mfaltan.pgcache.core;

import io.github.mfaltan.pgcache.core.domain.PgBatchEvict;
import io.github.mfaltan.pgcache.core.domain.PgBatchRead;
import io.github.mfaltan.pgcache.core.domain.PgBatchStore;
import io.github.mfaltan.pgcache.core.store.PgCacheStorage;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.mockito.stubbing.Answer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(classes = TestBootstrap.class)
public class PgCacheImplIT {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16")
                    .withDatabaseName("pgcache")
                    .withUsername("postgres")
                    .withPassword("postgres");

    @MockitoSpyBean
    private PgCacheStorage storage;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {

        registry.add("pg-cache.enabled", () -> true);

        registry.add("pg-cache.datasource.url", postgres::getJdbcUrl);
        registry.add("pg-cache.datasource.username", postgres::getUsername);
        registry.add("pg-cache.datasource.password", postgres::getPassword);

        registry.add("pg-cache.write-datasource.url", postgres::getJdbcUrl);
        registry.add("pg-cache.write-datasource.username", postgres::getUsername);
        registry.add("pg-cache.write-datasource.password", postgres::getPassword);

        registry.add("pg-cache.admin-datasource.url", postgres::getJdbcUrl);
        registry.add("pg-cache.admin-datasource.username", postgres::getUsername);
        registry.add("pg-cache.admin-datasource.password", postgres::getPassword);

        registry.add("pg-cache.default-ttl-seconds", () -> 60);

        registry.add("pg-cache.caches.cache1.ttl-seconds", () -> 30);
    }

    @Autowired
    private ExpensiveService service;


    @Test
    void should_cache_result_after_first_call() {

        String key1 = "A";
        String key2 = "B";

        AtomicInteger counter = new AtomicInteger(0);

        List<CountDownLatch> latches = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            latches.add(new CountDownLatch(1));
        }

        Answer<Void> voidAnswer = createVoidAnswer(latches, counter);

        Mockito.doAnswer(voidAnswer).when(storage).processStore(Mockito.any(PgBatchStore.class));
        Mockito.doAnswer(voidAnswer).when(storage).processEvict(Mockito.any(PgBatchEvict.class));
        Mockito.doAnswer(voidAnswer).when(storage).processRead(Mockito.any(PgBatchRead.class));
        Mockito.doAnswer(voidAnswer).when(storage).clear("cache1");

        String v1 = service.compute(key1);
        waitForLatch(latches, 0); //waiting for read to finish
        waitForLatch(latches, 1); //waiting for store to finish

        String v2 = service.compute(key1);
        waitForLatch(latches, 2); //waiting for read to finish

        String v3 = service.compute(key2);
        waitForLatch(latches, 3); //waiting for read to finish
        waitForLatch(latches, 4); //waiting for store to finish

        service.evict(key1);
        waitForLatch(latches, 5); //waiting for evict to finish

        String v4 = service.compute(key1);
        waitForLatch(latches, 6); //waiting for read to finish
        waitForLatch(latches, 7); //waiting for store to finish

        String v5 = service.compute(key2);
        waitForLatch(latches, 8); //waiting for read to finish

        service.evictAll();
        waitForLatch(latches, 9); //waiting for clear to finish

        String v6 = service.compute(key1);
        waitForLatch(latches, 10); //waiting for read to finish
        waitForLatch(latches, 11); //waiting for store to finish

        String v7 = service.compute(key2);
        waitForLatch(latches, 12); //waiting for read to finish
        waitForLatch(latches, 13); //waiting for store to finish

        //assertions
        assertThat(v1).isEqualTo("value-A-1");
        assertThat(v2).isEqualTo(v1);
        assertThat(v3).isEqualTo("value-B-2");
        assertThat(v4).isEqualTo("value-A-3");
        assertThat(v5).isEqualTo(v3);
        assertThat(v6).isEqualTo("value-A-4");
        assertThat(v7).isEqualTo("value-B-5");
    }


    private static Answer<Void> createVoidAnswer(List<CountDownLatch> latches, AtomicInteger counter) {
        return invocation -> {
            invocation.callRealMethod();
            latches.get(counter.get()).countDown();
            counter.incrementAndGet();
            return null;
        };
    }

    private void waitForLatch(List<CountDownLatch> latches, int index) {
        try {
            boolean b = latches.get(index).await(100, TimeUnit.SECONDS);
            if (!b) {
                throw new RuntimeException("Latch with index " + index + " was not counted down in time");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }
}
