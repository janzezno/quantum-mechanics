package qmech.common.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class QMPayloads {

    /**
     * Bump when a payload's wire format changes, so mismatched clients are refused at login instead of misreading data.
     */
    private static final String PROTOCOL_VERSION = "4";

    private QMPayloads() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        // Handlers run on the main thread by default, so menu actions may change the world.
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(SetRedstoneControlPayload.TYPE, SetRedstoneControlPayload.STREAM_CODEC, MenuActionPayload::handle);
        registrar.playToServer(SetSideConfigPayload.TYPE, SetSideConfigPayload.STREAM_CODEC, MenuActionPayload::handle);
        registrar.playToServer(MenuButtonPayload.TYPE, MenuButtonPayload.STREAM_CODEC, MenuActionPayload::handle);
        registrar.playToClient(DetectionScreenHitsPayload.TYPE, DetectionScreenHitsPayload.STREAM_CODEC, DetectionScreenHitsPayload::handle);
        registrar.playToClient(AnalyzerSnapshotPayload.TYPE, AnalyzerSnapshotPayload.STREAM_CODEC, AnalyzerSnapshotPayload::handle);
        registrar.playToClient(ResearchProgressPayload.TYPE, ResearchProgressPayload.STREAM_CODEC, ResearchProgressPayload::handle);
    }
}
