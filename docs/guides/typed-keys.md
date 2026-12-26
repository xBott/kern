---
id: typed-keys
title: Typed keys and registries
sidebar_label: Typed keys and registries
sidebar_position: 1
description: Store values of different types in one registry and read them back without casts.
---

# Typed keys and registries

You store settings of different types in one registry and read them back without casts. Module: `kern-commons`.

## Register and read values

A typed key joins a class with an optional name, called the qualifier. The registry uses the class of the key as the return type.

```java
TypedKey<Integer> port = KeyUtils.key(Integer.class, "port");
TypedKey<String> host = KeyUtils.key(String.class, "host");

TypedKeyRegistry<Object> settings = new SimpleTypedKeyRegistry<>()
        .register(port, 8080)
        .register(host, "localhost");

int value = settings.get(port);
System.out.println(settings.get(host) + ":" + value);
System.out.println(settings.find(KeyUtils.key(String.class, "user")));
```

```text title="Output"
localhost:8080
Optional.empty
```

## Choose how to register

| Method | If the key is already registered |
|---|---|
| `register` | Throws `IllegalStateException` |
| `registerIfAbsent` | Keeps the old value and does not call the function |
| `registerOrReplace` | Replaces the old value |

```java
settings.registerIfAbsent(port, key -> 9090);
System.out.println(settings.get(port));

settings.registerOrReplace(port, 9090);
System.out.println(settings.get(port));

try {
    settings.register(port, 1);
} catch (IllegalStateException ex) {
    System.out.println(ex.getMessage());
}
```

```text title="Output"
8080
9090
Key already registered: java.lang.Integer@port
```

## Choose a registry

| Class | Key | Use it when |
|---|---|---|
| `SimpleTypedKeyRegistry<T>` | `TypedKey` | Values have different types, or there are several values of one type |
| `ClassToInstanceRegistry<T>` | `Class` | There is one instance per class, such as services |
| `SimpleRegistry<K, T>` | Any type | All values have the same type |

```java
interface Service {}
record Mailer(String server) implements Service {}

ClassToInstanceRegistry<Service> services = new ClassToInstanceRegistry<Service>()
        .register(new Mailer("smtp.example.com"));

System.out.println(services.get(Mailer.class));
```

```text title="Output"
Mailer[server=smtp.example.com]
```

`register(value)` uses the class of the value itself. To register it by an interface, pass the class: `register(Service.class, value)`.

## Rules

- `get` returns `null` when the key is absent. `find` returns an empty `Optional`.
- Keys are equal when both the class and the qualifier are equal. `KeyUtils.key` returns the same object for equal keys.
- All registries are thread-safe.
- `getAll` and `getMap` return read-only views. They show later changes.
- Registries do not accept `null` keys or values.

:::warning
The function of `registerIfAbsent` must not use the same registry. It can run while the registry is locked.
:::

:::warning
A key of a primitive type and a key of its wrapper are different. `KeyUtils.key(int.class)` does not find a value that you registered with `KeyUtils.key(Integer.class)`. Use the wrapper class everywhere.
:::

:::warning
`ClassToInstanceRegistry.get` returns the common type `T`, not the type of the class you pass. In the example above, `services.get(Mailer.class)` is a `Service`. Use a `SimpleTypedKeyRegistry` with `KeyUtils.key(Mailer.class)` if you want a `Mailer` without a cast.
:::

## Next

- [Results](./results.md)
- [Reference: kern-commons](../reference.md#kern-commons)
