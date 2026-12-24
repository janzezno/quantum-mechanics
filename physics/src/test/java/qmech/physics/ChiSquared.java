package qmech.physics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

/** Pearson's χ² goodness-of-fit test at significance 0.001. */
public final class ChiSquared {

    private static final double[] CRITICAL_0_001 = {Double.NaN, 10.828, 13.816, 16.266, 18.467, 20.515, 22.458, 24.322};
    private static final double Z_0_999 = 3.090232;
    private static final double MIN_EXPECTED = 5;

    private ChiSquared() {
    }

    public static void assertFits(long[] observed, double[] expected, String what) {
        assertEquals(expected.length, observed.length);
        long total = total(observed);
        double chi2 = 0;
        int bins = 0;
        for (int i = 0; i < observed.length; i++) {
            double expectedCount = expected[i] * total;
            if (expected[i] < 1e-12) {
                assertEquals(0, observed[i], what + ": impossible outcome " + i + " occurred");
                continue;
            }
            assertTrue(expectedCount >= MIN_EXPECTED, what + ": too few samples for a χ² test in bin " + i);
            chi2 += (observed[i] - expectedCount) * (observed[i] - expectedCount) / expectedCount;
            bins++;
        }
        double critical = critical(bins - 1);
        double statistic = chi2;
        assertTrue(statistic < critical, () -> what + ": χ² = " + statistic + " exceeds " + critical);
    }

    public static void assertFitsPooled(long[] observed, double[] expected, String what) {
        assertEquals(expected.length, observed.length);
        long total = total(observed);
        long[] pooledObserved = new long[observed.length];
        double[] pooledExpected = new double[observed.length];
        int pools = 0;
        long poolObserved = 0;
        double poolExpected = 0;
        for (int i = 0; i < observed.length; i++) {
            if (expected[i] < 1e-12) {
                assertEquals(0, observed[i], what + ": impossible outcome " + i + " occurred");
            }
            poolObserved += observed[i];
            poolExpected += expected[i];
            if (poolExpected * total >= MIN_EXPECTED) {
                pooledObserved[pools] = poolObserved;
                pooledExpected[pools] = poolExpected;
                pools++;
                poolObserved = 0;
                poolExpected = 0;
            }
        }
        assertTrue(pools >= 2, what + ": too few samples for a χ² test");
        pooledObserved[pools - 1] += poolObserved;
        pooledExpected[pools - 1] += poolExpected;
        assertFits(Arrays.copyOf(pooledObserved, pools), Arrays.copyOf(pooledExpected, pools), what);
    }

    private static long total(long[] observed) {
        long total = 0;
        for (long count : observed) {
            total += count;
        }
        return total;
    }

    /** From the table up to 7 degrees of freedom, beyond it Wilson–Hilferty (within 1 % there). */
    private static double critical(int degreesOfFreedom) {
        if (degreesOfFreedom < CRITICAL_0_001.length) {
            return CRITICAL_0_001[degreesOfFreedom];
        }
        double k = degreesOfFreedom;
        double base = 1 - 2 / (9 * k) + Z_0_999 * Math.sqrt(2 / (9 * k));
        return k * base * base * base;
    }
}
