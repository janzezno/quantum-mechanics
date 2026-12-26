package qmech.physics.math;

import java.util.Arrays;

/** A small, immutable, dense complex matrix for gates and single-qubit density matrices, row-major in two arrays. */
public final class ComplexMatrix {

    private final int rows;
    private final int cols;
    private final double[] re;
    private final double[] im;

    private ComplexMatrix(int rows, int cols, double[] re, double[] im) {
        this.rows = rows;
        this.cols = cols;
        this.re = re;
        this.im = im;
    }

    /** @param entries row-major */
    public static ComplexMatrix of(int rows, int cols, Complex... entries) {
        if (rows < 1 || cols < 1) {
            throw new IllegalArgumentException("A matrix needs at least one row and one column, got " + rows + "×" + cols);
        }
        if (entries.length != rows * cols) {
            throw new IllegalArgumentException("A " + rows + "×" + cols + " matrix needs " + rows * cols + " entries, got " + entries.length);
        }
        double[] re = new double[entries.length];
        double[] im = new double[entries.length];
        for (int i = 0; i < entries.length; i++) {
            re[i] = entries[i].re();
            im[i] = entries[i].im();
        }
        return new ComplexMatrix(rows, cols, re, im);
    }

    public static ComplexMatrix identity(int size) {
        if (size < 1) {
            throw new IllegalArgumentException("Size must be at least 1, got " + size);
        }
        double[] re = new double[size * size];
        for (int i = 0; i < size; i++) {
            re[i * size + i] = 1;
        }
        return new ComplexMatrix(size, size, re, new double[size * size]);
    }

    public int rows() {
        return rows;
    }

    public int cols() {
        return cols;
    }

    public boolean isSquare() {
        return rows == cols;
    }

    public Complex get(int row, int col) {
        int index = index(row, col);
        return new Complex(re[index], im[index]);
    }

    public double re(int row, int col) {
        return re[index(row, col)];
    }

    public double im(int row, int col) {
        return im[index(row, col)];
    }

    public ComplexMatrix multiply(ComplexMatrix other) {
        if (cols != other.rows) {
            throw new IllegalArgumentException("Cannot multiply " + shape() + " by " + other.shape());
        }
        double[] outRe = new double[rows * other.cols];
        double[] outIm = new double[rows * other.cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < other.cols; c++) {
                double sumRe = 0;
                double sumIm = 0;
                for (int k = 0; k < cols; k++) {
                    double aRe = re[r * cols + k];
                    double aIm = im[r * cols + k];
                    double bRe = other.re[k * other.cols + c];
                    double bIm = other.im[k * other.cols + c];
                    sumRe += aRe * bRe - aIm * bIm;
                    sumIm += aRe * bIm + aIm * bRe;
                }
                outRe[r * other.cols + c] = sumRe;
                outIm[r * other.cols + c] = sumIm;
            }
        }
        return new ComplexMatrix(rows, other.cols, outRe, outIm);
    }

    public ComplexMatrix scale(Complex factor) {
        double[] outRe = new double[re.length];
        double[] outIm = new double[im.length];
        for (int i = 0; i < re.length; i++) {
            outRe[i] = re[i] * factor.re() - im[i] * factor.im();
            outIm[i] = re[i] * factor.im() + im[i] * factor.re();
        }
        return new ComplexMatrix(rows, cols, outRe, outIm);
    }

    /** {@code M†}. */
    public ComplexMatrix adjoint() {
        double[] outRe = new double[re.length];
        double[] outIm = new double[im.length];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                outRe[c * rows + r] = re[r * cols + c];
                outIm[c * rows + r] = -im[r * cols + c];
            }
        }
        return new ComplexMatrix(cols, rows, outRe, outIm);
    }

    /** {@code M*}, entry by entry. */
    public ComplexMatrix conjugate() {
        double[] outIm = new double[im.length];
        for (int i = 0; i < im.length; i++) {
            outIm[i] = -im[i];
        }
        return new ComplexMatrix(rows, cols, re.clone(), outIm);
    }

    public Complex trace() {
        requireSquare();
        double sumRe = 0;
        double sumIm = 0;
        for (int i = 0; i < rows; i++) {
            sumRe += re[i * cols + i];
            sumIm += im[i * cols + i];
        }
        return new Complex(sumRe, sumIm);
    }

    public boolean isUnitary(double tolerance) {
        return isSquare() && adjoint().multiply(this).approxEquals(identity(rows), tolerance);
    }

    public boolean isHermitian(double tolerance) {
        return isSquare() && approxEquals(adjoint(), tolerance);
    }

    public boolean approxEquals(ComplexMatrix other, double tolerance) {
        if (rows != other.rows || cols != other.cols) {
            return false;
        }
        for (int i = 0; i < re.length; i++) {
            if (Math.abs(re[i] - other.re[i]) > tolerance || Math.abs(im[i] - other.im[i]) > tolerance) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ComplexMatrix other && rows == other.rows && cols == other.cols
                && Arrays.equals(re, other.re) && Arrays.equals(im, other.im);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * (31 * rows + cols) + Arrays.hashCode(re)) + Arrays.hashCode(im);
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder("[");
        for (int r = 0; r < rows; r++) {
            builder.append(r == 0 ? "[" : ", [");
            for (int c = 0; c < cols; c++) {
                if (c > 0) {
                    builder.append(", ");
                }
                builder.append(get(r, c));
            }
            builder.append(']');
        }
        return builder.append(']').toString();
    }

    private int index(int row, int col) {
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            throw new IndexOutOfBoundsException("Entry (" + row + ", " + col + ") is outside a " + shape() + " matrix");
        }
        return row * cols + col;
    }

    private void requireSquare() {
        if (!isSquare()) {
            throw new IllegalArgumentException("Expected a square matrix, got " + shape());
        }
    }

    private String shape() {
        return rows + "×" + cols;
    }
}
