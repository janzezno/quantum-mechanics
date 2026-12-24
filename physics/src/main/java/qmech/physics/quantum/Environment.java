package qmech.physics.quantum;

/**
 * What surrounds a qubit.
 *
 * @param temperature K
 * @param noise       in units of {@link QubitModel#dephasingPerNoise()}; the world's unit is one powered machine one
 *                    block away
 * @param radiation   Sv/h
 */
public record Environment(double temperature, double noise, double radiation) {

    public Environment {
        if (!(temperature >= 0) || temperature == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A temperature is finite and ≥ 0 K, got " + temperature + " K");
        }
        if (!(noise >= 0) || noise == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("Noise is finite and not negative, got " + noise);
        }
        if (!(radiation >= 0) || radiation == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A dose rate is finite and not negative, got " + radiation + " Sv/h");
        }
    }
}
