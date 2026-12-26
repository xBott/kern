package me.bottdev.kern.struct.grid.array;

import lombok.Getter;
import me.bottdev.kern.struct.grid.Grid;
import me.bottdev.kern.struct.grid.GridBuilder;
import me.bottdev.kern.struct.grid.GridPosition;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class ArrayGrid<T> implements Grid<T> {

    protected final double angle;
    protected final int width;
    protected final int height;

    @Getter
    protected final T[][] data;

    @SuppressWarnings("unchecked")
    public ArrayGrid(int width, int height, double angle) {
        this.width = width;
        this.height = height;
        this.angle = angle;
        this.data = (T[][]) new Object[height][width];
    }

    @SuppressWarnings("unchecked")
    public ArrayGrid(T[][] source, double angle) {
        this.height = source.length;
        this.width  = source.length > 0 ? source[0].length : 0;
        this.angle = angle;
        this.data   = (T[][]) new Object[height][width];
        for (int row = 0; row < height; row++) {
            System.arraycopy(source[row], 0, data[row], 0, width);
        }
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    @Override
    public double angle() {
        return angle;
    }

    @Override
    public T get(int row, int column) {
        if (!inBounds(row, column)) throw new IndexOutOfBoundsException(
                "(%d, %d) out of bounds for %dx%d grid".formatted(row, column, width, height)
        );
        return data[row][column];
    }

    @Override
    public GridPosition<T> positioned(int row, int column) {
        T value = get(row, column);
        return new GridPosition<>(row, column, value);
    }

    @Override
    public Optional<T> find(int row, int column) {
        return inBounds(row, column) ? Optional.ofNullable(data[row][column]) : Optional.empty();
    }

    private Set<GridPosition<T>> collectNeighbors(int row, int column, int[] dRow, int[] dColumn) {
        Set<GridPosition<T>> result = new HashSet<>();
        for (int i = 0; i < dRow.length; i++) {
            int nRow = row + dRow[i];
            int nColumn = column + dColumn[i];
            if (inBounds(nRow, nColumn)) {
                result.add(new GridPosition<>(nRow, nColumn, data[nRow][nColumn]));
            }
        }
        return result;
    }

    @Override
    public Set<GridPosition<T>> neighbors4(int row, int column) {
        return collectNeighbors(
                row, column,
                new int[]{0, 0, -1, 1},
                new int[]{-1, 1, 0, 0}
        );
    }

    @Override
    public Set<GridPosition<T>> neighbors8(int row, int column) {
        return collectNeighbors(
                row, column,
                new int[]{-1, 0, 1, -1, 1, -1, 0, 1},
                new int[]{-1, -1, -1, 0, 0, 1, 1, 1}
        );
    }


    @SuppressWarnings("unchecked")
    @Override
    public ArrayGrid<T> copy() {

        T[][] copyData = (T[][]) new Object[height][width];
        for (int row = 0; row < height; row++) {
            System.arraycopy(data[row], 0, copyData[row], 0, width);
        }

        return new ArrayGrid<>(copyData, angle);

    }

    @SuppressWarnings("unchecked")
    @Override
    public MutableArrayGrid<T> toMutable() {

        T[][] copyData = (T[][]) new Object[height][width];
        for (int row = 0; row < height; row++) {
            System.arraycopy(data[row], 0, copyData[row], 0, width);
        }

        return new MutableArrayGrid<>(copyData, angle);

    }

    @Override
    public GridBuilder<T> rotate(double degrees) {

        if (degrees % 90 != 0) throw new IllegalArgumentException(
                "Grid can be rotated only by a multiple of 90 degrees: " + degrees
        );

        int quarterTurns = (int) (normalizeAngle(degrees) / 90);
        boolean swapsSides = quarterTurns % 2 == 1;

        ArrayGridBuilder<T> builder = new ArrayGridBuilder<T>(swapsSides ? height : width, swapsSides ? width : height)
                .angle(normalizeAngle(angle + degrees));

        int lastRow = height - 1;
        int lastColumn = width - 1;

        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                T value = data[row][column];
                switch (quarterTurns) {
                    case 0 -> builder.cell(row, column, value);
                    case 1 -> builder.cell(column, lastRow - row, value);
                    case 2 -> builder.cell(lastRow - row, lastColumn - column, value);
                    default -> builder.cell(lastColumn - column, row, value);
                }
            }
        }

        return builder;
    }

    /// Returns the same angle in the range from 0 to 360, excluding 360.
    private static double normalizeAngle(double degrees) {
        return (degrees % 360 + 360) % 360;
    }

    @Override
    public String toString() {
        var sb = new StringBuilder();
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                sb.append(data[row][column] == null ? "." : data[row][column]);
                if (column < width - 1) sb.append(' ');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

}
