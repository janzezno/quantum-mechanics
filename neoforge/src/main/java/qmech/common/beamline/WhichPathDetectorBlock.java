package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class WhichPathDetectorBlock extends BeamlineComponentBlock {

    public static final MapCodec<WhichPathDetectorBlock> CODEC = simpleCodec(WhichPathDetectorBlock::new);

    public WhichPathDetectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<WhichPathDetectorBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WhichPathDetectorBlockEntity(pos, state);
    }
}
