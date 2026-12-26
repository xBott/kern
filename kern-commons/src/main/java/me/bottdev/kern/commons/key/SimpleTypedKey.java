package me.bottdev.kern.commons.key;

import lombok.NonNull;

import java.lang.invoke.MethodType;
import java.util.Objects;

public record SimpleTypedKey<T>(Class<T> type, String qualifier) implements TypedKey<T> {

    private static final WeakInterner<SimpleTypedKey<?>> INTERNER = new WeakInterner<>();

    /// Returns the shared key for a type and a qualifier. Equal keys are the same object.
    @SuppressWarnings("unchecked")
    public static <T> SimpleTypedKey<T> of(Class<T> type, String qualifier) {
        return (SimpleTypedKey<T>) INTERNER.intern(new SimpleTypedKey<>(type, qualifier));
    }

    public static <T> SimpleTypedKey<T> of(Class<T> type) {
        return of(type, null);
    }

    public TypedKey<T> qualified(String newQualifier) {
        return of(type, newQualifier);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TypedKey<?> other)) return false;

        return type.equals(other.type())
                && Objects.equals(qualifier, other.qualifier());
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, qualifier);
    }

    @Override
    @NonNull
    public String toString() {
        return qualifier == null
                ? type.getName()
                : type.getName() + "@" + qualifier;
    }

    @Override
    @SuppressWarnings("unchecked")
    public T cast(Object object) {
        // An object is never an instance of a primitive type, so `int` accepts `Integer`.
        Class<?> objectType = type.isPrimitive() ? MethodType.methodType(type).wrap().returnType() : type;
        if (!objectType.isInstance(object))
            throw new ClassCastException(object.getClass() + " can't be casted to " + type + " using TypedKey.");
        return (T) object;
    }

}
