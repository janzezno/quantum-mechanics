package qmech.common.beamline;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMTags;
import qmech.common.energy.PhotonicGeneratorBlock;
import qmech.common.machine.MachineBlock;
import qmech.physics.optics.Complementarity;
import qmech.physics.optics.SlitAperture;

/**
 * Traces beams along a straight horizontal line, one block being one metre. A beam crosses air and blocks tagged
 * {@code qmech:beam_transparent}; anything else that isn't a component of its kind stops it.
 * <p>
 * {@link #trace} passes one Slit Plate and any number of Which-Path Detectors to a Detection Screen facing the source;
 * detectors count only after the slits, where there are two paths to tell apart. {@link #traceLight} ends on a
 * Photoelectric Cell, {@link #tracePower} on a Photonic Generator, and {@link #traceAtoms} passes Stern–Gerlach Magnets
 * to a Spin Detector.
 */
public final class Beamline {

    /** How far a beam reaches, in blocks. */
    public static final int MAX_LENGTH = 32;

    /** Bumped by every component change, so each source traces again on its next tick. Server thread only. */
    private static int componentEpoch;

    private Beamline() {
    }

    public static int componentEpoch() {
        return componentEpoch;
    }

    /** Call on the server whenever a component is placed, removed or changes a setting. */
    public static void componentsChanged() {
        componentEpoch++;
    }

    public static BeamTrace trace(Level level, BlockPos source, Direction direction) {
        int epoch = componentEpoch;
        List<BlockPos> cells = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        int slitStep = 0;
        SlitAperture aperture = null;
        double distinguishability = 0;
        BlockPos cell = source;
        for (int step = 1; step <= MAX_LENGTH; step++) {
            cell = cell.relative(direction);
            cells.add(cell);
            if (!level.isLoaded(cell)) {
                states.add(null);
                return end(BeamStatus.UNLOADED, direction, step, epoch, cells, states);
            }
            BlockState state = level.getBlockState(cell);
            states.add(state);
            if (state.getBlock() instanceof SlitPlateBlock) {
                if (!facesAlong(state, direction)) {
                    return end(BeamStatus.MISALIGNED, direction, step, epoch, cells, states);
                }
                if (aperture != null) {
                    return end(BeamStatus.EXTRA_SLIT_PLATE, direction, step, epoch, cells, states);
                }
                if (!(level.getBlockEntity(cell) instanceof SlitPlateBlockEntity plate)) {
                    return end(BeamStatus.BLOCKED, direction, step, epoch, cells, states);
                }
                aperture = plate.aperture();
                slitStep = step;
            } else if (state.getBlock() instanceof WhichPathDetectorBlock) {
                if (!facesAlong(state, direction)) {
                    return end(BeamStatus.MISALIGNED, direction, step, epoch, cells, states);
                }
                if (aperture != null && level.getBlockEntity(cell) instanceof WhichPathDetectorBlockEntity detector) {
                    distinguishability = Complementarity.combine(distinguishability, detector.distinguishability());
                }
            } else if (state.getBlock() instanceof DetectionScreenBlock) {
                if (state.getValue(BeamlineComponentBlock.FACING) != direction.getOpposite()) {
                    return end(BeamStatus.MISALIGNED, direction, step, epoch, cells, states);
                }
                if (aperture == null) {
                    return end(BeamStatus.NO_SLIT_PLATE, direction, step, epoch, cells, states);
                }
                return new BeamTrace(BeamStatus.OK, direction, step - slitStep, cell, aperture, distinguishability, epoch, cells.toArray(BlockPos[]::new),
                        states.toArray(BlockState[]::new));
            } else if (!state.isAir() && !state.is(QMTags.Blocks.BEAM_TRANSPARENT)) {
                return end(BeamStatus.BLOCKED, direction, step, epoch, cells, states);
            }
        }
        return end(BeamStatus.NO_SCREEN, direction, MAX_LENGTH, epoch, cells, states);
    }

    /** Beamline components stop light: a lamp has none of the coherence that slits need. */
    public static BeamTrace traceLight(Level level, BlockPos source, Direction direction) {
        int epoch = componentEpoch;
        List<BlockPos> cells = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        BlockPos cell = source;
        for (int step = 1; step <= MAX_LENGTH; step++) {
            cell = cell.relative(direction);
            cells.add(cell);
            if (!level.isLoaded(cell)) {
                states.add(null);
                return end(BeamStatus.UNLOADED, direction, step, epoch, cells, states);
            }
            BlockState state = level.getBlockState(cell);
            states.add(state);
            if (state.getBlock() instanceof PhotoelectricCellBlock) {
                if (state.getValue(BeamlineComponentBlock.FACING) != direction.getOpposite()) {
                    return end(BeamStatus.MISALIGNED, direction, step, epoch, cells, states);
                }
                return new BeamTrace(BeamStatus.LIT, direction, step, cell, null, 0, epoch, cells.toArray(BlockPos[]::new),
                        states.toArray(BlockState[]::new));
            }
            if (!state.isAir() && !state.is(QMTags.Blocks.BEAM_TRANSPARENT)) {
                return end(BeamStatus.BLOCKED, direction, step, epoch, cells, states);
            }
        }
        return end(BeamStatus.NO_CELL, direction, MAX_LENGTH, epoch, cells, states);
    }

