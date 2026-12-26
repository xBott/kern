---
id: intro
title: Introduction
sidebar_label: Introduction
sidebar_position: 1
slug: /
description: What Kern is, which problems it solves, and when to use it.
---

# Introduction

Kern is a set of small Java libraries: common utilities, graphs and grids, dependency resolution and annotation processing. Each module can be used on its own.

## The problem it solves

Many projects write the same small building blocks again and again: a registry with typed keys, a result type, a graph with a shortest path, a loader that starts modules in the right order. Kern has these blocks in one place, with the same style and few dependencies.

| Module | Use it to |
|---|---|
| `kern-commons` | Return [results](./guides/results.md) and [diagnostics](./guides/diagnostics.md), look up values by [typed keys](./guides/typed-keys.md), use [lazy values and ring buffers](./guides/lazy-and-buffers.md) |
| `kern-struct` | Work with [graphs](./guides/graphs.md), [grids](./guides/grids.md) and [matrices](./guides/matrices.md) |
| `kern-dependency-simple` | [Put objects in the order](./guides/dependencies.md) in which their dependencies need them |
| `kern-dependency-versioned` | The same, and also [check version ranges](./guides/versioned-dependencies.md) |
| `kern-meta-apt` | [Write annotation processors](./guides/annotation-processors.md) as pipelines |

`kern-dependency-api` and `kern-meta-core` contain the shared interfaces. They are added automatically.

## When to use it

- You need one or two of these blocks and do not want a large framework.
- You load plugins, modules or tasks that depend on each other, and you want all missing dependencies in one report.
- You write an annotation processor and want to describe checks and output, not handle processing rounds yourself.

## When not to use it

- **You need Java 24 or older.** Kern needs Java 25.
- **You need a stable API.** See [Version and stability](#version-and-stability).
- **You need a full graph or linear algebra library.** Kern has a small set of algorithms, and its matrices are plain `double` arrays.
- **You need dependency injection.** `kern-dependency` only orders objects. It does not create or connect them.
- **You need to download libraries or resolve transitive artifacts.** `kern-dependency` works with objects that you already have in memory.

## Version and stability

The latest release is **0.1.0**. These docs describe that version.

:::warning
Kern is still in development. The API can change between versions until `1.0.0`. A minor version, such as `0.2.0`, can contain breaking changes. Read the [changelog](./changelog.md) before you update.
:::

## How to read the examples

Imports are left out. The [reference](./reference.md) lists the package of every public type.

Examples on the same page build on each other: a later block can use variables from an earlier one.

## Next

- [Getting started](./getting-started.md)
- [Reference](./reference.md)
