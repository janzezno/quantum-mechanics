package qmech.physics.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ComplexTest {

    private static final double EPS = 1e-12;

    @Test
    void iSquaredIsMinusOne() {
        assertApprox(Complex.real(-1), Complex.I.multiply(Complex.I));
    }

    @Test
    void multiplicationMatchesDefinition() {
        // (1 + 2i)(3 - i) = 3 - i + 6i - 2i² = 5 + 5i
        assertApprox(new Complex(5, 5), new Complex(1, 2).multiply(new Complex(3, -1)));
    }

    @Test
    void conjugateProductIsSquaredModulus() {
        Complex z = new Complex(3, 4);
        assertEquals(25, z.abs2(), EPS);
        assertEquals(5, z.abs(), EPS);
        assertApprox(Complex.real(25), z.multiply(z.conjugate()));
    }

    @Test
    void polarRoundTrip() {
        Complex z = Complex.polar(2, Math.PI / 3);
        assertEquals(2, z.abs(), EPS);
        assertEquals(Math.PI / 3, z.arg(), EPS);
    }

    @Test
    void multiplyingPolarFormsAddsPhases() {
        Complex product = Complex.polar(1, 0.4).multiply(Complex.polar(1, 0.5));
        assertApprox(Complex.polar(1, 0.9), product);
    }

    @Test
    void addSubtractScale() {
        Complex a = new Complex(1.5, -2);
        Complex b = new Complex(-0.5, 4);
        assertApprox(new Complex(1, 2), a.add(b));
        assertApprox(new Complex(2, -6), a.subtract(b));
        assertApprox(new Complex(3, -4), a.scale(2));
    }

    private static void assertApprox(Complex expected, Complex actual) {
        assertTrue(expected.approxEquals(actual, EPS), () -> "expected " + expected + " but was " + actual);
    }
}
