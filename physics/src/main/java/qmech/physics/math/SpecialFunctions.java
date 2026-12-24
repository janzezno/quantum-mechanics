package qmech.physics.math;

public final class SpecialFunctions {

    /** Below this argument the power series of Si converges quickly and accurately; above it the continued fraction does. */
    private static final double SERIES_LIMIT = 4;
    private static final double EPSILON = 1e-16;
    private static final double CONTINUED_FRACTION_EPSILON = 1e-15;
    private static final int MAX_ITERATIONS = 500;
    /** Stands in for zero in the modified Lentz method, which must never divide by an exact zero. */
    private static final double TINY = 1e-30;

    private SpecialFunctions() {
    }

    /**
     * {@code Si(x) = ∫₀ˣ sin t / t dt}, to a few units in the last place: the power series up to {@code |x| = 4}, beyond it
     * {@code π/2 + Im[e^(−ix)·E₁(ix)]} with E₁'s continued fraction by the modified Lentz method (Numerical Recipes,
     * {@code cisi}).
     */
    public static double sineIntegral(double x) {
        double t = Math.abs(x);
        double value;
        if (t == 0) {
            return 0;
        } else if (t <= SERIES_LIMIT) {
            value = sineIntegralSeries(t);
        } else if (Double.isInfinite(t)) {
            value = Math.PI / 2;
        } else {
            value = sineIntegralContinuedFraction(t);
        }
        return x < 0 ? -value : value;
    }

    private static double sineIntegralSeries(double t) {
        double square = t * t;
        // term = (−1)ⁿ t^(2n+1) / (2n+1)!
        double term = t;
        double sum = t;
        for (int n = 1; n < MAX_ITERATIONS; n++) {
            term *= -square / ((2.0 * n) * (2.0 * n + 1));
            double contribution = term / (2 * n + 1);
            sum += contribution;
            if (Math.abs(contribution) < EPSILON * Math.abs(sum)) {
                break;
            }
        }
        return sum;
    }

    /** {@code E₁(ix) = e^(−ix) · 1/(1+ix − 1²/(3+ix − 2²/(5+ix − …)))}, with the complex arithmetic written out in doubles. */
    private static double sineIntegralContinuedFraction(double t) {
        double bRe = 1;
        double bIm = t;
        double cRe = 1 / TINY;
        double cIm = 0;
        double denominator = bRe * bRe + bIm * bIm;
        double dRe = bRe / denominator;
        double dIm = -bIm / denominator;
        double hRe = dRe;
        double hIm = dIm;
        for (int i = 2; i <= MAX_ITERATIONS; i++) {
            double a = -(double) (i - 1) * (i - 1);
            bRe += 2;
            // d = 1 / (a·d + b)
            double xRe = a * dRe + bRe;
            double xIm = a * dIm + bIm;
            denominator = xRe * xRe + xIm * xIm;
            dRe = xRe / denominator;
            dIm = -xIm / denominator;
            // c = b + a / c
            denominator = cRe * cRe + cIm * cIm;
            cRe = bRe + a * cRe / denominator;
            cIm = bIm - a * cIm / denominator;
            // h = h · c · d
            double deltaRe = cRe * dRe - cIm * dIm;
            double deltaIm = cRe * dIm + cIm * dRe;
            double nextRe = hRe * deltaRe - hIm * deltaIm;
            hIm = hRe * deltaIm + hIm * deltaRe;
            hRe = nextRe;
            if (Math.abs(deltaRe - 1) + Math.abs(deltaIm) < CONTINUED_FRACTION_EPSILON) {
                break;
            }
        }
        // Im[(cos t − i·sin t)·h]
        return Math.PI / 2 + Math.cos(t) * hIm - Math.sin(t) * hRe;
    }
}
