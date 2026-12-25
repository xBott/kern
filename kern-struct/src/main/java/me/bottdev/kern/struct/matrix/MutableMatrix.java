package me.bottdev.kern.struct.matrix;

/// Matrix whose values can be changed. Its size is fixed. Not thread-safe.
///
/// @param <T> type of the values
public interface MutableMatrix<T> extends Matrix<T> {

    /// @throws IndexOutOfBoundsException if the position is outside the matrix
    void set(int row, int column, T value);

}
