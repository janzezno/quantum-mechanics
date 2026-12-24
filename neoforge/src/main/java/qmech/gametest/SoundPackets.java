package qmech.gametest;

import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * What a GameTest mock player hears. Its connection is an {@link EmbeddedChannel} with no encoder, so every packet the
 * server sends it waits there as an object; this reads the sound packets out of it.
 */
final class SoundPackets {

    private SoundPackets() {
    }

    /** Empties the player's queue: call it once before the action under test, to drop what the player heard on joining. */
    static List<ClientboundSoundPacket> heard(ServerPlayer player) {
        EmbeddedChannel channel = (EmbeddedChannel) player.connection.getConnection().channel();
        channel.flushOutbound();
        List<ClientboundSoundPacket> sounds = new ArrayList<>();
        for (Object message = channel.readOutbound(); message != null; message = channel.readOutbound()) {
            if (message instanceof ClientboundSoundPacket sound) {
                sounds.add(sound);
            }
        }
        return sounds;
    }

    /**
     * How many of {@code sounds} are {@code event}, played at {@code at}. A packet carries its position in whole
     * eighths of a block, and its getters hand them back as {@code float}, a block or two off this far out on the
     * GameTest grid; so the packet is written out as the client would receive it and its integers compared exactly.
     */
    static long count(GameTestHelper helper, List<ClientboundSoundPacket> sounds, SoundEvent event, Vec3 at) {
        int[] expected = {(int) (at.x * 8.0), (int) (at.y * 8.0), (int) (at.z * 8.0)};
        return sounds.stream()
                .filter(sound -> sound.getSound().value() == event && Arrays.equals(position(helper, sound), expected))
                .count();
    }

    private static int[] position(GameTestHelper helper, ClientboundSoundPacket sound) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        try {
            ClientboundSoundPacket.STREAM_CODEC.encode(buffer, sound);
            SoundEvent.STREAM_CODEC.decode(buffer);
            buffer.readEnum(SoundSource.class);
            return new int[] {buffer.readInt(), buffer.readInt(), buffer.readInt()};
        } finally {
            buffer.release();
        }
    }

    static long count(List<ClientboundSoundPacket> sounds, SoundEvent event) {
        return sounds.stream().filter(sound -> sound.getSound().value() == event).count();
    }
}
