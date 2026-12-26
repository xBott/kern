---
id: troubleshooting
title: Troubleshooting
sidebar_label: Troubleshooting
sidebar_position: 5
description: Error messages of Kern, what causes them, and how to fix them.
---

# Troubleshooting

Search this page for the message you see. Names and numbers in your message are different.

## Installation

### Could not find me.bottdev

```text
Could not find me.bottdev:kern-struct:0.1.0.
```

**Cause:** Gradle does not know the repository of Kern, or the version does not exist.

**Fix:** Add `maven("https://reposlite.nimbra.net/releases")` to `repositories`. Check the version in the [repository](https://reposlite.nimbra.net/#/releases/me/bottdev). There are no artifacts `kern-dependency` and `kern-meta`, see [Choose a module](./getting-started.md#choose-a-module).

### Only compatible with JVM runtime version 25

```text
Dependency resolution is looking for a library compatible with JVM runtime version 21, but 'me.bottdev:kern-struct:0.1.0' is only compatible with JVM runtime version 25 or newer.
```

**Cause:** Your project is compiled for an older Java version.

**Fix:** Use Java 25. In Gradle, set `toolchain.languageVersion = JavaLanguageVersion.of(25)`.

## Registries and results

### Key already registered

```text
java.lang.IllegalStateException: Key already registered: java.lang.Integer@port
```

**Cause:** You called `register` twice with equal keys.

**Fix:** Use `registerOrReplace` to replace the value, or `registerIfAbsent` to keep the old one. To store two values of one type, give the keys different qualifiers.

### can't be casted

```text
java.lang.ClassCastException: class java.lang.Integer can't be casted to class java.lang.String using TypedKey.
```

**Cause:** The value is not an instance of the class in the key. This happens with raw types or unchecked casts.

**Fix:** Remove the raw type or the cast, so that the compiler finds the wrong line.

### Cannot invoke "Object.getClass()" because "object" is null

**Cause:** You registered `null` in a `SimpleTypedKeyRegistry` or a `ClassToInstanceRegistry`, or the function of `registerIfAbsent` returned `null`. In a `SimpleRegistry` the message of the second case is `Computed value is null`.

**Fix:** Do not register the key. `find` returns an empty `Optional` for it.

### Called unwrap on Error result

```text
java.lang.IllegalStateException: Called unwrap on Error result: Port is not a number
```

**Cause:** You called `unwrap` on a `Result` that holds an error. The text after the colon is that error. `Called unwrapError on Ok result` is the opposite case.

**Fix:** Use `fold` or `unwrapOr`, or check `isOk` first. See [Results](./guides/results.md).

### Cannot unwrap value from a failed DiagnosticResult

```text
java.lang.IllegalStateException: Cannot unwrap value from a failed DiagnosticResult. Diagnostics: Diagnostics[
```

**Cause:** You called `unwrap` on a failure. The problems are listed after this line.

**Fix:** Fix the listed problems. In code, use `fold`, or `unwrapOrThrow` for a better message.

### Diagnostics cannot contain errors in success diagnostic result

**Cause:** You called `DiagnosticResult.success` with diagnostics that contain an error.

**Fix:** Return `DiagnosticResult.failure(diagnostics)` in this case.

### Capacity must be a power of two

**Cause:** You created a `ConcurrentRingBuffer` or a `BufferedDiagnosticSink` with a capacity such as 100. For zero and negative numbers the message is `Capacity must be positive`.

**Fix:** Use 64, 128, 256 or another power of two.

## Graphs

### GraphParallelEdgeException

```text
me.bottdev.kern.struct.graph.exceptions.GraphParallelEdgeException: Edge "A -> B" is not allowed.
```

**Cause:** There is an edge between these nodes already. The weight does not matter.

**Fix:** Use `addEdgeIfAbsent` to keep the old edge, or `replaceEdge` to change its weight. If you need both edges, see the warnings in [Graphs](./guides/graphs.md#rules).

### GraphSelfLoopException

```text
me.bottdev.kern.struct.graph.exceptions.GraphSelfLoopException: Edge "A -> A" is not allowed.
```

**Cause:** The edge connects a node with itself.

**Fix:** Remove the edge, or call `allowsSelfLoops(true)` on the builder.

### Weight must not be negative or NaN

```text
java.lang.IllegalArgumentException: Weight between A and B must not be negative or NaN: -1.0
```

**Cause:** Dijkstra's algorithm works only with weights of zero or more.

**Fix:** Change the weights. Kern has no search for negative weights.

### Circular dependency is found in the graph

```text
me.bottdev.kern.struct.algorithms.sort.CircularDependencyException: Circular dependency is found in the graph: a -> b -> c ---> a
```

**Cause:** The nodes need each other, so there is no order. The message shows the cycle.

**Fix:** Remove one edge of the cycle. `getCyclePath` returns the nodes.

### Node not found in the graph

```text
java.util.NoSuchElementException: Node not found in the graph: Z
```

**Cause:** You called `subgraph` with a node that the graph does not have.

**Fix:** Use `filterNodes` if some nodes can be absent.

### Start node must be non-null

**Cause:** You started a traversal without `from`.

**Fix:** Call `from(node)` before `iterator` or `stream`.

## Grids and matrices

### Grid can be rotated only by a multiple of 90 degrees

```text
java.lang.IllegalArgumentException: Grid can be rotated only by a multiple of 90 degrees: 45.0
```

**Cause:** The angle is not 0, 90, 180, 270 or another multiple of 90.

**Fix:** Round the angle first.

### out of bounds for 3x2 grid

```text
java.lang.IndexOutOfBoundsException: (2, 0) out of bounds for 3x2 grid
```

**Cause:** The position is outside the grid. The position is `(row, column)`, but the size is width x height. This grid has 3 columns and 2 rows, so row 2 does not exist.

**Fix:** Check with `inBounds`, or use `find`. `MutableGrid.set` throws `ArrayIndexOutOfBoundsException` with a different message for the same mistake.

### Matrices have different sizes

```text
java.lang.IllegalArgumentException: Matrices have different sizes: 1x1 and 1x2
java.lang.IllegalArgumentException: Matrices can't be multiplied: 1x1 and 2x2
java.lang.IllegalArgumentException: 2x2 matrix can't have 1 values
```

**Cause:** The sizes do not fit. For matrices the size is rows x columns. To multiply, the first matrix needs as many columns as the second one has rows.

**Fix:** Check the sizes and the order of the matrices.

## Dependencies

These messages come from the diagnostics of a failed resolution. See [Dependencies](./guides/dependencies.md#handle-problems).

### Missing dependency

```text
Missing dependency: 'mail' requires 'queue', which does not exist
```

**Cause:** The object is not in the container, and a stateful resolver does not remember it.

**Fix:** Add the object, or make the request `OPTIONAL`.

### Version mismatch

```text
Version mismatch: 'legacy' requires 'core' in range ^0.8.0, but found 1.4.0
```

**Cause:** The dependency exists, but its version is not in the range. This is an error for `OPTIONAL` requests too.

**Fix:** Update one of the objects, or change the range. If the found version has a suffix, such as `-SNAPSHOT`, read [Write a range](./guides/versioned-dependencies.md#write-a-range).

### Invalid version

```text
Invalid version: 'web' requires 'core', whose version '1.0' does not follow SemVer
```

**Cause:** The version of `core` does not have three numbers.

**Fix:** Write `1.0.0`.

### Invalid version range

```text
java.lang.IllegalArgumentException: Invalid version range: [1.0,2.0)
```

**Cause:** The range has a form that Kern does not support.

**Fix:** Write `>=1.0.0 <2.0.0`. All forms are in [Write a range](./guides/versioned-dependencies.md#write-a-range).

### Circular dependency

```text
Circular dependency: a -> b ---> a
```

**Cause:** The objects need each other. This also happens if two objects declare opposite orders.

**Fix:** Remove one of the requests, or move the shared part into a third object.

### Found duplicate entry

```text
Found duplicate entry: core
```

**Cause:** You passed an object to a stateful resolver that remembers its key already.

**Fix:** Pass only new objects. To replace one, call `state().forget(key)` first.

### Several objects have the same dependency key

```text
java.lang.IllegalArgumentException: Several objects have the same dependency key "core"
```

**Cause:** You added two different objects with the same key to a `SimpleDependentContainer`.

**Fix:** Give each object its own key.

### Can't forget dependency

```text
me.bottdev.kern.dependency.exceptions.ResolverForgetException: Can't forget dependency "core", because [web] depend on it
```

**Cause:** Other objects still depend on the key.

**Fix:** Forget those objects first. `getDependents` returns them.

## Annotation processors

### The processor does not run

There is no message in this case. Check these points:

1. The file `META-INF/services/javax.annotation.processing.Processor` exists in the processor module and contains the full class name.
2. In Gradle, the module is in `annotationProcessor`, not only in `implementation`. In Maven, it is in `annotationProcessorPaths`.
3. The pipeline ends with `run`, `generate` or `finish`.
4. The code uses at least one annotation of the processor.
5. The annotation is not repeated on the same element. See [Processor pipelines](./guides/processor-pipelines.md#rules).

### is not supported on

```text
error: @Service is not supported on interface com.example.app.Mailer. Expected: class
```

**Cause:** The annotation is on a kind of element that has no pipeline.

**Fix:** Move the annotation, or add a `select` for this kind to the processor.

### is not resolved yet

```text
error: Failed to process com.example.app.Broken: Type Missing is not resolved yet. Probably, it was not generated in this round.
```

**Cause:** The element uses a type that does not exist. Usually the import is missing or the name is wrong. The compiler also prints `cannot find symbol`.

**Fix:** Fix the type. If another processor should generate it, check that this processor runs.

### Class is not available during annotation processing

```text
java.lang.UnsupportedOperationException: Class com.example.app.User is not available during annotation processing, because it is not compiled yet. Read it from AnnotationModel.values() instead.
```

**Cause:** The processor read a class from an annotation object.

**Fix:** Read its name from the annotation model. See [Read a class from an annotation](./guides/processor-models.md#read-a-class-from-an-annotation).

### Failed to open file

```text
me.bottdev.kern.meta.core.exceptions.MetaFileOpenException: Failed to open file: com.example.app.RecordIndex
Caused by: javax.annotation.processing.FilerException: Attempt to recreate a file for type com.example.app.RecordIndex
```

**Cause:** The processor created the same file twice. Often the reason is `afterRound`, which runs in every round. For resources, the second line starts with `Attempt to reopen a file for path`.

**Fix:** Write the file once. See [Choose when to write](./guides/generating-files.md#choose-when-to-write).

### File Writer is not opened

```text
me.bottdev.kern.meta.core.exceptions.MetaFileWriteException: File Writer is not opened: routes.txt
```

**Cause:** You called `write` before `open`, or after `close`. The message `File Writer is already opened` means that you called `open` twice.

**Fix:** Call `open` once, right after you create the writer.

### Failed to check rule

```text
me.bottdev.kern.meta.core.exceptions.DiagnosticCheckException: Failed to check rule
```

**Cause:** A `validate` rule threw an exception. The real problem is in the `Caused by` part.

**Fix:** Return `DiagnosticRuleResult.error(...)` instead of an exception.

### created in the last round will not be subject to annotation processing

```text
warning: File for type 'Gen' created in the last round will not be subject to annotation processing.
```

**Cause:** The processor generated a Java class in `afterAll`.

**Fix:** Generate it in a `select` pipeline or in `afterRound`. See [Choose when to write](./guides/generating-files.md#choose-when-to-write).

## Next

- [Reference](./reference.md)
- [Changelog](./changelog.md)
