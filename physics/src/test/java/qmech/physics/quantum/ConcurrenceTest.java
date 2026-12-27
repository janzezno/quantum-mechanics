package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import qmech.physics.math.Complex;

class ConcurrenceTest {

    private static final double EPS = 1e-12;

    @Test
    void onlyPairsHaveTwoQubitConcurrence() {
        assertThrows(IllegalArgumentException.class, () -> Concurrence.of(DensityMatrix.of(StateVector.zero(1))));
        assertThrows(IllegalArgumentException.class, () -> Concurrence.of(DensityMatrix.of(StateVector.zero(3))));
    }

    @Test
    void pureStatesAgreeWithTwiceTheAbsoluteDeterminant() {
        var random = new SplittableRandom(106);
        for (int i = 0; i < 100; i++) {
            StateVector psi = StateVectorTest.randomState(2, random);
            Complex ad = psi.amplitude(0).multiply(psi.amplitude(3));
            Complex bc = psi.amplitude(1).multiply(psi.amplitude(2));
            assertEquals(2 * ad.subtract(bc).abs(), Concurrence.of(DensityMatrix.of(psi)), EPS);
        }
    }

    @Test
    void aMixtureOfNonorthogonalProductsIsSeparable() {
        DensityMatrix a = DensityMatrix.of(StateVector.zero(2));
        DensityMatrix b = a.copy().apply(Gates.H, 0).apply(Gates.H, 1).apply(Gates.S, 1);
        assertEquals(0, Concurrence.of(DensityMatrix.mixture(0.35, a, b)), EPS);
    }

    @Test
    void wernerStatesBecomeEntangledAboveOneThirdVisibility() {
        for (BellState bell : BellState.values()) {
            for (double v : new double[]{0, 0.2, 1.0 / 3, 0.334, 0.5, 0.9, 1}) {
                DensityMatrix rho = bell.werner(v);
                double expected = Math.max(0, (3 * v - 1) / 2);
                assertEquals(expected, Concurrence.of(rho), EPS);
                rho.apply(Gates.rx(0.9), 1).apply(Gates.ry(-0.2), 0).apply(Gates.T, 0);
                assertEquals(expected, Concurrence.of(rho), EPS);
            }
        }
    }

    @Test
    void aWStateRetainsPairEntanglementWhereAGhzStateLosesIt() {
        StateVector w = StateVector.of(Complex.ZERO, Complex.ONE, Complex.ONE, Complex.ZERO, Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.ZERO);
        StateVector ghz = StateVector.zero(3).apply(Gates.H, 0).cnot(0, 1).cnot(0, 2);
        assertEquals(2.0 / 3, Concurrence.of(DensityMatrix.of(w).reducedState(2, 0)), EPS);
        assertEquals(0, Concurrence.of(DensityMatrix.of(ghz).reducedState(2, 0)), EPS);
    }

    @Test
    void relaxationOnOneHalfOfAPairReducesConcurrenceByTheSurvivingAmplitude() {
        DensityMatrix rho = DensityMatrix.of(BellState.PHI_PLUS.vector());
        rho.decohere(0, new Decoherence(1, 2, 1), 1.4);
        assertEquals(Math.exp(-0.7), Concurrence.of(rho), EPS);
    }

    @Test
    void localGatesPreserveEntanglementOfAnAsymmetricMixedPair() {
        // The odd-parity populations are 0.1 and 0.2, and the even-parity coherence is 0.35.
        DensityMatrix odd = DensityMatrix.mixture(1.0 / 3, DensityMatrix.of(StateVector.basis(2, 1)), DensityMatrix.of(StateVector.basis(2, 2)));
        DensityMatrix rho = DensityMatrix.mixture(0.7, DensityMatrix.of(BellState.PHI_PLUS.vector()), odd);
        rho.apply(Gates.ry(0.6), 0).apply(Gates.S, 0).apply(Gates.rx(-1.3), 1).apply(Gates.T, 1);
        assertEquals(0.7 - 2 * Math.sqrt(0.02), Concurrence.of(rho), EPS);
    }
}
