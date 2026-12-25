package me.bottdev.kern.commons.registry;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public interface Registry<K, T> {

    boolean isRegistered(K key);

    /// Registers a value.
    ///
    /// @throws IllegalStateException if the key is already registered
    Registry<K, T> register(K key, T value);

    /// Registers a computed value, unless the key is already registered.
    /// The function must not use this registry: it may run while the registry is locked.
    Registry<K, T> registerIfAbsent(K key, Function<K, T> function);

    Registry<K, T> registerOrReplace(K key, T value);

    T unregister(K key);

    void clear();

    T get(K key);

    Optional<T> find(K key);

    /// Returns a read-only view that shows later changes.
    Collection<T> getAll();

    /// Returns a read-only view that shows later changes.
    Map<K, T> getMap();

    int size();

}
