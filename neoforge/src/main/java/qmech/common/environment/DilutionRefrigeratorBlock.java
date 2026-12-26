package qmech.common.environment;

import com.mojang.serialization.MapCodec;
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
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.DILUTION_REFRIGERATOR.get();
    }
}
