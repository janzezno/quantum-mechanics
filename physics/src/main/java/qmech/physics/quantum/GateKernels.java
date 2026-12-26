package qmech.physics.quantum;

import java.util.Arrays;
import qmech.physics.math.ComplexMatrix;

/**
 * In-place stride kernels: {@code re[i] + i·im[i]} is the amplitude of {@code |i⟩}, and qubit {@code k} is bit
 * {@code k} of {@code i}. A gate on qubit {@code k} mixes only index pairs that differ in bit {@code k}, so a pass costs
 * {@code O(2ⁿ)} and allocates nothing.
 */
final class GateKernels {

    private GateKernels() {
    }

    /** The bits of {@code controls}, checked against a register of {@code qubitCount} qubits and the target. */
    static int controlMask(int qubitCount, int[] controls, int target) {
        requireQubit(qubitCount, target);
        int controlMask = 0;
        for (int control : controls) {
            requireQubit(qubitCount, control);
            int bit = 1 << control;
            if (control == target || (controlMask & bit) != 0) {
                throw new IllegalArgumentException("Control and target qubits must all differ, got controls "
                        + Arrays.toString(controls) + " and target " + target);
            }
            controlMask |= bit;
        }
        return controlMask;
    }

    static void requireQubit(int qubitCount, int qubit) {
        if (qubit < 0 || qubit >= qubitCount) {
            throw new IndexOutOfBoundsException("Qubit " + qubit + " is outside a " + qubitCount + "-qubit register");
        }
    }

    static void requireTwoQubits(int qubitCount, int a, int b) {
        requireQubit(qubitCount, a);
        requireQubit(qubitCount, b);
        if (a == b) {
            throw new IllegalArgumentException("SWAP needs two different qubits, got " + a + " twice");
        }
    }

    /** Applies {@code u} to {@code target} wherever every bit of {@code controlMask} is set; the mask excludes the target. */
    static void applySingle(double[] re, double[] im, int target, int controlMask, ComplexMatrix u) {
        double u00r = u.re(0, 0);
        double u00i = u.im(0, 0);
        double u01r = u.re(0, 1);
        double u01i = u.im(0, 1);
        double u10r = u.re(1, 0);
        double u10i = u.im(1, 0);
        double u11r = u.re(1, 1);
        double u11i = u.im(1, 1);
        int stride = 1 << target;
        int dimension = re.length;
        // Each block of 2·stride indices holds stride pairs (i0, i0 + stride) that differ only in the target bit.
        for (int block = 0; block < dimension; block += stride << 1) {
            int blockEnd = block + stride;
            for (int i0 = block; i0 < blockEnd; i0++) {
                if ((i0 & controlMask) != controlMask) {
                    continue;
                }
                int i1 = i0 + stride;
                double ar = re[i0];
                double ai = im[i0];
                double br = re[i1];
                double bi = im[i1];
                re[i0] = u00r * ar - u00i * ai + u01r * br - u01i * bi;
                im[i0] = u00r * ai + u00i * ar + u01r * bi + u01i * br;
                re[i1] = u10r * ar - u10i * ai + u11r * br - u11i * bi;
                im[i1] = u10r * ai + u10i * ar + u11r * bi + u11i * br;
            }
        }
    }

    static void swap(double[] re, double[] im, int a, int b) {
        int bitA = 1 << a;
        int bitB = 1 << b;
        for (int i = 0; i < re.length; i++) {
            // Visit each pair once, from the index with bit a set and bit b clear.
            if ((i & bitA) != 0 && (i & bitB) == 0) {
                int j = i ^ bitA ^ bitB;
                double tr = re[i];
                double ti = im[i];
                re[i] = re[j];
                im[i] = im[j];
                re[j] = tr;
                im[j] = ti;
            }
        }
    }
}
