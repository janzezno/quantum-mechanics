package qmech.physics.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import java.util.function.DoubleUnaryOperator;
import org.junit.jupiter.api.Test;
import qmech.physics.stats.LimitTest.Verdict;

class LimitTestTest {

    private static final double EPS = 1e-12;
    private static final double NONE_BELOW = Double.NEGATIVE_INFINITY;
    private static final double NONE_ABOVE = Double.POSITIVE_INFINITY;
    private static final int TRIALS = 100_000;

    @Test
    void aReadingInsideTheRangeIsInsideWhateverItsError() {
        assertEquals(Verdict.INSIDE, LimitTest.judge(0.9, 0.8, NONE_ABOVE, limit -> 0.5));
        assertEquals(Verdict.INSIDE, LimitTest.judge(0.8, 0.8, NONE_ABOVE, limit -> 0.01));
        assertEquals(Verdict.INSIDE, LimitTest.judge(0.5, 0.4, 0.6, limit -> Double.POSITIVE_INFINITY));
        assertEquals(Verdict.INSIDE, LimitTest.judge(0.6, 0.4, 0.6, limit -> 0));
    }

    @Test
    void aMissSmallerThanTwoErrorsIsUnsettledAndALargerOneIsOutside() {
        assertEquals(Verdict.UNSETTLED, LimitTest.judge(0.75, 0.8, NONE_ABOVE, limit -> 0.03));
        assertEquals(Verdict.UNSETTLED, LimitTest.judge(0.7400001, 0.8, NONE_ABOVE, limit -> 0.03));
        assertEquals(Verdict.OUTSIDE, LimitTest.judge(0.74, 0.8, NONE_ABOVE, limit -> 0.03));
        assertEquals(Verdict.OUTSIDE, LimitTest.judge(0.5, 0.8, NONE_ABOVE, limit -> 0.03));
        assertEquals(Verdict.UNSETTLED, LimitTest.judge(0.25, NONE_BELOW, 0.2, limit -> 0.03));
        assertEquals(Verdict.OUTSIDE, LimitTest.judge(0.27, NONE_BELOW, 0.2, limit -> 0.03));
        assertEquals(2, LimitTest.DECISIVE_ERRORS, EPS);
    }

    @Test
    void theErrorIsTakenAtTheLimitTheReadingMisses() {
        double[] asked = new double[1];
        DoubleUnaryOperator errorAt = limit -> {
            asked[0] = limit;
            return limit == 0.4 ? 0.01 : 0.1;
        };
        assertEquals(Verdict.OUTSIDE, LimitTest.judge(0.37, 0.4, 0.6, errorAt));
        assertEquals(0.4, asked[0], EPS);
        assertEquals(Verdict.UNSETTLED, LimitTest.judge(0.75, 0.4, 0.6, errorAt));
        assertEquals(0.6, asked[0], EPS);
    }

    @Test
    void aLimitWithNoSpreadMakesAnyMissDecisive() {
        assertEquals(Verdict.OUTSIDE, LimitTest.judge(0.001, NONE_BELOW, 0, limit -> LimitTest.shareError(limit, 500)));
        assertEquals(Verdict.OUTSIDE, LimitTest.judge(0.999, 1, NONE_ABOVE, limit -> LimitTest.meanError(limit, 500)));
    }

