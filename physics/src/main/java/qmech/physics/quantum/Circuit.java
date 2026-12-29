package qmech.physics.quantum;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An immutable list of gates on numbered qubits, run in order. {@link #toString} writes it as text such as
 * {@code qubits 2; h 0; cx 0 1}, with angles in degrees ({@code rx(90) 0}), and {@link #parse} reads it back.
 */
public record Circuit(int qubitCount, List<CircuitOperation> operations) {

    public static final int MAX_QUBITS = 20;
    public static final int MAX_OPERATIONS = 1024;

    private static final Pattern HEADER = Pattern.compile("qubits\\s+(\\d{1,2})");
    private static final Pattern OPERATION = Pattern.compile("([a-z]+)(?:\\s*\\(\\s*(-?\\d{1,3})\\s*\\))?((?:\\s+\\d{1,2})+)");

    public Circuit {
        operations = List.copyOf(operations);
        if (qubitCount < 1 || qubitCount > MAX_QUBITS) {
            throw new IllegalArgumentException("A circuit has 1 to " + MAX_QUBITS + " qubits, got " + qubitCount);
        }
        if (operations.size() > MAX_OPERATIONS) {
            throw new IllegalArgumentException("A circuit has at most " + MAX_OPERATIONS + " gates, got " + operations.size());
        }
        for (CircuitOperation operation : operations) {
            if (Collections.max(operation.qubits()) >= qubitCount) {
                throw new IllegalArgumentException("\"" + operation + "\" is outside a " + qubitCount + "-qubit circuit");
            }
        }
    }

    public static Circuit of(int qubitCount, CircuitOperation... operations) {
        return new Circuit(qubitCount, List.of(operations));
    }

    /** Throws {@link IllegalArgumentException} for text that isn't a valid circuit. */
    public static Circuit parse(String text) {
        String[] statements = text.split(";", -1);
        Matcher header = HEADER.matcher(statements[0].strip());
        if (!header.matches()) {
            throw new IllegalArgumentException("A circuit starts with \"qubits n\", got \"" + statements[0].strip() + "\"");
        }
        List<CircuitOperation> operations = new ArrayList<>();
        for (int i = 1; i < statements.length; i++) {
            operations.add(parseOperation(statements[i].strip()));
        }
        return new Circuit(Integer.parseInt(header.group(1)), operations);
    }

    /** The state the circuit makes from {@code |0…0⟩}. */
    public StateVector run() {
        return applyTo(StateVector.zero(qubitCount));
    }

    /** Runs the circuit on {@code state} in place. */
    public StateVector applyTo(StateVector state) {
        requireSize(state.qubitCount());
        for (CircuitOperation operation : operations) {
            operation.applyTo(state);
        }
        return state;
    }

    /** Runs the circuit on {@code state} in place. */
    public DensityMatrix applyTo(DensityMatrix state) {
        requireSize(state.qubitCount());
        for (CircuitOperation operation : operations) {
            operation.applyTo(state);
        }
        return state;
    }

    /** The gates grouped into steps, each as early as its qubits allow. The gates of one step can run at once. */
    public List<List<CircuitOperation>> layers() {
        List<List<CircuitOperation>> layers = new ArrayList<>();
        int[] nextFree = new int[qubitCount];
        for (CircuitOperation operation : operations) {
            int layer = 0;
            for (int qubit : operation.qubits()) {
                layer = Math.max(layer, nextFree[qubit]);
            }
            for (int qubit : operation.qubits()) {
                nextFree[qubit] = layer + 1;
            }
            if (layer == layers.size()) {
                layers.add(new ArrayList<>());
            }
            layers.get(layer).add(operation);
        }
        return layers;
    }

    /** The number of {@link #layers}, which sets how long the qubits must stay coherent. */
    public int depth() {
        return layers().size();
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder("qubits ").append(qubitCount);
        for (CircuitOperation operation : operations) {
            text.append("; ").append(operation);
        }
        return text.toString();
    }

    private static CircuitOperation parseOperation(String text) {
        Matcher matcher = OPERATION.matcher(text);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Not a gate: \"" + text + "\"");
        }
        CircuitGate gate = CircuitGate.fromSymbol(matcher.group(1));
        String angle = matcher.group(2);
        if (gate.hasAngle() != (angle != null)) {
            throw new IllegalArgumentException(gate.symbol() + (gate.hasAngle() ? " needs an angle" : " takes no angle") + ": \"" + text + "\"");
        }
        List<Integer> qubits = Arrays.stream(matcher.group(3).strip().split("\\s+")).map(Integer::valueOf).toList();
        return new CircuitOperation(gate, qubits, angle == null ? 0 : Integer.parseInt(angle));
    }

    private void requireSize(int registerQubits) {
        if (registerQubits != qubitCount) {
            throw new IllegalArgumentException("A " + qubitCount + "-qubit circuit can't run on " + registerQubits + " qubits");
        }
    }
}
