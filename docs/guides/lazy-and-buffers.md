---
id: lazy-and-buffers
title: Lazy values and buffers
sidebar_label: Lazy values and buffers
sidebar_position: 4
description: Compute a value once, keep the latest elements, and share equal objects between threads.
---

# Lazy values and buffers

You compute an expensive value only once, and you keep the latest events in a buffer of fixed size. Module: `kern-commons`. The classes on this page are made for several threads.

## Compute a value once

```java
Lazy<String> config = Lazy.of(() -> {
    System.out.println("Loading");
    return "config";
});

System.out.println("Created");
System.out.println(config.compute());
System.out.println(config.compute());
```

```text title="Output"
Created
Loading
config
config
```

If the supplier throws, nothing is stored. The next `compute` runs it again.

:::warning
Always create the value with `Lazy.of`. `Lazy` is a functional interface, so `Lazy<String> value = () -> load();` also compiles, but it calls `load` every time.
:::

## Keep the latest elements

`ConcurrentRingBuffer` has a fixed capacity. When it is full, a new element replaces the oldest one.

```java
RingBuffer<String> events = new ConcurrentRingBuffer<>(4);
for (int number = 1; number <= 6; number++) events.add("event " + number);

System.out.println(events.snapshot());
System.out.println(events.isFull());
```

```text title="Output"
[event 3, event 4, event 5, event 6]
true
```

Rules of the buffer:

- `snapshot` returns a read-only copy, from the oldest element to the newest. Iteration goes over such a copy too.
- `null` is not allowed.

:::warning
The capacity must be a power of two. Other values throw `IllegalArgumentException`.
:::

:::warning
The buffer is a `Collection`, but you cannot remove single elements. `remove` and `removeIf` throw `UnsupportedOperationException` when they find an element. Use `clear` to remove everything.
:::

## Share equal objects

`WeakInterner` returns one shared instance for all equal objects. Use it when you have many equal objects that live long.

```java
record Tag(String name) {}

WeakInterner<Tag> tags = new WeakInterner<>();
Tag first = tags.intern(new Tag("java"));
Tag second = tags.intern(new Tag("java"));

System.out.println(first == second);
```

```text title="Output"
true
```

The interner does not keep objects alive. An instance that nobody else uses can be garbage collected.

## Smaller helpers

| Class | What it does |
|---|---|
| `AtomicArray<T>` | An array that several threads can extend with `add` and shorten with `remove` |
| `AtomicOperations.addCap` | Adds to an `AtomicLong` and stops at `Long.MAX_VALUE` instead of overflowing |
| `LockHandle` | Unlocks a list of `ReentrantLock` objects in reverse order at the end of a `try` block |
| `Disposable` | Interface for objects with `dispose` and `isDisposed` |

`LockHandle` does not lock anything. Lock first, then create the handle:

```java
ReentrantLock accounts = new ReentrantLock();
ReentrantLock audit = new ReentrantLock();

accounts.lock();
audit.lock();
try (LockHandle _ = new LockHandle(List.of(accounts, audit))) {
    System.out.println(accounts.isLocked() && audit.isLocked());
}
System.out.println(accounts.isLocked() || audit.isLocked());
```

```text title="Output"
true
false
```

:::warning
`AtomicArray.remove` compares with `==`, not with `equals`. `AtomicArray.get` returns the internal array, so do not change it.
:::

:::warning
Pass only positive numbers to `AtomicOperations.addCap`. If the sum is negative for any reason, the value becomes `Long.MAX_VALUE`. For example, adding `-10` to `5` gives `9223372036854775807`.
:::

## Next

- [Graphs](./graphs.md)
- [Reference: kern-commons](../reference.md#kern-commons)
