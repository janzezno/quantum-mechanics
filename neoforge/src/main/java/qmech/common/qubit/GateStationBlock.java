package qmech.common.qubit;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class GateStationBlock extends MachineBlock {

    public static final MapCodec<GateStationBlock> CODEC = simpleCodec(GateStationBlock::new);

    public GateStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<GateStationBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.GATE_STATION.get();
    }
}
