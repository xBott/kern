---
id: changelog
title: Changelog
sidebar_label: Changelog
sidebar_position: 6
description: Changes in each version of Kern.
---

# Changelog

Versions follow [Semantic Versioning](https://semver.org). Until `1.0.0`, a minor version can contain breaking changes.

## 0.1.0 (2026-12-26)

The first release. The changes are compared with `0.0.51-SNAPSHOT`.

### Removed

- The download system in `kern-commons`, including `DownloadManager` and `ParallelDownloadManager`.
- The `kern-memory` module.
- Guava. Projects that got it through Kern must now add it themselves.
- `GraphDependencyResolverState.graph()`.
- The empty artifacts `kern-dependency` and `kern-meta`. Use their submodules, such as `kern-dependency-simple` or `kern-meta-apt`.

### Changed

**kern-commons**
- Maps returned by registries are read-only.
- Snapshots of `ConcurrentRingBuffer` are read-only, and the buffer rejects `null` and `remove`.
- `ConcurrentRingBuffer` and `BufferedDiagnosticSink` are final.

**kern-struct**
- `PathFinder.find` returns an `Optional`, which is empty when the target cannot be reached.
- Negative weights in Dijkstra, parallel edges and self-loops throw an exception, unless the graph allows such edges.
- `CycleDetector` accepts only directed graphs, and `MstBuilder` only undirected ones.
- Depth-first traversal visits neighbours in order.
- `Matrix` is an interface. `DoubleMatrix` is immutable: create it with `of`, and use `toMutable()` to change it.
- `Grid.rotate` accepts only multiples of 90°, leaves the source grid unchanged and keeps empty edges.

**kern-dependency**
- `SimpleDependentContainer` rejects different objects with the same key.
- Version ranges that are not fully understood are rejected.
- `DependencyDiagnostic` has a new case, `InvalidVersion`.

**kern-meta**
- An annotation on an unsupported element is a compile error.
- Annotation elements have their own model kind and are no longer `METHOD`.
- `Pipeline.run` returns nothing.
- Models and `FileFactory` have new methods, so custom implementations must add them.

### Added

- `WeakInterner`, which keeps one shared instance of equal objects.
- `TraversalStep.skipSubtree()`.
- `FileFactory.createSourceWriter`, for generated Java files that must be compiled.
- Models for every supported kind of element in `kern-meta`.
- The Apache 2.0 license.

### Fixed

- `Lazy` runs its supplier only once.
- Typed keys accept subtypes and primitive types.
- Immutable graphs can be read from several threads.
- Dijkstra finds the shortest path when distances change during the search.
- Cycle detection does not overflow the stack on deep graphs.
- A failed dependency resolution leaves the resolver state unchanged.
- `Grid.canFit` handles negative positions.
- `kern-meta` keeps annotations visible to other processors.
