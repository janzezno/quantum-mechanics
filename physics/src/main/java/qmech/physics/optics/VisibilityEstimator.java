package qmech.physics.optics;

/**
 * Maximum-likelihood fringe visibility ({@link BinnedPattern}): maximizes
 * <pre>
 * ℓ(V) = Σᵢ nᵢ·ln(Aᵢ + V·Bᵢ) − N·ln(ΣA + V·ΣB)
 * </pre>
 * over {@code 0 ≤ V ≤ 1}. Unlike {@code (I_max − I_min) / (I_max + I_min)}, noise doesn't bias it upward. The standard
 * error is {@code 1/√J} with {@code J = −ℓ''(V̂)}.
 */
public final class VisibilityEstimator {

    private static final int GRID_STEPS = 20;
    private static final int GOLDEN_ITERATIONS = 50;
    private static final double INVERSE_GOLDEN_RATIO = (Math.sqrt(5) - 1) / 2;

    private VisibilityEstimator() {
    }

    public static VisibilityEstimate estimate(BinnedPattern pattern, int[] counts) {
        if (counts.length != pattern.bins()) {
            throw new IllegalArgumentException(counts.length + " counts for a pattern of " + pattern.bins() + " bins");
        }
        Likelihood likelihood = new Likelihood(pattern, counts);
        if (likelihood.hits == 0 || !pattern.hasInterference()) {
            return VisibilityEstimate.unavailable(likelihood.hits);
        }

        // ℓ need not be concave, so a coarse grid finds the right neighbourhood before golden-section search refines it.
        int best = 0;
        double bestValue = Double.NEGATIVE_INFINITY;
        for (int step = 0; step <= GRID_STEPS; step++) {
            double value = likelihood.value((double) step / GRID_STEPS);
            if (value > bestValue) {
                bestValue = value;
                best = step;
            }
        }
        double low = Math.max(0, (double) (best - 1) / GRID_STEPS);
        double high = Math.min(1, (double) (best + 1) / GRID_STEPS);
        double visibility = goldenSectionMaximum(likelihood, low, high);
        if (likelihood.value(visibility) < bestValue) {
            visibility = (double) best / GRID_STEPS;
        }

        double information = likelihood.information(visibility);
        double standardError = information > 0 ? 1 / Math.sqrt(information) : Double.POSITIVE_INFINITY;
        return new VisibilityEstimate(visibility, standardError, likelihood.hits);
    }

    private static double goldenSectionMaximum(Likelihood likelihood, double low, double high) {
        double left = high - INVERSE_GOLDEN_RATIO * (high - low);
        double right = low + INVERSE_GOLDEN_RATIO * (high - low);
        double leftValue = likelihood.value(left);
        double rightValue = likelihood.value(right);
        for (int i = 0; i < GOLDEN_ITERATIONS; i++) {
            if (leftValue < rightValue) {
                low = left;
                left = right;
                leftValue = rightValue;
                right = low + INVERSE_GOLDEN_RATIO * (high - low);
                rightValue = likelihood.value(right);
            } else {
                high = right;
                right = left;
                rightValue = leftValue;
                left = high - INVERSE_GOLDEN_RATIO * (high - low);
                leftValue = likelihood.value(left);
            }
        }
        return (low + high) / 2;
    }

    /** Bins the pattern can't reach ({@code Aᵢ = 0}) are left out: no visibility changes their likelihood. */
    private static final class Likelihood {

        private final double[] envelope;
        private final double[] interference;
        private final int[] counts;
        private final int size;
        private final long hits;
        private final double envelopeTotal;
        private final double interferenceTotal;

        Likelihood(BinnedPattern pattern, int[] binCounts) {
            envelope = new double[binCounts.length];
            interference = new double[binCounts.length];
            counts = new int[binCounts.length];
            int used = 0;
            long total = 0;
            for (int bin = 0; bin < binCounts.length; bin++) {
                if (binCounts[bin] < 0) {
                    throw new IllegalArgumentException("Bin " + bin + " has a negative count");
                }
                total += binCounts[bin];
                if (binCounts[bin] > 0 && pattern.envelope(bin) > 0) {
                    envelope[used] = pattern.envelope(bin);
                    interference[used] = pattern.interference(bin);
                    counts[used] = binCounts[bin];
                    used++;
                }
            }
            size = used;
            hits = total;
            envelopeTotal = pattern.envelopeTotal();
            interferenceTotal = pattern.interferenceTotal();
        }

        double value(double visibility) {
            double sum = 0;
            for (int i = 0; i < size; i++) {
                sum += counts[i] * Math.log(envelope[i] + visibility * interference[i]);
            }
            return sum - hits * Math.log(envelopeTotal + visibility * interferenceTotal);
        }

        /**
         * {@code −ℓ''(V) = Σ nᵢ·(Bᵢ / (Aᵢ + V·Bᵢ))² − N·(ΣB / (ΣA + V·ΣB))²}.
         */
        double information(double visibility) {
            double sum = 0;
            for (int i = 0; i < size; i++) {
                double ratio = interference[i] / (envelope[i] + visibility * interference[i]);
                sum += counts[i] * ratio * ratio;
            }
            double totalRatio = interferenceTotal / (envelopeTotal + visibility * interferenceTotal);
            return sum - hits * totalRatio * totalRatio;
        }
    }
}
