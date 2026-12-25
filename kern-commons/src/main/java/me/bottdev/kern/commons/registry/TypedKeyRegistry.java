package me.bottdev.kern.commons.registry;

import me.bottdev.kern.commons.key.TypedKey;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/// A type-safe registry keyed by [TypedKey].
///
/// The generic parameter `T` constrains both the key and the stored value
/// to the same type, providing compile-time safety on top of the raw
/// [Registry] contract.
///
/// @param <T> the type of values stored in this registry
public interface TypedKeyRegistry<T> {

    <S extends T> boolean isRegistered(TypedKey<S> key);

    /// Registers a value.
    ///
    /// @throws IllegalStateException if the key is already registered
    <S extends T> TypedKeyRegistry<T> register(TypedKey<S> key, S value);

    /// Registers a computed value, unless the key is already registered.
    /// The function must not use this registry: it may run while the registry is locked.
    <S extends T> TypedKeyRegistry<T> registerIfAbsent(TypedKey<S> key, Function<TypedKey<S>, S> function);

    <S extends T> TypedKeyRegistry<T> registerOrReplace(TypedKey<S> key, S value);

    <S extends T>  T unregister(TypedKey<S> key);

    void clear();

    <S extends T> S get(TypedKey<S> key);

    <S extends T> Optional<S> find(TypedKey<S> key);

    /// Returns a read-only view that shows later changes.
    Collection<T> getAll();

    /// Returns a read-only view that shows later changes.
    Map<TypedKey<? extends T>, T> getMap();

    int size();

}
