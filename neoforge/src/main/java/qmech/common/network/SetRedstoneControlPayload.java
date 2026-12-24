package qmech.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import qmech.QuantumMechanics;
import qmech.common.machine.MachineMenu;
import qmech.common.machine.RedstoneControl;

public record SetRedstoneControlPayload(int containerId, RedstoneControl mode) implements MenuActionPayload {

    public static final Type<SetRedstoneControlPayload> TYPE = new Type<>(QuantumMechanics.rl("set_redstone_control"));

    public static final StreamCodec<ByteBuf, SetRedstoneControlPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetRedstoneControlPayload::containerId,
            RedstoneControl.STREAM_CODEC, SetRedstoneControlPayload::mode,
            SetRedstoneControlPayload::new);

    @Override
    public void apply(ServerPlayer player, AbstractContainerMenu menu) {
        if (menu instanceof MachineMenu machineMenu) {
            machineMenu.setRedstoneControl(mode);
        }
    }

    @Override
    public Type<SetRedstoneControlPayload> type() {
        return TYPE;
    }
}
