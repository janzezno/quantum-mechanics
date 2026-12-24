package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class VisibilityEstimatorTest {

    private static final double RED = 650e-9;
    private static final SlitAperture SLITS = SlitAperture.doubleSlit(20e-6, 70e-6);
    private static final ScreenGeometry SCREEN = new ScreenGeometry(5, 1, 128);

    @Test
    void withoutADetectorTheFringesAreFullyVisible() {
        VisibilityEstimate estimate = measure(0, 5_000, new SplittableRandom(41));
        assertTrue(estimate.visibility() > 0.97, "V = " + estimate);
        assertTrue(1 - estimate.visibility() < 3 * estimate.standardError() + 1e-9, "V = " + estimate + " is not consistent with 1");
    }

    @Test
    void fullWhichPathInformationLeavesNoFringes() {
        VisibilityEstimate estimate = measure(1, 5_000, new SplittableRandom(42));
        assertTrue(estimate.visibility() < 3 * estimate.standardError(), "V = " + estimate + " is not consistent with 0");
        assertTrue(estimate.visibility() < 0.07, "V = " + estimate);
    }

    @Test
    void aPartialDetectorLeavesVEqualToTheSquareRootOfOneMinusDSquared() {
        VisibilityEstimate estimate = measure(0.8, 5_000, new SplittableRandom(43));
        assertEquals(0.6, estimate.visibility(), 3 * estimate.standardError(), "V = " + estimate);
        assertEquals(5_000, estimate.hits());
    }

    @Test
    void aScreenThatSeesOnlyAFewFringesStillMeasuresV() {
        // The screen sees only the central fringe, so the interference term doesn't average out and the normalization depends on V.
        SlitExperiment experiment = new SlitExperiment(RED, SLITS, new ScreenGeometry(10, 0.06, 128), Complementarity.distinguishability(0.5));
        BinnedPattern pattern = experiment.pattern();
        assertTrue(Math.abs(pattern.interferenceTotal()) > 0.1 * pattern.envelopeTotal(), "the setup must not average the fringes out");
        int[] counts = sample(HitDistribution.of(experiment.probabilities()), 5_000, new SplittableRandom(46));
        VisibilityEstimate estimate = VisibilityEstimator.estimate(pattern, counts);
        assertEquals(0.5, estimate.visibility(), 3 * estimate.standardError(), "V = " + estimate);
    }

    @Test
    void theEstimateIsTheMaximumOfTheLikelihood() {
        // Compared with a brute-force maximum of the multinomial likelihood, written out here independently.
        SlitExperiment experiment = new SlitExperiment(RED, SLITS, new ScreenGeometry(10, 0.2, 128), Complementarity.distinguishability(0.63));
        BinnedPattern pattern = experiment.pattern();
        int[] counts = sample(HitDistribution.of(experiment.probabilities()), 2_000, new SplittableRandom(47));
        double best = 0;
        double bestValue = Double.NEGATIVE_INFINITY;
        for (int step = 0; step <= 100_000; step++) {
            double visibility = step / 100_000.0;
            double[] p = pattern.probabilities(visibility);
            double value = 0;
            for (int bin = 0; bin < p.length; bin++) {
                if (counts[bin] > 0) {
                    value += counts[bin] * Math.log(p[bin]);
                }
            }
            if (value > bestValue) {
                bestValue = value;
                best = visibility;
            }
        }
        assertEquals(best, VisibilityEstimator.estimate(pattern, counts).visibility(), 2e-5);
    }

    @Test
    void theStandardErrorIsCalibrated() {
        RandomGenerator random = new SplittableRandom(44);
        int runs = 400;
        double sum = 0;
        double sumOfSquares = 0;
        for (int run = 0; run < runs; run++) {
            VisibilityEstimate estimate = measure(Complementarity.distinguishability(0.5), 500, random);
            double z = (estimate.visibility() - 0.5) / estimate.standardError();
            sum += z;
            sumOfSquares += z * z;
        }
        double mean = sum / runs;
        double deviation = Math.sqrt(sumOfSquares / runs - mean * mean);
        assertEquals(0, mean, 0.2, "mean of the standardized errors");
        assertEquals(1, deviation, 0.15, "spread of the standardized errors");
    }

    @Test
    void thereIsNothingToEstimateWithoutHitsOrWithOneSlit() {
        BinnedPattern doubleSlit = BinnedPattern.compute(RED, SLITS, SCREEN);
        VisibilityEstimate noHits = VisibilityEstimator.estimate(doubleSlit, new int[SCREEN.bins()]);
        assertFalse(noHits.isAvailable());
        assertEquals(0, noHits.hits());

        BinnedPattern singleSlit = BinnedPattern.compute(RED, SlitAperture.single(20e-6), SCREEN);
        int[] counts = new int[SCREEN.bins()];
        counts[64] = 100;
        assertFalse(VisibilityEstimator.estimate(singleSlit, counts).isAvailable());
    }

    @Test
    void fringesTooFineToResolveCannotBeMeasured() {
        SlitExperiment experiment = new SlitExperiment(DeBroglie.electronWavelength(50), SLITS, SCREEN, 0);
        BinnedPattern pattern = experiment.pattern();
        int[] counts = sample(HitDistribution.of(experiment.probabilities()), 5_000, new SplittableRandom(45));
        VisibilityEstimate estimate = VisibilityEstimator.estimate(pattern, counts);
        assertTrue(!estimate.isAvailable() || estimate.standardError() > 1, "V = " + estimate + " from unresolved fringes");
    }

    @Test
    void belowTheResolutionThresholdThousandsOfHitsLeaveTheVisibilityUnknown() {
        // Why BinnedPattern.RESOLVED_CONTRAST is 2 %: 2,500 hits pin V down on the default screen, and leave it open on a
        // screen whose bins each hold one whole fringe (contrast 1.5 %).
        SlitExperiment unresolved = new SlitExperiment(RED, SlitAperture.doubleSlit(20e-6, 410e-6), SCREEN, 0);
        int[] counts = sample(HitDistribution.of(unresolved.probabilities()), 2_500, new SplittableRandom(48));
        VisibilityEstimate blurred = VisibilityEstimator.estimate(unresolved.pattern(), counts);
        assertTrue(blurred.standardError() > 0.5, "σ = " + blurred.standardError());
        VisibilityEstimate sharp = measure(0, 2_500, new SplittableRandom(49));
        assertTrue(sharp.standardError() < 0.05, "σ = " + sharp.standardError());
    }

    private static VisibilityEstimate measure(double distinguishability, int hits, RandomGenerator random) {
        SlitExperiment experiment = new SlitExperiment(RED, SLITS, SCREEN, distinguishability);
        int[] counts = sample(HitDistribution.of(experiment.probabilities()), hits, random);
        return VisibilityEstimator.estimate(experiment.pattern(), counts);
    }

    private static int[] sample(HitDistribution distribution, int hits, RandomGenerator random) {
        int[] counts = new int[distribution.bins()];
        for (int i = 0; i < hits; i++) {
            counts[distribution.sample(random)]++;
        }
        return counts;
    }
}
