package me.bottdev.kern.struct.matrix;

import java.util.Arrays;

/// Mutable matrix of `double` values, filled with zeros at first. Not thread-safe.
public final class MutableDoubleMatrix extends AbstractDoubleMatrix implements MutableMatrix<Double> {

    /// @throws IllegalArgumentException if a size is negative
    public MutableDoubleMatrix(int rows, int columns) {
        this(rows, columns, new double[length(rows, columns)]);
    }

    MutableDoubleMatrix(int rows, int columns, double[] data) {
        super(rows, columns, data);
    }

    /// @throws NullPointerException if the value is `null`
    @Override
    public void set(int row, int column, Double value) {
        setDouble(row, column, value);
    }

    /// Changes the value at a position without boxing.
    ///
    /// @throws IndexOutOfBoundsException if the position is outside the matrix
    public void setDouble(int row, int column, double value) {
        data[index(row, column)] = value;
    }

    /// Copies values into a row.
    ///
    /// @throws IndexOutOfBoundsException if there is no such row
    /// @throws IllegalArgumentException if the number of values is not the number of columns
    public MutableDoubleMatrix setRow(int row, double... values) {
        if (row < 0 || row >= rows)
            throw new IndexOutOfBoundsException("Row %d is out of bounds for %dx%d matrix".formatted(row, rows, columns));
        if (values.length != columns)
            throw new IllegalArgumentException("Row of %dx%d matrix can't have %d values".formatted(rows, columns, values.length));
        System.arraycopy(values, 0, data, row * columns, columns);
        return this;
    }

    /// Sets every value.
    public MutableDoubleMatrix fill(double value) {
        Arrays.fill(data, value);
        return this;
    }

    @Override
    public DoubleMatrix toImmutable() {
        return new DoubleMatrix(rows, columns, data.clone());
    }

}
