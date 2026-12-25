package me.bottdev.kern.struct.matrix;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class DoubleMatrixTest {

    private static final DoubleMatrix MATRIX = DoubleMatrix.of(2, 3,
            1, 2, 3,
            4, 5, 6);

    @Test
    void values_areStoredRowByRow() {
        assertThat(MATRIX.getRows()).isEqualTo(2);
        assertThat(MATRIX.getColumns()).isEqualTo(3);
        assertThat(MATRIX.get(0, 2)).isEqualTo(3);
        assertThat(MATRIX.getDouble(1, 0)).isEqualTo(4);
        assertThat(MATRIX.toArray()).containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(MATRIX).hasToString("1.0 2.0 3.0\n4.0 5.0 6.0");
    }

    @Test
    void positionOutsideMatrix_isRejected() {
        MutableDoubleMatrix mutable = MATRIX.toMutable();

        // (0, 3) would be a valid index of the flat array.
        assertThatThrownBy(() -> MATRIX.get(0, 3)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> MATRIX.get(1, -1)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> MATRIX.get(2, 0)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> mutable.setDouble(0, 3, 1)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> mutable.setRow(2, 1, 2, 3)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    void wrongSize_isRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> DoubleMatrix.of(2, 2, 1, 2, 3));
        assertThatIllegalArgumentException().isThrownBy(() -> new MutableDoubleMatrix(-1, 2));
        assertThatIllegalArgumentException().isThrownBy(() -> MATRIX.toMutable().setRow(0, 1, 2));
        assertThatIllegalArgumentException().isThrownBy(() -> MATRIX.add(DoubleMatrix.of(3, 2, 1, 2, 3, 4, 5, 6)));
        assertThatIllegalArgumentException().isThrownBy(() -> MATRIX.subtract(DoubleMatrix.ROTATE_90));
        assertThatIllegalArgumentException().isThrownBy(() -> MATRIX.multiply(MATRIX));
        assertThatThrownBy(() -> new MutableDoubleMatrix(1 << 16, 1 << 16)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    void immutableMatrix_neverChanges() {

        double[] source = {1, 2};
        DoubleMatrix matrix = DoubleMatrix.of(1, 2, source);
        source[0] = 9;
        matrix.toArray()[0] = 9;
        matrix.toMutable().setDouble(0, 0, 9);

        MutableDoubleMatrix mutable = matrix.toMutable();
        DoubleMatrix snapshot = mutable.toImmutable();
        mutable.fill(9);

        assertThat(matrix.toArray()).containsExactly(1, 2);
        assertThat(snapshot).isEqualTo(matrix);
        assertThat(matrix.toImmutable()).isSameAs(matrix);

    }

    @Test
    void mutableMatrix_changesValues() {

        MutableDoubleMatrix matrix = new MutableDoubleMatrix(2, 2);
        assertThat(matrix.toArray()).containsExactly(0, 0, 0, 0);

        double[] row = {1, 2};
        matrix.setRow(1, row);
        row[0] = 9;
        matrix.set(0, 0, 5.0);
        matrix.setDouble(0, 1, 6);

        assertThat(matrix.toArray()).containsExactly(5, 6, 1, 2);

    }

    @Test
    void equality_dependsOnSizeAndValues() {
        assertThat(MATRIX).isEqualTo(DoubleMatrix.of(2, 3, 1, 2, 3, 4, 5, 6)).hasSameHashCodeAs(MATRIX.toMutable());
        assertThat(MATRIX).isEqualTo(MATRIX.toMutable());
        assertThat(MATRIX.toMutable()).isEqualTo(MATRIX);
        assertThat(MATRIX).isNotEqualTo(DoubleMatrix.of(3, 2, 1, 2, 3, 4, 5, 6));
        assertThat(MATRIX).isNotEqualTo(DoubleMatrix.of(2, 3, 1, 2, 3, 4, 5, 7));
    }

    @Test
    void arithmetic_returnsNewMatrix() {
        assertThat(MATRIX.add(MATRIX.toMutable())).isEqualTo(DoubleMatrix.of(2, 3, 2, 4, 6, 8, 10, 12));
        assertThat(MATRIX.subtract(MATRIX)).isEqualTo(new MutableDoubleMatrix(2, 3));
        assertThat(MATRIX.multiply(DoubleMatrix.of(3, 2, 7, 8, 9, 10, 11, 12))).isEqualTo(DoubleMatrix.of(2, 2, 58, 64, 139, 154));
        assertThat(MATRIX.toArray()).containsExactly(1, 2, 3, 4, 5, 6);
    }

    @Test
    void rotations_combine() {
        assertThat(DoubleMatrix.ROTATE_90.multiply(DoubleMatrix.ROTATE_90)).isEqualTo(DoubleMatrix.ROTATE_180);
        assertThat(DoubleMatrix.ROTATE_90.multiply(DoubleMatrix.ROTATE_270)).isEqualTo(DoubleMatrix.ROTATE_360);
        assertThat(DoubleMatrix.getRotationMatrix(-90)).isEqualTo(DoubleMatrix.ROTATE_270);

        DoubleMatrix rotated = DoubleMatrix.getRotationMatrix(45).multiply(DoubleMatrix.getRotationMatrix(45));
        assertThat(rotated.toArray()).containsExactly(DoubleMatrix.ROTATE_90.toArray(), within(1e-12));
    }

}
