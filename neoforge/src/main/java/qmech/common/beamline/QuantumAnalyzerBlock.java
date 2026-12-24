package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;

/**
 * Reads the Detection Screen it touches and shows the run: the histogram, the hit count and the fringe visibility. It
 * holds no state of its own.
 */
public class QuantumAnalyzerBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<QuantumAnalyzerBlock> CODEC = simpleCodec(QuantumAnalyzerBlock::new);

    public QuantumAnalyzerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<QuantumAnalyzerBlock> codec() {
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player instanceof ServerPlayer serverPlayer) {
            DetectionScreenBlockEntity screen = findScreen(level, pos);
            if (screen == null) {
                serverPlayer.displayClientMessage(QMLang.ANALYZER_NO_SCREEN.translate(), true);
            } else {
                serverPlayer.openMenu(new SimpleMenuProvider(
                        (containerId, inventory, menuPlayer) -> new QuantumAnalyzerMenu(containerId, inventory, ContainerLevelAccess.create(level, pos), screen),
                        getName()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The first in {@link Direction} order. */
    @Nullable
    public static DetectionScreenBlockEntity findScreen(Level level, BlockPos analyzer) {
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = analyzer.relative(direction);
            if (level.isLoaded(neighbor) && level.getBlockEntity(neighbor) instanceof DetectionScreenBlockEntity screen) {
                return screen;
            }
        }
        return null;
    }
}
