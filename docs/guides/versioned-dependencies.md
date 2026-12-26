---
id: versioned-dependencies
title: Versioned dependencies
sidebar_label: Versioned dependencies
sidebar_position: 14
description: Order objects by their dependencies and check that the versions fit.
---

# Versioned dependencies

You add versions to your objects, and the resolver checks that they fit. Module: `kern-dependency-versioned`.

Read [Dependencies](./dependencies.md) first. Everything there applies here too.

## Check versions

Implement `VersionedDependencyAware`. Each request has a version range as its last part:

```java
record Plugin(
        String dependencyKey,
        String version,
        List<VersionedDependencyRequest<String>> getVersionedDependencies
) implements VersionedDependencyAware<String> {}

Plugin core = new Plugin("core", "1.4.0", List.of());
Plugin web = new Plugin("web", "2.0.0", List.of(
        new VersionedDependencyRequest<>("core", DependencyLink.REQUIRED, DependOrder.AFTER, ">=1.2.0 <2.0.0")
));
Plugin legacy = new Plugin("legacy", "0.9.0", List.of(
        new VersionedDependencyRequest<>("core", DependencyLink.REQUIRED, DependOrder.AFTER, "^0.8.0")
));

VersionedDependencyResolver resolver =
        new GraphVersionedDependencyResolver(new KahnSorter(new SimpleCycleDetector()));

var plugins = SimpleDependentContainer.<String, Plugin>builder().add(web).add(core).build();
System.out.println(resolver.resolve(plugins).unwrapOrThrow().ordered().stream().map(Plugin::dependencyKey).toList());

var withLegacy = SimpleDependentContainer.<String, Plugin>builder().add(legacy).add(core).build();
resolver.resolve(withLegacy).ifDiagnosticsPresent(problems ->
        problems.forEach(problem -> System.out.println(problem.message())));
```

```text title="Output"
[core, web]
Version mismatch: 'legacy' requires 'core' in range ^0.8.0, but found 1.4.0
```

## Write a version

Versions follow [SemVer](https://semver.org): three numbers and an optional suffix, such as `1.4.0` or `2.0.0-beta.1`. `1.4` is not valid. The version is checked when another object requests it.

## Write a range

| Range | Matches |
|---|---|
| `>=1.2.0 <2.0.0` | Both conditions, separated by a space |
| `^1.2.0` | From `1.2.0`, below `2.0.0` |
| `~1.2.3` | From `1.2.3`, below `1.3.0` |
| `1.x` | Every `1` version |
| `1.0.0 - 2.0.0` | From `1.0.0` to `2.0.0`, including both |
| `[1.0,2.0]` | The same, in Ivy style |
| `[1.0,2.0[` | From `1.0.0`, below `2.0.0` |
| `1.0.0 \|\| >=2.0.0` | One of the two |
| `*` | Every version without a pre-release suffix |

A range that is not understood throws `IllegalArgumentException` when you create the request:

```java
try {
    new VersionedDependencyRequest<>("core", DependencyLink.REQUIRED, DependOrder.AFTER, "[1.0,2.0)");
} catch (IllegalArgumentException ex) {
    System.out.println(ex.getMessage());
}
```

```text title="Output"
Invalid version range: [1.0,2.0)
```

:::warning
Maven ranges with a round bracket at the end, such as `[1.0,2.0)`, are not supported. Write `>=1.0.0 <2.0.0`. A comma between conditions, as in `>=1.0.0,<2.0.0`, does not work either.
:::

:::warning
Pre-release versions do not match normal ranges. `0.2.0-SNAPSHOT` does not match `>=0.1.0`, and not even `*`. To accept it, write a pre-release of the same version in the range: `>=0.2.0-0`.
:::

## Rules

- `OPTIONAL` means that the dependency can be absent. If it is there with a wrong version, the resolution still fails.
- Missing dependencies, wrong versions and invalid versions are reported together. Cycles are searched only when there are none of these.

## Next

- [Resolve in several steps](./incremental-resolution.md)
- [Reference: kern-dependency](../reference.md#kern-dependency)
