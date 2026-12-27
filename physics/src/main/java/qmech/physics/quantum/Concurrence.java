package qmech.physics.quantum;

import java.util.Arrays;
import qmech.physics.math.Complex;

/**
 * Wootters concurrence of a pair, from 0 (separable) to 1 (maximally entangled).
 * For ρ = XX† the four weights are the singular values of Xᵀ(Y ⊗ Y)X.
 */
public final class Concurrence {

    private static final int DIM = 4;
    private static final double ROUND_OFF = 1e-15;

    private Concurrence() {
    }

    public static double of(DensityMatrix pair) {
        Complex[][] columns = pair.pairFactors();
        double[][] matrix = spinFlipMatrix(columns);
        diagonalize(matrix);
        double[] eigenvalues = new double[matrix.length];
        for (int i = 0; i < matrix.length; i++) {
            eigenvalues[i] = matrix[i][i];
        }
        Arrays.sort(eigenvalues);
        return Math.clamp(eigenvalues[7] - eigenvalues[6] - eigenvalues[5] - eigenvalues[4], 0, 1);
    }

    // The real symmetric map z → M conjugate(z) gives ±σ directly. Squaring M first loses precision near zero.
    private static double[][] spinFlipMatrix(Complex[][] columns) {
        double[][] matrix = new double[2 * DIM][2 * DIM];
        for (int i = 0; i < columns.length; i++) {
            Complex[] a = columns[i];
            for (int j = i; j < columns.length; j++) {
                Complex[] b = columns[j];
                Complex m = a[1].multiply(b[2]).add(a[2].multiply(b[1]))
                        .subtract(a[0].multiply(b[3])).subtract(a[3].multiply(b[0]));
                matrix[i][j] = matrix[j][i] = m.re();
                matrix[i + DIM][j + DIM] = matrix[j + DIM][i + DIM] = -m.re();
                matrix[i][j + DIM] = matrix[j + DIM][i] = m.im();
                matrix[j][i + DIM] = matrix[i + DIM][j] = m.im();
            }
        }
        return matrix;
    }

    private static void diagonalize(double[][] matrix) {
        for (int sweep = 0; sweep < 32; sweep++) {
            boolean changed = false;
            for (int p = 0; p < matrix.length; p++) {
                for (int q = p + 1; q < matrix.length; q++) {
                    if (Math.abs(matrix[p][q]) > ROUND_OFF) {
                        rotate(matrix, p, q);
                        changed = true;
                    }
                }
            }
            if (!changed) {
                return;
            }
        }
        throw new ArithmeticException("Jacobi iteration did not converge");
    }

    private static void rotate(double[][] a, int p, int q) {
        double tau = (a[q][q] - a[p][p]) / (2 * a[p][q]);
        double t = Math.copySign(1 / (Math.abs(tau) + Math.hypot(1, tau)), tau);
        double c = 1 / Math.sqrt(1 + t * t);
        double s = t * c;
        a[p][p] -= t * a[p][q];
        a[q][q] += t * a[p][q];
        a[p][q] = a[q][p] = 0;
        for (int k = 0; k < a.length; k++) {
            if (k != p && k != q) {
                double x = a[k][p];
                double y = a[k][q];
                a[k][p] = a[p][k] = c * x - s * y;
                a[k][q] = a[q][k] = s * x + c * y;
            }
        }
    }
}
