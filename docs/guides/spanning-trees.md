---
id: spanning-trees
title: Spanning trees
sidebar_label: Spanning trees
sidebar_position: 9
description: Connect all nodes of a graph with the lowest total weight.
---

# Spanning trees

You connect all nodes of a graph with the lowest total weight. Module: `kern-struct`.

## Build the tree

A minimum spanning tree keeps only the edges that are needed to connect all nodes. For example, it finds the shortest cable that connects all houses.

```java
Graph<String, WeightedUndirected<String>> cables = new AdjacencyListGraphBuilder<String, WeightedUndirected<String>>()
        .addEdge(EndpointPairs.weightedUndirected("A", "B", 1))
        .addEdge(EndpointPairs.weightedUndirected("B", "C", 2))
        .addEdge(EndpointPairs.weightedUndirected("A", "C", 5))
        .addEdge(EndpointPairs.weightedUndirected("C", "D", 3))
        .immutable();

Graph<String, WeightedUndirected<String>> tree = new PrimMstBuilder()
        .apply(cables, new AdjacencyListGraphBuilder<>())
        .orElseThrow();

System.out.println(tree.edges());
System.out.println(tree.edges().stream().mapToDouble(Weighted::weight).sum());
```

```text title="Output"
[A -- B, B -- C, C -- D]
6.0
```

The second argument is the builder of the result. Pass a new, empty one for every call.

## Rules

- The edges must be undirected and have a weight, such as `WeightedUndirected`. The compiler rejects others.
- The result is an empty `Optional` if the graph has no nodes, or if some nodes are not connected with the others.
- Negative weights are allowed here.
- The tree contains the same edge objects as the source graph.

## Next

- [Grids](./grids.md)
- [Reference: kern-struct](../reference.md#kern-struct)
