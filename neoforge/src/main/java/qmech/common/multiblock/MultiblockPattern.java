package qmech.common.multiblock;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * A horizontal controller at the origin, facing north in the definition. Only listed offsets matter.
 * The manual and the formation check use the same rotated cells.
 */
public final class MultiblockPattern {

    private final EnumMap<Direction, List<Cell>> layouts = new EnumMap<>(Direction.class);

    public MultiblockPattern(Block controller, List<Cell> parts) {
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
    }

    public List<Cell> cells(Direction front) {
        List<Cell> cells = layouts.get(front);
        if (cells == null) {
            throw new IllegalArgumentException("Expected a horizontal controller facing, got " + front);
        }
        return cells;
    }

    /** First mismatch in definition order, or null if the whole structure is present and loaded. */
    @Nullable
    public Mismatch check(ServerLevel level, BlockPos controller, Direction front) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Cell cell : cells(front)) {
            pos.setWithOffset(controller, cell.offset());
            LevelChunk chunk = level.isInWorldBounds(pos)
                    ? level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()))
                    : null;
            BlockState actual = chunk == null ? null : chunk.getBlockState(pos);
            if (actual == null || !cell.matches(actual)) {
                return new Mismatch(pos.immutable(), cell.previewState(), actual);
            }
        }
        return null;
    }

    /** A null actual state means the position is unavailable, even if the required block is air. */
    public record Mismatch(BlockPos pos, BlockState expected, @Nullable BlockState actual) {
    }

    public record Cell(BlockPos offset, Block block, @Nullable Direction facing) {

        public Cell {
            offset = offset.immutable();
            if (facing != null && (!facing.getAxis().isHorizontal() || !block.defaultBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING))) {
                throw new IllegalArgumentException("Cannot give " + block + " a horizontal facing of " + facing);
            }
        }

        public Cell(BlockPos offset, Block block) {
            this(offset, block, null);
        }

        public BlockState previewState() {
            BlockState state = block.defaultBlockState();
            return facing == null ? state : state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }

        private Cell rotate(Rotation rotation) {
            return new Cell(offset.rotate(rotation), block, facing == null ? null : rotation.rotate(facing));
        }

        private boolean matches(BlockState state) {
            if (block.defaultBlockState().isAir()) {
                return state.isAir();
            }
            return state.is(block) && (facing == null || state.getValue(BlockStateProperties.HORIZONTAL_FACING) == facing);
        }
    }
}
