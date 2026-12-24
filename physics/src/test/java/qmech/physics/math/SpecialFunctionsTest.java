package qmech.physics.math;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SpecialFunctionsTest {

    /** Si(x) from its power series in 600-digit decimal arithmetic, independent of the implementation. */
    private static final double[][] SINE_INTEGRAL = {
            {0.001, 9.99999944444446111111e-4},
            {0.5, 4.93107418043066689162e-1},
            {1, 9.46083070367183014941e-1},
            {2, 1.60541297680269484858},
            {Math.PI, 1.85193705198246617036},
            {3.5, 1.83312539866599704794},
            {4, 1.75820313894905305811},
            {5, 1.54993124494467413727},
            {10, 1.65834759421887404933},
            {20, 1.54824170104343984016},
            {50, 1.55161707248593589473},
            {100, 1.56222546688905629335},
            {1000, 1.57023312196877121815},
    };

    @Test
    void sineIntegralMatchesHighPrecisionValues() {
        for (double[] point : SINE_INTEGRAL) {
            double x = point[0];
            double expected = point[1];
            assertEquals(expected, SpecialFunctions.sineIntegral(x), 2e-15 * Math.abs(expected), "Si(" + x + ")");
        }
    }

    @Test
    void sineIntegralIsOdd() {
        for (double[] point : SINE_INTEGRAL) {
            assertEquals(-SpecialFunctions.sineIntegral(point[0]), SpecialFunctions.sineIntegral(-point[0]), 0, "Si(-" + point[0] + ")");
        }
        assertEquals(0, SpecialFunctions.sineIntegral(0), 0);
    }

    @Test
    void sineIntegralHasTheDerivativeSinXOverX() {
        double h = 1e-4;
        for (double x : new double[] {0.3, 1.7, 3.9, 3.9999, 4.0, 4.0001, 4.1, 7.5, 25, 300, 12345.6}) {
            double slope = (SpecialFunctions.sineIntegral(x + h) - SpecialFunctions.sineIntegral(x - h)) / (2 * h);
            assertEquals(Math.sin(x) / x, slope, 1e-8, "Si'(" + x + ")");
        }
    }

    @Test
    void sineIntegralApproachesHalfPi() {
        for (double x : new double[] {1e4, 1e8, 1e12}) {
            assertEquals(Math.PI / 2, SpecialFunctions.sineIntegral(x), 1 / x, "Si(" + x + ")");
        }
    }
}
