package me.bottdev.kern.struct.matrix;

import java.util.function.DoubleBinaryOperator;

/// Matrix of `double` values with arithmetic. Operations never change their operands and return an immutable matrix.
public abstract sealed class AbstractDoubleMatrix extends AbstractMatrix<Double> permits DoubleMatrix, MutableDoubleMatrix {

    final double[] data;

    /// @param data values row by row, not copied
    AbstractDoubleMatrix(int rows, int columns, double[] data) {
        super(rows, columns);
        this.data = data;
    }

    @Override
    public Double get(int row, int column) {
        return getDouble(row, column);
    }

    /// Returns the value at a position without boxing.
    ///
    /// @throws IndexOutOfBoundsException if the position is outside the matrix
    public double getDouble(int row, int column) {
        return data[index(row, column)];
    }

    /// Returns a copy of the values, row by row.
    public double[] toArray() {
        return data.clone();
    }

    /// Returns a mutable copy.
    public MutableDoubleMatrix toMutable() {
        return new MutableDoubleMatrix(rows, columns, data.clone());
    }

    /// Returns an immutable matrix with the current values.
    public abstract DoubleMatrix toImmutable();

    /// @throws IllegalArgumentException if the sizes differ
    public DoubleMatrix add(AbstractDoubleMatrix other) {
        return combine(other, Double::sum);
    }

    /// @throws IllegalArgumentException if the sizes differ
    public DoubleMatrix subtract(AbstractDoubleMatrix other) {
        return combine(other, (first, second) -> first - second);
    }

    private DoubleMatrix combine(AbstractDoubleMatrix other, DoubleBinaryOperator operator) {
        if (!hasSameSize(other)) throw new IllegalArgumentException(
                "Matrices have different sizes: %dx%d and %dx%d".formatted(rows, columns, other.rows, other.columns)
        );

        double[] result = new double[data.length];
        for (int index = 0; index < result.length; index++) {
            result[index] = operator.applyAsDouble(data[index], other.data[index]);
        }
        return new DoubleMatrix(rows, columns, result);
    }

    /// @throws IllegalArgumentException if this matrix does not have as many columns as the other one has rows
    public DoubleMatrix multiply(AbstractDoubleMatrix other) {
        if (columns != other.rows) throw new IllegalArgumentException(
                "Matrices can't be multiplied: %dx%d and %dx%d".formatted(rows, columns, other.rows, other.columns)
        );

        double[] result = new double[length(rows, other.columns)];
        for (int row = 0; row < rows; row++) {
            for (int inner = 0; inner < columns; inner++) {
                double value = data[row * columns + inner];
                for (int column = 0; column < other.columns; column++) {
                    result[row * other.columns + column] += value * other.data[inner * other.columns + column];
                }
            }
        }
        return new DoubleMatrix(rows, other.columns, result);
    }

}
