package qmech.common.machine;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;

/**
 * A face set to {@link #NONE} exposes no capability, so pipes and cables don't connect to it. {@link #OUTPUT_1} and
 * {@link #OUTPUT_2} come last, so the ids of the others stay as saved and synced.
 */
public enum SideMode {

    NONE(QMLang.SIDE_MODE_NONE, 0xFF4A4A4A),
    INPUT(QMLang.SIDE_MODE_INPUT, 0xFF3F76E4),
    OUTPUT(QMLang.SIDE_MODE_OUTPUT, 0xFFE8862A),
    BOTH(QMLang.SIDE_MODE_BOTH, 0xFF5DAF3F),
    OUTPUT_1(QMLang.SIDE_MODE_OUTPUT_1, 0xFFF2C94C),
    OUTPUT_2(QMLang.SIDE_MODE_OUTPUT_2, 0xFFB5432A);

    private static final SideMode[] VALUES = values();

    private final QMLang name;
    private final int color;

    SideMode(QMLang name, int color) {
        this.name = name;
        this.color = color;
    }

    public boolean allowsInput() {
        return this == INPUT || this == BOTH;
    }

    public boolean allowsOutput() {
        return this != NONE && this != INPUT;
    }

    public int outputNumber() {
        return switch (this) {
            case OUTPUT_1 -> 1;
            case OUTPUT_2 -> 2;
            default -> 0;
        };
    }

    public Component displayName() {
        return name.translate();
    }

    public int color() {
        return color;
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static SideMode bySerializedName(String serializedName) {
        for (SideMode mode : VALUES) {
            if (mode.serializedName().equals(serializedName)) {
                return mode;
            }
        }
        return null;
    }

    public static SideMode byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : NONE;
    }
}
