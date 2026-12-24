package qmech.common.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import qmech.QuantumMechanics;
import qmech.common.beamline.DetectionScreenBlockEntity;

/**
 * New hits on a Detection Screen, sent to the players tracking it.
 *
 * @param run      the run the hits belong to
 * @param firstHit the number of the first hit in this batch within its run
 * @param pixels   the pixel of each hit, {@code row × BINS + column}
 */
public record DetectionScreenHitsPayload(BlockPos pos, int run, long firstHit, int[] pixels) implements CustomPacketPayload {

    public static final Type<DetectionScreenHitsPayload> TYPE = new Type<>(QuantumMechanics.rl("detection_screen_hits"));

    /** More than a batch ever holds; guards the client against a malformed length. */
    private static final int MAX_HITS = 4096;

    public static final StreamCodec<FriendlyByteBuf, DetectionScreenHitsPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeVarInt(payload.run);
                buf.writeVarLong(payload.firstHit);
                buf.writeVarIntArray(payload.pixels);
            },
            buf -> new DetectionScreenHitsPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarLong(), buf.readVarIntArray(MAX_HITS)));

    public static void handle(DetectionScreenHitsPayload payload, IPayloadContext context) {
        if (context.player().level().getBlockEntity(payload.pos) instanceof DetectionScreenBlockEntity screen) {
            screen.applyHits(payload.run, payload.firstHit, payload.pixels);
        }
    }

    @Override
    public Type<DetectionScreenHitsPayload> type() {
        return TYPE;
    }
}
