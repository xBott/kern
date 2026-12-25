package me.bottdev.kern.commons;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

class LazyTest {

    @RepeatedTest(20)
    void compute_fromManyThreads_runsSupplierOnce() throws Exception {

        int threads = 8;
        AtomicInteger calls = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        Lazy<Object> lazy = Lazy.of(() -> {
            calls.incrementAndGet();
            Thread.yield();
            return new Object();
        });

        List<Object> values = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            List<Future<Object>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return lazy.compute();
                }));
            }
            start.countDown();
            for (Future<Object> future : futures) values.add(future.get());
        }

        assertThat(calls).hasValue(1);
        assertThat(values).allSatisfy(value -> assertThat(value).isSameAs(values.getFirst()));

    }

    @Test
    void compute_afterSupplierFailure_triesAgain() {

        AtomicInteger calls = new AtomicInteger();
        Lazy<String> lazy = Lazy.of(() -> {
            if (calls.incrementAndGet() == 1) throw new IllegalStateException("first call");
            return "value";
        });

        assertThatIllegalStateException().isThrownBy(lazy::compute);
        assertThat(lazy.compute()).isEqualTo("value");

    }

}
