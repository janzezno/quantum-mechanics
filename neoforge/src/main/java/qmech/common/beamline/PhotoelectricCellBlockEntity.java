package qmech.common.beamline;

import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.physics.optics.PhotoelectricCell;
import qmech.physics.optics.PhotoelectricEffect;

/**
 * A Photoelectric Cell and the run its electrometer records. The anode settles at the stopping voltage {@code hf − φ}
 * (see {@link PhotoelectricCell}). A run is one {@link LightSetup}: new light, or Discharge, starts a run with a fresh
 * seed. A loaded run carries on from its photon count, so its electrons stay determined by the seed.
 */
public class PhotoelectricCellBlockEntity extends BlockEntity implements MenuProvider {

    public static final double WORK_FUNCTION_EV = PhotoelectricEffect.SODIUM_WORK_FUNCTION_EV;
    /** The share of photons above the threshold that eject an electron. */
    public static final double QUANTUM_EFFICIENCY = 0.1;
    /**
     * How much each electron raises the anode, in volts. Small enough that the reading settles within a millivolt of
     * {@code hf − φ}; large enough that full intensity settles it in about half a minute even under ultraviolet light.
     */
    public static final double VOLTAGE_STEP = 0.001;

    /** The run's light: its filter's ordinal plus one, or 0 before the first photon. */
    public static final int DATA_FILTER = 0;
    public static final int DATA_INTENSITY = 1;
    public static final int DATA_PHOTONS_LOW = 2;
    public static final int DATA_PHOTONS_HIGH = 3;
    public static final int DATA_ELECTRONS_LOW = 4;
    public static final int DATA_ELECTRONS_HIGH = 5;
    public static final int DATA_MICROVOLTS = 6;
    public static final int DATA_COUNT = 7;

    private static final long SEED_MIX = 0x9E3779B97F4A7C15L;

    private static final String TAG_SETUP = "setup";
    private static final String TAG_RUN = "run";
    private static final String TAG_SEED = "seed";
    private static final String TAG_PHOTONS = "photons";
    private static final String TAG_ELECTRONS = "electrons";
    private static final String TAG_VOLTAGE = "voltage";

    @Nullable
    private LightSetup setup;
    private int run;
    private long seed;
    private PhotoelectricCell cell = newCell();
    @Nullable
    private RandomGenerator random;
    @Nullable
    private Long nextSeed;
    private final ContainerData menuData = new MenuData();

    public PhotoelectricCellBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.PHOTOELECTRIC_CELL.get(), pos, state);
    }

    private static PhotoelectricCell newCell() {
        return new PhotoelectricCell(WORK_FUNCTION_EV, QUANTUM_EFFICIENCY, VOLTAGE_STEP);
    }

    public void receive(ServerLevel level, LightSetup light, int photons) {
        if (!light.equals(setup)) {
            startRun(level, light);
        }
        if (random == null) {
            random = new SplittableRandom(seed ^ (cell.photons() * SEED_MIX));
        }
        cell.illuminate(light.filter().sharedPhotonEnergiesEv(), photons, random);
        setChanged();
    }

    public void discharge(ServerLevel level) {
        if (setup != null) {
            startRun(level, setup);
        }
    }

    public void seedNextRun(long seed) {
        this.nextSeed = seed;
    }

    private void startRun(ServerLevel level, LightSetup light) {
        setup = light;
        run++;
        seed = nextSeed != null ? nextSeed : level.getRandom().nextLong();
        nextSeed = null;
        cell = newCell();
        random = null;
        setChanged();
    }

    @Nullable
    public LightSetup setup() {
        return setup;
    }

    public int run() {
        return run;
    }

    public long photons() {
        return cell.photons();
    }

    public long electrons() {
        return cell.electrons();
    }

    /** The electrometer's reading, in volts. */
    public double voltage() {
        return cell.voltage();
    }

    public ContainerData menuData() {
        return menuData;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new PhotoelectricCellMenu(containerId, this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (setup != null) {
            tag.put(TAG_SETUP, setup.save());
        }
        tag.putInt(TAG_RUN, run);
        tag.putLong(TAG_SEED, seed);
        tag.putLong(TAG_PHOTONS, cell.photons());
        tag.putLong(TAG_ELECTRONS, cell.electrons());
        tag.putDouble(TAG_VOLTAGE, cell.voltage());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        setup = tag.contains(TAG_SETUP) ? LightSetup.load(tag.getCompound(TAG_SETUP)) : null;
        run = tag.getInt(TAG_RUN);
        seed = tag.getLong(TAG_SEED);
        try {
            cell = new PhotoelectricCell(WORK_FUNCTION_EV, QUANTUM_EFFICIENCY, VOLTAGE_STEP, tag.getLong(TAG_PHOTONS), tag.getLong(TAG_ELECTRONS),
                    tag.getDouble(TAG_VOLTAGE));
        } catch (IllegalArgumentException e) {
            QuantumMechanics.LOGGER.warn("Discharging a Photoelectric Cell with an impossible saved run {}: {}", tag, e.getMessage());
            cell = newCell();
        }
        random = null;
    }

    private final class MenuData implements ContainerData {

        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_FILTER -> setup != null ? setup.filter().ordinal() + 1 : 0;
                case DATA_INTENSITY -> setup != null ? setup.intensity() : 0;
                case DATA_PHOTONS_LOW -> (int) cell.photons();
                case DATA_PHOTONS_HIGH -> (int) (cell.photons() >>> 32);
                case DATA_ELECTRONS_LOW -> (int) cell.electrons();
                case DATA_ELECTRONS_HIGH -> (int) (cell.electrons() >>> 32);
                case DATA_MICROVOLTS -> (int) Math.round(cell.voltage() * 1e6);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Server side: read from the cell, never written by the menu.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    }
}
