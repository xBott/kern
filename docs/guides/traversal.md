---
id: traversal
title: Traversal
sidebar_label: Traversal
sidebar_position: 6
description: Visit the nodes of a graph breadth-first or depth-first, skip parts of it, and stop early.
---

# Traversal

You visit all nodes that can be reached from a start node, skip some of them, and stop early. Module: `kern-struct`.

## Visit the nodes

```java
Graph<String, Directed<String>> folders = new AdjacencyListGraphBuilder<String, Directed<String>>()
        .addEdge(EndpointPairs.directed("root", "src"))
        .addEdge(EndpointPairs.directed("root", "build"))
        .addEdge(EndpointPairs.directed("src", "main"))
        .addEdge(EndpointPairs.directed("src", "test"))
        .addEdge(EndpointPairs.directed("build", "classes"))
        .immutable();

System.out.println(Traversals.bfs().on(folders).from("root").stream()
        .map(TraversalStep::node).toList());
System.out.println(Traversals.dfsPreOrder().on(folders).from("root").stream()
        .map(TraversalStep::node).toList());
```

```text title="Output"
[root, src, build, main, test, classes]
[root, src, main, test, build, classes]
```

| Order | What comes first |
|---|---|
| `Traversals.bfs()` | Nodes that are closer to the start |
| `Traversals.dfsPreOrder()` | A node, then everything below it, then the next neighbor |

## Use the step

Each step knows its node, its depth and the node it was reached from:

```java
Traversals.dfsPreOrder().on(folders).from("src").stream().forEach(step ->
        System.out.println("  ".repeat(step.depth()) + step.node()
                + step.parent().map(parent -> " (in " + parent + ")").orElse("")));
```

```text title="Output"
src
  main (in src)
  test (in src)
```

## Skip nodes and stop

`skipSubtree` leaves out the nodes behind the current one. `stop` ends the traversal.

```java
List<String> visited = new ArrayList<>();
Traversals.dfsPreOrder().on(folders).from("root").iterator().forEachRemaining(step -> {
    visited.add(step.node());
    if (step.node().equals("src")) step.skipSubtree();
});
System.out.println(visited);
```

```text title="Output"
[root, src, build, classes]
```

Skipped nodes are still visited if another path leads to them.

## Rules

- `from` is required. Without it, `iterator()` and `stream()` throw `NullPointerException` with the message `Start node must be non-null.`
- Each node is visited once, so cycles are safe.
- Call `skipSubtree` on the current step. After the next step it has no effect.
- `on` accepts any `NeighborProvider`, not only graphs. It is an interface with one method, so you can traverse your own structure. Declare the type first: `NeighborProvider<Folder> tree = folder -> folder.children();`, then call `Traversals.bfs().on(tree)`.

:::warning
`allowDuplicates(true)` visits a node once for each path that leads to it. In a graph with a cycle this never ends, unless you call `stop` or limit the stream.
:::

:::warning
The start node is not checked. If it is not in the graph, you get one step with that node and no error.
:::

## Next

- [Shortest paths](./shortest-paths.md)
- [Sorting and cycles](./sorting-and-cycles.md)
