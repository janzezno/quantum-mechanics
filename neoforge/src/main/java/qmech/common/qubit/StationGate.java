package qmech.common.qubit;

import java.util.function.DoubleFunction;
import net.minecraft.network.chat.Component;
import qmech.common.QMLang;
import qmech.physics.quantum.Gate;
import qmech.physics.quantum.Gates;

/** The Gate Station's dial, starting on Hadamard so the first pass turns |0⟩ into |+⟩. */
public enum StationGate {
    H("H", QMLang.GATE_H, Gates.H),
    X("X", QMLang.GATE_X, Gates.X),
    Y("Y", QMLang.GATE_Y, Gates.Y),
    Z("Z", QMLang.GATE_Z, Gates.Z),
    S("S", QMLang.GATE_S, Gates.S),
    T("T", QMLang.GATE_T, Gates.T),
    RX("Rx", QMLang.GATE_RX, Gates::rx),
    RY("Ry", QMLang.GATE_RY, Gates::ry),
    RZ("Rz", QMLang.GATE_RZ, Gates::rz),
    PHASE("P", QMLang.GATE_PHASE, Gates::phase),
    I("I", QMLang.GATE_I, Gates.I);

    private final String symbol;
    private final QMLang hint;
    private final DoubleFunction<Gate> operation;
    private final boolean adjustable;

    StationGate(String symbol, QMLang hint, Gate fixed) {
        this(symbol, hint, angle -> fixed, false);
    }

    StationGate(String symbol, QMLang hint, DoubleFunction<Gate> operation) {
        this(symbol, hint, operation, true);
    }

    StationGate(String symbol, QMLang hint, DoubleFunction<Gate> operation, boolean adjustable) {
        this.symbol = symbol;
        this.hint = hint;
        this.operation = operation;
        this.adjustable = adjustable;
    }

    public String symbol() {
        return symbol;
    }

    public Component hint() {
        return hint.translate();
    }

    public boolean adjustable() {
        return adjustable;
    }

    public Gate operation(int degrees) {
        return operation.apply(Math.toRadians(degrees));
    }

    public static StationGate byId(int id) {
        StationGate[] gates = values();
        return id >= 0 && id < gates.length ? gates[id] : H;
    }

    public static StationGate bySymbol(String symbol) {
        for (StationGate gate : values()) {
            if (gate.symbol.equals(symbol)) {
                return gate;
            }
        }
        return H;
    }
}
