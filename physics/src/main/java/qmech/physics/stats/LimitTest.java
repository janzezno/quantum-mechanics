package qmech.physics.stats;

import java.util.function.DoubleUnaryOperator;

/**
 * Whether a reading settles a limit. A miss counts as {@link Verdict#OUTSIDE} only at {@value #DECISIVE_ERRORS}σ from
 * a truth on the limit (about 2.3 % of runs): telling a working setup it is broken costs the player more than asking a
 * broken one for more samples.
 */
public final class LimitTest {

    public static final double DECISIVE_ERRORS = 2;

    /**
     * Below 1 by far less than the rounding of a sample count, so {@link #samplesFor} doesn't round 980.0000000002 up.
     */
    private static final double ROUNDING = 1 - 1e-12;

    private LimitTest() {
    }

    /**
     * @param min          {@link Double#NEGATIVE_INFINITY} for none
     * @param max          {@link Double#POSITIVE_INFINITY} for none
     * @param errorAtLimit the standard error of a reading whose truth is the given limit
     */
    public static Verdict judge(double value, double min, double max, DoubleUnaryOperator errorAtLimit) {
        if (Double.isNaN(min) || Double.isNaN(max) || min > max) {
            throw new IllegalArgumentException("Not a range: " + min + " to " + max);
        }
        if (value >= min && value <= max) {
            return Verdict.INSIDE;
        }
        if (Double.isNaN(value)) {
            return Verdict.UNSETTLED;
        }
        double limit = value < min ? min : max;
        double error = errorAtLimit.applyAsDouble(limit);
        if (!Double.isFinite(error)) {
            return Verdict.UNSETTLED;
        }
        return Math.abs(value - limit) >= DECISIVE_ERRORS * error ? Verdict.OUTSIDE : Verdict.UNSETTLED;
    }

    /** {@code √(p(1 − p)/N)}; infinite with no trials. */
    public static double shareError(double share, long trials) {
        if (!(share >= 0 && share <= 1) || trials < 0) {
            throw new IllegalArgumentException("Share " + share + " over " + trials + " trials");
        }
        return trials == 0 ? Double.POSITIVE_INFINITY : Math.sqrt(share * (1 - share) / trials);
    }

    /** For outcomes of ±1: {@code √((1 − m²)/N)}; infinite with no trials. */
    public static double meanError(double mean, long trials) {
        if (!(mean >= -1 && mean <= 1) || trials < 0) {
            throw new IllegalArgumentException("Mean " + mean + " over " + trials + " trials");
        }
        return trials == 0 ? Double.POSITIVE_INFINITY : Math.sqrt((1 - mean * mean) / trials);
    }

    /** {@code ⌈N (σ/σ_target)²⌉} for an error falling as {@code 1/√N}, or {@code samples} if already there. */
    public static long samplesFor(long samples, double error, double target) {
        if (samples <= 0 || !(error > 0 && error < Double.POSITIVE_INFINITY) || !(target > 0 && target < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("Error " + error + " after " + samples + " samples, target " + target);
        }
        if (error <= target) {
            return samples;
        }
        double ratio = error / target;
        return (long) Math.ceil(samples * ratio * ratio * ROUNDING);
    }

    public enum Verdict {
        INSIDE,
        /** A miss within noise, or no reading. */
        UNSETTLED,
        OUTSIDE
    }
}
