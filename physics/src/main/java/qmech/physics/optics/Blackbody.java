package qmech.physics.optics;

/**
 * Planck's law counted in photons, {@code n(E) ∝ E² / (e^(E/kT) − 1)}. With {@code x = E/kT}, the photons above
 * {@code x} come to
 * <pre>
 * Φ(x) = ∫ₓ^∞ t² / (eᵗ − 1) dt = Σₖ₌₁^∞ e^(−kx) · (x²/k + 2x/k² + 2/k³)
 * </pre>
 * of {@code Φ(0) = 2ζ(3)} in all, and a mean photon carries {@code kT · π⁴ / (30 ζ(3))}.
 *
 * @param temperature K
 */
public record Blackbody(double temperature) implements PhotonSpectrum {

    /** Boltzmann's constant k in eV/K: the exact SI value divided by the exact elementary charge. */
    public static final double BOLTZMANN_EV_PER_K = 1.380649e-23 / DeBroglie.ELEMENTARY_CHARGE;
    /** The sun, at its nominal effective temperature of 5772 K (IAU 2015 Resolution B3). */
    public static final Blackbody SUN = new Blackbody(5772);

    private static final double APERY = 1.2020569031595942;
    private static final double ALL_PHOTONS = 2 * APERY;
    private static final double MEAN_ENERGY_IN_KT = Math.pow(Math.PI, 4) / 15 / ALL_PHOTONS;
    private static final int MAX_TERMS = 1_000_000;

    public Blackbody {
        if (!(temperature > 0) || temperature == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A temperature is finite and above 0 K, got " + temperature + " K");
        }
    }

    @Override
    public double photonsAbove(double energyEv) {
        if (!(energyEv >= 0) || energyEv == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A photon energy is finite and not negative, got " + energyEv + " eV");
        }
        if (energyEv == 0) {
            return 1;
        }
        double x = energyEv / kT();
        double sum = 0;
        // Every term is smaller than the one before, so the sum is done once a term no longer changes it.
        for (int k = 1; k <= MAX_TERMS; k++) {
            double term = Math.exp(-k * x) * (x * x / k + 2 * x / ((double) k * k) + 2 / ((double) k * k * k));
            sum += term;
            if (term <= sum * 1e-17) {
                break;
            }
        }
        return sum / ALL_PHOTONS;
    }

    @Override
    public double meanPhotonEnergyEv() {
        return MEAN_ENERGY_IN_KT * kT();
    }

    private double kT() {
        return BOLTZMANN_EV_PER_K * temperature;
    }
}
