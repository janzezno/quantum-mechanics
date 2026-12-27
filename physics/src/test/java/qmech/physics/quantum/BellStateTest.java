package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import qmech.physics.math.Complex;

class BellStateTest {

    private static final double EPS = 1e-12;

    @Test
    void amplitudesAreTheFourBellStates() {
        // Index = 2·q1 + q0, so |01⟩ is index 1.
        StateVectorTest.assertState(StateVector.of(Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.ONE), BellState.PHI_PLUS.vector(), "Φ+");
        StateVectorTest.assertState(StateVector.of(Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.real(-1)), BellState.PHI_MINUS.vector(), "Φ−");
        StateVectorTest.assertState(StateVector.of(Complex.ZERO, Complex.ONE, Complex.ONE, Complex.ZERO), BellState.PSI_PLUS.vector(), "Ψ+");
        StateVectorTest.assertState(StateVector.of(Complex.ZERO, Complex.ONE, Complex.real(-1), Complex.ZERO), BellState.PSI_MINUS.vector(), "Ψ−");
    }

    @Test
    void theFourAreOrthonormal() {
        for (BellState a : BellState.values()) {
            for (BellState b : BellState.values()) {
                double overlap = a.vector().innerProduct(b.vector()).abs();
                assertEquals(a == b ? 1 : 0, overlap, EPS, a + " · " + b);
            }
        }
    }

    @Test
    void hadamardAndCnotMakeEachFromItsBasisState() {
        for (BellState bell : BellState.values()) {
            StateVector made = StateVector.basis(2, bell.basisIndex()).apply(Gates.H, 0).cnot(0, 1);
            assertEquals(1, made.innerProduct(bell.vector()).abs(), EPS, bell.name());
        }
    }

    @Test
    void theReverseCircuitIsABellMeasurement() {
        for (BellState bell : BellState.values()) {
            StateVector undone = bell.vector().cnot(0, 1).apply(Gates.H, 0);
            assertEquals(1, undone.probability(bell.basisIndex()), EPS, bell.name());
            assertEquals(bell, BellState.fromBasisIndex(bell.basisIndex()));
        }
        assertThrows(IndexOutOfBoundsException.class, () -> BellState.fromBasisIndex(4));
    }

    @Test
    void wernerNoiseAddsWhiteNoiseToEachBellState() {
        for (BellState bell : BellState.values()) {
            assertEquals(1, bell.werner(1).fidelity(bell.vector()), EPS);
            assertEquals(0.25, bell.werner(0).purity(), EPS);
            DensityMatrix noisy = bell.werner(0.6);
            for (BellState other : BellState.values()) {
                assertEquals(bell == other ? 0.7 : 0.1, noisy.fidelity(other.vector()), EPS);
            }
            assertEquals(0.52, noisy.purity(), EPS);
        }
    }

    @Test
    void visibilityIsAProbability() {
        for (double invalid : new double[]{-0.01, 1.01, Double.NaN}) {
            assertThrows(IllegalArgumentException.class, () -> BellState.PSI_MINUS.werner(invalid));
        }
    }

    @Test
    void eachHalfOfABellStateIsMaximallyMixed() {
        for (BellState bell : BellState.values()) {
            for (int qubit = 0; qubit < 2; qubit++) {
                assertEquals(0, bell.vector().blochVector(qubit).length(), EPS, bell + " qubit " + qubit);
            }
        }
    }
}
