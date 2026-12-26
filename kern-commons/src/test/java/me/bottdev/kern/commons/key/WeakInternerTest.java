package me.bottdev.kern.commons.key;

import me.bottdev.kern.commons.WeakInterner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

class WeakInternerTest {

    private record Value(int number) {}

    @Test
    void equalKeys_areSameObject() {
        assertThat(SimpleTypedKey.of(String.class, "name")).isSameAs(SimpleTypedKey.of(String.class, "name"));
        assertThat(KeyUtils.key(String.class)).isSameAs(SimpleTypedKey.of(String.class, "name").qualified(null));
        assertThat(SimpleTypedKey.of(String.class)).isNotSameAs(SimpleTypedKey.of(String.class, "name"));
    }

    @Test
    void racingThreads_getSameObject() throws Exception {

        int threads = 4;
        WeakInterner<Value> interner = new WeakInterner<>();
        CyclicBarrier start = new CyclicBarrier(threads);

        try (var executor = Executors.newFixedThreadPool(threads)) {
            for (int round = 0; round < 2_000; round++) {
                int number = round;
                Callable<Value> task = () -> {
                    start.await();
                    return interner.intern(new Value(number));
                };
                Set<Value> results = Collections.newSetFromMap(new IdentityHashMap<>());
                for (var future : executor.invokeAll(Collections.nCopies(threads, task))) results.add(future.get());

                assertThat(results).hasSize(1);
            }
        }

    }

    @Test
    @Timeout(30)
    void unusedObjects_areCollected() throws InterruptedException {

        WeakInterner<Value> interner = new WeakInterner<>();
        List<Value> used = new ArrayList<>();
        for (int number = 0; number < 1_000; number++) {
            Value value = interner.intern(new Value(number));
            if (number < 10) used.add(value);
        }

        while (interner.size() > used.size()) {
            System.gc();
            Thread.sleep(10);
        }

        for (Value value : used) assertThat(interner.intern(new Value(value.number()))).isSameAs(value);

    }

}
