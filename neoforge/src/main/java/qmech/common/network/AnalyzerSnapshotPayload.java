package qmech.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import qmech.QuantumMechanics;
import qmech.common.beamline.AnalyzerSnapshot;
import qmech.common.beamline.QuantumAnalyzerMenu;

public record AnalyzerSnapshotPayload(int containerId, AnalyzerSnapshot snapshot) implements CustomPacketPayload {

    public static final Type<AnalyzerSnapshotPayload> TYPE = new Type<>(QuantumMechanics.rl("analyzer_snapshot"));

    public static final StreamCodec<FriendlyByteBuf, AnalyzerSnapshotPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.containerId);
                AnalyzerSnapshot.STREAM_CODEC.encode(buf, payload.snapshot);
            },
            buf -> new AnalyzerSnapshotPayload(buf.readVarInt(), AnalyzerSnapshot.STREAM_CODEC.decode(buf)));

    /** A snapshot for a menu that has since closed is dropped. */
    public static void handle(AnalyzerSnapshotPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof QuantumAnalyzerMenu menu && menu.containerId == payload.containerId) {
            menu.acceptSnapshot(payload.snapshot);
        }
    }

    @Override
    public Type<AnalyzerSnapshotPayload> type() {
        return TYPE;
    }
}
