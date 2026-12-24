package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class LaserEmitterBlock extends MachineBlock {

    public static final MapCodec<LaserEmitterBlock> CODEC = simpleCodec(LaserEmitterBlock::new);

    public LaserEmitterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<LaserEmitterBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.LASER_EMITTER.get();
    }
}
