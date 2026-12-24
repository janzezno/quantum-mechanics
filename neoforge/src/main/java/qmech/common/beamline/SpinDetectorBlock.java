package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class SpinDetectorBlock extends BeamlineComponentBlock {

    public static final MapCodec<SpinDetectorBlock> CODEC = simpleCodec(SpinDetectorBlock::new);

    public SpinDetectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<SpinDetectorBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpinDetectorBlockEntity(pos, state);
    }
}
