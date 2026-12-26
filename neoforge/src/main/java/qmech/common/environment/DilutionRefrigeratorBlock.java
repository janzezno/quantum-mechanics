package qmech.common.environment;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public final class DilutionRefrigeratorBlock extends MachineBlock {

    public static final MapCodec<DilutionRefrigeratorBlock> CODEC = simpleCodec(DilutionRefrigeratorBlock::new);

    public DilutionRefrigeratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<DilutionRefrigeratorBlock> codec() {
        return CODEC;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof DilutionRefrigeratorBlockEntity refrigerator) {
            refrigerator.linkPorts(serverLevel, false);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.DILUTION_REFRIGERATOR.get();
    }
}
