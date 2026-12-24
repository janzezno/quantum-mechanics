package qmech.physics.optics;

/**
 * {@code λ = h/p} with {@code (pc)² = E_k² + 2·E_k·mc²}, so {@code λ = hc / √(E_k² + 2·E_k·mc²)}. Energies in eV,
 * lengths in metres.
 */
public final class DeBroglie {

    public static final double PLANCK_CONSTANT = 6.62607015e-34;
    public static final double SPEED_OF_LIGHT = 299_792_458;
    /** Exact; also joules per electronvolt. */
    public static final double ELEMENTARY_CHARGE = 1.602176634e-19;
    /** CODATA 2022. */
    public static final double ELECTRON_REST_ENERGY_EV = 510_998.95069;
    public static final double HC_EV_METRES = PLANCK_CONSTANT * SPEED_OF_LIGHT / ELEMENTARY_CHARGE;

    private DeBroglie() {
    }

    /** @param restEnergyEv zero for a photon */
    public static double wavelength(double restEnergyEv, double kineticEnergyEv) {
        if (!(restEnergyEv >= 0) || Double.isInfinite(restEnergyEv)) {
            throw new IllegalArgumentException("A rest energy is finite and not negative, got " + restEnergyEv + " eV");
        }
        requirePositive(kineticEnergyEv, "A kinetic energy");
        return HC_EV_METRES / Math.sqrt(kineticEnergyEv * (kineticEnergyEv + 2 * restEnergyEv));
    }

    public static double electronWavelength(double kineticEnergyEv) {
        return wavelength(ELECTRON_REST_ENERGY_EV, kineticEnergyEv);
    }

    public static double photonEnergyEv(double wavelength) {
        requirePositive(wavelength, "A wavelength");
        return HC_EV_METRES / wavelength;
    }

    public static double photonWavelength(double energyEv) {
        requirePositive(energyEv, "A photon energy");
        return HC_EV_METRES / energyEv;
    }

    private static void requirePositive(double value, String what) {
        if (!(value > 0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(what + " is finite and positive, got " + value);
        }
    }
}
