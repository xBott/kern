package me.bottdev.kern.dependency.graph;

import me.bottdev.kern.dependency.DependencyAware;
import me.bottdev.kern.dependency.DependencyRequest;
import me.bottdev.kern.dependency.DependencyResolverState;
import me.bottdev.kern.dependency.exceptions.ResolverForgetException;

import java.util.*;

/// Remembers committed objects and which of them requires which.
///
/// Relations follow the declared requests only. The order in which objects run does not matter here,
/// so a dependency is found the same way for every [me.bottdev.kern.dependency.DependOrder].
///
/// Thread-safe: every method locks on this object, and a resolver holds the same lock while it resolves.
public class GraphDependencyResolverState<K, T extends DependencyAware<K>> implements DependencyResolverState<K, T> {

    private final Map<K, T> committed = new LinkedHashMap<>();
    /// Requested keys by dependent. Contains keys of absent optional dependencies too.
    private final Map<K, Set<K>> requested = new HashMap<>();
    /// Dependents by requested key, the reverse of `requested`.
    private final Map<K, Set<K>> dependents = new HashMap<>();

    @Override
    public synchronized boolean remembers(K key) {
        return committed.containsKey(key);
    }

    @Override
    public synchronized T get(K key) {
        return committed.get(key);
    }

    @Override
    public synchronized Collection<T> committed() {
        return List.copyOf(committed.values());
    }

    @Override
    public synchronized Set<K> dependentsOf(K key) {
        if (!committed.containsKey(key)) return Set.of();
        return Collections.unmodifiableSet(new LinkedHashSet<>(dependents.getOrDefault(key, Set.of())));
    }

    @Override
    public synchronized Set<K> dependenciesOf(K key) {
        Set<K> dependencies = new LinkedHashSet<>(requested.getOrDefault(key, Set.of()));
        dependencies.retainAll(committed.keySet());
        return Collections.unmodifiableSet(dependencies);
    }

    @Override
    public void commit(T dependent) {
        commitAll(List.of(dependent));
    }

    /// Saves all dependents, or none of them if reading their dependencies fails.
    synchronized void commitAll(Collection<T> batch) {

        Map<K, Set<K>> requests = new HashMap<>();
        for (T dependent : batch) {
            Set<K> keys = new LinkedHashSet<>();
            for (DependencyRequest<K> request : dependent.getDependencies()) keys.add(request.key());
            requests.put(dependent.dependencyKey(), keys);
        }

        for (T dependent : batch) {
            K key = dependent.dependencyKey();
            if (committed.putIfAbsent(key, dependent) != null) continue;
            requested.put(key, requests.get(key));
            for (K dependency : requests.get(key)) {
                dependents.computeIfAbsent(dependency, _ -> new LinkedHashSet<>()).add(key);
            }
        }

    }

    @Override
    public synchronized void forget(K key) {

        if (!committed.containsKey(key)) return;

        Set<K> remaining = dependentsOf(key);
        if (!remaining.isEmpty())
            throw new ResolverForgetException(
                    "Can't forget dependency \"" + key + "\", because " + remaining + " depend on it",
                    remaining
            );

        committed.remove(key);
        for (K dependency : requested.remove(key)) {
            dependents.computeIfPresent(dependency, (_, keys) -> {
                keys.remove(key);
                return keys.isEmpty() ? null : keys;
            });
        }

    }

    @Override
    public synchronized String toString() {
        return "GraphDependencyResolverState[committed=" + committed.keySet() + "]";
    }

}
