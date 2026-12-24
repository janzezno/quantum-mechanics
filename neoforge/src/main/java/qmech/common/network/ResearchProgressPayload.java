package qmech.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import qmech.QuantumMechanics;
import qmech.common.research.ClientResearch;
import qmech.common.research.ResearchProgress;

/**
 * All the research that counts for a player, sent to that player at login and after every change. It is small (a few
 * ids per research begun), so it goes whole rather than as changes.
 *
 * @param gated whether research gates content (the server config's {@code research.gates})
 */
public record ResearchProgressPayload(ResearchProgress progress, boolean gated) implements CustomPacketPayload {

    public static final Type<ResearchProgressPayload> TYPE = new Type<>(QuantumMechanics.rl("research_progress"));

    public static final StreamCodec<ByteBuf, ResearchProgressPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodec(ResearchProgress.CODEC), ResearchProgressPayload::progress,
            ByteBufCodecs.BOOL, ResearchProgressPayload::gated,
            ResearchProgressPayload::new);

    public static void handle(ResearchProgressPayload payload, IPayloadContext context) {
        ClientResearch.accept(payload.progress, payload.gated);
    }

    @Override
    public Type<ResearchProgressPayload> type() {
        return TYPE;
    }
}
