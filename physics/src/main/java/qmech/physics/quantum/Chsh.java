package qmech.physics.quantum;

import java.util.random.RandomGenerator;

/**
 * Two settings per side of a CHSH test. Alice measures qubit 0, Bob qubit 1. Each angle θ in radians from Z
 * toward X selects the observable Z cos θ + X sin θ.
 */
public final class Chsh {

    private final Axis[] alice;
    private final Axis[] bob;

    public Chsh(double a0, double a1, double b0, double b1) {
        alice = new Axis[]{new Axis(a0), new Axis(a1)};
        bob = new Axis[]{new Axis(b0), new Axis(b1)};
    }

    /** Exact expectations for independent preparations of the same pair. Leaves the input unchanged. */
    public Correlations expected(DensityMatrix pair) {
        requirePair(pair);
        return new Correlations(correlation(pair, 0, 0), correlation(pair, 0, 1), correlation(pair, 1, 0), correlation(pair, 1, 1));
    }

    private double correlation(DensityMatrix pair, int a, int b) {
        DensityMatrix rotated = pair.copy().apply(alice[a].toZ, 0).apply(bob[b].toZ, 1);
        return rotated.probability(0) + rotated.probability(3) - rotated.probability(1) - rotated.probability(2);
    }

    public Batch batch(int pairsPerSetting) {
        return new Batch(pairsPerSetting);
    }

    private static void requirePair(DensityMatrix pair) {
        if (pair.qubitCount() != 2) {
            throw new IllegalArgumentException("CHSH needs two qubits, got " + pair.qubitCount());
        }
    }

    private static final class Axis {

        private final Gate toZ;
        private final Gate fromZ;

        private Axis(double angle) {
            if (!Double.isFinite(angle)) {
                throw new IllegalArgumentException("A measurement angle must be finite, got " + angle);
            }
            toZ = Gates.ry(-angle);
            fromZ = toZ.adjoint();
        }

        int measure(DensityMatrix pair, int qubit, RandomGenerator random) {
            pair.apply(toZ, qubit);
            int outcome = pair.measure(qubit, MeasurementBasis.Z, random);
            pair.apply(fromZ, qubit);
            return outcome;
        }
    }

    /** Eᵢⱼ = P(equal) − P(different) at settings aᵢ and bⱼ. */
    public record Correlations(double e00, double e01, double e10, double e11) {

        public double s() {
            return Math.abs(e00 + e01 + e10 - e11);
        }
    }

    /** An equal number of fresh pairs for each of the four setting combinations, in random order without replacement. */
    public final class Batch {

        private final int pairsPerSetting;
        private final int[] remaining;
        private final int[] sums = new int[4];
        private long pairsLeft;

        private Batch(int pairsPerSetting) {
            if (pairsPerSetting <= 0) {
                throw new IllegalArgumentException("Need at least one pair per setting, got " + pairsPerSetting);
            }
            this.pairsPerSetting = pairsPerSetting;
            remaining = new int[]{pairsPerSetting, pairsPerSetting, pairsPerSetting, pairsPerSetting};
            pairsLeft = 4L * pairsPerSetting;
        }

        /** Consumes one trial and leaves both qubits collapsed in their measured bases. */
        public void measure(DensityMatrix pair, RandomGenerator random) {
            if (pairsLeft == 0) {
                throw new IllegalStateException("The CHSH batch is complete");
            }
            requirePair(pair);
            long draw = random.nextLong(pairsLeft);
            int setting = 0;
            while (draw >= remaining[setting]) {
                draw -= remaining[setting];
                setting++;
            }
            int a = alice[setting / 2].measure(pair, 0, random);
            int b = bob[setting % 2].measure(pair, 1, random);
            sums[setting] += a == b ? 1 : -1;
            remaining[setting]--;
            pairsLeft--;
        }

        /** Available only after all four samples are complete. */
        public Correlations result() {
            if (pairsLeft != 0) {
                throw new IllegalStateException("The CHSH batch still needs " + pairsLeft + " pairs");
            }
            double n = pairsPerSetting;
            return new Correlations(sums[0] / n, sums[1] / n, sums[2] / n, sums[3] / n);
        }
    }
}
