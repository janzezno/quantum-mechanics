package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import qmech.physics.math.Complex;

class CircuitTest {

    private static final double EPS = 1e-12;
    private static final Circuit BELL = Circuit.of(2, CircuitOperation.of(CircuitGate.H, 0), CircuitOperation.of(CircuitGate.CNOT, 0, 1));

    @Test
    void aBellCircuitGivesOnlyEqualBits() {
        StateVector state = BELL.run();
        StateVectorTest.assertState(StateVector.of(Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.ONE), state, "bell");
        var random = new SplittableRandom(141);
        for (int i = 0; i < 200; i++) {
            int bits = state.copy().measureAll(random);
            assertTrue(bits == 0b00 || bits == 0b11);
        }
    }

    @ParameterizedTest
    @EnumSource(CircuitGate.class)
    void everyGateMatchesItsDenseOperator(CircuitGate gate) {
        var random = new SplittableRandom(142);
        for (int i = 0; i < 20; i++) {
            StateVector start = StateVectorTest.randomState(4, random);
            CircuitOperation operation = randomOperation(gate, 4, random);
            StateVector actual = Circuit.of(4, operation).applyTo(start.copy());
            StateVectorTest.assertState(dense(start, operation), actual, operation.toString());
        }
    }

    @Test
    void aDensityMatrixRunsTheSameCircuit() {
        var random = new SplittableRandom(143);
        for (int i = 0; i < 20; i++) {
            Circuit circuit = randomCircuit(4, 25, random);
            StateVector start = StateVectorTest.randomState(4, random);
            DensityMatrix mixed = circuit.applyTo(DensityMatrix.of(start));
            assertTrue(DensityMatrix.of(circuit.applyTo(start)).approxEquals(mixed, EPS), circuit::toString);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void oneGroverStepFindsAnyOfFourItems(int marked) {
        // X on the qubits where the marked index has a 0 turns CZ, which flips |11⟩, into a flip of the marked state.
        StringBuilder flips = new StringBuilder();
        for (int qubit = 0; qubit < 2; qubit++) {
            if ((marked >> qubit & 1) == 0) {
                flips.append("; x ").append(qubit);
            }
        }
        Circuit grover = Circuit.parse("qubits 2; h 0; h 1" + flips + "; cz 0 1" + flips + "; h 0; h 1; x 0; x 1; cz 0 1; x 0; x 1; h 0; h 1");
        assertEquals(1, grover.run().probability(marked), EPS);
    }

    @Test
    void layersRunIndependentGatesTogether() {
        Circuit circuit = Circuit.parse("qubits 3; h 0; h 1; cx 0 1; x 2; t 2; cx 1 2; z 0");
        assertEquals(List.of("[h 0, h 1, x 2]", "[cx 0 1, t 2]", "[cx 1 2, z 0]"), circuit.layers().stream().map(List::toString).toList());
        assertEquals(3, circuit.depth());
        assertEquals(0, Circuit.of(3).depth());
    }

    @Test
    void runningLayerByLayerGivesTheSameState() {
        var random = new SplittableRandom(144);
        for (int i = 0; i < 50; i++) {
            Circuit circuit = randomCircuit(5, 40, random);
            List<CircuitOperation> layered = new ArrayList<>();
            for (List<CircuitOperation> layer : circuit.layers()) {
                List<Integer> used = layer.stream().flatMap(operation -> operation.qubits().stream()).toList();
                assertEquals(used.size(), used.stream().distinct().count(), layer::toString);
                layered.addAll(layer);
            }
            assertEquals(circuit.operations().size(), layered.size());
            StateVectorTest.assertState(circuit.run(), new Circuit(5, layered).run(), circuit.toString());
        }
    }

    @Test
    void textRoundTrips() {
        assertEquals("qubits 2; h 0; cx 0 1", BELL.toString());
        assertEquals(BELL, Circuit.parse("  qubits  2 ;h 0;\n cx  0 1 "));
        assertEquals(Circuit.of(1), Circuit.parse("qubits 1"));
        var random = new SplittableRandom(145);
        for (int qubits = 3; qubits <= Circuit.MAX_QUBITS; qubits++) {
            Circuit circuit = randomCircuit(qubits, 60, random);
            assertEquals(circuit, Circuit.parse(circuit.toString()));
        }
    }

    @Test
    void savedGateNamesNeverChange() {
        String saved = "qubits 3; id 0; x 0; y 0; z 0; h 0; s 0; t 0; rx(15) 0; ry(30) 0; rz(45) 0; p(60) 0; cx 0 1; cz 0 1; swap 0 1; ccx 0 1 2";
        Circuit circuit = Circuit.parse(saved);
        assertEquals(List.of(CircuitGate.values()), circuit.operations().stream().map(CircuitOperation::gate).toList());
        assertEquals(saved, circuit.toString());
    }

    @Test
    void anglesWrapAtAFullTurn() {
        assertEquals("rx(270) 0", CircuitOperation.rotation(CircuitGate.RX, -90, 0).toString());
        assertEquals(Circuit.parse("qubits 1; p(0) 0"), Circuit.parse("qubits 1; p(360) 0"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "h 0", "qubits", "qubits 0", "qubits 21", "qubits -1", "qubits 99999999999", "qubits 2;", "qubits 2; h 0;; h 1",
            "qubits 2; h", "qubits 2; H 0", "qubits 2; foo 0", "qubits 2; h 2", "qubits 2; h -1", "qubits 2; h 0 1", "qubits 2; h0",
            "qubits 2; cx 0", "qubits 2; cx 1 1", "qubits 2; h(90) 0", "qubits 2; h(0) 0", "qubits 2; rx 0", "qubits 2; rx() 0",
            "qubits 2; rx(1.5) 0", "qubits 2; rx(99999999999) 0", "qubits 2; h 99999999999"})
    void malformedTextIsRejected(String text) {
        assertThrows(IllegalArgumentException.class, () -> Circuit.parse(text));
    }

    @Test
    void sizesAreLimited() {
        List<CircuitOperation> full = Collections.nCopies(Circuit.MAX_OPERATIONS, CircuitOperation.of(CircuitGate.X, 0));
        assertEquals(Circuit.MAX_OPERATIONS, new Circuit(1, full).depth());
        assertThrows(IllegalArgumentException.class, () -> Circuit.parse(new Circuit(1, full) + "; x 0"));
        assertThrows(IllegalArgumentException.class, () -> BELL.applyTo(StateVector.zero(3)));
        assertThrows(IllegalArgumentException.class, () -> BELL.applyTo(DensityMatrix.of(StateVector.zero(1))));
        assertThrows(IllegalArgumentException.class, () -> new CircuitOperation(CircuitGate.H, List.of(0), 90));
    }

    private static StateVector dense(StateVector state, CircuitOperation operation) {
        List<Integer> q = operation.qubits();
        double radians = Math.toRadians(operation.degrees());
        return switch (operation.gate()) {
            case I -> state;
            case X -> single(state, Gates.X, q);
            case Y -> single(state, Gates.Y, q);
            case Z -> single(state, Gates.Z, q);
            case H -> single(state, Gates.H, q);
            case S -> single(state, Gates.S, q);
            case T -> single(state, Gates.T, q);
            case RX -> single(state, Gates.rx(radians), q);
            case RY -> single(state, Gates.ry(radians), q);
            case RZ -> single(state, Gates.rz(radians), q);
            case PHASE -> single(state, Gates.phase(radians), q);
            case CNOT -> controlled(state, Gates.X, q.get(1), q.get(0));
            case CZ -> controlled(state, Gates.Z, q.get(1), q.get(0));
            // SWAP is three CNOTs with alternating direction.
            case SWAP -> controlled(controlled(controlled(state, Gates.X, q.get(1), q.get(0)), Gates.X, q.get(0), q.get(1)),
                    Gates.X, q.get(1), q.get(0));
            case TOFFOLI -> controlled(state, Gates.X, q.get(2), q.get(0), q.get(1));
        };
    }

    private static StateVector single(StateVector state, Gate gate, List<Integer> qubits) {
        return controlled(state, gate, qubits.get(0));
    }

    private static StateVector controlled(StateVector state, Gate gate, int target, int... controls) {
        return DenseReference.applyControlled(state, gate, controls, target);
    }

    private static Circuit randomCircuit(int qubits, int gates, RandomGenerator random) {
        List<CircuitOperation> operations = new ArrayList<>();
        for (int i = 0; i < gates; i++) {
            operations.add(randomOperation(CircuitGate.values()[random.nextInt(CircuitGate.values().length)], qubits, random));
        }
        return new Circuit(qubits, operations);
    }

    private static CircuitOperation randomOperation(CircuitGate gate, int qubits, RandomGenerator random) {
        List<Integer> chosen = random.ints(0, qubits).distinct().limit(gate.qubitCount()).boxed().toList();
        return new CircuitOperation(gate, chosen, gate.hasAngle() ? random.nextInt(360) : 0);
    }
}
