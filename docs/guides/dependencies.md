---
id: dependencies
title: Dependencies
sidebar_label: Dependencies
sidebar_position: 13
description: Put objects in the order in which their dependencies need them.
---

# Dependencies

You describe what each object needs, and the resolver returns the objects in the right order. Module: `kern-dependency-simple`.

Use it to start services, load plugins or run tasks. The resolver only orders the objects. It does not start them.

## Resolve the order

Implement `DependencyAware`. It returns the key of the object and a list of requests:

```java
record Task(
        String dependencyKey,
        List<DependencyRequest<String>> getDependencies
) implements DependencyAware<String> {

    @Override
    public String toString() {
        return dependencyKey;
    }

}

Task database = new Task("database", List.of());
Task cache = new Task("cache", List.of());
Task web = new Task("web", List.of(
        new SimpleDependencyRequest<>("database", DependencyLink.REQUIRED, DependOrder.AFTER),
        new SimpleDependencyRequest<>("cache", DependencyLink.OPTIONAL, DependOrder.AFTER)
));

DependencyResolver resolver = new GraphDependencyResolver(new KahnSorter(new SimpleCycleDetector()));

var tasks = SimpleDependentContainer.<String, Task>builder().add(web).add(database).add(cache).build();
ResolutionResult<String, Task> resolution = resolver.resolve(tasks).unwrapOrThrow();

System.out.println(resolution.ordered());
System.out.println(resolution.layers());
```

```text title="Output"
[database, cache, web]
[[database, cache], [web]]
```

Objects in the same layer do not depend on each other, so you can start them at the same time. Finish a layer before you start the next one.

## Describe a request

| Part | Value | Meaning |
|---|---|---|
| `link` | `REQUIRED` | The dependency must exist |
| `link` | `OPTIONAL` | The dependency can be absent. If it exists, the order still applies |
| `order` | `AFTER` | This object comes after the dependency |
| `order` | `BEFORE` | This object comes before the dependency |

`BEFORE` is useful when an object must prepare something for another one that does not know about it:

```java
Task config = new Task("config", List.of(
        new SimpleDependencyRequest<>("database", DependencyLink.REQUIRED, DependOrder.BEFORE)
));

System.out.println(resolver.resolve(SimpleDependentContainer.<String, Task>builder()
        .add(database).add(config).build()).unwrapOrThrow().ordered());
```

```text title="Output"
[config, database]
```

## Handle problems

The resolver does not stop at the first problem. It returns a [`DiagnosticResult`](./diagnostics.md) with all missing dependencies:

```java
Task mail = new Task("mail", List.of(
        new SimpleDependencyRequest<>("queue", DependencyLink.REQUIRED, DependOrder.AFTER),
        new SimpleDependencyRequest<>("templates", DependencyLink.REQUIRED, DependOrder.AFTER)
));

String report = resolver.resolve(SimpleDependentContainer.<String, Task>builder().add(mail).build()).fold(
        success -> "Start " + success.ordered(),
        problems -> problems.all().stream().map(Diagnostic::message).collect(Collectors.joining("\n"))
);
System.out.println(report);
```

```text title="Output"
Missing dependency: 'mail' requires 'queue', which does not exist
Missing dependency: 'mail' requires 'templates', which does not exist
```

`DependencyDiagnostic` is a sealed interface, so you can handle each kind of problem in a `switch`. The kinds are listed in the [reference](../reference.md#kinds-of-dependencydiagnostic).

:::warning
Cycles are searched only when there are no other problems. If a dependency is missing, you do not see a cycle until you fix that. Only one cycle is reported at a time.
:::

## Rules

- Every key must be unique. The container builder throws `IllegalArgumentException` for two different objects with the same key.
- The key type can be any type with `equals` and `hashCode`.
- An object that needs itself is a cycle.
- `GraphDependencyResolver` has no state, so you can share one object.

## Next

- [Versioned dependencies](./versioned-dependencies.md)
- [Resolve in several steps](./incremental-resolution.md)
