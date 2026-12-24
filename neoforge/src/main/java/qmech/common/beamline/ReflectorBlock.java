package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The diagonal surface of a Mirror or a Beam Splitter. Both sides work. A quarter turn flips the diagonal.
 */
public class ReflectorBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<ReflectorBlock> CODEC = simpleCodec(ReflectorBlock::new);

    public ReflectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<ReflectorBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return mirror == Mirror.NONE ? state : flip(state);
    }

    private static BlockState flip(BlockState state) {
        return state.setValue(FACING, state.getValue(FACING).getClockWise());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player.mayBuild()) {
            level.setBlock(pos, flip(state), UPDATE_ALL);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The north-facing model has a NW–SE diagonal. A beam going east turns south, and vice versa. */
    public static Direction reflected(BlockState state, Direction incoming) {
        return incoming.getAxis() == state.getValue(FACING).getAxis() ? incoming.getCounterClockWise() : incoming.getClockWise();
    }
}
