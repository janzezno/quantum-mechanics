package qmech.common.machine;

import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import qmech.common.QMLang;

/** Gates the machine's work (burning fuel, crafting); stored energy still flows in and out. */
public enum RedstoneControl {

    IGNORED(QMLang.REDSTONE_IGNORED),
    HIGH(QMLang.REDSTONE_HIGH),
    LOW(QMLang.REDSTONE_LOW),
    NEVER(QMLang.REDSTONE_NEVER);

    public static final StreamCodec<ByteBuf, RedstoneControl> STREAM_CODEC = ByteBufCodecs.idMapper(RedstoneControl::byId, RedstoneControl::ordinal);

    private static final RedstoneControl[] VALUES = values();

    private final QMLang name;

    RedstoneControl(QMLang name) {
        this.name = name;
    }

    public boolean allowsWork(boolean powered) {
        return switch (this) {
            case IGNORED -> true;
            case HIGH -> powered;
            case LOW -> !powered;
            case NEVER -> false;
        };
    }

    public RedstoneControl next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    public Component displayName() {
        return name.translate();
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static RedstoneControl bySerializedName(String serializedName) {
        for (RedstoneControl mode : VALUES) {
            if (mode.serializedName().equals(serializedName)) {
                return mode;
            }
        }
        return IGNORED;
    }

    public static RedstoneControl byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : IGNORED;
    }
}
