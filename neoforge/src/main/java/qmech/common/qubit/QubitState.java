package qmech.common.qubit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.minecraft.core.UUIDUtil;
import org.jetbrains.annotations.Nullable;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.Gate;
import qmech.physics.quantum.MeasurementBasis;
import qmech.physics.quantum.QubitMeasurement;

/**
 * What a prepared Qubit Cell holds on the server; clients get it only sealed ({@link QubitSeal}). Server code reads
 * and changes it through {@link Qubits}, which also handles a half of an entangled pair.
 *
 * @param vector   the Bloch vector, mixed states included; a placeholder for a half of a pair
 * @param measured whether a measurement has collapsed it since its preparation; runs count only unmeasured qubits
 * @param time     the game tick up to which {@code vector} is decayed, or {@link #UNSTAMPED}; whoever reads it next
 *                 {@link #settle settles} it to the present
 * @param pair     the half of a {@link PairSavedData} register this cell holds, whose state and clock live there
 * @param seal     on a client only: the sealed state it received, sent back as it came
 */
public record QubitState(BlochVector vector, boolean measured, long time, @Nullable PairHalf pair, QubitSeal.@Nullable Seal seal) {

    /** A state no machine has read yet, such as one given by command: its decay starts at its first read. */
    public static final long UNSTAMPED = Long.MIN_VALUE;
    public static final double TICKS_PER_SECOND = 20;

    private static final long SEED_MIX = 0x9E3779B97F4A7C15L;

    /** What every client sees inside a prepared cell. */
    public static final QubitState HIDDEN = new QubitState(BlochVector.MIXED, false, UNSTAMPED);

    public QubitState(BlochVector vector, boolean measured, long time) {
        this(vector, measured, time, null, null);
    }

    public static QubitState sealed(QubitSeal.Seal seal) {
        return new QubitState(BlochVector.MIXED, false, UNSTAMPED, null, seal);
    }

    public static QubitState half(PairHalf pair) {
        return new QubitState(BlochVector.MIXED, false, UNSTAMPED, pair, null);
    }

    public static final Codec<PairHalf> PAIR_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(PairHalf::id),
            Codec.intRange(PairHalf.UNASSIGNED, 1).fieldOf("half").forGetter(PairHalf::half),
            Codec.INT.optionalFieldOf("custody", 0).forGetter(PairHalf::custody)
    ).apply(instance, PairHalf::new));

    public static final Codec<BlochVector> VECTOR_CODEC = Codec.DOUBLE.listOf(3, 3).comapFlatMap(values -> {
        try {
            return DataResult.success(new BlochVector(values.get(0), values.get(1), values.get(2)));
        } catch (IllegalArgumentException exception) {
            return DataResult.error(exception::getMessage);
        }
    }, vector -> List.of(vector.x(), vector.y(), vector.z()));

    public static final Codec<QubitState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            VECTOR_CODEC.fieldOf("vector").forGetter(QubitState::vector),
            Codec.BOOL.optionalFieldOf("measured", false).forGetter(QubitState::measured),
            Codec.LONG.optionalFieldOf("time", UNSTAMPED).forGetter(QubitState::time),
            PAIR_CODEC.optionalFieldOf("pair").forGetter(state -> Optional.ofNullable(state.pair()))
    ).apply(instance, (vector, measured, time, pair) -> new QubitState(vector, measured, time, pair.orElse(null), null)));

    public static QubitState prepared(BlochVector vector, long time) {
        return new QubitState(vector, false, time);
    }

    /** Unstamped: its clock starts at its first read. */
    public static QubitState prepared(BlochVector vector) {
        return prepared(vector, UNSTAMPED);
    }

    public boolean entangled() {
        return pair != null;
    }

    public QubitState apply(Gate gate) {
        requireSingle();
        return new QubitState(vector.apply(gate), measured, time);
    }

    /**
     * The qubit at game tick {@code now}. A stamp from the future (a cell from another world) counts as no time, and
     * settling twice in one tick changes nothing.
     */
    public QubitState settle(Decoherence decoherence, long now) {
        requireSingle();
        if (time == UNSTAMPED || time >= now) {
            return time == now ? this : new QubitState(vector, measured, now);
        }
        return new QubitState(decoherence.evolve(vector, (now - time) / TICKS_PER_SECOND), measured, now);
    }

    public QubitState collapse(BlochVector state) {
        requireSingle();
        return new QubitState(state, true, time);
    }

    public QubitMeasurement measure(MeasurementBasis basis, RandomGenerator random) {
        requireSingle();
        return vector.measure(basis, random);
    }

    /** The n-th draw of a run, derived from its index so a saved machine resumes with exactly the same outcomes. */
    public static RandomGenerator draw(long seed, long index) {
        return new SplittableRandom(seed ^ (index * SEED_MIX));
    }

    private void requireSingle() {
        if (pair != null) {
            throw new IllegalStateException("A half of a pair changes only through Qubits");
        }
    }

    /**
     * @param half    0 or 1, or {@link #UNASSIGNED} for a cell of a new pair that no machine has read yet
     * @param custody the register's count of reads of this half when this reference was handed out; a reference older
     *                than the register's is a stale copy
     */
    public record PairHalf(UUID id, int half, int custody) {

        public static final int UNASSIGNED = -1;
    }
}
