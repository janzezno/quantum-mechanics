package qmech.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import qmech.QuantumMechanics;

/**
 * Presses a button in the open menu: a setting step, a toggle, a clear. Each {@link ButtonMenu} numbers its own
 * buttons.
 */
public record MenuButtonPayload(int containerId, int button) implements MenuActionPayload {

    public static final Type<MenuButtonPayload> TYPE = new Type<>(QuantumMechanics.rl("menu_button"));

    public static final StreamCodec<ByteBuf, MenuButtonPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MenuButtonPayload::containerId,
            ByteBufCodecs.VAR_INT, MenuButtonPayload::button,
            MenuButtonPayload::new);

    @Override
    public void apply(ServerPlayer player, AbstractContainerMenu menu) {
        if (menu instanceof ButtonMenu buttonMenu) {
            buttonMenu.clickButton(player, button);
        }
    }

    @Override
    public Type<MenuButtonPayload> type() {
        return TYPE;
    }
}
