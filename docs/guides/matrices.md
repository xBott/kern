---
id: matrices
title: Matrices
sidebar_label: Matrices
sidebar_position: 12
description: Create matrices of doubles, calculate with them, and rotate vectors.
---

# Matrices

You create matrices of `double` values, multiply them, and rotate a vector. Module: `kern-struct`.

## Create and calculate

Pass the number of rows, the number of columns, and the values row by row:

```java
DoubleMatrix first = DoubleMatrix.of(2, 2,
        1, 2,
        3, 4);
DoubleMatrix second = DoubleMatrix.of(2, 1,
        10,
        20);

System.out.println(first.multiply(second));
System.out.println(first.add(first).getDouble(1, 1));
```

```text title="Output"
50.0
110.0
8.0
```

A `DoubleMatrix` never changes. `add`, `subtract` and `multiply` return a new one.

## Fill a matrix step by step

```java
MutableDoubleMatrix draft = new MutableDoubleMatrix(2, 2);
draft.setRow(0, 1, 2);
draft.setDouble(1, 1, 4);

DoubleMatrix ready = draft.toImmutable();
System.out.println(ready);
System.out.println(ready.equals(draft));
```

```text title="Output"
1.0 2.0
0.0 4.0
true
```

A new mutable matrix is filled with zeros. Matrices are equal when they have the same size and the same values, whether they are mutable or not.

## Rotate a vector

```java
DoubleMatrix vector = DoubleMatrix.of(2, 1, 1, 0);
System.out.println(DoubleMatrix.getRotationMatrix(90).multiply(vector));
```

```text title="Output"
0.0
1.0
```

For multiples of 90 degrees the values are exact.

## Rules

- Sizes are checked. A wrong size throws `IllegalArgumentException`, and a wrong position throws `IndexOutOfBoundsException`.
- Use `getDouble` and `setDouble` in loops. `get` and `set` create `Double` objects.
- `DoubleMatrix` can be shared between threads. `MutableDoubleMatrix` cannot.

:::note
`getRotationMatrix` turns counterclockwise when the y axis points up. [`Grid.rotate`](./grids.md#rotate-a-grid) turns clockwise.
:::

## Next

- [Dependencies](./dependencies.md)
- [Reference: kern-struct](../reference.md#kern-struct)
