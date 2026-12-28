package qmech.common.qubit;

import java.util.List;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.registries.QMDataComponents;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.DensityMatrix;
import qmech.physics.quantum.Gate;
import qmech.physics.quantum.MeasurementBasis;
import qmech.physics.quantum.QubitMeasurement;

/**
 * Reads and changes a cell's qubit on the server. A half of a pair changes in {@link PairSavedData}, so measuring it
 * collapses its partner wherever that is. Each result replaces the cell's state: an older copy reads as a lost qubit.
 */
public final class Qubits {

    private Qubits() {
    }

    /** Two cells sharing {@code pair}, half 0 first, both clocks started at {@code now}; null when the world holds no more pairs. */
    @Nullable
    public static List<QubitState> entangle(MinecraftServer server, DensityMatrix pair, long now) {
        UUID id = PairSavedData.get(server).create(pair, now);
        if (id == null) {
            return null;
        }
        return List.of(QubitState.half(new QubitState.PairHalf(id, 0, 0)), QubitState.half(new QubitState.PairHalf(id, 1, 0)));
    }

    /**
     * The state both cells of a new pair carry, as one stack of two: the first cell a machine reads takes half 0, the
     * next half 1. Only for a pair whose state doesn't change under swapping its qubits. Null when the world holds no
     * more pairs.
     */
    @Nullable
    public static QubitState sharedPair(MinecraftServer server, DensityMatrix pair, long now) {
        UUID id = PairSavedData.get(server).create(pair, now);
        return id == null ? null : QubitState.half(new QubitState.PairHalf(id, QubitState.PairHalf.UNASSIGNED, 0));
    }

    /** A half decays alone, from its own clock. */
    public static QubitState settle(MinecraftServer server, QubitState state, Decoherence decoherence, long now) {
        if (!state.entangled()) {
            return state.settle(decoherence, now);
        }
        PairSavedData pairs = PairSavedData.get(server);
        QubitState held = assigned(pairs, state);
        PairSavedData.Entry entry = held == null ? null : pairs.claim(held.pair());
        if (entry == null) {
            return lost(state, now);
        }
        int half = held.pair().half();
        if (entry.time[half] < now) {
            entry.state.decohere(half, decoherence, (now - entry.time[half]) / QubitState.TICKS_PER_SECOND);
        }
        entry.time[half] = now;
        return keep(pairs, entry, held);
    }

    public static QubitState apply(MinecraftServer server, QubitState state, Gate gate) {
        if (!state.entangled()) {
            return state.apply(gate);
        }
        PairSavedData pairs = PairSavedData.get(server);
        QubitState held = assigned(pairs, state);
        PairSavedData.Entry entry = held == null ? null : pairs.claim(held.pair());
        if (entry == null) {
            return lost(state, QubitState.UNSTAMPED).apply(gate);
        }
        entry.state.apply(gate, held.pair().half());
        return keep(pairs, entry, held);
    }

    /** A measured half leaves the pair as the eigenstate it gave, and its partner keeps the collapsed rest. */
    public static Measurement measure(MinecraftServer server, QubitState state, MeasurementBasis basis, RandomGenerator random) {
        if (!state.entangled()) {
            QubitMeasurement measurement = state.measure(basis, random);
            return new Measurement(measurement.outcome(), state.collapse(measurement.state()));
        }
        PairSavedData pairs = PairSavedData.get(server);
        QubitState held = assigned(pairs, state);
        PairSavedData.Entry entry = held == null ? null : pairs.claim(held.pair());
        if (entry == null) {
            return measure(server, lost(state, QubitState.UNSTAMPED), basis, random);
        }
        int half = held.pair().half();
        int outcome = entry.state.measure(half, basis, random);
        QubitState single = new QubitState(basis.eigenstate(outcome), true, entry.time[half]);
        pairs.release(held.pair().id(), half);
        return new Measurement(outcome, single);
    }

    /** For a cell that is gone for good. A stale copy frees nothing. */
    public static void discard(MinecraftServer server, @Nullable QubitState state) {
        if (state == null || !state.entangled()) {
            return;
        }
        PairSavedData pairs = PairSavedData.get(server);
        QubitState held = assigned(pairs, state);
        if (held != null && pairs.claim(held.pair()) != null) {
            pairs.release(held.pair().id(), held.pair().half());
        }
    }

    /** Frees the half of a cell destroyed as an item; unloading, travelling and leaving with a player keep it. */
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        Level level = event.getLevel();
        Entity.RemovalReason reason = event.getEntity().getRemovalReason();
        if (event.getEntity() instanceof ItemEntity item && reason != null && reason.shouldDestroy() && level.getServer() != null) {
            ItemStack stack = item.getItem();
            for (int i = 0; i < stack.getCount(); i++) {
                discard(level.getServer(), stack.get(QMDataComponents.QUBIT_STATE));
            }
        }
    }

    // A half whose partner is gone for good is a single qubit in its reduced state; the last half frees the pair.
    private static QubitState keep(PairSavedData pairs, PairSavedData.Entry entry, QubitState state) {
        QubitState.PairHalf pair = state.pair();
        int half = pair.half();
        if (entry.isLive(1 - half)) {
            return QubitState.half(new QubitState.PairHalf(pair.id(), half, entry.custody[half]));
        }
        BlochVector reduced = entry.state.blochVector(half);
        long time = entry.time[half];
        pairs.release(pair.id(), half);
        return new QubitState(reduced, state.measured(), time);
    }

    @Nullable
    private static QubitState assigned(PairSavedData pairs, QubitState state) {
        if (state.pair().half() != QubitState.PairHalf.UNASSIGNED) {
            return state;
        }
        QubitState.PairHalf half = pairs.assign(state.pair().id());
        return half == null ? null : QubitState.half(half);
    }

    private static QubitState lost(QubitState state, long now) {
        QuantumMechanics.LOGGER.debug("Cell refers to a spent or copied half {}", state.pair());
        return new QubitState(BlochVector.MIXED, true, now);
    }

    public record Measurement(int outcome, QubitState state) {
    }
}
