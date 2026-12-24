package qmech.common.beamline;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMTags;
import qmech.common.registries.QMBlocks;
import qmech.physics.optics.HitDistribution;
import qmech.physics.optics.OpticalModes;

/** Traces and solves one laser's horizontal network in a single pass over its components, never route by route. */
final class Interferometer {

    static final int MAX_OUTPUTS = 8;
    // Every cell of a complete network belongs to at least one of the source-to-output paths obtained by
    // following transmission at each recombination. Bound incomplete and cyclic builds too.
    static final int MAX_CELLS = MAX_OUTPUTS * Beamline.MAX_LENGTH;
    private static final int NO_FILTER = -1;
    private static final int MIXED = -2;

    private final Level level;
    private final List<BlockPos> cells = new ArrayList<>();
    private final List<@Nullable BlockState> states = new ArrayList<>();
    private final Map<Input, Node> splitters = new HashMap<>();
    private final List<Node> order = new ArrayList<>();
    private BeamStatus status = BeamStatus.PHOTONS;
    private int distance;
    private int outputs;
    private double distinguishability = 1;
    private boolean eraser;

    Interferometer(Level level) {
        this.level = level;
    }

    /** The straight tracer stops at the first optical part. Only lasers can continue through it. */
    static boolean startsAt(BeamTrace straight) {
        if (straight.status() != BeamStatus.BLOCKED) {
            return false;
        }
        BlockState last = straight.states()[straight.states().length - 1];
        return last.getBlock() instanceof ReflectorBlock || last.getBlock() instanceof PhaseShifterBlock
                || last.getBlock() instanceof PolarizerBlock || last.getBlock() instanceof WavePlateBlock
                || last.getBlock() instanceof SinglePhotonDetectorBlock;
    }

    BeamTrace trace(BlockPos source, Direction direction) {
        Node first = visit(source, direction, 0);
        if (first != null) {
            distance = first.firstLength + first.remaining;
        }
        return new BeamTrace(status, direction, distance, null, null, 0, Beamline.componentEpoch(),
                cells.toArray(BlockPos[]::new), states.toArray(BlockState[]::new));
    }

    @Nullable
    private Node visit(BlockPos from, Direction direction, int travelled) {
        BlockPos pos = from;
        for (int step = 1; travelled + step <= Beamline.MAX_LENGTH; step++) {
            pos = pos.relative(direction);
            distance = travelled + step;
            if (cells.size() >= MAX_CELLS) {
                return fail(BeamStatus.TOO_MANY_OUTPUTS);
            }
            cells.add(pos);
            if (!level.isLoaded(pos)) {
                states.add(null);
                return fail(BeamStatus.UNLOADED);
            }
            BlockState state = level.getBlockState(pos);
            states.add(state);
            if (state.isAir() || state.is(QMTags.Blocks.BEAM_TRANSPARENT)) {
                continue;
            }
            Node node = new Node(pos, direction, state, step);
            if (state.getBlock() instanceof ReflectorBlock) {
                Direction turn = ReflectorBlock.reflected(state, direction);
                if (state.is(QMBlocks.BEAM_SPLITTER.get())) {
                    Node previous = splitters.get(new Input(pos, direction));
                    if (previous != null) {
                        if (previous.remaining < 0) {
                            return fail(BeamStatus.LOOP);
                        }
                        if (distance + previous.remaining > Beamline.MAX_LENGTH) {
                            distance = Beamline.MAX_LENGTH;
                            return fail(BeamStatus.NO_PHOTON_DETECTOR);
                        }
                        previous.secondLength = step;
                        return previous;
                    }
                    splitters.put(new Input(pos, direction), node);
                    splitters.put(new Input(pos, turn), node);
                    node.straight = visit(pos, direction, travelled + step);
                    if (status != BeamStatus.PHOTONS) {
                        return null;
                    }
                }
                node.turned = visit(pos, turn, travelled + step);
            } else if (state.getBlock() instanceof PhaseShifterBlock) {
                if (state.getValue(BeamlineComponentBlock.FACING).getAxis() != direction.getAxis()) {
                    return fail(BeamStatus.MISALIGNED);
                }
                if (!(level.getBlockEntity(pos) instanceof PhaseShifterBlockEntity plate)) {
                    return fail(BeamStatus.BLOCKED);
                }
                node.phase = plate.phase();
                node.straight = visit(pos, direction, travelled + step);
            } else if (state.getBlock() instanceof PolarizerBlock || state.getBlock() instanceof WavePlateBlock) {
                Direction facing = state.getValue(BeamlineComponentBlock.FACING);
                if (facing.getAxis() != direction.getAxis()) {
                    return fail(BeamStatus.MISALIGNED);
                }
                BlockEntity filter = level.getBlockEntity(pos);
                if (filter instanceof PolarizerBlockEntity polarizer) {
                    node.plate = Plate.POLARIZER;
                    node.phase = frameAngle(polarizer.axis(), facing, direction);
                } else if (filter instanceof WavePlateBlockEntity plate) {
                    node.plate = plate.halfWave() ? Plate.HALF_WAVE : Plate.QUARTER_WAVE;
                    node.phase = frameAngle(plate.axis(), facing, direction);
                } else {
                    return fail(BeamStatus.BLOCKED);
                }
                node.straight = visit(pos, direction, travelled + step);
            } else if (state.getBlock() instanceof SinglePhotonDetectorBlock) {
                if (state.getValue(BeamlineComponentBlock.FACING) != direction.getOpposite()) {
                    return fail(BeamStatus.MISALIGNED);
                }
                if (!(level.getBlockEntity(pos) instanceof SinglePhotonDetectorBlockEntity)) {
                    return fail(BeamStatus.BLOCKED);
                }
                if (++outputs > MAX_OUTPUTS) {
                    return fail(BeamStatus.TOO_MANY_OUTPUTS);
                }
            } else {
                return fail(BeamStatus.BLOCKED);
            }
            if (status != BeamStatus.PHOTONS) {
                return null;
            }
            node.remaining = length(node.straight, direction);
            if (node.turned != null) {
                node.remaining = Math.max(node.remaining, length(node.turned, node.turn()));
            }
            order.add(node);
            return node;
        }
        distance = Beamline.MAX_LENGTH;
        return fail(BeamStatus.NO_PHOTON_DETECTOR);
    }

