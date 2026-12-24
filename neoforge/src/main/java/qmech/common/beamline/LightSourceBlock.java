package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class LightSourceBlock extends MachineBlock {

    public static final MapCodec<LightSourceBlock> CODEC = simpleCodec(LightSourceBlock::new);

    public LightSourceBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<LightSourceBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.LIGHT_SOURCE.get();
    }
}
