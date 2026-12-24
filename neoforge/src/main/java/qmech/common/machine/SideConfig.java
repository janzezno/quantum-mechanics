package qmech.common.machine;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * A machine's side configuration: a {@link SideMode} per {@link RelativeSide} for items and for energy, and whether the
 * machine ejects its outputs. A machine offers only the modes it can honour, and the default on every face is the widest
 * of them, so a machine saved without a configuration loads unchanged.
 * <p>
 * {@link #pack} fits everything into one 31-bit menu value: three bits per face for items (bits 0–17), two for energy
 * (bits 18–29) and eject (bit 30). {@link #abilities} is a second value with what the machine offers. The server keeps
 * only what its machine offers from a packed value the client sends.
 */
public final class SideConfig {

    private static final int FACES = RelativeSide.values().length;
    private static final int ITEM_BITS = 3;
    private static final int ENERGY_BITS = 2;
    private static final int ENERGY_SHIFT = ITEM_BITS * FACES;
    private static final int EJECT_BIT = 1 << (ENERGY_SHIFT + ENERGY_BITS * FACES);
    private static final int HAS_ITEMS_BIT = 1;
    private static final int ENERGY_IN_BIT = 1 << 1;
    private static final int ENERGY_OUT_BIT = 1 << 2;
    private static final int SECOND_OUTPUT_BIT = 1 << 3;

    private static final String TAG_ITEMS = "items";
    private static final String TAG_ENERGY = "energy";
    private static final String TAG_EJECT = "eject";

    private final boolean hasItems;
    private final boolean secondOutput;
    private final boolean energyIn;
    private final boolean energyOut;
    private final Runnable onChanged;
    private final SideMode[] items = new SideMode[FACES];
    private final SideMode[] energy = new SideMode[FACES];
    private boolean eject;

    public SideConfig(boolean hasItems, boolean secondOutput, boolean energyIn, boolean energyOut, Runnable onChanged) {
        this.hasItems = hasItems;
        this.secondOutput = hasItems && secondOutput;
        this.energyIn = energyIn;
        this.energyOut = energyOut;
        this.onChanged = onChanged;
        reset();
    }

    public static SideConfig unpack(int packed, int abilities) {
        SideConfig config = new SideConfig((abilities & HAS_ITEMS_BIT) != 0, (abilities & SECOND_OUTPUT_BIT) != 0, (abilities & ENERGY_IN_BIT) != 0,
                (abilities & ENERGY_OUT_BIT) != 0, () -> {
                });
        config.copyModes(packed);
        return config;
    }

    public enum Type {
        ITEMS,
        ENERGY
    }

    public List<SideMode> modes(Type type) {
        return switch (type) {
            case ITEMS -> {
                if (secondOutput) {
                    yield List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.OUTPUT_1, SideMode.OUTPUT_2, SideMode.BOTH);
                }
                yield hasItems ? List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.BOTH) : List.of(SideMode.NONE);
            }
            case ENERGY -> {
                if (energyIn && energyOut) {
                    yield List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.BOTH);
                } else if (energyIn) {
                    yield List.of(SideMode.NONE, SideMode.INPUT);
                } else if (energyOut) {
                    yield List.of(SideMode.NONE, SideMode.OUTPUT);
                }
                yield List.of(SideMode.NONE);
            }
        };
    }

    public boolean configurable(Type type) {
        return modes(type).size() > 1;
    }

    public SideMode defaultMode(Type type) {
        List<SideMode> modes = modes(type);
        return modes.getLast();
    }

    public SideMode mode(Type type, RelativeSide face) {
        return faces(type)[face.ordinal()];
    }

    /** A mode the machine doesn't offer is ignored. */
    public boolean setMode(Type type, RelativeSide face, SideMode mode) {
        if (!modes(type).contains(mode) || mode(type, face) == mode) {
            return false;
        }
        faces(type)[face.ordinal()] = mode;
        onChanged.run();
        return true;
    }

    public SideMode cycled(Type type, RelativeSide face, boolean backwards) {
        List<SideMode> modes = modes(type);
        int index = modes.indexOf(mode(type, face));
        return modes.get(Math.floorMod(index + (backwards ? -1 : 1), modes.size()));
    }

    public boolean eject() {
        return eject;
    }

    public boolean setEject(boolean eject) {
        boolean value = eject && hasItems;
        if (this.eject == value) {
            return false;
        }
        this.eject = value;
        onChanged.run();
        return true;
    }

    public boolean clear() {
        int before = pack();
        for (int face = 0; face < FACES; face++) {
            items[face] = SideMode.NONE;
            energy[face] = SideMode.NONE;
        }
        eject = false;
        if (pack() == before) {
            return false;
        }
        onChanged.run();
        return true;
    }

    /** Skips anything this machine doesn't offer. */
    public boolean apply(int packed) {
        int before = pack();
        copyModes(packed);
        if (pack() == before) {
            return false;
        }
        onChanged.run();
        return true;
    }

    public int pack() {
        int packed = 0;
        for (int face = 0; face < FACES; face++) {
            packed |= items[face].ordinal() << (ITEM_BITS * face);
            packed |= energy[face].ordinal() << (ENERGY_SHIFT + ENERGY_BITS * face);
        }
        if (eject) {
            packed |= EJECT_BIT;
        }
        return packed;
    }

    public int abilities() {
        return (hasItems ? HAS_ITEMS_BIT : 0) | (secondOutput ? SECOND_OUTPUT_BIT : 0) | (energyIn ? ENERGY_IN_BIT : 0) | (energyOut ? ENERGY_OUT_BIT : 0);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put(TAG_ITEMS, saveFaces(items));
        tag.put(TAG_ENERGY, saveFaces(energy));
        tag.putBoolean(TAG_EJECT, eject);
        return tag;
    }

    /** Doesn't call the change callback. Missing faces, and modes the machine no longer offers, get the default. */
    public void load(CompoundTag tag) {
        reset();
        loadFaces(tag.getCompound(TAG_ITEMS), Type.ITEMS);
        loadFaces(tag.getCompound(TAG_ENERGY), Type.ENERGY);
        eject = tag.getBoolean(TAG_EJECT) && hasItems;
    }

    private void reset() {
        for (int face = 0; face < FACES; face++) {
            items[face] = defaultMode(Type.ITEMS);
            energy[face] = defaultMode(Type.ENERGY);
        }
        eject = false;
    }

    private void copyModes(int packed) {
        for (RelativeSide face : RelativeSide.values()) {
            copyMode(Type.ITEMS, face, SideMode.byId((packed >> (ITEM_BITS * face.ordinal())) & ((1 << ITEM_BITS) - 1)));
            copyMode(Type.ENERGY, face, SideMode.byId((packed >> (ENERGY_SHIFT + ENERGY_BITS * face.ordinal())) & ((1 << ENERGY_BITS) - 1)));
        }
        eject = (packed & EJECT_BIT) != 0 && hasItems;
    }

    private void copyMode(Type type, RelativeSide face, SideMode mode) {
        if (modes(type).contains(mode)) {
            faces(type)[face.ordinal()] = mode;
        }
    }

    private SideMode[] faces(Type type) {
        return type == Type.ITEMS ? items : energy;
    }

    private static CompoundTag saveFaces(SideMode[] modes) {
        CompoundTag tag = new CompoundTag();
        for (RelativeSide face : RelativeSide.values()) {
            tag.putString(face.serializedName(), modes[face.ordinal()].serializedName());
        }
        return tag;
    }

    private void loadFaces(CompoundTag tag, Type type) {
        for (RelativeSide face : RelativeSide.values()) {
            if (tag.contains(face.serializedName(), Tag.TAG_STRING)) {
                SideMode mode = SideMode.bySerializedName(tag.getString(face.serializedName()));
                if (mode != null) {
                    copyMode(type, face, mode);
                }
            }
        }
    }
}
