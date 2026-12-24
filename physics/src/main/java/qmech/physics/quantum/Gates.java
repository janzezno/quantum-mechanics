package qmech.physics.quantum;

import qmech.physics.math.Complex;
import qmech.physics.math.ComplexMatrix;

/** The standard single-qubit gates; angles in radians. */
public final class Gates {

    private static final double INV_SQRT2 = Math.sqrt(0.5);

    public static final Gate I = gate("I", Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.ONE);
    public static final Gate X = gate("X", Complex.ZERO, Complex.ONE, Complex.ONE, Complex.ZERO);
    public static final Gate Y = gate("Y", Complex.ZERO, new Complex(0, -1), Complex.I, Complex.ZERO);
    public static final Gate Z = gate("Z", Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.real(-1));
    public static final Gate H = gate("H", Complex.real(INV_SQRT2), Complex.real(INV_SQRT2), Complex.real(INV_SQRT2), Complex.real(-INV_SQRT2));
    public static final Gate S = gate("S", Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.I);
    public static final Gate T = gate("T", Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.polar(1, Math.PI / 4));

    private Gates() {
    }

    /** {@code exp(−iθX/2)}. */
    public static Gate rx(double theta) {
        Complex cos = Complex.real(Math.cos(theta / 2));
        Complex minusISin = new Complex(0, -Math.sin(theta / 2));
        return gate("Rx(" + theta + ")", cos, minusISin, minusISin, cos);
    }

    /** {@code exp(−iθY/2)}. */
    public static Gate ry(double theta) {
        double cos = Math.cos(theta / 2);
        double sin = Math.sin(theta / 2);
        return gate("Ry(" + theta + ")", Complex.real(cos), Complex.real(-sin), Complex.real(sin), Complex.real(cos));
    }

    /** {@code exp(−iθZ/2)}, equal to {@link #phase} up to a global phase. */
    public static Gate rz(double theta) {
        return gate("Rz(" + theta + ")", Complex.polar(1, -theta / 2), Complex.ZERO, Complex.ZERO, Complex.polar(1, theta / 2));
    }

    /** {@code diag(1, e^(iφ))}. */
    public static Gate phase(double phi) {
        return gate("P(" + phi + ")", Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.polar(1, phi));
    }

    private static Gate gate(String name, Complex u00, Complex u01, Complex u10, Complex u11) {
        return new Gate(name, ComplexMatrix.of(2, 2, u00, u01, u10, u11));
    }
}
