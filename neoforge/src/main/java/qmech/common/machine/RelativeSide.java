package qmech.common.machine;

import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import qmech.common.QMLang;

/** A machine face relative to its front. Left and right are as seen by a player looking at the front. */
public enum RelativeSide {

    FRONT(QMLang.SIDE_FRONT),
    BACK(QMLang.SIDE_BACK),
    LEFT(QMLang.SIDE_LEFT),
    RIGHT(QMLang.SIDE_RIGHT),
    TOP(QMLang.SIDE_TOP),
    BOTTOM(QMLang.SIDE_BOTTOM);

    private static final RelativeSide[] VALUES = values();

    private final QMLang name;

    RelativeSide(QMLang name) {
        this.name = name;
    }

    public Direction toAbsolute(Direction facing) {
        return switch (this) {
            case FRONT -> facing;
            case BACK -> facing.getOpposite();
            // The player stands in front, looking back at the machine: their left is the facing turned clockwise.
            case LEFT -> facing.getClockWise();
            case RIGHT -> facing.getCounterClockWise();
            case TOP -> Direction.UP;
            case BOTTOM -> Direction.DOWN;
        };
    }

    public static RelativeSide of(Direction facing, Direction side) {
        for (RelativeSide face : VALUES) {
            if (face.toAbsolute(facing) == side) {
                return face;
            }
        }
        throw new IllegalArgumentException("A machine can't face " + facing);
    }

    public Component displayName() {
        return name.translate();
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
