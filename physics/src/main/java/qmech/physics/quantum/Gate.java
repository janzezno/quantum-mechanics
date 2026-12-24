package qmech.physics.quantum;

import qmech.physics.math.ComplexMatrix;

/** A named 2×2 unitary in the {@code {|0⟩, |1⟩}} basis; the constructor rejects any matrix that isn't unitary. */
public record Gate(String name, ComplexMatrix matrix) {

    public static final double UNITARITY_TOLERANCE = 1e-10;

    public Gate {
        if (matrix.rows() != 2 || matrix.cols() != 2) {
            throw new IllegalArgumentException("Gate " + name + " needs a 2×2 matrix, got " + matrix.rows() + "×" + matrix.cols());
        }
        if (!matrix.isUnitary(UNITARITY_TOLERANCE)) {
            throw new IllegalArgumentException("Gate " + name + " is not unitary: " + matrix);
        }
    }

    public Gate adjoint() {
        return new Gate(name + "†", matrix.adjoint());
    }

    @Override
    public String toString() {
        return name;
    }
}
