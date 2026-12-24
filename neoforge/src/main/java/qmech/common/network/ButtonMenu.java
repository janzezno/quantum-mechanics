package qmech.common.network;

import net.minecraft.server.level.ServerPlayer;

/**
 * A menu with buttons that act on the server, pressed through {@link MenuButtonPayload}.
 */
public interface ButtonMenu {

    /**
     * The player pressed a button. Runs on the server, after {@link MenuActionPayload#dispatch} has checked the menu;
     * unknown ids are ignored.
     */
    void clickButton(ServerPlayer player, int button);
}
