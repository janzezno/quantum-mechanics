package qmech.common.scanner;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitState;

/**
 * The Qubit Cells inside a Quantum Scanner: prepared cells waiting for a scan, oldest first, and the empty shells of
 * the cells it has spent. Together they fill at most {@link #CAPACITY} places.
 * <p>
 * The prepared states travel sealed, as a cell's own state does ({@link QubitCellItem#STATE_STREAM_CODEC}), so a
 * client learns only how many there are, and the creative inventory, which sends items back, returns the real ones.
 *
 * @param prepared the prepared cells' states, the next to be spent first
 * @param spent    how many empty shells the scanner holds
 */
public record ProbeMagazine(List<QubitState> prepared, int spent) {

    /** Seven scans of 36, prepared and spent together. */
    public static final int CAPACITY = 252;
    public static final ProbeMagazine EMPTY = new ProbeMagazine(List.of(), 0);

    public static final Codec<ProbeMagazine> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            QubitState.CODEC.sizeLimitedListOf(CAPACITY).fieldOf("prepared").forGetter(ProbeMagazine::prepared),
            Codec.intRange(0, CAPACITY).fieldOf("spent").forGetter(ProbeMagazine::spent)
    ).apply(instance, ProbeMagazine::new));

    public static final StreamCodec<ByteBuf, ProbeMagazine> STREAM_CODEC = StreamCodec.composite(
            QubitCellItem.STATE_STREAM_CODEC.apply(ByteBufCodecs.list(CAPACITY)), ProbeMagazine::prepared,
            ByteBufCodecs.VAR_INT, ProbeMagazine::spent,
            ProbeMagazine::new);

    public ProbeMagazine {
        prepared = List.copyOf(prepared);
        if (spent < 0 || prepared.size() + spent > CAPACITY) {
            throw new IllegalArgumentException("A scanner holds " + CAPACITY + " cells, not " + prepared.size() + " prepared and " + spent + " spent");
        }
    }

    public int total() {
        return prepared.size() + spent;
    }
}
