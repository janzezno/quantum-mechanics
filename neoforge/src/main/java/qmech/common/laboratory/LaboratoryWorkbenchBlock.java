package qmech.common.laboratory;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class LaboratoryWorkbenchBlock extends MachineBlock {

    public static final MapCodec<LaboratoryWorkbenchBlock> CODEC = simpleCodec(LaboratoryWorkbenchBlock::new);

    public LaboratoryWorkbenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<LaboratoryWorkbenchBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.LABORATORY_WORKBENCH.get();
    }
}
