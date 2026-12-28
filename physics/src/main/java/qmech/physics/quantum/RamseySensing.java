package qmech.physics.quantum;

import java.util.random.RandomGenerator;

/**
 * Ramsey sensing with single qubits (Degen, Reinhard and Cappellaro, Rev. Mod. Phys. 89, 035002). A {@code |+⟩} probe
 * turns by {@code Rz(φ)} in the field and is read along x or y: up with probability {@code (1 + C cos φ)/2} or
 * {@code (1 + C sin φ)/2}.
 * <p>
 * The invented coupling: a target block of strength {@code s} at distance {@code r ≤ R} gives a field
 * {@code s · min(1, (r₀/r)²)} pointing at it, fields add as vectors to {@code B}, and {@code φ = φ_max · tanh(|B|/B₀)}.
 * <p>
 * A batch is dealt in blocks of six ({@link #probe}): strength probes turn by {@code φ} and are read along y, axis
 * probes sense one world axis and are read along y, contrast probes turn by {@code φ} and are read along x.
 */
public final class RamseySensing {

    public static final int GROUPS = 5;
    public static final int STRENGTH_GROUP = 3;
    public static final int CONTRAST_GROUP = 4;
    /** The third axis probe is the eighth shot. */
    public static final int MIN_SHOTS = 8;
    /** The largest share of field-free scans that may claim a find. */
    public static final double FALSE_ALARM = 0.005;
    /** How often fresh probes must find a reference target before a scan may rule it out. */
    public static final double FINDABLE = 0.95;

    /** The groups of one block of six shots: strength, axis, strength, axis, strength, contrast. */
    private static final int[] BLOCK = {STRENGTH_GROUP, -1, STRENGTH_GROUP, -1, STRENGTH_GROUP, CONTRAST_GROUP};
    private static final int AXES_PER_BLOCK = 2;

    private final double nearRange;
    private final double saturationField;
    private final double maxPhase;
    private final double fieldRange;

    /**
     * @param nearRange       {@code r₀} in blocks
     * @param saturationField {@code B₀}
     * @param maxPhase        {@code φ_max} in radians, below π/2 so a {@code |+⟩} probe's x readout stays positive
     * @param fieldRange      {@code R} in blocks
     */
    public RamseySensing(double nearRange, double saturationField, double maxPhase, double fieldRange) {
        if (!(nearRange > 0) || !(saturationField > 0) || !(maxPhase > 0 && maxPhase < Math.PI / 2) || !(fieldRange >= nearRange)) {
            throw new IllegalArgumentException("A sensor needs a positive near range and saturation field, a phase below π/2 and a field range past the"
                    + " near range, not " + nearRange + ", " + saturationField + ", " + maxPhase + " and " + fieldRange);
        }
        this.nearRange = nearRange;
        this.saturationField = saturationField;
        this.maxPhase = maxPhase;
        this.fieldRange = fieldRange;
    }

    public double fieldRange() {
        return fieldRange;
    }

    /** {@code s · min(1, (r₀/r)²)}, and 0 past the field range. */
    public double field(double strength, double distance) {
        if (!(strength >= 0)) {
            throw new IllegalArgumentException("A target's strength is not negative: " + strength);
        }
        if (distance > fieldRange) {
            return 0;
        }
        return distance <= nearRange ? strength : strength * (nearRange / distance) * (nearRange / distance);
    }

    /** {@code φ_max · tanh(B/B₀)}. */
    public double phase(double field) {
        if (!(field >= 0)) {
            throw new IllegalArgumentException("A field is not negative: " + field);
        }
        return maxPhase * Math.tanh(field / saturationField);
    }

    public Turns turns(double bx, double by, double bz) {
        double size = Math.sqrt(bx * bx + by * by + bz * bz);
        return size == 0 ? Turns.NONE : Turns.along(phase(size), bx, by, bz);
    }

    /**
     * The phase each kind of probe turns by. Horizontal axis probes split the whole {@code φ} by the bearing,
     * {@code φ_x = φ · B_x/|B_h|}, however steeply the field dips; the vertical ones take {@code φ_y = φ · B_y/|B|}. Given
     * their share of the whole field instead, a target steeply below would turn the horizontal probes by only
     * {@code φ cos(dip)}, too little for their few shots to give a bearing.
     */
    public record Turns(double x, double y, double z, double size) {

        public static final Turns NONE = new Turns(0, 0, 0, 0);

