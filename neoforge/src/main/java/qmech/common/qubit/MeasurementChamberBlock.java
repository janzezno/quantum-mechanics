package qmech.common.qubit;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class MeasurementChamberBlock extends MachineBlock {

    public static final MapCodec<MeasurementChamberBlock> CODEC = simpleCodec(MeasurementChamberBlock::new);

    public MeasurementChamberBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MeasurementChamberBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.MEASUREMENT_CHAMBER.get();
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MeasurementChamberBlockEntity chamber ? chamber.redstoneSignal() : 0;
    }
}
