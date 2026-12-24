package qmech.common.beamline;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import qmech.common.QMLang;
import qmech.physics.quantum.SternGerlachSequence;

/**
 * Which of its two beams a Stern–Gerlach Magnet lets through. Spin up points along the magnet's axis: up for a magnet at
 * 0°, to the right as seen from the oven for one at 90°.
 */
public enum MagnetPort implements StringRepresentable {
    UP("up", "↑", QMLang.MAGNET_PASSES_UP, SternGerlachSequence.Port.UP),
    DOWN("down", "↓", QMLang.MAGNET_PASSES_DOWN, SternGerlachSequence.Port.DOWN),
    BOTH("both", "↕", QMLang.MAGNET_PASSES_BOTH, SternGerlachSequence.Port.BOTH);

    public static final Codec<MagnetPort> CODEC = StringRepresentable.fromEnum(MagnetPort::values);

    private final String serializedName;
    private final String symbol;
    private final QMLang name;
    private final SternGerlachSequence.Port physics;

    MagnetPort(String serializedName, String symbol, QMLang name, SternGerlachSequence.Port physics) {
        this.serializedName = serializedName;
        this.symbol = symbol;
        this.name = name;
        this.physics = physics;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    public String symbol() {
        return symbol;
    }

    public Component describe() {
        return name.translate();
    }

    public SternGerlachSequence.Port physics() {
        return physics;
    }

    public boolean isFilter() {
        return this != BOTH;
    }

    public MagnetPort next() {
        MagnetPort[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static MagnetPort bySerializedName(String name, MagnetPort fallback) {
        for (MagnetPort port : values()) {
            if (port.serializedName.equals(name)) {
                return port;
            }
        }
        return fallback;
    }

    public static MagnetPort byId(int id) {
        MagnetPort[] values = values();
        return id >= 0 && id < values.length ? values[id] : BOTH;
    }
}
