package qmech.common.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A GUI action a client asks the server to perform on the menu it has open, such as pressing a button.
 * <p>
 * The server trusts nothing in the payload: {@link #dispatch} acts only if the player's open menu is the one the
 * payload names and the player may still use it, and each payload checks the menu's type before acting. Payloads are
 * registered for the main thread, so {@link #apply} may change the world.
 */
public interface MenuActionPayload extends CustomPacketPayload {

    int containerId();

    /**
     * Performs the action on the validated menu. Implementations check the menu's type and ignore any other.
     */
    void apply(ServerPlayer player, AbstractContainerMenu menu);

    static void handle(MenuActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            dispatch(payload, player);
        }
    }

    /**
     * Applies the action if the player's open menu is the one it names and the player may still use it; a stale or
     * forged action is dropped.
     */
    static void dispatch(MenuActionPayload payload, ServerPlayer player) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId == payload.containerId() && menu.stillValid(player)) {
            payload.apply(player, menu);
        }
    }
}
