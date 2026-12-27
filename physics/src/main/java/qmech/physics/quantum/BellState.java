package qmech.physics.quantum;

import qmech.physics.math.Complex;

/**
 * The four maximally entangled two-qubit states. {@code H} on qubit 0 then {@code CNOT(0, 1)} turns basis state
 * {@link #basisIndex()} into the Bell state, up to a global phase; the reverse circuit followed by a Z measurement of both
 * qubits is a Bell measurement.
 */
public enum BellState {
    /** {@code (|00⟩ + |11⟩)/√2} */
    PHI_PLUS(0, Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.ONE),
    /** {@code (|00⟩ − |11⟩)/√2} */
    PHI_MINUS(1, Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.real(-1)),
    /** {@code (|01⟩ + |10⟩)/√2} */
    PSI_PLUS(2, Complex.ZERO, Complex.ONE, Complex.ONE, Complex.ZERO),
    /** {@code (|01⟩ − |10⟩)/√2}, the singlet */
    PSI_MINUS(3, Complex.ZERO, Complex.ONE, Complex.real(-1), Complex.ZERO);

    private static final BellState[] BY_BASIS_INDEX = values();

    private final int basisIndex;
    private final Complex[] amplitudes;

    BellState(int basisIndex, Complex... amplitudes) {
        this.basisIndex = basisIndex;
        this.amplitudes = amplitudes;
    }

    public static BellState fromBasisIndex(int index) {
        if (index < 0 || index >= BY_BASIS_INDEX.length) {
            throw new IndexOutOfBoundsException("A two-qubit basis index lies in 0–3, got " + index);
        }
        return BY_BASIS_INDEX[index];
    }

    public int basisIndex() {
        return basisIndex;
    }

    /** A new two-qubit register in this state. */
    public StateVector vector() {
        return StateVector.of(amplitudes);
    }

    /** Werner state (up to local gates) with visibility v in [0, 1], v|Bell⟩⟨Bell| + (1 − v)I/4. */
    public DensityMatrix werner(double visibility) {
        return DensityMatrix.mixture(visibility, DensityMatrix.of(vector()), DensityMatrix.product(BlochVector.MIXED, BlochVector.MIXED));
    }
}
