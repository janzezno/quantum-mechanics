package qmech.common.qubit;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class QubitGeneratorBlock extends MachineBlock {

    public static final MapCodec<QubitGeneratorBlock> CODEC = simpleCodec(QubitGeneratorBlock::new);

    public QubitGeneratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<QubitGeneratorBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.QUBIT_GENERATOR.get();
    }
}