    public static BeamTrace tracePower(Level level, BlockPos source, Direction direction) {
        int epoch = componentEpoch;
        List<BlockPos> cells = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        BlockPos cell = source;
        for (int step = 1; step <= MAX_LENGTH; step++) {
            cell = cell.relative(direction);
            cells.add(cell);
            if (!level.isLoaded(cell)) {
                states.add(null);
                return end(BeamStatus.UNLOADED, direction, step, epoch, cells, states);
            }
            BlockState state = level.getBlockState(cell);
            states.add(state);
            if (state.getBlock() instanceof PhotonicGeneratorBlock) {
                if (state.getValue(MachineBlock.FACING) != direction.getOpposite()) {
                    return end(BeamStatus.MISALIGNED, direction, step, epoch, cells, states);
                }
                return new BeamTrace(BeamStatus.POWERING, direction, step, cell, null, 0, epoch, cells.toArray(BlockPos[]::new),
                        states.toArray(BlockState[]::new));
            }
            if (!state.isAir() && !state.is(QMTags.Blocks.BEAM_TRANSPARENT)) {
                return end(BeamStatus.BLOCKED, direction, step, epoch, cells, states);
            }
        }
        return end(BeamStatus.NO_RECEIVER, direction, MAX_LENGTH, epoch, cells, states);
    }

    /** The trace holds only the path: the magnets' settings are read with {@link #magnets} on every trace. */
    public static BeamTrace traceAtoms(Level level, BlockPos source, Direction direction) {
        int epoch = componentEpoch;
        List<BlockPos> cells = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        BlockPos cell = source;
        for (int step = 1; step <= MAX_LENGTH; step++) {
            cell = cell.relative(direction);
            cells.add(cell);
            if (!level.isLoaded(cell)) {
                states.add(null);
                return end(BeamStatus.UNLOADED, direction, step, epoch, cells, states);
            }
            BlockState state = level.getBlockState(cell);
            states.add(state);
            if (state.getBlock() instanceof SternGerlachMagnetBlock) {
                if (!facesAlong(state, direction)) {
                    return end(BeamStatus.MISALIGNED, direction, step, epoch, cells, states);
                }
                if (!(level.getBlockEntity(cell) instanceof SternGerlachMagnetBlockEntity)) {
                    return end(BeamStatus.BLOCKED, direction, step, epoch, cells, states);
                }
            } else if (state.getBlock() instanceof SpinDetectorBlock) {
                if (state.getValue(BeamlineComponentBlock.FACING) != direction.getOpposite()) {
                    return end(BeamStatus.MISALIGNED, direction, step, epoch, cells, states);
                }
                return new BeamTrace(BeamStatus.ATOMS_DETECTED, direction, step, cell, null, 0, epoch, cells.toArray(BlockPos[]::new),
                        states.toArray(BlockState[]::new));
            } else if (!state.isAir() && !state.is(QMTags.Blocks.BEAM_TRANSPARENT)) {
                return end(BeamStatus.BLOCKED, direction, step, epoch, cells, states);
            }
        }
        return end(BeamStatus.NO_DETECTOR, direction, MAX_LENGTH, epoch, cells, states);
    }

    public static SpinSetup magnets(Level level, BeamTrace trace) {
        List<MagnetSetting> magnets = new ArrayList<>();
        for (int i = 0; i < trace.cells().length; i++) {
            BlockState state = trace.states()[i];
            if (state != null && state.getBlock() instanceof SternGerlachMagnetBlock
                    && level.getBlockEntity(trace.cells()[i]) instanceof SternGerlachMagnetBlockEntity magnet) {
                magnets.add(magnet.setting());
            }
        }
        return new SpinSetup(magnets);
    }

    private static boolean facesAlong(BlockState state, Direction direction) {
        return state.getValue(BeamlineComponentBlock.FACING).getAxis() == direction.getAxis();
    }

    private static BeamTrace end(BeamStatus status, Direction direction, int distance, int epoch, List<BlockPos> cells, List<@Nullable BlockState> states) {
        return new BeamTrace(status, direction, distance, null, null, 0, epoch, cells.toArray(BlockPos[]::new), states.toArray(BlockState[]::new));
    }
}
