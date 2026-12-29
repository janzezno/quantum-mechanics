package qmech.physics.quantum;

import java.util.random.RandomGenerator;

/**
 * Teleports a qubit's state onto the far half of a shared {@link BellState#PHI_PLUS} pair. {@link #measure} spends the
 * source and the near half and yields two classical bits. Until the far side has them and applies {@link #correction},
 * its half looks the same whatever was sent.
 */
public final class Teleportation {

    private Teleportation() {
    }

    /**
     * Bell measurement of {@code source} and {@code near}, in place. It leaves both in Z eigenstates: the source in bit 0
     * of the result's {@link BellState#basisIndex()}, the near half in bit 1.
     */
    public static BellState measure(DensityMatrix register, int source, int near, RandomGenerator random) {
        register.cnot(source, near).apply(Gates.H, source);
        int sourceBit = register.measure(source, MeasurementBasis.Z, random);
        int nearBit = register.measure(near, MeasurementBasis.Z, random);
        return BellState.fromBasisIndex(sourceBit | (nearBit << 1));
    }

    /** The gate that turns the far half into the source's state, up to a global phase. */
    public static Gate correction(BellState measured) {
        return switch (measured) {
            case PHI_PLUS -> Gates.I;
            case PHI_MINUS -> Gates.Z;
            case PSI_PLUS -> Gates.X;
            case PSI_MINUS -> Gates.Y;
        };
    }
}
