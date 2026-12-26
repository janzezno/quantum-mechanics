package qmech.physics.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ComplexMatrixTest {

    private static final double EPS = 1e-12;

    private static final ComplexMatrix A = ComplexMatrix.of(2, 2,
            new Complex(1, 2), new Complex(0, -1),
            new Complex(3, 0), new Complex(-2, 1));

    @Test
    void entriesAreRowMajor() {
        assertEquals(new Complex(0, -1), A.get(0, 1));
        assertEquals(new Complex(3, 0), A.get(1, 0));
        assertEquals(-2, A.re(1, 1));
        assertEquals(1, A.im(1, 1));
    }

    @Test
    void multiplicationMatchesDefinition() {
        ComplexMatrix b = ComplexMatrix.of(2, 1, Complex.ONE, Complex.I);
        // [(1+2i)·1 + (-i)·i, 3·1 + (-2+i)·i] = [2+2i, 2-2i]
        ComplexMatrix expected = ComplexMatrix.of(2, 1, new Complex(2, 2), new Complex(2, -2));
        assertTrue(expected.approxEquals(A.multiply(b), EPS));
    }

    @Test
    void identityIsNeutral() {
        assertTrue(A.approxEquals(ComplexMatrix.identity(2).multiply(A), EPS));
        assertTrue(A.approxEquals(A.multiply(ComplexMatrix.identity(2)), EPS));
    }

    @Test
    void adjointIsConjugateTranspose() {
        ComplexMatrix rect = ComplexMatrix.of(1, 2, new Complex(1, 1), new Complex(2, -3));
        ComplexMatrix adjoint = rect.adjoint();
        assertEquals(2, adjoint.rows());
        assertEquals(1, adjoint.cols());
        assertEquals(new Complex(1, -1), adjoint.get(0, 0));
        assertEquals(new Complex(2, 3), adjoint.get(1, 0));
    }

    @Test
    void conjugateKeepsTheShapeAndNegatesImaginaryParts() {
        ComplexMatrix rect = ComplexMatrix.of(1, 2, new Complex(1, 1), new Complex(2, -3));
        ComplexMatrix conjugate = rect.conjugate();
        assertEquals(1, conjugate.rows());
        assertEquals(2, conjugate.cols());
        assertEquals(new Complex(1, -1), conjugate.get(0, 0));
        assertEquals(new Complex(2, 3), conjugate.get(0, 1));
    }

    @Test
    void traceSumsTheDiagonal() {
        assertTrue(new Complex(-1, 3).approxEquals(A.trace(), EPS));
    }

    @Test
    void scaleMultipliesEveryEntry() {
        ComplexMatrix scaled = A.scale(Complex.I);
        assertTrue(new Complex(-2, 1).approxEquals(scaled.get(0, 0), EPS));
        assertTrue(new Complex(0, 3).approxEquals(scaled.get(1, 0), EPS));
    }

    @Test
    void recognizesUnitaryMatrices() {
        double s = Math.sqrt(0.5);
        ComplexMatrix hadamard = ComplexMatrix.of(2, 2, Complex.real(s), Complex.real(s), Complex.real(s), Complex.real(-s));
        ComplexMatrix phase = ComplexMatrix.of(2, 2, Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.polar(1, 0.7));
        assertTrue(hadamard.isUnitary(EPS));
        assertTrue(phase.isUnitary(EPS));
        assertTrue(hadamard.multiply(phase).isUnitary(EPS));
        assertFalse(A.isUnitary(EPS));
        assertFalse(ComplexMatrix.identity(2).scale(Complex.real(1.001)).isUnitary(1e-6));
        assertFalse(ComplexMatrix.of(1, 2, Complex.ONE, Complex.ZERO).isUnitary(EPS));
    }

    @Test
    void recognizesHermitianMatrices() {
        ComplexMatrix hermitian = ComplexMatrix.of(2, 2, Complex.real(2), new Complex(1, -1), new Complex(1, 1), Complex.real(-3));
        assertTrue(hermitian.isHermitian(EPS));
        assertFalse(A.isHermitian(EPS));
    }

    @Test
    void equalsComparesEntriesExactly() {
        ComplexMatrix same = ComplexMatrix.of(2, 2, new Complex(1, 2), new Complex(0, -1), new Complex(3, 0), new Complex(-2, 1));
        assertEquals(A, same);
        assertEquals(A.hashCode(), same.hashCode());
        assertFalse(A.equals(A.scale(Complex.real(1 + 1e-15))));
        assertFalse(ComplexMatrix.of(1, 2, Complex.ONE, Complex.ONE).equals(ComplexMatrix.of(2, 1, Complex.ONE, Complex.ONE)));
    }

    @Test
    void approxEqualsRequiresTheSameShape() {
        assertFalse(ComplexMatrix.identity(2).approxEquals(ComplexMatrix.identity(3), 1));
    }

    @Test
    void rejectsInvalidShapes() {
        assertThrows(IllegalArgumentException.class, () -> ComplexMatrix.of(2, 2, Complex.ONE));
        assertThrows(IllegalArgumentException.class, () -> ComplexMatrix.of(0, 0));
        assertThrows(IllegalArgumentException.class, () -> A.multiply(ComplexMatrix.identity(3)));
        assertThrows(IllegalArgumentException.class, () -> ComplexMatrix.of(1, 2, Complex.ONE, Complex.ONE).trace());
    }
}
