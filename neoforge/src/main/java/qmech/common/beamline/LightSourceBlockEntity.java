package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMBlockEntityTypes;

/**
 * A mercury-vapour lamp with a filter wheel. It shines onto the Photoelectric Cell it reaches
 * ({@link Beamline#traceLight}), one photon per tick for each percent of intensity. The {@link LightSetup} it hands the
 * cell stays the same object until a setting changes, so a steady light allocates nothing per tick.
 */
public class LightSourceBlockEntity extends BeamProjectorBlockEntity {

    public static final int CAPACITY = 10_000;
    /** The most FE neighbours may push in per tick: twenty times its draw. */
    public static final int MAX_RECEIVE = 200;
    public static final int ENERGY_PER_TICK = 10;
    /** Intensities in percent; each percent is one photon per tick. */
    public static final SettingScale INTENSITIES = SettingScale.linear(10, 100, 10);
    public static final int DEFAULT_INTENSITY = 100;

    public static final int DATA_FILTER = BASE_DATA_COUNT;
    public static final int DATA_INTENSITY = BASE_DATA_COUNT + 1;
    public static final int DATA_STATUS = BASE_DATA_COUNT + 2;
    public static final int DATA_DISTANCE = BASE_DATA_COUNT + 3;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 4;

    private static final String TAG_FILTER = "filter";
    private static final String TAG_INTENSITY = "intensity";

    private LightFilter filter = LightFilter.NONE;
    private int intensity = DEFAULT_INTENSITY;
    @Nullable
    private LightSetup setup;

    public LightSourceBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.LIGHT_SOURCE.get(), pos, state, CAPACITY, MAX_RECEIVE);
    }

    @Override
    public int energyPerTick() {
        return ENERGY_PER_TICK;
    }

    @Override
    protected TracedBeam traceBeam(ServerLevel level, BlockPos pos, Direction facing) {
        BeamTrace trace = Beamline.traceLight(level, pos, facing);
        return new TracedBeam(trace, BeamDisplay.straight(pos, trace, filter.wavelengthNm(), intensity / 100.0));
    }

    @Override
    protected void emit(ServerLevel level, BeamTrace trace) {
        if (trace.status() == BeamStatus.LIT && level.getBlockEntity(trace.target()) instanceof PhotoelectricCellBlockEntity cell) {
            if (setup == null) {
                setup = new LightSetup(filter, intensity);
            }
            cell.receive(level, setup, intensity);
        }
    }

    public LightFilter filter() {
        return filter;
    }

    public void setFilter(LightFilter value) {
        if (value != filter) {
            filter = value;
            setup = null;
            invalidateTrace();
            setChanged();
        }
    }

    public void stepFilter(int steps) {
        setFilter(LightFilter.byId(Math.clamp(filter.ordinal() + steps, 0, LightFilter.values().length - 1)));
    }

    public int intensity() {
        return intensity;
    }

    public void setIntensity(int value) {
        int snapped = INTENSITIES.snap(value);
        if (snapped != intensity) {
            intensity = snapped;
            setup = null;
            invalidateTrace();
            setChanged();
        }
    }

    public void stepIntensity(int steps) {
        setIntensity(INTENSITIES.step(intensity, steps));
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_FILTER -> filter.ordinal();
            case DATA_INTENSITY -> INTENSITIES.indexOf(intensity);
            case DATA_STATUS -> status().ordinal();
            case DATA_DISTANCE -> distance();
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new LightSourceMenu(containerId, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString(TAG_FILTER, filter.getSerializedName());
        tag.putInt(TAG_INTENSITY, intensity);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_FILTER)) {
            filter = LightFilter.bySerializedName(tag.getString(TAG_FILTER));
        }
        if (tag.contains(TAG_INTENSITY)) {
            intensity = INTENSITIES.snap(tag.getInt(TAG_INTENSITY));
        }
        setup = null;
    }
}
