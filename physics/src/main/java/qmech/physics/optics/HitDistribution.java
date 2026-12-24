package qmech.physics.optics;

import java.util.random.RandomGenerator;

/** Draws hits from the bins' Born probabilities by a binary search of the cumulative distribution. */
public final class HitDistribution {

    private static final double TOTAL_TOLERANCE = 1e-9;

    /** {@code cumulative[i]} is the probability of landing in bins {@code 0..i}; exactly 1 from the last possible bin on. */
    private final double[] cumulative;

    private HitDistribution(double[] cumulative) {
        this.cumulative = cumulative;
    }

    /**
     * @param probabilities one per bin, not negative, summing to 1
     */
    public static HitDistribution of(double[] probabilities) {
        if (probabilities.length == 0) {
            throw new IllegalArgumentException("A distribution needs at least one bin");
        }
        double total = 0;
        int lastPossible = -1;
        for (int bin = 0; bin < probabilities.length; bin++) {
            double p = probabilities[bin];
            if (!(p >= 0) || Double.isInfinite(p)) {
                throw new IllegalArgumentException("Bin " + bin + " has probability " + p);
            }
            if (p > 0) {
                lastPossible = bin;
            }
            total += p;
        }
        if (Math.abs(total - 1) > TOTAL_TOLERANCE) {
            throw new IllegalArgumentException("Probabilities sum to " + total + ", not 1");
        }
        double[] cumulative = new double[probabilities.length];
        double running = 0;
        for (int bin = 0; bin < probabilities.length; bin++) {
            running += probabilities[bin];
            // Rounding must not leave a sliver of probability for the bins after the last possible one.
            cumulative[bin] = bin >= lastPossible ? 1 : running / total;
        }
        return new HitDistribution(cumulative);
    }

    public int bins() {
        return cumulative.length;
    }

    public double probability(int bin) {
        return cumulative[bin] - (bin > 0 ? cumulative[bin - 1] : 0);
    }

    public int sample(RandomGenerator random) {
        double draw = random.nextDouble();
        // The first bin whose cumulative probability exceeds the draw: bins of probability zero have no width.
        int low = 0;
        int high = cumulative.length - 1;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (cumulative[middle] > draw) {
                high = middle;
            } else {
                low = middle + 1;
            }
        }
        return low;
    }
}
