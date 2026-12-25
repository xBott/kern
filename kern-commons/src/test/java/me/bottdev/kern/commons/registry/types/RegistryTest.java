package me.bottdev.kern.commons.registry.types;

import me.bottdev.kern.commons.key.SimpleTypedKey;
import me.bottdev.kern.commons.key.TypedKey;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegistryTest {

    private static final int ROUNDS = 3_000;
    private static final TypedKey<Integer> KEY = SimpleTypedKey.of(Integer.class);

    @Test
    void register_succeedsOnce_whenThreadsRace() throws Exception {

        for (int round = 0; round < ROUNDS; round++) {
            var simple = new SimpleRegistry<String, Integer>();
            var typed = new SimpleTypedKeyRegistry<Number>();
            var byClass = new ClassToInstanceRegistry<Number>();

            assertThat(successes(() -> simple.register("key", 1))).isEqualTo(1);
            assertThat(successes(() -> typed.register(KEY, 1))).isEqualTo(1);
            assertThat(successes(() -> byClass.register(Integer.class, 1))).isEqualTo(1);
        }

    }

    @Test
    void registerIfAbsent_computesOnce_whenThreadsRace() throws Exception {

        for (int round = 0; round < ROUNDS; round++) {
            var simple = new SimpleRegistry<String, Integer>();
            var typed = new SimpleTypedKeyRegistry<Number>();
            var byClass = new ClassToInstanceRegistry<Number>();
            var computed = new AtomicInteger();

            successes(() -> simple.registerIfAbsent("key", _ -> computed.incrementAndGet()));
            successes(() -> typed.registerIfAbsent(KEY, _ -> computed.incrementAndGet()));
            successes(() -> byClass.registerIfAbsent(Integer.class, _ -> computed.incrementAndGet()));

            assertThat(computed).hasValue(3);
        }

    }

    private static final ExecutorService THREADS = Executors.newFixedThreadPool(2, Thread.ofPlatform().daemon().factory());

    /// Runs the action in two threads at the same time and returns how many of them did not throw.
    private static int successes(Callable<?> action) throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<Boolean> task = () -> {
            start.await();
            try {
                action.call();
                return true;
            } catch (IllegalStateException ex) {
                return false;
            }
        };
        int succeeded = 0;
        for (Future<Boolean> future : THREADS.invokeAll(List.of(task, task))) if (future.get()) succeeded++;
        return succeeded;
    }

    @Test
    void views_areReadOnly() {

        var simple = new SimpleRegistry<String, Integer>().register("key", 1);
        var byClass = new ClassToInstanceRegistry<Number>().register(Integer.class, 1);

        assertThatThrownBy(() -> simple.getMap().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> byClass.getMap().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> byClass.getAll().clear()).isInstanceOf(UnsupportedOperationException.class);

    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void classRegistry_checksType() {

        ClassToInstanceRegistry<Number> registry = new ClassToInstanceRegistry<>();
        Class key = Integer.class;

        assertThatThrownBy(() -> registry.register(key, 1L)).isInstanceOf(ClassCastException.class);
        assertThatThrownBy(() -> registry.registerOrReplace(key, 1L)).isInstanceOf(ClassCastException.class);
        assertThatThrownBy(() -> registry.registerIfAbsent(key, _ -> 1L)).isInstanceOf(ClassCastException.class);

        assertThat(registry.register(5).register(int.class, 6).find(Integer.class)).contains(5);
        assertThat(registry.get(int.class)).isEqualTo(6);
        assertThatThrownBy(() -> registry.register(7)).isInstanceOf(IllegalStateException.class);

    }

    @Test
    void typedRegistry_acceptsPrimitiveKeys() {
        assertThat(new SimpleTypedKeyRegistry<Number>().register(SimpleTypedKey.of(int.class), 5).get(SimpleTypedKey.of(int.class)))
                .isEqualTo(5);
    }

}