    /**
     * A block's angle (looking at its front, clockwise from up; mirrored through the back) in the solver's frame for a beam
     * travelling in {@code direction}, whose horizontal axis is the right-hand side along x and the left-hand side along z.
     * Degrees from 0 to 179.
     */
    static int frameAngle(int degrees, Direction facing, Direction direction) {
        boolean throughFront = direction == facing.getOpposite();
        boolean alongX = direction.getAxis() == Direction.Axis.X;
        return Math.floorMod(throughFront == alongX ? degrees : -degrees, 180);
    }

    private static int length(@Nullable Node next, Direction direction) {
        return next == null ? 0 : next.remaining + (direction == next.direction ? next.firstLength : next.secondLength);
    }

    @Nullable
    private Node fail(BeamStatus problem) {
        status = problem;
        return null;
    }

    /** One position and one optical setting per component, in deterministic traversal order. */
    long[] layout(int wavelengthNm) {
        long[] layout = new long[1 + 2 * order.size()];
        layout[0] = wavelengthNm;
        int index = 1;
        for (Node node : order) {
            layout[index++] = node.pos.asLong();
            layout[index++] = node.setting();
        }
        return layout;
    }

    static int splitters(long[] layout) {
        int splitters = 0;
        for (int i = 2; i < layout.length; i += 2) {
            if (layout[i] <= Node.SPLITTER && layout[i] > Node.SPLITTER - 4) {
                splitters++;
            }
        }
        return splitters;
    }

