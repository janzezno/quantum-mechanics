package qmech.physics.quantum;

import java.util.random.RandomGenerator;
import qmech.physics.math.Complex;
import qmech.physics.math.ComplexMatrix;

/**
 * One qubit as a point in the Bloch ball, {@code ρ = (I + x·X + y·Y + z·Z) / 2}. Pure states lie on the sphere, mixed
 * ones inside it; each component is the expectation value of its Pauli operator.
 */
public record BlochVector(double x, double y, double z) {

    /** Slack for rounding in the density-matrix checks. */
    public static final double TOLERANCE = 1e-9;

    public static final BlochVector MIXED = new BlochVector(0, 0, 0);

    public BlochVector {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Bloch vector components must be finite: (" + x + ", " + y + ", " + z + ")");
        }
        if (Math.sqrt(x * x + y * y + z * z) > 1 + TOLERANCE) {
            throw new IllegalArgumentException("A Bloch vector lies in the unit ball, but (" + x + ", " + y + ", " + z + ") does not");
        }
    }

    /** {@code x = 2·Re ρ₁₀}, {@code y = 2·Im ρ₁₀}, {@code z = ρ₀₀ − ρ₁₁}. */
    public static BlochVector fromDensityMatrix(ComplexMatrix rho) {
        if (rho.rows() != 2 || rho.cols() != 2) {
            throw new IllegalArgumentException("A single-qubit density matrix is 2×2, got " + rho.rows() + "×" + rho.cols());
        }
        if (!rho.isHermitian(TOLERANCE)) {
            throw new IllegalArgumentException("A density matrix is Hermitian, but " + rho + " is not");
        }
        if (Math.abs(rho.trace().re() - 1) > TOLERANCE) {
            throw new IllegalArgumentException("A density matrix has trace 1, but " + rho + " has trace " + rho.trace());
        }
        // Positive semi-definiteness is the same as length ≤ 1, which the constructor checks.
        return new BlochVector(2 * rho.re(1, 0), 2 * rho.im(1, 0), rho.re(0, 0) - rho.re(1, 1));
    }

    /**
     * Single-qubit tomography from X, Y and Z counts. Means that sampling noise puts outside the ball are pulled back onto
     * the surface in the same direction; shorter vectors keep their length, so mixed states stay visible.
     */
    public static BlochVector fromMeasurements(long xZeros, long xOnes, long yZeros, long yOnes, long zZeros, long zOnes) {
        double x = mean(xZeros, xOnes);
        double y = mean(yZeros, yOnes);
        double z = mean(zZeros, zOnes);
        double scale = Math.max(1, Math.sqrt(x * x + y * y + z * z));
        return new BlochVector(x / scale, y / scale, z / scale);
    }

    private static double mean(long zeros, long ones) {
        if (zeros < 0 || ones < 0 || (zeros == 0 && ones == 0)) {
            throw new IllegalArgumentException("Expected measurements on every axis, got " + zeros + " zeros and " + ones + " ones");
        }
        return (zeros - ones) / ((double) zeros + ones);
    }

    public ComplexMatrix toDensityMatrix() {
        return ComplexMatrix.of(2, 2,
                Complex.real((1 + z) / 2), new Complex(x / 2, -y / 2),
                new Complex(x / 2, y / 2), Complex.real((1 - z) / 2));
    }

    public double length() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    /**
     * {@code ρ → UρU†}, divided by its trace: rounding left in a gate that passes the unitarity check would otherwise creep
     * a qubit sent through millions of gates toward purity, or out of the ball.
     */
    public BlochVector apply(Gate gate) {
        ComplexMatrix u = gate.matrix();
        ComplexMatrix rho = u.multiply(toDensityMatrix()).multiply(u.adjoint());
        double trace = rho.re(0, 0) + rho.re(1, 1);
        return new BlochVector(2 * rho.re(1, 0) / trace, 2 * rho.im(1, 0) / trace, (rho.re(0, 0) - rho.re(1, 1)) / trace);
    }

    /** Born probability: {@code (1 ± r·n)/2} for outcome 0 or 1, with {@code n} the basis axis. */
    public double probability(MeasurementBasis basis, int outcome) {
        BlochVector eigenstate = basis.eigenstate(outcome);
        double projection = x * eigenstate.x + y * eigenstate.y + z * eigenstate.z;
        return Math.clamp((1 + projection) / 2, 0.0, 1.0);
    }

    /** Born probability along any axis, as a Stern–Gerlach magnet measures; {@code axis} is the eigenstate of outcome 0. */
    public double probabilityAlong(BlochVector axis, int outcome) {
        if (Math.abs(axis.length() - 1) > TOLERANCE) {
            throw new IllegalArgumentException("A measurement axis is a unit vector, but " + axis + " has length " + axis.length());
        }
        double projection = x * axis.x + y * axis.y + z * axis.z;
        double sign = switch (outcome) {
            case 0 -> 1;
            case 1 -> -1;
            default -> throw new IllegalArgumentException("A qubit measurement has outcome 0 or 1, not " + outcome);
        };
        return Math.clamp((1 + sign * projection) / 2, 0.0, 1.0);
    }

    /** Draws an outcome by the Born rule and returns it with the collapsed state. */
    public QubitMeasurement measure(MeasurementBasis basis, RandomGenerator random) {
        // An outcome of probability zero is never drawn: nextDouble() < 0 never holds, nextDouble() < 1 always does.
        int outcome = random.nextDouble() < probability(basis, 0) ? 0 : 1;
        return new QubitMeasurement(outcome, basis.eigenstate(outcome));
    }
}
