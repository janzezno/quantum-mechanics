package qmech.common.energy;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class PhotonicGeneratorBlock extends MachineBlock {

    public static final MapCodec<PhotonicGeneratorBlock> CODEC = simpleCodec(PhotonicGeneratorBlock::new);

    public PhotonicGeneratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<PhotonicGeneratorBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.PHOTONIC_GENERATOR.get();
    }
}
