package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class AtomOvenBlock extends MachineBlock {

    public static final MapCodec<AtomOvenBlock> CODEC = simpleCodec(AtomOvenBlock::new);

    public AtomOvenBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<AtomOvenBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.ATOM_OVEN.get();
    }
}
