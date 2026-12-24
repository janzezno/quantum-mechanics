package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Atoms pass through it along its facing, either way. */
public class SternGerlachMagnetBlock extends BeamlineComponentBlock {

    public static final MapCodec<SternGerlachMagnetBlock> CODEC = simpleCodec(SternGerlachMagnetBlock::new);

    public SternGerlachMagnetBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<SternGerlachMagnetBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SternGerlachMagnetBlockEntity(pos, state);
    }
}
