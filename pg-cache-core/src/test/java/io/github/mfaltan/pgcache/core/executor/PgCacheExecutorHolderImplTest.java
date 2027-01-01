package io.github.mfaltan.pgcache.core.executor;

import io.github.mfaltan.pgcache.common.PgCacheProperties.AsyncProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PgCacheExecutorHolderImplTest {

    private static final int GET_THREADS = 1;
    private static final int STORE_THREADS = 2;
    private static final int CLEAR_THREADS = 3;
    private static final int EVICT_THREADS = 4;
    private static final int EVICT_EXPIRED_THREADS = 5;
    private static final int CLEAR_QUEUE_SIZE = 10;
    private static final int EVICT_EXPIRED_QUEUE_SIZE = 20;


    @InjectMocks
    private PgCacheExecutorHolderImpl holder;

    @Mock
    private AsyncProperties asyncProperties;

    @Mock
    private ThreadPoolTaskExecutor executor;

    @Test
    void should_properly_initialize_and_destroy() {
        //GIVEN
        PgCacheExecutorHolderImpl spiedHolder = spy(holder);
        stubThreadsCounts();

        when(asyncProperties.getClearQueueSize()).thenReturn(CLEAR_QUEUE_SIZE);
        when(asyncProperties.getEvictExpiredQueueSize()).thenReturn(EVICT_EXPIRED_QUEUE_SIZE);

        doNothing().when(spiedHolder).initializeExecutor(any(ThreadPoolTaskExecutor.class));
        doNothing().when(spiedHolder).shutdownExecutor(any(ThreadPoolTaskExecutor.class));

        //WHEN
        spiedHolder.initialize();
        var getExecutor = (ThreadPoolTaskExecutor) spiedHolder.getReadExecutor();
        var writeExecutor = (ThreadPoolTaskExecutor) spiedHolder.getStoreExecutor();
        var clearExecutor = (ThreadPoolTaskExecutor) spiedHolder.getClearExecutor();
        var evictExecutor = (ThreadPoolTaskExecutor) spiedHolder.getEvictExecutor();
        var evictExpired = (ThreadPoolTaskExecutor) spiedHolder.getEvictExpiredExecutor();

        spiedHolder.destroy();

        //THEN
        verifyNoMoreInteractions(asyncProperties);

        verifyExecutor(getExecutor, GET_THREADS, 0, spiedHolder);
        verifyExecutor(writeExecutor, STORE_THREADS, 0, spiedHolder);
        verifyExecutor(clearExecutor, CLEAR_THREADS, CLEAR_QUEUE_SIZE, spiedHolder);
        verifyExecutor(evictExecutor, EVICT_THREADS, 0, spiedHolder);
        verifyExecutor(evictExpired, EVICT_EXPIRED_THREADS, EVICT_EXPIRED_QUEUE_SIZE, spiedHolder);
    }

    @Test
    void should_throw_task_rejected_exception_when_executor_is_shutdown_when_waiting_for_capacity() {
        //GIVEN
        stubThreadsCounts();

        //WHEN + THEN
        CountDownLatch latch = new CountDownLatch(1);

        holder.initialize();
        var getExecutor = (ThreadPoolTaskExecutor) holder.getReadExecutor();
        var pool = getExecutor.getThreadPoolExecutor();
        var originalHandler = pool.getRejectedExecutionHandler();

        pool.setRejectedExecutionHandler((task, executor1) -> {
            latch.countDown();
            originalHandler.rejectedExecution(task, executor1);
        });

        CountDownLatch latch2 = new CountDownLatch(1);
        getExecutor.execute(() -> {
            try {
                latch2.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        AtomicReference<Exception> ex = new AtomicReference<>();
        var submitter = new Thread(() -> {
            try {
                getExecutor.execute(() -> {});
                latch.countDown();
                latch2.countDown();
            } catch (Exception e) {
                ex.set(e);
            }
        });


        try {
            submitter.start();
            assertThat(latch.await(1, TimeUnit.SECONDS)).isTrue();
            submitter.interrupt();
            submitter.join();
            holder.destroy();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        assertThat(ex.get()).isInstanceOf(TaskRejectedException.class);
        assertThat(ex.get().getCause().getMessage()).contains("Interrupted while waiting for executor capacity");
    }

    private void stubThreadsCounts() {
        when(asyncProperties.getReadThreads()).thenReturn(GET_THREADS);
        when(asyncProperties.getStoreThreads()).thenReturn(STORE_THREADS);
        when(asyncProperties.getClearThreads()).thenReturn(CLEAR_THREADS);
        when(asyncProperties.getEvictThreads()).thenReturn(EVICT_THREADS);
        when(asyncProperties.getEvictExpiredThreads()).thenReturn(EVICT_EXPIRED_THREADS);
    }

    @Test
    void should_initialize_executor(){
        //WHEN
        holder.initializeExecutor(executor);

        //THEN
        verify(executor).initialize();
    }

    @Test
    void should_shutdown_executor(){
        //WHEN
        holder.shutdownExecutor(executor);

        //THEN
        verify(executor).shutdown();
    }

    private static void verifyExecutor(ThreadPoolTaskExecutor getExecutor, int getThreads, int queue, PgCacheExecutorHolderImpl spiedHolder) {
        assertThat(getExecutor.getCorePoolSize()).isEqualTo(1);
        assertThat(getExecutor.getMaxPoolSize()).isEqualTo(getThreads);
        assertThat(getExecutor.getQueueCapacity()).isEqualTo(queue);
        verify(spiedHolder).initializeExecutor(getExecutor);
        verify(spiedHolder).shutdownExecutor(getExecutor);
    }
}