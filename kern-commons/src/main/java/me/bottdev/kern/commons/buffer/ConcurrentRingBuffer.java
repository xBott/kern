package me.bottdev.kern.commons.buffer;

import lombok.NonNull;

import java.util.AbstractCollection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/// Thread-safe [RingBuffer]. Every method holds one lock for a short time,
/// so sizes and snapshots are exact even while other threads add elements.
///
/// Iteration goes over a snapshot. Single elements cannot be removed, and `null` is not allowed.
public final class ConcurrentRingBuffer<T> extends AbstractCollection<T> implements RingBuffer<T> {

    private final Object lock = new Object();
    private final Object[] data;
    private final int mask;

    /// Number of elements added since the last [#clear()]. The next element goes to `added & mask`.
    private long added = 0;

    /// @param capacity maximum number of elements, a power of two
    public ConcurrentRingBuffer(int capacity) {
        if (capacity <= 0)
            throw new IllegalArgumentException("Capacity must be positive");
        if (Integer.bitCount(capacity) != 1)
            throw new IllegalArgumentException("Capacity must be a power of two");

        this.data = new Object[capacity];
        this.mask = capacity - 1;
    }

    @Override
    public int capacity() {
        return data.length;
    }

    @Override
    public int size() {
        synchronized (lock) {
            return (int) Math.min(added, data.length);
        }
    }

    /// Adds an element. If the buffer is full, overwrites the oldest one.
    ///
    /// @return always `true`
    @Override
    public boolean add(@NonNull T element) {
        synchronized (lock) {
            data[(int) (added++ & mask)] = element;
        }
        return true;
    }

    @Override
    @NonNull
    public Iterator<T> iterator() {
        return snapshot().iterator();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<T> snapshot() {
        synchronized (lock) {
            int size = size();
            List<T> snapshot = new ArrayList<>(size);
            for (long index = added - size; index < added; index++) {
                snapshot.add((T) data[(int) (index & mask)]);
            }
            return Collections.unmodifiableList(snapshot);
        }
    }

    @Override
    public void clear() {
        synchronized (lock) {
            Arrays.fill(data, null);
            added = 0;
        }
    }

}
