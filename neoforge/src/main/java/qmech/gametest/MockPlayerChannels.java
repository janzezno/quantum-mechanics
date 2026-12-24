package qmech.gametest;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHooks;
import net.neoforged.neoforge.network.registration.ChannelAttributes;
import net.neoforged.neoforge.network.registration.NetworkPayloadSetup;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import qmech.QuantumMechanics;

/**
 * Gives GameTest mock players the network channels of a fully modded client, as NeoForge's own test framework does.
 * Vanilla's mock connection has negotiated no channel, so a mod that sends without asking {@code hasChannel} first, as
 * Mekanism does when one player starts tracking another, would throw inside the test. Payloads to a mock player go
 * nowhere: its channel has no encoder.
 */
@EventBusSubscriber(modid = QuantumMechanics.MODID)
public final class MockPlayerChannels {

    private MockPlayerChannels() {
    }

    /**
     * Runs {@code body} while {@code player}'s connection carries no mod channel, like a client without this mod, then
     * gives the channels back. Run it within one tick: other mods send unasked on tracking and logout, and would throw.
     */
    public static void withoutChannels(ServerPlayer player, Runnable body) {
        Connection connection = player.connection.getConnection();
        // NeoForge's own mock setup has no inverse, so this resets the attribute it sets (internal API, tests only).
        ChannelAttributes.setPayloadSetup(connection, NetworkPayloadSetup.empty());
        try {
            body.run();
        } finally {
            NetworkRegistry.configureMockConnection(connection);
        }
    }

    // When the player joins its level: after its connection exists, before it starts tracking anyone (vanilla adds a
    // new player to its level before the login event), and before any other mod's handler.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (GameTestHooks.isGametestEnabled() && !event.getLevel().isClientSide() && event.getEntity() instanceof ServerPlayer player
                && player.connection != null && player.connection.getConnection().channel() instanceof EmbeddedChannel) {
            NetworkRegistry.configureMockConnection(player.connection.getConnection());
        }
    }
}
