package me.bottdev.kern.struct.matrix;

/// Read-only access to a matrix. The matrix itself may still change if it is a [MutableMatrix].
///
/// Matrices are equal when they have the same size and equal values, whether they are mutable or not.
///
/// @param <T> type of the values
public interface Matrix<T> {

    int getRows();

    int getColumns();

    /// @throws IndexOutOfBoundsException if the position is outside the matrix
    T get(int row, int column);

    /// Returns the value at a position, or the default one if the value is `null`.
    ///
    /// @throws IndexOutOfBoundsException if the position is outside the matrix
    default T getOrDefault(int row, int column, T defaultValue) {
        T value = get(row, column);
        return value != null ? value : defaultValue;
    }

    default boolean hasSameSize(Matrix<?> other) {
        return getRows() == other.getRows() && getColumns() == other.getColumns();
    }

}