    /** Output indices follow the transmitted paths through each splitter. */
    HitDistribution solve(double wavelength, long[] detectors, BeamDisplay.Builder display) {
        OpticalModes modes = new OpticalModes(outputs, wavelength, 0);
        // Per path: the polarizer angle seen since the last splitter, NO_FILTER, or MIXED for anything else that filters.
        int[] filters = new int[outputs];
        Arrays.fill(filters, NO_FILTER);
        int eraserAngle = NO_FILTER;
        boolean erasing = true;
        double visibility = 0;
        boolean met = false;
        int nextPath = 1;
        order.getLast().first = 0;
        for (Node node : order.reversed()) {
            int path = node.first;
            // Read each input before the element acts. At recombination the two arms have distinct directions and powers.
            display.add(node.pos, node.direction, node.firstLength, modes.power(path));
            modes.propagate(path, node.firstLength);
            if (node.turned != null) {
                if (node.straight == null) {
                    modes.mirror(path);
                    node.turned.accept(node.turn(), path);
                } else {
                    int other = node.second;
                    if (other < 0) {
                        other = nextPath++;
                    } else {
                        display.add(node.pos, node.turn(), node.secondLength, modes.power(other));
                        modes.propagate(other, node.secondLength);
                        // Upstream splitters come first, so the last value is where the last two beams meet.
                        visibility = modes.visibility(path, other);
                        met = true;
                    }
                    modes.beamSplitter(path, other, 0.5);
                    filters[path] = NO_FILTER;
                    filters[other] = NO_FILTER;
                    node.straight.accept(node.direction, path);
                    node.turned.accept(node.turn(), other);
                }
            } else if (node.straight != null) {
                double angle = Math.toRadians(node.phase);
                switch (node.plate) {
                    case PHASE -> modes.phaseShift(path, angle);
                    case POLARIZER -> {
                        modes.polarizer(path, angle);
                        filters[path] = filters[path] == NO_FILTER ? node.phase : MIXED;
                    }
                    case QUARTER_WAVE, HALF_WAVE -> {
                        modes.wavePlate(path, angle, node.plate == Plate.HALF_WAVE ? Math.PI : Math.PI / 2);
                        filters[path] = MIXED;
                    }
                }
                node.straight.accept(node.direction, path);
            } else {
                detectors[path] = node.pos.asLong();
                if (filters[path] < 0 || (eraserAngle != NO_FILTER && eraserAngle != filters[path])) {
                    erasing = false;
                }
                eraserAngle = filters[path];
            }
        }
        distinguishability = met ? Math.sqrt(Math.max(0, 1 - visibility * visibility)) : 1;
        eraser = erasing;
        return HitDistribution.of(modes.probabilities());
    }

    /** D = √(1 − V²) where the last two beams meet; 1 when no two beams meet, since the port then tells the path. */
    double distinguishability() {
        return distinguishability;
    }

    /** Whether, after the last splitter on its route, every detector sees exactly one Polarizer, all at one frame angle, and no Wave Plate. */
    boolean eraser() {
        return eraser;
    }

    int outputs() {
        return outputs;
    }

    private record Input(BlockPos pos, Direction direction) {
    }

    /** What a component with one input and one output does. Its layout code adds the angle in degrees to an offset. */
    private enum Plate {
        PHASE(0),
        POLARIZER(1_000),
        QUARTER_WAVE(2_000),
        HALF_WAVE(3_000);

        private final int offset;

        Plate(int offset) {
            this.offset = offset;
        }
    }

    /**
     * A component and the lengths of its incoming segments. Only a splitter can have two inputs.
     * The first input defines the straight direction. During the solve each upstream node assigns
     * the path index for its own edge, leaving -1 for an empty splitter input.
     */
    private static final class Node {
        // Layout codes reserve nonnegative values for plate angles (Plate offsets) and four directions per reflector.
        private static final int DETECTOR = -1;
        private static final int MIRROR = -2;
        private static final int SPLITTER = -6;

        private final BlockPos pos;
        private final Direction direction;
        private final BlockState state;
        private final int firstLength;
        private int secondLength;
        private int remaining = -1;
        // The phase of a Phase Shifter, or the axis of a polarizer or wave plate in the solver's frame, in degrees.
        private int phase;
        private Plate plate = Plate.PHASE;
        private int first = -1;
        private int second = -1;
        @Nullable
        private Node straight;
        @Nullable
        private Node turned;

        private Node(BlockPos pos, Direction direction, BlockState state, int firstLength) {
            this.pos = pos;
            this.direction = direction;
            this.state = state;
            this.firstLength = firstLength;
        }

        private Direction turn() {
            return ReflectorBlock.reflected(state, direction);
        }

        private void accept(Direction incoming, int path) {
            if (incoming == direction) {
                first = path;
            } else {
                second = path;
            }
        }

        private int setting() {
            if (turned == null) {
                return straight == null ? DETECTOR : plate.offset + phase;
            }
            return (straight == null ? MIRROR : SPLITTER) - turn().get2DDataValue();
        }
    }
}
