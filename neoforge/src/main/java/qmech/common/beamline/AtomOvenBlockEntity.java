package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMBlockEntityTypes;

/**
 * An oven that boils silver and lets the vapour out through a slit; each atom's spin leaves maximally mixed. The
 * {@link SpinSetup} it hands the Spin Detector stays the same object until the trace changes, so a steady beam
 * allocates nothing per tick.
 */
public class AtomOvenBlockEntity extends BeamProjectorBlockEntity {

    public static final int CAPACITY = 10_000;
    /** The most FE neighbours may push in per tick: ten times its draw. */
    public static final int MAX_RECEIVE = 200;
    public static final int ENERGY_PER_TICK = 20;
    /** Through two filters a quarter arrive, so a z → x → z run collects 500 atoms in about 25 seconds, as a double-slit run does. */
    public static final int ATOMS_PER_TICK = 4;

    public static final int DATA_STATUS = BASE_DATA_COUNT;
    public static final int DATA_DISTANCE = BASE_DATA_COUNT + 1;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 2;

    @Nullable
    private SpinSetup setup;

    public AtomOvenBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.ATOM_OVEN.get(), pos, state, CAPACITY, MAX_RECEIVE);
    }

    @Override
    public int energyPerTick() {
        return ENERGY_PER_TICK;
    }

    @Override
    protected TracedBeam traceBeam(ServerLevel level, BlockPos pos, Direction facing) {
        BeamTrace trace = Beamline.traceAtoms(level, pos, facing);
        if (trace.status() != BeamStatus.ATOMS_DETECTED) {
            setup = null;
            return new TracedBeam(trace, BeamDisplay.EMPTY);
        }
        setup = Beamline.magnets(level, trace);
        double[] flux = setup.sequence().transmission();
        BeamDisplay.Builder display = new BeamDisplay.Builder(pos);
        int start = 0;
        int gap = 0;
        for (int i = 0; i < trace.cells().length; i++) {
            if (trace.states()[i].getBlock() instanceof SternGerlachMagnetBlock || i == trace.cells().length - 1) {
                display.add(trace.cells()[i], facing, i + 1 - start, flux[gap++]);
                start = i + 1;
            }
        }
        return new TracedBeam(trace, display.build(0));
    }

    @Override
    protected void emit(ServerLevel level, BeamTrace trace) {
        if (trace.status() == BeamStatus.ATOMS_DETECTED && level.getBlockEntity(trace.target()) instanceof SpinDetectorBlockEntity detector) {
            detector.receive(level, setup, ATOMS_PER_TICK);
        }
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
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
        return new AtomOvenMenu(containerId, this);
    }
}
