---
id: incremental-resolution
title: Resolve in several steps
sidebar_label: Resolve in several steps
sidebar_position: 15
description: Add and remove objects while the program runs, with a resolver that remembers what is resolved.
---

# Resolve in several steps

You resolve one group of objects, and later another group that depends on the first one. Modules: `kern-dependency-simple` and `kern-dependency-versioned`.

Use this when objects arrive while the program runs, for example when a user installs a plugin.

## Add a group later

A stateful resolver remembers what it has resolved. Create one for each set of objects, not one for the whole program.

```java
record Task(
        String dependencyKey,
        List<DependencyRequest<String>> getDependencies
) implements DependencyAware<String> {}

Task core = new Task("core", List.of());
Task web = new Task("web", List.of(
        new SimpleDependencyRequest<>("core", DependencyLink.REQUIRED, DependOrder.AFTER)
));

StatefulDependencyResolver<String, Task> resolver =
        new GraphStatefulDependencyResolver<>(new KahnSorter(new SimpleCycleDetector()));

resolver.resolveAndRemember(SimpleDependentContainer.<String, Task>builder().add(core).build());

var second = resolver.resolveAndRemember(SimpleDependentContainer.<String, Task>builder().add(web).build());
System.out.println(second.unwrapOrThrow().ordered().stream().map(Task::dependencyKey).toList());
```

```text title="Output"
[web]
```

The result contains only the new objects. `core` is known from the first call, so `web` can use it.

## Look at the state

```java
DependencyResolverState<String, Task> state = resolver.state();
System.out.println(state.remembers("core"));
System.out.println(state.dependentsOf("core"));
System.out.println(state.dependenciesOf("web"));
```

```text title="Output"
true
[web]
[core]
```

## Remove an object

`forget` removes an object, but only if nothing else depends on it:

```java
try {
    state.forget("core");
} catch (ResolverForgetException ex) {
    System.out.println(ex.getMessage());
}

state.forget("web");
state.forget("core");
System.out.println(state.committed().size());
```

```text title="Output"
Can't forget dependency "core", because [web] depend on it
0
```

`getDependents` of the exception returns the keys that you must remove first. `forget` does nothing for an unknown key.

## Rules

- After a failed resolution the state does not change. You can fix the problem and try again.
- An object that is already remembered cannot be added again. You get the problem `Found duplicate entry`. Forget the old one first.
- `dependentsOf` and `forget` also count optional requests and requests with `BEFORE`.
- The resolver and its state are thread-safe.
- For versions, use `GraphStatefulVersionedDependencyResolver`. It works the same way.

:::warning
A request with `BEFORE` cannot be fulfilled if the other object was resolved earlier. The resolver does not report this. Resolve such objects in the same call.
:::

:::warning
The same is true for an optional dependency that arrives later: the object that wanted to run after it has already run.
:::

:::warning
`state().commit(object)` saves an object without any checks. Use `resolveAndRemember` instead.
:::

## Next

- [Your first annotation processor](./annotation-processors.md)
- [Reference: kern-dependency](../reference.md#kern-dependency)
