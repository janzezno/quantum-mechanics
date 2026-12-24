package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class PhaseShifterBlock extends BeamlineComponentBlock {

    public static final MapCodec<PhaseShifterBlock> CODEC = simpleCodec(PhaseShifterBlock::new);

    public PhaseShifterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<PhaseShifterBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PhaseShifterBlockEntity(pos, state);
    }
}
