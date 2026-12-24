package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class ElectronGunBlock extends MachineBlock {

    public static final MapCodec<ElectronGunBlock> CODEC = simpleCodec(ElectronGunBlock::new);

    public ElectronGunBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ElectronGunBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.ELECTRON_GUN.get();
    }
}
