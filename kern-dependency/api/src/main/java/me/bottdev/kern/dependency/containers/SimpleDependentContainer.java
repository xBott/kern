package me.bottdev.kern.dependency.containers;

import me.bottdev.kern.dependency.DependencyAware;
import me.bottdev.kern.dependency.DependentContainer;

import java.util.*;

/// Simple implementation of [DependentContainer]. Immutable. Keeps the order in which objects were added.
/// Use [SimpleDependentContainer#builder()] method to create a container with a builder.
public record SimpleDependentContainer<K, T extends DependencyAware<K>>(
        Map<K, T> dependentsMap
) implements DependentContainer<K, T> {

    public SimpleDependentContainer {
        dependentsMap = Collections.unmodifiableMap(new LinkedHashMap<>(dependentsMap));
    }

    public static class Builder<K, T extends DependencyAware<K>> {

        private final Map<K, T> dependentsMap = new LinkedHashMap<>();

        /// @throws IllegalArgumentException if another object with the same key is already added.
        public Builder<K, T> add(T dependent) {
            K key = dependent.dependencyKey();
            T existing = dependentsMap.putIfAbsent(key, dependent);
            if (existing != null && !existing.equals(dependent))
                throw new IllegalArgumentException("Several objects have the same dependency key \"" + key + "\"");
            return this;
        }

        public Builder<K, T> add(Collection<T> dependents) {
            dependents.forEach(this::add);
            return this;
        }

        public SimpleDependentContainer<K, T> build() {
            return new SimpleDependentContainer<>(dependentsMap);
        }

    }

    public static <K, T extends DependencyAware<K>> Builder<K, T> builder() {
        return new Builder<>();
    }

    @Override
    public boolean isEmpty() {
        return dependentsMap.isEmpty();
    }

    @Override
    public Set<K> keys() {
        return dependentsMap.keySet();
    }

    @Override
    public Collection<T> values() {
        return dependentsMap.values();
    }

    @Override
    public boolean contains(K key) {
        return dependentsMap.containsKey(key);
    }

    @Override
    public T get(K key) {
        return dependentsMap.get(key);
    }

    @Override
    public Map<K, T> toMap() {
        return dependentsMap;
    }

}
