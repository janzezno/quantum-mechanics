package qmech.common.energy;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class BasicGeneratorBlock extends MachineBlock {

    public static final MapCodec<BasicGeneratorBlock> CODEC = simpleCodec(BasicGeneratorBlock::new);

    public BasicGeneratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BasicGeneratorBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.BASIC_GENERATOR.get();
    }
}
