package qmech.physics.optics;

/** Which-path marking: {@code V² + D² ≤ 1}, an equality for markers in pure states. */
public final class Complementarity {

    private Complementarity() {
    }

    public static double visibility(double distinguishability) {
        requireUnit(distinguishability, "A distinguishability");
        return Math.sqrt((1 - distinguishability) * (1 + distinguishability));
    }

    public static double distinguishability(double visibility) {
        requireUnit(visibility, "A visibility");
        return Math.sqrt((1 - visibility) * (1 + visibility));
    }

    /** Two detectors on the same paths: their marker overlaps multiply. */
    public static double combine(double first, double second) {
        requireUnit(first, "A distinguishability");
        requireUnit(second, "A distinguishability");
        double overlapSquared = (1 - first * first) * (1 - second * second);
        return Math.sqrt(1 - overlapSquared);
    }

    private static void requireUnit(double value, String what) {
        if (!(value >= 0 && value <= 1)) {
            throw new IllegalArgumentException(what + " lies between 0 and 1, got " + value);
        }
    }
}
