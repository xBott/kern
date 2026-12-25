package me.bottdev.kern.dependency;

import me.bottdev.kern.dependency.containers.SimpleDependentContainer;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static me.bottdev.kern.dependency.Task.task;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleDependentContainerTest {

    @Test
    void container_doesNotChange_afterBuild() {

        SimpleDependentContainer.Builder<String, Task> builder = SimpleDependentContainer.<String, Task>builder().add(task("a").build());
        SimpleDependentContainer<String, Task> container = builder.build();
        builder.add(task("b").build());

        Map<String, Task> source = new HashMap<>();
        SimpleDependentContainer<String, Task> direct = new SimpleDependentContainer<>(source);
        source.put("a", task("a").build());

        assertThat(container.keys()).containsExactly("a");
        assertThat(direct.isEmpty()).isTrue();

    }

    @Test
    void differentObjects_withSameKey_areRejected() {

        SimpleDependentContainer.Builder<String, Task> builder = SimpleDependentContainer.<String, Task>builder().add(task("a").build());
        Task other = task("a").dependsOn("b", DependencyLink.REQUIRED, DependOrder.AFTER).build();

        assertThatThrownBy(() -> builder.add(other)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("a");
        assertThat(builder.add(task("a").build()).build().values()).hasSize(1);

    }

    @Test
    void order_isKept() {

        List<Task> tasks = List.of("delta", "alpha", "charlie", "bravo", "echo").stream().map(id -> task(id).build()).toList();

        assertThat(SimpleDependentContainer.<String, Task>builder().add(tasks).build().values()).containsExactlyElementsOf(tasks);

    }

}
