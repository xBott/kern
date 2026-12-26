---
id: grid-paths
title: Paths in a grid
sidebar_label: Paths in a grid
sidebar_position: 11
description: Find a way through a grid with walls and with cells of different cost.
---

# Paths in a grid

You find the shortest way through a grid with walls. Module: `kern-struct`.

## Find a way around walls

`GridPathAdapter` connects a grid with the [path search](./shortest-paths.md). The function returns the cost of a step. An infinite cost makes a wall.

```java
Grid<Character> maze = new ArrayGridBuilder<Character>(4, 3)
        .row(0, new Character[]{'.', '#', '.', '.'})
        .row(1, new Character[]{'.', '#', '.', '#'})
        .row(2, new Character[]{'.', '.', '.', '.'})
        .immutable();

GridPathAdapter<Character> steps = new GridPathAdapter<>(
        maze,
        GridPathAdapter.NeighborMode.FOUR,
        (from, to) -> to.value() == '#' ? Double.POSITIVE_INFINITY : 1.0
);

var way = new DijkstraPathFinder()
        .find(steps, maze.positioned(0, 0), maze.positioned(0, 3))
        .orElseThrow();

System.out.println(way.distance());
System.out.println(way.nodes().stream()
        .map(cell -> cell.row() + "," + cell.column())
        .collect(Collectors.joining(" ")));
```

```text title="Output"
7.0
0,0 1,0 2,0 2,1 2,2 1,2 0,2 0,3
```

## Choose the neighbors

| Mode | Steps | Cost without a function |
|---|---|---|
| `FOUR` | Up, down, left, right | 1 |
| `EIGHT` | Also diagonal | 1, and √2 for a diagonal step |

Leave out the function if all cells can be used. If you pass one, it sets the cost of diagonal steps too.

## Rules

- Create the start and the target with `grid.positioned(row, column)`. A position contains the value of its cell, so a position with another value is not found.
- The function gets both cells, so the cost can depend on where the step comes from.
- Do not change the grid while you search.

:::warning
Use `Double.POSITIVE_INFINITY` for walls, not `Double.MAX_VALUE`. With `MAX_VALUE` the search goes through a wall if there is no other way, instead of returning an empty `Optional`.
:::

:::warning
In the mode `EIGHT`, a diagonal step can pass between two walls that touch at a corner. The adapter does not check the cells next to the step. If you need this, forbid such steps in the function.
:::

## Next

- [Matrices](./matrices.md)
- [Reference: kern-struct](../reference.md#kern-struct)
