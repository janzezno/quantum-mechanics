package qmech.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import qmech.QuantumMechanics;
import qmech.common.machine.MachineMenu;
import qmech.common.machine.SideConfig;

/**
 * Sets the side configuration of the machine whose menu is open, as a {@link SideConfig#pack packed} value. The machine
 * keeps only the modes it offers.
 */
public record SetSideConfigPayload(int containerId, int packed) implements MenuActionPayload {

    public static final Type<SetSideConfigPayload> TYPE = new Type<>(QuantumMechanics.rl("set_side_config"));

    public static final StreamCodec<ByteBuf, SetSideConfigPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetSideConfigPayload::containerId,
            ByteBufCodecs.INT, SetSideConfigPayload::packed,
            SetSideConfigPayload::new);

    @Override
    public void apply(ServerPlayer player, AbstractContainerMenu menu) {
        if (menu instanceof MachineMenu machineMenu) {
            machineMenu.setSideConfig(packed);
        }
    }

    @Override
    public Type<SetSideConfigPayload> type() {
        return TYPE;
    }
}
