package qmech.common.beamline;

import java.util.Arrays;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;
import qmech.common.research.DoubleSlitResult;
import qmech.physics.optics.VisibilityEstimate;

/**
 * What the Quantum Analyzer shows of a Detection Screen's run, all computed on the server: the only screen data a viewer
 * receives.
 *
 * @param visibility    the fitted visibility, NaN when there is nothing to fit
 * @param standardError its standard error, infinite when the hits say nothing about it
 * @param previousBins  hits per bin of the previous run; all 0 if there was none
 */
public record AnalyzerSnapshot(@Nullable BeamSetup setup, long hits, double visibility, double standardError, int[] bins, int[] previousBins) {

    /** More than any screen has bins; guards the client against a malformed length. */
    private static final int MAX_BINS = 1024;

    public static final StreamCodec<FriendlyByteBuf, AnalyzerSnapshot> STREAM_CODEC = StreamCodec.of(AnalyzerSnapshot::write, AnalyzerSnapshot::read);

    public static AnalyzerSnapshot of(DetectionScreenBlockEntity screen) {
        VisibilityEstimate estimate = screen.estimateVisibility();
        return new AnalyzerSnapshot(screen.setup(), screen.hits(), estimate.visibility(), estimate.standardError(), screen.histogram(),
                screen.previousHistogram());
    }

    @Nullable
    public DoubleSlitResult result() {
        return setup == null ? null : DoubleSlitResult.of(setup, hits, visibility, standardError);
    }

    public long previousHits() {
        return Arrays.stream(previousBins).asLongStream().sum();
    }

    private static void write(FriendlyByteBuf buf, AnalyzerSnapshot snapshot) {
        buf.writeBoolean(snapshot.setup != null);
        if (snapshot.setup != null) {
            BeamSetup.STREAM_CODEC.encode(buf, snapshot.setup);
        }
        buf.writeVarLong(snapshot.hits);
        buf.writeDouble(snapshot.visibility);
        buf.writeDouble(snapshot.standardError);
        buf.writeVarIntArray(snapshot.bins);
        buf.writeVarIntArray(snapshot.previousBins);
    }

    private static AnalyzerSnapshot read(FriendlyByteBuf buf) {
        BeamSetup setup = buf.readBoolean() ? BeamSetup.STREAM_CODEC.decode(buf) : null;
        return new AnalyzerSnapshot(setup, buf.readVarLong(), buf.readDouble(), buf.readDouble(), buf.readVarIntArray(MAX_BINS),
                buf.readVarIntArray(MAX_BINS));
    }
}
