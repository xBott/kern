package me.bottdev.kern.struct.grid;

import java.util.Optional;
import java.util.Set;

public interface Grid<T> {

    /// Returns the angle in degrees by which this grid is rotated.
    double angle();

    int width();
    int height();

    T get(int row, int column);
    GridPosition<T> positioned(int row, int column);

    Optional<T> find(int row, int column);

    default boolean inBounds(int row, int column) {
        return row >= 0 && column >= 0 && row < height() && column < width();
    }

    Set<GridPosition<T>> neighbors4(int row, int column);
    Set<GridPosition<T>> neighbors8(int row, int column);

    Grid<T> copy();

    MutableGrid<T> toMutable();

    /// Rotates the grid clockwise. This grid does not change; the result keeps empty cells
    /// and has the sum of both angles, from 0 to 360 degrees, excluding 360.
    ///
    /// @param degrees multiple of 90, may be negative
    /// @throws IllegalArgumentException if the angle is not a multiple of 90
    GridBuilder<T> rotate(double degrees);

}
