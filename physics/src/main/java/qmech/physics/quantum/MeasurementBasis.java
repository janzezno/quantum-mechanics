package qmech.physics.quantum;

/** Pauli measurement bases: outcome 0 is the +1 eigenstate, outcome 1 the −1 eigenstate. */
public enum MeasurementBasis {
    Z(Gates.I),
    X(Gates.H),
    /** {@code H·S†} maps {@code |+i⟩ → |0⟩} and {@code |−i⟩ → |1⟩}. */
    Y(new Gate("H·S†", Gates.H.matrix().multiply(Gates.S.adjoint().matrix())));

    private final Gate toZ;
    private final Gate fromZ;

    MeasurementBasis(Gate toZ) {
        this.toZ = toZ;
        this.fromZ = toZ.adjoint();
    }

    public BlochVector eigenstate(int outcome) {
        double sign = switch (outcome) {
            case 0 -> 1;
            case 1 -> -1;
            default -> throw new IllegalArgumentException("A qubit measurement has outcome 0 or 1, not " + outcome);
        };
        return switch (this) {
            case Z -> new BlochVector(0, 0, sign);
            case X -> new BlochVector(sign, 0, 0);
            case Y -> new BlochVector(0, sign, 0);
        };
    }

    Gate toZ() {
        return toZ;
    }

    Gate fromZ() {
        return fromZ;
    }
}
