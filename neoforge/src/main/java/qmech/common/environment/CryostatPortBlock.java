package qmech.common.environment;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class CryostatPortBlock extends CryostatPartBlock implements EntityBlock {

    public static final MapCodec<CryostatPortBlock> CODEC = simpleCodec(CryostatPortBlock::new);

    public CryostatPortBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CryostatPortBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CryostatPortBlockEntity(pos, state);
    }
}
