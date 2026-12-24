package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class PhotoelectricCellBlock extends BeamlineComponentBlock {

    public static final MapCodec<PhotoelectricCellBlock> CODEC = simpleCodec(PhotoelectricCellBlock::new);

    public PhotoelectricCellBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<PhotoelectricCellBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PhotoelectricCellBlockEntity(pos, state);
    }
}
