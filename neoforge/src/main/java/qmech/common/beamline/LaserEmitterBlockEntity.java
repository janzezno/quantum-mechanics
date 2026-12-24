package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMMenuTypes;
import qmech.physics.optics.DeBroglie;
import qmech.physics.optics.HitDistribution;

/**
 * A laser of adjustable wavelength across the visible spectrum, attenuated to single photons.
 */
public class LaserEmitterBlockEntity extends BeamSourceBlockEntity {

    /** In nanometres. */
    public static final SettingScale WAVELENGTHS = SettingScale.linear(400, 700, 10);
    public static final int DEFAULT_WAVELENGTH_NM = 650;
    public static final int ENERGY_PER_TICK = 20;

    private static final String TAG_RUN = "photonRun";

    @Nullable
    private PhotonRun run;
    @Nullable
    private HitDistribution distribution;

    public LaserEmitterBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.LASER_EMITTER.get(), pos, state, DEFAULT_WAVELENGTH_NM);
    }

    @Override
    public BeamParticle particle() {
        return BeamParticle.PHOTON;
    }

    @Override
    public SettingScale settingScale() {
        return WAVELENGTHS;
    }

    @Override
    public int energyPerTick() {
        return ENERGY_PER_TICK;
    }

    /** The wavelength exactly as set, rather than through the photon energy. */
    @Override
    public double wavelength() {
        // Divided rather than multiplied by 1e-9, so it rounds correctly.
        return setting() / 1e9;
    }

    @Override
    public double particleEnergyEv() {
        return DeBroglie.photonEnergyEv(wavelength());
    }

    @Override
    protected MenuType<BeamSourceMenu> menuType() {
        return QMMenuTypes.LASER_EMITTER.get();
    }

    @Override
    protected TracedBeam traceBeam(ServerLevel level, BlockPos pos, Direction facing) {
        TracedBeam straight = super.traceBeam(level, pos, facing);
        if (!Interferometer.startsAt(straight.trace())) {
            return straight;
        }
        Interferometer network = new Interferometer(level);
        BeamTrace trace = network.trace(pos, facing);
        BeamDisplay.Builder display = new BeamDisplay.Builder(pos);
        if (trace.status() == BeamStatus.PHOTONS) {
            long[] layout = network.layout(setting());
            long[] detectors = new long[network.outputs()];
            distribution = network.solve(wavelength(), detectors, display);
            // Marking and eraser follow from the layout, so a matching run already has them, unless it predates them.
            if (run == null || !run.matches(layout, detectors) || run.distinguishability() != network.distinguishability()
                    || run.eraser() != network.eraser()) {
                run = new PhotonRun(layout, detectors, level.getRandom().nextLong(), network.distinguishability(), network.eraser());
            }
            for (long detector : detectors) {
                if (level.getBlockEntity(BlockPos.of(detector)) instanceof SinglePhotonDetectorBlockEntity counter) {
                    counter.connect(pos);
                }
            }
        }
        return new TracedBeam(trace, display.build(setting()));
    }

    @Override
    protected void emit(ServerLevel level, BeamTrace trace) {
        if (trace.status() == BeamStatus.PHOTONS && run != null && distribution != null) {
            run.emit(distribution);
            // The FE draw already marks the laser dirty at the end of this tick.
        } else {
            super.emit(level, trace);
        }
    }

    @Nullable
    PhotonRun runAt(BlockPos detector) {
        return run != null && run.port(detector) >= 0 ? run : null;
    }

    /** Photons sent in the shared run, including those absorbed before reaching a port. */
    public long emitted() {
        return run == null ? 0 : run.emitted();
    }

    void clearRun(BlockPos detector) {
        PhotonRun current = runAt(detector);
        if (current != null && level instanceof ServerLevel server) {
            current.clear(server.getRandom().nextLong());
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (run != null) {
            tag.put(TAG_RUN, run.save());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        run = tag.contains(TAG_RUN) ? PhotonRun.load(tag.getCompound(TAG_RUN)) : null;
        distribution = null;
    }
}
