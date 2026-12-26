---
id: grids
title: Grids
sidebar_label: Grids
sidebar_position: 10
description: Build a two-dimensional grid, read it, rotate it, and place one grid inside another.
---

# Grids

You build a two-dimensional grid, rotate it, and place it inside a larger one. Module: `kern-struct`.

## Build and read a grid

The constructor takes the **width** first and then the height. All other methods take the **row** first and then the column. Both start at 0.

```java
Grid<Character> room = new ArrayGridBuilder<Character>(3, 2)
        .row(0, new Character[]{'A', 'B', 'C'})
        .row(1, new Character[]{'D', 'E', 'F'})
        .immutable();

System.out.print(room);
System.out.println(room.get(1, 0));
System.out.println(room.find(5, 5));
```

```text title="Output"
A B C
D E F
D
Optional.empty
```

A cell without a value is `null`. `toString` prints it as a dot. `get` throws `IndexOutOfBoundsException` outside the grid, and `find` returns an empty `Optional`.

You can also fill a grid with `cell`, `column` and `fill`, or pass a ready array to the constructor.

## Rotate a grid

`rotate` turns the grid clockwise. The source grid does not change. The result is a builder, so you choose between `immutable()` and `mutable()`.

```java
Grid<Character> rotated = room.rotate(90).immutable();

System.out.print(rotated);
System.out.println(rotated.angle());
```

```text title="Output"
D A
E B
F C
90.0
```

The angle must be a multiple of 90. It can be negative. `angle` returns the sum of all rotations, from 0 up to 360, without 360 itself.

## Place a grid inside another

`fit` copies a grid into a mutable one, if there is space. Rows and columns are those of its top left corner.

```java
MutableGrid<String> floor = new ArrayGridBuilder<String>(4, 3).mutable();
Grid<String> table = new ArrayGridBuilder<String>(2, 2).fill("T").immutable();

System.out.println(floor.fit(0, 0, table, false));
System.out.println(floor.fit(1, 1, table, false));
System.out.println(floor.fit(2, 2, table, false));
System.out.print(floor);
```

```text title="Output"
FIT
INTERSECTS
OUT_OF_BOUNDS
T T . .
T T . .
. . . .
```

`canFit` does the same check without a change. If the last argument is `true`, used cells are overwritten.

## Find neighbors

`neighbors4` returns the cells above, below, left and right. `neighbors8` also returns the diagonal ones.

```java
System.out.println(room.neighbors4(0, 0).size());
System.out.println(room.neighbors8(0, 0).size());
System.out.println(room.neighbors8(0, 0).contains(new GridPosition<>(1, 1, 'E')));
```

```text title="Output"
2
3
true
```

The order of the neighbors is not defined.

:::warning
The builder ignores wrong positions without an error. `cell(9, 9, value)` does nothing, and `row` and `column` cut off values that do not fit.
:::

:::warning
`new ArrayGridBuilder<>(array)` uses your array directly, so `cell`, `row`, `column` and `fill` change it. All rows must be at least as long as the first one, otherwise `immutable()` throws `ArrayIndexOutOfBoundsException`.
:::

:::warning
`fit` treats a grid as a full rectangle. Empty cells of the placed grid also need free space, and with `override` they erase the cells below them.
:::

:::warning
`ArrayGrid.getData()` returns the internal array, so you can change even an immutable grid through it. For a grid of a concrete type it usually fails: `Character[][] data = grid.getData()` throws `ClassCastException`. Use `get` instead.
:::

:::note
Grids do not define `equals`. Two grids with the same cells are not equal.
:::

## Next

- [Paths in a grid](./grid-paths.md)
- [Matrices](./matrices.md)
