package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import qmech.physics.math.Complex;
import qmech.physics.math.ComplexMatrix;

class GatesTest {

    private static final double EPS = 1e-12;
    private static final ComplexMatrix IDENTITY = ComplexMatrix.identity(2);
    private static final ComplexMatrix MINUS_IDENTITY = IDENTITY.scale(Complex.real(-1));

    @Test
    void everyGateIsUnitary() {
        List<Gate> gates = List.of(Gates.I, Gates.X, Gates.Y, Gates.Z, Gates.H, Gates.S, Gates.T,
                Gates.rx(0.3), Gates.ry(-1.7), Gates.rz(2.9), Gates.phase(0.42));
        for (Gate gate : gates) {
            assertTrue(gate.matrix().isUnitary(EPS), () -> gate + " is not unitary");
        }
    }

    @Test
    void selfInverseGatesSquareToIdentity() {
        for (Gate gate : List.of(Gates.X, Gates.Y, Gates.Z, Gates.H)) {
            assertMatrix(IDENTITY, product(gate, gate), gate + "²");
        }
    }

    @Test
    void phaseGatesBuildUpToZ() {
        assertMatrix(Gates.S.matrix(), product(Gates.T, Gates.T), "T²");
        assertMatrix(Gates.Z.matrix(), product(Gates.S, Gates.S), "S²");
        assertMatrix(Gates.S.matrix(), Gates.phase(Math.PI / 2).matrix(), "phase(π/2)");
    }

    @Test
    void hadamardSwapsXAndZ() {
        assertMatrix(Gates.Z.matrix(), product(Gates.H, Gates.X, Gates.H), "HXH");
        assertMatrix(Gates.X.matrix(), product(Gates.H, Gates.Z, Gates.H), "HZH");
    }

    @Test
    void paulisMultiplyCyclically() {
        // XY = iZ
        assertMatrix(Gates.Z.matrix().scale(Complex.I), product(Gates.X, Gates.Y), "XY");
    }

    @Test
    void rotationsByPiArePaulisUpToPhase() {
        // R_n(π) = -i·σ_n
        Complex minusI = new Complex(0, -1);
        assertMatrix(Gates.X.matrix().scale(minusI), Gates.rx(Math.PI).matrix(), "Rx(π)");
        assertMatrix(Gates.Y.matrix().scale(minusI), Gates.ry(Math.PI).matrix(), "Ry(π)");
        assertMatrix(Gates.Z.matrix().scale(minusI), Gates.rz(Math.PI).matrix(), "Rz(π)");
    }

    @Test
    void fullTurnIsMinusIdentity() {
        assertMatrix(MINUS_IDENTITY, Gates.rx(2 * Math.PI).matrix(), "Rx(2π)");
        assertMatrix(MINUS_IDENTITY, Gates.ry(2 * Math.PI).matrix(), "Ry(2π)");
        assertMatrix(MINUS_IDENTITY, Gates.rz(2 * Math.PI).matrix(), "Rz(2π)");
    }

    @Test
    void rotationsAddUp() {
        assertMatrix(Gates.ry(1.1).matrix(), product(Gates.ry(0.4), Gates.ry(0.7)), "Ry(0.4)Ry(0.7)");
    }

    @Test
    void adjointInvertsAGate() {
        for (Gate gate : List.of(Gates.S, Gates.T, Gates.rx(0.8), Gates.phase(-2.2))) {
            assertMatrix(IDENTITY, gate.matrix().multiply(gate.adjoint().matrix()), gate + "·" + gate.adjoint());
        }
        assertEquals("S†", Gates.S.adjoint().name());
    }

    @Test
    void rejectsNonUnitaryMatrices() {
        ComplexMatrix projector = ComplexMatrix.of(2, 2, Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.ZERO);
        assertThrows(IllegalArgumentException.class, () -> new Gate("P0", projector));
        assertThrows(IllegalArgumentException.class, () -> new Gate("I3", ComplexMatrix.identity(3)));
    }

    private static ComplexMatrix product(Gate... gates) {
        ComplexMatrix result = IDENTITY;
        for (Gate gate : gates) {
            result = result.multiply(gate.matrix());
        }
        return result;
    }

    private static void assertMatrix(ComplexMatrix expected, ComplexMatrix actual, String what) {
        assertTrue(expected.approxEquals(actual, EPS), () -> what + ": expected " + expected + " but was " + actual);
    }
}
