package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.research.InterferometerResult;

/**
 * Reads one port of a shared laser run. Only the source address is stored here, so saving the two chunks
 * at different times can never give the two ports different photon totals.
 */
public class SinglePhotonDetectorBlockEntity extends BlockEntity implements MenuProvider {

    // Counts take two values each, low half first.
    public static final int DATA_HITS = 0;
    public static final int DATA_EMITTED = 2;
    public static final int DATA_ABSORBED = 4;
    /** The run's detectors; 0 while this detector belongs to no run. */
    public static final int DATA_OUTPUTS = 6;
    public static final int DATA_SPLITTERS = 7;
    public static final int DATA_WAVELENGTH = 8;
    /** The run's distinguishability as the two halves of its IEEE bits, low half first, so the client reads it exactly. */
    public static final int DATA_DISTINGUISHABILITY = 9;
    public static final int DATA_ERASER = 11;
    public static final int DATA_COUNT = 12;
    private static final String TAG_SOURCE = "source";

    @Nullable
    private BlockPos source;

    public SinglePhotonDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.SINGLE_PHOTON_DETECTOR.get(), pos, state);
    }

    void connect(BlockPos laser) {
        if (!laser.equals(source)) {
            source = laser.immutable();
            setChanged();
        }
    }

    @Nullable
    private LaserEmitterBlockEntity laser() {
        if (source != null && level != null && level.isLoaded(source) && level.getBlockEntity(source) instanceof LaserEmitterBlockEntity laser) {
            return laser;
        }
        return null;
    }

    @Nullable
    private PhotonRun run() {
        LaserEmitterBlockEntity laser = laser();
        return laser == null ? null : laser.runAt(worldPosition);
    }

    public long hits() {
        PhotonRun run = run();
        return run == null ? 0 : run.hits(run.port(worldPosition));
    }

    public long emitted() {
        PhotonRun run = run();
        return run == null ? 0 : run.emitted();
    }

    public long absorbed() {
        PhotonRun run = run();
        return run == null ? 0 : run.absorbed();
    }

    /** Itself included; 0 while it belongs to no run. */
    public int outputs() {
        PhotonRun run = run();
        return run == null ? 0 : run.outputs();
    }

    public int splitters() {
        PhotonRun run = run();
        return run == null ? 0 : run.splitters();
    }

    /** In nanometres; 0 while this detector belongs to no run. */
    public int wavelengthNm() {
        PhotonRun run = run();
        return run == null ? 0 : run.wavelengthNm();
    }

    /** See {@link InterferometerResult#distinguishability()}; 0 while this detector belongs to no run. */
    public double distinguishability() {
        PhotonRun run = run();
        return run == null ? 0 : run.distinguishability();
    }

    public boolean eraser() {
        PhotonRun run = run();
        return run != null && run.eraser();
    }

    /** Clears all ports, including a dark port which has yet to see a photon. */
    public void clear() {
        LaserEmitterBlockEntity laser = laser();
        if (laser != null) {
            laser.clearRun(worldPosition);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            Beamline.componentsChanged();
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
            Beamline.componentsChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (source != null) {
            tag.putLong(TAG_SOURCE, source.asLong());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        source = tag.contains(TAG_SOURCE) ? BlockPos.of(tag.getLong(TAG_SOURCE)) : null;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new SinglePhotonDetectorMenu(containerId, this);
    }

    public ContainerData menuData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case DATA_OUTPUTS -> outputs();
                    case DATA_SPLITTERS -> splitters();
                    case DATA_WAVELENGTH -> wavelengthNm();
                    case DATA_ERASER -> eraser() ? 1 : 0;
                    case DATA_DISTINGUISHABILITY, DATA_DISTINGUISHABILITY + 1 -> {
                        long bits = Double.doubleToRawLongBits(distinguishability());
                        yield index == DATA_DISTINGUISHABILITY ? (int) bits : (int) (bits >>> 32);
                    }
                    default -> {
                        long count = index < DATA_EMITTED ? hits() : index < DATA_ABSORBED ? emitted() : absorbed();
                        yield index % 2 == 0 ? (int) count : (int) (count >>> 32);
                    }
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }
}
