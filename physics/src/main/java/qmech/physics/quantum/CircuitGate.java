package qmech.physics.quantum;

/** The gates a {@link Circuit} can hold, with their OpenQASM names. */
public enum CircuitGate {
    I("id", 1),
    X("x", 1),
    Y("y", 1),
    Z("z", 1),
    H("h", 1),
    S("s", 1),
    T("t", 1),
    RX("rx", 1),
    RY("ry", 1),
    RZ("rz", 1),
    PHASE("p", 1),
    CNOT("cx", 2),
    CZ("cz", 2),
    SWAP("swap", 2),
    TOFFOLI("ccx", 3);

    private final String symbol;
    private final int qubitCount;

    CircuitGate(String symbol, int qubitCount) {
        this.symbol = symbol;
        this.qubitCount = qubitCount;
    }

    /** The name in a circuit's text, which saved circuits depend on. */
    public String symbol() {
        return symbol;
    }

    public int qubitCount() {
        return qubitCount;
    }

    public boolean hasAngle() {
        return switch (this) {
            case RX, RY, RZ, PHASE -> true;
            default -> false;
        };
    }

    public static CircuitGate fromSymbol(String symbol) {
        for (CircuitGate gate : values()) {
            if (gate.symbol.equals(symbol)) {
                return gate;
            }
        }
        throw new IllegalArgumentException("Unknown gate \"" + symbol + "\"");
    }
}
