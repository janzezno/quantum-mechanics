package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.physics.optics.ScreenGeometry;
import qmech.physics.optics.SlitExperiment;

/**
 * A powered source that sends one particle a tick out of its front while it has power and redstone control allows. It
 * keeps its {@link BeamTrace} while the layout holds (see {@link Beamline}); a new trace or setting rebuilds the slit
 * experiment or, for a laser with branching optics, the shared photon distribution. Its one setting steps through a
 * {@link SettingScale}: the laser's wavelength, the electron gun's energy.
 */
public abstract class BeamSourceBlockEntity extends BeamProjectorBlockEntity {

    public static final int CAPACITY = 10_000;
    /** The most FE neighbours may push in per tick: ten times a laser's draw. */
    public static final int MAX_RECEIVE = 200;
    public static final int HITS_PER_TICK = 1;

    public static final int DATA_SETTING = BASE_DATA_COUNT;
    public static final int DATA_STATUS = BASE_DATA_COUNT + 1;
    public static final int DATA_DISTANCE = BASE_DATA_COUNT + 2;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 3;

    private static final String TAG_SETTING = "setting";

    private int setting;
    @Nullable
    private BeamSetup setup;

    protected BeamSourceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int defaultSetting) {
        super(type, pos, state, CAPACITY, MAX_RECEIVE);
        this.setting = defaultSetting;
    }

    public abstract BeamParticle particle();

    public abstract SettingScale settingScale();

    /** Kinetic energy at the current setting. */
    public abstract double particleEnergyEv();

    protected abstract MenuType<BeamSourceMenu> menuType();

    /** In metres. */
    public double wavelength() {
        return particle().wavelength(particleEnergyEv());
    }

    @Override
    protected TracedBeam traceBeam(ServerLevel level, BlockPos pos, Direction facing) {
        BeamTrace trace = Beamline.trace(level, pos, facing);
        setup = null;
        int wavelengthNm = particle() == BeamParticle.PHOTON ? setting : 0;
        return new TracedBeam(trace, BeamDisplay.straight(pos, trace, wavelengthNm, 1));
    }

    @Override
    protected void emit(ServerLevel level, BeamTrace trace) {
        if (trace.status() == BeamStatus.OK && level.getBlockEntity(trace.target()) instanceof DetectionScreenBlockEntity screen) {
            if (setup == null) {
                setup = createSetup(trace);
            }
            screen.receive(level, setup, HITS_PER_TICK);
        }
    }

    private BeamSetup createSetup(BeamTrace beam) {
        ScreenGeometry screen = new ScreenGeometry(beam.distance(), DetectionScreenBlockEntity.WIDTH_METRES, DetectionScreenBlockEntity.BINS);
        return new BeamSetup(particle(), particleEnergyEv(), new SlitExperiment(wavelength(), beam.aperture(), screen, beam.distinguishability()));
    }

    /** Nanometres for the laser, electronvolts for the electron gun. */
    public int setting() {
        return setting;
    }

    public void setSetting(int value) {
        int snapped = settingScale().snap(value);
        if (snapped != setting) {
            setting = snapped;
            setup = null;
            invalidateTrace();
            setChanged();
        }
    }

    public void stepSetting(int steps) {
        setSetting(settingScale().step(setting, steps));
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_SETTING -> settingScale().indexOf(setting);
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
        return new BeamSourceMenu(menuType(), containerId, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_SETTING, setting);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_SETTING)) {
            setting = settingScale().snap(tag.getInt(TAG_SETTING));
            setup = null;
        }
    }
}
