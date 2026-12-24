package qmech.physics.quantum;

import qmech.physics.math.Complex;
import qmech.physics.math.ComplexMatrix;

/** The full 2ⁿ×2ⁿ operator built entry by entry, as a reference for the stride kernels. Small registers only. */
final class DenseReference {

    private DenseReference() {
    }

    static StateVector applyControlled(StateVector state, Gate gate, int[] controls, int target) {
        int dimension = state.dimension();
        int targetBit = 1 << target;
        int controlMask = 0;
        for (int control : controls) {
            controlMask |= 1 << control;
        }
        Complex[] operator = new Complex[dimension * dimension];
        for (int i = 0; i < dimension; i++) {
            for (int j = 0; j < dimension; j++) {
                boolean controlsSet = (j & controlMask) == controlMask;
                Complex entry;
                if (controlsSet && (i & ~targetBit) == (j & ~targetBit)) {
                    entry = gate.matrix().get((i & targetBit) == 0 ? 0 : 1, (j & targetBit) == 0 ? 0 : 1);
                } else {
                    entry = i == j ? Complex.ONE : Complex.ZERO;
                }
                operator[i * dimension + j] = entry;
            }
        }
        Complex[] column = new Complex[dimension];
        for (int i = 0; i < dimension; i++) {
            column[i] = state.amplitude(i);
        }
        ComplexMatrix result = ComplexMatrix.of(dimension, dimension, operator).multiply(ComplexMatrix.of(dimension, 1, column));
        Complex[] amplitudes = new Complex[dimension];
        for (int i = 0; i < dimension; i++) {
            amplitudes[i] = result.get(i, 0);
        }
        return StateVector.of(amplitudes);
    }
}
