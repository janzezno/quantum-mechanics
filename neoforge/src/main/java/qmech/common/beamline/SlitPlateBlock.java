package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class SlitPlateBlock extends BeamlineComponentBlock {

    public static final MapCodec<SlitPlateBlock> CODEC = simpleCodec(SlitPlateBlock::new);

    private static final VoxelShape ACROSS_Z = box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape ACROSS_X = box(7, 0, 0, 9, 16, 16);

    public SlitPlateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<SlitPlateBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ACROSS_Z : ACROSS_X;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SlitPlateBlockEntity(pos, state);
    }
}
