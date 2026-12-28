package qmech.common.qubit;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.physics.math.Complex;
import qmech.physics.math.ComplexMatrix;
import qmech.physics.quantum.DensityMatrix;

/** The server's two-qubit registers. Each UUID owns one state across all dimensions, including while either half is unloaded. */
public final class PairSavedData extends SavedData {

    public static final int MAX_PAIRS = 65_536;
    public static final Factory<PairSavedData> FACTORY = new Factory<>(PairSavedData::new, PairSavedData::load);

    private static final String NAME = "qmech_pairs";
    private static final String TAG_PAIRS = "pairs";
    private static final String TAG_ID = "id";
    private static final String TAG_LIVE = "live";
    private static final String TAG_FIRST_TIME = "firstTime";
    private static final String TAG_SECOND_TIME = "secondTime";
    private static final String TAG_FIRST_CUSTODY = "firstCustody";
    private static final String TAG_SECOND_CUSTODY = "secondCustody";
    private static final String TAG_STATE = "state";
    private static final int BOTH = 3;

    private final Map<UUID, Entry> pairs = new HashMap<>();

    private PairSavedData() {
    }

    public static PairSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** Starts both clocks at the preparation tick. Returns null when the world has no free slot. */
    @Nullable
    public UUID create(DensityMatrix state, long time) {
        if (state.qubitCount() != 2) {
            throw new IllegalArgumentException("Expected a pair, got " + state.qubitCount() + " qubits");
        }
        if (pairs.size() >= MAX_PAIRS) {
            return null;
        }
        UUID id;
        do {
            id = UUID.randomUUID();
        } while (pairs.containsKey(id));
        pairs.put(id, new Entry(state.copy(), time, time, 0, 0, BOTH));
        setDirty();
        return id;
    }

    public boolean isFull() {
        return pairs.size() >= MAX_PAIRS;
    }

    /** A detached read for a live half, or null for a missing pair or a spent half. */
    @Nullable
    public Snapshot snapshot(UUID id, int half) {
        int bit = bit(half);
        Entry entry = pairs.get(id);
        if (entry == null || (entry.live & bit) == 0) {
            return null;
        }
        return new Snapshot(entry.state.copy(), entry.time[0], entry.time[1]);
    }

    /**
     * The live entry for an in-place change of {@code half}, or null for a missing pair, a spent half or a stale
     * reference. Each claim moves the half's custody on, so of two copies of one reference only the first one read
     * keeps the qubit. A reference newer than the register (saved after it, before a crash) is taken as it is.
     */
    @Nullable
    Entry claim(QubitState.PairHalf reference) {
        Entry entry = pairs.get(reference.id());
        int half = reference.half();
        if (entry == null || (entry.live & bit(half)) == 0 || reference.custody() < entry.custody[half]) {
            return null;
        }
        entry.custody[half] = reference.custody() + 1;
        setDirty();
        return entry;
    }

    /**
     * Gives an unassigned reference the first live half that no cell has read yet, or null when there is none. The
     * pair's state must not change under swapping its qubits, since the order of the first reads picks the halves.
     */
    @Nullable
    public QubitState.PairHalf assign(UUID id) {
        Entry entry = pairs.get(id);
        if (entry == null) {
            return null;
        }
        for (int half = 0; half < 2; half++) {
            if (entry.isLive(half) && entry.custody[half] == 0) {
                entry.custody[half] = 1;
                setDirty();
                return new QubitState.PairHalf(id, half, 1);
            }
        }
        return null;
    }

    /** Releases a permanently consumed half once. Unloading or moving a half never releases it. */
    public boolean release(UUID id, int half) {
        int bit = bit(half);
        Entry entry = pairs.get(id);
        if (entry == null || (entry.live & bit) == 0) {
            return false;
        }
        entry.live &= ~bit;
        if (entry.live == 0) {
            pairs.remove(id);
        }
        setDirty();
        return true;
    }