        public static Turns along(double size, double dx, double dy, double dz) {
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double horizontal = Math.hypot(dx, dz);
            if (length == 0) {
                return new Turns(0, 0, 0, size);
            }
            double compass = horizontal == 0 ? 0 : size / horizontal;
            return new Turns(dx * compass, dy * size / length, dz * compass, size);
        }

        /** The turn of an axis probe along world axis {@code axis}: 0 for x, 1 for y, 2 for z. */
        public double axis(int axis) {
            return switch (axis) {
                case 0 -> x;
                case 1 -> y;
                default -> z;
            };
        }
    }

    public static double plusProbability(BlochVector probe, double phase, MeasurementBasis basis) {
        return probe.apply(Gates.rz(phase)).probability(basis, 0);
    }

    public static QubitMeasurement shot(BlochVector probe, double phase, MeasurementBasis basis, RandomGenerator random) {
        return probe.apply(Gates.rz(phase)).measure(basis, random);
    }

    /** @param group 0 to 2 for the axis probes along x, y and z, {@link #STRENGTH_GROUP} or {@link #CONTRAST_GROUP} */
    public record Probe(int group, MeasurementBasis basis) {

        public double turn(Turns turns) {
            return group < 3 ? turns.axis(group) : turns.size();
        }
    }

    /** Each block of six holds three strength, two axis and one contrast probe, so every group sees cells of the same ages. */
    public static Probe probe(int index) {
        int group = BLOCK[index % BLOCK.length];
        if (group == -1) {
            int axisShot = index / BLOCK.length * AXES_PER_BLOCK + (index % BLOCK.length == 1 ? 0 : 1);
            group = axisShot % 3;
        }
        return new Probe(group, group == CONTRAST_GROUP ? MeasurementBasis.X : MeasurementBasis.Y);
    }

    public static int groupShots(int shots, int group) {
        int count = 0;
        for (int index = 0; index < shots; index++) {
            if (probe(index).group() == group) {
                count++;
            }
        }
        return count;
    }

    /** The fewest strength probes up for a find. Without a field each y readout is a fair coin, so the count is exact. */
    public static int detectionThreshold(int n) {
        if (n < 1 || n > 4096) {
            throw new IllegalArgumentException("A strength group needs 1 to 4096 shots, not " + n);
        }
        double[] coin = fairCoin(n);
        double tail = 0;
        for (int k = n; k >= 0; k--) {
            tail += coin[k];
            if (tail > FALSE_ALARM) {
                return k + 1;
            }
        }
        return 0;
    }

    static double[] fairCoin(int n) {
        // Built outward from the mode and normalised: 0.5ⁿ itself underflows past n = 1074.
        double[] p = new double[n + 1];
        int mode = n / 2;
        p[mode] = 1;
        for (int j = mode; j < n; j++) {
            p[j + 1] = p[j] * (n - j) / (j + 1);
        }
        for (int j = mode; j > 0; j--) {
            p[j - 1] = p[j] * j / (n - j + 1);
        }
        double total = 0;
        for (double value : p) {
            total += value;
        }
        for (int k = 0; k <= n; k++) {
            p[k] /= total;
        }
        return p;
    }

    /** How many shots of each group read up. */
    public record Reading(int shots, int strengthPlus, int contrastPlus, int axisPlusX, int axisPlusY, int axisPlusZ) {

        public Reading {
            if (!fits(shots, strengthPlus, contrastPlus, axisPlusX, axisPlusY, axisPlusZ)) {
                throw new IllegalArgumentException("A reading has a shot in every group and up to that many up, not " + shots + " shots with "
                        + strengthPlus + ", " + contrastPlus + ", " + axisPlusX + ", " + axisPlusY + " and " + axisPlusZ + " up");
            }
        }

        public static boolean fits(int shots, int strengthPlus, int contrastPlus, int axisPlusX, int axisPlusY, int axisPlusZ) {
            int[] plus = {axisPlusX, axisPlusY, axisPlusZ, strengthPlus, contrastPlus};
            for (int group = 0; group < GROUPS; group++) {
                int n = groupShots(shots, group);
                if (n < 1 || plus[group] < 0 || plus[group] > n) {
                    return false;
                }
            }
            return true;
        }

        /** {@code (n₊ − n₋)/n} of the strength probes, which estimates {@code C sin φ}. */
        public double strength() {
            int n = groupShots(shots, STRENGTH_GROUP);
            return (2.0 * strengthPlus - n) / n;
        }

        /** {@code (n₊ − n₋)/n} of the contrast probes, which estimates {@code C cos φ}. */
        public double cosine() {
            int n = groupShots(shots, CONTRAST_GROUP);
            return (2.0 * contrastPlus - n) / n;
        }

