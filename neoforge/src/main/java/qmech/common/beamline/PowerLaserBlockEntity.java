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
import qmech.common.energy.PhotonicGeneratorBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.physics.optics.DeBroglie;

/**
 * Sends FE across a gap as light to the front of a Photonic Generator ({@link Beamline#tracePower}). It draws up to
 * {@value #ENERGY_PER_TICK} FE per tick, or what its buffer holds below that, and puts {@link #WALL_PLUG_EFFICIENCY}
 * of the draw into the beam. Below {@value #LASING_THRESHOLD} FE per tick it doesn't lase, and the draw becomes heat.
 */
public class PowerLaserBlockEntity extends BeamProjectorBlockEntity {

    public static final int CAPACITY = 10_000;
    /** The most FE neighbours may push in per tick: a little over twice its draw. */
    public static final int MAX_RECEIVE = 200;
    public static final int ENERGY_PER_TICK = 80;
    public static final double WALL_PLUG_EFFICIENCY = 0.5;
    /** At full draw, in FE per tick. */
    public static final double LIGHT_PER_TICK = ENERGY_PER_TICK * WALL_PLUG_EFFICIENCY;
    /** The least FE per tick that makes it lase: a tenth of its rating. */
    public static final int LASING_THRESHOLD = 8;
    /** In nanometres. */
    public static final SettingScale WAVELENGTHS = SettingScale.linear(400, 700, 10);
    public static final int DEFAULT_WAVELENGTH_NM = 650;

    public static final int DATA_WAVELENGTH = BASE_DATA_COUNT;
    public static final int DATA_STATUS = BASE_DATA_COUNT + 1;
    public static final int DATA_DISTANCE = BASE_DATA_COUNT + 2;
    public static final int DATA_DRAW = BASE_DATA_COUNT + 3;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 4;

    private static final String TAG_WAVELENGTH = "wavelength";

    private int wavelengthNm = DEFAULT_WAVELENGTH_NM;

    public PowerLaserBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.POWER_LASER.get(), pos, state, CAPACITY, MAX_RECEIVE);
    }

    @Override
    public int energyPerTick() {
        return ENERGY_PER_TICK;
    }

    @Override
    protected int energyDraw(int stored) {
        return Math.min(stored, ENERGY_PER_TICK);
    }

    @Override
    protected boolean emitsAt(int draw) {
        return draw >= LASING_THRESHOLD;
    }

    @Override
    public BeamStatus status() {
        return !emitting() && drawPerTick() > 0 ? BeamStatus.BELOW_THRESHOLD : super.status();
    }

    /** In FE per tick; 0 when it isn't lasing. */
    public double lightPerTick() {
        return emitting() ? drawPerTick() * WALL_PLUG_EFFICIENCY : 0;
    }

    @Override
    protected TracedBeam traceBeam(ServerLevel level, BlockPos pos, Direction facing) {
        BeamTrace trace = Beamline.tracePower(level, pos, facing);
        return new TracedBeam(trace, BeamDisplay.straight(pos, trace, wavelengthNm, 1));
    }

    @Override
    protected void emit(ServerLevel level, BeamTrace trace) {
        if (trace.status() == BeamStatus.POWERING && level.getBlockEntity(trace.target()) instanceof PhotonicGeneratorBlockEntity generator) {
            generator.receiveBeam(lightPerTick(), wavelengthNm);
        }
    }

    public int wavelengthNm() {
        return wavelengthNm;
    }

    public double photonEnergyEv() {
        return DeBroglie.photonEnergyEv(wavelengthNm / 1e9);
    }

    public void setWavelength(int nm) {
        int snapped = WAVELENGTHS.snap(nm);
        if (snapped != wavelengthNm) {
            wavelengthNm = snapped;
            invalidateTrace();
            setChanged();
        }
    }

    public void stepWavelength(int steps) {
        setWavelength(WAVELENGTHS.step(wavelengthNm, steps));
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_WAVELENGTH -> WAVELENGTHS.indexOf(wavelengthNm);
            case DATA_STATUS -> status().ordinal();
            case DATA_DISTANCE -> distance();
            case DATA_DRAW -> drawPerTick();
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new PowerLaserMenu(containerId, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_WAVELENGTH, wavelengthNm);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_WAVELENGTH)) {
            wavelengthNm = WAVELENGTHS.snap(tag.getInt(TAG_WAVELENGTH));
        }
    }
}
