package me.bottdev.kern.struct.matrix;

import lombok.Getter;

import java.util.Objects;

/// Base of matrices that keep their values in one array, row by row.
/// Subclasses own the array, so that numbers can be stored as primitives.
public abstract class AbstractMatrix<T> implements Matrix<T> {

    @Getter
    protected final int rows;
    @Getter
    protected final int columns;

    protected AbstractMatrix(int rows, int columns) {
        this.rows = rows;
        this.columns = columns;
    }

    /// Returns the length of the array for a matrix of the given size.
    ///
    /// @throws IllegalArgumentException if a size is negative
    /// @throws ArithmeticException if the matrix does not fit into an array
    protected static int length(int rows, int columns) {
        if (rows < 0 || columns < 0)
            throw new IllegalArgumentException("Matrix size can't be negative: %dx%d".formatted(rows, columns));
        return Math.multiplyExact(rows, columns);
    }

    /// Returns the array index of a position.
    ///
    /// @throws IndexOutOfBoundsException if the position is outside the matrix
    protected final int index(int row, int column) {
        if (row < 0 || row >= rows || column < 0 || column >= columns)
            throw new IndexOutOfBoundsException("(%d, %d) is out of bounds for %dx%d matrix".formatted(row, column, rows, columns));
        return row * columns + column;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof Matrix<?> other) || !hasSameSize(other)) return false;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (!Objects.equals(get(row, column), other.get(row, column))) return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        int hash = 31 * rows + columns;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                hash = 31 * hash + Objects.hashCode(get(row, column));
            }
        }
        return hash;
    }

    /// Returns the values with one line per row.
    @Override
    public String toString() {
        StringBuilder text = new StringBuilder();
        for (int row = 0; row < rows; row++) {
            if (row > 0) text.append('\n');
            for (int column = 0; column < columns; column++) {
                if (column > 0) text.append(' ');
                text.append(get(row, column));
            }
        }
        return text.toString();
    }

}
