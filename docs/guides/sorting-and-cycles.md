---
id: sorting-and-cycles
title: Sorting and cycles
sidebar_label: Sorting and cycles
sidebar_position: 8
description: Order the nodes of a directed graph so that dependencies come first, and find cycles.
---

# Sorting and cycles

You put the nodes of a directed graph in order, and you find cycles that make an order impossible. Module: `kern-struct`.

If your objects can list their own dependencies, use [kern-dependency](./dependencies.md) instead. It builds the graph for you.

## Sort a graph

An edge goes from a node to **what it needs**. The needed node comes first in the result.

```java
Graph<String, Directed<String>> steps = new AdjacencyListGraphBuilder<String, Directed<String>>()
        .addEdge(EndpointPairs.directed("test", "compile"))
        .addEdge(EndpointPairs.directed("jar", "compile"))
        .addEdge(EndpointPairs.directed("publish", "test"))
        .addEdge(EndpointPairs.directed("publish", "jar"))
        .immutable();

TopologicalSorter sorter = new KahnSorter(new SimpleCycleDetector());
TopologicalSortResult<String> sorted = sorter.sort(steps);

System.out.println(sorted.ordered());
System.out.println(sorted.layers());
```

```text title="Output"
[compile, test, jar, publish]
[[compile], [test, jar], [publish]]
```

- `ordered` is one list. Use it to run the steps one after another.
- `layers` groups the nodes. Nodes in one layer do not need each other, so you can run them at the same time. Finish a layer before you start the next one.

:::warning
Many libraries use the opposite direction, where an edge `A -> B` means that `A` comes first. Here `A -> B` means that `A` needs `B`, so `B` comes first.
:::

## Handle a cycle

`sort` throws the checked exception `CircularDependencyException` if there is no valid order:

```java
Graph<String, Directed<String>> broken = new AdjacencyListGraphBuilder<String, Directed<String>>()
        .addEdge(EndpointPairs.directed("a", "b"))
        .addEdge(EndpointPairs.directed("b", "c"))
        .addEdge(EndpointPairs.directed("c", "a"))
        .immutable();

try {
    sorter.sort(broken);
} catch (CircularDependencyException ex) {
    System.out.println(ex.getMessage());
    System.out.println(ex.getCyclePath().nodes());
}
```

```text title="Output"
Circular dependency is found in the graph: a -> b -> c ---> a
[a, b, c, a]
```

## Look for a cycle only

```java
CycleDetector detector = new SimpleCycleDetector();
System.out.println(detector.detect(broken).isPresent());
System.out.println(detector.detect(steps).isPresent());
```

```text title="Output"
true
false
```

## Rules

- Both classes accept only graphs with `Directed` or `WeightedDirected` edges. The compiler rejects others.
- The detector returns the first cycle it finds, not all of them. The first and the last node of the path are the same.
- A self-loop is a cycle too. The graph must allow it, see [Graphs](./graphs.md#rules).

## Next

- [Dependencies](./dependencies.md)
- [Spanning trees](./spanning-trees.md)
