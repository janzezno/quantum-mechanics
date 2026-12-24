package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class PowerLaserBlock extends MachineBlock {

    public static final MapCodec<PowerLaserBlock> CODEC = simpleCodec(PowerLaserBlock::new);

    public PowerLaserBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<PowerLaserBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.POWER_LASER.get();
    }
}
