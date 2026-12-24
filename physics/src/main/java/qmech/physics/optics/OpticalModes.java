package qmech.physics.optics;

import java.util.Objects;

/**
 * One monochromatic photon through ideal optics: each path carries a vertical and a horizontal amplitude, and a detector
 * sums their squared moduli. Apply elements in propagation order.
 * <p>
 * Every reflection carries h into the outgoing beam's h, so seen along the beam h changes side at each reflection:
 * light at 45° leaves one reflection at 135°. Callers place polarizers and wave plates in that frame.
 */
public final class OpticalModes {

    private final double wavelength;
    // Each path has two consecutive modes, vertical then horizontal in the local frame.
    private final double[] re;
    private final double[] im;
    private double absorbed;

    /** Path 0 starts polarized at {@code polarization} from vertical towards h; the other paths start empty. */
    public OpticalModes(int paths, double wavelength, double polarization) {
        if (paths < 1 || paths > Integer.MAX_VALUE / 2) {
            throw new IllegalArgumentException("Need two modes per path, got " + paths + " paths");
        }
        if (!(wavelength > 0) || !Double.isFinite(wavelength)) {
            throw new IllegalArgumentException("A wavelength is finite and positive, got " + wavelength);
        }
        requireAngle(polarization);
        this.wavelength = wavelength;
        re = new double[2 * paths];
        im = new double[2 * paths];
        re[0] = Math.cos(polarization);
        re[1] = Math.sin(polarization);
    }

    private OpticalModes(OpticalModes other) {
        wavelength = other.wavelength;
        re = other.re.clone();
        im = other.im.clone();
        absorbed = other.absorbed;
    }

    public OpticalModes copy() {
        return new OpticalModes(this);
    }

    /** Adds 2πL/λ, with the distance reduced to within a wavelength first: one metre spans millions of cycles. */
    public OpticalModes propagate(int path, double distance) {
        if (distance < 0 || !Double.isFinite(distance)) {
            throw new IllegalArgumentException("A distance is finite and nonnegative, got " + distance);
        }
        return phaseShift(path, Math.TAU * (Math.IEEEremainder(distance, wavelength) / wavelength));
    }

    public OpticalModes phaseShift(int path, double phase) {
        requireAngle(phase);
        return multiply(path, Math.cos(phase), Math.sin(phase));
    }

    /** Adds π/2, the splitter's reflection convention. */
    public OpticalModes mirror(int path) {
        return multiply(path, 0, 1);
    }

    private OpticalModes multiply(int path, double real, double imaginary) {
        int start = firstMode(path);
        for (int i = start; i < start + 2; i++) {
            double r = re[i];
            re[i] = real * r - imaginary * im[i];
            im[i] = imaginary * r + real * im[i];
        }
        return this;
    }

    /** Outputs {@code ta + irb} and {@code tb + ira}, with {@code t = √(1 − R)} and {@code r = √R}. */
    public OpticalModes beamSplitter(int first, int second, double reflectivity) {
        if (first == second) {
            throw new IllegalArgumentException("A beam splitter needs two distinct paths");
        }
        if (!(reflectivity >= 0 && reflectivity <= 1)) {
            throw new IllegalArgumentException("Reflectivity lies between 0 and 1, got " + reflectivity);
        }
        int a = firstMode(first);
        int b = firstMode(second);
        double t = Math.sqrt(1 - reflectivity);
        double r = Math.sqrt(reflectivity);
        for (int i = 0; i < 2; i++) {
            double ar = re[a + i];
            double ai = im[a + i];
            double br = re[b + i];
            double bi = im[b + i];
            re[a + i] = t * ar - r * bi;
            im[a + i] = t * ai + r * br;
            re[b + i] = t * br - r * ai;
            im[b + i] = t * bi + r * ar;
        }
        return this;
    }

    /** The slow axis gains {@code retardance} over the fast one: π/2 for a quarter-wave plate, π for a half-wave plate. */
    public OpticalModes wavePlate(int path, double fastAxis, double retardance) {
        requireAngle(retardance);
        return filter(path, fastAxis, Math.cos(retardance), Math.sin(retardance));
    }

    /** The rejected polarization adds to the absorption probability. */
    public OpticalModes polarizer(int path, double axis) {
        return filter(path, axis, 0, 0);
    }

    private OpticalModes filter(int path, double axis, double real, double imaginary) {
        requireAngle(axis);
        int v = firstMode(path);
        int h = v + 1;
        double c = Math.cos(axis);
        double s = Math.sin(axis);
        double alongRe = c * re[v] + s * re[h];
        double alongIm = c * im[v] + s * im[h];
        double acrossRe = c * re[h] - s * re[v];
        double acrossIm = c * im[h] - s * im[v];
        if (real == 0 && imaginary == 0) {
            // Different absorption events are distinguishable, so their probabilities add.
            absorbed += acrossRe * acrossRe + acrossIm * acrossIm;
        }
        double outRe = real * acrossRe - imaginary * acrossIm;
        double outIm = real * acrossIm + imaginary * acrossRe;
        re[v] = c * alongRe - s * outRe;
        im[v] = c * alongIm - s * outIm;
        re[h] = s * alongRe + c * outRe;
        im[h] = s * alongIm + c * outIm;
        return this;
    }

    /** {@code V = 2|⟨a|b⟩| / (|a|² + |b|²)} on a balanced recombination, and {@code D = √(1 − V²)}. */
    public double visibility(int first, int second) {
        if (first == second) {
            throw new IllegalArgumentException("Visibility needs two distinct paths");
        }
        int a = firstMode(first);
        int b = firstMode(second);
        double overlapRe = 0;
        double overlapIm = 0;
        double power = 0;
        for (int i = 0; i < 2; i++) {
            overlapRe += re[a + i] * re[b + i] + im[a + i] * im[b + i];
            overlapIm += re[a + i] * im[b + i] - im[a + i] * re[b + i];
            power += re[a + i] * re[a + i] + im[a + i] * im[a + i] + re[b + i] * re[b + i] + im[b + i] * im[b + i];
        }
        return power == 0 ? 0 : 2 * Math.hypot(overlapRe, overlapIm) / power;
    }

    public double power(int path) {
        int v = firstMode(path);
        int h = v + 1;
        return (re[v] * re[v] + im[v] * im[v]) + (re[h] * re[h] + im[h] * im[h]);
    }

    /** One probability per output path, then the absorption probability. */
    public double[] probabilities() {
        int paths = re.length / 2;
        double[] probabilities = new double[paths + 1];
        for (int path = 0; path < paths; path++) {
            probabilities[path] = power(path);
        }
        probabilities[paths] = absorbed;
        return probabilities;
    }

    private int firstMode(int path) {
        return 2 * Objects.checkIndex(path, re.length / 2);
    }

    private static void requireAngle(double angle) {
        if (!Double.isFinite(angle)) {
            throw new IllegalArgumentException("An angle must be finite, got " + angle);
        }
    }
}
