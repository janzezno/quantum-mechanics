package qmech.common.qubit;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class QubitStorageBlock extends MachineBlock {

    public static final MapCodec<QubitStorageBlock> CODEC = simpleCodec(QubitStorageBlock::new);

    public QubitStorageBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<QubitStorageBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.QUBIT_STORAGE.get();
    }
}
