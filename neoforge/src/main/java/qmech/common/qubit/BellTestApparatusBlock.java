package qmech.common.qubit;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class BellTestApparatusBlock extends MachineBlock {

    public static final MapCodec<BellTestApparatusBlock> CODEC = simpleCodec(BellTestApparatusBlock::new);

    public BellTestApparatusBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BellTestApparatusBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.BELL_TEST_APPARATUS.get();
    }
}
