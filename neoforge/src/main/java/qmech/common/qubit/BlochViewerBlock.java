package qmech.common.qubit;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class BlochViewerBlock extends MachineBlock {

    public static final MapCodec<BlochViewerBlock> CODEC = simpleCodec(BlochViewerBlock::new);

    public BlochViewerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BlochViewerBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.BLOCH_VIEWER.get();
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BlochViewerBlockEntity viewer) {
            viewer.syncHologram();
        }
    }
}