        /**
         * {@code C² = (C sin φ)² + (C cos φ)²}, each square debiased: a mean of {@code n} shots adds {@code (1 − m²)/n} to
         * {@code m̂²}, so {@code (n m̂² − 1)/(n − 1)} estimates {@code m²}.
         */
        public double coherence() {
            int strengthShots = groupShots(shots, STRENGTH_GROUP);
            int contrastShots = groupShots(shots, CONTRAST_GROUP);
            double squared = unbiasedSquare(strength(), strengthShots) + unbiasedSquare(cosine(), contrastShots);
            return Math.sqrt(Math.clamp(squared, 0, 1));
        }

        private static double unbiasedSquare(double mean, int n) {
            return n < 2 ? mean * mean : (n * mean * mean - 1) / (n - 1);
        }

        /** {@code (n₊ − n₋)/n} of the axis probes along world axis {@code axis}, which estimates {@code C sin φ_k}. */
        public double sine(int axis) {
            int n = groupShots(shots, axis);
            int plus = switch (axis) {
                case 0 -> axisPlusX;
                case 1 -> axisPlusY;
                default -> axisPlusZ;
            };
            return (2.0 * plus - n) / n;
        }

        /** {@code √(ŷ_x² + ŷ_z²)}, which estimates {@code C sin φ} however steeply the field dips. Its direction is the bearing. */
        public double horizontal() {
            return Math.hypot(sine(0), sine(2));
        }

        /** {@code 1/√n} for the smallest axis group. */
        public double sigma() {
            return 1 / Math.sqrt(Math.min(groupShots(shots, 0), Math.min(groupShots(shots, 1), groupShots(shots, 2))));
        }

        /**
         * {@code atan2(ŷ_y, √(ŷ_x² + ŷ_z²))} in radians, negative below. For a field dipping by θ it is about
         * {@code atan(sin θ)}, reaching 45° straight up or down.
         */
        public double lean() {
            double vertical = sine(1);
            double horizontal = horizontal();
            return vertical == 0 && horizontal == 0 ? 0 : Math.atan2(vertical, horizontal);
        }

        /**
         * {@code atan(√2 σ / |ŷ_h|)}, or π without a horizontal signal: √2 wider than one standard error, because a few shots
         * per axis have heavier tails than a normal spread.
         */
        public double bearingError() {
            double horizontal = horizontal();
            return horizontal == 0 ? Math.PI : Math.atan2(Math.sqrt(2) * sigma(), horizontal);
        }

        /**
         * Judged once on the whole batch. A probe in a target's field reads x up just {@code (1 + C cos φ)/2} of the time, so a
         * full contrast readout rules a target out. With one contrast probe down, the strength probes must also show no signal.
         */
        public Verdict verdict(double referencePhase) {
            int strengthShots = groupShots(shots, STRENGTH_GROUP);
            int contrastShots = groupShots(shots, CONTRAST_GROUP);
            int threshold = detectionThreshold(strengthShots);
            if (strengthPlus >= threshold) {
                return Verdict.DETECTED;
            }
            boolean noSignal = 2 * strengthPlus <= strengthShots && strengthPlus > strengthShots - threshold;
            boolean coherent = contrastPlus == contrastShots || contrastPlus > 0 && contrastPlus == contrastShots - 1 && noSignal;
            if (coherent && findable(strengthShots, threshold, referencePhase)) {
                return Verdict.NOTHING;
            }
            if (strengthPlus <= strengthShots - threshold || contrastPlus == 0) {
                return Verdict.PROBE_FAULT;
            }
            return coherent ? Verdict.TOO_FAINT : Verdict.LOW_COHERENCE;
        }

        private static boolean findable(int strengthShots, int threshold, double referencePhase) {
            double p = (1 + Math.sin(referencePhase)) / 2;
            double[] dist = new double[strengthShots + 1];
            dist[0] = 1;
            for (int shot = 0; shot < strengthShots; shot++) {
                for (int j = shot + 1; j >= 1; j--) {
                    dist[j] = dist[j] * (1 - p) + dist[j - 1] * p;
                }
                dist[0] *= 1 - p;
            }
            double found = 0;
            for (int k = threshold; k <= strengthShots; k++) {
                found += dist[k];
            }
            return found >= FINDABLE;
        }
    }

    public enum Verdict {
        DETECTED,
        NOTHING,
        LOW_COHERENCE,
        TOO_FAINT,
        PROBE_FAULT
    }
}
