package me.bottdev.kern.commons.key;

public interface TypedKey<T> {

    Class<T> type();

    String qualifier();

    /// Casts the object to the type of this key. Subtypes and implementations are accepted.
    ///
    /// @throws ClassCastException if the object is not an instance of [#type()]
    T cast(Object object);

}
