package qmech.physics.quantum;

/**
 * The undriven Bloch equations in the qubit's rotating frame:
 * <pre>
 * x(t) = x·e^(−t/T₂)        y(t) = y·e^(−t/T₂)
 * z(t) = z_eq + (z − z_eq)·e^(−t/T₁)
 * </pre>
 * {@code T₂ ≤ 2T₁}, or the channel would not be completely positive. Decay composes over time, so a stored qubit is
 * decayed once, when it is next read.
 *
 * @param t1 seconds; {@link Double#POSITIVE_INFINITY} for none
 * @param t2 seconds; {@link Double#POSITIVE_INFINITY} for none
 */
public record Decoherence(double t1, double t2, double equilibriumZ) {

    public static final Decoherence NONE = new Decoherence(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, 0);

    private static final double PLANCK_CONSTANT = 6.62607015e-34;
    private static final double BOLTZMANN_CONSTANT = 1.380649e-23;

    public Decoherence {
        if (!(t1 > 0) || !(t2 > 0)) {
            throw new IllegalArgumentException("Coherence times are positive, got T₁ = " + t1 + " s and T₂ = " + t2 + " s");
        }
        if (t2 > 2 * t1) {
            throw new IllegalArgumentException("A physical qubit has T₂ ≤ 2T₁, got T₁ = " + t1 + " s and T₂ = " + t2 + " s");
        }
        if (!(Math.abs(equilibriumZ) <= 1)) {
            throw new IllegalArgumentException("The equilibrium z lies in [−1, 1], got " + equilibriumZ);
        }
    }

    public BlochVector evolve(BlochVector state, double seconds) {
        double coherence = coherence(seconds);
        double population = population(seconds);
        // Written as a weighted mean so that an infinite T₁ (population = 1) returns z unchanged, bit for bit.
        double z = state.z() * population + equilibriumZ * (1 - population);
        return new BlochVector(state.x() * coherence, state.y() * coherence, z);
    }

    /** {@code e^(−t/T₂)}, the share of x and y left after {@code seconds}. */
    double coherence(double seconds) {
        return Math.exp(-requireElapsed(seconds) / t2);
    }

    /** {@code e^(−t/T₁)}, the share of {@code z − z_eq} left after {@code seconds}. */
    double population(double seconds) {
        return Math.exp(-requireElapsed(seconds) / t1);
    }

    private static double requireElapsed(double seconds) {
        if (!(seconds >= 0) || seconds == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("Elapsed time is finite and not negative, got " + seconds + " s");
        }
        return seconds;
    }

    /** {@code z_eq = tanh(hf / 2kT)}, from the Boltzmann ratio of the populations; Hz and K. */
    public static double thermalPolarization(double frequency, double temperature) {
        if (!(frequency > 0) || !(temperature >= 0)) {
            throw new IllegalArgumentException("Expected a positive frequency and a temperature ≥ 0 K, got " + frequency + " Hz and " + temperature + " K");
        }
        // hf / 0 is +∞ and tanh(+∞) is 1: the ground state.
        return Math.tanh(PLANCK_CONSTANT * frequency / (2 * BOLTZMANN_CONSTANT * temperature));
    }
}
