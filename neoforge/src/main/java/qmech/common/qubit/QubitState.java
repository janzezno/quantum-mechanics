package qmech.common.qubit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.SplittableRandom;
import org.jetbrains.annotations.Nullable;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.Gate;
import qmech.physics.quantum.QubitMeasurement;

/**
 * What a prepared Qubit Cell holds on the server; clients get it only sealed ({@link QubitSeal}).
 *
 * @param vector   the Bloch vector, mixed states included
 * @param measured whether a measurement has collapsed it since its preparation; runs count only unmeasured qubits
 * @param time     the game tick up to which {@code vector} is decayed, or {@link #UNSTAMPED}; whoever reads it next
 *                 {@link #settle settles} it to the present
 * @param seal     on a client only: the sealed state it received, sent back as it came
 */
public record QubitState(BlochVector vector, boolean measured, long time, QubitSeal.@Nullable Seal seal) {

    /** A state no machine has read yet, such as one given by command: its decay starts at its first read. */
    public static final long UNSTAMPED = Long.MIN_VALUE;
    public static final double TICKS_PER_SECOND = 20;

    private static final long SEED_MIX = 0x9E3779B97F4A7C15L;

    /** What every client sees inside a prepared cell. */
    public static final QubitState HIDDEN = new QubitState(BlochVector.MIXED, false, UNSTAMPED);

    public QubitState(BlochVector vector, boolean measured, long time) {
        this(vector, measured, time, null);
    }

    public static QubitState sealed(QubitSeal.Seal seal) {
        return new QubitState(BlochVector.MIXED, false, UNSTAMPED, seal);
    }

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
            Codec.LONG.optionalFieldOf("time", UNSTAMPED).forGetter(QubitState::time)
    ).apply(instance, QubitState::new));

    public static QubitState prepared(BlochVector vector, long time) {
        return new QubitState(vector, false, time);
    }

    /** Unstamped: its clock starts at its first read. */
    public static QubitState prepared(BlochVector vector) {
        return prepared(vector, UNSTAMPED);
    }

    public QubitState apply(Gate gate) {
        return new QubitState(vector.apply(gate), measured, time);
    }

    /**
     * The qubit at game tick {@code now}. A stamp from the future (a cell from another world) counts as no time, and
     * settling twice in one tick changes nothing.
     */
    public QubitState settle(Decoherence decoherence, long now) {
        if (time == UNSTAMPED || time >= now) {
            return time == now ? this : new QubitState(vector, measured, now);
        }
        return new QubitState(decoherence.evolve(vector, (now - time) / TICKS_PER_SECOND), measured, now);
    }

    public QubitState collapse(BlochVector state) {
        return new QubitState(state, true, time);
    }

    /**
     * Derives each draw from its index in the run so a saved machine resumes with exactly the same outcomes.
     */
    public QubitMeasurement measure(QubitBasis basis, long seed, long index) {
        return vector.measure(basis.physics(), new SplittableRandom(seed ^ (index * SEED_MIX)));
    }
}