    @Test
    void noReadingOrNoErrorLeavesAMissUnsettled() {
        assertEquals(Verdict.UNSETTLED, LimitTest.judge(Double.NaN, 0.8, NONE_ABOVE, limit -> 0.01));
        assertEquals(Verdict.UNSETTLED, LimitTest.judge(0.1, 0.8, NONE_ABOVE, limit -> Double.POSITIVE_INFINITY));
        assertEquals(Verdict.UNSETTLED, LimitTest.judge(0.1, 0.8, NONE_ABOVE, limit -> Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> LimitTest.judge(0.5, 0.6, 0.4, limit -> 0.1));
        assertThrows(IllegalArgumentException.class, () -> LimitTest.judge(0.5, Double.NaN, 0.4, limit -> 0.1));
    }

    @Test
    void theErrorOfAShareAndOfAMeanOfPlusOrMinusOneFollowTheBinomial() {
        assertEquals(Math.sqrt(0.05 * 0.95 / 500), LimitTest.shareError(0.05, 500), EPS);
        assertEquals(0.5 / Math.sqrt(100), LimitTest.shareError(0.5, 100), EPS);
        assertEquals(0, LimitTest.shareError(0, 100), EPS);
        assertEquals(Math.sqrt(1 - 0.04) / Math.sqrt(300), LimitTest.meanError(0.2, 300), EPS);
        assertEquals(Math.sqrt(1 - 0.04) / Math.sqrt(300), LimitTest.meanError(-0.2, 300), EPS);
        assertEquals(1 / Math.sqrt(200), LimitTest.meanError(0, 200), EPS);
        assertEquals(Double.POSITIVE_INFINITY, LimitTest.shareError(0.5, 0));
        assertEquals(Double.POSITIVE_INFINITY, LimitTest.meanError(0.5, 0));
        assertThrows(IllegalArgumentException.class, () -> LimitTest.shareError(1.1, 10));
        assertThrows(IllegalArgumentException.class, () -> LimitTest.meanError(-1.1, 10));
        assertThrows(IllegalArgumentException.class, () -> LimitTest.shareError(0.5, -1));
    }

    @Test
    void theSamplesForAnErrorScaleAsItsSquare() {
        assertEquals(980, LimitTest.samplesFor(500, 0.14, 0.1));
        assertEquals(2000, LimitTest.samplesFor(500, 0.2, 0.1));
        assertEquals(500, LimitTest.samplesFor(500, 0.1, 0.1));
        assertEquals(500, LimitTest.samplesFor(500, 0.05, 0.1));
        assertThrows(IllegalArgumentException.class, () -> LimitTest.samplesFor(0, 0.2, 0.1));
        assertThrows(IllegalArgumentException.class, () -> LimitTest.samplesFor(500, Double.POSITIVE_INFINITY, 0.1));
        assertThrows(IllegalArgumentException.class, () -> LimitTest.samplesFor(500, 0.2, 0));
    }

    @Test
    void aCorrectSetupInsideByTheShippedMarginIsAlmostNeverOutside() {
        SplittableRandom random = new SplittableRandom(91);
        int outside = 0;
        int inside = 0;
        for (int trial = 0; trial < TRIALS; trial++) {
            double mean = Math.abs(sampleMean(random, 0, 300));
            Verdict verdict = LimitTest.judge(mean, NONE_BELOW, 0.2, limit -> LimitTest.meanError(limit, 300));
            outside += verdict == Verdict.OUTSIDE ? 1 : 0;
            inside += verdict == Verdict.INSIDE ? 1 : 0;
        }
        assertEquals(0, outside);
        // Exact binomial: 0.04 % of runs miss at 300.
        assertTrue(inside > TRIALS * 0.9990 && inside < TRIALS * 0.9999, "inside " + inside);
    }

    /** A truth on the limit reads outside in about one run in 40: a 2σ tail, nudged by the binomial's steps. */
    @Test
    void aTruthOnTheLimitIsOutsideOnlyInTheTwoErrorTail() {
        SplittableRandom random = new SplittableRandom(92);
        int outside = 0;
        for (int trial = 0; trial < TRIALS; trial++) {
            double share = sampleShare(random, 0.05, 500);
            outside += LimitTest.judge(share, NONE_BELOW, 0.05, limit -> LimitTest.shareError(limit, 500)) == Verdict.OUTSIDE ? 1 : 0;
        }
        double rate = (double) outside / TRIALS;
        assertTrue(rate > 0.015 && rate < 0.035, "outside " + rate);
    }

    @Test
    void aTruthFarOutsideIsOutsideAndOneJustOutsideIsMostlyUnsettled() {
        SplittableRandom random = new SplittableRandom(93);
        int far = 0;
        int near = 0;
        for (int trial = 0; trial < 10_000; trial++) {
            far += LimitTest.judge(sampleShare(random, 0.3, 500), NONE_BELOW, 0.05, limit -> LimitTest.shareError(limit, 500)) == Verdict.OUTSIDE ? 1 : 0;
            near += LimitTest.judge(sampleShare(random, 0.06, 500), NONE_BELOW, 0.05, limit -> LimitTest.shareError(limit, 500)) == Verdict.UNSETTLED ? 1 : 0;
        }
        assertEquals(10_000, far);
        assertTrue(near > 6_000, "unsettled " + near);
    }

    private static double sampleShare(SplittableRandom random, double share, int trials) {
        int hits = 0;
        for (int index = 0; index < trials; index++) {
            hits += random.nextDouble() < share ? 1 : 0;
        }
        return (double) hits / trials;
    }

    private static double sampleMean(SplittableRandom random, double mean, int trials) {
        return 2 * sampleShare(random, (1 + mean) / 2, trials) - 1;
    }
}
