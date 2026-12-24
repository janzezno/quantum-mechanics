package qmech.physics.math;

/** An immutable complex number for API boundaries and gate definitions; hot loops keep primitive arrays. */
public record Complex(double re, double im) {

    public static final Complex ZERO = new Complex(0, 0);
    public static final Complex ONE = new Complex(1, 0);
    public static final Complex I = new Complex(0, 1);

    public static Complex real(double re) {
        return new Complex(re, 0);
    }

    public static Complex polar(double magnitude, double phase) {
        return new Complex(magnitude * Math.cos(phase), magnitude * Math.sin(phase));
    }

    public Complex add(Complex other) {
        return new Complex(re + other.re, im + other.im);
    }

    public Complex subtract(Complex other) {
        return new Complex(re - other.re, im - other.im);
    }

    public Complex multiply(Complex other) {
        return new Complex(re * other.re - im * other.im, re * other.im + im * other.re);
    }

    public Complex scale(double factor) {
        return new Complex(re * factor, im * factor);
    }

    public Complex conjugate() {
        return new Complex(re, -im);
    }

    public double abs2() {
        return re * re + im * im;
    }

    public double abs() {
        return Math.hypot(re, im);
    }

    /** In {@code (−π, π]}. */
    public double arg() {
        return Math.atan2(im, re);
    }

    /** {@link #equals} compares doubles exactly and tells 0.0 from −0.0. */
    public boolean approxEquals(Complex other, double tolerance) {
        return Math.abs(re - other.re) <= tolerance && Math.abs(im - other.im) <= tolerance;
    }

    @Override
    public String toString() {
        return im < 0 ? re + " - " + (-im) + "i" : re + " + " + im + "i";
    }
}
