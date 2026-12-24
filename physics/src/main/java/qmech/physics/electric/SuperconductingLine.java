package qmech.physics.electric;

/**
 * A superconducting run kept cold by cryocoolers. Every block leaks in a fixed heat load and every cold head lifts a
 * fixed load, so
 * <pre>
 * the run superconducts  ⇔  cold heads below T_c  ≥  ⌈blocks / blocksPerColdHead⌉
 * </pre>
 *
 * @param criticalTemperature T_c in K
 */
public record SuperconductingLine(double criticalTemperature, int blocksPerColdHead) {

    /** Niobium's critical temperature in K, the highest of any element at normal pressure. */
    public static final double NIOBIUM_CRITICAL_TEMPERATURE = 9.2;

    public SuperconductingLine {
        if (!(criticalTemperature > 0) || criticalTemperature == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A critical temperature is finite and positive, got " + criticalTemperature + " K");
        }
        if (blocksPerColdHead < 1) {
            throw new IllegalArgumentException("A cold head keeps at least one block cold, got " + blocksPerColdHead);
        }
    }

    /** Strictly below T_c. */
    public boolean superconductsAt(double temperature) {
        if (!(temperature >= 0) || temperature == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("A temperature is finite and ≥ 0 K, got " + temperature + " K");
        }
        return temperature < criticalTemperature;
    }

    public int coldHeadsNeeded(int blocks) {
        if (blocks < 0) {
            throw new IllegalArgumentException("A run has at least 0 blocks, got " + blocks);
        }
        return (blocks + blocksPerColdHead - 1) / blocksPerColdHead;
    }

    public boolean superconducts(int blocks, int coldHeads) {
        if (coldHeads < 0) {
            throw new IllegalArgumentException("A number of cold heads is not negative, got " + coldHeads);
        }
        return coldHeads > 0 && coldHeads >= coldHeadsNeeded(blocks);
    }
}
