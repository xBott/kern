---
id: reference
title: Reference
sidebar_label: Reference
sidebar_position: 4
description: All public types by package, configuration options, and a link to the Javadoc.
---

# Reference

This page lists the public types of every module and the package to import them from. For all methods, see the [Javadoc](pathname:///kern/api/).

## Configuration

Kern reads **no system properties, environment variables or configuration files**, and it has **no annotations** of its own. `kern-meta` works with annotations that you write. You set all options in code:

| Option | Where | Default | Meaning |
|---|---|---|---|
| `allowsSelfLoops(boolean)` | `AdjacencyListGraphBuilder` | `false` | Allows edges from a node to itself. The property is `GraphProperties.ALLOWS_SELF_LOOPS` |
| `allowsParallelEdges(boolean)` | `AdjacencyListGraphBuilder` | `false` | Allows several edges between the same nodes, if the edges are not equal. The property is `GraphProperties.ALLOWS_PARALLEL_EDGES` |
| `property(Property, value)` | `AdjacencyListGraphBuilder` | None | Stores your own value in the graph. Read it with `getProperty` or `findProperty` |
| `allowDuplicates(boolean)` | `TraversalBuilder` | `false` | Visits a node once for each path to it |
| `NeighborMode` | Constructor of `GridPathAdapter` | Required | `FOUR` or `EIGHT` neighbors |
| Weight function | Constructor of `GridPathAdapter` | 1, or √2 for diagonal steps | Cost of a step |
| `angle(double)` | `ArrayGridBuilder` | `0` | Angle that the grid reports. It does not move cells |
| `capacity` | Constructors of `ConcurrentRingBuffer` and `BufferedDiagnosticSink` | Required | Maximum number of elements, a power of two |

## kern-commons

Guides: [Typed keys](./guides/typed-keys.md), [Results](./guides/results.md), [Diagnostics](./guides/diagnostics.md), [Lazy values and buffers](./guides/lazy-and-buffers.md).

### Package `me.bottdev.kern.commons`

| Type | Description |
|---|---|
| `Lazy<T>` | Value that is computed on the first call. Create it with `Lazy.of` |
| `WeakInterner<T>` | Keeps one shared instance for all equal objects |
| `AtomicArray<T>` | Array that several threads can change |
| `AtomicOperations` | `addCap`, an addition without overflow |
| `LockHandle` | Unlocks several locks in a `try` block |
| `Disposable` | Object with `dispose` and `isDisposed`. `Disposable.DISPOSED` is always disposed |

### Package `me.bottdev.kern.commons.key`

| Type | Description |
|---|---|
| `TypedKey<T>` | Key with a type and an optional qualifier |
| `SimpleTypedKey<T>` | Implementation of `TypedKey`. `qualified` returns the same key with another qualifier |
| `KeyUtils` | Creates keys with `key(type)` and `key(type, qualifier)` |

### Package `me.bottdev.kern.commons.registry`

| Type | Description |
|---|---|
| `Registry<K, T>` | Registry with keys of any type |
| `TypedKeyRegistry<T>` | Registry with typed keys |

### Package `me.bottdev.kern.commons.registry.types`

| Type | Description |
|---|---|
| `SimpleRegistry<K, T>` | Thread-safe `Registry` |
| `SimpleTypedKeyRegistry<T>` | Thread-safe `TypedKeyRegistry` |
| `ClassToInstanceRegistry<T>` | Registry of objects by their class |

### Package `me.bottdev.kern.commons.wrapper`

| Type | Description |
|---|---|
| `Result<T, E>` | Value or error. Its cases are `Result.Ok` and `Result.Error` |
| `DiagnosticResult<T, D>` | Value or failure, with diagnostics. Its cases are `DiagnosticResult.Success` and `DiagnosticResult.Failure` |
| `ObjectWrapper<T>` | Common interface of both |

### Package `me.bottdev.kern.commons.diagnostic`

| Type | Description |
|---|---|
| `Diagnostic` | One problem or message |
| `DiagnosticSeverity` | `INFO`, `WARN`, `ERROR` |
| `Diagnostics<D>` | Read-only set of diagnostics |
| `ListDiagnostics<D>` | Implementation of `Diagnostics`. Create it with `builder` or `empty` |
| `DiagnosticsBuilder<D>` | Collects diagnostics |
| `DiagnosticSink<D>` | Receives diagnostics one by one |
| `BufferedDiagnosticSink<D>` | Sink that keeps the latest diagnostics |
| `DiagnosticSinkFactory` | Creates sinks |

### Package `me.bottdev.kern.commons.buffer`

| Type | Description |
|---|---|
| `Buffer<T>` | Collection with a fixed capacity |
| `RingBuffer<T>` | Buffer that replaces its oldest elements |
| `ConcurrentRingBuffer<T>` | Thread-safe `RingBuffer` |

### Exceptions of kern-commons

| Type | Package | Thrown when |
|---|---|---|
| `DiagnosticException` | `me.bottdev.kern.commons.diagnostic.exceptions` | You call `unwrapOrThrow` or `throwIfHasErrors` and there are errors |
| `DisposeException` | `me.bottdev.kern.commons.exceptions` | Kern does not throw it. Use it in your own `Disposable` |

## kern-struct

Guides: [Graphs](./guides/graphs.md), [Traversal](./guides/traversal.md), [Shortest paths](./guides/shortest-paths.md), [Sorting and cycles](./guides/sorting-and-cycles.md), [Spanning trees](./guides/spanning-trees.md), [Grids](./guides/grids.md), [Paths in a grid](./guides/grid-paths.md), [Matrices](./guides/matrices.md).

### Package `me.bottdev.kern.struct`

| Type | Description |
|---|---|
| `PathStructure<N>` | Structure in which paths can be searched. Joins the three interfaces below |
| `ElementProvider<N>` | Returns all elements |
| `NeighborProvider<N>` | Returns the neighbors of a node |
| `WeightProvider<N>` | Returns the weight between two nodes |
| `Path<N>` | Start, target and all nodes of a path |

### Package `me.bottdev.kern.struct.paths`

| Type | Description |
|---|---|
| `WeightedPath<N>` | Path with a distance |
| `CyclePath<N>` | Path that starts and ends with the same node |

### Package `me.bottdev.kern.struct.graph`

| Type | Description |
|---|---|
| `Graph<N, E>` | Read-only access to a graph |
| `MutableGraph<N, E>` | Graph that can change |
| `GraphBuilder<N, E>`, `MutableGraphBuilder<N, E>` | Interfaces of the graph builder |
| `EndpointPair<N>` | An edge |
| `EndpointPairs` | Creates edges |
| `GraphPathAdapter<N>` | Connects a weighted graph with the path search |
| `GraphProperties` | Keys of the built-in properties |
| `AbstractGraph<N, E>` | Base class for your own graph |

### Package `me.bottdev.kern.struct.graph.adjacency`

| Type | Description |
|---|---|
| `AdjacencyListGraphBuilder<N, E>` | Builds graphs. This is the usual way to create one |
| `AdjacencyListGraph<N, E>` | Immutable graph |
| `MutableAdjacencyListGraph<N, E>` | Mutable graph |

### Package `me.bottdev.kern.struct.graph.endpoints`

| Type | Description |
|---|---|
| `Directed<N>`, `Undirected<N>` | Edges without a weight |
| `WeightedDirected<N>`, `WeightedUndirected<N>` | Edges with a weight |
| `Weighted` | Anything with a weight |

### Package `me.bottdev.kern.struct.algorithms`

| Type | Subpackage | Description |
|---|---|---|
| `Traversals` | `traverse` | Entry point: `bfs()` and `dfsPreOrder()` |
| `TraversalStructureSelector`, `TraversalBuilder` | `traverse` | Steps of the traversal builder |
| `TraversalStep`, `TraversalIterator` | `traverse` | Visited node, and the iterator over them |
| `TraversalOrder` | `traverse` | Interface for your own order |
| `BfsTraversalOrder`, `DfsTraversalOrder` | `traverse.orders` | The two built-in orders |
| `PathFinder` | `shortestpath` | Finds the shortest path |
| `DijkstraPathFinder` | `shortestpath` | Implementation of `PathFinder` |
| `DijkstraState` | `shortestpath` | Working data of `DijkstraPathFinder`. You do not need it |
| `TopologicalSorter` | `sort` | Puts the nodes of a graph in order |
| `KahnSorter` | `sort` | Implementation of `TopologicalSorter` |
| `TopologicalSortResult` | `sort` | Result with `ordered` and `layers` |
| `CycleDetector` | `cycle` | Finds a cycle |
| `SimpleCycleDetector` | `cycle` | Implementation of `CycleDetector` |
| `MstBuilder` | `mst` | Builds a minimum spanning tree |
| `PrimMstBuilder` | `mst` | Implementation of `MstBuilder` |

### Package `me.bottdev.kern.struct.grid`

| Type | Description |
|---|---|
| `Grid<T>` | Read-only access to a grid |
| `MutableGrid<T>` | Grid that can change |
| `GridBuilder<T>` | Ends a build with `immutable` or `mutable` |
| `GridPosition<T>` | Row, column and value of a cell |
| `GridFitResult` | `FIT`, `INTERSECTS`, `OUT_OF_BOUNDS` |
| `GridPathAdapter<T>` | Connects a grid with the path search |

### Package `me.bottdev.kern.struct.grid.array`

| Type | Description |
|---|---|
| `ArrayGridBuilder<T>` | Builds grids. This is the usual way to create one |
| `ArrayGrid<T>` | Immutable grid |
| `MutableArrayGrid<T>` | Mutable grid |

### Package `me.bottdev.kern.struct.matrix`

| Type | Description |
|---|---|
| `Matrix<T>`, `MutableMatrix<T>` | Interfaces |
| `DoubleMatrix` | Immutable matrix of `double` values |
| `MutableDoubleMatrix` | Mutable matrix of `double` values |
| `AbstractDoubleMatrix` | Arithmetic of both `double` matrices |
| `AbstractMatrix<T>` | Base class for your own matrix |

### Package `me.bottdev.kern.struct.property`

| Type | Description |
|---|---|
| `Property<T>` | Key with a name and a type. Create it with `Property.of` |
| `PropertyStore` | Values by property |
| `PropertyHolder` | Object with properties, such as a graph |

### Exceptions of kern-struct

| Type | Package | Thrown when |
|---|---|---|
| `GraphSelfLoopException` | `me.bottdev.kern.struct.graph.exceptions` | An edge connects a node with itself, and the graph does not allow it |
| `GraphParallelEdgeException` | `me.bottdev.kern.struct.graph.exceptions` | An edge between the nodes exists already, and the graph does not allow another one |
| `GraphStructureException` | `me.bottdev.kern.struct.graph.exceptions` | You ask for the weight between nodes without an edge |
| `GraphException` | `me.bottdev.kern.struct.graph.exceptions` | Base class of the three above |
| `CircularDependencyException` | `me.bottdev.kern.struct.algorithms.sort` | A graph with a cycle is sorted. This is a checked exception |

## kern-dependency

Guides: [Dependencies](./guides/dependencies.md), [Versioned dependencies](./guides/versioned-dependencies.md), [Resolve in several steps](./guides/incremental-resolution.md).

### Package `me.bottdev.kern.dependency`

Artifact `kern-dependency-api`, added automatically.

| Type | Description |
|---|---|
| `DependencyAware<K>` | Object with a key and dependencies. Implement it |
| `DependencyRequest<K>` | One dependency of an object |
| `DependencyLink` | `REQUIRED`, `OPTIONAL` |
| `DependOrder` | `AFTER`, `BEFORE` |
| `DependentContainer<K, T>` | Objects to resolve |
| `DependencyResolver` | Resolves a container |
| `StatefulDependencyResolver<K, T>` | Resolves containers one after another |
| `DependencyResolverState<K, T>` | What a stateful resolver remembers |
| `ResolutionResult<K, T>` | Result with `ordered` and `layers` |
| `DependencyDiagnostic` | A problem, see [below](#kinds-of-dependencydiagnostic) |

### Other packages of kern-dependency

| Type | Package | Description |
|---|---|---|
| `SimpleDependentContainer<K, T>` | `me.bottdev.kern.dependency.containers` | Container with a builder |
| `ResolverForgetException` | `me.bottdev.kern.dependency.exceptions` | Thrown by `forget` when other objects depend on the key |
| `AbstractGraphStatefulResolver<K, T, R>` | `me.bottdev.kern.dependency.graph` | Base class for your own resolver |
| `GraphDependencyResolverState<K, T>` | `me.bottdev.kern.dependency.graph` | State of the graph resolvers |
| `SimpleDependencyRequest<K>` | `me.bottdev.kern.dependency.simple` | Request without a version |
| `GraphDependencyResolver` | `me.bottdev.kern.dependency.simple.graph` | Resolver without versions |
| `GraphStatefulDependencyResolver<K, T>` | `me.bottdev.kern.dependency.simple.graph` | Stateful resolver without versions |
| `VersionedDependencyAware<K>` | `me.bottdev.kern.dependency.versioned` | Object with a version. Implement it |
| `VersionedDependencyRequest<K>` | `me.bottdev.kern.dependency.versioned` | Request with a version range |
| `VersionedDependencyResolver` | `me.bottdev.kern.dependency.versioned` | Resolves versioned objects |
| `StatefulVersionedDependencyResolver<K, T>` | `me.bottdev.kern.dependency.versioned` | The same, one container after another |
| `GraphVersionedDependencyResolver` | `me.bottdev.kern.dependency.versioned.graph` | Implementation of `VersionedDependencyResolver` |
| `GraphStatefulVersionedDependencyResolver<K, T>` | `me.bottdev.kern.dependency.versioned.graph` | Implementation of `StatefulVersionedDependencyResolver` |

### Kinds of `DependencyDiagnostic`

All kinds have the severity `ERROR`.

| Record | `type()` | Reported when |
|---|---|---|
| `Missing` | `missing_dependency` | A required dependency does not exist |
| `VersionMismatch` | `version_mismatch` | A dependency exists, but its version is not in the range |
| `InvalidVersion` | `invalid_version` | The version of a dependency does not follow SemVer |
| `Circular` | `circular_dependency` | Objects depend on each other |
| `Duplicate` | `duplicate_entry` | A stateful resolver remembers the key already |

## kern-meta

Guides: [First annotation processor](./guides/annotation-processors.md), [Processor pipelines](./guides/processor-pipelines.md), [Models of the source code](./guides/processor-models.md), [Generate files](./guides/generating-files.md).

### Package `me.bottdev.kern.meta.apt`

Artifact `kern-meta-apt`.

| Type | Description |
|---|---|
| `AbstractMetaProcessor` | Base class of your processor |
| `AptLogger`, `AptFileFactory`, `AptFileWriter` | Implementations for the Java compiler. Use them through `context()` |

The packages below `me.bottdev.kern.meta.apt.models` contain the implementations of the models. Their names start with `Apt`, and the helpers are `ModelUtils` and `TypeRefReader`. Use the interfaces from `kern-meta-core` instead.

### Package `me.bottdev.kern.meta.core`

Artifact `kern-meta-core`, added automatically.

| Type | Description |
|---|---|
| `ProcessingContext` | Logger, file factory and model registry. Returned by `context()` |
| `Logger` | Prints compiler messages |
| `MessageType` | `INFO`, `WARN`, `ERROR` |
| `FileFactory` | Creates writers for resources and Java classes |
| `FileWriter` | Writes one file |

### Package `me.bottdev.kern.meta.core.configuration`

| Type | Subpackage | Description |
|---|---|---|
| `ProcessorConfigurationBuilder` | | Has `select`, `afterRound` and `afterAll` |
| `BoundPipelineBuilder<M>` | `bound` | Steps after `select` |
| `EmptyStandalonePipelineBuilder` | `standalone` | Steps after `afterRound` and `afterAll` |
| `ResultStandalonePipelineBuilder<M>` | `standalone` | The same steps after `map` |

The other types in these packages run the pipelines. You do not need them in a processor: `Pipeline`, `PipelineBuilder`, `PipelineContext`, `ProcessorConfiguration`, `ProcessorConfigurationBuilderImpl`, `BoundPipeline`, `BoundPipelineContext`, `BoundPipelineBuilderImpl`, `StandalonePipeline`, `StandalonePipelineContext`, `EmptyStandalonePipeline`, `EmptyStandalonePipelineBuilderImpl`, `ResultStandalonePipeline`, `ResultStandalonePipelineBuilderImpl`.

### Package `me.bottdev.kern.meta.core.diagnostic`

| Type | Subpackage | Description |
|---|---|---|
| `DiagnosticRuleResult` | | Result of a rule: `ok()`, `warn(message)` or `error(message)` |
| `DiagnosticRule`, `DiagnosticBuilder` | | Common interfaces |
| `DiagnosticResult` | | Errors and warnings of all rules |
| `BoundDiagnosticRule<M>`, `BoundDiagnosticBuilder<M>` | `bound` | Rules that check a value |
| `StandaloneDiagnosticRule`, `StandaloneDiagnosticBuilder` | `standalone` | Rules without a value |

:::note
`me.bottdev.kern.meta.core.diagnostic.DiagnosticResult` is not the `DiagnosticResult` from `kern-commons`. Check the import.
:::

### Package `me.bottdev.kern.meta.core.models`

| Type | Subpackage | Description |
|---|---|---|
| `ModelKind<M>` | | Kinds for `select`. See the [table of kinds](./guides/processor-models.md#choose-the-model-kind) |
| `Model`, `NamedModel`, `ModifiedModel` | | Common interfaces of the models |
| `TypeModel` | `type` | Common interface of the five type models |
| `ClassModel`, `InterfaceModel`, `EnumModel`, `RecordModel`, `AnnotationTypeModel` | `type` | Types |
| `ExecutableModel` | `executable` | Common interface of methods and constructors |
| `MethodModel`, `ConstructorModel` | `executable` | Methods and constructors |
| `VariableModel` | `variable` | Common interface of the four models below |
| `FieldModel`, `ParameterModel`, `EnumConstantModel`, `RecordComponentModel` | `variable` | Variables |
| `PackageModel`, `TypeParameterModel`, `AnnotationElementModel` | | Other elements |
| `Modifier` | | Name of a modifier in upper case, such as `PUBLIC` |
| `TypeRef` | | Name of a type with its type arguments |
| `ModelRef<M>` | | Reference to a model of a known kind |
| `ModelRegistry`, `ModelIndex<M>` | | Processed models, and the models of one kind |
| `AnnotationModel`, `AnnotationValueModel` | | Annotation as it is written in the source code |
| `AnnotationProxyFactory` | | Creates annotation objects for `Model.annotation` |
| `ElementHandle`, `ElementRepresentation` | | Access to the compiler element |
| `ModelFactory<E>` | | Creates models from compiler elements |

### Exceptions of kern-meta

All are unchecked and are in `me.bottdev.kern.meta.core.exceptions`.

| Type | Thrown when |
|---|---|
| `MetaException` | Base class of all below |
| `MetaFileOpenException` | A file cannot be created, or the writer is open already |
| `MetaFileWriteException` | You write before `open`, or writing fails |
| `DiagnosticCheckException` | A `validate` rule throws an exception |
| `DeferException` | A type does not exist yet. You can throw it too, see [Generate files](./guides/generating-files.md#use-types-that-are-not-generated-yet) |
| `PipelineException` | Kern does not throw it now |
