package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class WavePlateBlock extends BeamlineComponentBlock {

    public static final MapCodec<WavePlateBlock> CODEC = simpleCodec(WavePlateBlock::new);

    public WavePlateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<WavePlateBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WavePlateBlockEntity(pos, state);
    }
}
