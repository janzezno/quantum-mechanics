package qmech.physics.thermal;

import qmech.physics.quantum.BellState;
import qmech.physics.quantum.DensityMatrix;

/**
 * Entangling two qubits through a coupler with two thermal modes. The operation works only while both modes hold no
 * photon, each with probability 1 / (1 + n̄); a stray photon scrambles the pair. The result is a Werner state of
 * visibility v = 1 / (1 + n̄)², whose CHSH value 2√2·v beats 2 only below about 130 mK at 5 GHz.
 */
public final class ThermalCoupler {

    public static final int MODES = 2;

    private ThermalCoupler() {
    }

    /** For {@code occupation} thermal photons per mode; 0 for an infinite occupation. */
    public static double visibility(double occupation) {
        if (!(occupation >= 0)) {
            throw new IllegalArgumentException("An occupation is ≥ 0, got " + occupation);
        }
        return Math.pow(1 / (1 + occupation), MODES);
    }

    public static double visibility(double frequency, double temperature) {
        return visibility(ThermalPhotons.occupation(frequency, temperature));
    }

    /** The pair made at {@code temperature} K by an operation that would make {@code state} with an empty coupler. */
    public static DensityMatrix pair(BellState state, double frequency, double temperature) {
        return state.werner(visibility(frequency, temperature));
    }

    /** In K: the temperature at which 2√2·v = 2. */
    public static double bellLimitTemperature(double frequency) {
        if (!(frequency > 0) || frequency == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A frequency is finite and positive, got " + frequency + " Hz");
        }
        double occupation = Math.pow(2, 0.5 / MODES) - 1;
        return ThermalPhotons.PLANCK_CONSTANT * frequency / (ThermalPhotons.BOLTZMANN_CONSTANT * Math.log1p(1 / occupation));
    }
}
