package qmech.physics.quantum;

import java.util.random.RandomGenerator;

/**
 * Two settings per side of a CHSH test. Alice measures qubit 0, Bob qubit 1. Each angle θ in radians from Z
 * toward X selects the observable Z cos θ + X sin θ.
 */
public final class Chsh {

    /** The largest S that outcomes fixed in advance can reach. */
    public static final double CLASSICAL_LIMIT = 2;
    public static final int SETTINGS = 4;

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
        return new Batch(pairsPerSetting, new int[SETTINGS], new int[SETTINGS]);
    }

    /** Carries on a batch from the outcomes counted so far at each setting. */
    public Batch batch(int pairsPerSetting, int[] equal, int[] different) {
        return new Batch(pairsPerSetting, equal, different);
    }

    /** Turns the axis that {@code qubit} is measured along at a batch's {@code setting} onto Z. */
    public Gate toZ(int qubit, int setting) {
        return (qubit == 0 ? alice[setting / 2] : bob[setting % 2]).toZ;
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

        /** Of S, for a sample of {@code pairsPerSetting} pairs behind each correlation. */
        public double standardError(int pairsPerSetting) {
            return Math.sqrt((4 - e00 * e00 - e01 * e01 - e10 * e10 - e11 * e11) / pairsPerSetting);
        }
    }

    /** An equal number of fresh pairs for each of the four setting combinations, in random order without replacement. */
    public final class Batch {

        private final int pairsPerSetting;
        private final int[] equal;
        private final int[] different;
        private int measured;

        private Batch(int pairsPerSetting, int[] equal, int[] different) {
            if (pairsPerSetting <= 0) {
                throw new IllegalArgumentException("Need at least one pair per setting, got " + pairsPerSetting);
            }
            if (equal.length != SETTINGS || different.length != SETTINGS) {
                throw new IllegalArgumentException("A CHSH batch counts " + SETTINGS + " settings");
            }
            for (int i = 0; i < SETTINGS; i++) {
                if (equal[i] < 0 || different[i] < 0 || (long) equal[i] + different[i] > pairsPerSetting) {
                    throw new IllegalArgumentException("Impossible counts at setting " + i + ": " + equal[i] + " and " + different[i]);
                }
                measured += equal[i] + different[i];
            }
            this.pairsPerSetting = pairsPerSetting;
            this.equal = equal.clone();
            this.different = different.clone();
        }

        /** Consumes one trial and leaves both qubits collapsed in their measured bases. */
        public void measure(DensityMatrix pair, RandomGenerator random) {
            requirePair(pair);
            int setting = drawSetting(random);
            int a = alice[setting / 2].measure(pair, 0, random);
            int b = bob[setting % 2].measure(pair, 1, random);
            record(setting, a == b);
        }

        /** The next pair's setting, 2i + j for aᵢ and bⱼ. {@link #record} then counts its outcomes. */
        public int drawSetting(RandomGenerator random) {
            if (isComplete()) {
                throw new IllegalStateException("The CHSH batch is complete");
            }
            long draw = random.nextLong(pairs() - measured);
            int setting = 0;
            while (draw >= remaining(setting)) {
                draw -= remaining(setting);
                setting++;
            }
            return setting;
        }

        public void record(int setting, boolean equalOutcomes) {
            if (remaining(setting) == 0) {
                throw new IllegalStateException("Setting " + setting + " already has its " + pairsPerSetting + " pairs");
            }
            (equalOutcomes ? equal : different)[setting]++;
            measured++;
        }

        private int remaining(int setting) {
            return pairsPerSetting - equal[setting] - different[setting];
        }

        public long pairs() {
            return (long) SETTINGS * pairsPerSetting;
        }

        public int measured() {
            return measured;
        }

        public boolean isComplete() {
            return measured == pairs();
        }

        public int[] equalCounts() {
            return equal.clone();
        }

        public int[] differentCounts() {
            return different.clone();
        }

        /** Available only after all four samples are complete. */
        public Correlations result() {
            if (!isComplete()) {
                throw new IllegalStateException("The CHSH batch still needs " + (pairs() - measured) + " pairs");
            }
            return new Correlations(correlation(0), correlation(1), correlation(2), correlation(3));
        }

        private double correlation(int setting) {
            return (double) (equal[setting] - different[setting]) / pairsPerSetting;
        }
    }
}
