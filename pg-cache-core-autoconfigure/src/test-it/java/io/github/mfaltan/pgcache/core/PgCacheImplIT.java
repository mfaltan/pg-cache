package io.github.mfaltan.pgcache.core;

import io.github.mfaltan.pgcache.core.domain.PgBatchStore;
import io.github.mfaltan.pgcache.core.store.PgCacheStorageImpl;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.concurrent.CountDownLatch;

import static org.assertj.core.api.Assertions.assertThat;

//THIS NEEDS complete rework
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
    private PgCacheStorageImpl store;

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

        long keyA = 4842517480474861332L;
        long keyB = -3252387619131334262L;

        CountDownLatch firstLatch = new CountDownLatch(1);
        CountDownLatch secondLatch = new CountDownLatch(1);
        CountDownLatch thirdLatch = new CountDownLatch(1);
//A  4842517480474861332
//B -3252387619131334262
        Mockito.doAnswer(invocation -> {
            invocation.callRealMethod();
            var batch = invocation.getArgument(0, PgBatchStore.class);
          //  batch.entries().get(0).key().equals()
          //  latch.countDown();
            return null;
        }).when(store).processStore(Mockito.any(PgBatchStore.class));

        String v1 = service.compute("A");

        String v2 = service.compute("A");
        String v3 = service.compute("A");

        assertThat(service.getInvocationCount()).isEqualTo(1);

        String v4 = service.compute("B");

        assertThat(v1).isEqualTo(v2);
        assertThat(v2).isEqualTo(v3);
        assertThat(v4).isEqualTo("value-B-2");
        assertThat(service.getInvocationCount()).isEqualTo(2);

        String v5 = service.evict("A");
        assertThat(v5).isEqualTo("evict-A-3");

        String v6 = service.compute("A");
        assertThat(v6).isEqualTo("value-A-4");

        service.evictAll();

        String v7 = service.compute("A");
        assertThat(v7).isEqualTo("value-A-5");
    }


}
