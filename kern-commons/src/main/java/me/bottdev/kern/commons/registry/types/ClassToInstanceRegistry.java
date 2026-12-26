package me.bottdev.kern.commons.registry.types;

import me.bottdev.kern.commons.key.SimpleTypedKey;

import java.util.function.Function;

/// Thread-safe registry of objects by their class. Every value must be an instance of its key.
public class ClassToInstanceRegistry<T> extends SimpleRegistry<Class<? extends T>, T> {

    /// @throws ClassCastException if the value is not an instance of the key
    @Override
    public ClassToInstanceRegistry<T> register(Class<? extends T> key, T value) {
        super.register(key, cast(key, value));
        return this;
    }

    /// Registers a value by its own class.
    @SuppressWarnings("unchecked")
    public ClassToInstanceRegistry<T> register(T value) {
        return register((Class<? extends T>) value.getClass(), value);
    }

    /// @throws ClassCastException if the computed value is not an instance of the key
    @Override
    public ClassToInstanceRegistry<T> registerIfAbsent(Class<? extends T> key, Function<Class<? extends T>, T> function) {
        super.registerIfAbsent(key, absent -> cast(absent, function.apply(absent)));
        return this;
    }

    /// @throws ClassCastException if the value is not an instance of the key
    @Override
    public ClassToInstanceRegistry<T> registerOrReplace(Class<? extends T> key, T value) {
        super.registerOrReplace(key, cast(key, value));
        return this;
    }

    private static <T> T cast(Class<? extends T> key, T value) {
        return SimpleTypedKey.of(key).cast(value);
    }

}