    private static int bit(int half) {
        if (half != 0 && half != 1) {
            throw new IllegalArgumentException("A pair has halves 0 and 1, got " + half);
        }
        return 1 << half;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag saved = new ListTag();
        pairs.forEach((id, entry) -> {
            CompoundTag pair = new CompoundTag();
            pair.putUUID(TAG_ID, id);
            pair.putByte(TAG_LIVE, (byte) entry.live);
            pair.putLong(TAG_FIRST_TIME, entry.time[0]);
            pair.putLong(TAG_SECOND_TIME, entry.time[1]);
            pair.putInt(TAG_FIRST_CUSTODY, entry.custody[0]);
            pair.putInt(TAG_SECOND_CUSTODY, entry.custody[1]);
            pair.putLongArray(TAG_STATE, encode(entry.state));
            saved.add(pair);
        });
        tag.put(TAG_PAIRS, saved);
        return tag;
    }

    private static PairSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        PairSavedData data = new PairSavedData();
        ListTag saved = tag.getList(TAG_PAIRS, Tag.TAG_COMPOUND);
        for (int i = 0; i < saved.size() && data.pairs.size() < MAX_PAIRS; i++) {
            CompoundTag pair = saved.getCompound(i);
            if (!pair.hasUUID(TAG_ID) || !pair.contains(TAG_LIVE, Tag.TAG_BYTE)
                    || !pair.contains(TAG_FIRST_TIME, Tag.TAG_LONG) || !pair.contains(TAG_SECOND_TIME, Tag.TAG_LONG)) {
                continue;
            }
            UUID id = pair.getUUID(TAG_ID);
            int live = pair.getByte(TAG_LIVE);
            long[] bits = pair.getLongArray(TAG_STATE);
            if (live < 1 || live > BOTH || bits.length != 32 || data.pairs.containsKey(id)) {
                continue;
            }
            try {
                data.pairs.put(id, new Entry(decode(bits), pair.getLong(TAG_FIRST_TIME), pair.getLong(TAG_SECOND_TIME), pair.getInt(TAG_FIRST_CUSTODY),
                        pair.getInt(TAG_SECOND_CUSTODY), live));
            } catch (IllegalArgumentException ex) {
                QuantumMechanics.LOGGER.warn("Invalid state for pair {}: {}", id, ex.getMessage());
            }
        }
        if (data.pairs.size() != saved.size()) {
            QuantumMechanics.LOGGER.warn("Skipped {} invalid, duplicate or excess pairs", saved.size() - data.pairs.size());
        }
        return data;
    }

    // NBT has no double array. Keep both components of every entry in row-major order, including round-off after gates.
    private static long[] encode(DensityMatrix state) {
        long[] bits = new long[32];
        for (int i = 0; i < 16; i++) {
            Complex value = state.get(i / 4, i % 4);
            bits[2 * i] = Double.doubleToRawLongBits(value.re());
            bits[2 * i + 1] = Double.doubleToRawLongBits(value.im());
        }
        return bits;
    }

    private static DensityMatrix decode(long[] bits) {
        Complex[] entries = new Complex[16];
        for (int i = 0; i < entries.length; i++) {
            entries[i] = new Complex(Double.longBitsToDouble(bits[2 * i]), Double.longBitsToDouble(bits[2 * i + 1]));
        }
        return DensityMatrix.fromPairMatrix(ComplexMatrix.of(4, 4, entries));
    }

    /** {@code time[h]} is the game tick up to which half h has decayed. */
    static final class Entry {

        final DensityMatrix state;
        final long[] time;
        final int[] custody;
        private int live;

        private Entry(DensityMatrix state, long firstTime, long secondTime, int firstCustody, int secondCustody, int live) {
            this.state = state;
            this.time = new long[] {firstTime, secondTime};
            this.custody = new int[] {firstCustody, secondCustody};
            this.live = live;
        }

        boolean isLive(int half) {
            return (live & bit(half)) != 0;
        }
    }

    /** Each time is the game tick up to which its qubit has decayed. */
    public record Snapshot(DensityMatrix state, long firstTime, long secondTime) {
    }
}
