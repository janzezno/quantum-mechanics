package qmech.physics.thermal;

/**
 * Thermal photons in one mode of a resonator: the Bose–Einstein occupation n̄ = 1 / (e^(hf/k_BT) − 1).
 */
public final class ThermalPhotons {

    private static final double PLANCK_CONSTANT = 6.62607015e-34;
    private static final double BOLTZMANN_CONSTANT = 1.380649e-23;

    private ThermalPhotons() {
    }

    /** For a mode of {@code frequency} Hz at {@code temperature} K; 0 at 0 K. */
    public static double occupation(double frequency, double temperature) {
        if (!(frequency > 0) || frequency == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A frequency is finite and positive, got " + frequency + " Hz");
        }
        if (!(temperature >= 0) || temperature == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A temperature is finite and ≥ 0 K, got " + temperature + " K");
        }
        // hf / 0 is +∞ and 1 / expm1(+∞) is 0; expm1 keeps the hot limit accurate.
        return 1 / Math.expm1(PLANCK_CONSTANT * frequency / (BOLTZMANN_CONSTANT * temperature));
    }
}
