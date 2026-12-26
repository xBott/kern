---
id: shortest-paths
title: Shortest paths
sidebar_label: Shortest paths
sidebar_position: 7
description: Find the shortest path in a weighted graph or in your own structure with Dijkstra's algorithm.
---

# Shortest paths

You find the shortest path between two nodes, first in a graph and then in your own structure. Module: `kern-struct`.

## Search in a graph

The edges must have a weight. `GraphPathAdapter` connects the graph with the search:

```java
Graph<String, WeightedDirected<String>> roads = new AdjacencyListGraphBuilder<String, WeightedDirected<String>>()
        .addEdge(EndpointPairs.weightedDirected("A", "B", 1))
        .addEdge(EndpointPairs.weightedDirected("B", "C", 2))
        .addEdge(EndpointPairs.weightedDirected("A", "C", 10))
        .immutable();

PathFinder finder = new DijkstraPathFinder();
GraphPathAdapter<String> map = new GraphPathAdapter<>(roads);

WeightedPath<String> path = finder.find(map, "A", "C").orElseThrow();
System.out.println(path.nodes());
System.out.println(path.distance());
```

```text title="Output"
[A, B, C]
3.0
```

`find` returns an empty `Optional` if the target cannot be reached:

```java
System.out.println(finder.find(map, "C", "A"));
```

```text title="Output"
Optional.empty
```

## Search in your own structure

Implement `PathStructure` when your data is not a graph object. Then you do not need to build one. This one can double a number for 1 point or add one for 3 points:

```java
class Numbers implements PathStructure<Integer> {

    @Override
    public Set<Integer> elements() {
        return IntStream.rangeClosed(1, 100).boxed().collect(Collectors.toSet());
    }

    @Override
    public Iterable<Integer> neighbors(Integer number) {
        return Stream.of(number * 2, number + 1).filter(next -> next <= 100).toList();
    }

    @Override
    public double weightBetween(Integer from, Integer to) {
        return to == from * 2 ? 1 : 3;
    }

}

System.out.println(finder.find(new Numbers(), 1, 9).orElseThrow());
```

```text title="Output"
1 -> 2 -> 4 -> 8 -> 9(6.0)
```

The search reads only the neighbors and weights that it needs, so a large structure is not a problem.

## Rules

- Weights must be zero or more. A negative weight or `NaN` throws `IllegalArgumentException`, but only when the search reaches it.
- A weight of `Double.POSITIVE_INFINITY` means that there is no way through.
- `distance` is the sum of the weights along the path.
- `DijkstraPathFinder` has no state, so you can share one object.

:::warning
Do not use `GraphPathAdapter` with parallel edges. For two edges between the same nodes it takes the first one, not the one with the lowest weight, so the path can be too long. Keep only the lightest edge between two nodes.
:::

:::warning
The nodes are not checked. If the start equals the target, you get a path with distance 0, even if the node is not in the graph.
:::

## Next

- [Paths in a grid](./grid-paths.md)
- [Spanning trees](./spanning-trees.md)
