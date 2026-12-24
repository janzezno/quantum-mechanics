package qmech.gametest;

/** Written by {@link qmech.datagen.QMGameTestStructureProvider}. */
public final class QMGameTestTemplates {

    public static final String EMPTY_3X3X3 = "empty_3x3x3";

    public static final String EMPTY_7X7X7 = "empty_7x7x7";

    /** A source at z = 0 shooting south reaches z = 32 at most, so every beam stays inside the test's own space. */
    public static final String EMPTY_3X3X34 = "empty_3x3x34";

    /** Heat and noise reach 8 blocks, so everything within reach of the centre (8, 2, 8) is inside the test's own space. */
    public static final String EMPTY_17X5X17 = "empty_17x5x17";

    public static final String EMPTY_4X3X15 = "empty_4x3x15";

    private QMGameTestTemplates() {
    }
}
