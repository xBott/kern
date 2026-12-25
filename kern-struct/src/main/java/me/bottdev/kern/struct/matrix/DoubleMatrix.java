package me.bottdev.kern.struct.matrix;

/// Immutable matrix of `double` values. Safe to share between threads.
/// Use [MutableDoubleMatrix] to fill a matrix step by step.
public final class DoubleMatrix extends AbstractDoubleMatrix {

    public static final DoubleMatrix ROTATE_90 = of(2, 2,
            0, -1,
            1, 0);

    public static final DoubleMatrix ROTATE_180 = of(2, 2,
            -1, 0,
            0, -1);

    public static final DoubleMatrix ROTATE_270 = of(2, 2,
            0, 1,
            -1, 0);

    public static final DoubleMatrix ROTATE_360 = of(2, 2,
            1, 0,
            0, 1);

    DoubleMatrix(int rows, int columns, double[] data) {
        super(rows, columns, data);
    }

    /// Creates a matrix from its values.
    ///
    /// @param values values row by row
    /// @throws IllegalArgumentException if the number of values does not match the size
    public static DoubleMatrix of(int rows, int columns, double... values) {
        if (values.length != length(rows, columns)) throw new IllegalArgumentException(
                "%dx%d matrix can't have %d values".formatted(rows, columns, values.length)
        );
        return new DoubleMatrix(rows, columns, values.clone());
    }

    /// Returns a 2x2 matrix that rotates by the given angle.
    public static DoubleMatrix getRotationMatrix(double degrees) {
        double normalized = ((degrees % 360) + 360) % 360;

        if (normalized == 0.0)   return ROTATE_360;
        if (normalized == 90.0)  return ROTATE_90;
        if (normalized == 180.0) return ROTATE_180;
        if (normalized == 270.0) return ROTATE_270;

        double radians = Math.toRadians(degrees);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);

        return of(2, 2,
                cos, -sin,
                sin, cos);
    }

    @Override
    public DoubleMatrix toImmutable() {
        return this;
    }

}
