package me.bottdev.kern.commons;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/// Keeps one shared instance for all equal objects. Thread-safe.
///
/// Instances are held weakly: one that is not used anywhere else can be garbage collected,
/// so the interner does not keep classes or their class loaders in memory.
public final class WeakInterner<T> {

    private final Map<Entry<T>, Entry<T>> entries = new ConcurrentHashMap<>();
    private final ReferenceQueue<T> collected = new ReferenceQueue<>();

    /// Returns the shared instance equal to the value. If there is none, the value becomes it.
    public T intern(T value) {

        removeCollected();

        Entry<T> candidate = new Entry<>(value, collected);
        while (true) {
            Entry<T> existing = entries.putIfAbsent(candidate, candidate);
            if (existing == null) return value;

            T shared = existing.get();
            if (shared != null) return shared;

            // Collected after it was found, so the place is free again.
            entries.remove(existing);
        }

    }

    /// Returns the number of held instances.
    public int size() {
        removeCollected();
        return entries.size();
    }

    private void removeCollected() {
        Reference<? extends T> reference;
        while ((reference = collected.poll()) != null) entries.remove(reference);
    }

    /// Weak reference that is equal to references to equal objects.
    /// Once its object is collected, it is equal only to itself, so it can still be removed from the map.
    private static final class Entry<T> extends WeakReference<T> {

        private final int hash;

        Entry(T value, ReferenceQueue<T> queue) {
            super(value, queue);
            this.hash = value.hashCode();
        }

        @Override
        public boolean equals(Object object) {
            if (this == object) return true;
            if (!(object instanceof Entry<?> other)) return false;
            T value = get();
            return value != null && value.equals(other.get());
        }

        @Override
        public int hashCode() {
            return hash;
        }

    }

}
