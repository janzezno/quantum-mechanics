package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class SinglePhotonDetectorBlock extends BeamlineComponentBlock {

    public static final MapCodec<SinglePhotonDetectorBlock> CODEC = simpleCodec(SinglePhotonDetectorBlock::new);

    public SinglePhotonDetectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<SinglePhotonDetectorBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SinglePhotonDetectorBlockEntity(pos, state);
    }
}
