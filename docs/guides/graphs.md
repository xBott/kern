---
id: graphs
title: Graphs
sidebar_label: Graphs
sidebar_position: 5
description: Build a graph, ask it questions, change it, and choose the right kind of edge.
---

# Graphs

You build a graph, read its nodes and edges, and change it. Module: `kern-struct`.

## Build a graph

A graph has a node type and an edge type. Create the edges with `EndpointPairs`:

```java
Graph<String, Directed<String>> imports = new AdjacencyListGraphBuilder<String, Directed<String>>()
        .addNode("docs")
        .addEdge(EndpointPairs.directed("app", "core"))
        .addEdge(EndpointPairs.directed("app", "web"))
        .addEdge(EndpointPairs.directed("web", "core"))
        .immutable();

System.out.println(imports.nodes());
System.out.println(imports.edges());
```

```text title="Output"
[docs, app, core, web]
[app -> core, app -> web, web -> core]
```

`addEdge` also adds the nodes of the edge. You need `addNode` only for nodes without edges.

## Choose the edge type

| Edge type | Factory method | Use it for |
|---|---|---|
| `Directed` | `EndpointPairs.directed` | [Sorting and cycles](./sorting-and-cycles.md) |
| `Undirected` | `EndpointPairs.undirected` | Mutual relations |
| `WeightedDirected` | `EndpointPairs.weightedDirected` | [Shortest paths](./shortest-paths.md) with one-way roads |
| `WeightedUndirected` | `EndpointPairs.weightedUndirected` | Shortest paths and [spanning trees](./spanning-trees.md) |

## Ask questions

```java
System.out.println(imports.successors("app"));
System.out.println(imports.predecessors("core"));
System.out.println(imports.roots());
System.out.println(imports.leaves());
System.out.println(imports.hasEdgeConnecting("core", "app"));
```

```text title="Output"
[core, web]
[app, web]
[docs, app]
[docs, core]
false
```

`successors` follows the direction of the edges, and `predecessors` goes against it. `adjacentNodes` ignores the direction. In an undirected graph all three return the same nodes.

## Change a graph

An immutable graph has no methods for changes. Build with `mutable()`, or copy an existing graph with `toMutable()`:

```java
MutableGraph<String, Directed<String>> draft = imports.toMutable();
draft.removeNode("docs");
draft.addEdge(EndpointPairs.directed("web", "json"));

System.out.println(draft.nodes());
System.out.println(imports.nodes());
```

```text title="Output"
[app, core, web, json]
[docs, app, core, web]
```

`toImmutable()` returns a read-only copy. `addAllEdges` checks all edges first, so it adds either all of them or none.

## Take a part of a graph

```java
System.out.println(imports.subgraph(Set.of("app", "web")).edges());
System.out.println(imports.filterEdges(edge -> !edge.target().equals("core")).edges());
```

```text title="Output"
[app -> web]
[app -> web]
```

`subgraph` throws `NoSuchElementException` if a node is not in the graph. `filterNodes` takes a condition instead of a set.

## Rules

- Nodes are compared with `equals`, so use records, strings or other values that do not change.
- Self-loops and parallel edges are not allowed by default. They throw `GraphSelfLoopException` and `GraphParallelEdgeException`. Allow them in the builder with `allowsSelfLoops(true)` and `allowsParallelEdges(true)`.
- Edges `A -> B` and `B -> A` are not parallel.
- Methods that read an unknown node return an empty result. They do not throw.
- An immutable graph can be read from several threads. A mutable graph is not thread-safe.

:::warning
Edges are compared by their nodes, and the weight is ignored. If you add `A -> B` with weight 10 and then `A -> B` with weight 1 to a **builder**, it keeps the first edge without an error. A mutable graph throws `GraphParallelEdgeException` in this case.
:::

:::warning
`allowsParallelEdges(true)` has no effect for the four built-in edge types, because equal edges are stored only once. To keep two edges between the same nodes, write your own edge class in which the edges are not equal, for example by comparing a name too.
:::

:::warning
The weight of a built-in edge can change through `setWeight`, even in an immutable graph. Copies of a graph share the same edge objects, so the weight changes in all of them. To change a weight in one graph, use `replaceEdge` with a new edge.
:::

## Next

- [Traversal](./traversal.md)
- [Shortest paths](./shortest-paths.md)
- [Reference: kern-struct](../reference.md#kern-struct)
