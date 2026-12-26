package qmech.common.multiblock;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * A horizontal controller at the origin, facing north in the definition. Only listed offsets matter.
 * The manual and the formation check use the same rotated cells. A cell belongs to one structure at most: two complete
 * structures of the same pattern that share a cell both fail to form.
 */
public final class MultiblockPattern {

    private final Block controller;
    private final EnumMap<Direction, List<Cell>> layouts = new EnumMap<>(Direction.class);
    /** For each front, where another controller would stand to share a cell. */
    private final EnumMap<Direction, List<Neighbour>> neighbours = new EnumMap<>(Direction.class);

    public MultiblockPattern(Block controller, List<Cell> parts) {
        this.controller = controller;
        List<Cell> cells = new ArrayList<>();
        cells.add(new Cell(BlockPos.ZERO, controller, Direction.NORTH));
        cells.addAll(parts);
        Set<BlockPos> occupied = new HashSet<>();
        for (Cell cell : cells) {
            if (!occupied.add(cell.offset())) {
                throw new IllegalArgumentException("Two multiblock cells at " + cell.offset());
            }
        }
        for (Rotation rotation : Rotation.values()) {
            layouts.put(rotation.rotate(Direction.NORTH), cells.stream().map(cell -> cell.rotate(rotation)).toList());
        }
        for (Map.Entry<Direction, List<Cell>> layout : layouts.entrySet()) {
            neighbours.put(layout.getKey(), neighboursOf(layout.getValue()));
        }
    }

    /** Controllers inside the structure are ruled out by its own cells, which hold other blocks once they match. */
    private List<Neighbour> neighboursOf(List<Cell> own) {
        Set<BlockPos> occupied = new HashSet<>();
        own.forEach(cell -> occupied.add(cell.offset()));
        Map<BlockPos, Set<Direction>> found = new LinkedHashMap<>();
        for (Map.Entry<Direction, List<Cell>> other : layouts.entrySet()) {
            for (Cell mine : own) {
                for (Cell theirs : other.getValue()) {
                    BlockPos offset = mine.offset().subtract(theirs.offset());
                    if (!occupied.contains(offset) && mine.canShare(theirs)) {
                        found.computeIfAbsent(offset, key -> EnumSet.noneOf(Direction.class)).add(other.getKey());
                    }
                }
            }
        }
        return found.entrySet().stream().map(entry -> new Neighbour(entry.getKey(), entry.getValue())).toList();
    }

    public List<Cell> cells(Direction front) {
        List<Cell> cells = layouts.get(front);
        if (cells == null) {
            throw new IllegalArgumentException("Expected a horizontal controller facing, got " + front);
        }
        return cells;
    }

    /**
     * First mismatch in definition order, then the first cell shared with another complete structure, or null if the
     * whole structure is present, loaded and its own.
     */
    @Nullable
    public Mismatch check(ServerLevel level, BlockPos controller, Direction front) {
        Mismatch missing = firstMissing(level, controller, front);
        if (missing != null) {
            return missing;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Neighbour neighbour : neighbours.get(front)) {
            pos.setWithOffset(controller, neighbour.offset());
            BlockState state = stateNow(level, pos);
            if (state == null || !state.is(this.controller)) {
                continue;
            }
            Direction otherFront = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            if (neighbour.fronts().contains(otherFront) && firstMissing(level, pos, otherFront) == null) {
                return shared(level, controller, front, pos.immutable(), otherFront);
            }
        }
        return null;
    }

    @Nullable
    private Mismatch firstMissing(ServerLevel level, BlockPos controller, Direction front) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Cell cell : cells(front)) {
            pos.setWithOffset(controller, cell.offset());
            BlockState actual = stateNow(level, pos);
            if (actual == null || !cell.matches(actual)) {
                return new Mismatch(pos.immutable(), cell.previewState(), actual, null);
            }
        }
        return null;
    }

    private Mismatch shared(ServerLevel level, BlockPos controller, Direction front, BlockPos other, Direction otherFront) {
        Set<BlockPos> theirs = new HashSet<>();
        cells(otherFront).forEach(cell -> theirs.add(other.offset(cell.offset())));
        for (Cell cell : cells(front)) {
            BlockPos pos = controller.offset(cell.offset());
            if (theirs.contains(pos)) {
                return new Mismatch(pos, cell.previewState(), stateNow(level, pos), other);
            }
        }
        throw new IllegalStateException("No cell shared with " + other);
    }

    /**
     * The controllers of the structures that have the block at pos in one of their cells, complete or not: every position
     * where a controller stands where one would.
     */
    public List<BlockPos> findControllers(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        List<BlockPos> controllers = new ArrayList<>();
        for (Map.Entry<Direction, List<Cell>> layout : layouts.entrySet()) {
            for (Cell cell : layout.getValue()) {
                if (cell.offset().equals(BlockPos.ZERO) || !cell.matches(state)) {
                    continue;
                }
                BlockPos controller = pos.subtract(cell.offset());
                if (!controllers.contains(controller) && layout.getValue().getFirst().matches(level.getBlockState(controller))) {
                    controllers.add(controller);
                }
            }
        }
        return controllers;
    }

    /** The state at a position in a loaded chunk, without loading one. */
    @Nullable
    private static BlockState stateNow(ServerLevel level, BlockPos pos) {
        if (!level.isInWorldBounds(pos)) {
            return null;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        return chunk == null ? null : chunk.getBlockState(pos);
    }

    /**
     * A null actual state means the position is unavailable, even if the required block is air. With sharedWith set,
     * the cell is right but also belongs to the complete structure whose controller is at sharedWith.
     */
    public record Mismatch(BlockPos pos, BlockState expected, @Nullable BlockState actual, @Nullable BlockPos sharedWith) {
    }

    private record Neighbour(BlockPos offset, Set<Direction> fronts) {
    }

    /** The preview shows the main block; any of the alternatives also matches. */
    public record Cell(BlockPos offset, Block block, @Nullable Direction facing, List<Block> alternatives) {

        public Cell {
            offset = offset.immutable();
            alternatives = List.copyOf(alternatives);
            for (Block accepted : concat(block, alternatives)) {
                if (facing != null && (!facing.getAxis().isHorizontal() || !accepted.defaultBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING))) {
                    throw new IllegalArgumentException("Cannot give " + accepted + " a horizontal facing of " + facing);
                }
            }
        }

        public Cell(BlockPos offset, Block block, @Nullable Direction facing) {
            this(offset, block, facing, List.of());
        }

        public Cell(BlockPos offset, Block block) {
            this(offset, block, null);
        }

        public Cell or(Block alternative) {
            return new Cell(offset, block, facing, concat(alternative, alternatives));
        }

        private static List<Block> concat(Block first, List<Block> rest) {
            List<Block> blocks = new ArrayList<>(rest.size() + 1);
            blocks.add(first);
            blocks.addAll(rest);
            return blocks;
        }

        public BlockState previewState() {
            BlockState state = block.defaultBlockState();
            return facing == null ? state : state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }

        private Cell rotate(Rotation rotation) {
            return new Cell(offset.rotate(rotation), block, facing == null ? null : rotation.rotate(facing), alternatives);
        }

        private boolean canShare(Cell other) {
            return block == other.block && (facing == null || other.facing == null || facing == other.facing);
        }

        private boolean matches(BlockState state) {
            if (block.defaultBlockState().isAir()) {
                return state.isAir();
            }
            boolean accepted = state.is(block) || alternatives.stream().anyMatch(state::is);
            return accepted && (facing == null || state.getValue(BlockStateProperties.HORIZONTAL_FACING) == facing);
        }
    }
}
