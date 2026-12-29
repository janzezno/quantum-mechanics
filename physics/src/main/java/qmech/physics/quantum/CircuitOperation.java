package qmech.physics.quantum;

import java.util.List;

/**
 * One gate on its qubits, controls first and the target last. The angle is in whole degrees, kept in [0, 360): a full
 * turn only changes the global phase. Gates without an angle have 0.
 */
public record CircuitOperation(CircuitGate gate, List<Integer> qubits, int degrees) {

    public CircuitOperation {
        qubits = List.copyOf(qubits);
        if (qubits.size() != gate.qubitCount()) {
            throw new IllegalArgumentException(gate.symbol() + " acts on " + gate.qubitCount() + " qubits, got " + qubits);
        }
        if (qubits.stream().distinct().count() != qubits.size()) {
            throw new IllegalArgumentException(gate.symbol() + " needs different qubits, got " + qubits);
        }
        for (int qubit : qubits) {
            if (qubit < 0) {
                throw new IllegalArgumentException("Qubit numbers start at 0, got " + qubit);
            }
        }
        if (!gate.hasAngle() && degrees != 0) {
            throw new IllegalArgumentException(gate.symbol() + " takes no angle, got " + degrees);
        }
        degrees = Math.floorMod(degrees, 360);
    }

    public static CircuitOperation of(CircuitGate gate, Integer... qubits) {
        return new CircuitOperation(gate, List.of(qubits), 0);
    }

    public static CircuitOperation rotation(CircuitGate gate, int degrees, int qubit) {
        return new CircuitOperation(gate, List.of(qubit), degrees);
    }

    void applyTo(StateVector state) {
        if (gate == CircuitGate.SWAP) {
            state.swap(qubits.get(0), qubits.get(1));
        } else {
            state.applyControlled(targetGate(), controls(), target());
        }
    }

    void applyTo(DensityMatrix state) {
        if (gate == CircuitGate.SWAP) {
            state.swap(qubits.get(0), qubits.get(1));
        } else {
            state.applyControlled(targetGate(), controls(), target());
        }
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder(gate.symbol());
        if (gate.hasAngle()) {
            text.append('(').append(degrees).append(')');
        }
        for (int qubit : qubits) {
            text.append(' ').append(qubit);
        }
        return text.toString();
    }

    private int target() {
        return qubits.getLast();
    }

    private int[] controls() {
        return qubits.stream().limit(qubits.size() - 1L).mapToInt(Integer::intValue).toArray();
    }

    private Gate targetGate() {
        double radians = Math.toRadians(degrees);
        return switch (gate) {
            case I -> Gates.I;
            case X, CNOT, TOFFOLI -> Gates.X;
            case Y -> Gates.Y;
            case Z, CZ -> Gates.Z;
            case H -> Gates.H;
            case S -> Gates.S;
            case T -> Gates.T;
            case RX -> Gates.rx(radians);
            case RY -> Gates.ry(radians);
            case RZ -> Gates.rz(radians);
            case PHASE -> Gates.phase(radians);
            case SWAP -> throw new IllegalStateException("SWAP has no single target");
        };
    }
}
